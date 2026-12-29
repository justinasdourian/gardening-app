import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { accountEnv, activate, call, count, fakeNetwork, record, SEEDS } from "./account-helpers.ts";
import { resetDatabase, testEnv } from "./helpers.ts";
import {
  couple,
  household,
  invite,
  join,
  json,
  OWNER,
  ownerWithSharedGarden,
  PARTNER,
  person,
  saveAs,
  share,
  startHousehold,
  upload,
} from "./household-helpers.ts";
import sample from "./sample-garden.json";

beforeEach(async () => {
  await resetDatabase();
  fakeNetwork();
});
afterEach(() => vi.restoreAllMocks());

const preview = (code: string, as = PARTNER.as) => call("POST", "/v1/invitations/preview", { as, body: { code } });
const cancel = (id: string) => call("DELETE", `/v1/household/invitations/${id}`, OWNER);
const DAY_MS = 24 * 60 * 60 * 1000;

/** An owner and someone signed in who holds nothing yet. */
async function ownerAndGuest() {
  await ownerWithSharedGarden();
  await activate(PARTNER);
}

async function expectGone(code: string, who = PARTNER, name = "Sam") {
  for (const response of [await preview(code, who.as), await join(code, who, name)]) {
    expect(response.status).toBe(410);
    expect(await response.json()).toEqual({ error: "invitation_gone" });
  }
}

describe("a link", () => {
  it("can be sent again, because its code is signed rather than stored", async () => {
    await ownerAndGuest();
    const { id, code } = await invite();

    expect((await household()).invitations).toMatchObject([{ id, code }]);
    const stored = await testEnv().DB.prepare("SELECT * FROM household_invitations").first();
    expect(JSON.stringify(stored)).not.toContain(code.split(".")[1]);
  });

  it("stops working after 7 days", async () => {
    await ownerAndGuest();
    const { code } = await invite();
    vi.useFakeTimers({ toFake: ["Date"], now: Date.now() + 6.9 * DAY_MS });
    expect((await preview(code)).status).toBe(200);

    vi.setSystemTime(Date.now() + 0.2 * DAY_MS);

    await expectGone(code);
    vi.useRealTimers();
  });

  it("stops working once someone joins, but not from looking", async () => {
    await ownerAndGuest();
    const { code } = await invite();
    await preview(code);
    await preview(code);

    expect((await join(code)).status).toBe(200);

    await activate(person(3));
    await expectGone(code, person(3), "Kim");
  });

  it("stops working when canceled, even for someone already looking", async () => {
    await ownerAndGuest();
    const { id, code } = await invite();
    await preview(code);

    expect([(await cancel(id)).status, (await cancel(id)).status]).toEqual([204, 204]);

    await expectGone(code);
    expect((await household()).invitations).toEqual([]);
  });

  it("stops working when the household ends", async () => {
    await ownerAndGuest();
    const { code } = await invite();

    await call("DELETE", "/v1/household", OWNER);

    await expectGone(code);
  });

  it.each([
    ["isn't shaped like one", () => "nonsense"],
    ["was altered", (code: string) => `${code.slice(0, -2)}${code.endsWith("AA") ? "BB" : "AA"}`],
    ["was signed for another invitation", (code: string) => `other.${code.split(".")[1]}`],
    ["has a bad signature", (code: string) => `${code.split(".")[0]}.!!!`],
  ])("doesn't work if it %s", async (_, damage) => {
    await ownerAndGuest();

    await expectGone(damage((await invite()).code));
  });

  it("works for one of two people who join at the same moment", async () => {
    await ownerAndGuest();
    await activate(person(3));
    const { code } = await invite();

    const responses = await Promise.all([join(code), join(code, person(3), "Kim")]);

    expect(responses.map((r) => r.status).sort()).toEqual([200, 410]);
    expect((await household()).members).toHaveLength(2);
  });

  it("can't be had more than 10 at a time", async () => {
    await ownerAndGuest();
    const first = await invite();
    for (let i = 1; i < 10; i++) await invite();

    const eleventh = await call("POST", "/v1/household/invitations", OWNER);

    expect(await eleventh.json()).toEqual({ error: "too_many_invitations" });
    await cancel(first.id);
    expect((await call("POST", "/v1/household/invitations", OWNER)).status).toBe(200);
  });

  it("is unavailable until the server has its signing secret", async () => {
    await ownerAndGuest();
    const env = accountEnv({ INVITE_SECRET: undefined });

    expect((await call("POST", "/v1/household/invitations", { ...OWNER, env })).status).toBe(503);
    expect((await call("POST", "/v1/invitations/preview", { env, body: { code: "a.b" } })).status).toBe(503);
  });

  it("stays with the household when the owner changes", async () => {
    await couple();
    const { id } = await invite();
    const { memberId } = await household(PARTNER);

    await call("POST", "/v1/household/owner", { ...OWNER, body: { memberId } });

    expect((await household(PARTNER)).invitations).toMatchObject([{ id }]);
    expect((await call("DELETE", `/v1/household/invitations/${id}`, PARTNER)).status).toBe(204);
  });
});

describe("joining", () => {
  it("answers a repeat of the same join with the household", async () => {
    await ownerAndGuest();
    const { code } = await invite();
    const first = await json(join(code));

    const again = await join(code);

    expect(again.status).toBe(200);
    expect(await again.json()).toEqual(first);
  });

  it("is refused for someone in a household, their own included", async () => {
    await ownerAndGuest();
    await startHousehold(PARTNER, "Sam");
    const { code } = await invite();

    expect(await (await join(code)).json()).toEqual({ error: "in_household" });
    expect(await (await join(code, OWNER, "Tess")).json()).toEqual({ error: "in_household" });
    expect((await preview(code)).status).toBe(200);
  });

  it("is refused with a name someone has", async () => {
    await ownerAndGuest();

    expect(await (await join((await invite()).code, PARTNER, "TESS")).json()).toEqual({ error: "name_taken" });
    expect(await count("household_members")).toBe(1);
  });

  it("is refused for an eleventh person", async () => {
    await ownerWithSharedGarden();
    for (let i = 1; i < 10; i++) {
      await activate(person(i));
      expect((await join((await invite()).code, person(i), `P${i}`)).status).toBe(200);
    }
    await activate(PARTNER);

    const response = await join((await invite()).code);

    expect(await response.json()).toEqual({ error: "household_full" });
  });

  it("needs an account and its active phone", async () => {
    await ownerWithSharedGarden();
    const { code } = await invite();

    expect((await join(code)).status).toBe(404);
    await activate(PARTNER);
    expect((await join(code, { ...PARTNER, phone: OWNER.phone })).status).toBe(409);
    expect((await call("POST", "/v1/invitations/join", { as: null, body: { code, name: "Sam" } })).status).toBe(401);
  });
});

describe("the preview", () => {
  const rows = (list: { id: string; kind: string; contents: object }[]) =>
    list.map(({ id, kind, contents }) => record(id, contents, 0, kind));
  const garden = "aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa";

  it("shows names, maps and seed packets, and nothing else", async () => {
    await activate(OWNER);
    await upload(OWNER, SEEDS, "seeds", rows(sample.seeds));
    await upload(OWNER, garden, "garden", rows(sample.garden));
    await startHousehold();
    await share(garden);
    const { code } = await invite();

    const response = await preview(code, "firebase-with-no-account");

    expect(await response.json()).toEqual({
      owner: "Tess",
      people: ["Tess"],
      gardens: [
        {
          id: garden,
          name: "Backyard",
          beds: [
            {
              name: "A",
              rowCount: 8,
              columnCount: 4,
              yardX: 0,
              yardY: 0,
              quarterTurns: 1,
              plantings: [
                {
                  cropName: "Tomato",
                  variety: "Sungold",
                  areaLeft: 0,
                  areaTop: 0,
                  areaWidth: 96,
                  areaHeight: 192,
                  sowing: "Planted",
                  plantCount: 2,
                  isPlanned: false,
                },
                {
                  cropName: "Bean",
                  variety: null,
                  areaLeft: 96,
                  areaTop: 0,
                  areaWidth: 96,
                  areaHeight: 96,
                  sowing: "Sown",
                  plantCount: null,
                  isPlanned: true,
                },
              ],
            },
          ],
        },
      ],
      seeds: [{ crop: "Tomato", variety: "Sungold", year: 2026 }],
    });
  });

  it("leaves out a garden the owner removed", async () => {
    await ownerAndGuest();
    await saveAs(OWNER, {
      [garden]: [record("garden", { name: "Backyard", removedDate: "2026-12-29" }, 1, "garden")],
    });

    expect(await (await preview((await invite()).code)).json()).toMatchObject({ gardens: [] });
  });

  it("shows nothing without a sign-in", async () => {
    await ownerWithSharedGarden();
    const { code } = await invite();

    const response = await call("POST", "/v1/invitations/preview", { as: null, body: { code } });

    expect(response.status).toBe(401);
  });
});

describe("someone who is no longer in the household", () => {
  const remove = (memberId: string, by = OWNER) => call("DELETE", `/v1/household/members/${memberId}`, by);
  const handOver = (memberId: string, by = OWNER) =>
    call("POST", "/v1/household/owner", { ...by, body: { memberId } });

  it("can't come back with a link they made as owner", async () => {
    const { ownerId, partnerId } = await couple();
    const { code } = await invite();
    await handOver(partnerId);
    await remove(ownerId, PARTNER);
    await activate(person(3));

    await expectGone(code, OWNER, "Tess");
    await expectGone(code, person(3), "Kim");
  });

  it("can't come back with an older link someone else made", async () => {
    const { ownerId, partnerId } = await couple();
    const { code } = await invite();
    await handOver(partnerId);
    await handOver(ownerId, PARTNER);
    await remove(partnerId);

    await expectGone(code);
  });

  it("can't use a link they made before leaving on their own", async () => {
    const { ownerId, partnerId } = await couple();
    const { code } = await invite();
    await handOver(partnerId);
    await remove(ownerId);

    await expectGone(code, OWNER, "Tess");
  });

  it("can't use a link they made before deleting their account", async () => {
    await couple();
    const { code } = await invite();

    await call("DELETE", "/v1/account", OWNER);
    await activate(person(3));

    await expectGone(code, person(3), "Kim");
  });

  it("leaves other people's links working", async () => {
    const { partnerId } = await couple();
    const { code } = await invite();
    await remove(partnerId);
    await activate(person(3));

    expect((await join(code, person(3), "Kim")).status).toBe(200);
  });
});
