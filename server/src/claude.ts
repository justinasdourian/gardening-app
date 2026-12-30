import Anthropic from "@anthropic-ai/sdk";
import { type Answer, checkAnswer } from "./answer.ts";
import { buildPrompt, EFFORT, MODEL, SCHEMA } from "./prompt.ts";
import type { Question } from "./question.ts";

/** The app waits 12 seconds, so the server gives up first. */
export const TIMEOUT_MS = 10_000;

export interface Tokens {
  input: number;
  output: number;
}

export interface Reply {
  /** Null when Claude didn't finish or its numbers failed the checks. The tokens are still billed. */
  answer: Answer | null;
  tokens: Tokens;
}

/** Throws when Claude can't be reached in time. */
export async function askClaude(apiKey: string, question: Question, timeoutMs = TIMEOUT_MS): Promise<Reply> {
  const client = new Anthropic({ apiKey, maxRetries: 1, timeout: timeoutMs });
  const deadline = new AbortController();
  let timer: ReturnType<typeof setTimeout> | undefined;
  // The SDK's wait before a retry ignores the abort signal, so the deadline is also raced.
  const expired = new Promise<never>((_, reject) => {
    timer = setTimeout(() => {
      deadline.abort();
      reject(new Error("Claude took too long"));
    }, timeoutMs);
  });
  const request = client.messages.create(
    {
      model: MODEL,
      max_tokens: 8_000,
      messages: [{ role: "user", content: buildPrompt(question) }],
      output_config: { effort: EFFORT, format: { type: "json_schema", schema: SCHEMA } },
    },
    { signal: deadline.signal },
  );
  try {
    const message = await Promise.race([request, expired]);
    const tokens = { input: message.usage.input_tokens, output: message.usage.output_tokens };
    const text = message.content.findLast((block) => block.type === "text")?.text;
    const finished = message.stop_reason === "end_turn" && text !== undefined;
    return { answer: finished ? checkAnswer(parseJson(text), question.sowing) : null, tokens };
  } finally {
    clearTimeout(timer);
  }
}

function parseJson(text: string): unknown {
  try {
    return JSON.parse(text);
  } catch {
    return null;
  }
}
