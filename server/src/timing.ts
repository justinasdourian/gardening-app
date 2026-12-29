import type { Answer } from "./answer.ts";
import { findAccount } from "./accounts.ts";
import { findAnswer, saveAnswer } from "./answers.ts";
import { signIn } from "./auth.ts";
import { askClaude, type Reply } from "./claude.ts";
import { today } from "./days.ts";
import type { Env } from "./env.ts";
import { badRequest, failure, unavailable } from "./http.ts";
import type { Question } from "./question.ts";
import { parseRequest } from "./request.ts";
import { NANO_USD_PER_USD, recordUsage, seeDevice, spentNanoUsd, type Person } from "./usage.ts";

/** POST /v1/timing. */
export async function handleTiming(request: Request, env: Env): Promise<Response> {
  const connection = request.headers.get("CF-Connecting-IP") ?? "unknown";
  if (!(await env.CONNECTION_LIMIT.limit({ key: connection })).success) return unavailable();

  const parsed = parseRequest(await request.text());
  if (!parsed) return badRequest();

  const day = today();
  await seeDevice(env.DB, parsed.phoneId, day);
  const saved = await findAnswer(env.DB, parsed.question, day);
  const person = await personFor(request, env, parsed.phoneId);
  if (!saved) return askForAnswer(env, parsed.question, person, day);
  if (saved.isCrop) await recordUsage(env.DB, person, day, { suggestions: 1 });
  return reply(saved);
}

/** A missing, bad or expired token counts toward the phone: signing in never blocks a suggestion. */
async function personFor(request: Request, env: Env, phoneId: string): Promise<Person> {
  const who = request.headers.has("Authorization") ? await signIn(request, env) : null;
  const accountId = who && !(who instanceof Response) ? await findAccount(env.DB, who.firebaseId) : null;
  return accountId ? { id: accountId, kind: "account" } : { id: phoneId, kind: "phone" };
}

async function askForAnswer(env: Env, question: Question, person: Person, day: string): Promise<Response> {
  if (!env.ANTHROPIC_API_KEY) return unavailable();
  if ((await spentNanoUsd(env.DB, day, person.id)) >= limit(env.PERSON_DAILY_LIMIT_USD)) {
    await recordUsage(env.DB, person, day, { limitStops: 1 });
    return failure(429, "daily_limit");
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
  await recordUsage(env.DB, person, day, {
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
  return answer.isCrop ? Response.json(answer.timing) : failure(422, "not_a_crop");
}
