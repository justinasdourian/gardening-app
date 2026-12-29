package com.gardeningapp

actual fun testFile(path: String): String {
    val file = requireNotNull(object {}.javaClass.getResource("/$path")) { "Missing test file $path" }
    return file.readText()
}
