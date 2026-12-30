package com.gardeningapp.data

import com.gardeningapp.data.entity.BedEntity
import kotlin.test.Test
import kotlin.test.assertFailsWith

class BedEntityTest {
    private fun bed(rows: Int = 4, columns: Int = 4, x: Int = 0, y: Int = 0, turns: Int = 0) = BedEntity(
        name = "Bed",
        rowCount = rows,
        columnCount = columns,
        yardX = x,
        yardY = y,
        quarterTurns = turns,
        gardenId = 1,
    )

    @Test
    fun `sizes from 1 to 10 are accepted and anything else is rejected`() {
        bed(rows = 1, columns = 10)

        assertFailsWith<IllegalArgumentException> { bed(rows = 0) }
        assertFailsWith<IllegalArgumentException> { bed(columns = 11) }
    }

    @Test
    fun `quarter turns must be 0 to 3`() {
        assertFailsWith<IllegalArgumentException> { bed(turns = 4) }
        assertFailsWith<IllegalArgumentException> { bed(turns = -1) }
    }

    @Test
    fun `positions are limited to 1000 feet from the origin`() {
        bed(x = -1000, y = 1000)

        assertFailsWith<IllegalArgumentException> { bed(x = 1001) }
        assertFailsWith<IllegalArgumentException> { bed(y = -1001) }
    }
}
