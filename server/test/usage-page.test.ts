import { exportJWK, generateKeyPair, SignJWT } from "jose";
import { afterEach, beforeAll, beforeEach, describe, expect, it, vi } from "vitest";
import { cleanUp } from "../src/cleanup.ts";
import worker from "../src/index.ts";
import { recordUsage, seeDevice } from "../src/usage.ts";
import { OTHER_PHONE, PHONE, resetDatabase, testEnv } from "./helpers.ts";

const ISSUER = "https://heirloom-test.cloudflareaccess.com";
const AUDIENCE = "test-audience";
let privateKey: CryptoKey;
let publicKeys: object;

beforeAll(async () => {
  const pair = await generateKeyPair("RS256");
  privateKey = pair.privateKey;
  publicKeys = { keys: [{ ...(await exportJWK(pair.publicKey)), kid: "test", alg: "RS256" }] };
});
beforeEach(async () => {
  await resetDatabase();
  vi.spyOn(globalThis, "fetch").mockImplementation(async () => Response.json(publicKeys));
});
afterEach(() => vi.restoreAllMocks());

const env = () => testEnv({ ACCESS_TEAM: "heirloom-test", ACCESS_AUDIENCE: AUDIENCE });

function pass(audience = AUDIENCE, issuer = ISSUER, expires = "1h"): Promise<string> {
  return new SignJWT({})
    .setProtectedHeader({ alg: "RS256", kid: "test" })
    .setIssuer(issuer)
    .setAudience(audience)
    .setExpirationTime(expires)
    .sign(privateKey);
}

async function open(path: string, token?: string, host = "usage.heirloomgarden.app", testing = env()) {
  const headers: Record<string, string> = token ? { "Cf-Access-Jwt-Assertion": token } : {};
  return worker.fetch(new Request(`https://${host}${path}`, { headers }), testing);
}

async function addUsage() {
  const { DB } = env();
  await recordUsage(DB, { id: PHONE, kind: "phone" }, "2026-05-30", { suggestions: 1, tokens: { input: 1000, output: 1000 } });
  await recordUsage(DB, { id: PHONE, kind: "phone" }, "2026-06-02", { suggestions: 2, tokens: { input: 0, output: 200 } });
  await recordUsage(DB, { id: OTHER_PHONE, kind: "phone" }, "2026-06-03", { suggestions: 5, tokens: { input: 0, output: 1000 } });
}

describe("access", () => {
  it.each([
    ["no pass", async () => undefined],
    ["a made-up pass", async () => "not.a.pass"],
    ["a pass for another application", async () => pass("someone-else")],
    ["a pass from another team", async () => pass(AUDIENCE, "https://other.cloudflareaccess.com")],
    ["an expired pass", async () => pass(AUDIENCE, ISSUER, "-1h")],
  ])("refuses %s", async (_, token) => {
    expect((await open("/", await token())).status).toBe(403);
    expect((await open("/usage.csv", await token())).status).toBe(403);
  });

  it("refuses everyone until the Access secrets are added", async () => {
    expect((await open("/", await pass(), undefined, testEnv())).status).toBe(403);
  });

  it("accepts the whole team domain as the team", async () => {
    const whole = testEnv({ ACCESS_TEAM: `${ISSUER}/`, ACCESS_AUDIENCE: AUDIENCE });

    expect((await open("/", await pass(), undefined, whole)).status).toBe(200);
  });

  it("is never served from the api address", async () => {
    expect((await open("/", await pass(), "api.heirloomgarden.app")).status).toBe(404);
    expect((await open("/usage.csv", await pass(), "api.heirloomgarden.app")).status).toBe(404);
  });
});

describe("the page", () => {
  it("lists the chosen month, most expensive first, with cost to date", async () => {
    await addUsage();

    const csv = await (await open("/usage.csv?month=2026-06", await pass())).text();

    expect(csv.trim().split("\r\n").slice(1)).toEqual([
      `No account,${OTHER_PHONE},5,0.0005,0.0005,0,2026-06-03`,
      `No account,${PHONE},2,0.0001,0.0007,0,2026-06-02`,
    ]);
  });

  it("shows totals and the average, and changes with the month", async () => {
    await addUsage();

    const june = await (await open("/?month=2026-06", await pass())).text();
    const may = await (await open("/?month=2026-05", await pass())).text();

    expect(june).toContain("2 people · 7 suggestions · $0.0006 total · $0.0003 average");
    expect(may).toContain("1 people · 1 suggestions · $0.0006 total");
  });

  it("says when a month has no usage", async () => {
    const page = await (await open("/?month=2026-01", await pass())).text();

    expect(page).toContain("No usage this month.");
  });
});

describe("the daily job", () => {
  it("folds year-old usage without an account into a total with no ID", async () => {
    const { DB } = env();
    await addUsage();
    await seeDevice(DB, PHONE, "2026-06-02");

    await cleanUp(DB, "2027-06-03");
    await cleanUp(DB, "2027-06-03");

    const { results } = await DB.prepare("SELECT person_id, day, person_kind, suggestions FROM usage ORDER BY day").all();
    expect(results).toEqual([
      { person_id: "", day: "2026-05-30", person_kind: "none", suggestions: 1 },
      { person_id: "", day: "2026-06-02", person_kind: "none", suggestions: 2 },
      { person_id: OTHER_PHONE, day: "2026-06-03", person_kind: "phone", suggestions: 5 },
    ]);
    expect(await DB.prepare("SELECT COUNT(*) AS n FROM devices").first("n")).toBe(0);
  });

  it("deletes answers a year old", async () => {
    const { DB } = env();
    await DB.prepare(
      `INSERT INTO answers (crop, variety, sowing, zone, prompt_version, is_crop, created_day)
       VALUES ('kale', '', 'sown', 7, 1, 0, '2026-06-01'), ('leek', '', 'sown', 7, 1, 0, '2026-06-02')`,
    ).run();

    await cleanUp(DB, "2027-06-01");

    expect((await DB.prepare("SELECT crop FROM answers").all()).results).toEqual([{ crop: "leek" }]);
  });
});

describe("accounts on the page", () => {
  const HOSTILE = '=<b>"x",y';

  async function addAccount() {
    const { DB } = env();
    await DB.batch([
      DB.prepare("INSERT INTO accounts VALUES ('account-1', ?, '2026-06-01')").bind(HOSTILE),
      DB.prepare("INSERT INTO collections (id, kind, format_version, last_change, is_ready, created_day, last_saved_at) VALUES ('g', 'garden', 1, 2, 1, '2026-06-01', NULL)"),
      DB.prepare("INSERT INTO memberships VALUES ('account-1', 'g', 'owner')"),
      DB.prepare("INSERT INTO records (collection_id, record_id, kind, contents, change_number) VALUES ('g', 'a', 'bed', '{}', 1), ('g', 'b', 'bed', NULL, 2)"),
    ]);
    await seeDevice(DB, PHONE, "2026-06-09");
    await DB.prepare("UPDATE devices SET account_id = 'account-1'").run();
  }

  it("lists an account by its Firebase ID with its saved records, even without suggestions", async () => {
    await addAccount();

    const csv = await (await open("/usage.csv?month=2026-07", await pass())).text();
    const before = await (await open("/usage.csv?month=2026-05", await pass())).text();

    expect(csv.trim().split("\r\n")[1]).toBe(`Account,"'=<b>""x"",y",0,0.0000,0.0000,1,2026-06-09`);
    expect(before.trim().split("\r\n")).toHaveLength(1);
  });

  it("escapes an ID that isn't ours", async () => {
    await addAccount();

    const page = await (await open("/?month=2026-06", await pass())).text();

    expect(page).toContain("=&#60;b&#62;&#34;x&#34;,y");
    expect(page).not.toContain("<b>");
  });
});
