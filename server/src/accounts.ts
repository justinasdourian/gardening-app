import { signInWithinLimit } from "./auth.ts";
import { today } from "./days.ts";
import type { Env } from "./env.ts";
import { badRequest, failure, parseObject, phoneId } from "./http.ts";

const RECENT_SIGN_IN_SECONDS = 5 * 60;
const MAX_MODEL_CHARS = 60;
const MAX_BODY_CHARS = 1_000;

export const noAccount = () => failure(404, "no_account");

export async function findAccount(db: D1Database, firebaseId: string): Promise<string | null> {
  return db.prepare("SELECT id FROM accounts WHERE firebase_id = ?").bind(firebaseId).first<string>("id");
}

export interface Writer {
  accountId: string;
  phone: string;
}

/** The account and phone behind a request that saves, or the response that refuses it. */
export async function activeWriter(request: Request, env: Env): Promise<Writer | Response> {
  const who = await signInWithinLimit(request, env);
  if (who instanceof Response) return who;
  const phone = phoneId(request);
  if (!phone) return badRequest();
  const account = await env.DB.prepare(
    `SELECT a.id, d.phone_id AS activeId, d.model FROM accounts AS a
     LEFT JOIN devices AS d ON d.account_id = a.id AND d.is_active = 1 WHERE a.firebase_id = ?`,
  )
    .bind(who.firebaseId)
    .first<{ id: string; activeId: string | null; model: string | null }>();
  if (!account) return noAccount();
  return account.activeId === phone ? { accountId: account.id, phone } : notActive(account.model);
}

export function notActive(model: string | null | undefined): Response {
  return failure(409, "not_active", { activePhone: model ?? null });
}

export async function activePhone(db: D1Database, accountId: string) {
  return db
    .prepare("SELECT phone_id, model FROM devices WHERE account_id = ? AND is_active = 1")
    .bind(accountId)
    .first<{ phone_id: string; model: string | null }>();
}

/** GET /v1/account. It never creates one, so a deleted account can't come back. */
export async function getAccount(request: Request, env: Env): Promise<Response> {
  const who = await signInWithinLimit(request, env);
  if (who instanceof Response) return who;
  const accountId = await findAccount(env.DB, who.firebaseId);
  if (!accountId) return noAccount();
  const active = await activePhone(env.DB, accountId);
  const { results } = await env.DB.prepare(
    `SELECT c.id, c.kind, c.format_version AS formatVersion, c.last_change AS lastChange,
            c.last_saved_at AS lastSavedAt
     FROM collections AS c JOIN memberships AS m ON m.collection_id = c.id
     WHERE m.account_id = ? AND c.is_ready = 1
     ORDER BY c.created_day, c.id`,
  )
    .bind(accountId)
    .all();
  return Response.json({
    accountId,
    activePhone: active ? { model: active.model, isThisPhone: active.phone_id === phoneId(request) } : null,
    collections: results,
  });
}

/** POST /v1/account/activate. */
export async function activateAccount(request: Request, env: Env): Promise<Response> {
  const who = await signInWithinLimit(request, env);
  if (who instanceof Response) return who;
  const phone = phoneId(request);
  const text = await request.text();
  const model = text.length > MAX_BODY_CHARS ? null : cleanModel(parseObject(text)?.model);
  if (!phone || model === null) return badRequest();

  const day = today();
  const id = "(SELECT id FROM accounts WHERE firebase_id = ?1)";
  const { DB } = env;
  // One transaction, so the phone's usage moves once however often the request is repeated.
  const [created, , , , , account] = await DB.batch<{ id: string }>([
    DB.prepare(
      "INSERT INTO accounts (firebase_id, id, created_day) VALUES (?, ?, ?) ON CONFLICT (firebase_id) DO NOTHING",
    ).bind(who.firebaseId, crypto.randomUUID(), day),
    DB.prepare(`UPDATE devices SET is_active = 0 WHERE account_id = ${id}`).bind(who.firebaseId),
    DB.prepare(
      `INSERT INTO devices (phone_id, first_seen_day, last_seen_day, account_id, model, is_active)
       VALUES (?2, ?3, ?3, ${id}, ?4, 1)
       ON CONFLICT (phone_id) DO UPDATE SET
         last_seen_day = ?3, account_id = excluded.account_id, model = excluded.model, is_active = 1`,
    ).bind(who.firebaseId, phone, day, model),
    DB.prepare(
      `INSERT INTO usage
         (person_id, day, person_kind, suggestions, new_answers, limit_stops,
          input_tokens, output_tokens, cost_nano_usd)
       SELECT ${id}, day, 'account', suggestions, new_answers, limit_stops,
              input_tokens, output_tokens, cost_nano_usd
       FROM usage WHERE person_id = ?2 AND person_kind = 'phone'
       ON CONFLICT (person_id, day) DO UPDATE SET
         suggestions = suggestions + excluded.suggestions,
         new_answers = new_answers + excluded.new_answers,
         limit_stops = limit_stops + excluded.limit_stops,
         input_tokens = input_tokens + excluded.input_tokens,
         output_tokens = output_tokens + excluded.output_tokens,
         cost_nano_usd = cost_nano_usd + excluded.cost_nano_usd`,
    ).bind(who.firebaseId, phone),
    DB.prepare("DELETE FROM usage WHERE person_id = ? AND person_kind = 'phone'").bind(phone),
    DB.prepare("SELECT id FROM accounts WHERE firebase_id = ?").bind(who.firebaseId),
  ]);
  return Response.json({ accountId: account?.results[0]?.id, isNew: created?.meta.changes === 1 });
}

/** DELETE /v1/account. The website sends no phone ID. A phone must be the active one. */
export async function deleteAccount(request: Request, env: Env): Promise<Response> {
  const who = await signInWithinLimit(request, env);
  if (who instanceof Response) return who;
  if (Date.now() / 1000 - who.signedInAt > RECENT_SIGN_IN_SECONDS) return failure(403, "sign_in_again");
  if (request.headers.has("Phone-Id") && !phoneId(request)) return badRequest();
  const accountId = await findAccount(env.DB, who.firebaseId);
  if (!accountId) return noAccount();
  const phone = phoneId(request);
  const active = await activePhone(env.DB, accountId);
  if (phone && active && active.phone_id !== phone) return notActive(active.model);
  await eraseAccount(env.DB, accountId);
  return new Response(null, { status: 204 });
}

/** Removes everything held about an account. Its usage stays in the totals that have no ID. */
async function eraseAccount(db: D1Database, accountId: string): Promise<void> {
  const hers = "(SELECT collection_id FROM memberships WHERE account_id = ?1)";
  const herUsage = "person_id = ?1 OR person_id IN (SELECT phone_id FROM devices WHERE account_id = ?1)";
  const statements = [
    `DELETE FROM records WHERE collection_id IN ${hers}`,
    `DELETE FROM record_history WHERE collection_id IN ${hers}`,
    `DELETE FROM collections WHERE id IN ${hers}`,
    "DELETE FROM memberships WHERE account_id = ?1",
    `INSERT INTO usage
       (person_id, day, person_kind, suggestions, new_answers, limit_stops,
        input_tokens, output_tokens, cost_nano_usd)
     SELECT '', day, 'none', SUM(suggestions), SUM(new_answers), SUM(limit_stops),
            SUM(input_tokens), SUM(output_tokens), SUM(cost_nano_usd)
     FROM usage WHERE ${herUsage}
     GROUP BY day
     ON CONFLICT (person_id, day) DO UPDATE SET
       suggestions = suggestions + excluded.suggestions,
       new_answers = new_answers + excluded.new_answers,
       limit_stops = limit_stops + excluded.limit_stops,
       input_tokens = input_tokens + excluded.input_tokens,
       output_tokens = output_tokens + excluded.output_tokens,
       cost_nano_usd = cost_nano_usd + excluded.cost_nano_usd`,
    `DELETE FROM usage WHERE ${herUsage}`,
    "DELETE FROM devices WHERE account_id = ?1",
    "DELETE FROM accounts WHERE id = ?1",
  ];
  await db.batch(statements.map((sql) => db.prepare(sql).bind(accountId)));
}

function cleanModel(value: unknown): string | null {
  if (typeof value !== "string") return null;
  const model = value.trim();
  return [...model].length > MAX_MODEL_CHARS || /\p{Cc}/u.test(model) ? null : model;
}
