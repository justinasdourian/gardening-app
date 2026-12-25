package com.gardeningapp.ui.yard

import kotlin.test.Test
import kotlin.test.assertEquals

class SelectionHandlesTest {
    @Test
    fun `a handle is full length on a long side and half of a short one`() {
        assertEquals(36f, handleLength(side = 200f, long = 36f, short = 14f))
        assertEquals(25f, handleLength(side = 50f, long = 36f, short = 14f))
    }

    @Test
    fun `a handle is never shorter than it is across`() {
        assertEquals(14f, handleLength(side = 20f, long = 36f, short = 14f))
    }
}
