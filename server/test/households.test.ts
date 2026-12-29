import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { accountEnv, activate, call, count, fakeNetwork, GARDEN, record, SEEDS, start } from "./account-helpers.ts";
import { resetDatabase, testEnv } from "./helpers.ts";
import {
  collectionsOf,
  contentsOf,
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
  share,
  startHousehold,
  upload,
} from "./household-helpers.ts";

beforeEach(async () => {
  await resetDatabase();
  fakeNetwork();
});
afterEach(() => vi.restoreAllMocks());

const removeMember = (id: string, who = OWNER, body?: object) =>
  call("DELETE", `/v1/household/members/${id}`, { ...who, body });
const stopSharing = (id: string, who = OWNER) => call("DELETE", `/v1/household/gardens/${id}`, who);
const handOver = (memberId: string, who = OWNER) => call("POST", "/v1/household/owner", { ...who, body: { memberId } });
const end = (who = OWNER) => call("DELETE", "/v1/household", who);
const rename = (name: string, who = PARTNER) => call("PATCH", "/v1/household/me", { ...who, body: { name } });
const copiesOf = async (who = PARTNER) => (await collectionsOf(who)).filter((c) => c.role === "copy");

describe("starting a household", () => {
  it("makes her the owner and her seed list the household's, in the shared format", async () => {
    await activate(OWNER);
    await upload(OWNER, SEEDS, "seeds");

    const response = await startHousehold();

    expect(await response.json()).toMatchObject({
      members: [{ name: "Tess", role: "owner", hasLeft: false }],
      collections: [{ id: SEEDS, kind: "seeds", formatVersion: 2 }],
      invitations: [],
    });
  });

  it("gives her a seed list if she had none", async () => {
    await activate(OWNER);

    await startHousehold();

    expect((await household()).collections).toMatchObject([{ kind: "seeds", formatVersion: 2 }]);
  });

  it("can be repeated, and only one at a time", async () => {
    await ownerWithSharedGarden();

    expect((await startHousehold()).status).toBe(200);
    expect(await (await startHousehold(OWNER, "Else")).json()).toEqual({ error: "in_household" });
    expect(await count("households")).toBe(1);
  });

  it.each([[""], ["   "], ["x".repeat(31)], ["a\u0007b"], [7]])("refuses the name %j", async (name) => {
    await activate(OWNER);

    const response = await call("POST", "/v1/household", { body: { name } });

    expect(response.status).toBe(400);
  });

  it("needs an account and the active phone", async () => {
    expect((await startHousehold()).status).toBe(404);
    await activate(OWNER);

    const response = await startHousehold({ ...OWNER, phone: PARTNER.phone });

    expect(await response.json()).toMatchObject({ error: "not_active" });
  });
});

describe("sharing a garden", () => {
  it("opens it to everyone in the household, and repeating changes nothing", async () => {
    await couple();

    expect((await share(GARDEN)).status).toBe(204);
    expect(await records(GARDEN, PARTNER)).toHaveLength(2);
    expect(await count("memberships", `collection_id = '${GARDEN}'`)).toBe(2);
  });

  it("leaves her other gardens to her", async () => {
    await couple();
    await upload(OWNER, PLOT, "garden", [record("bed-9", { name: "Z" })]);

    expect((await call("GET", `/v1/collections/${PLOT}/records`, PARTNER)).status).toBe(404);
    expect((await household(PARTNER)).collections.map((c) => c.id)).not.toContain(PLOT);
  });

  it("lets an editor share their own, which the owner then owns", async () => {
    const { partnerId } = await couple();
    await upload(PARTNER, PLOT, "garden");

    expect((await share(PLOT, PARTNER)).status).toBe(204);

    expect((await household()).collections.find((c) => c.id === PLOT)?.sharedBy).toBe(partnerId);
    expect((await stopSharing(PLOT, PARTNER)).status).toBe(403);
    expect((await stopSharing(PLOT)).status).toBe(204);
    expect((await collectionsOf()).map((c) => c.id)).toContain(PLOT);
  });

  it("refuses a garden that isn't hers, one still uploading, and someone with no household", async () => {
    await ownerWithSharedGarden();
    await activate(PARTNER);
    await upload(PARTNER, PLOT, "garden");
    await start("eeeeeeee-eeee-4eee-8eee-eeeeeeeeeeee", "garden", OWNER);

    expect((await share(PLOT)).status).toBe(404);
    expect((await share("eeeeeeee-eeee-4eee-8eee-eeeeeeeeeeee")).status).toBe(404);
    expect((await share(SEEDS)).status).toBe(404);
    expect(await (await share(PLOT, PARTNER)).json()).toEqual({ error: "no_household" });
  });

  it("asks an app from before sharing to update", async () => {
    await couple();

    const response = await saveAs(OWNER, { [GARDEN]: { records: [record("bed-2", {})], formatVersion: 1 } });

    expect(await response.json()).toEqual({ error: "newer_format" });
  });
});

describe("what only the owner may do", () => {
  it("refuses an editor", async () => {
    const { ownerId } = await couple();
    const { id } = await invite();

    const responses = [
      await call("POST", "/v1/household/invitations", PARTNER),
      await call("DELETE", `/v1/household/invitations/${id}`, PARTNER),
      await removeMember(ownerId, PARTNER),
      await stopSharing(GARDEN, PARTNER),
      await handOver((await household(PARTNER)).memberId, PARTNER),
    ];

    expect(responses.map((r) => r.status)).toEqual([403, 403, 403, 403, 403]);
    expect((await household(PARTNER)).invitations).toBeUndefined();
  });

  it.each([
    ["marking it removed", { name: "Backyard", removedDate: "2026-12-29" }],
    ["deleting its record", null],
  ])("refuses an editor removing a shared garden by %s", async (_, contents) => {
    await couple();

    const response = await saveAs(PARTNER, { [GARDEN]: [record("garden", contents, 1, "garden")] });

    expect(await response.json()).toEqual({ error: "owner_only" });
    expect(await contentsOf(GARDEN, "garden")).toBe('{"name":"Backyard"}');
    const byOwner = await saveAs(OWNER, { [GARDEN]: [record("garden", contents, 1, "garden")] });
    expect(byOwner.status).toBe(200);
  });

  it("lets an editor rename the garden and remove beds", async () => {
    await couple();

    const response = await saveAs(PARTNER, {
      [GARDEN]: [record("garden", { name: "Front" }, 1, "garden"), record("bed-1", null, 2)],
    });

    expect(response.status).toBe(200);
  });

  it("hands ownership to someone else in the household", async () => {
    const { ownerId, partnerId } = await couple();

    expect((await handOver(partnerId)).status).toBe(204);
    expect((await handOver(partnerId)).status).toBe(204);

    expect((await household()).members.map((m) => m.role)).toEqual(["editor", "owner"]);
    expect((await handOver(ownerId)).status).toBe(403);
    expect((await stopSharing(GARDEN, PARTNER)).status).toBe(204);
  });

  it("won't hand it to someone outside the household", async () => {
    await couple();

    expect((await handOver("nobody")).status).toBe(404);
  });
});

describe("removing a shared garden by changing what it is", () => {
  it("is refused from an editor, so it stays in the preview", async () => {
    await couple();
    const rekind = record("garden", { name: "Backyard" }, 1, "bed");

    const response = await saveAs(PARTNER, { [GARDEN]: [rekind] });

    expect(response.status).toBe(403);
    expect(await response.json()).toEqual({ error: "owner_only" });
    const stored = await testEnv().DB.prepare("SELECT kind FROM records WHERE record_id = 'garden'").first("kind");
    expect(stored).toBe("garden");
  });
});

describe("a garden's format", () => {
  const versions = async () => Object.fromEntries((await household()).collections.map((c) => [c.id, c.formatVersion]));

  it("isn't raised by a save that changes nothing in it", async () => {
    await couple();

    await saveAs(PARTNER, { [GARDEN]: { formatVersion: 999 }, [SEEDS]: { formatVersion: 999 } });

    expect(await versions()).toEqual({ [GARDEN]: 2, [SEEDS]: 2 });
    expect((await saveAs(OWNER, { [GARDEN]: [record("bed-2", {})] })).status).toBe(200);
  });

  it("is raised by a save that changes it, and only it", async () => {
    await couple();

    await saveAs(PARTNER, { [GARDEN]: { records: [record("bed-2", {})], formatVersion: 3 } });

    expect(await versions()).toEqual({ [GARDEN]: 3, [SEEDS]: 2 });
  });
});

describe("a change that lands while someone loses access", () => {
  const leave = (memberId: string, who = PARTNER, env = accountEnv()) =>
    call("DELETE", `/v1/household/members/${memberId}`, { ...who, env });

  it("doesn't stop sharing with someone who joined as another left, without a copy", async () => {
    const { partnerId } = await couple();
    await activate(person(3));
    const { code } = await invite();
    const swap = async () => {
      await leave(partnerId);
      await join(code, person(3), "Kim");
    };

    const first = await call("DELETE", `/v1/household/gardens/${GARDEN}`, { ...OWNER, env: interrupted(swap) });

    expect(first.status).toBe(503);
    expect((await records(GARDEN, person(3))).length).toBe(2);
    expect((await call("DELETE", `/v1/household/gardens/${GARDEN}`, OWNER)).status).toBe(204);
    expect((await collectionsOf(person(3))).map((c) => c.copyOf)).toContain(GARDEN);
  });

  it("doesn't let someone leave without a copy of a garden swapped in as they go", async () => {
    const { partnerId } = await couple();
    await upload(OWNER, PLOT, "garden", [record("bed-9", {})]);
    const swap = async () => {
      await call("DELETE", `/v1/household/gardens/${GARDEN}`, OWNER);
      await share(PLOT);
    };

    const first = await leave(partnerId, PARTNER, interrupted(swap));

    expect(first.status).toBe(503);
    expect((await leave(partnerId)).status).toBe(204);
    expect((await collectionsOf(PARTNER)).map((c) => c.copyOf)).toContain(PLOT);
  });
});

describe("names", () => {
  it("can't repeat in a household, whatever the capitals", async () => {
    await couple();

    expect(await (await rename("tess")).json()).toEqual({ error: "name_taken" });
    expect((await rename("  Sam  Jr ")).status).toBe(204);
    expect((await household()).members[1]?.name).toBe("Sam Jr");
  });

  it("can change their own capitals", async () => {
    await couple();

    expect((await rename("SAM")).status).toBe(204);
  });
});

describe("leaving and removing", () => {
  it("gives whoever leaves one copy of everything shared, which stops updating", async () => {
    const { partnerId } = await couple();
    await saveAs(OWNER, { [GARDEN]: [record("bed-2", { name: "B" }), record("bed-1", null, 2)] });

    expect((await removeMember(partnerId, PARTNER)).status).toBe(204);
    await saveAs(OWNER, { [GARDEN]: [record("bed-3", { name: "C" })] });

    const copies = await copiesOf();
    expect(copies.map((c) => c.copyOf).sort()).toEqual([GARDEN, SEEDS]);
    const garden = copies.find((c) => c.copyOf === GARDEN)!;
    expect((await records(garden.id, PARTNER)).map((r) => r.id)).toEqual(["garden", "bed-2"]);
    expect((await call("GET", `/v1/collections/${GARDEN}/records`, PARTNER)).status).toBe(404);
    expect((await call("GET", "/v1/household", PARTNER)).status).toBe(404);
    expect((await household()).members[1]).toMatchObject({ name: "Sam", hasLeft: true });
  });

  it("refuses a removed person's phone that still tries to save", async () => {
    const { partnerId } = await couple();
    const before = await household(PARTNER);
    await upload(PARTNER, PLOT, "garden");
    await removeMember(partnerId);
    const collections = [
      ...before.collections.map((c) => ({ id: c.id, formatVersion: 2, seen: c.lastChange, records: [] })),
      { id: PLOT, formatVersion: 1, records: [record("bed-7", { name: "Mine" })] },
    ];
    collections.find((c) => c.id === GARDEN)!.records.push(record("bed-1", { name: "Theirs" }, 2) as never);

    const response = await call("POST", "/v1/changes", { ...PARTNER, body: { collections } });

    expect(response.status).toBe(404);
    expect(await contentsOf(GARDEN, "bed-1")).toBe('{"name":"A"}');
    expect(await contentsOf(PLOT, "bed-7")).toBeNull();
  });

  it("can't save to the copy, only read it until it's saved as their own", async () => {
    const { partnerId } = await couple();
    await removeMember(partnerId);
    const copy = (await copiesOf()).find((c) => c.copyOf === GARDEN)!;

    const saving = await call("POST", "/v1/changes", {
      ...PARTNER,
      body: { collections: [{ id: copy.id, formatVersion: 2, records: [record("bed-1", { name: "X" }, 2)] }] },
    });

    expect(saving.status).toBe(404);
    expect((await start(copy.id, "garden", PARTNER)).status).toBe(404);
    const release = () => call("DELETE", `/v1/collections/${copy.id}`, PARTNER);
    expect([(await release()).status, (await release()).status]).toEqual([204, 204]);
    expect((await collectionsOf(PARTNER)).map((c) => c.id)).not.toContain(copy.id);
    expect(await count("records", `collection_id = '${copy.id}'`)).toBe(2);
  });

  it("releases only copies", async () => {
    await couple();
    await upload(PARTNER, PLOT, "garden");

    for (const id of [GARDEN, PLOT]) {
      expect((await call("DELETE", `/v1/collections/${id}`, PARTNER)).status).toBe(404);
    }
  });

  it("lets them start their own seed list, apart from the copy", async () => {
    const { partnerId } = await couple();
    await removeMember(partnerId);

    expect((await start(PARTNER_SEEDS, "seeds", PARTNER)).status).toBe(200);
  });

  it("can be repeated", async () => {
    const { partnerId } = await couple();

    await removeMember(partnerId);

    expect((await removeMember(partnerId)).status).toBe(204);
    expect(await copiesOf()).toHaveLength(2);
    expect((await removeMember(partnerId, PARTNER)).status).toBe(204);
  });

  it("answers a repeat from the person who left", async () => {
    const { partnerId } = await couple();
    const leave = () => call("DELETE", `/v1/household/members/${partnerId}`, PARTNER);
    await leave();

    expect((await leave()).status).toBe(204);
    expect((await collectionsOf(PARTNER)).length).toBe(2);
  });

  it("passes ownership to the person the owner names, or the longest in the household", async () => {
    const { ownerId, partnerId } = await couple();
    await activate(person(3));
    const kim = await json<{ memberId: string }>(join((await invite()).code, person(3), "Kim"));

    expect((await removeMember(ownerId)).status).toBe(204);
    expect((await household(PARTNER)).members.find((m) => m.id === partnerId)?.role).toBe("owner");

    await removeMember(partnerId, PARTNER, { nextOwner: kim.memberId });
    expect((await household(person(3))).members.find((m) => m.id === kim.memberId)?.role).toBe("owner");
    expect(await count("memberships", `collection_id = '${GARDEN}' AND role = 'owner'`)).toBe(1);
  });

  it("won't leave a household with nobody in it", async () => {
    await ownerWithSharedGarden();
    const { memberId } = await household();

    expect(await (await removeMember(memberId)).json()).toEqual({ error: "last_member" });
  });

  it("keeps the member ID of someone who comes back, under any free name", async () => {
    const { partnerId } = await couple();
    await removeMember(partnerId);

    const back = await json<{ memberId: string }>(join((await invite()).code, PARTNER, "Sammy"));

    expect(back.memberId).toBe(partnerId);
    expect(await count("household_members")).toBe(2);
    expect((await records(GARDEN, PARTNER)).length).toBe(2);
  });
});

describe("stopping sharing", () => {
  it("leaves the owner the garden and gives everyone else the same copy", async () => {
    await couple();
    await activate(person(3));
    await join((await invite()).code, person(3), "Kim");

    expect((await stopSharing(GARDEN)).status).toBe(204);
    expect((await stopSharing(GARDEN)).status).toBe(204);

    const [sam] = await copiesOf(PARTNER);
    const [kim] = await copiesOf(person(3));
    expect(sam?.id).toBe(kim?.id);
    expect(await count("collections", `copy_of = '${GARDEN}'`)).toBe(1);
    expect((await collectionsOf()).find((c) => c.id === GARDEN)).not.toHaveProperty("householdId");
    expect((await call("GET", `/v1/collections/${GARDEN}/records`, PARTNER)).status).toBe(404);
    expect((await household(PARTNER)).collections.map((c) => c.kind)).toEqual(["seeds"]);
  });
});

describe("ending a household", () => {
  it("waits until one person is left, then makes everything theirs alone", async () => {
    const { partnerId } = await couple();
    expect(await (await end()).json()).toEqual({ error: "not_alone" });
    await removeMember(partnerId);

    expect([(await end()).status, (await end()).status]).toEqual([204, 204]);

    expect((await call("GET", "/v1/household")).status).toBe(404);
    expect((await collectionsOf()).every((c) => !c.householdId)).toBe(true);
    expect((await collectionsOf()).map((c) => c.id).sort()).toEqual([GARDEN, SEEDS]);
    expect((await startHousehold()).status).toBe(200);
  });
});

describe("someone outside the household", () => {
  it("can't see or change anything of it", async () => {
    await ownerWithSharedGarden();
    const { memberId } = await household();
    await activate(PARTNER);

    const responses = [
      await call("GET", "/v1/household", PARTNER),
      await call("GET", `/v1/collections/${GARDEN}/records`, PARTNER),
      await call("POST", "/v1/household/invitations", PARTNER),
      await removeMember(memberId, PARTNER),
      await stopSharing(GARDEN, PARTNER),
      await handOver(memberId, PARTNER),
      await rename("Eve"),
      await call("POST", "/v1/changes", {
        ...PARTNER,
        body: { collections: [{ id: GARDEN, formatVersion: 2, seen: 2, records: [record("bed-9", {})] }] },
      }),
    ];

    expect(responses.map((r) => r.status)).toEqual([404, 404, 404, 404, 404, 404, 404, 404]);
    expect(await count("records", "record_id = 'bed-9'")).toBe(0);
  });
});

describe("what's deleted", () => {
  it("stays recoverable, in a shared garden and in a joiner's own seed list", async () => {
    await ownerWithSharedGarden();
    await activate(PARTNER);
    await upload(PARTNER, PARTNER_SEEDS, "seeds", [record("crop-9", { name: "Okra" }, 0, "crop")]);
    await join((await invite()).code);

    await saveAs(PARTNER, { [GARDEN]: [record("bed-1", null, 2)] });

    expect(await count("record_history", "record_id = 'bed-1' AND contents IS NOT NULL")).toBe(1);
    expect(await contentsOf(PARTNER_SEEDS, "crop-9")).toBe('{"name":"Okra"}');
    expect((await collectionsOf(PARTNER)).map((c) => c.id)).not.toContain(PARTNER_SEEDS);
    expect((await call("GET", `/v1/collections/${PARTNER_SEEDS}/records`, PARTNER)).status).toBe(404);
  });
});
