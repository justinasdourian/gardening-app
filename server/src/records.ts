import { activePhone, activeWriter, notActive, type Writer } from "./accounts.ts";
import { MAX_BODY_BYTES, MAX_RECORDS, parseChanges, type Changes } from "./changes.ts";
import { today } from "./days.ts";
import type { Env } from "./env.ts";
import { badRequest, failure, notFound, tooLarge, unavailable } from "./http.ts";
import { ownerOnly } from "./membership.ts";
import { CAN_CHANGE } from "./roles.ts";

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

/** Holds for a household collection the phone hasn't seen all of. ?3 is the account and ?4 the listed collections. */
const UNSEEN = `FROM collections AS h
  JOIN memberships AS m ON m.collection_id = h.id AND m.account_id = ?3 AND m.role IN ${CAN_CHANGE}
  LEFT JOIN json_each(?4) AS s ON s.value ->> 'id' = h.id
  WHERE h.household_id IS NOT NULL AND h.last_change > COALESCE(s.value ->> 'seen', -1)`;

/** Holds when a change is to a shared garden or seed list. */
const TOUCHES_HOUSEHOLD = `EXISTS (SELECT 1 FROM changed JOIN collections AS c ON c.id = changed.collection_id
  WHERE c.household_id IS NOT NULL)`;

/**
 * A change only a household's owner may make: removing a shared garden, by deleting it, marking it removed or
 * turning its record into something else. ?3 is the account.
 */
const OWNERS_CHANGE = `FROM changed AS i
  JOIN collections AS c ON c.id = i.collection_id AND c.household_id IS NOT NULL
  JOIN memberships AS m ON m.collection_id = c.id AND m.account_id = ?3 AND m.role <> 'owner'
  LEFT JOIN records AS r ON r.collection_id = i.collection_id AND r.record_id = i.record_id
  WHERE (i.kind = 'garden' OR r.kind = 'garden')
    AND (i.contents IS NULL OR i.kind <> 'garden' AND r.kind = 'garden'
         OR json_extract(i.contents, '$.removedDate') IS NOT json_extract(r.contents, '$.removedDate'))`;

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
  const collections = JSON.stringify(changes.collections);
  const { results: stored } = await db
    .prepare(
      `SELECT c.format_version AS formatVersion, c.id, c.household_id AS householdId FROM collections AS c
       JOIN memberships AS m ON m.collection_id = c.id
       WHERE m.account_id = ?1 AND m.role IN ${CAN_CHANGE} AND c.id IN (SELECT value ->> 'id' FROM json_each(?2))`,
    )
    .bind(writer.accountId, collections)
    .all<{ id: string; formatVersion: number; householdId: string | null }>();
  if (stored.length !== changes.collections.length) return notFound();
  const versions = new Map(stored.map((row) => [row.id, row.formatVersion]));
  if (changes.collections.some(({ id, formatVersion }) => formatVersion < (versions.get(id) ?? 0))) {
    return failure(409, "newer_format");
  }
  const shared = new Set(stored.filter((row) => row.householdId).map((row) => row.id));
  if (changes.records.length > MAX_RECORDS && !changes.records.some((record) => shared.has(record.collection))) {
    return tooLarge();
  }

  const oversized = await db
    .prepare(`${INCOMING} SELECT 1 FROM incoming WHERE length(CAST(contents AS BLOB)) > ?2 LIMIT 1`)
    .bind(records, MAX_RECORD_BYTES)
    .first();
  if (oversized) return tooLarge();

  const behind = await behindCollections(db, writer, records, collections);
  if (behind.length) return failure(409, "behind", { collections: behind });

  const forOwner = await db
    .prepare(`${CHANGED} SELECT 1 ${OWNERS_CHANGE.replaceAll("?3", "?2")} LIMIT 1`)
    .bind(records, writer.accountId)
    .first();
  if (forOwner) return ownerOnly();

  const { results: outdated } = await db
    .prepare(
      `${CHANGED} SELECT collection_id AS collection, record_id AS id, current AS change
       FROM changed WHERE current > base`,
    )
    .bind(records)
    .all();
  if (outdated.length) return failure(409, "old_version", { records: outdated });

  return (await isOverLimit(db, writer, records)) ? failure(409, "too_many_records") : null;
}

/**
 * The household collections that have changed since the phone last looked, when this save would change one. A repeat
 * of a save that went through changes nothing, so it isn't refused.
 */
async function behindCollections(db: D1Database, writer: Writer, records: string, collections: string) {
  const unseen = UNSEEN.replace("?3", "?2").replace("?4", "?3");
  const { results } = await db
    .prepare(`${CHANGED} SELECT h.id, h.last_change AS lastChange ${unseen} AND ${TOUCHES_HOUSEHOLD}`)
    .bind(records, writer.accountId, collections)
    .all();
  return results;
}

/** Her own gardens count toward her limit, and a household's toward the household's. */
async function isOverLimit(db: D1Database, writer: Writer, records: string): Promise<boolean> {
  const { results } = await db
    .prepare(
      `${CHANGED}, groups AS (
         SELECT DISTINCT c.household_id AS household FROM changed JOIN collections AS c ON c.id = changed.collection_id
       )
       SELECT
         (SELECT COUNT(*) FROM records AS r
            JOIN collections AS c ON c.id = r.collection_id
            JOIN memberships AS m ON m.collection_id = c.id AND m.account_id = ?2 AND m.role IN ${CAN_CHANGE}
          WHERE c.household_id IS groups.household)
         + (SELECT COUNT(*) FROM changed JOIN collections AS c ON c.id = changed.collection_id
            WHERE changed.current IS NULL AND c.household_id IS groups.household) AS total
       FROM groups`,
    )
    .bind(records, writer.accountId)
    .all<{ total: number }>();
  return results.some(({ total }) => total > MAX_ACCOUNT_RECORDS);
}

async function write(db: D1Database, writer: Writer, changes: Changes, records: string): Promise<Response> {
  const collections = JSON.stringify(changes.collections);
  const now = new Date().toISOString();
  const results = await db.batch<Record<string, unknown>>([
    // Inserting a row with no collection ID fails, which rolls the whole batch back. It happens only if something
    // the checks looked at changed since.
    db
      .prepare(
        `${CHANGED} INSERT INTO records (collection_id)
         SELECT NULL WHERE EXISTS (SELECT 1 FROM changed WHERE current > base)
           OR NOT EXISTS (SELECT 1 FROM devices WHERE phone_id = ?2 AND account_id = ?3 AND is_active = 1)
           OR (SELECT COUNT(*) FROM memberships WHERE account_id = ?3 AND role IN ${CAN_CHANGE}
                 AND collection_id IN (SELECT value ->> 'id' FROM json_each(?4))) <> json_array_length(?4)
           OR (${TOUCHES_HOUSEHOLD} AND EXISTS (SELECT 1 ${UNSEEN}))
           OR EXISTS (SELECT 1 ${OWNERS_CHANGE})`,
      )
      .bind(records, writer.phone, writer.accountId, collections),
    // Asked before writing, because afterwards nothing differs from what's stored.
    db.prepare(`${CHANGED} SELECT ${TOUCHES_HOUSEHOLD} AS changesShared`).bind(records),
    db
      .prepare(
        `${CHANGED} INSERT INTO record_history
           (collection_id, record_id, kind, contents, change_number, replaced_day, changed_by)
         SELECT collection_id, record_id, r.kind, r.contents, r.change_number, ?2, r.changed_by
         FROM changed JOIN records AS r USING (collection_id, record_id)`,
      )
      .bind(records, today()),
    db
      .prepare(
        `${CHANGED} INSERT INTO records (collection_id, record_id, kind, contents, change_number, changed_by)
         SELECT collection_id, record_id, changed.kind, contents,
                c.last_change + ROW_NUMBER() OVER (PARTITION BY collection_id ORDER BY position),
                (SELECT id FROM household_members
                 WHERE account_id = ?2 AND left_day IS NULL AND household_id = c.household_id)
         FROM changed JOIN collections AS c ON c.id = changed.collection_id
         WHERE true
         ON CONFLICT (collection_id, record_id) DO UPDATE SET
           kind = excluded.kind, contents = excluded.contents, change_number = excluded.change_number,
           changed_by = excluded.changed_by`,
      )
      .bind(records, writer.accountId),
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
           format_version = CASE
             WHEN saved.latest > collections.last_change OR saved.is_complete > collections.is_ready
             THEN MAX(collections.format_version, saved.format_version)
             ELSE collections.format_version END,
           is_ready = MAX(collections.is_ready, saved.is_complete)
         FROM saved WHERE collections.id = saved.id`,
      )
      .bind(collections, now),
    db.prepare("UPDATE devices SET last_seen_day = ? WHERE phone_id = ?").bind(today(), writer.phone),
    db
      .prepare(
        `SELECT id, last_change AS lastChange FROM collections
         WHERE household_id IS NOT NULL AND id IN (SELECT value ->> 'id' FROM json_each(?))`,
      )
      .bind(collections),
    db
      .prepare(
        `${INCOMING} SELECT collection_id AS collection, record_id AS id, r.change_number AS change
         FROM incoming JOIN records AS r USING (collection_id, record_id) ORDER BY position`,
      )
      .bind(records),
  ]);
  const changesShared = results[1]?.results[0]?.changesShared === 1;
  const shared = seenNow(changes, (results.at(-2)?.results ?? []) as unknown as SharedCollection[], changesShared);
  return Response.json({ saved: results.at(-1)?.results, ...(shared.length && { collections: shared }) });
}

interface SharedCollection {
  id: string;
  lastChange: number;
}

/**
 * The last change the phone has now seen in each shared collection. Only a save that changes something shared is
 * checked for being up to date. Any other, a repeat included, leaves the phone where it said it was.
 */
function seenNow(changes: Changes, stored: SharedCollection[], changesShared: boolean): SharedCollection[] {
  if (changesShared) return stored;
  const seen = new Map(changes.collections.map((collection) => [collection.id, collection.seen]));
  return stored.flatMap(({ id }) => {
    const lastChange = seen.get(id) ?? null;
    return lastChange === null ? [] : [{ id, lastChange }];
  });
}
