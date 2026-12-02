package com.waqanah.app.service.ayah

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ShuffleBagTest {

    @Test
    fun `order is a valid permutation of pool range`() {
        val n = 10
        val order1 = ShuffleBag.order(n, 12345L)
        val order2 = ShuffleBag.order(n, 12345L)

        assertEquals(n, order1.size)
        assertEquals(n, order1.toSet().size)
        assertTrue(order1.contentEquals(order2))
    }

    @Test
    fun `drawing n times returns every index exactly once per bag`() {
        val n = 5
        var state = BagState.EMPTY
        val drawn = mutableListOf<Int>()

        for (i in 0 until n) {
            val draw = ShuffleBag.next(state, n, avoid = -1, newSeed = 999L + i)
            drawn.add(draw.index)
            state = draw.state
        }

        assertEquals(n, drawn.toSet().size)
    }

    @Test
    fun `avoid is never returned for n greater than or equal to 2 over many draws`() {
        for (n in listOf(2, 3, 5)) {
            var state = BagState.EMPTY
            var lastIndex = -1

            for (step in 0 until 200) {
                val draw = ShuffleBag.next(state, n, avoid = lastIndex, newSeed = 1000L + step)
                assertNotEquals(lastIndex, draw.index)
                lastIndex = draw.index
                state = draw.state
            }
        }
    }

    @Test
    fun `poolSize change resets bag`() {
        val state = BagState(seed = 100L, cursor = 2, poolSize = 5)
        val draw = ShuffleBag.next(state, poolSize = 10, avoid = -1, newSeed = 200L)
        assertEquals(10, draw.state.poolSize)
        assertEquals(1, draw.state.cursor)
    }

    @Test
    fun `poolSize 1 returns index 0 and does not loop`() {
        val draw = ShuffleBag.next(BagState.EMPTY, poolSize = 1, avoid = 0, newSeed = 50L)
        assertEquals(0, draw.index)
        assertEquals(1, draw.state.cursor)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `poolSize 0 throws exception`() {
        ShuffleBag.next(BagState.EMPTY, poolSize = 0, avoid = 0, newSeed = 1L)
    }

    @Test
    fun `order is a permutation of 0 until n across sizes and seeds`() {
        val sizes = listOf(1, 2, 7, 100, 4676)
        val seeds = listOf(0L, 1L, -5L, Long.MAX_VALUE)

        for (n in sizes) {
            for (seed in seeds) {
                val ord = ShuffleBag.order(n, seed)
                assertEquals(n, ord.size)
                assertEquals(n, ord.toSet().size)
                assertTrue(ord.all { it in 0 until n })
            }
        }
    }

    @Test
    fun `persistence re-constructing BagState produces identical remaining draws`() {
        val n = 100
        val seed = 777L

        for (k in listOf(3, n / 2)) {
            var stateUninterrupted = BagState.EMPTY
            val uninterruptedDraws = mutableListOf<Int>()
            for (i in 0 until n) {
                val draw = ShuffleBag.next(stateUninterrupted, n, avoid = -1, newSeed = seed + i)
                uninterruptedDraws.add(draw.index)
                stateUninterrupted = draw.state
            }

            var stateSplit = BagState.EMPTY
            for (i in 0 until k) {
                val draw = ShuffleBag.next(stateSplit, n, avoid = -1, newSeed = seed + i)
                stateSplit = draw.state
            }

            val recreatedState = BagState(stateSplit.seed, stateSplit.cursor, stateSplit.poolSize)
            val resumedDraws = uninterruptedDraws.take(k).toMutableList()

            var stateResumed = recreatedState
            for (i in k until n) {
                val draw = ShuffleBag.next(stateResumed, n, avoid = -1, newSeed = seed + i)
                resumedDraws.add(draw.index)
                stateResumed = draw.state
            }

            assertEquals(uninterruptedDraws, resumedDraws)
        }
    }

    @Test
    fun `4676 consecutive draws in full pool are all distinct`() {
        val n = 4676
        var state = BagState.EMPTY
        var lastIdx = -1
        val drawn = mutableSetOf<Int>()

        for (step in 0 until n) {
            val draw = ShuffleBag.next(state, n, avoid = lastIdx, newSeed = 1234567L + step)
            drawn.add(draw.index)
            lastIdx = draw.index
            state = draw.state
        }

        assertEquals(n, drawn.size)
    }
}
