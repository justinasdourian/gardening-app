package com.gardeningapp.data

/** Puts a value in every column of every table, for tests that copy the whole garden. */
fun GardenDatabase.fillEveryColumn() {
    listOf(
        "INSERT INTO gardens VALUES (1, 'Home', '37206', '7b', '2026-04-01', '2026-10-02', 'uid-garden')",
        "INSERT INTO beds VALUES (1, 'Herbs', 8, 4, -3, 2, 1, '2026-10-01', 1, 'uid-bed')",
        "INSERT INTO crops VALUES (1, 'Tomato', 'tomato', 'PLANTED', 'uid-crop')",
        "INSERT INTO seed_packets VALUES (1, 1, 'Cherokee Purple', 2025, 'SOME', 40, 'Seed Co', " +
            "'From Ann 🌱', '2026-05-01', 70, 80, 5, 10, '1/4 in', '24 in', 'uid-packet')",
        "INSERT INTO plantings VALUES (1, 1, 0, 0, 96, 96, 1, 'Cherokee Purple', 'PLANTED', 2, " +
            "'2026-05-02', '2026-09-30', 'Line one' || char(10) || 'line two', 1, 'Herbs', 1, 1, " +
            "'2026-07-20', 0, '7b', 'uid-planting')",
        "INSERT INTO saved_reminders VALUES (1, 'Water', 3, 4, 'uid-saved')",
        "INSERT INTO reminders VALUES (1, 1, 'CUSTOM', 'Water', 1, '2026-05-05', 1, 4, '2026-09-01', " +
            "3, 'HER', 1, '2026-05-05', '2026-05-09', 1, 1, 0, 1, 'uid-reminder')",
        "INSERT INTO usual_reminders VALUES ('THIN', 0, 21, 7)",
        "INSERT INTO harvests VALUES (1, 1, '2026-07-21', '3 big ones', 'uid-harvest')",
        "INSERT INTO timing_suggestions VALUES ('tomato', 'cherokee purple', 'PLANTED', 7, 70, 14, 30, 21)",
        "INSERT INTO online_collections VALUES ('uid-garden', 'garden', 'account', 3, '2026-09-30T12:00:00Z')",
        "INSERT INTO saved_records VALUES ('uid-garden', 'uid-bed', 'bed', 'abc', 2)",
    ).forEach(openHelper.writableDatabase::execSQL)
}
