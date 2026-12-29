import { env as bindings } from "cloudflare:workers";
import { vi } from "vitest";
import type { Env } from "../src/env.ts";
import worker from "../src/index.ts";

export const PHONE = "11111111-1111-4111-8111-111111111111";
export const OTHER_PHONE = "22222222-2222-4222-8222-222222222222";
export const TOMATO = { crop: "Tomato", variety: "Sungold", sowing: "planted", zone: 7, phoneId: PHONE };
export const TIMING = { daysToHarvest: 60, thinAtDays: null, fertilizeStartDays: 30, fertilizeEveryDays: 14 };

export function testEnv(changes: Partial<Env> = {}): Env {
  return {
    ...(bindings as unknown as Env),
    ANTHROPIC_API_KEY: "test-key",
    CONNECTION_LIMIT: { limit: async () => ({ success: true }) },
    ACCOUNT_LIMIT: { limit: async () => ({ success: true }) },
    ...changes,
  };
}

export const TABLES = [
  "answers",
  "devices",
  "usage",
  "accounts",
  "collections",
  "memberships",
  "records",
  "record_history",
  "households",
  "household_members",
  "household_invitations",
];

export async function resetDatabase(): Promise<void> {
  const { DB } = testEnv();
  await DB.batch(TABLES.map((table) => DB.prepare(`DELETE FROM ${table}`)));
}

export function ask(body: unknown, env: Env = testEnv()): Promise<Response> {
  const text = typeof body === "string" ? body : JSON.stringify(body);
  return worker.fetch(new Request("https://api.heirloomgarden.app/v1/timing", { method: "POST", body: text }), env);
}

/** A response shaped like the Messages API's. */
export function claudeReply(fields: object, changes: object = {}): Response {
  return Response.json({
    id: "msg_test",
    type: "message",
    role: "assistant",
    model: "claude-haiku-5-5",
    content: [{ type: "text", text: JSON.stringify(fields) }],
    stop_reason: "end_turn",
    usage: { input_tokens: 500, output_tokens: 300 },
    ...changes,
  });
}

/** Replaces the network, so tests cost nothing. */
export function fakeClaude(respond: () => Response | Promise<Response> = () => claudeReply({ isCrop: true, ...TIMING })) {
  return vi.spyOn(globalThis, "fetch").mockImplementation(async () => respond());
}
