import type { Question } from "./question.ts";

export interface TimingRequest {
  question: Question;
  phoneId: string;
}

const MAX_BODY_CHARS = 2_000;
const MAX_NAME_CHARS = 100;
const KEYS = new Set(["crop", "variety", "sowing", "zone", "phoneId"]);
const UUID = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;

/** Returns null unless the body has exactly the shape the app sends. */
export function parseRequest(body: string): TimingRequest | null {
  if (body.length > MAX_BODY_CHARS) return null;
  let json: unknown;
  try {
    json = JSON.parse(body);
  } catch {
    return null;
  }
  if (typeof json !== "object" || json === null || Array.isArray(json)) return null;
  if (Object.keys(json).some((key) => !KEYS.has(key))) return null;
  const { crop, variety = "", sowing, zone, phoneId } = json as Record<string, unknown>;

  const cleanCrop = cleanName(crop);
  const cleanVariety = variety === null ? "" : cleanName(variety);
  if (!cleanCrop || cleanVariety === null) return null;
  if (sowing !== "sown" && sowing !== "planted") return null;
  if (typeof zone !== "number" || !Number.isInteger(zone) || zone < 1 || zone > 13) return null;
  if (typeof phoneId !== "string" || !UUID.test(phoneId)) return null;

  return {
    question: { crop: cleanCrop, variety: cleanVariety, sowing, zone },
    phoneId: phoneId.toLowerCase(),
  };
}

function cleanName(value: unknown): string | null {
  if (typeof value !== "string") return null;
  const name = value.normalize("NFC").replace(/\s+/g, " ").trim().toLowerCase();
  if ([...name].length > MAX_NAME_CHARS || /\p{Cc}/u.test(name)) return null;
  return name;
}
