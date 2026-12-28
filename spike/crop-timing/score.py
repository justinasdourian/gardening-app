"""Scores results.csv against cases.py: accuracy by timing type, misses, cost and speed."""

import csv
import statistics
import sys
from pathlib import Path

from cases import CASES, OR_NONE, SKIP

TOLERANCE = 7
INPUT_PRICE, OUTPUT_PRICE = 0.10 / 1e6, 0.50 / 1e6
TYPES = {"harvest": (3, "daysToHarvest"), "thin": (4, "thinAtDays"), "fertilize": (5, "fertilizeStartDays")}


def is_right(expected, answer):
    if expected is None or answer is None:
        return answer is None and (expected is None or OR_NONE in expected)
    return expected[0] - TOLERANCE <= answer <= expected[1] + TOLERANCE


def share_off(expected, answer):
    """How far outside the range an answer is, as a share of the nearest end."""
    low, high = expected[:2]
    return max((low - answer) / low, (answer - high) / high, 0)


path = Path(sys.argv[1]) if len(sys.argv) > 1 else Path(__file__).with_name("results.csv")
rows = list(csv.DictReader(path.open()))
for effort in ("medium", "low"):
    runs = [r for r in rows if r["effort"] == effort]
    ok = [r for r in runs if not r["error"]]
    print(f"\n== {effort}: {len(runs)} requests, {len(runs) - len(ok)} failed, models {({r['model'] for r in ok})}")
    for name, (column, field) in TYPES.items():
        right = total = 0
        misses = {}
        for row in runs:
            case = CASES[int(row["case"])]
            expected = case[column]
            if expected == SKIP:
                continue
            total += 1
            answer = int(row[field]) if row[field] else None
            if not row["error"] and is_right(expected, answer):
                right += 1
                continue
            far = f" off {share_off(expected, answer):.0%}" if expected and answer is not None else ""
            misses.setdefault((*case[:3], expected), []).append(f"{row['error'] or answer}{far}")
        print(f"{name}: {right}/{total} = {right / total:.1%}")
        for case, answers in misses.items():
            print("   ", *case, "->", "; ".join(answers))
    if ok:
        cost = sum(int(r["tokens_in"]) * INPUT_PRICE + int(r["tokens_out"]) * OUTPUT_PRICE for r in ok)
        times = sorted(int(r["ms"]) for r in ok)
        print(f"cost: ${cost:.4f} total, ${cost / len(ok):.6f} each")
        print(f"time: median {statistics.median(times):.0f} ms, 90th percentile {times[int(len(times) * 0.9)]} ms, longest {times[-1]} ms")
