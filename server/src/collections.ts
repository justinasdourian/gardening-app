import { activeWriter, findAccount, noAccount } from "./accounts.ts";
import { signInWithinLimit } from "./auth.ts";
import { today } from "./days.ts";
import type { Env } from "./env.ts";
import { badRequest, failure, notFound, parseObject, UUID } from "./http.ts";
import { CAN_CHANGE, CAN_READ } from "./roles.ts";

const KINDS = new Set(["garden", "seeds", "settings"]);
const MAX_BODY_CHARS = 1_000;
const PAGE_RECORDS = 500;
const PAGE_BYTES = 1_000_000;

/** POST /v1/collections. The phone picks the ID, so repeating the request is harmless. */
export async function createCollection(request: Request, env: Env): Promise<Response> {
  const writer = await activeWriter(request, env);
  if (writer instanceof Response) return writer;
  const text = await request.text();
  const body = text.length > MAX_BODY_CHARS ? null : parseObject(text);
  const { id, kind, formatVersion } = body ?? {};
  if (typeof id !== "string" || !UUID.test(id)) return badRequest();
  if (typeof kind !== "string" || !KINDS.has(kind) || !isFormatVersion(formatVersion)) return badRequest();
  const collectionId = id.toLowerCase();
  const { DB } = env;

  const existing = await DB.prepare(
    `SELECT c.kind, m.account_id FROM collections AS c LEFT JOIN memberships AS m
       ON m.collection_id = c.id AND m.account_id = ? AND m.role IN ${CAN_CHANGE}
     WHERE c.id = ?`,
  )
    .bind(writer.accountId, collectionId)
    .first<{ kind: string; account_id: string | null }>();
  if (existing) {
    if (!existing.account_id) return notFound();
    return existing.kind === kind ? Response.json({ id: collectionId }) : badRequest();
  }
  // She has one seed list and one set of settings. Gardens can be many.
  if (kind !== "garden") {
    const other = await DB.prepare(
      `SELECT c.id FROM collections AS c JOIN memberships AS m ON m.collection_id = c.id
       WHERE m.account_id = ? AND c.kind = ? AND c.is_ready = 1 AND m.role IN ${CAN_CHANGE}`,
    )
      .bind(writer.accountId, kind)
      .first<string>("id");
    if (other) return failure(409, "already_exists", { id: other });
  }
  await DB.batch([
    DB.prepare(
      `INSERT INTO collections (id, kind, format_version, created_day) VALUES (?, ?, ?, ?)
       ON CONFLICT (id) DO NOTHING`,
    ).bind(collectionId, kind, formatVersion, today()),
    DB.prepare(
      `INSERT INTO memberships (account_id, collection_id, role)
       SELECT ?1, ?2, 'owner' WHERE NOT EXISTS (SELECT 1 FROM memberships WHERE collection_id = ?2)`,
    ).bind(writer.accountId, collectionId),
  ]);
  return Response.json({ id: collectionId });
}

/**
 * GET /v1/collections/{id}/records?after=N. Deleted records are included, with null contents. The database writes
 * the JSON, so a large page costs the Worker no computing time.
 */
export async function getRecords(request: Request, env: Env, id: string): Promise<Response> {
  const who = await signInWithinLimit(request, env);
  if (who instanceof Response) return who;
  const accountId = await findAccount(env.DB, who.firebaseId);
  if (!accountId) return noAccount();
  const after = Number(new URL(request.url).searchParams.get("after") ?? "0");
  if (!Number.isSafeInteger(after) || after < 0) return badRequest();

  const collection = await env.DB.prepare(
    `SELECT c.id, c.kind, c.format_version AS formatVersion, c.last_change AS lastChange
     FROM collections AS c JOIN memberships AS m ON m.collection_id = c.id
     WHERE c.id = ? AND m.account_id = ? AND c.is_ready = 1 AND m.role IN ${CAN_READ}`,
  )
    .bind(id.toLowerCase(), accountId)
    .first<{ id: string; lastChange: number }>();
  if (!collection) return notFound();

  // A page stops at 500 records or about 1 MB, and always holds at least one.
  const page = await env.DB.prepare(
    `SELECT json_group_array(CASE
              WHEN changed_by IS NULL THEN json_object(
                'id', record_id, 'kind', kind, 'change', change_number, 'contents', json(contents))
              ELSE json_object(
                'id', record_id, 'kind', kind, 'change', change_number, 'contents', json(contents),
                'changedBy', changed_by)
              END ORDER BY change_number) AS records,
            MAX(change_number) AS last
     FROM (
       SELECT *, SUM(length(CAST(COALESCE(contents, '') AS BLOB)))
                   OVER (ORDER BY change_number) - length(CAST(COALESCE(contents, '') AS BLOB)) AS before
       FROM records WHERE collection_id = ? AND change_number > ?
       ORDER BY change_number LIMIT ?
     )
     WHERE before < ?`,
  )
    .bind(collection.id, after, PAGE_RECORDS, PAGE_BYTES)
    .first<{ records: string; last: number | null }>();

  const next = page?.last != null && page.last < collection.lastChange ? page.last : null;
  return new Response(
    `{"collection":${JSON.stringify(collection)},"records":${page?.records ?? "[]"},"next":${next}}`,
    { headers: { "Content-Type": "application/json" } },
  );
}

/**
 * DELETE /v1/collections/{id}: her phone has saved a frozen copy as her own, so she's done with it. It stays until
 * she deletes her account.
 */
export async function releaseCopy(request: Request, env: Env, id: string): Promise<Response> {
  const writer = await activeWriter(request, env);
  if (writer instanceof Response) return writer;
  const { meta } = await env.DB.prepare(
    `UPDATE memberships SET role = 'released' WHERE account_id = ? AND collection_id = ?
       AND role IN ('copy', 'released')
       AND collection_id IN (SELECT id FROM collections WHERE copy_of IS NOT NULL)`,
  )
    .bind(writer.accountId, id.toLowerCase())
    .run();
  return meta.changes ? new Response(null, { status: 204 }) : notFound();
}

export function isFormatVersion(value: unknown): value is number {
  return typeof value === "number" && Number.isSafeInteger(value) && value >= 1;
}
