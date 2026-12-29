import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { askClaude } from "../src/claude.ts";
import { today } from "../src/days.ts";
import { ask, claudeReply, fakeClaude, OTHER_PHONE, PHONE, resetDatabase, testEnv, TIMING, TOMATO } from "./helpers.ts";

beforeEach(resetDatabase);
afterEach(() => {
  vi.restoreAllMocks();
  vi.useRealTimers();
});

const usage = (phoneId = PHONE) =>
  testEnv().DB.prepare("SELECT * FROM usage WHERE person_id = ?").bind(phoneId).first<Record<string, number>>();

describe("answers", () => {
  it("asks Claude for a new question and records what it cost", async () => {
    const claude = fakeClaude();

    const response = await ask(TOMATO);

    expect(response.status).toBe(200);
    expect(await response.json()).toEqual(TIMING);
    expect(claude).toHaveBeenCalledTimes(1);
    const sent = JSON.parse(String(claude.mock.calls[0]?.[1]?.body));
    expect(sent).toMatchObject({ model: "claude-haiku-5-5", output_config: { effort: "medium" } });
    expect(sent.messages[0].content).toContain("zone 7 ");
    expect(sent.messages[0].content).not.toContain(PHONE);
    expect(await usage()).toMatchObject({ suggestions: 1, new_answers: 1, cost_nano_usd: 200_000 });
  });

  it("gives a saved answer to the same question for free, however it was typed", async () => {
    const claude = fakeClaude();
    await ask(TOMATO);

    const response = await ask({ ...TOMATO, crop: "  TOMATO ", variety: "sungold", phoneId: OTHER_PHONE });

    expect(await response.json()).toEqual(TIMING);
    expect(claude).toHaveBeenCalledTimes(1);
    expect(await usage(OTHER_PHONE)).toMatchObject({ suggestions: 1, new_answers: 0, cost_nano_usd: 0 });
  });

  it("asks again for another zone, sowing or variety", async () => {
    const claude = fakeClaude();

    await ask(TOMATO);
    await ask({ ...TOMATO, zone: 4 });
    await ask({ ...TOMATO, sowing: "sown" });
    await ask({ ...TOMATO, variety: null });

    expect(claude).toHaveBeenCalledTimes(4);
  });

  it("asks again once a saved answer is a year old", async () => {
    const claude = fakeClaude();
    await ask(TOMATO);
    await testEnv().DB.prepare("UPDATE answers SET created_day = '2020-01-01'").run();

    await ask(TOMATO);

    expect(claude).toHaveBeenCalledTimes(2);
  });

  it("says when it isn't a crop, and remembers that", async () => {
    const claude = fakeClaude(() => claudeReply({ isCrop: false }));

    const first = await ask({ ...TOMATO, crop: "garden gnome" });
    const second = await ask({ ...TOMATO, crop: "garden gnome" });

    expect([first.status, second.status]).toEqual([422, 422]);
    expect(await second.json()).toEqual({ error: "not_a_crop" });
    expect(claude).toHaveBeenCalledTimes(1);
    expect(await usage()).toMatchObject({ suggestions: 0, new_answers: 1 });
  });

  it("drops thinning for a planted crop and a repeat with no start", async () => {
    fakeClaude(() => claudeReply({ isCrop: true, ...TIMING, thinAtDays: 400, fertilizeStartDays: null }));

    const response = await ask(TOMATO);

    expect(await response.json()).toEqual({ ...TIMING, fertilizeStartDays: null, fertilizeEveryDays: null });
  });

  it.each([
    ["a harvest that's too soon", { daysToHarvest: 9 }],
    ["a harvest that's too late", { daysToHarvest: 1000 }],
    ["no harvest", { daysToHarvest: null }],
    ["late thinning", { thinAtDays: 91 }],
    ["a fraction", { fertilizeStartDays: 2.5 }],
    ["a repeat of zero days", { fertilizeEveryDays: 0 }],
  ])("rejects %s, without saving it", async (_, change) => {
    fakeClaude(() => claudeReply({ isCrop: true, ...TIMING, ...change }));

    const response = await ask({ ...TOMATO, sowing: "sown" });

    expect(response.status).toBe(503);
    expect(await testEnv().DB.prepare("SELECT COUNT(*) AS n FROM answers").first("n")).toBe(0);
    expect(await usage()).toMatchObject({ suggestions: 0, new_answers: 0, cost_nano_usd: 200_000 });
  });

  it.each(["refusal", "max_tokens", "schema_enforcement_failed"])("rejects a reply that stopped with %s", async (stop) => {
    fakeClaude(() => claudeReply({ isCrop: true, ...TIMING }, { stop_reason: stop }));

    expect((await ask(TOMATO)).status).toBe(503);
  });
});

describe("failures", () => {
  it("retries once, then says it's unavailable", async () => {
    vi.spyOn(console, "error").mockImplementation(() => {});
    const claude = fakeClaude(() => new Response("down", { status: 500, headers: { "retry-after-ms": "1" } }));

    const response = await ask(TOMATO);

    expect(response.status).toBe(503);
    expect(await response.json()).toEqual({ error: "unavailable" });
    expect(claude).toHaveBeenCalledTimes(2);
  });

  it("gives up at the deadline even while waiting to retry", async () => {
    fakeClaude(() => new Response("busy", { status: 429, headers: { "retry-after": "30" } }));
    const started = Date.now();

    await expect(askClaude("test-key", { crop: "kale", variety: "", sowing: "sown", zone: 7 }, 100)).rejects.toThrow(
      "too long",
    );
    expect(Date.now() - started).toBeLessThan(5_000);
  });

  it("is unavailable without a key, but still gives saved answers", async () => {
    const claude = fakeClaude();
    await ask(TOMATO);
    const env = testEnv({ ANTHROPIC_API_KEY: undefined });

    expect((await ask(TOMATO, env)).status).toBe(200);
    expect((await ask({ ...TOMATO, crop: "kale" }, env)).status).toBe(503);
    expect(claude).toHaveBeenCalledTimes(1);
  });

  it("is unavailable to a connection that asks too fast", async () => {
    const claude = fakeClaude();
    const env = testEnv({ CONNECTION_LIMIT: { limit: async () => ({ success: false }) } });

    expect((await ask(TOMATO, env)).status).toBe(503);
    expect(claude).not.toHaveBeenCalled();
  });

  it("answers both of two requests made at once", async () => {
    fakeClaude();

    const responses = await Promise.all([ask(TOMATO), ask(TOMATO)]);

    expect(responses.map((response) => response.status)).toEqual([200, 200]);
    expect(await usage()).toMatchObject({ suggestions: 2 });
  });
});

describe("daily limits", () => {
  // One new answer in these tests costs $0.0002.
  const oneEach = () => testEnv({ PERSON_DAILY_LIMIT_USD: "0.0002" });

  it("stops one person at their limit, apart from saved answers", async () => {
    const claude = fakeClaude();
    await ask(TOMATO, oneEach());

    const stopped = await ask({ ...TOMATO, crop: "kale" }, oneEach());

    expect(stopped.status).toBe(429);
    expect(await stopped.json()).toEqual({ error: "daily_limit" });
    expect((await ask(TOMATO, oneEach())).status).toBe(200);
    expect((await ask({ ...TOMATO, crop: "kale", phoneId: OTHER_PHONE }, oneEach())).status).toBe(200);
    expect(claude).toHaveBeenCalledTimes(2);
    expect(await usage()).toMatchObject({ limit_stops: 1 });
  });

  it("stops everyone at the limit for everyone", async () => {
    fakeClaude();
    const env = testEnv({ ALL_DAILY_LIMIT_USD: "0.0002" });
    await ask(TOMATO, env);

    const response = await ask({ ...TOMATO, crop: "kale", phoneId: OTHER_PHONE }, env);

    expect(response.status).toBe(503);
  });

  it("starts over at midnight UTC", async () => {
    vi.useFakeTimers({ toFake: ["Date"] });
    vi.setSystemTime(new Date("2026-06-01T23:59:00Z"));
    fakeClaude();
    await ask(TOMATO, oneEach());

    vi.setSystemTime(new Date("2026-06-02T00:01:00Z"));
    const response = await ask({ ...TOMATO, crop: "kale" }, oneEach());

    expect(response.status).toBe(200);
    expect(today()).toBe("2026-06-02");
  });

  it("allows nothing when a limit isn't a number", async () => {
    fakeClaude();

    expect((await ask(TOMATO, testEnv({ PERSON_DAILY_LIMIT_USD: "a cent" }))).status).toBe(429);
  });
});

describe("bad requests", () => {
  it.each([
    ["not JSON", "tomato"],
    ["a list", "[]"],
    ["an empty crop", { ...TOMATO, crop: " " }],
    ["a very long crop", { ...TOMATO, crop: "a".repeat(101) }],
    ["a very long body", " ".repeat(2001)],
    ["another sowing", { ...TOMATO, sowing: "SOWN" }],
    ["a zone with a letter", { ...TOMATO, zone: "7b" }],
    ["zone 14", { ...TOMATO, zone: 14 }],
    ["no phone ID", { ...TOMATO, phoneId: undefined }],
    ["a ZIP code", { ...TOMATO, zip: "02134" }],
  ])("refuses %s", async (_, body) => {
    const claude = fakeClaude();

    const response = await ask(body);

    expect(response.status).toBe(400);
    expect(claude).not.toHaveBeenCalled();
  });
});
