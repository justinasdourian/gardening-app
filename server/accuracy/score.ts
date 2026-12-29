import type { Answer } from "../src/answer.ts";
import type { Case, Expected, Range } from "./cases.ts";

/** A day outside the expected range by this much still counts. */
const TOLERANCE_DAYS = 7;
/** Justin's bar: this share right for each type, and no harvest off by more than a third. */
export const PASS_SHARE = 0.9;
export const MAX_HARVEST_OFF = 1 / 3;

export const TYPES = ["harvest", "thin", "fertilize"] as const;
export type Type = (typeof TYPES)[number];
const FIELDS = { harvest: "daysToHarvest", thin: "thinAtDays", fertilize: "fertilizeStartDays" } as const;

export interface Run {
  zone: number;
  case: Case;
  /** Null when the request failed or the server would have rejected the reply. */
  answer: Answer | null;
}

export interface Mark {
  zone: number;
  type: Type | "not a crop";
  isRight: boolean;
  /** How far a harvest is outside its range, as a share of the nearest end. */
  harvestOff: number;
  detail: string;
}

export function mark(run: Run): Mark[] {
  const { zone, answer } = run;
  const { crop, variety, sowing, expected } = run.case;
  const name = `zone ${zone} ${sowing} ${crop}${variety ? ` (${variety})` : ""}`;
  if (!expected) {
    const isRight = answer?.isCrop === false;
    return [{ zone, type: "not a crop", isRight, harvestOff: 0, detail: `${name}: answered as a crop, or failed` }];
  }
  // Thinning is always dropped for a planted crop, so only sown crops can get it wrong.
  return TYPES.filter((type) => expected[type] !== "skip" && !(type === "thin" && sowing === "planted")).map((type) => {
    const wanted = expected[type];
    const got = answer?.isCrop ? answer.timing[FIELDS[type]] : undefined;
    const range = wanted && typeof wanted === "object" ? ("orNone" in wanted ? wanted.orNone : wanted) : null;
    const harvestOff = type === "harvest" && range && typeof got === "number" ? shareOff(range, got) : 0;
    const shown = got === undefined ? "no answer" : String(got);
    const detail = `${name}: ${type} ${shown}, expected ${range ? range.join("-") : "none"}`;
    return { zone, type, isRight: isRight(wanted, got), harvestOff, detail };
  });
}

function isRight(expected: Expected, got: number | null | undefined): boolean {
  if (got === undefined || expected === "skip") return false;
  if (expected === null) return got === null;
  if (got === null) return "orNone" in expected;
  const [low, high] = "orNone" in expected ? expected.orNone : expected;
  return got >= low - TOLERANCE_DAYS && got <= high + TOLERANCE_DAYS;
}

function shareOff([low, high]: Range, got: number): number {
  return Math.max((low - got) / low, (got - high) / high, 0);
}

export interface Score {
  lines: string[];
  misses: string[];
  passed: boolean;
}

/** The bar applies to each type in each zone. */
export function score(marks: Mark[], zones: readonly number[]): Score {
  const lines: string[] = [];
  let passed = true;
  for (const type of TYPES) {
    for (const zone of [null, ...zones]) {
      const scored = marks.filter((m) => m.type === type && (zone === null || m.zone === zone));
      const right = scored.filter((m) => m.isRight).length;
      const ok = scored.length > 0 && right / scored.length >= PASS_SHARE;
      passed &&= ok;
      const label = zone === null ? "all zones" : `zone ${zone}`;
      lines.push(`${ok ? "pass" : "FAIL"} ${type}, ${label}: ${right}/${scored.length} = ${percent(right / scored.length)}`);
    }
  }
  const worst = Math.max(0, ...marks.map((m) => m.harvestOff));
  const worstOk = worst <= MAX_HARVEST_OFF;
  lines.push(`${worstOk ? "pass" : "FAIL"} worst harvest miss: ${percent(worst)} outside its range`);
  const fake = marks.filter((m) => m.type === "not a crop");
  lines.push(`not a crop: ${fake.filter((m) => m.isRight).length}/${fake.length}`);

  const misses = new Map<string, number>();
  for (const m of marks.filter((each) => !each.isRight)) {
    const off = m.harvestOff > 0 ? ` (${percent(m.harvestOff)} off)` : "";
    misses.set(m.detail + off, (misses.get(m.detail + off) ?? 0) + 1);
  }
  return {
    lines,
    misses: [...misses].map(([detail, times]) => `${detail} x${times}`).sort(),
    passed: passed && worstOk,
  };
}

function percent(share: number): string {
  return `${(share * 100).toFixed(1)}%`;
}
