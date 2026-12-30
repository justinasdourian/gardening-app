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
  HER,
  record,
  save,
  SEEDS,
  SOMEONE,
  start,
  token,
  type TokenChanges,
} from "./account-helpers.ts";
import { ask, OTHER_PHONE, PHONE, resetDatabase, testEnv, TOMATO } from "./helpers.ts";

beforeEach(async () => {
  await resetDatabase();
  fakeNetwork();
});
afterEach(() => vi.restoreAllMocks());

const REQUESTS: [string, string][] = [
  ["GET", "/v1/account"],
  ["POST", "/v1/account/activate"],
  ["DELETE", "/v1/account"],
  ["POST", "/v1/collections"],
  ["POST", "/v1/changes"],
  ["GET", `/v1/collections/${GARDEN}/records`],
];

const bearer = async (changes: TokenChanges) => ({ Authorization: `Bearer ${await token(HER, changes)}` });

describe("sign-in", () => {
  it.each(REQUESTS)("is needed for %s %s", async (method, path) => {
    const missing = await call(method, path, { as: null });
    const expired = await call(method, path, { headers: await bearer({ expires: "-1h" }) });

    expect([missing.status, expired.status]).toEqual([401, 401]);
    expect(await missing.json()).toEqual({ error: "sign_in_required" });
  });

  it.each([
    ["another project's token", { audience: "other" }],
    ["another issuer", { issuer: "https://securetoken.google.com/other" }],
    ["no sign-in time", { claims: { auth_time: undefined } }],
  ])("refuses %s", async (_, changes) => {
    expect((await call("GET", "/v1/account", { headers: await bearer(changes) })).status).toBe(401);
  });

  it("refuses an empty subject and a made-up token", async () => {
    expect((await call("GET", "/v1/account", { as: "" })).status).toBe(401);
    expect((await call("GET", "/v1/account", { headers: { Authorization: "Bearer not.a.token" } })).status).toBe(401);
  });

  it.each(REQUESTS)("leaves %s %s unavailable until a project is set", async (method, path) => {
    const response = await call(method, path, { env: accountEnv({ FIREBASE_PROJECT_ID: "" }) });

    expect(response.status).toBe(503);
    expect(await response.json()).toEqual({ error: "unavailable" });
  });

  it("limits how often one account may ask", async () => {
    const keys: string[] = [];
    const env = accountEnv({
      ACCOUNT_LIMIT: { limit: async ({ key }) => (keys.push(key), { success: false }) },
    });

    expect((await call("GET", "/v1/account", { env })).status).toBe(429);
    expect(keys).toEqual([HER]);
  });
});

describe("the account", () => {
  it("is not created by reading it", async () => {
    const response = await call("GET", "/v1/account");

    expect(response.status).toBe(404);
    expect(await response.json()).toEqual({ error: "no_account" });
    expect(await count("accounts")).toBe(0);
  });

  it("is created when a phone first becomes active, and only then", async () => {
    const first = (await (await activate()).json()) as { accountId: string; isNew: boolean };
    const second = (await (await activate()).json()) as { accountId: string; isNew: boolean };

    expect([first.isNew, second.isNew]).toEqual([true, false]);
    expect(second.accountId).toBe(first.accountId);
    expect(await count("accounts")).toBe(1);
  });

  it("names the active phone and lists finished collections with their size", async () => {
    await gardenWithOneBed();
    await start(SEEDS, "seeds");

    const account = await (await call("GET", "/v1/account", { phone: OTHER_PHONE })).json();

    expect(account).toMatchObject({
      activePhone: { model: "Pixel 9", isThisPhone: false },
      collections: [{ id: GARDEN, kind: "garden", formatVersion: 1, lastChange: 1, records: 1 }],
    });
    expect((account as { collections: unknown[] }).collections).toHaveLength(1);
  });

  it("moves saving to the newest phone, and tells the old one its name", async () => {
    await gardenWithOneBed();
    await activate({ phone: OTHER_PHONE, model: "iPhone" });

    const response = await save([record("bed-2", { name: "B" })]);

    expect(response.status).toBe(409);
    expect(await response.json()).toEqual({ error: "not_active", activePhone: "iPhone" });
    expect(await count("records")).toBe(1);
    expect((await start(SEEDS, "seeds")).status).toBe(409);
  });

  it.each([
    ["no phone ID", { phone: null }],
    ["a phone ID that isn't one", { phone: "my phone" }],
    ["a very long model", { model: "x".repeat(61) }],
  ])("won't activate with %s", async (_, options) => {
    expect((await activate(options)).status).toBe(400);
  });
});

describe("usage", () => {
  const signedIn = async (crop: string, env = accountEnv()) => {
    const body = JSON.stringify({ ...TOMATO, crop });
    return call("POST", "/v1/timing", { body, env });
  };
  const rows = async () =>
    (await testEnv().DB.prepare("SELECT person_kind, suggestions, new_answers, limit_stops FROM usage").all()).results;

  it("moves a phone's past usage to the account once, adding to what's there", async () => {
    await activate({ phone: OTHER_PHONE });
    await signedIn("kale");
    await ask(TOMATO);

    await activate();
    await activate();

    expect(await rows()).toEqual([{ person_kind: "account", suggestions: 2, new_answers: 2, limit_stops: 0 }]);
  });

  it("counts signed-in suggestions, new, repeated and stopped, toward the account and its limit", async () => {
    await activate();
    const env = accountEnv({ PERSON_DAILY_LIMIT_USD: "0.0002" });

    await signedIn("kale", env);
    await signedIn("kale", env);
    const stopped = await signedIn("leek", env);

    expect(stopped.status).toBe(429);
    expect(await rows()).toEqual([{ person_kind: "account", suggestions: 2, new_answers: 1, limit_stops: 1 }]);
  });

  it.each([
    ["a bad token", async () => ({ Authorization: "Bearer nonsense" })],
    ["an expired token", async () => bearer({ expires: "-1h" })],
    ["no account yet", async () => bearer({})],
  ])("counts a suggestion with %s toward the phone", async (_, headers) => {
    const response = await call("POST", "/v1/timing", { body: TOMATO, headers: await headers() });

    expect(response.status).toBe(200);
    expect(await rows()).toMatchObject([{ person_kind: "phone", suggestions: 1 }]);
    expect(await count("accounts")).toBe(0);
  });
});

describe("deleting an account", () => {
  const remove = (options = {}) => call("DELETE", "/v1/account", options);

  it("leaves nothing behind but totals with no ID", async () => {
    await ask(TOMATO);
    await gardenWithOneBed();
    await save([record("bed-1", { name: "B" }, 1)]);
    // A phone's own usage, from a token that had expired.
    await ask({ ...TOMATO, crop: "kale" });
    await gardenWithOneBed({ as: SOMEONE, phone: OTHER_PHONE });

    const response = await remove();

    expect(response.status).toBe(204);
    expect(await count("accounts", `firebase_id = '${HER}'`)).toBe(0);
    expect(await count("devices", `phone_id = '${PHONE}'`)).toBe(0);
    expect(await count("usage", "person_kind != 'none'")).toBe(0);
    expect(await count("usage", "person_id = '' AND suggestions = 2")).toBe(1);
    expect(await count("accounts")).toBe(1);
  });

  it("removes the collections, records and history that were hers alone", async () => {
    await gardenWithOneBed();
    await save([record("bed-1", { name: "B" }, 1), record("bed-2", { name: "C" })]);
    await save([record("bed-2", null, 3)]);

    await remove();

    for (const table of ["accounts", "collections", "memberships", "records", "record_history", "devices"]) {
      expect(await count(table), table).toBe(0);
    }
  });

  it("needs a sign-in from the last five minutes, however new the token is", async () => {
    await activate();
    const signedIn = Math.floor(Date.now() / 1000) - 301;

    const response = await remove({ headers: await bearer({ signedIn }) });

    expect(response.status).toBe(403);
    expect(await response.json()).toEqual({ error: "sign_in_again" });
    expect(await count("accounts")).toBe(1);
  });

  it("is refused from a phone that isn't active, and allowed from the website", async () => {
    await activate();

    expect((await remove({ phone: OTHER_PHONE })).status).toBe(409);
    expect((await remove({ phone: null })).status).toBe(204);
  });

  it("says when there's no account", async () => {
    await activate();

    expect((await remove({ as: SOMEONE })).status).toBe(404);
    expect(await count("accounts")).toBe(1);
  });
});

describe("the website", () => {
  const SITE = "https://heirloomgarden.app";
  const origin = { Origin: SITE };

  it("may read and delete the account from the browser", async () => {
    await activate();
    const preflight = await call("OPTIONS", "/v1/account", { as: null, phone: null, headers: origin });
    const read = await call("GET", "/v1/account", { phone: null, headers: origin });
    const refused = await call("GET", "/v1/account", { as: null, headers: origin });

    expect(preflight.status).toBe(204);
    expect(preflight.headers.get("Access-Control-Allow-Methods")).toBe("GET, DELETE");
    expect(preflight.headers.get("Access-Control-Allow-Headers")).toBe("Authorization");
    for (const response of [preflight, read, refused]) {
      expect(response.headers.get("Access-Control-Allow-Origin")).toBe(SITE);
    }
  });

  it("may make no other request, and no other site may make these", async () => {
    await activate();
    const other = await call("GET", "/v1/account", { headers: { Origin: "https://example.com" } });
    const changes = await call("OPTIONS", "/v1/changes", { headers: origin });
    const activation = await activate({ headers: origin });

    for (const response of [other, changes, activation]) {
      expect(response.headers.get("Access-Control-Allow-Origin")).toBeNull();
    }
  });
});

describe("the daily job", () => {
  it("keeps a signed-in phone however long it's away", async () => {
    await activate();
    await ask({ ...TOMATO, phoneId: OTHER_PHONE });

    await cleanUp(testEnv().DB, daysBefore(today(), -800));

    expect(await count("devices", `phone_id = '${PHONE}' AND is_active = 1`)).toBe(1);
    expect(await count("devices")).toBe(1);
  });

  it("deletes history over 30 days old", async () => {
    await gardenWithOneBed();
    await save([record("bed-1", { name: "B" }, 1)]);

    await cleanUp(testEnv().DB, daysBefore(today(), -30));
    expect(await count("record_history")).toBe(1);
    await cleanUp(testEnv().DB, daysBefore(today(), -31));

    expect(await count("record_history")).toBe(0);
    expect(await count("records")).toBe(1);
  });

  it("keeps what a deleted record last held, and only that", async () => {
    await gardenWithOneBed();
    await save([record("bed-1", { name: "B" }, 1)]);
    await save([record("bed-1", null, 2)]);

    await cleanUp(testEnv().DB, daysBefore(today(), -800));

    const { results } = await testEnv().DB.prepare("SELECT record_id, kind, contents FROM record_history").all();
    expect(results).toEqual([{ record_id: "bed-1", kind: "bed", contents: '{"name":"B"}' }]);
  });

  it("lets go of a deleted record's contents once it's back", async () => {
    await gardenWithOneBed();
    await save([record("bed-1", null, 1)]);
    await save([record("bed-1", { name: "A" }, 2)]);

    await cleanUp(testEnv().DB, daysBefore(today(), -31));

    expect(await count("record_history")).toBe(0);
  });

  it("deletes a first upload left unfinished for a week, and keeps finished ones", async () => {
    await gardenWithOneBed();
    await start(SEEDS, "seeds");
    await save([record("packet-1", { crop: "Kale" }, 0, "packet")], { collection: SEEDS });

    await cleanUp(testEnv().DB, daysBefore(today(), -7));
    expect(await count("collections")).toBe(2);
    await cleanUp(testEnv().DB, daysBefore(today(), -8));

    expect(await count("collections")).toBe(1);
    expect(await count("memberships")).toBe(1);
    expect(await count("records")).toBe(1);
  });
});
