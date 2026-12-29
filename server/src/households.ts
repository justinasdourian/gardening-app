import { activeWriter, findAccount, noAccount, type Writer } from "./accounts.ts";
import { signInWithinLimit } from "./auth.ts";
import { today } from "./days.ts";
import type { Env } from "./env.ts";
import { badRequest, failure } from "./http.ts";
import { pendingInvitations } from "./invitations.ts";
import {
  cleanName,
  done,
  findMember,
  guard,
  inHousehold,
  memberWriter,
  nameTaken,
  noHousehold,
  ownerOnly,
  readBody,
  stillMember,
  transact,
  type Member,
} from "./membership.ts";
import { SHARED_FORMAT_VERSION } from "./roles.ts";

/** GET /v1/household, which phones ask every 20 seconds. */
export async function getHousehold(request: Request, env: Env): Promise<Response> {
  const who = await signInWithinLimit(request, env);
  if (who instanceof Response) return who;
  const accountId = await findAccount(env.DB, who.firebaseId);
  if (!accountId) return noAccount();
  return householdView(env, accountId);
}

/** The household as one of its members sees it. */
export async function householdView(env: Env, accountId: string): Promise<Response> {
  const member = await findMember(env.DB, accountId);
  if (!member) return noHousehold();
  const [members, collections] = await env.DB.batch<Record<string, unknown>>([
    env.DB.prepare(
      `SELECT id, name, role, joined_at AS joinedAt, left_day IS NOT NULL AS hasLeft FROM household_members
       WHERE household_id = ? ORDER BY joined_at, id`,
    ).bind(member.householdId),
    env.DB.prepare(
      `SELECT id, kind, format_version AS formatVersion, last_change AS lastChange, shared_by AS sharedBy
       FROM collections WHERE household_id = ? ORDER BY created_day, id`,
    ).bind(member.householdId),
  ]);
  return Response.json({
    id: member.householdId,
    memberId: member.id,
    members: members?.results.map((row) => ({ ...row, hasLeft: row.hasLeft === 1 })),
    collections: collections?.results,
    ...(member.role === "owner" && { invitations: await pendingInvitations(env, member.householdId) }),
  });
}

/** POST /v1/household: starts one, with her seed list as the household's. */
export async function startHousehold(request: Request, env: Env): Promise<Response> {
  const writer = await activeWriter(request, env);
  if (writer instanceof Response) return writer;
  const name = cleanName((await readBody(request))?.name);
  if (!name) return badRequest();

  const refusal = await transact(
    env.DB,
    async () => {
      const member = await findMember(env.DB, writer.accountId);
      if (!member) return null;
      // A repeat of the request that started it.
      const repeat = member.role === "owner" && member.name === name.name && (await memberCount(env.DB, member)) === 1;
      return repeat ? householdView(env, writer.accountId) : inHousehold();
    },
    () => startStatements(env.DB, writer, name),
  );
  return refusal ?? householdView(env, writer.accountId);
}

function startStatements(db: D1Database, writer: Writer, name: { name: string; key: string }): D1PreparedStatement[] {
  const household = crypto.randomUUID();
  const member = crypto.randomUUID();
  const seeds = crypto.randomUUID();
  const herSeeds = `SELECT m.collection_id FROM memberships AS m JOIN collections AS c ON c.id = m.collection_id
    WHERE m.account_id = ?1 AND m.role = 'owner' AND c.kind = 'seeds' AND c.household_id IS NULL`;
  return [
    db.prepare("INSERT INTO households (id, created_day) VALUES (?, ?)").bind(household, today()),
    db
      .prepare(
        `INSERT INTO household_members (id, household_id, account_id, name, name_key, role, joined_at)
         VALUES (?, ?, ?, ?, ?, 'owner', ?)`,
      )
      .bind(member, household, writer.accountId, name.name, name.key, new Date().toISOString()),
    // Every household has a seed list, even if she had none yet.
    db
      .prepare(
        `INSERT INTO collections (id, kind, format_version, is_ready, created_day)
         SELECT ?2, 'seeds', ?3, 1, ?4 WHERE NOT EXISTS (${herSeeds} AND c.is_ready = 1)`,
      )
      .bind(writer.accountId, seeds, SHARED_FORMAT_VERSION, today()),
    db
      .prepare(
        `INSERT INTO memberships (account_id, collection_id, role)
         SELECT ?1, id, 'owner' FROM collections WHERE id = ?2`,
      )
      .bind(writer.accountId, seeds),
    db
      .prepare(
        `UPDATE collections SET household_id = ?2, shared_by = ?3, format_version = MAX(format_version, ?4)
         WHERE is_ready = 1 AND id IN (${herSeeds})`,
      )
      .bind(writer.accountId, household, member, SHARED_FORMAT_VERSION),
    // An upload left unfinished would otherwise become a second seed list.
    db
      .prepare(
        `UPDATE memberships SET role = 'released'
         WHERE account_id = ?1 AND collection_id IN (${herSeeds} AND c.is_ready = 0)`,
      )
      .bind(writer.accountId),
  ];
}

/** DELETE /v1/household: ends it once one person is left, and what was shared becomes theirs alone. */
export async function endHousehold(request: Request, env: Env): Promise<Response> {
  const writer = await activeWriter(request, env);
  if (writer instanceof Response) return writer;
  let member: Member | null = null;
  const refusal = await transact(
    env.DB,
    async () => {
      member = await findMember(env.DB, writer.accountId);
      if (!member) return done();
      return (await memberCount(env.DB, member)) === 1 ? null : failure(409, "not_alone");
    },
    () => {
      const { id, householdId } = member!;
      return [
        stillMember(env.DB, { ...writer, member: member! }, true),
        guard(
          env.DB,
          "(SELECT COUNT(*) FROM household_members WHERE household_id = ?1 AND left_day IS NULL) = 1",
          householdId,
        ),
        env.DB.prepare("UPDATE collections SET household_id = NULL, shared_by = NULL WHERE household_id = ?").bind(
          householdId,
        ),
        env.DB.prepare("UPDATE household_members SET left_day = ? WHERE id = ?").bind(today(), id),
        env.DB.prepare("UPDATE households SET ended_day = ? WHERE id = ?").bind(today(), householdId),
      ];
    },
  );
  return refusal ?? done();
}

/** PATCH /v1/household/me: changes her name. */
export async function renameMember(request: Request, env: Env): Promise<Response> {
  const writer = await memberWriter(request, env);
  if (writer instanceof Response) return writer;
  const name = cleanName((await readBody(request))?.name);
  if (!name) return badRequest();
  const { member } = writer;

  const refusal = await transact(
    env.DB,
    async () => {
      const taken = await env.DB.prepare(
        `SELECT 1 FROM household_members WHERE household_id = ? AND name_key = ? AND left_day IS NULL AND id <> ?`,
      )
        .bind(member.householdId, name.key, member.id)
        .first();
      return taken ? nameTaken() : null;
    },
    () => [
      stillMember(env.DB, writer),
      env.DB.prepare("UPDATE household_members SET name = ?, name_key = ? WHERE id = ?").bind(
        name.name,
        name.key,
        member.id,
      ),
    ],
  );
  return refusal ?? done();
}

/** POST /v1/household/owner: hands over ownership. */
export async function changeOwner(request: Request, env: Env): Promise<Response> {
  const writer = await memberWriter(request, env);
  if (writer instanceof Response) return writer;
  const next = (await readBody(request))?.memberId;
  if (typeof next !== "string") return badRequest();
  const { householdId } = writer.member;
  const isNext = "EXISTS (SELECT 1 FROM household_members WHERE id = ?1 AND household_id = ?2 AND left_day IS NULL)";

  const refusal = await transact(
    env.DB,
    async () => {
      const member = await findMember(env.DB, writer.accountId);
      const target = await env.DB.prepare(`SELECT role FROM household_members WHERE id = ? AND left_day IS NULL`)
        .bind(next)
        .first<string>("role");
      // A repeat of a request that already handed it over.
      if (member?.role !== "owner") return target === "owner" ? done() : ownerOnly();
      const found = await env.DB.prepare(`SELECT ${isNext} AS found`).bind(next, householdId).first<number>("found");
      if (!found) return failure(404, "not_found");
      return next === member.id ? done() : null;
    },
    () => [
      stillMember(env.DB, writer, true),
      guard(env.DB, isNext, next, householdId),
      ...ownershipStatements(env.DB, householdId, next),
    ],
  );
  return refusal ?? done();
}

/** Makes a current member the owner of the household and of everything in it. */
export function ownershipStatements(db: D1Database, householdId: string, memberId: string): D1PreparedStatement[] {
  const shared = "(SELECT id FROM collections WHERE household_id = ?1)";
  return [
    db
      .prepare("UPDATE household_members SET role = 'editor' WHERE household_id = ? AND left_day IS NULL")
      .bind(householdId),
    db.prepare("UPDATE household_members SET role = 'owner' WHERE id = ?").bind(memberId),
    db.prepare(`UPDATE memberships SET role = 'editor' WHERE collection_id IN ${shared}`).bind(householdId),
    db
      .prepare(
        `UPDATE memberships SET role = 'owner' WHERE collection_id IN ${shared}
           AND account_id = (SELECT account_id FROM household_members WHERE id = ?2)`,
      )
      .bind(householdId, memberId),
  ];
}

export async function memberCount(db: D1Database, member: Member): Promise<number> {
  const count = await db
    .prepare("SELECT COUNT(*) AS n FROM household_members WHERE household_id = ? AND left_day IS NULL")
    .bind(member.householdId)
    .first<number>("n");
  return count ?? 0;
}
