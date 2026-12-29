import { activePhone, activeWriter, notActive, type Writer } from "./accounts.ts";
import { MAX_BODY_BYTES, parseChanges, type Changes } from "./changes.ts";
import { today } from "./days.ts";
import type { Env } from "./env.ts";
import { badRequest, failure, notFound, tooLarge, unavailable } from "./http.ts";

const MAX_RECORD_BYTES = 32 * 1024;
const MAX_ACCOUNT_RECORDS = 20_000;

/** The request's records as rows. ?1 is the records as one JSON array. */
const INCOMING = `WITH incoming AS (
  SELECT key AS position, value ->> 'collection' AS collection_id, value ->> 'id' AS record_id,
         value ->> 'kind' AS kind, value ->> 'base' AS base, json_extract(value, '$.contents') AS contents
  FROM json_each(?1)
)`;

/**
 * The records that differ from what's stored. A repeated save finds none, which is why it changes nothing and
 * isn't refused for being based on the version before its own change.
 */
const CHANGED = `${INCOMING}, changed AS (
  SELECT i.*, r.change_number AS current FROM incoming AS i
  LEFT JOIN records AS r USING (collection_id, record_id)
  WHERE r.record_id IS NULL OR r.contents IS NOT i.contents OR r.kind IS NOT i.kind
)`;

/** POST /v1/changes: saves every record in one transaction, or none. */
export async function saveChanges(request: Request, env: Env): Promise<Response> {
  const writer = await activeWriter(request, env);
  if (writer instanceof Response) return writer;
  if (Number(request.headers.get("Content-Length") ?? 0) > MAX_BODY_BYTES) return tooLarge();
  const body = await request.text();
  if (new TextEncoder().encode(body).length > MAX_BODY_BYTES) return tooLarge();
  const changes = parseChanges(body);
  if (changes === "too_large") return tooLarge();
  if (!changes) return badRequest();

  const records = JSON.stringify(changes.records);
  const refusal = await refuse(env.DB, writer, changes, records);
  if (refusal) return refusal;
  try {
    return await write(env.DB, writer, changes, records);
  } catch (error) {
    // Something changed between the checks and the write. Say what, as if it had been there all along.
    const active = await activePhone(env.DB, writer.accountId);
    if (active?.phone_id !== writer.phone) return notActive(active?.model);
    const late = await refuse(env.DB, writer, changes, records);
    if (late) return late;
    console.error("Saving failed:", error instanceof Error ? error.name : "unknown");
    return unavailable();
  }
}

/** Why the changes can't be saved, or null when they can. */
async function refuse(db: D1Database, writer: Writer, changes: Changes, records: string): Promise<Response | null> {
  const { results: stored } = await db
    .prepare(
      `SELECT c.format_version AS formatVersion, c.id FROM collections AS c
       JOIN memberships AS m ON m.collection_id = c.id
       WHERE m.account_id = ?1 AND c.id IN (SELECT value ->> 'id' FROM json_each(?2))`,
    )
    .bind(writer.accountId, JSON.stringify(changes.collections))
    .all<{ id: string; formatVersion: number }>();
  if (stored.length !== changes.collections.length) return notFound();
  const versions = new Map(stored.map((row) => [row.id, row.formatVersion]));
  if (changes.collections.some(({ id, formatVersion }) => formatVersion < (versions.get(id) ?? 0))) {
    return failure(409, "newer_format");
  }

  const oversized = await db
    .prepare(`${INCOMING} SELECT 1 FROM incoming WHERE length(CAST(contents AS BLOB)) > ?2 LIMIT 1`)
    .bind(records, MAX_RECORD_BYTES)
    .first();
  if (oversized) return tooLarge();

  const { results: outdated } = await db
    .prepare(
      `${CHANGED} SELECT collection_id AS collection, record_id AS id, current AS change
       FROM changed WHERE current > base`,
    )
    .bind(records)
    .all();
  if (outdated.length) return failure(409, "old_version", { records: outdated });

  const total = await db
    .prepare(
      `${CHANGED} SELECT
         (SELECT COUNT(*) FROM records JOIN memberships USING (collection_id) WHERE account_id = ?2)
         + (SELECT COUNT(*) FROM changed WHERE current IS NULL) AS total`,
    )
    .bind(records, writer.accountId)
    .first<number>("total");
  return (total ?? 0) > MAX_ACCOUNT_RECORDS ? failure(409, "too_many_records") : null;
}

async function write(db: D1Database, writer: Writer, changes: Changes, records: string): Promise<Response> {
  const collections = JSON.stringify(changes.collections);
  const now = new Date().toISOString();
  const results = await db.batch([
    // Inserting a row with no collection ID fails, which rolls the whole batch back. It happens only if another
    // phone took over, or a record changed, since the checks.
    db
      .prepare(
        `${CHANGED} INSERT INTO records (collection_id)
         SELECT NULL WHERE EXISTS (SELECT 1 FROM changed WHERE current > base)
           OR NOT EXISTS (SELECT 1 FROM devices WHERE phone_id = ?2 AND account_id = ?3 AND is_active = 1)`,
      )
      .bind(records, writer.phone, writer.accountId),
    db
      .prepare(
        `${CHANGED} INSERT INTO record_history
           (collection_id, record_id, kind, contents, change_number, replaced_day)
         SELECT collection_id, record_id, r.kind, r.contents, r.change_number, ?2
         FROM changed JOIN records AS r USING (collection_id, record_id)`,
      )
      .bind(records, today()),
    db
      .prepare(
        `${CHANGED} INSERT INTO records (collection_id, record_id, kind, contents, change_number)
         SELECT collection_id, record_id, changed.kind, contents,
                c.last_change + ROW_NUMBER() OVER (PARTITION BY collection_id ORDER BY position)
         FROM changed JOIN collections AS c ON c.id = changed.collection_id
         WHERE true
         ON CONFLICT (collection_id, record_id) DO UPDATE SET
           kind = excluded.kind, contents = excluded.contents, change_number = excluded.change_number`,
      )
      .bind(records),
    db
      .prepare(
        `WITH sent AS (
           SELECT value ->> 'id' AS id, value ->> 'formatVersion' AS format_version,
                  value ->> 'isComplete' AS is_complete
           FROM json_each(?1)
         ), saved AS (
           SELECT sent.*, COALESCE((SELECT MAX(change_number) FROM records WHERE collection_id = sent.id), 0) AS latest
           FROM sent
         )
         UPDATE collections SET
           last_saved_at = CASE
             WHEN saved.latest > collections.last_change OR saved.is_complete > collections.is_ready THEN ?2
             ELSE collections.last_saved_at END,
           last_change = MAX(collections.last_change, saved.latest),
           format_version = saved.format_version,
           is_ready = MAX(collections.is_ready, saved.is_complete)
         FROM saved WHERE collections.id = saved.id`,
      )
      .bind(collections, now),
    db.prepare("UPDATE devices SET last_seen_day = ? WHERE phone_id = ?").bind(today(), writer.phone),
    db
      .prepare(
        `${INCOMING} SELECT collection_id AS collection, record_id AS id, r.change_number AS change
         FROM incoming JOIN records AS r USING (collection_id, record_id) ORDER BY position`,
      )
      .bind(records),
  ]);
  return Response.json({ saved: results.at(-1)?.results });
}
