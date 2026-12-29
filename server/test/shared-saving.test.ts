import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { call, count, fakeNetwork, GARDEN, record, SEEDS } from "./account-helpers.ts";
import { resetDatabase, testEnv } from "./helpers.ts";
import {
  contentsOf,
  couple,
  household,
  json,
  OWNER,
  PARTNER,
  PLOT,
  records,
  saveAs,
  share,
  upload,
} from "./household-helpers.ts";

beforeEach(async () => {
  await resetDatabase();
  fakeNetwork();
});
afterEach(() => vi.restoreAllMocks());

const planting = (id: string) => record(id, { bedId: "bed-1", areaLeft: 0 }, 0, "planting");
const many = (total: number, from = 0) =>
  Array.from({ length: total }, (_, i) => record(`bed-many-${i + from}`, { name: `${i}` }));

const seenNow = async () => Object.fromEntries((await household(PARTNER)).collections.map((c) => [c.id, c.lastChange]));

describe("saving to a shared garden", () => {
  it("is refused from a phone behind on anything in it, even another record", async () => {
    await couple();
    const seen = await seenNow();
    await saveAs(OWNER, { [GARDEN]: [record("bed-2", { name: "B" })] });

    const response = await saveAs(PARTNER, { [GARDEN]: { records: [planting("p-1")], seen } });

    expect(await response.json()).toEqual({ error: "behind", collections: [{ id: GARDEN, lastChange: 3 }] });
    expect(await count("records", "record_id = 'p-1'")).toBe(0);
    expect((await saveAs(PARTNER, { [GARDEN]: [planting("p-1")] })).status).toBe(200);
  });

  it("is refused from a phone behind on the seed list", async () => {
    await couple();
    const seen = await seenNow();
    await saveAs(OWNER, { [SEEDS]: [record("crop-2", { name: "Okra" }, 0, "crop")] });

    const response = await saveAs(PARTNER, { [GARDEN]: { records: [planting("p-1")], seen } });

    expect(await response.json()).toMatchObject({ error: "behind", collections: [{ id: SEEDS }] });
  });

  it.each([
    ["leaves out a garden shared since it looked", PLOT],
    ["leaves out the seed list", SEEDS],
  ])("is refused when the request %s", async (_, left) => {
    await couple();
    await upload(OWNER, PLOT, "garden");
    await share(PLOT);

    const response = await saveAs(PARTNER, { [GARDEN]: [planting("p-1")], [left]: { seen: { [left]: null } } });

    expect(await response.json()).toMatchObject({ error: "behind", collections: [{ id: left }] });
  });

  it("is refused when the request says nothing about what it has seen", async () => {
    await couple();
    const body = { collections: [{ id: GARDEN, formatVersion: 2, records: [planting("p-1")] }] };

    const response = await call("POST", "/v1/changes", { ...PARTNER, body });

    expect(await response.json()).toMatchObject({ error: "behind" });
  });

  it("saves exactly one of two plantings sent for the same ground at the same moment", async () => {
    await couple();
    const seen = await seenNow();

    const responses = await Promise.all([
      saveAs(OWNER, { [GARDEN]: { records: [planting("p-owner")], seen } }),
      saveAs(PARTNER, { [GARDEN]: { records: [planting("p-partner")], seen } }),
    ]);

    expect(responses.map((r) => r.status).sort()).toEqual([200, 409]);
    expect(await count("records", "kind = 'planting'")).toBe(1);
  });

  it("returns where each collection is now after changing something shared", async () => {
    await couple();

    const response = await saveAs(PARTNER, { [GARDEN]: [planting("p-1")] });

    expect(await response.json()).toMatchObject({ collections: [{ id: GARDEN, lastChange: 3 }, { id: SEEDS }] });
  });

  it("doesn't tell a phone repeating a save that it has seen what someone else saved since", async () => {
    await couple();
    const seen = await seenNow();
    const save = () => saveAs(PARTNER, { [GARDEN]: { records: [planting("p-1")], seen } });
    const first = await json<{ saved: object[] }>(save());
    await saveAs(OWNER, { [GARDEN]: [planting("p-owner")] });

    const again = await save();

    expect(again.status).toBe(200);
    const repeat = await json<{ saved: object[]; collections: { id: string; lastChange: number }[] }>(again);
    expect(repeat.saved).toEqual(first.saved);
    expect(repeat.collections).toContainEqual({ id: GARDEN, lastChange: seen[GARDEN] });
    const answered = Object.fromEntries(repeat.collections.map((c) => [c.id, c.lastChange]));
    const next = await saveAs(PARTNER, { [GARDEN]: { records: [planting("p-2")], seen: answered } });
    expect(await next.json()).toMatchObject({ error: "behind" });
  });

  it("doesn't move what a phone has seen when it saves only its own garden", async () => {
    await couple();
    await upload(PARTNER, PLOT, "garden");
    const seen = await seenNow();
    await saveAs(OWNER, { [GARDEN]: [record("bed-2", {})] });

    const response = await saveAs(PARTNER, { [GARDEN]: { seen }, [PLOT]: [record("bed-9", {})] });

    expect(response.status).toBe(200);
    expect(await response.json()).toMatchObject({
      collections: expect.arrayContaining([{ id: GARDEN, lastChange: seen[GARDEN] }]),
    });
  });

  it("notes who made each change", async () => {
    const { ownerId, partnerId } = await couple();

    await saveAs(PARTNER, { [GARDEN]: [record("bed-1", { name: "Sam's" }, 2)] });
    await saveAs(OWNER, { [GARDEN]: [record("bed-1", { name: "Tess's" }, 3)] });

    expect((await records(GARDEN)).find((r) => r.id === "bed-1")?.changedBy).toBe(ownerId);
    const earlier = await testEnv()
      .DB.prepare("SELECT changed_by FROM record_history WHERE record_id = 'bed-1' ORDER BY change_number DESC")
      .first<string>("changed_by");
    expect(earlier).toBe(partnerId);
  });

  it("leaves her own garden free of the household's checks", async () => {
    await couple();
    await upload(PARTNER, PLOT, "garden");
    await saveAs(OWNER, { [GARDEN]: [record("bed-2", {})] });
    const body = { collections: [{ id: PLOT, formatVersion: 1, records: [record("bed-9", {})] }] };

    const response = await call("POST", "/v1/changes", { ...PARTNER, body });

    expect(response.status).toBe(200);
    expect(await response.json()).not.toHaveProperty("collections");
    expect(await contentsOf(PLOT, "bed-9")).toBe("{}");
  });

  it("takes up to 2,000 records at once, where her own garden takes 500", async () => {
    await couple();
    await upload(PARTNER, PLOT, "garden");

    expect((await saveAs(PARTNER, { [GARDEN]: many(2000) })).status).toBe(200);
    const own = { collections: [{ id: PLOT, formatVersion: 1, records: many(501) }] };
    expect((await call("POST", "/v1/changes", { ...PARTNER, body: own })).status).toBe(413);
    expect((await saveAs(PARTNER, { [GARDEN]: many(2001, 5000) })).status).toBe(413);
  });

  it("counts the household's records apart from each person's own", async () => {
    await couple();
    await upload(PARTNER, PLOT, "garden");
    await testEnv()
      .DB.prepare(
        `WITH RECURSIVE n(i) AS (SELECT 1 UNION ALL SELECT i + 1 FROM n WHERE i < 19990)
         INSERT INTO records (collection_id, record_id, kind, contents, change_number)
         SELECT ?, 'row-' || i, 'bed', '{}', 0 FROM n`,
      )
      .bind(PLOT)
      .run();

    expect((await saveAs(PARTNER, { [GARDEN]: many(20) })).status).toBe(200);
    const own = { collections: [{ id: PLOT, formatVersion: 1, records: many(20) }] };
    const response = await call("POST", "/v1/changes", { ...PARTNER, body: own });
    expect(await response.json()).toEqual({ error: "too_many_records" });
  });
});
