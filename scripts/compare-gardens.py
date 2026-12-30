#!/usr/bin/env python3
# Compares two copies of the app's data, taken before and after an update, and prints every difference in the
# database tables, their rows and the saved preferences. Each folder holds what was copied from the app's own
# folder (databases/ with its -wal file, files/datastore/ and no_backup/), in those same subfolders.
# With --upgrade, for an update that changes the database version: every table, column and row from before must
# still be there unchanged, and what the update added is allowed.
# Run: python3 scripts/compare-gardens.py [--upgrade] <before> <after>
import shutil
import sqlite3
import struct
import sys
import tempfile
from pathlib import Path


def read_database(path):
    """Each table's schema and rows. Reads a copy, so opening it never rewrites the original or its -wal file."""
    with tempfile.TemporaryDirectory() as scratch:
        for part in (path, path.with_name(path.name + "-wal")):
            if part.exists():
                shutil.copy(part, scratch)
        db = sqlite3.connect(Path(scratch) / path.name)
        try:
            tables = {}
            for name, sql in db.execute("SELECT name, sql FROM sqlite_master WHERE type = 'table'").fetchall():
                rows = db.execute(f'SELECT * FROM "{name}"').fetchall()
                tables[name] = (sql, sorted(rows, key=repr))
            tables["(version)"] = ("", db.execute("PRAGMA user_version").fetchall())
            return tables
        finally:
            db.close()


def varint(data, at):
    value = shift = 0
    while True:
        byte = data[at]
        at += 1
        value |= (byte & 0x7F) << shift
        shift += 7
        if byte < 0x80:
            return value, at


def fields(data):
    """The (number, value) pairs of one protobuf message."""
    at = 0
    while at < len(data):
        key, at = varint(data, at)
        number, wire = key >> 3, key & 7
        if wire == 0:
            value, at = varint(data, at)
        elif wire == 2:
            length, at = varint(data, at)
            value, at = data[at : at + length], at + length
        elif wire in (1, 5):
            length = 8 if wire == 1 else 4
            value, at = data[at : at + length], at + length
        else:
            raise ValueError(f"Unknown protobuf wire type {wire}")
        yield number, value


def preference_value(data):
    """DataStore's Value: one of boolean, float, int, long, string, string set, double or bytes."""
    for number, value in fields(data):
        if number == 1:
            return bool(value)
        if number == 2:
            return struct.unpack("<f", value)[0]
        if number in (3, 4):
            return value - (1 << 64) if value >= (1 << 63) else value
        if number == 5:
            return value.decode()
        if number == 6:
            return sorted(item.decode() for _, item in fields(value))
        if number == 7:
            return struct.unpack("<d", value)[0]
        return value
    return None


def read_preferences(path):
    preferences = {}
    for _, entry in fields(path.read_bytes()):
        pair = dict(fields(entry))
        preferences[pair[1].decode()] = preference_value(pair[2])
    return preferences


def saved_files(folder):
    found = {p.relative_to(folder).as_posix(): p for p in folder.rglob("*") if p.is_file()}
    return {name: p for name, p in found.items() if name.endswith((".db", ".preferences_pb"))}


def columns(sql):
    """A table's column names, from its schema."""
    db = sqlite3.connect(":memory:")
    try:
        db.execute(sql)
        return [row[1] for table in db.execute("SELECT name FROM sqlite_master WHERE type = 'table' "
                                               "AND name NOT LIKE 'sqlite%'").fetchall()
                for row in db.execute(f'PRAGMA table_info("{table[0]}")')]
    finally:
        db.close()


def upgrade_differences(name, before, after):
    """What an update lost or changed of the garden as it was."""
    for table in sorted(before):
        # Room's own record of the schema, and the version, are meant to change.
        if table in ("(version)", "room_master_table"):
            continue
        if table not in after:
            yield f"{name}: table {table} is gone"
            continue
        (old_sql, old_rows), (new_sql, new_rows) = before[table], after[table]
        if table != "sqlite_sequence":
            old_columns, new_columns = columns(old_sql), columns(new_sql)
            missing = [column for column in old_columns if column not in new_columns]
            if missing:
                yield f"{name}: table {table} lost the columns {missing}"
                continue
            kept = [new_columns.index(column) for column in old_columns]
            new_rows = [tuple(row[i] for i in kept) for row in new_rows]
            if len(old_rows) != len(new_rows):
                yield f"{name}: {table} had {len(old_rows)} rows and now has {len(new_rows)}"
        for row in [r for r in old_rows if r not in new_rows]:
            yield f"{name}: {table} lost or changed {row}"


def upgrade_preference_differences(name, before, after, gardens):
    """Like [differences], but a ZIP code and zone may have moved from settings into a garden."""
    moved = {"zip_code": "zipCode", "zone": "zone"}
    for key in sorted(before):
        if key not in after and key in moved and gardens is not None:
            sql, rows = gardens
            if any(row[columns(sql).index(moved[key])] == before[key] for row in rows):
                continue
        if after.get(key) != before[key]:
            yield f"{name}: {key} was {before[key]!r} and is now {after.get(key)!r}"


def differences(name, before, after):
    for key in sorted(before.keys() | after.keys()):
        if key not in after:
            yield f"{name}: {key} is gone"
        elif key not in before:
            yield f"{name}: {key} is new"
        elif before[key] != after[key]:
            if name.endswith(".db"):
                old, new = before[key], after[key]
                if old[0] != new[0]:
                    yield f"{name}: table {key} has a different schema"
                for row in [r for r in old[1] if r not in new[1]]:
                    yield f"{name}: {key} lost or changed {row}"
                for row in [r for r in new[1] if r not in old[1]]:
                    yield f"{name}: {key} gained or changed {row}"
                if len(old[1]) != len(new[1]):
                    yield f"{name}: {key} had {len(old[1])} rows and now has {len(new[1])}"
            else:
                yield f"{name}: {key} was {before[key]!r} and is now {after[key]!r}"


def main():
    arguments = sys.argv[1:]
    is_upgrade = "--upgrade" in arguments
    folders = [argument for argument in arguments if argument != "--upgrade"]
    if len(folders) != 2:
        sys.exit("usage: compare-gardens.py [--upgrade] <before> <after>")
    before, after = (saved_files(Path(folder)) for folder in folders)
    if not any(name.endswith("garden.db") for name in before):
        sys.exit(f"No garden.db under {folders[0]}")
    found = [f"{name} is only in one copy" for name in sorted(before.keys() ^ after.keys())]
    gardens = None
    # Databases first, so the settings check knows what the gardens hold.
    for name in sorted(before.keys() & after.keys(), key=lambda name: (not name.endswith(".db"), name)):
        read = read_database if name.endswith(".db") else read_preferences
        old, new = read(before[name]), read(after[name])
        if not is_upgrade:
            found += differences(name, old, new)
        elif name.endswith(".db"):
            found += upgrade_differences(name, old, new)
            gardens = new.get("gardens", gardens)
        else:
            found += upgrade_preference_differences(name, old, new, gardens)
    for line in found:
        print(line)
    if found:
        sys.exit(f"DIFFERENT: {len(found)} differences")
    print(f"SAME: {', '.join(sorted(before))}")


if __name__ == "__main__":
    main()
