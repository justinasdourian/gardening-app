import { activeWriter } from "./accounts.ts";
import { freezeCopies } from "./copies.ts";
import { today } from "./days.ts";
import type { Env } from "./env.ts";
import { badRequest, failure, notFound, parseObject } from "./http.ts";
import { ownershipStatements } from "./households.ts";
import { done, findMember, guard, noHousehold, ownerOnly, stillMember, transact, type Member } from "./membership.ts";

interface Departure {
  member: Member;
  account: string;
  collections: string[];
  next: string | null;
}

/** DELETE /v1/household/members/{id}: she leaves, or the owner removes someone. */
export async function removeMember(request: Request, env: Env, id: string): Promise<Response> {
  const writer = await activeWriter(request, env);
  if (writer instanceof Response) return writer;
  const text = await request.text();
  const body = text.length > 1_000 ? null : text ? parseObject(text) : {};
  const chosen = body?.nextOwner;
  if (!body || (chosen !== undefined && typeof chosen !== "string")) return badRequest();

  let departure: Departure | undefined;
  const refusal = await transact(
    env.DB,
    async () => {
      // A repeat of leaving. She's in no household now, or in another one.
      const hasLeft = await env.DB.prepare(
        "SELECT 1 FROM household_members WHERE id = ? AND account_id = ? AND left_day IS NOT NULL",
      )
        .bind(id, writer.accountId)
        .first();
      if (hasLeft) return done();
      const member = await findMember(env.DB, writer.accountId);
      if (!member) return noHousehold();
      const target = await env.DB.prepare(
        `SELECT account_id AS account, role, left_day AS leftDay FROM household_members
         WHERE id = ? AND household_id = ?`,
      )
        .bind(id, member.householdId)
        .first<{ account: string; role: string; leftDay: string | null }>();
      if (!target) return notFound();
      if (member.id !== id && member.role !== "owner") return ownerOnly();
      if (target.leftDay) return done();

      const others = await otherMembers(env.DB, member.householdId, id);
      if (!others.length) return failure(409, "last_member");
      const isOwner = target.role === "owner";
      if (isOwner && chosen !== undefined && !others.includes(chosen)) return notFound();
      const { results } = await env.DB.prepare("SELECT id FROM collections WHERE household_id = ?")
        .bind(member.householdId)
        .all<{ id: string }>();
      departure = {
        member,
        account: target.account,
        collections: results.map((row) => row.id),
        // Without a choice, whoever has been in the household longest takes over.
        next: isOwner ? (chosen ?? others[0]!) : null,
      };
      return null;
    },
    () => leaveStatements(env.DB, { ...writer, member: departure!.member }, id, departure!),
  );
  return refusal ?? done();
}

/** The household's current members besides one, longest in it first. */
export async function otherMembers(db: D1Database, householdId: string, besides: string): Promise<string[]> {
  const { results } = await db
    .prepare(
      `SELECT id FROM household_members WHERE household_id = ? AND left_day IS NULL AND id <> ?
       ORDER BY joined_at, id`,
    )
    .bind(householdId, besides)
    .all<{ id: string }>();
  return results.map((row) => row.id);
}

function leaveStatements(
  db: D1Database,
  writer: Parameters<typeof stillMember>[1],
  id: string,
  { member, account, collections, next }: Departure,
): D1PreparedStatement[] {
  const now = new Date().toISOString();
  return [
    stillMember(db, writer, writer.member.id !== id),
    guard(
      db,
      `EXISTS (SELECT 1 FROM household_members WHERE id = ?1 AND left_day IS NULL AND (role = 'owner') = ?2)
       AND (SELECT COUNT(*) FROM collections WHERE household_id = ?3) = json_array_length(?4)
       AND NOT EXISTS (SELECT 1 FROM collections
         WHERE household_id = ?3 AND id NOT IN (SELECT value FROM json_each(?4)))
       AND (?5 IS NULL OR EXISTS (SELECT 1 FROM household_members WHERE id = ?5 AND left_day IS NULL))`,
      id,
      next ? 1 : 0,
      member.householdId,
      JSON.stringify(collections),
      next,
    ),
    ...freezeCopies(db, collections, [account]),
    db
      .prepare(
        `DELETE FROM memberships WHERE account_id = ?
           AND collection_id IN (SELECT id FROM collections WHERE household_id = ?)`,
      )
      .bind(account, member.householdId),
    db.prepare("UPDATE household_members SET left_day = ?, left_at = ?, role = 'editor' WHERE id = ?").bind(
      today(),
      now,
      id,
    ),
    // Coming back takes a new invitation, so links they made stop working.
    db.prepare(
      `UPDATE household_invitations SET canceled_at = ?
       WHERE created_by = ? AND used_at IS NULL AND canceled_at IS NULL`,
    ).bind(now, id),
    ...(next ? ownershipStatements(db, member.householdId, next) : []),
  ];
}
