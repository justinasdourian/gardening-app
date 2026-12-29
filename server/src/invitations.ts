import { activeWriter, findAccount } from "./accounts.ts";
import { signInWithinLimit } from "./auth.ts";
import { today } from "./days.ts";
import type { Env } from "./env.ts";
import { badRequest, failure, notFound, unavailable } from "./http.ts";
import { householdView } from "./households.ts";
import {
  cleanName,
  done,
  findMember,
  guard,
  inHousehold,
  MAX_MEMBERS,
  memberWriter,
  nameTaken,
  ownerOnly,
  readBody,
  stillMember,
  transact,
} from "./membership.ts";
import { preview } from "./preview.ts";

const LIFETIME_MS = 7 * 24 * 60 * 60 * 1000;
const MAX_PENDING = 10;

/** One answer for a link that's damaged, expired, used, canceled or from a household that ended. */
const gone = () => failure(410, "invitation_gone");

/** Unused, not canceled and not expired at ?2, for the household ?1. */
const PENDING = `FROM household_invitations
  WHERE household_id = ?1 AND used_at IS NULL AND canceled_at IS NULL AND expires_at > ?2`;

/**
 * An unused invitation that still works: ?1 is its ID, ?2 the time now and ?3 the account using it, or null before
 * it has one. Someone who left or was removed needs one made since, whoever made the old one.
 */
const LIVE = `FROM household_invitations AS i JOIN households AS h ON h.id = i.household_id
  WHERE i.id = ?1 AND i.used_at IS NULL AND i.canceled_at IS NULL AND i.expires_at > ?2 AND h.ended_day IS NULL
    AND NOT EXISTS (SELECT 1 FROM household_members AS past
      WHERE past.household_id = i.household_id AND past.account_id = ?3 AND past.left_at > i.created_at)`;

/** The owner's unused invitations, with their codes so a link can be sent again. */
export async function pendingInvitations(env: Env, householdId: string) {
  const { results } = await env.DB.prepare(
    `SELECT id, created_at AS createdAt, expires_at AS expiresAt ${PENDING} ORDER BY created_at, id`,
  )
    .bind(householdId, new Date().toISOString())
    .all<{ id: string; createdAt: string; expiresAt: string }>();
  const key = env.INVITE_SECRET ? await signingKey(env.INVITE_SECRET) : null;
  return Promise.all(results.map(async (row) => ({ ...row, code: key ? await codeFor(key, row.id) : null })));
}

/** POST /v1/household/invitations. */
export async function createInvitation(request: Request, env: Env): Promise<Response> {
  const writer = await memberWriter(request, env);
  if (writer instanceof Response) return writer;
  if (!env.INVITE_SECRET) return unavailable();
  const { householdId } = writer.member;
  const id = base64url(crypto.getRandomValues(new Uint8Array(16)));
  const now = new Date();
  const createdAt = now.toISOString();
  const expiresAt = new Date(now.getTime() + LIFETIME_MS).toISOString();

  const refusal = await transact(
    env.DB,
    async () => {
      if (writer.member.role !== "owner") return ownerOnly();
      const pending = await env.DB.prepare(`SELECT COUNT(*) AS n ${PENDING}`)
        .bind(householdId, createdAt)
        .first<number>("n");
      return (pending ?? 0) >= MAX_PENDING ? failure(409, "too_many_invitations") : null;
    },
    () => [
      stillMember(env.DB, writer, true),
      guard(env.DB, `(SELECT COUNT(*) ${PENDING}) < ${MAX_PENDING}`, householdId, createdAt),
      env.DB.prepare(
        `INSERT INTO household_invitations (id, household_id, created_at, expires_at, created_by)
         VALUES (?, ?, ?, ?, ?)`,
      ).bind(id, householdId, createdAt, expiresAt, writer.member.id),
    ],
  );
  if (refusal) return refusal;
  const code = await codeFor(await signingKey(env.INVITE_SECRET), id);
  return Response.json({ id, code, createdAt, expiresAt });
}

/** DELETE /v1/household/invitations/{id}. */
export async function cancelInvitation(request: Request, env: Env, id: string): Promise<Response> {
  const writer = await memberWriter(request, env);
  if (writer instanceof Response) return writer;
  if (writer.member.role !== "owner") return ownerOnly();
  const { meta } = await env.DB.prepare(
    "UPDATE household_invitations SET canceled_at = COALESCE(canceled_at, ?) WHERE id = ? AND household_id = ?",
  )
    .bind(new Date().toISOString(), id, writer.member.householdId)
    .run();
  return meta.changes ? done() : notFound();
}

/** POST /v1/invitations/preview: what someone signed in may see before joining. She needs no account yet. */
export async function previewInvitation(request: Request, env: Env): Promise<Response> {
  const who = await signInWithinLimit(request, env);
  if (who instanceof Response) return who;
  const id = await readCode(env, (await readBody(request))?.code);
  if (id instanceof Response) return id;
  const accountId = await findAccount(env.DB, who.firebaseId);
  const householdId = await env.DB.prepare(`SELECT i.household_id AS householdId ${LIVE}`)
    .bind(id, new Date().toISOString(), accountId)
    .first<string>("householdId");
  return householdId ? preview(env.DB, householdId) : gone();
}

interface Joiner {
  accountId: string;
  phone: string;
  name: { name: string; key: string };
}

interface Target {
  householdId: string;
  /** Her member from an earlier stay in this household, whose name is on past work. */
  memberId: string | null;
}

/** POST /v1/invitations/join. */
export async function joinHousehold(request: Request, env: Env): Promise<Response> {
  const writer = await activeWriter(request, env);
  if (writer instanceof Response) return writer;
  const body = await readBody(request);
  const name = cleanName(body?.name);
  if (!name) return badRequest();
  const id = await readCode(env, body?.code);
  if (id instanceof Response) return id;
  const joiner = { ...writer, name };

  let target: Target | undefined;
  const refusal = await transact(
    env.DB,
    async () => {
      const found = await checkJoin(env, joiner, id);
      if (found instanceof Response) return found;
      target = found;
      return null;
    },
    () => joinStatements(env.DB, joiner, id, target!),
  );
  return refusal ?? householdView(env, writer.accountId);
}

async function checkJoin(env: Env, joiner: Joiner, id: string): Promise<Target | Response> {
  const { DB } = env;
  const member = await findMember(DB, joiner.accountId);
  if (member) {
    const usedBy = await DB.prepare("SELECT used_by FROM household_invitations WHERE id = ?")
      .bind(id)
      .first<string>("used_by");
    // A repeat of the request that joined.
    if (usedBy === member.id) return householdView(env, joiner.accountId);
  }
  const householdId = await DB.prepare(`SELECT i.household_id AS householdId ${LIVE}`)
    .bind(id, new Date().toISOString(), joiner.accountId)
    .first<string>("householdId");
  if (!householdId) return gone();
  if (member) return inHousehold();

  const { results } = await DB.prepare(
    "SELECT name_key AS nameKey FROM household_members WHERE household_id = ? AND left_day IS NULL",
  )
    .bind(householdId)
    .all<{ nameKey: string }>();
  if (results.length >= MAX_MEMBERS) return failure(409, "household_full");
  if (results.some((row) => row.nameKey === joiner.name.key)) return nameTaken();
  const memberId = await DB.prepare("SELECT id FROM household_members WHERE household_id = ? AND account_id = ?")
    .bind(householdId, joiner.accountId)
    .first<string>("id");
  return { householdId, memberId };
}

/** The member unique indexes refuse a second household or a name just taken. */
function joinStatements(db: D1Database, joiner: Joiner, id: string, target: Target): D1PreparedStatement[] {
  const { householdId } = target;
  const memberId = target.memberId ?? crypto.randomUUID();
  const now = new Date().toISOString();
  const { accountId, phone, name } = joiner;
  return [
    guard(
      db,
      `EXISTS (SELECT 1 ${LIVE})
       AND (SELECT COUNT(*) FROM household_members WHERE household_id = ?4 AND left_day IS NULL) < ${MAX_MEMBERS}
       AND EXISTS (SELECT 1 FROM devices WHERE phone_id = ?5 AND account_id = ?3 AND is_active = 1)`,
      id,
      now,
      accountId,
      householdId,
      phone,
    ),
    target.memberId
      ? db
          .prepare(
            `UPDATE household_members SET name = ?, name_key = ?, role = 'editor', joined_at = ?, left_day = NULL
             WHERE id = ?`,
          )
          .bind(name.name, name.key, now, memberId)
      : db
          .prepare(
            `INSERT INTO household_members (id, household_id, account_id, name, name_key, role, joined_at)
             VALUES (?, ?, ?, ?, ?, 'editor', ?)`,
          )
          .bind(memberId, householdId, accountId, name.name, name.key, now),
    // The household's seed list replaces hers, which stays recoverable until she deletes her account.
    db
      .prepare(
        `UPDATE memberships SET role = 'released' WHERE account_id = ? AND role = 'owner'
           AND collection_id IN (SELECT id FROM collections WHERE kind = 'seeds')`,
      )
      .bind(accountId),
    db
      .prepare(
        `INSERT INTO memberships (account_id, collection_id, role)
         SELECT ?1, id, 'editor' FROM collections WHERE household_id = ?2
         ON CONFLICT (account_id, collection_id) DO UPDATE SET role = excluded.role`,
      )
      .bind(accountId, householdId),
    db
      .prepare("UPDATE household_invitations SET used_at = ?, used_by = ? WHERE id = ?")
      .bind(now, memberId, id),
    // Her phone was just seen.
    db.prepare("UPDATE devices SET last_seen_day = ? WHERE phone_id = ?").bind(today(), phone),
  ];
}

/** The invitation a code is for, or the response that refuses it. */
async function readCode(env: Env, code: unknown): Promise<string | Response> {
  if (typeof code !== "string") return badRequest();
  if (!env.INVITE_SECRET) return unavailable();
  const [id, signature, ...rest] = code.split(".");
  if (!id || !signature || rest.length) return gone();
  const bytes = fromBase64url(signature);
  const key = await signingKey(env.INVITE_SECRET);
  const isOurs = bytes && (await crypto.subtle.verify("HMAC", key, bytes, new TextEncoder().encode(id)));
  return isOurs ? id : gone();
}

function signingKey(secret: string): Promise<CryptoKey> {
  const algorithm = { name: "HMAC", hash: "SHA-256" };
  return crypto.subtle.importKey("raw", new TextEncoder().encode(secret), algorithm, false, ["sign", "verify"]);
}

async function codeFor(key: CryptoKey, id: string): Promise<string> {
  const signature = await crypto.subtle.sign("HMAC", key, new TextEncoder().encode(id));
  return `${id}.${base64url(new Uint8Array(signature))}`;
}

function base64url(bytes: Uint8Array): string {
  return btoa(String.fromCharCode(...bytes)).replaceAll("+", "-").replaceAll("/", "_").replaceAll("=", "");
}

function fromBase64url(text: string): Uint8Array | null {
  try {
    return Uint8Array.from(atob(text.replaceAll("-", "+").replaceAll("_", "/")), (char) => char.charCodeAt(0));
  } catch {
    return null;
  }
}
