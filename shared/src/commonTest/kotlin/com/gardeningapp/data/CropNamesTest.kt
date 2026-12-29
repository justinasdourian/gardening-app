package com.gardeningapp.data

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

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
    fun `any word of a name can be typed from its start`() {
        assertTrue(CropNames.matchesWordStart("Pole bean", "bean"))
        assertTrue(CropNames.matchesWordStart("Pole bean", "pole b"))
        assertTrue(CropNames.matchesWordStart("Pole bean", ""))
        assertFalse(CropNames.matchesWordStart("Pole bean", "ean"))
    }

    @Test
    fun `matching ignores case and accents`() {
        assertTrue(CropNames.matchesWordStart("Jalapeño", "JALAPEN"))
    }
}
