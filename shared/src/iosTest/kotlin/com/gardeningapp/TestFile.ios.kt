package com.gardeningapp

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.toKString
import platform.Foundation.NSString
import platform.Foundation.NSUTF8StringEncoding
import platform.Foundation.stringWithContentsOfFile
import platform.posix.getenv

// The simulator reads the files straight from the repo. The Gradle test task says where they are.
@OptIn(ExperimentalForeignApi::class)
actual fun testFile(path: String): String {
    val folder = requireNotNull(getenv("TEST_RESOURCES")?.toKString()) { "TEST_RESOURCES isn't set" }
    val text = NSString.stringWithContentsOfFile("$folder/$path", NSUTF8StringEncoding, null)
    return requireNotNull(text) { "Missing test file $path" }
}
