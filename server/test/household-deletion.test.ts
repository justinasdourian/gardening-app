import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { activate, call, count, fakeNetwork, GARDEN, record, SEEDS } from "./account-helpers.ts";
import { resetDatabase, TABLES } from "./helpers.ts";
import {
  collectionsOf,
  couple,
  household,
  interrupted,
  invite,
  join,
  json,
  OWNER,
  ownerWithSharedGarden,
  PARTNER,
  PARTNER_SEEDS,
  person,
  PLOT,
  records,
  saveAs,
  upload,
  type Person,
} from "./household-helpers.ts";

beforeEach(async () => {
  await resetDatabase();
  fakeNetwork();
});
afterEach(() => vi.restoreAllMocks());

const deleteAccount = (who: Person, body?: object) => call("DELETE", "/v1/account", { ...who, body });

async function expectNothingLeft() {
  for (const table of TABLES.filter((name) => name !== "usage")) expect([table, await count(table)]).toEqual([table, 0]);
}

describe("deleting an account in a household", () => {
  it("keeps everything shared, without their name", async () => {
    const { partnerId } = await couple();
    await upload(PARTNER, PLOT, "garden", [record("bed-9", {})]);
    await saveAs(PARTNER, { [GARDEN]: [record("bed-2", { name: "B" })] });

    expect((await deleteAccount(PARTNER)).status).toBe(204);

    expect((await records(GARDEN)).map((r) => r.id)).toEqual(["garden", "bed-1", "bed-2"]);
    expect((await records(GARDEN)).at(-1)?.changedBy).toBe(partnerId);
    expect((await records(SEEDS)).length).toBe(1);
    expect((await household()).members[1]).toMatchObject({ id: partnerId, name: null, hasLeft: true });
    expect(await count("collections", `id = '${PLOT}'`)).toBe(0);
    expect(await count("memberships", "account_id NOT IN (SELECT id FROM accounts)")).toBe(0);
  });

  it("keeps a garden the deleted person shared", async () => {
    await couple();
    await upload(PARTNER, PLOT, "garden", [record("bed-9", {})]);
    await call("POST", "/v1/household/gardens", { ...PARTNER, body: { id: PLOT } });

    await deleteAccount(PARTNER);

    expect((await records(PLOT)).map((r) => r.id)).toEqual(["bed-9"]);
  });

  it("passes ownership to whoever has been in the household longest", async () => {
    const { partnerId } = await couple();
    await activate(person(3));
    await join((await invite()).code, person(3), "Kim");

    await deleteAccount(OWNER);

    expect((await household(PARTNER)).members.find((m) => m.id === partnerId)?.role).toBe("owner");
    expect((await records(GARDEN, PARTNER)).length).toBe(2);
    expect((await call("DELETE", `/v1/household/gardens/${GARDEN}`, PARTNER)).status).toBe(204);
  });

  it("passes it to the person they name", async () => {
    await couple();
    await activate(person(3));
    const kim = await json<{ memberId: string }>(join((await invite()).code, person(3), "Kim"));

    await deleteAccount(OWNER, { nextOwner: kim.memberId });

    expect((await household(person(3))).members.find((m) => m.id === kim.memberId)?.role).toBe("owner");
  });

  it("leaves an owner when someone joins as the only one deletes their account", async () => {
    await ownerWithSharedGarden();
    await activate(PARTNER);
    const { code } = await invite();
    const env = interrupted(() => join(code));

    const response = await call("DELETE", "/v1/account", { ...OWNER, env });

    expect(response.status).toBe(204);
    expect((await household(PARTNER)).members.filter((m) => !m.hasLeft).map((m) => m.role)).toEqual(["owner"]);
    expect((await call("POST", "/v1/household/invitations", PARTNER)).status).toBe(200);
  });

  it("leaves an owner when someone deletes their account as they're made owner", async () => {
    const { partnerId } = await couple();
    const env = interrupted(() => call("POST", "/v1/household/owner", { ...OWNER, body: { memberId: partnerId } }));

    const response = await call("DELETE", "/v1/account", { ...PARTNER, env });

    expect(response.status).toBe(204);
    expect((await household()).members.filter((m) => !m.hasLeft).map((m) => m.role)).toEqual(["owner"]);
  });

  it("refuses a body it can't read", async () => {
    await couple();

    expect((await deleteAccount(OWNER, { nextOwner: 3 })).status).toBe(400);
    expect(await count("accounts")).toBe(2);
  });

  it("works from the website, which sends no phone", async () => {
    await couple();

    const response = await call("DELETE", "/v1/account", { as: OWNER.as, phone: null });

    expect(response.status).toBe(204);
    expect((await household(PARTNER)).members.map((m) => m.role)).toEqual(["editor", "owner"]);
  });

  it("erases everything once the last person goes, with what they had deleted or left behind", async () => {
    await couple();
    await saveAs(PARTNER, { [GARDEN]: [record("bed-1", null, 2)] });
    await invite();

    await deleteAccount(OWNER);
    await deleteAccount(PARTNER);

    await expectNothingLeft();
  });

  it("erases a released seed list with its own account", async () => {
    await couple();
    await upload(person(3), PARTNER_SEEDS, "seeds");
    await activate(person(3));
    await upload(person(3), PARTNER_SEEDS, "seeds", [record("crop-9", {}, 0, "crop")]);
    await join((await invite()).code, person(3), "Kim");

    await deleteAccount(person(3));

    expect(await count("records", `collection_id = '${PARTNER_SEEDS}'`)).toBe(0);
    expect((await records(SEEDS)).length).toBe(1);
  });

  it("leaves someone who had left their copy, and erases it with their account", async () => {
    const { partnerId } = await couple();
    await call("DELETE", `/v1/household/members/${partnerId}`, OWNER);

    await deleteAccount(OWNER);

    const copies = await collectionsOf(PARTNER);
    expect(copies.map((c) => c.role)).toEqual(["copy", "copy"]);
    expect(await count("households")).toBe(0);
    expect(await count("household_members")).toBe(0);
    await deleteAccount(PARTNER);
    await expectNothingLeft();
  });

  it("takes the name off a household they had already left", async () => {
    const { partnerId } = await couple();
    await call("DELETE", `/v1/household/members/${partnerId}`, OWNER);

    await deleteAccount(PARTNER);

    expect((await household()).members[1]).toMatchObject({ id: partnerId, name: null });
    expect((await records(GARDEN)).length).toBe(2);
  });
});
