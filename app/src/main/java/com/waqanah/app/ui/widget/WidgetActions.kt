package com.waqanah.app.ui.widget

import android.content.Context
import android.widget.Toast
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.state.updateAppWidgetState
import com.waqanah.app.R
import com.waqanah.app.WaqanahApplication
import com.waqanah.app.data.local.WaqanahPreferences
import com.waqanah.app.data.network.QuranApiService
import com.waqanah.app.data.repository.QuranRepositoryImpl
import com.waqanah.app.domain.usecase.GetDailyAyahUseCase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class ToggleTranslationActionCallback : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        updateAppWidgetState(context, glanceId) { prefs ->
            val current = prefs[WidgetKeys.SHOW_TRANSLATION] ?: false
            prefs[WidgetKeys.SHOW_TRANSLATION] = !current
        }
        WaqanahGlanceWidget().update(context, glanceId)
    }
}

class PlayPauseActionCallback : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val app = context.applicationContext as? WaqanahApplication ?: return

        val isPlaying = withContext(Dispatchers.Main) {
            app.audioController.playerState.value.isPlaying
        }

        if (isPlaying) {
            withContext(Dispatchers.Main) {
                app.audioController.pauseAudio()
            }
        } else {
            val current = app.ayahEngine.current() ?: return
            val preferences = WaqanahPreferences(context)

            try {
                withTimeout(8_000L) {
                    val translationId = preferences.selectedTranslationFlow.first()
                    val reciterId = preferences.selectedReciterFlow.first()

                    val retrofit = Retrofit.Builder()
                        .baseUrl(QuranApiService.BASE_URL)
                        .addConverterFactory(GsonConverterFactory.create())
                        .build()

                    val apiService = retrofit.create(QuranApiService::class.java)
                    val repository = QuranRepositoryImpl(apiService)
                    val getDailyAyahUseCase = GetDailyAyahUseCase(repository)

                    val result = getDailyAyahUseCase(
                        surahNumber = current.ayah.surah,
                        ayahNumber = current.ayah.ayah,
                        translationId = translationId,
                        reciterId = reciterId
                    ).firstOrNull()

                    val audioUrl = result?.getOrNull()?.audioUrl
                    if (!audioUrl.isNullOrBlank()) {
                        val title = context.getString(
                            R.string.surah_ref_format,
                            current.ayah.surah,
                            current.ayah.ayah
                        )
                        withContext(Dispatchers.Main) {
                            app.audioController.playAyah(audioUrl, title, null)
                        }
                    } else {
                        showUnavailableToast(context)
                    }
                }
            } catch (_: Exception) {
                showUnavailableToast(context)
            }
        }
    }

    private suspend fun showUnavailableToast(context: Context) {
        withContext(Dispatchers.Main) {
            Toast.makeText(
                context,
                context.getString(R.string.widget_audio_unavailable),
                Toast.LENGTH_SHORT
            ).show()
        }
    }
}
