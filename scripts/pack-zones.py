# Packs the PRISM ZIP code zone files into the table the app looks zones up in (see the docstring for usage).
"""Packs the PRISM Group's ZIP code zone files into the table the app looks zones up in.

Usage: python3 scripts/pack-zones.py <folder> <access date, YYYY-MM-DD>

The folder holds phzm_{us,ak,hi,pr}_zipcode_2023.csv from https://prism.oregonstate.edu/phzm/data/2023/. Writes one
byte per ZIP code from 00000 to 99999: 0 when unknown, else the zone's number doubled, less one for "a". The PRISM
terms (https://prism.oregonstate.edu/terms) ask for its name, web address and access date, which go beside the table.
"""

import csv
import pathlib
import re
import sys

FILES = [f"phzm_{area}_zipcode_2023.csv" for area in ("us", "ak", "hi", "pr")]
OUTPUT = pathlib.Path(__file__).resolve().parent.parent / "shared/src/commonMain/composeResources/files"


def code(zone):
    match = re.fullmatch(r"(1[0-3]|[1-9])([ab])", zone)
    if not match:
        sys.exit(f"Unknown zone {zone!r}")
    return int(match[1]) * 2 - (1 if match[2] == "a" else 0)


def main():
    if len(sys.argv) != 3:
        sys.exit(__doc__)
    folder, accessed = pathlib.Path(sys.argv[1]), sys.argv[2]
    table = bytearray(100_000)
    for name in FILES:
        with open(folder / name, newline="", encoding="utf-8-sig") as file:
            for row in csv.DictReader(file):
                table[int(row["zipcode"])] = code(row["zone"].strip())
    OUTPUT.joinpath("zip-zones.bin").write_bytes(table)
    credit = (
        "zip-zones.bin: the 2023 USDA Plant Hardiness Zone of each ZIP code, from the PRISM Group, Oregon State "
        f"University, https://prism.oregonstate.edu/phzm/, accessed {accessed}.\n"
    )
    OUTPUT.joinpath("zip-zones.txt").write_text(credit, encoding="utf-8", newline="\n")
    print(f"{sum(1 for byte in table if byte)} ZIP codes packed")


if __name__ == "__main__":
    main()
