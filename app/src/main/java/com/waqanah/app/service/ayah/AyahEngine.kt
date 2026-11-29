package com.waqanah.app.service.ayah

import com.waqanah.app.data.local.WaqanahPreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.time.LocalDate
import java.time.ZoneId
import kotlin.random.Random

data class CurrentAyah(
    val ayah: ShortAyah,
    val source: String,
    val day: Long
)

class AyahEngine(
    private val pool: AyahPool,
    private val preferences: WaqanahPreferences
) {

    private val mutex = Mutex()

    suspend fun current(): CurrentAyah? = mutex.withLock {
        val ayahs = pool.load()
        if (ayahs.isEmpty()) return@withLock null

        val today = LocalDate.now(ZoneId.systemDefault()).toEpochDay()
        val savedIndex = preferences.ayahCurrentIndexFlow.first()
        val savedDay = preferences.ayahCurrentDayFlow.first()
        val savedSource = preferences.ayahCurrentSourceFlow.first()

        if (savedIndex in ayahs.indices && savedDay == today) {
            return@withLock CurrentAyah(ayahs[savedIndex], savedSource, savedDay)
        }

        val dailyIndex = DailyPicker.indexForDay(today, ayahs.size)
        preferences.saveAyahDaily(dailyIndex, today)
        return@withLock CurrentAyah(ayahs[dailyIndex], "DAILY", today)
    }

    suspend fun refresh(): CurrentAyah? = mutex.withLock {
        val ayahs = pool.load()
        if (ayahs.isEmpty()) return@withLock null

        val today = LocalDate.now(ZoneId.systemDefault()).toEpochDay()
        val savedIndex = preferences.ayahCurrentIndexFlow.first()
        val savedDay = preferences.ayahCurrentDayFlow.first()

        // Ensure current for today is settled first
        val currentIndex = if (savedIndex in ayahs.indices && savedDay == today) {
            savedIndex
        } else {
            val dailyIdx = DailyPicker.indexForDay(today, ayahs.size)
            preferences.saveAyahDaily(dailyIdx, today)
            dailyIdx
        }

        val seed = preferences.ayahBagSeedFlow.first()
        val cursor = preferences.ayahBagCursorFlow.first()
        val poolSize = preferences.ayahBagPoolSizeFlow.first()

        val bagState = BagState(seed, cursor, poolSize)
        val newSeed = Random.nextLong()

        val draw = ShuffleBag.next(bagState, ayahs.size, avoid = currentIndex, newSeed = newSeed)
        preferences.saveAyahDraw(draw.state, draw.index, today, "REFRESH")

        return@withLock CurrentAyah(ayahs[draw.index], "REFRESH", today)
    }

    fun observe(): Flow<CurrentAyah?> {
        return combine(
            preferences.ayahCurrentIndexFlow,
            preferences.ayahCurrentDayFlow,
            preferences.ayahCurrentSourceFlow
        ) { index, day, source ->
            val ayahs = pool.load()
            if (ayahs.isEmpty() || index !in ayahs.indices || day <= 0L) {
                null
            } else {
                CurrentAyah(ayahs[index], source, day)
            }
        }
    }
}
