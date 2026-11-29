package com.waqanah.app.service.ayah

import kotlin.random.Random

data class BagState(
    val seed: Long,
    val cursor: Int,
    val poolSize: Int
) {
    companion object {
        val EMPTY = BagState(0L, 0, 0)
    }
}

data class Draw(
    val index: Int,
    val state: BagState
)

object ShuffleBag {

    fun order(poolSize: Int, seed: Long): IntArray {
        if (poolSize <= 0) return intArrayOf()
        val array = IntArray(poolSize) { it }
        val rnd = Random(seed)
        for (i in poolSize - 1 downTo 1) {
            val j = rnd.nextInt(i + 1)
            val tmp = array[i]
            array[i] = array[j]
            array[j] = tmp
        }
        return array
    }

    fun next(state: BagState, poolSize: Int, avoid: Int, newSeed: Long): Draw {
        if (poolSize <= 0) {
            throw IllegalArgumentException("poolSize must be > 0")
        }
        if (poolSize == 1) {
            return Draw(0, BagState(newSeed, 1, 1))
        }

        var currentBag = if (state.poolSize != poolSize || state.cursor < 0 || state.cursor >= poolSize) {
            BagState(newSeed, 0, poolSize)
        } else {
            state
        }

        var order = order(poolSize, currentBag.seed)
        var cursor = currentBag.cursor

        while (cursor < poolSize) {
            val item = order[cursor]
            val nextCursor = cursor + 1
            if (item != avoid) {
                return Draw(item, BagState(currentBag.seed, nextCursor, poolSize))
            }
            cursor = nextCursor
        }

        // Bag exhausted or remaining items equal avoid -> start fresh bag with newSeed
        currentBag = BagState(newSeed, 0, poolSize)
        order = order(poolSize, currentBag.seed)
        cursor = 0

        while (cursor < poolSize) {
            val item = order[cursor]
            val nextCursor = cursor + 1
            if (item != avoid) {
                return Draw(item, BagState(currentBag.seed, nextCursor, poolSize))
            }
            cursor = nextCursor
        }

        // Fallback for edge cases
        return Draw(0, BagState(newSeed, 1, poolSize))
    }
}
