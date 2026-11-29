package com.waqanah.app.service.ayah

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken

object AyahPoolParser {

    private class JsonAyahDto(
        val s: Int? = null,
        val a: Int? = null,
        val ar: String? = null,
        val en: String? = null
    )

    fun parse(json: String): List<ShortAyah> {
        if (json.isBlank()) return emptyList()

        return try {
            val type = object : TypeToken<List<JsonAyahDto>>() {}.type
            val dtoList: List<JsonAyahDto>? = Gson().fromJson(json, type)
            if (dtoList == null) return emptyList()

            dtoList.mapNotNull { dto ->
                val surah = dto.s ?: return@mapNotNull null
                val ayah = dto.a ?: return@mapNotNull null
                val arabic = dto.ar ?: return@mapNotNull null
                val english = dto.en ?: ""

                if (surah < 1 || ayah < 1 || arabic.isBlank()) {
                    null
                } else {
                    ShortAyah(
                        surah = surah,
                        ayah = ayah,
                        arabic = arabic,
                        english = english
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}
