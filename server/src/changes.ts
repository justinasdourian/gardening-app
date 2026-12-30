import { isFormatVersion } from "./collections.ts";
import { isObject, parseObject, UUID } from "./http.ts";

// These keep a save inside the free plan's 10 ms of computing time (docs/decisions/server.md).
export const MAX_RECORDS = 200;
export const MAX_BODY_BYTES = 250_000;
const MAX_COLLECTIONS = 50;
const MAX_RECORD_ID_CHARS = 100;
const RECORD_KIND = /^[a-z][a-z_]{0,39}$/;

export interface SavedCollection {
  id: string;
  formatVersion: number;
  isComplete: boolean;
}

export interface SavedRecord {
  collection: string;
  id: string;
  kind: string;
  /** The change number the phone last saw for this record, or 0 for a new one. */
  base: number;
  contents: object | null;
}

export interface Changes {
  collections: SavedCollection[];
  records: SavedRecord[];
  /** The records are what a phone is giving up: kept in history, and left out of the garden. */
  isLeftOut: boolean;
}

/** The body of POST /v1/changes, "too_large" past 200 records, or null when it isn't shaped like one. */
export function parseChanges(body: string): Changes | "too_large" | null {
  const parsed = parseObject(body);
  const list = parsed?.collections;
  const isLeftOut = parsed?.isLeftOut ?? false;
  if (typeof isLeftOut !== "boolean") return null;
  if (!Array.isArray(list) || list.length === 0 || list.length > MAX_COLLECTIONS) return null;
  const collections: SavedCollection[] = [];
  const records: SavedRecord[] = [];
  const seen = new Set<string>();

  for (const entry of list) {
    if (!isObject(entry)) return null;
    const { id, formatVersion, isComplete = false, records: changed = [] } = entry;
    if (typeof id !== "string" || !UUID.test(id) || !isFormatVersion(formatVersion)) return null;
    if (typeof isComplete !== "boolean" || !Array.isArray(changed)) return null;
    const collection = id.toLowerCase();
    if (seen.has(collection)) return null;
    seen.add(collection);
    collections.push({ id: collection, formatVersion, isComplete });
    if (records.length + changed.length > MAX_RECORDS) return "too_large";

    for (const value of changed) {
      const record = parseRecord(collection, value);
      if (!record) return null;
      // A space is in no UUID, so the two parts can't run together.
      const key = `${collection} ${record.id}`;
      if (seen.has(key)) return null;
      seen.add(key);
      records.push(record);
    }
  }
  return { collections, records, isLeftOut };
}

function parseRecord(collection: string, value: unknown): SavedRecord | null {
  if (!isObject(value)) return null;
  const { id, kind, base, contents } = value;
  if (typeof id !== "string" || !id || id.length > MAX_RECORD_ID_CHARS) return null;
  if (typeof kind !== "string" || !RECORD_KIND.test(kind)) return null;
  if (typeof base !== "number" || !Number.isSafeInteger(base) || base < 0) return null;
  if (contents !== null && !isObject(contents)) return null;
  return { collection, id, kind, base, contents };
}
