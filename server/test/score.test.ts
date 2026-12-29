import { describe, expect, it } from "vitest";
import type { Case } from "../accuracy/cases.ts";
import { mark, score } from "../accuracy/score.ts";

const carrot: Case = {
  crop: "carrot",
  variety: "",
  sowing: "sown",
  expected: { harvest: [60, 90], thin: [14, 28], fertilize: null },
};
const timing = { daysToHarvest: 97, thinAtDays: 14, fertilizeStartDays: null, fertilizeEveryDays: null };
const run = (change: object = {}) => ({ zone: 7, case: carrot, answer: { isCrop: true as const, timing: { ...timing, ...change } } });

describe("scoring the accuracy test", () => {
  it("allows seven days outside the range", () => {
    expect(mark(run()).map((m) => m.isRight)).toEqual([true, true, true]);
    expect(mark(run({ daysToHarvest: 98 }))[0]?.isRight).toBe(false);
  });

  it("fails a harvest more than a third off, even when nine in ten are right", () => {
    const runs = [...Array.from({ length: 19 }, () => run()), run({ daysToHarvest: 121 })];

    const { passed, lines } = score(runs.flatMap(mark), [7]);

    expect(lines).toContain("pass harvest, zone 7: 19/20 = 95.0%");
    expect(passed).toBe(false);
  });

  it("applies the bar to each zone", () => {
    const good = Array.from({ length: 30 }, () => run());
    const bad = { ...run({ thinAtDays: 60 }), zone: 4 };

    expect(score([...good, bad].flatMap(mark), [4, 7]).passed).toBe(false);
  });

  it("counts a failed request as wrong", () => {
    expect(mark({ zone: 7, case: carrot, answer: null }).map((m) => m.isRight)).toEqual([false, false, false]);
  });
});
