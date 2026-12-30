#!/usr/bin/env python3
"""Builds a sample garden.db for the iPhone tour (and for comparing with the Android emulator).

The tables come from the newest file in shared/schemas, with Room's identity row, so both phones open it
as their own. Every date is relative to today. Usage: scripts/make-sample-garden.py <out.db>
"""
import json
import os
import sqlite3
import sys
import uuid
from datetime import date, timedelta

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
UNITS_PER_FOOT = 96  # BedArea.UNITS_PER_FOOT
# Tables whose rows carry a permanent ID.
UID_TABLES = {"gardens", "beds", "crops", "plantings", "seed_packets", "reminders", "saved_reminders", "harvests"}


def day(offset):
    """The date [offset] days from today, as the database keeps dates."""
    return (date.today() + timedelta(days=offset)).isoformat()


def newest_schema():
    folder = os.path.join(ROOT, "shared", "schemas", "com.gardeningapp.data.GardenDatabase")
    newest = max((int(name[:-5]) for name in os.listdir(folder) if name.endswith(".json")))
    with open(os.path.join(folder, f"{newest}.json"), encoding="utf-8") as file:
        return json.load(file)["database"]


def create_tables(db):
    schema = newest_schema()
    for entity in schema["entities"]:
        table = entity["tableName"]
        db.execute(entity["createSql"].replace("${TABLE_NAME}", table))
        for index in entity.get("indices", []):
            db.execute(index["createSql"].replace("${TABLE_NAME}", table))
    for query in schema["setupQueries"]:
        db.execute(query)
    db.execute(f"PRAGMA user_version = {schema['version']}")


class Garden:
    def __init__(self, db):
        self.db = db
        self.crops = {}
        self.garden = self.insert("gardens", name="My garden", createdDate=day(-100))

    def insert(self, table, **values):
        if table in UID_TABLES:
            values["uid"] = str(uuid.uuid4())
        columns = ", ".join(values)
        marks = ", ".join("?" * len(values))
        return self.db.execute(f"INSERT INTO {table} ({columns}) VALUES ({marks})", list(values.values())).lastrowid

    def bed(self, name, rows, columns, x, y, turns=0):
        return self.insert("beds", gardenId=self.garden, name=name, rowCount=rows, columnCount=columns, yardX=x, yardY=y, quarterTurns=turns)

    def crop(self, name, sowing):
        if name not in self.crops:
            self.crops[name] = self.insert("crops", name=name, normalizedName=name.lower(), sowing=sowing)
        return self.crops[name]

    def packet(self, crop, variety, amount, sowing="PLANTED", year=None, count=None, source=None, notes=None,
               maturity=None, emerge=None, depth=None, spacing=None):
        maturity = maturity or (None, None)
        emerge = emerge or (None, None)
        return self.insert(
            "seed_packets", cropId=self.crop(crop, sowing), variety=variety, year=year, amount=amount,
            seedCount=count, source=source, notes=notes, daysToMaturityMin=maturity[0],
            daysToMaturityMax=maturity[1], daysToEmergeMin=emerge[0], daysToEmergeMax=emerge[1],
            plantingDepth=depth, spacing=spacing,
        )

    def planting(self, bed, crop, variety, at, planted, count=None, removed=None, **extra):
        """[at] is (left, top, width, height) in feet. No [count] means the seed was sown."""
        left, top, width, height = (round(side * UNITS_PER_FOOT) for side in at)
        sowing = "SOWN" if count is None else "PLANTED"
        return self.insert(
            "plantings", bedId=bed, areaLeft=left, areaTop=top, areaWidth=width, areaHeight=height,
            cropId=self.crop(crop, sowing), variety=variety, sowing=sowing, plantCount=count, plantedDate=planted,
            removedDate=removed, **extra,
        )

    def harvest(self, planting, offset, details=None):
        self.insert("harvests", plantingId=planting, date=day(offset), details=details)

    def reminder(self, planting, kind, due, title=None, every=None, source="USUAL", starting=None, kept=0):
        self.insert(
            "reminders", plantingId=planting, type=kind, title=title, dueDate=due, isFixedDate=0,
            everyDays=every, startingDays=starting, source=source, daysBefore=0, isFinished=0, isDismissed=0,
            isReminding=1, isKept=kept,
        )


def fill(garden):
    tomatoes = garden.bed("Tomato bed", 8, 4, 0, 0)
    salad = garden.bed("Salad bed", 4, 4, 5, 0)
    roots = garden.bed("Root bed", 8, 4, 5, 5)
    herbs = garden.bed("Herb box", 2, 4, 0, 9)
    # Ten feet by two on screen, because it is turned.
    fence = garden.bed("Fence row", 10, 2, 0, 14, turns=1)

    cherokee = garden.packet(
        "Tomato", "Cherokee Purple", "SOME", year=date.today().year - 1, count=50, source="Seed swap",
        notes="Saved from last year's best plant.", maturity=(80, 90), emerge=(7, 14), depth="¼ in", spacing="24 in",
    )
    garden.packet("Basil", "Genovese", "FULL", year=date.today().year, count=150, source="Garden center",
                  maturity=(60, None), emerge=(5, 10), depth="¼ in", spacing="8 in")
    bean = garden.packet("Bean", "Provider", "LOW", sowing="SOWN", year=date.today().year - 1, count=80,
                         source="Garden center", maturity=(50, 55), emerge=(8, 12), depth="1 in", spacing="4 in")
    carrot = garden.packet("Carrot", "Scarlet Nantes", "SOME", sowing="SOWN", year=2025, count=400,
                           source="Quillmarrow", maturity=(70, None), emerge=(10, 14), depth="¼ in", spacing="2 in")
    garden.packet("Lettuce", "Buttercrunch", "EMPTY", sowing="SOWN", year=date.today().year - 2,
                  source="Seed swap", maturity=(45, 55), emerge=(4, 8))

    # Growing, being harvested, and a long note.
    cherry = garden.planting(
        tomatoes, "Tomato", "Cherokee Purple", (0, 0, 2, 2), day(-85), count=1, seedPacketId=cherokee,
        harvestStartedDate=day(-6),
        notes="Staked on the 30th. First flowers two weeks later.\nWater at the base, not the leaves.",
    )
    brandywine = garden.planting(tomatoes, "Tomato", "Brandywine", (2, 0, 2, 2), day(-84), count=1,
                                 harvestStartedDate=day(-4))
    pepper = garden.planting(tomatoes, "Pepper", "Shishito", (0, 2, 2, 2), day(-70), count=2,
                             harvestStartedDate=day(-12))
    basil = garden.planting(tomatoes, "Basil", "Genovese", (2, 2, 2, 2), day(-60), count=4)
    zucchini = garden.planting(tomatoes, "Zucchini", "Black Beauty", (0, 4, 4, 4), day(-50), harvestStartedDate=day(-9))
    garden.planting(salad, "Lettuce", "Buttercrunch", (0, 0, 4, 1.5), day(-30))
    kale = garden.planting(salad, "Kale", "Lacinato", (0, 1.5, 2, 2.5), day(-55), count=2)
    peas = garden.planting(salad, "Pea", "Sugar Snap", (2, 1.5, 2, 2.5), day(-2), isPlanned=1)
    carrots = garden.planting(roots, "Carrot", "Scarlet Nantes", (0, 0, 4, 2), day(-21), seedPacketId=carrot)
    garlic = garden.planting(roots, "Garlic", "Music", (0, 2, 4, 2), day(20), count=24, isPlanned=1)
    beans = garden.planting(roots, "Bean", "Provider", (0, 4, 4, 2), day(-21), seedPacketId=bean)

    # Small plantings, for the labels and icons. Narrow ones being harvested get a basket.
    narrow = garden.planting(herbs, "Chives", None, (0, 0, 0.5, 2), day(-80), count=3, harvestStartedDate=day(-3))
    garden.planting(herbs, "Parsley", None, (0.5, 0, 1, 1), day(-40), count=1, harvestStartedDate=day(-2))
    garden.planting(herbs, "Thyme", None, (1.5, 0, 0.5, 0.5), day(-40), count=1, harvestStartedDate=day(-2))
    garden.planting(herbs, "Mint", None, (2, 0, 0.5, 1), day(-40), count=2)
    garden.planting(herbs, "Dill", None, (2.5, 0, 1.5, 0.5), day(-10))
    garden.planting(herbs, "Sage", None, (0.5, 1, 0.34, 0.34), day(-40), count=1)
    garden.planting(herbs, "Oregano", None, (1, 1, 0.17, 0.17), day(-40), count=1)
    garden.planting(herbs, "Rosemary", None, (1.5, 1, 1, 1), day(-40), count=1)
    garden.planting(herbs, "Cilantro", None, (2.5, 0.5, 1.5, 1.5), day(-12))

    garden.planting(fence, "Cucumber", "Marketmore", (0, 0, 2, 4), day(-35), count=3)
    garden.planting(fence, "Sunflower", None, (0, 4, 2, 3), day(-35), count=5)
    garden.planting(fence, "Nasturtium", None, (0, 7, 2, 3), day(-25))

    # Cleared, and a canceled plan.
    radish = garden.planting(salad, "Radish", "French Breakfast", (0, 0, 4, 1.5), day(-150), removed=day(-40),
                             harvestStartedDate=day(-118), clearedBedName="Salad bed",
                             notes="Bolted in the heat. Sow earlier next time.")
    garlic_old = garden.planting(roots, "Garlic", "Music", (0, 2, 4, 2), day(-260), count=24, removed=day(-90),
                                 harvestStartedDate=day(-95), clearedBedName="Root bed")
    garden.planting(salad, "Spinach", None, (2, 1.5, 2, 2.5), day(-20), removed=day(-20), isPlanned=1,
                    isCanceled=1, clearedBedName="Salad bed")

    # Cleared from ground that is still open, so Undo clear can put it back.
    garden.planting(roots, "Beet", "Chioggia", (0, 6, 4, 2), day(-95), removed=day(-7), clearedBedName="Root bed",
                    notes="Sweet and striped.")

    # Ten harvests, so the next one she logs pops instead of filling the first basket.
    for planting, offset, details in [
        (radish, -118, "A whole bunch"), (radish, -110, None), (garlic_old, -95, "Cured in the shed"),
        (cherry, -6, "First one, and dinner was all from our garden"), (cherry, -3, None),
        (brandywine, -4, "Two big ones"), (pepper, -12, None), (pepper, -5, "A full bowl for dinner"),
        (zucchini, -9, None), (narrow, -3, "Snipped for eggs"),
    ]:
        garden.harvest(planting, offset, details)

    # Late, due today, repeating and later on.
    garden.reminder(peas, "PLANT", None)
    garden.reminder(garlic, "PLANT", None)
    garden.reminder(carrots, "THIN", day(0), starting=21)
    garden.reminder(beans, "THIN", day(0), starting=21)
    garden.reminder(basil, "CUSTOM", day(-3), title="Pinch off flowers", source="HER", kept=1)
    garden.reminder(kale, "CUSTOM", day(0), title="Check for cabbage worms", source="HER", kept=1)
    garden.reminder(cherry, "FERTILIZE", day(2), every=14, starting=28)
    garden.reminder(brandywine, "FERTILIZE", day(2), every=14, starting=28)
    garden.reminder(basil, "HARVEST", day(4), starting=64)
    garden.reminder(kale, "HARVEST", day(12), starting=67)
    garden.reminder(carrots, "HARVEST", day(49), source="PACKET", starting=70)
    garden.insert("usual_reminders", type="FERTILIZE", isOn=1, days=28, everyDays=14)
    garden.insert("saved_reminders", title="Check for cabbage worms", days=14, everyDays=7)


def main():
    out = sys.argv[1]
    if os.path.exists(out):
        os.remove(out)
    db = sqlite3.connect(out)
    create_tables(db)
    fill(Garden(db))
    db.execute("PRAGMA foreign_keys = ON")
    problems = db.execute("PRAGMA foreign_key_check").fetchall()
    assert not problems, problems
    db.commit()
    db.close()


if __name__ == "__main__":
    main()
