import { activePhone, activeWriter, notActive, type Writer } from "./accounts.ts";
import { MAX_BODY_BYTES, parseChanges, type Changes } from "./changes.ts";
import { today } from "./days.ts";
import type { Env } from "./env.ts";
import { badRequest, failure, notFound, tooLarge, unavailable } from "./http.ts";

const MAX_RECORD_BYTES = 32 * 1024;
const MAX_ACCOUNT_RECORDS = 20_000;

/** The save's records as rows. They wait in incoming_save, so every statement reads the one copy we send. */
const INCOMING = `WITH incoming AS (
  SELECT key AS position, value ->> 'collection' AS collection_id, value ->> 'id' AS record_id,
         value ->> 'kind' AS kind, value ->> 'base' AS base, json_extract(value, '$.contents') AS contents
  FROM json_each((SELECT records FROM incoming_save))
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

const IS_OVERSIZED = `length(CAST(contents AS BLOB)) > ${MAX_RECORD_BYTES}`;

/**
 * Whether account ?1 would hold too many records. Counting them reads every one, so it happens only when new ones
 * could go past the limit: a collection never has more records than its last change number.
 */
const IS_OVER_LIMIT = `CASE
  WHEN NOT EXISTS (SELECT 1 FROM changed WHERE current IS NULL) THEN 0
  WHEN (SELECT SUM(last_change) FROM collections AS c JOIN memberships AS m ON m.collection_id = c.id
        WHERE m.account_id = ?1) + (SELECT COUNT(*) FROM changed WHERE current IS NULL) <= ${MAX_ACCOUNT_RECORDS} THEN 0
  ELSE (SELECT COUNT(*) FROM records JOIN memberships USING (collection_id) WHERE account_id = ?1)
       + (SELECT COUNT(*) FROM changed WHERE current IS NULL) > ${MAX_ACCOUNT_RECORDS} END`;

/**
 * POST /v1/changes: saves every record in one transaction, or none. The checks are part of the write, and only a save
 * they stop asks why, so a normal save sends its records to the database once.
 */
export async function saveChanges(request: Request, env: Env): Promise<Response> {
  const writer = await activeWriter(request, env);
  if (writer instanceof Response) return writer;
  if (Number(request.headers.get("Content-Length") ?? 0) > MAX_BODY_BYTES) return tooLarge();
  const body = await request.arrayBuffer();
  if (body.byteLength > MAX_BODY_BYTES) return tooLarge();
  const changes = parseChanges(new TextDecoder().decode(body));
  if (changes === "too_large") return tooLarge();
  if (!changes) return badRequest();

  const records = JSON.stringify(changes.records);
  try {
    const save = changes.isLeftOut ? keepLeftOut : write;
    return await save(env.DB, writer, changes, records);
  } catch (error) {
    // The first statement refused it, which rolled it all back. Find out why.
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
  const [, stored, oversized, outdated, limit] = await db.batch<Record<string, unknown>>([
    db.prepare("INSERT INTO incoming_save (records) VALUES (?)").bind(records),
    db
      .prepare(
        `SELECT c.format_version AS formatVersion, c.id FROM collections AS c
         JOIN memberships AS m ON m.collection_id = c.id
         WHERE m.account_id = ?1 AND c.id IN (SELECT value ->> 'id' FROM json_each(?2))`,
      )
      .bind(writer.accountId, JSON.stringify(changes.collections)),
    db.prepare(`${INCOMING} SELECT 1 FROM incoming WHERE ${IS_OVERSIZED} LIMIT 1`),
    db.prepare(
      `${CHANGED} SELECT collection_id AS collection, record_id AS id, current AS change
       FROM changed WHERE current > base`,
    ),
    db.prepare(`${CHANGED} SELECT ${IS_OVER_LIMIT} AS isOver`).bind(writer.accountId),
    db.prepare("DELETE FROM incoming_save"),
  ]);
  if (stored?.results.length !== changes.collections.length) return notFound();
  const versions = new Map(stored.results.map((row) => [row.id, row.formatVersion as number]));
  if (changes.collections.some(({ id, formatVersion }) => formatVersion < (versions.get(id) ?? 0))) {
    return failure(409, "newer_format");
  }
  if (oversized?.results.length) return tooLarge();
  if (!changes.isLeftOut && outdated?.results.length) {
    return failure(409, "old_version", { records: outdated.results });
  }
  return limit?.results[0]?.isOver ? failure(409, "too_many_records") : null;
}

/**
 * A statement that fails, and so rolls its whole batch back, when the save isn't allowed: [refuse] then says why.
 * Inserting a row with no collection ID is what fails. [isOutdated] is the check on the records' versions.
 */
function guard(db: D1Database, writer: Writer, collections: string, isOutdated: string): D1PreparedStatement {
  return db
    .prepare(
      `${CHANGED} INSERT INTO records (collection_id)
       SELECT NULL WHERE ${isOutdated}
         OR EXISTS (SELECT 1 FROM incoming WHERE ${IS_OVERSIZED})
         OR ${IS_OVER_LIMIT}
         OR NOT EXISTS (SELECT 1 FROM devices WHERE phone_id = ?2 AND account_id = ?1 AND is_active = 1)
         OR EXISTS (
           SELECT 1 FROM json_each(?3) AS sent WHERE NOT EXISTS (
             SELECT 1 FROM collections AS c JOIN memberships AS m ON m.collection_id = c.id
             WHERE c.id = sent.value ->> 'id' AND m.account_id = ?1
               AND c.format_version <= sent.value ->> 'formatVersion'))`,
    )
    .bind(writer.accountId, writer.phone, collections);
}

async function write(db: D1Database, writer: Writer, changes: Changes, records: string): Promise<Response> {
  const collections = JSON.stringify(changes.collections);
  const now = new Date().toISOString();
  const results = await db.batch([
    db.prepare("INSERT INTO incoming_save (records) VALUES (?)").bind(records),
    guard(db, writer, collections, "EXISTS (SELECT 1 FROM changed WHERE current > base)"),
    db
      .prepare(
        `${CHANGED} INSERT INTO record_history
           (collection_id, record_id, kind, contents, change_number, replaced_day)
         SELECT collection_id, record_id, r.kind, r.contents, r.change_number, ?1
         FROM changed JOIN records AS r USING (collection_id, record_id)`,
      )
      .bind(today()),
    db
      .prepare(
        `${CHANGED} INSERT INTO records (collection_id, record_id, kind, contents, change_number)
         SELECT collection_id, record_id, changed.kind, contents,
                c.last_change + ROW_NUMBER() OVER (PARTITION BY collection_id ORDER BY position)
         FROM changed JOIN collections AS c ON c.id = changed.collection_id
         WHERE true
         ON CONFLICT (collection_id, record_id) DO UPDATE SET
           kind = excluded.kind, contents = excluded.contents, change_number = excluded.change_number`,
      ),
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
      ),
    db.prepare("DELETE FROM incoming_save"),
  ]);
  return Response.json({ saved: results.at(-2)?.results });
}

/**
 * Keeps what a phone is giving up, out of every garden. A record the collection never had is added already deleted,
 * taking the next change number like any other, so its contents stay as long as other deleted records. No record's
 * version is checked, and sending the same one twice adds nothing.
 */
async function keepLeftOut(db: D1Database, writer: Writer, changes: Changes, records: string): Promise<Response> {
  const collections = JSON.stringify(changes.collections);
  await db.batch([
    db.prepare("INSERT INTO incoming_save (records) VALUES (?)").bind(records),
    guard(db, writer, collections, "0"),
    db.prepare(
      `${INCOMING} INSERT INTO records (collection_id, record_id, kind, contents, change_number)
       SELECT collection_id, record_id, incoming.kind, NULL,
              c.last_change + ROW_NUMBER() OVER (PARTITION BY collection_id ORDER BY position)
       FROM incoming JOIN collections AS c ON c.id = incoming.collection_id
       WHERE contents IS NOT NULL
       ON CONFLICT (collection_id, record_id) DO NOTHING`,
    ),
    db
      .prepare(
        `${INCOMING} INSERT INTO record_history
           (collection_id, record_id, kind, contents, change_number, replaced_day, is_left_out)
         SELECT collection_id, record_id, i.kind, i.contents, r.change_number, ?1, 1
         FROM incoming AS i JOIN records AS r USING (collection_id, record_id)
         WHERE i.contents IS NOT NULL AND NOT EXISTS (
           SELECT 1 FROM record_history AS h
           WHERE h.collection_id = i.collection_id AND h.record_id = i.record_id
             AND h.is_left_out = 1 AND h.contents IS i.contents)`,
      )
      .bind(today()),
    db
      .prepare(
        `UPDATE collections SET last_change = MAX(last_change,
           COALESCE((SELECT MAX(change_number) FROM records WHERE collection_id = collections.id), 0))
         WHERE id IN (SELECT value ->> 'id' FROM json_each(?1))`,
      )
      .bind(collections),
    db.prepare("DELETE FROM incoming_save"),
  ]);
  return Response.json({ saved: [] });
}
