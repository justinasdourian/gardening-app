import { NANO_USD_PER_USD } from "./usage.ts";

export interface PersonUsage {
  personId: string;
  kind: string;
  suggestions: number;
  costUsd: number;
  costToDateUsd: number;
  /** Records in her finished collections now, whichever month is shown. Zero without an account. */
  savedRecords: number;
  lastActiveDay: string;
}

/**
 * Everyone who used suggestions in a month (YYYY-MM), and every account that existed by then, most expensive first.
 * An account is shown by its Firebase ID.
 */
export async function monthUsage(db: D1Database, month: string): Promise<PersonUsage[]> {
  const { results } = await db
    .prepare(
      `WITH people AS (
         SELECT person_id, person_kind, SUM(suggestions) AS suggestions, SUM(cost_nano_usd) AS cost
         FROM usage WHERE substr(day, 1, 7) = ?1
         GROUP BY person_id
         UNION ALL
         SELECT id, 'account', 0, 0 FROM accounts
         WHERE substr(created_day, 1, 7) <= ?1
           AND id NOT IN (SELECT person_id FROM usage WHERE substr(day, 1, 7) = ?1)
       )
       SELECT COALESCE(a.firebase_id, p.person_id) AS shown_id, p.person_kind, p.suggestions, p.cost,
         (SELECT COALESCE(SUM(cost_nano_usd), 0) FROM usage WHERE person_id = p.person_id) AS cost_to_date,
         (SELECT COUNT(*) FROM memberships AS m
            JOIN collections AS c ON c.id = m.collection_id AND c.is_ready = 1 AND m.role IN ('owner', 'editor')
            JOIN records AS r ON r.collection_id = c.id AND r.contents IS NOT NULL
          WHERE m.account_id = p.person_id) AS saved_records,
         (SELECT MAX(day) FROM (
            SELECT MAX(day) AS day FROM usage WHERE person_id = p.person_id
            UNION ALL SELECT MAX(last_seen_day) FROM devices WHERE account_id = p.person_id
            UNION ALL SELECT a.created_day
          )) AS last_day
       FROM people AS p LEFT JOIN accounts AS a ON a.id = p.person_id
       ORDER BY cost DESC, suggestions DESC, saved_records DESC, shown_id`,
    )
    .bind(month)
    .all<Record<string, string | number>>();
  return results.map((row) => ({
    personId: String(row.shown_id),
    kind: String(row.person_kind),
    suggestions: Number(row.suggestions),
    costUsd: Number(row.cost) / NANO_USD_PER_USD,
    costToDateUsd: Number(row.cost_to_date) / NANO_USD_PER_USD,
    savedRecords: Number(row.saved_records),
    lastActiveDay: String(row.last_day),
  }));
}
