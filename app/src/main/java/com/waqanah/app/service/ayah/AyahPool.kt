package com.waqanah.app.service.ayah

import android.content.Context
import com.waqanah.app.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

class AyahPool(private val context: Context) {

    private val mutex = Mutex()
    private var cachedPool: List<ShortAyah>? = null

    suspend fun load(): List<ShortAyah> = withContext(Dispatchers.IO) {
        mutex.withLock {
            cachedPool?.let { return@withContext it }

            val parsed = try {
                val inputStream = context.resources.openRawResource(R.raw.short_ayahs)
                val jsonText = inputStream.bufferedReader().use { it.readText() }
                AyahPoolParser.parse(jsonText)
            } catch (_: Exception) {
                emptyList()
            }

            cachedPool = parsed
            parsed
        }
    }
}
