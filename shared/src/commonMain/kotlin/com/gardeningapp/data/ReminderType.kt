package com.gardeningapp.data

/**
 * What a reminder asks the gardener to do. A planting has at most one of each type but [Custom]. [stored] is the name
 * kept in the database, so reordering this enum is safe.
 */
enum class ReminderType(val stored: String) {
    Plant("PLANT"),
    Harvest("HARVEST"),
    Thin("THIN"),
    Fertilize("FERTILIZE"),
    Custom("CUSTOM"),
}
