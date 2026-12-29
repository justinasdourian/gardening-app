package com.gardeningapp.ui.components

import androidx.compose.runtime.Composable
import com.gardeningapp.shared.resources.Res
import com.gardeningapp.shared.resources.zone_range
import org.jetbrains.compose.resources.stringResource

/** Every USDA zone, coldest first: 1a to 13b. */
val ZONE_NAMES: List<String> = (1..13).flatMap { listOf("${it}a", "${it}b") }

private const val COLDEST_LOW = -60
private const val ZONE_DEGREES = 10
private const val HALF_DEGREES = 5

/** The coldest winter nights of a zone such as "7b": "5 to 10°F". */
@Composable
fun zoneRange(zone: String): String {
    val number = zone.takeWhile(Char::isDigit).toInt()
    val low = COLDEST_LOW + (number - 1) * ZONE_DEGREES + if (zone.endsWith("b")) HALF_DEGREES else 0
    return stringResource(Res.string.zone_range, degrees(low), degrees(low + HALF_DEGREES))
}

/** With a true minus sign, which is easier to see than a hyphen. */
private fun degrees(value: Int): String = value.toString().replace('-', '\u2212')
