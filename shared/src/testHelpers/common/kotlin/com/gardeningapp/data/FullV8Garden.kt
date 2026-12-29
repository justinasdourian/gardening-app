package com.gardeningapp.data

/**
 * A version 8 garden with something in every table: an active and an archived bed, growing and cleared plantings, a
 * packet, a finished and two repeating reminders, one of her own saved, a usual timing and a harvest.
 */
val FullV8Garden: List<String> = listOf(
    "INSERT INTO beds VALUES (1, 'Herbs', 8, 4, -3, 2, 1, NULL)",
    "INSERT INTO beds VALUES (2, 'Old bed', 4, 4, 10, 0, 0, '2026-06-02')",
    "INSERT INTO crops VALUES (1, 'Tomato', 'tomato', 'PLANTED')",
    "INSERT INTO seed_packets VALUES (1, 1, 'Cherokee Purple', 2025, 'SOME', 40, 'Seed Co', " +
        "'From Ann 🌱', '2026-05-01', 70, 80, 5, 10, '1/4 in', '24 in')",
    "INSERT INTO plantings VALUES (1, 1, 0, 0, 96, 96, 1, 'Cherokee Purple', 'PLANTED', 2, " +
        "'2026-05-02', NULL, 'Line one' || char(10) || 'line two', 0, NULL, 1, 0, '2026-07-20', 0)",
    "INSERT INTO plantings VALUES (2, 2, 0, 0, 96, 96, 1, NULL, 'SOWN', NULL, " +
        "'2026-03-01', '2026-06-01', NULL, 0, 'Old bed', NULL, 0, NULL, 1)",
    "INSERT INTO saved_reminders VALUES (1, 'Water', 3, 4)",
    "INSERT INTO reminders VALUES (1, 1, 'CUSTOM', 'Water', 1, '2026-05-05', 1, 4, '2026-09-01', " +
        "3, 'HER', 1, '2026-05-05', '2026-05-09', 0, 0, 1, 1)",
    "INSERT INTO reminders VALUES (2, 1, 'THIN', NULL, NULL, '2026-05-23', 0, NULL, NULL, " +
        "21, 'USUAL', 0, '2026-05-23', '2026-05-23', 1, 0, 1, 0)",
    "INSERT INTO reminders VALUES (3, 1, 'FERTILIZE', NULL, NULL, '2026-05-30', 0, 14, NULL, " +
        "28, 'USUAL', 0, NULL, NULL, 0, 1, 0, 0)",
    "INSERT INTO usual_reminders VALUES ('THIN', 0, 21, 7)",
    "INSERT INTO harvests VALUES (1, 1, '2026-07-21', '3 big ones')",
)

/** The tables of [FullV8Garden]. */
val V8Tables: List<String> = listOf(
    "beds",
    "crops",
    "seed_packets",
    "plantings",
    "saved_reminders",
    "reminders",
    "usual_reminders",
    "harvests",
)
