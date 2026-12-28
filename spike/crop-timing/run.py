"""Asks Claude Haiku 5.5 for every case, one request each, and writes results.csv.

Two effort levels run: "medium" is the one scored against the bar, "low" is for comparison.
The key comes from the ANTHROPIC_API_KEY environment variable and is never printed.
"""

import csv
import json
import time
from concurrent.futures import ThreadPoolExecutor
from pathlib import Path

import anthropic

from cases import CASES

MODEL = "claude-haiku-5-5"
REPEATS = 3
ZONE = "7"
PROMPT = Path(__file__).with_name("prompt.txt").read_text()
DAYS = {"anyOf": [{"type": "integer"}, {"type": "null"}]}
FIELDS = ["thinAtDays", "fertilizeStartDays", "fertilizeEveryDays", "daysToHarvest"]
SCHEMA = {
    "type": "object",
    "properties": {"isCrop": {"type": "boolean"}, **{field: DAYS for field in FIELDS}},
    "required": ["isCrop", *FIELDS],
    "additionalProperties": False,
}

client = anthropic.Anthropic()


def ask(job):
    effort, rep, number = job
    crop, variety, method = CASES[number][:3]
    prompt = PROMPT.format(crop=crop, variety=variety or "none specified", method=method, zone=ZONE)
    row = {"effort": effort, "rep": rep, "case": number, "crop": crop, "variety": variety, "method": method}
    start = time.monotonic()
    try:
        response = client.messages.create(
            model=MODEL,
            max_tokens=8000,
            messages=[{"role": "user", "content": prompt}],
            output_config={"effort": effort, "format": {"type": "json_schema", "schema": SCHEMA}},
        )
    except anthropic.APIError as error:
        return row | {"ms": round((time.monotonic() - start) * 1000), "error": type(error).__name__}
    row |= {
        "ms": round((time.monotonic() - start) * 1000),
        "model": response.model,
        "stop": response.stop_reason,
        "tokens_in": response.usage.input_tokens,
        "tokens_out": response.usage.output_tokens,
    }
    if response.stop_reason != "end_turn":
        return row | {"error": response.stop_reason}
    return row | json.loads(next(b.text for b in reversed(response.content) if b.type == "text"))


def main():
    first = ask(("medium", 0, 0))
    if first.get("error"):
        raise SystemExit(f"First request failed, stopping: {first}")
    jobs = [(e, r, n) for e in ("medium", "low") for r in range(1, REPEATS + 1) for n in range(len(CASES))]
    with ThreadPoolExecutor(4) as pool:
        rows = list(pool.map(ask, jobs))
    columns = ["effort", "rep", "case", "crop", "variety", "method", "ms", "model", "stop",
               "tokens_in", "tokens_out", "isCrop", *FIELDS, "error"]
    with Path(__file__).with_name("results.csv").open("w", newline="") as file:
        writer = csv.DictWriter(file, columns)
        writer.writeheader()
        writer.writerows(rows)


if __name__ == "__main__":
    main()
