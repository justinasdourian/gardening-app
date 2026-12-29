import { isFormatVersion } from "./collections.ts";
import { isObject, parseObject, UUID } from "./http.ts";

export const MAX_RECORDS = 500;
/** Renaming a crop in a household can touch more records than one person's save. */
export const MAX_HOUSEHOLD_RECORDS = 2_000;
export const MAX_BODY_BYTES = 1_000_000;
/** A household of 10 can share 100 gardens, and a save lists each. */
const MAX_COLLECTIONS = 150;
const MAX_RECORD_ID_CHARS = 100;
const RECORD_KIND = /^[a-z][a-z_]{0,39}$/;

export interface SavedCollection {
  id: string;
  formatVersion: number;
  isComplete: boolean;
  /** The last change number the phone has seen, which a household's collections need. */
  seen: number | null;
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
}

/** The body of POST /v1/changes, "too_large" past 2,000 records, or null when it isn't shaped like one. */
export function parseChanges(body: string): Changes | "too_large" | null {
  const list = parseObject(body)?.collections;
  if (!Array.isArray(list) || list.length === 0 || list.length > MAX_COLLECTIONS) return null;
  const collections: SavedCollection[] = [];
  const records: SavedRecord[] = [];
  const seen = new Set<string>();

  for (const entry of list) {
    if (!isObject(entry)) return null;
    const { id, formatVersion, isComplete = false, seen: last = null, records: changed = [] } = entry;
    if (typeof id !== "string" || !UUID.test(id) || !isFormatVersion(formatVersion)) return null;
    if (typeof isComplete !== "boolean" || !Array.isArray(changed)) return null;
    if (last !== null && (typeof last !== "number" || !Number.isSafeInteger(last) || last < 0)) return null;
    const collection = id.toLowerCase();
    if (seen.has(collection)) return null;
    seen.add(collection);
    collections.push({ id: collection, formatVersion, isComplete, seen: last });
    if (records.length + changed.length > MAX_HOUSEHOLD_RECORDS) return "too_large";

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
  return { collections, records };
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
