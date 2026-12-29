import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import {
  activate,
  call,
  count,
  fakeNetwork,
  GARDEN,
  gardenWithOneBed,
  record,
  save,
  SEEDS,
  SOMEONE,
  start,
} from "./account-helpers.ts";
import { OTHER_PHONE, resetDatabase, testEnv } from "./helpers.ts";

beforeEach(async () => {
  await resetDatabase();
  fakeNetwork();
});
afterEach(() => vi.restoreAllMocks());

interface Page {
  collection: { lastChange: number };
  records: { id: string; change: number; contents: unknown }[];
  next: number | null;
}

const read = async (after = 0) =>
  (await (await call("GET", `/v1/collections/${GARDEN}/records?after=${after}`)).json()) as Page;

const many = (total: number, size = 0) =>
  Array.from({ length: total }, (_, i) => record(`bed-${i}`, { name: `${i}`, notes: "x".repeat(size) }));

async function emptyGarden() {
  await activate();
  await start();
}

describe("collections", () => {
  it("stays hidden until the upload finishes", async () => {
    await emptyGarden();
    await save([record("bed-1", { name: "A" })]);

    expect((await call("GET", `/v1/collections/${GARDEN}/records`)).status).toBe(404);
    expect(await (await call("GET", "/v1/account")).json()).toMatchObject({ collections: [] });

    await save([record("bed-2", { name: "B" })], { isComplete: true });

    expect((await read()).records).toHaveLength(2);
  });

  it("can be started twice, and holds one seed list", async () => {
    await activate();

    expect((await start(SEEDS, "seeds")).status).toBe(200);
    expect((await start(SEEDS, "seeds")).status).toBe(200);
    await save([], { collection: SEEDS, isComplete: true });
    const second = await start(GARDEN, "seeds");

    expect(second.status).toBe(409);
    expect(await second.json()).toEqual({ error: "already_exists", id: SEEDS });
    expect(await count("memberships")).toBe(1);
  });

  it.each([
    ["an ID that isn't a UUID", { id: "garden", kind: "garden", formatVersion: 1 }],
    ["another kind", { id: GARDEN, kind: "shed", formatVersion: 1 }],
    ["no format version", { id: GARDEN, kind: "garden" }],
  ])("refuses %s", async (_, body) => {
    await activate();

    expect((await call("POST", "/v1/collections", { body })).status).toBe(400);
  });

  it("is closed to anyone else, in every request", async () => {
    await gardenWithOneBed();
    const them = { as: SOMEONE, phone: OTHER_PHONE };
    await activate(them);

    const reading = await call("GET", `/v1/collections/${GARDEN}/records`, them);
    const saving = await save([record("bed-1", { name: "Mine" }, 1)], them);
    const starting = await start(GARDEN, "garden", them);
    const account = await (await call("GET", "/v1/account", them)).json();

    expect([reading.status, saving.status, starting.status]).toEqual([404, 404, 404]);
    expect(account).toMatchObject({ collections: [] });
    expect((await read()).records[0]?.contents).toEqual({ name: "A" });
    expect(await count("memberships")).toBe(1);
  });
});

describe("saving", () => {
  it("numbers each change, and keeps what was there before", async () => {
    await gardenWithOneBed();

    const response = await save([record("bed-1", { name: "B" }, 1), record("bed-2", { name: "C" })]);

    expect(await response.json()).toEqual({
      saved: [
        { collection: GARDEN, id: "bed-1", change: 2 },
        { collection: GARDEN, id: "bed-2", change: 3 },
      ],
    });
    const history = await testEnv().DB.prepare("SELECT contents, change_number FROM record_history").all();
    expect(history.results).toEqual([{ contents: '{"name":"A"}', change_number: 1 }]);
  });

  it("changes nothing when repeated", async () => {
    await gardenWithOneBed();
    const changes = [record("bed-1", { name: "B" }, 1), record("bed-2", null)];
    const first = await (await save(changes)).json();
    const before = await testEnv().DB.prepare("SELECT * FROM collections").first();

    const second = await (await save(changes, { isComplete: true })).json();

    expect(second).toEqual(first);
    expect(await testEnv().DB.prepare("SELECT * FROM collections").first()).toEqual(before);
    expect(await count("record_history")).toBe(1);
  });

  it("keeps a deleted record, with no contents", async () => {
    await gardenWithOneBed();

    await save([record("bed-1", null, 1)]);

    expect((await read()).records).toEqual([{ id: "bed-1", kind: "bed", change: 2, contents: null }]);
    expect(await (await call("GET", "/v1/account")).json()).toMatchObject({ collections: [{ records: 0 }] });
  });

  it("refuses all of a save based on an old version of any record", async () => {
    await gardenWithOneBed();
    await save([record("bed-1", { name: "Undone online" }, 1)]);

    const response = await save([record("bed-9", { name: "New" }), record("bed-1", { name: "Old phone" }, 1)]);

    expect(response.status).toBe(409);
    expect(await response.json()).toEqual({
      error: "old_version",
      records: [{ collection: GARDEN, id: "bed-1", change: 2 }],
    });
    expect((await read()).records.map((r) => r.id)).toEqual(["bed-1"]);
  });

  it("lets only one of two different saves of a record win", async () => {
    await gardenWithOneBed();

    const responses = await Promise.all([
      save([record("bed-1", { name: "One" }, 1)]),
      save([record("bed-1", { name: "Two" }, 1)]),
    ]);

    expect(responses.map((r) => r.status).sort()).toEqual([200, 409]);
    expect(await count("record_history")).toBe(1);
  });

  it("saves several collections together", async () => {
    await emptyGarden();
    await start(SEEDS, "seeds");
    const body = {
      collections: [
        { id: GARDEN, formatVersion: 1, isComplete: true, records: [record("bed-1", { name: "A" })] },
        { id: SEEDS, formatVersion: 1, isComplete: true, records: [record("bed-1", { crop: "Kale" }, 0, "packet")] },
      ],
    };

    const response = await call("POST", "/v1/changes", { body });

    expect(await response.json()).toMatchObject({ saved: [{ change: 1 }, { change: 1 }] });
  });

  it("refuses an app older than what's saved", async () => {
    await gardenWithOneBed();
    const newer = { collections: [{ id: GARDEN, formatVersion: 2, records: [record("bed-3", {})] }] };
    await call("POST", "/v1/changes", { body: newer });

    const response = await save([record("bed-2", { name: "B" })]);

    expect(response.status).toBe(409);
    expect(await response.json()).toEqual({ error: "newer_format" });
  });

  it("takes 500 records at once, and no more", async () => {
    await emptyGarden();

    const saved = await save(many(500), { isComplete: true });
    const over = await save(many(501));

    expect(saved.status).toBe(200);
    expect(((await saved.json()) as { saved: unknown[] }).saved).toHaveLength(500);
    expect(over.status).toBe(413);
    expect((await read()).collection.lastChange).toBe(500);
  });

  it.each([
    ["a record over 32 KB", [record("bed-1", { notes: "x".repeat(33_000) })]],
    ["a request over 1 MB", many(40, 30_000)],
  ])("refuses %s", async (_, records) => {
    await emptyGarden();

    expect((await save(records)).status).toBe(413);
    expect(await count("records")).toBe(0);
  });

  it("holds 20,000 records and no more", async () => {
    await gardenWithOneBed();
    await testEnv()
      .DB.prepare(
        `WITH RECURSIVE n(i) AS (SELECT 2 UNION ALL SELECT i + 1 FROM n WHERE i < 20000)
         INSERT INTO records (collection_id, record_id, kind, contents, change_number) SELECT ?, 'row-' || i, 'bed', '{}', i FROM n`,
      )
      .bind(GARDEN)
      .run();
    await testEnv().DB.prepare("UPDATE collections SET last_change = 20000").run();

    const added = await save([record("one-more", { name: "B" })]);
    const edited = await save([record("bed-1", { name: "B" }, 1)]);

    expect(added.status).toBe(409);
    expect(await added.json()).toEqual({ error: "too_many_records" });
    expect(edited.status).toBe(200);
  });

  it.each([
    ["not JSON", "bed"],
    ["no collections", { collections: [] }],
    ["the same record twice", { collections: [{ id: GARDEN, formatVersion: 1, records: many(1).concat(many(1)) }] }],
    ["a kind with spaces", { collections: [{ id: GARDEN, formatVersion: 1, records: [record("a", {}, 0, "a b")] }] }],
    ["contents that aren't an object", { collections: [{ id: GARDEN, formatVersion: 1, records: [{ id: "a", kind: "bed", base: 0, contents: 3 }] }] }],
  ])("refuses %s", async (_, body) => {
    await emptyGarden();

    expect((await call("POST", "/v1/changes", { body })).status).toBe(400);
  });
});

describe("reading", () => {
  it("comes in pages of 500", async () => {
    await emptyGarden();
    await save(many(500));
    await save([record("last", { name: "Z" })], { isComplete: true });

    const first = await read();
    const second = await read(first.next ?? 0);

    expect([first.records.length, first.next]).toEqual([500, 500]);
    expect(second.records).toEqual([{ id: "last", kind: "bed", change: 501, contents: { name: "Z" } }]);
    expect(second.next).toBeNull();
  });

  it("stops a page at about 1 MB and carries on from there", async () => {
    await emptyGarden();
    await save(many(30, 30_000), { isComplete: true });
    await save(many(60, 30_000).slice(30));

    const first = await read();
    const second = await read(first.next ?? 0);

    expect(first.records.length).toBeGreaterThan(30);
    expect(first.records.length).toBeLessThan(40);
    expect([...first.records, ...second.records].map((r) => r.change)).toEqual(
      Array.from({ length: 60 }, (_, i) => i + 1),
    );
  });

  it("is an empty page for an empty garden", async () => {
    await emptyGarden();
    await save([], { isComplete: true });

    expect(await read()).toMatchObject({ records: [], next: null });
  });
});
