import { NANO_USD_PER_USD } from "./usage.ts";

export interface PersonUsage {
  personId: string;
  kind: string;
  suggestions: number;
  costUsd: number;
  costToDateUsd: number;
  lastActiveDay: string;
}

/** Everyone who used suggestions in a month (YYYY-MM), most expensive first. */
export async function monthUsage(db: D1Database, month: string): Promise<PersonUsage[]> {
  const { results } = await db
    .prepare(
      `SELECT person_id, person_kind, SUM(suggestions) AS suggestions, SUM(cost_nano_usd) AS cost,
              (SELECT SUM(cost_nano_usd) FROM usage AS every WHERE every.person_id = usage.person_id) AS cost_to_date,
              (SELECT MAX(day) FROM usage AS every WHERE every.person_id = usage.person_id) AS last_day
       FROM usage WHERE substr(day, 1, 7) = ?
       GROUP BY person_id
       ORDER BY cost DESC, suggestions DESC, person_id`,
    )
    .bind(month)
    .all<Record<string, string | number>>();
  return results.map((row) => ({
    personId: String(row.person_id),
    kind: String(row.person_kind),
    suggestions: Number(row.suggestions),
    costUsd: Number(row.cost) / NANO_USD_PER_USD,
    costToDateUsd: Number(row.cost_to_date) / NANO_USD_PER_USD,
    lastActiveDay: String(row.last_day),
  }));
}
