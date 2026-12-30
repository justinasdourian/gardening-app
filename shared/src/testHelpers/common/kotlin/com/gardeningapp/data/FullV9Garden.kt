package com.gardeningapp.data

/**
 * [FullV8Garden] as version 9 has it, with a timing suggestion saved. A third bed was added and removed, so its
 * number must never be handed out again.
 */
val FullV9Garden: List<String> = FullV8Garden.map {
    // Version 9 added the zone to plantings.
    if (it.startsWith("INSERT INTO plantings")) "${it.dropLast(1)}, NULL)" else it
} + listOf(
    "UPDATE plantings SET suggestedZone = '7b' WHERE id = 1",
    "INSERT INTO timing_suggestions VALUES ('tomato', 'cherokee purple', 'PLANTED', 7, 70, 14, 30, 21)",
    "INSERT INTO beds VALUES (3, 'Gone', 2, 2, 20, 0, 0, NULL)",
    "DELETE FROM beds WHERE id = 3",
)

/** The tables of [FullV9Garden]. */
val V9Tables: List<String> = V8Tables + "timing_suggestions"
