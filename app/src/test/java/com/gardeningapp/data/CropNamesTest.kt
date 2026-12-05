package com.gardeningapp.data

import kotlin.test.assertEquals
import kotlin.test.assertNull
import org.junit.Test

class CropNamesTest {
    @Test
    fun `clean trims and collapses whitespace`() {
        assertEquals("Cherry Tomato", CropNames.clean("  Cherry \t  Tomato \n"))
    }

    @Test
    fun `key ignores case and surrounding whitespace`() {
        assertEquals(CropNames.key("Tomato"), CropNames.key(" tomato "))
        assertEquals(CropNames.key("BASIL"), CropNames.key("basil"))
    }

    @Test
    fun `a blank variety becomes null`() {
        assertNull(CropNames.cleanVariety("   "))
        assertNull(CropNames.cleanVariety(null))
        assertEquals("Cherokee Purple", CropNames.cleanVariety(" Cherokee  Purple "))
    }

    @Test
    fun `escapeLike escapes LIKE wildcards and the escape character`() {
        assertEquals("50\\%\\_off\\\\", CropNames.escapeLike("50%_off\\"))
    }
}
