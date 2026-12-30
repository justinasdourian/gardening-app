import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { cleanUp } from "../src/cleanup.ts";
import { daysBefore, today } from "../src/days.ts";
import {
  accountEnv,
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
    const newer = { collections: [{ id: GARDEN, formatVersion: 2, records: [] }] };
    await call("POST", "/v1/changes", { body: newer });

    const response = await save([record("bed-2", { name: "B" })]);

    expect(response.status).toBe(409);
    expect(await response.json()).toEqual({ error: "newer_format" });
  });

  it("takes 200 records at once, and no more", async () => {
    await emptyGarden();

    const saved = await save(many(200), { isComplete: true });
    const over = await save(many(201));

    expect(saved.status).toBe(200);
    expect(((await saved.json()) as { saved: unknown[] }).saved).toHaveLength(200);
    expect(over.status).toBe(413);
    expect((await read()).collection.lastChange).toBe(200);
  });

  it.each([
    ["a record over 32 KB", [record("bed-1", { notes: "x".repeat(33_000) })]],
    ["a request over 250 KB", many(10, 30_000)],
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
         INSERT INTO records SELECT ?, 'row-' || i, 'bed', '{}', i FROM n`,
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

  it("counts records and not changes toward the limit", async () => {
    await gardenWithOneBed();
    await testEnv().DB.prepare("UPDATE collections SET last_change = 30000").run();

    expect((await save([record("bed-2", { name: "B" })])).status).toBe(200);
  });

  // Sending them with every statement took a save of 500 past the free plan's computing time.
  it("sends the records to the database once", async () => {
    await emptyGarden();
    const { DB } = testEnv();
    const bound: unknown[] = [];
    const prepare = (query: string) => {
      const statement = DB.prepare(query);
      const bind = statement.bind.bind(statement);
      statement.bind = (...values) => (bound.push(...values), bind(...values));
      return statement;
    };
    const env = accountEnv({ DB: { prepare, batch: DB.batch.bind(DB) } as unknown as D1Database });

    const saved = await save([record("bed-1", { name: "Herbs" })], { env });

    expect(saved.status).toBe(200);
    expect(bound.filter((value) => String(value).includes("Herbs"))).toHaveLength(1);
  });

  it("holds nothing back after a save, or after one it refused", async () => {
    await gardenWithOneBed();
    const refused = await save([record("bed-1", { name: "B" }), record("bed-2", { name: "C" })]);

    expect(refused.status).toBe(409);
    expect(await count("incoming_save")).toBe(0);
    expect(await count("records")).toBe(1);
    expect(await count("record_history")).toBe(0);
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
    await save(many(200));
    await save(many(400).slice(200));
    await save(many(500).slice(400));
    await save([record("last", { name: "Z" })], { isComplete: true });

    const first = await read();
    const second = await read(first.next ?? 0);

    expect([first.records.length, first.next]).toEqual([500, 500]);
    expect(second.records).toEqual([{ id: "last", kind: "bed", change: 501, contents: { name: "Z" } }]);
    expect(second.next).toBeNull();
  });

  it("stops a page at about 250 KB and carries on from there", async () => {
    await emptyGarden();
    await save(many(6, 30_000), { isComplete: true });
    await save(many(12, 30_000).slice(6));

    const first = await read();
    const second = await read(first.next ?? 0);

    expect(first.records.length).toBeGreaterThan(6);
    expect(first.records.length).toBeLessThan(12);
    expect([...first.records, ...second.records].map((r) => r.change)).toEqual(
      Array.from({ length: 12 }, (_, i) => i + 1),
    );
  });

  it("is an empty page for an empty garden", async () => {
    await emptyGarden();
    await save([], { isComplete: true });

    expect(await read()).toMatchObject({ records: [], next: null });
  });
});

describe("what a phone gives up", () => {
  const leftOut = (records: unknown[]) =>
    call("POST", "/v1/changes", {
      body: { isLeftOut: true, collections: [{ id: GARDEN, formatVersion: 1, records }] },
    });

  const history = async () =>
    (await testEnv().DB.prepare("SELECT record_id, contents FROM record_history ORDER BY record_id").all()).results;

  it("is kept in history, and never in the garden, after the nightly job", async () => {
    await gardenWithOneBed();
    const given = [
      record("bed-2", { name: "Left out" }),
      record("planting-1", { crop: "Kale" }),
      record("bed-1", { name: "Phone's" }),
    ];

    expect((await leftOut(given)).status).toBe(200);
    await cleanUp(testEnv().DB, daysBefore(today(), -800));

    const live = (await read()).records.filter((r) => r.contents !== null);
    expect(live).toEqual([{ id: "bed-1", kind: "bed", change: 1, contents: { name: "A" } }]);
    // The live record's other version goes after 30 days, like any earlier version.
    expect(await history()).toEqual([
      { record_id: "bed-2", contents: '{"name":"Left out"}' },
      { record_id: "planting-1", contents: '{"crop":"Kale"}' },
    ]);
  });

  it("sends the records to the database once", async () => {
    await emptyGarden();
    const { DB } = testEnv();
    const bound: unknown[] = [];
    const prepare = (query: string) => {
      const statement = DB.prepare(query);
      const bind = statement.bind.bind(statement);
      statement.bind = (...values) => (bound.push(...values), bind(...values));
      return statement;
    };
    const env = accountEnv({ DB: { prepare, batch: DB.batch.bind(DB) } as unknown as D1Database });

    const sent = await call("POST", "/v1/changes", {
      body: {
        isLeftOut: true,
        collections: [{ id: GARDEN, formatVersion: 1, records: [record("bed-1", { name: "Herbs" })] }],
      },
      env,
    });

    expect(sent.status).toBe(200);
    expect(bound.filter((value) => String(value).includes("Herbs"))).toHaveLength(1);
    expect(await count("incoming_save")).toBe(0);
  });

  it("adds nothing when sent twice", async () => {
    await gardenWithOneBed();
    const given = [record("bed-2", { name: "Left out" })];

    await leftOut(given);
    await leftOut(given);

    expect(await count("record_history")).toBe(1);
    expect(await count("records")).toBe(1);
  });

  it("adds no row a phone could read as a deletion", async () => {
    await gardenWithOneBed();

    await leftOut([record("bed-2", { name: "Left out" })]);

    expect((await read()).records.map((r) => r.id)).toEqual(["bed-1"]);
  });

  it("is taken even when the account is full", async () => {
    await gardenWithOneBed();
    await testEnv()
      .DB.prepare(
        `WITH RECURSIVE n(i) AS (SELECT 2 UNION ALL SELECT i + 1 FROM n WHERE i < 20000)
         INSERT INTO records SELECT ?, 'row-' || i, 'bed', '{}', i FROM n`,
      )
      .bind(GARDEN)
      .run();
    await testEnv().DB.prepare("UPDATE collections SET last_change = 20000").run();

    expect((await leftOut([record("one-more", { name: "B" })])).status).toBe(200);
  });

  it("keeps a deleted record's last contents beside it", async () => {
    await gardenWithOneBed();
    await save([record("bed-1", null, 1)]);

    await leftOut([record("bed-1", { name: "Phone's" })]);
    await cleanUp(testEnv().DB, daysBefore(today(), -800));

    expect(await history()).toEqual(
      expect.arrayContaining([
        { record_id: "bed-1", contents: '{"name":"A"}' },
        { record_id: "bed-1", contents: '{"name":"Phone\'s"}' },
      ]),
    );
    expect(await count("record_history")).toBe(2);
  });
});

describe("starting a collection again", () => {
  it("says how far it has got", async () => {
    await emptyGarden();
    expect(await (await start()).json()).toEqual({ id: GARDEN, lastChange: 0 });

    await save([record("bed-1", { name: "A" })]);

    expect(await (await start()).json()).toEqual({ id: GARDEN, lastChange: 1 });
  });
});
