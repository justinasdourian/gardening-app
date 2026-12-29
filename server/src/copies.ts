import { today } from "./days.ts";

/**
 * Freezes one copy of each collection for the accounts that are losing it, however many they are. The copy keeps the
 * record IDs, which contents refer to each other by. Each phone gives them new ones as it saves the copy as its own.
 * The statements are a fixed number, because a Worker may only run 50.
 */
export function freezeCopies(db: D1Database, sources: string[], accounts: string[]): D1PreparedStatement[] {
  if (!sources.length || !accounts.length) return [];
  const pairs = JSON.stringify(sources.map((source) => ({ source, copy: crypto.randomUUID() })));
  const incoming = `WITH pairs AS (
    SELECT value ->> 'source' AS source, value ->> 'copy' AS copy FROM json_each(?1)
  )`;
  return [
    db
      .prepare(
        `${incoming} INSERT INTO collections
           (id, kind, format_version, last_change, is_ready, created_day, last_saved_at, copy_of)
         SELECT copy, c.kind, c.format_version,
                COALESCE((SELECT MAX(change_number) FROM records
                          WHERE collection_id = c.id AND contents IS NOT NULL), 0),
                1, ?2, c.last_saved_at, c.id
         FROM pairs JOIN collections AS c ON c.id = pairs.source`,
      )
      .bind(pairs, today()),
    db
      .prepare(
        `${incoming} INSERT INTO records (collection_id, record_id, kind, contents, change_number, changed_by)
         SELECT copy, r.record_id, r.kind, r.contents, r.change_number, r.changed_by
         FROM pairs JOIN records AS r ON r.collection_id = pairs.source
         WHERE r.contents IS NOT NULL`,
      )
      .bind(pairs),
    db
      .prepare(
        `${incoming} INSERT INTO memberships (account_id, collection_id, role)
         SELECT a.value, copy, 'copy' FROM pairs CROSS JOIN json_each(?2) AS a`,
      )
      .bind(pairs, JSON.stringify(accounts)),
  ];
}
