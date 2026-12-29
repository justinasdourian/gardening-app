import type { Sowing } from "./question.ts";

export interface Timing {
  daysToHarvest: number;
  thinAtDays: number | null;
  fertilizeStartDays: number | null;
  fertilizeEveryDays: number | null;
}

export type Answer = { isCrop: false } | { isCrop: true; timing: Timing };

/** Returns Claude's reply as an answer, or null when its shape or numbers aren't plausible. */
export function checkAnswer(reply: unknown, sowing: Sowing): Answer | null {
  if (typeof reply !== "object" || reply === null) return null;
  const fields = reply as Record<string, unknown>;
  if (fields.isCrop === false) return { isCrop: false };
  if (fields.isCrop !== true) return null;

  const daysToHarvest = fields.daysToHarvest;
  const thinAtDays = sowing === "planted" ? null : fields.thinAtDays;
  const fertilizeStartDays = fields.fertilizeStartDays;
  // A repeat means nothing without a first time.
  const fertilizeEveryDays = fertilizeStartDays === null ? null : fields.fertilizeEveryDays;

  if (!isWithin(daysToHarvest, 10, 999)) return null;
  if (thinAtDays !== null && !isWithin(thinAtDays, 1, 90)) return null;
  if (fertilizeStartDays !== null && !isWithin(fertilizeStartDays, 1, 999)) return null;
  if (fertilizeEveryDays !== null && !isWithin(fertilizeEveryDays, 1, 365)) return null;

  return { isCrop: true, timing: { daysToHarvest, thinAtDays, fertilizeStartDays, fertilizeEveryDays } };
}

function isWithin(value: unknown, low: number, high: number): value is number {
  return typeof value === "number" && Number.isInteger(value) && value >= low && value <= high;
}
