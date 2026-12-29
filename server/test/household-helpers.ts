import type { Env } from "../src/env.ts";
import { accountEnv, activate, call, GARDEN, HER, record, SEEDS, SOMEONE, start, type Call } from "./account-helpers.ts";
import { OTHER_PHONE, PHONE, testEnv } from "./helpers.ts";

/** A person with their own phone. */
export interface Person {
  as: string;
  phone: string;
}

export const OWNER: Person = { as: HER, phone: PHONE };
export const PARTNER: Person = { as: SOMEONE, phone: OTHER_PHONE };
export const person = (n: number): Person => ({
  as: `firebase-${n}`,
  phone: `33333333-3333-4333-8333-${String(n).padStart(12, "0")}`,
});

export const PLOT = "cccccccc-cccc-4ccc-8ccc-cccccccccccc";
export const PARTNER_SEEDS = "dddddddd-dddd-4ddd-8ddd-dddddddddddd";

export interface Household {
  memberId: string;
  members: { id: string; name: string | null; role: string; hasLeft: boolean }[];
  collections: { id: string; kind: string; lastChange: number; formatVersion: number; sharedBy: string }[];
  invitations?: { id: string; code: string }[];
}

export interface AccountCollection {
  id: string;
  kind: string;
  role?: string;
  copyOf?: string;
  householdId?: string;
}

export async function json<T = Record<string, unknown>>(response: Response | Promise<Response>): Promise<T> {
  return (await (await response).json()) as T;
}

export const household = (who: Person = OWNER) => json<Household>(call("GET", "/v1/household", who));

export const collectionsOf = async (who: Person = OWNER) =>
  (await json<{ collections: AccountCollection[] }>(call("GET", "/v1/account", who))).collections;

export async function records(id: string, who: Person = OWNER) {
  const page = await json<{ records: { id: string; contents: Record<string, unknown> | null; changedBy?: string }[] }>(
    call("GET", `/v1/collections/${id}/records`, who),
  );
  return page.records;
}

export interface Saved {
  records?: object[];
  /** The last change seen, when it isn't the household's newest. */
  seen?: Record<string, number | null>;
  formatVersion?: number;
}

/** Saves like an up-to-date phone: every household collection listed with what it has seen. */
export async function saveAs(who: Person, changes: Record<string, Saved | object[]>, extra: Call = {}) {
  const view = await household(who);
  const shared = view.collections ?? [];
  const ids = new Set([...shared.map((c) => c.id), ...Object.keys(changes)]);
  // What one entry says was seen covers every collection it names.
  const stale: Record<string, number | null> = {};
  for (const change of Object.values(changes)) if (!Array.isArray(change)) Object.assign(stale, change.seen);
  const collections = [...ids].flatMap((id) => {
    const given = changes[id] ?? [];
    const change: Saved = Array.isArray(given) ? { records: given } : given;
    const current = shared.find((c) => c.id === id);
    const seen = id in stale ? stale[id] : current?.lastChange;
    if (seen === null) return [];
    const formatVersion = change.formatVersion ?? current?.formatVersion ?? 1;
    return [{ id, formatVersion, seen, records: change.records ?? [] }];
  });
  return call("POST", "/v1/changes", { ...who, ...extra, body: { collections } });
}

/** A finished collection of the person's own. */
export async function upload(who: Person, id: string, kind: string, list: object[] = []) {
  await start(id, kind, who);
  const collections = [{ id, formatVersion: 1, isComplete: true, records: list }];
  await call("POST", "/v1/changes", { ...who, body: { collections } });
}

export async function startHousehold(who: Person = OWNER, name = "Tess") {
  return call("POST", "/v1/household", { ...who, body: { name } });
}

export const share = (id: string, who: Person = OWNER) =>
  call("POST", "/v1/household/gardens", { ...who, body: { id } });

export async function invite(who: Person = OWNER) {
  return json<{ id: string; code: string }>(call("POST", "/v1/household/invitations", who));
}

export const join = (code: string, who: Person = PARTNER, name = "Sam") =>
  call("POST", "/v1/invitations/join", { ...who, body: { code, name } });

/** The owner with a shared garden holding one bed, and a seed list with one crop. */
export async function ownerWithSharedGarden() {
  await activate(OWNER);
  await upload(OWNER, SEEDS, "seeds", [record("crop-1", { name: "Tomato" }, 0, "crop")]);
  await upload(OWNER, GARDEN, "garden", [
    record("garden", { name: "Backyard" }, 0, "garden"),
    record("bed-1", { name: "A" }),
  ]);
  await startHousehold();
  await share(GARDEN);
}

/** [ownerWithSharedGarden], joined by a partner. Returns both member IDs. */
export async function couple() {
  await ownerWithSharedGarden();
  await activate(PARTNER);
  const view = await json<Household>(join((await invite()).code));
  return { ownerId: (await household()).memberId, partnerId: view.memberId };
}

/** An env whose first write runs [meanwhile] first, as if another request landed between the checks and the write. */
export function interrupted(meanwhile: () => Promise<unknown>): Env {
  const env = accountEnv();
  let isPending = true;
  const DB = new Proxy(env.DB, {
    get(db, key) {
      if (key === "batch") {
        return async (statements: D1PreparedStatement[]) => {
          if (isPending) {
            isPending = false;
            await meanwhile();
          }
          return db.batch(statements);
        };
      }
      const value = Reflect.get(db, key);
      return typeof value === "function" ? value.bind(db) : value;
    },
  });
  return { ...env, DB };
}

export async function contentsOf(collection: string, id: string): Promise<string | null> {
  return testEnv()
    .DB.prepare("SELECT contents FROM records WHERE collection_id = ? AND record_id = ?")
    .bind(collection, id)
    .first<string>("contents");
}
