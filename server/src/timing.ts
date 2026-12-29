import type { Answer } from "./answer.ts";
import { findAnswer, saveAnswer } from "./answers.ts";
import { askClaude, type Reply } from "./claude.ts";
import { today } from "./days.ts";
import type { Env } from "./env.ts";
import { parseRequest, type TimingRequest } from "./request.ts";
import { NANO_USD_PER_USD, recordUsage, seeDevice, spentNanoUsd } from "./usage.ts";

/** POST /v1/timing. */
export async function handleTiming(request: Request, env: Env): Promise<Response> {
  const connection = request.headers.get("CF-Connecting-IP") ?? "unknown";
  if (!(await env.CONNECTION_LIMIT.limit({ key: connection })).success) return unavailable();

  const parsed = parseRequest(await request.text());
  if (!parsed) return error(400, "bad_request");

  const day = today();
  await seeDevice(env.DB, parsed.phoneId, day);
  const saved = await findAnswer(env.DB, parsed.question, day);
  if (!saved) return askForAnswer(env, parsed, day);
  if (saved.isCrop) await recordUsage(env.DB, parsed.phoneId, day, { suggestions: 1 });
  return reply(saved);
}

async function askForAnswer(env: Env, { question, phoneId }: TimingRequest, day: string): Promise<Response> {
  if (!env.ANTHROPIC_API_KEY) return unavailable();
  if ((await spentNanoUsd(env.DB, day, phoneId)) >= limit(env.PERSON_DAILY_LIMIT_USD)) {
    await recordUsage(env.DB, phoneId, day, { limitStops: 1 });
    return error(429, "daily_limit");
  }
  if ((await spentNanoUsd(env.DB, day)) >= limit(env.ALL_DAILY_LIMIT_USD)) return unavailable();

  let claude: Reply;
  try {
    claude = await askClaude(env.ANTHROPIC_API_KEY, question);
  } catch (failure) {
    // The kind of failure only: nothing about what was asked is logged.
    console.error("Claude request failed:", failure instanceof Error ? failure.name : "unknown");
    return unavailable();
  }
  const { answer, tokens } = claude;
  await recordUsage(env.DB, phoneId, day, {
    tokens,
    newAnswers: answer ? 1 : 0,
    suggestions: answer?.isCrop ? 1 : 0,
  });
  if (!answer) return unavailable();
  await saveAnswer(env.DB, question, answer, day);
  return reply(answer);
}

/** A limit that isn't a number allows nothing. */
function limit(usd: string): number {
  const value = Number(usd);
  return Number.isFinite(value) ? value * NANO_USD_PER_USD : 0;
}

function reply(answer: Answer): Response {
  return answer.isCrop ? Response.json(answer.timing) : error(422, "not_a_crop");
}

function unavailable(): Response {
  return error(503, "unavailable");
}

function error(status: number, code: string): Response {
  return Response.json({ error: code }, { status });
}
