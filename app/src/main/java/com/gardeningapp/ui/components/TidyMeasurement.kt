package com.gardeningapp.ui.components

private val fractions =
    listOf("1/2" to "½", "1/4" to "¼", "3/4" to "¾", "1/8" to "⅛", "3/8" to "⅜", "1/3" to "⅓", "2/3" to "⅔")
        .map { (plain, symbol) -> Regex("(?<![\\d/])$plain(?![\\d/])") to symbol }

private const val AMOUNT = "[\\d¼½¾⅛⅜⅓⅔]"
private val mixedNumber = Regex("(?<=\\d)[ -](?=[¼½¾⅛⅜⅓⅔])")
private val rangeDash = Regex("(?<=$AMOUNT[\"']?)\\s*[-–]\\s*(?=$AMOUNT)")
private val joinedUnit = Regex("(?<=$AMOUNT)(?=(?:in|inch|inches|ft|feet|cm|mm)\\b)", RegexOption.IGNORE_CASE)

/**
 * A depth or spacing as printed, set for reading: "1/4-1/2in" becomes "¼–½ in". Only the display changes; the
 * stored text stays as typed or scanned.
 */
fun tidyMeasurement(printed: String): String {
    var text = printed
    for ((plain, symbol) in fractions) text = text.replace(plain, symbol)
    // "1-1/4" is one and a quarter, so mixed numbers close up before the other dashes are read as ranges.
    return text.replace(mixedNumber, "").replace(rangeDash, "–").replace(joinedUnit, " ")
}
