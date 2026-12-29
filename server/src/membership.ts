import { activeWriter, type Writer } from "./accounts.ts";
import type { Env } from "./env.ts";
import { failure, parseObject, unavailable } from "./http.ts";

export const MAX_MEMBERS = 10;
const MAX_NAME_CHARS = 30;
const MAX_BODY_CHARS = 1_000;

export const noHousehold = () => failure(404, "no_household");
export const ownerOnly = () => failure(403, "owner_only");
export const inHousehold = () => failure(409, "in_household");
export const nameTaken = () => failure(409, "name_taken");
export const done = () => new Response(null, { status: 204 });

export interface Member {
  id: string;
  householdId: string;
  role: "owner" | "editor";
  name: string;
}

/** The household an account is in now, as its member. */
export function findMember(db: D1Database, accountId: string): Promise<Member | null> {
  return db
    .prepare(
      `SELECT id, household_id AS householdId, role, name FROM household_members
       WHERE account_id = ? AND left_day IS NULL`,
    )
    .bind(accountId)
    .first<Member>();
}

/** The writer behind a request and her member, or the response that refuses it. */
export async function memberWriter(request: Request, env: Env): Promise<(Writer & { member: Member }) | Response> {
  const writer = await activeWriter(request, env);
  if (writer instanceof Response) return writer;
  const member = await findMember(env.DB, writer.accountId);
  return member ? { ...writer, member } : noHousehold();
}

export async function readBody(request: Request): Promise<Record<string, unknown> | null> {
  const text = await request.text();
  return text.length > MAX_BODY_CHARS ? null : parseObject(text);
}

/** A name the household will see, and the key two names are compared by. Null when it isn't one. */
export function cleanName(value: unknown): { name: string; key: string } | null {
  if (typeof value !== "string") return null;
  const name = value.normalize("NFC").replace(/\s+/g, " ").trim();
  if (!name || [...name].length > MAX_NAME_CHARS || /\p{Cc}/u.test(name)) return null;
  return { name, key: name.toLowerCase() };
}

/** Fails the whole batch unless the condition still holds, by inserting a record that has no collection. */
export function guard(db: D1Database, condition: string, ...values: unknown[]): D1PreparedStatement {
  return db.prepare(`INSERT INTO records (collection_id) SELECT NULL WHERE NOT (${condition})`).bind(...values);
}

/** Holds while the writer's phone is still the active one and her member is still in the household. */
export function stillMember(db: D1Database, writer: Writer & { member: Member }, asOwner = false) {
  return guard(
    db,
    `EXISTS (SELECT 1 FROM household_members WHERE id = ?1 AND left_day IS NULL AND (?2 = 0 OR role = 'owner'))
     AND EXISTS (SELECT 1 FROM devices WHERE phone_id = ?3 AND account_id = ?4 AND is_active = 1)`,
    writer.member.id,
    asOwner ? 1 : 0,
    writer.phone,
    writer.accountId,
  );
}

/**
 * Checks, then writes in one transaction. [check] answers when there's nothing to write, because the request is
 * refused or already done. The statements start with guards, so a change made in between fails the write, and
 * [check] then says why.
 */
export async function transact(
  db: D1Database,
  check: () => Promise<Response | null>,
  statements: () => D1PreparedStatement[],
): Promise<Response | null> {
  const answer = await check();
  if (answer) return answer;
  try {
    await db.batch(statements());
    return null;
  } catch (error) {
    const late = await check();
    if (late) return late;
    console.error("Household change failed:", error instanceof Error ? error.name : "unknown");
    return unavailable();
  }
}
