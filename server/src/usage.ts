import type { Tokens } from "./claude.ts";

/** Claude Haiku 5.5's price per token, in billionths of a dollar, so that costs add up exactly. */
const NANO_USD_PER_INPUT_TOKEN = 100;
const NANO_USD_PER_OUTPUT_TOKEN = 500;
export const NANO_USD_PER_USD = 1_000_000_000;

export function costNanoUsd(tokens: Tokens): number {
  return tokens.input * NANO_USD_PER_INPUT_TOKEN + tokens.output * NANO_USD_PER_OUTPUT_TOKEN;
}

export interface UsageChange {
  suggestions?: number;
  newAnswers?: number;
  limitStops?: number;
  tokens?: Tokens;
}

/** Who usage belongs to: an account when the request is signed in, and otherwise the phone. */
export interface Person {
  id: string;
  kind: "phone" | "account";
}

export async function recordUsage(db: D1Database, person: Person, day: string, change: UsageChange): Promise<void> {
  const tokens = change.tokens ?? { input: 0, output: 0 };
  await db
    .prepare(
      `INSERT INTO usage
         (person_id, day, person_kind, suggestions, new_answers, limit_stops,
          input_tokens, output_tokens, cost_nano_usd)
       VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
       ON CONFLICT (person_id, day) DO UPDATE SET
         suggestions = suggestions + excluded.suggestions,
         new_answers = new_answers + excluded.new_answers,
         limit_stops = limit_stops + excluded.limit_stops,
         input_tokens = input_tokens + excluded.input_tokens,
         output_tokens = output_tokens + excluded.output_tokens,
         cost_nano_usd = cost_nano_usd + excluded.cost_nano_usd`,
    )
    .bind(
      person.id,
      day,
      person.kind,
      change.suggestions ?? 0,
      change.newAnswers ?? 0,
      change.limitStops ?? 0,
      tokens.input,
      tokens.output,
      costNanoUsd(tokens),
    )
    .run();
}

export async function seeDevice(db: D1Database, phoneId: string, day: string): Promise<void> {
  await db
    .prepare(
      `INSERT INTO devices (phone_id, first_seen_day, last_seen_day) VALUES (?1, ?2, ?2)
       ON CONFLICT (phone_id) DO UPDATE SET last_seen_day = ?2`,
    )
    .bind(phoneId, day)
    .run();
}

/** What one person, or everyone when there's no ID, has cost on a day. */
export async function spentNanoUsd(db: D1Database, day: string, personId?: string): Promise<number> {
  const sum = "SELECT COALESCE(SUM(cost_nano_usd), 0) AS spent FROM usage WHERE day = ?";
  const statement =
    personId === undefined
      ? db.prepare(sum).bind(day)
      : db.prepare(`${sum} AND person_id = ?`).bind(day, personId);
  return (await statement.first<number>("spent")) ?? 0;
}
