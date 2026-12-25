package com.gardeningapp.ui.components

/** The number as users see it, in their locale, such as "5,000". Shared strings have no `%,d`, so pass this. */
expect fun Int.toWholeNumber(): String
