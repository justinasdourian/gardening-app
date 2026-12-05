package com.gardeningapp.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CropNamesTest {
    @Test
    fun cleanTrimsAndCollapsesWhitespace() {
        assertEquals("Cherry Tomato", CropNames.clean("  Cherry \t  Tomato \n"))
    }

    @Test
    fun keyIsCaseInsensitive() {
        assertEquals(CropNames.key("Tomato"), CropNames.key(" tomato "))
        assertEquals(CropNames.key("BASIL"), CropNames.key("basil"))
    }

    @Test
    fun blankVarietyBecomesNull() {
        assertNull(CropNames.cleanVariety("   "))
        assertNull(CropNames.cleanVariety(null))
        assertEquals("Cherokee Purple", CropNames.cleanVariety(" Cherokee  Purple "))
    }

    @Test
    fun escapeLikeEscapesWildcards() {
        assertEquals("50\\%\\_off\\\\", CropNames.escapeLike("50%_off\\"))
    }
}
