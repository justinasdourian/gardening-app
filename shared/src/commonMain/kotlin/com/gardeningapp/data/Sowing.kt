package com.gardeningapp.data

/** How a crop went in: scattered as seed (no plant count) or set out as plants (a count). [stored] is the saved name. */
enum class Sowing(val stored: String) {
    Sown("SOWN"),
    Planted("PLANTED"),
}
