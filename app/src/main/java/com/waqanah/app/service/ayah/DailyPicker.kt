package com.waqanah.app.service.ayah

object DailyPicker {

    const val DAILY_SEED = 20261105L

    fun indexForDay(epochDay: Long, poolSize: Int): Int {
        if (poolSize <= 0) {
            throw IllegalArgumentException("poolSize must be > 0")
        }
        val order = ShuffleBag.order(poolSize, DAILY_SEED)
        val modIndex = Math.floorMod(epochDay, poolSize.toLong()).toInt()
        return order[modIndex]
    }
}
