package com.gardeningapp.ui.components

import platform.Foundation.NSNumber
import platform.Foundation.NSNumberFormatter
import platform.Foundation.NSNumberFormatterDecimalStyle
import platform.Foundation.numberWithInt

actual fun Int.toWholeNumber(): String {
    val formatter = NSNumberFormatter()
    formatter.numberStyle = NSNumberFormatterDecimalStyle
    return requireNotNull(formatter.stringFromNumber(NSNumber.numberWithInt(this))) { "Can't format $this" }
}
