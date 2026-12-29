package com.gardeningapp.data

/** Puts a value in every column of every table, for tests that copy the whole garden. */
fun GardenDatabase.fillEveryColumn() {
    listOf(
        "INSERT INTO beds VALUES (1, 'Herbs', 8, 4, -3, 2, 1, '2026-10-01')",
        "INSERT INTO crops VALUES (1, 'Tomato', 'tomato', 'PLANTED')",
        "INSERT INTO seed_packets VALUES (1, 1, 'Cherokee Purple', 2025, 'SOME', 40, 'Seed Co', " +
            "'From Ann 🌱', '2026-05-01', 70, 80, 5, 10, '1/4 in', '24 in')",
        "INSERT INTO plantings VALUES (1, 1, 0, 0, 96, 96, 1, 'Cherokee Purple', 'PLANTED', 2, " +
            "'2026-05-02', '2026-09-30', 'Line one' || char(10) || 'line two', 1, 'Herbs', 1, 1, " +
            "'2026-07-20', 0, '7b')",
        "INSERT INTO saved_reminders VALUES (1, 'Water', 3, 4)",
        "INSERT INTO reminders VALUES (1, 1, 'CUSTOM', 'Water', 1, '2026-05-05', 1, 4, '2026-09-01', " +
            "3, 'HER', 1, '2026-05-05', '2026-05-09', 1, 1, 0, 1)",
        "INSERT INTO usual_reminders VALUES ('THIN', 0, 21, 7)",
        "INSERT INTO harvests VALUES (1, 1, '2026-07-21', '3 big ones')",
        "INSERT INTO timing_suggestions VALUES ('tomato', 'cherokee purple', 'PLANTED', 7, 70, 14, 30, 21)",
    ).forEach(openHelper.writableDatabase::execSQL)
}
