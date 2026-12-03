package com.waqanah.app.ui.widget

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.appwidget.updateAll
import androidx.glance.currentState
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import com.waqanah.app.WaqanahApplication
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object WidgetKeys {
    val SURAH_NAME = stringPreferencesKey("surah_name")
    val AYAH_REF = stringPreferencesKey("ayah_ref")
    val ARABIC_TEXT = stringPreferencesKey("arabic_text")
    val TRANSLATION_TEXT = stringPreferencesKey("translation_text")
    val AUDIO_URL = stringPreferencesKey("audio_url")
    val SHOW_TRANSLATION = booleanPreferencesKey("show_translation")
}

class WaqanahGlanceWidget : GlanceAppWidget() {

    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as WaqanahApplication
        val current = app.ayahEngine.current()
        val isPlaying = withContext(Dispatchers.Main) {
            app.audioController.playerState.value.isPlaying
        }

        provideContent {
            val prefs = currentState<Preferences>()
            val showTranslation = prefs[WidgetKeys.SHOW_TRANSLATION] ?: false

            WaqanahWidgetContent(
                context = context,
                current = current,
                showTranslation = showTranslation,
                isPlaying = isPlaying
            )
        }
    }
}

class RefreshWidgetActionCallback : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val app = context.applicationContext as? WaqanahApplication ?: return
        app.ayahEngine.refresh()
        withContext(Dispatchers.Main) {
            app.audioController.stopAudio()
        }
        updateAppWidgetState(context, glanceId) { prefs ->
            prefs[WidgetKeys.SHOW_TRANSLATION] = false
        }
        WaqanahGlanceWidget().updateAll(context)
    }
}
