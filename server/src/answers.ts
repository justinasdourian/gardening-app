import type { Answer } from "./answer.ts";
import { daysBefore } from "./days.ts";
import { PROMPT_VERSION } from "./prompt.ts";
import type { Question } from "./question.ts";

export const ANSWER_LIFETIME_DAYS = 365;

interface AnswerRow {
  is_crop: number;
  days_to_harvest: number;
  thin_at_days: number | null;
  fertilize_start_days: number | null;
  fertilize_every_days: number | null;
}

export async function findAnswer(db: D1Database, question: Question, day: string): Promise<Answer | null> {
  const row = await db
    .prepare(
      `SELECT * FROM answers
       WHERE crop = ? AND variety = ? AND sowing = ? AND zone = ? AND prompt_version = ? AND created_day > ?`,
    )
    .bind(...key(question), daysBefore(day, ANSWER_LIFETIME_DAYS))
    .first<AnswerRow>();
  if (!row) return null;
  if (!row.is_crop) return { isCrop: false };
  return {
    isCrop: true,
    timing: {
      daysToHarvest: row.days_to_harvest,
      thinAtDays: row.thin_at_days,
      fertilizeStartDays: row.fertilize_start_days,
      fertilizeEveryDays: row.fertilize_every_days,
    },
  };
}

export async function saveAnswer(db: D1Database, question: Question, answer: Answer, day: string): Promise<void> {
  const timing = answer.isCrop ? answer.timing : null;
  await db
    .prepare(
      `INSERT OR REPLACE INTO answers
         (crop, variety, sowing, zone, prompt_version, is_crop,
          days_to_harvest, thin_at_days, fertilize_start_days, fertilize_every_days, created_day)
       VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)`,
    )
    .bind(
      ...key(question),
      answer.isCrop ? 1 : 0,
      timing?.daysToHarvest ?? null,
      timing?.thinAtDays ?? null,
      timing?.fertilizeStartDays ?? null,
      timing?.fertilizeEveryDays ?? null,
      day,
    )
    .run();
}

function key({ crop, variety, sowing, zone }: Question) {
  return [crop, variety, sowing, zone, PROMPT_VERSION] as const;
}
