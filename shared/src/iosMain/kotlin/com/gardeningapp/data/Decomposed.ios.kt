package com.gardeningapp.data

import platform.Foundation.NSString
import platform.Foundation.decomposedStringWithCanonicalMapping

// A Kotlin String is bridged to NSString, which the compiler can't see.
@Suppress("CAST_NEVER_SUCCEEDS")
internal actual fun decomposed(text: String): String = (text as NSString).decomposedStringWithCanonicalMapping
