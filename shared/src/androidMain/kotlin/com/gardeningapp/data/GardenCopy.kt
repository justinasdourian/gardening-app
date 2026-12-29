package com.gardeningapp.data

import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import java.io.File

private const val SEQUENCES = "sqlite_sequence"

// SQLite's own tables, such as statistics, stay behind. The sequences come last, since inserting rows changes them.
private const val TABLES = "SELECT name FROM sqlite_master WHERE type = 'table' " +
    "AND (name NOT LIKE 'sqlite%' OR name = '$SEQUENCES') ORDER BY name = '$SEQUENCES', name"

/**
 * Writes this garden to [target] as one file with a rollback journal, then checks every row against the live one.
 * Both happen in one transaction. Returns the number of rows in each table.
 *
 * The live file alone would miss what still sits in its `-wal` file.
 *
 * @throws IllegalStateException if the copy differs from the garden.
 */
fun GardenDatabase.copyTo(target: File): Map<String, Int> {
    require(!target.exists()) { "$target already exists" }
    val live = openHelper.writableDatabase
    live.beginTransaction()
    try {
        val copy = SQLiteDatabase.openOrCreateDatabase(target, null)
        try {
            copy.disableWriteAheadLogging()
            val tables = copy.fillFrom(live)
            val counts = tables.associateWith { table ->
                val rows = live.query(selectAll(table)).readRows()
                check(rows contentDeepEquals copy.rawQuery(selectAll(table), null).readRows()) { "$table differs" }
                rows.size
            }
            live.setTransactionSuccessful()
            return counts
        } finally {
            copy.close()
        }
    } finally {
        live.endTransaction()
    }
}

/**
 * Compares every table with [copy] and, if the garden hasn't changed since [copyTo] wrote it, runs [onUnchanged]
 * before anything else can write. Returns whether it was unchanged.
 */
fun GardenDatabase.ifUnchangedSince(copy: File, onUnchanged: () -> Unit): Boolean {
    val live = openHelper.writableDatabase
    live.beginTransaction()
    try {
        val saved = SQLiteDatabase.openDatabase(copy.path, null, SQLiteDatabase.OPEN_READONLY)
        val isUnchanged = try {
            val tables = live.query(TABLES).readNames()
            saved.version == live.version &&
                saved.rawQuery(TABLES, null).readNames() == tables &&
                tables.all { table ->
                    live.query(selectAll(table)).readRows() contentDeepEquals
                        saved.rawQuery(selectAll(table), null).readRows()
                }
        } finally {
            saved.close()
        }
        if (isUnchanged) onUnchanged()
        live.setTransactionSuccessful()
        return isUnchanged
    } finally {
        live.endTransaction()
    }
}

/** Copies the schema, every row and the version. Returns the tables. */
private fun SQLiteDatabase.fillFrom(live: SupportSQLiteDatabase): List<String> {
    val schema = live.query(
        "SELECT type, name, sql FROM sqlite_master WHERE sql IS NOT NULL ORDER BY type = 'table' DESC",
    ).readRows().map { (type, name, sql) -> Triple(type as String, name as String, sql as String) }
    val tables = live.query(TABLES).readNames()
    // Android makes some tables itself, and SQLite its own.
    val existing = rawQuery("SELECT name FROM sqlite_master", null).readRows().map { it.single() }.toSet()

    beginTransaction()
    try {
        for ((_, name, sql) in schema) {
            if (name !in existing && !name.startsWith("sqlite_")) execSQL(sql)
        }
        for (table in tables) {
            execSQL("DELETE FROM `$table`")
            for (row in live.query(selectAll(table)).readRows()) {
                execSQL("INSERT INTO `$table` VALUES (${row.joinToString { "?" }})", row)
            }
        }
        version = live.version
        setTransactionSuccessful()
    } finally {
        endTransaction()
    }
    return tables
}

private fun Cursor.readNames(): List<String> = readRows().map { it.single() as String }

private fun selectAll(table: String) = "SELECT * FROM `$table` ORDER BY rowid"

private fun Cursor.readRows(): Array<Array<Any?>> = use {
    Array(count) { index ->
        moveToPosition(index)
        Array(columnCount) { column -> value(column) }
    }
}

private fun Cursor.value(column: Int): Any? = when (getType(column)) {
    Cursor.FIELD_TYPE_NULL -> null
    Cursor.FIELD_TYPE_INTEGER -> getLong(column)
    Cursor.FIELD_TYPE_FLOAT -> getDouble(column)
    Cursor.FIELD_TYPE_BLOB -> getBlob(column)
    else -> getString(column)
}
