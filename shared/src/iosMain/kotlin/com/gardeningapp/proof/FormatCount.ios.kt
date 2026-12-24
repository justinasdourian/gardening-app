package com.gardeningapp.proof

import platform.Foundation.NSNumber
import platform.Foundation.NSNumberFormatter
import platform.Foundation.NSNumberFormatterDecimalStyle
import platform.Foundation.numberWithInt

actual fun formatCount(count: Int): String {
    val formatter = NSNumberFormatter()
    formatter.numberStyle = NSNumberFormatterDecimalStyle
    return requireNotNull(formatter.stringFromNumber(NSNumber.numberWithInt(count))) { "Can't format $count" }
}
