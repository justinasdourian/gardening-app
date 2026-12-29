import { ANSWER_LIFETIME_DAYS } from "./answers.ts";
import { daysBefore } from "./days.ts";

const NO_ACCOUNT_USAGE_DAYS = 365;

/**
 * The daily job: deletes expired answers, and folds usage without an account that is over 12 months old into totals
 * with no ID. Phones not seen for that long are forgotten.
 */
export async function cleanUp(db: D1Database, day: string): Promise<void> {
  const oldest = daysBefore(day, NO_ACCOUNT_USAGE_DAYS);
  // A batch is one transaction, so usage is never counted twice or lost.
  await db.batch([
    db.prepare("DELETE FROM answers WHERE created_day <= ?").bind(daysBefore(day, ANSWER_LIFETIME_DAYS)),
    db
      .prepare(
        `INSERT INTO usage
         (person_id, day, person_kind, suggestions, new_answers, limit_stops,
          input_tokens, output_tokens, cost_nano_usd)
         SELECT '', day, 'none', SUM(suggestions), SUM(new_answers), SUM(limit_stops),
                SUM(input_tokens), SUM(output_tokens), SUM(cost_nano_usd)
         FROM usage WHERE person_kind = 'phone' AND day < ?
         GROUP BY day
         ON CONFLICT (person_id, day) DO UPDATE SET
           suggestions = suggestions + excluded.suggestions,
           new_answers = new_answers + excluded.new_answers,
           limit_stops = limit_stops + excluded.limit_stops,
           input_tokens = input_tokens + excluded.input_tokens,
           output_tokens = output_tokens + excluded.output_tokens,
           cost_nano_usd = cost_nano_usd + excluded.cost_nano_usd`,
      )
      .bind(oldest),
    db.prepare("DELETE FROM usage WHERE person_kind = 'phone' AND day < ?").bind(oldest),
    db.prepare("DELETE FROM devices WHERE last_seen_day < ?").bind(oldest),
  ]);
}
