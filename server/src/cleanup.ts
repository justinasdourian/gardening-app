import { ANSWER_LIFETIME_DAYS } from "./answers.ts";
import { daysBefore } from "./days.ts";

const NO_ACCOUNT_USAGE_DAYS = 365;
const HISTORY_DAYS = 30;
const UNFINISHED_UPLOAD_DAYS = 7;

/**
 * The daily job: deletes expired answers, history over 30 days old and first uploads left unfinished for a week,
 * and folds usage without an account that is over 12 months old into totals with no ID. Phones without an account
 * that haven't been seen for that long are forgotten. What a deleted record last held, and what a phone gave up that isn't
 * in a garden, stay until the account is
 * deleted, so we can bring it back (docs/decisions/server.md, "Deleted items stay recoverable").
 */
export async function cleanUp(db: D1Database, day: string): Promise<void> {
  const oldest = daysBefore(day, NO_ACCOUNT_USAGE_DAYS);
  const unfinished = "(SELECT id FROM collections WHERE is_ready = 0 AND created_day < ?)";
  const abandoned = daysBefore(day, UNFINISHED_UPLOAD_DAYS);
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
    // An account's phones stay: forgetting one would sign out a gardener who took a year off.
    db.prepare("DELETE FROM devices WHERE last_seen_day < ? AND account_id IS NULL").bind(oldest),
    db
      .prepare(
        `DELETE FROM record_history AS old WHERE replaced_day < ?
         AND NOT (is_left_out = 1 AND NOT EXISTS (
           SELECT 1 FROM records AS r
           WHERE r.collection_id = old.collection_id AND r.record_id = old.record_id AND r.contents IS NOT NULL))
         AND NOT (
           EXISTS (SELECT 1 FROM records AS r
                   WHERE r.collection_id = old.collection_id AND r.record_id = old.record_id AND r.contents IS NULL)
           AND change_number =
             (SELECT MAX(h.change_number) FROM record_history AS h
              WHERE h.collection_id = old.collection_id AND h.record_id = old.record_id
                AND h.contents IS NOT NULL AND h.is_left_out = 0))`,
      )
      .bind(daysBefore(day, HISTORY_DAYS)),
    db.prepare(`DELETE FROM records WHERE collection_id IN ${unfinished}`).bind(abandoned),
    db.prepare(`DELETE FROM record_history WHERE collection_id IN ${unfinished}`).bind(abandoned),
    db.prepare(`DELETE FROM memberships WHERE collection_id IN ${unfinished}`).bind(abandoned),
    db.prepare("DELETE FROM collections WHERE is_ready = 0 AND created_day < ?").bind(abandoned),
  ]);
}
