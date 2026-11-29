package com.waqanah.app.service.ayah

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DailyPickerTest {

    @Test
    fun `deterministic for same input`() {
        val idx1 = DailyPicker.indexForDay(20000L, 100)
        val idx2 = DailyPicker.indexForDay(20000L, 100)
        assertEquals(idx1, idx2)
    }

    @Test
    fun `n consecutive days cover every index exactly once`() {
        val n = 10
        val indices = mutableSetOf<Int>()
        for (day in 0L until n.toLong()) {
            indices.add(DailyPicker.indexForDay(day, n))
        }
        assertEquals(n, indices.size)
    }

    @Test
    fun `negative epochDay does not crash`() {
        val idx = DailyPicker.indexForDay(-500L, 10)
        assertTrue(idx in 0 until 10)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `poolSize 0 throws exception`() {
        DailyPicker.indexForDay(100L, 0)
    }
}
