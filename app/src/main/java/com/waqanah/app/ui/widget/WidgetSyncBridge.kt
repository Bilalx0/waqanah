package com.waqanah.app.ui.widget

import android.util.Log
import androidx.glance.appwidget.updateAll
import com.waqanah.app.WaqanahApplication
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

object WidgetSyncBridge {

    private const val TAG = "WidgetSyncBridge"

    fun start(app: WaqanahApplication, scope: CoroutineScope) {
        scope.launch {
            try {
                combine(
                    app.ayahEngine.observe(),
                    app.audioController.playerState.map { it.isPlaying }.distinctUntilChanged()
                ) { _, _ ->
                    Unit
                }.collect {
                    try {
                        WaqanahGlanceWidget().updateAll(app)
                    } catch (e: Exception) {
                        if (e is CancellationException) throw e
                        Log.e(TAG, "Failed updating Glance widgets: ${e.javaClass.simpleName}")
                    }
                }
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                Log.e(TAG, "WidgetSyncBridge error: ${e.javaClass.simpleName}")
            }
        }
    }
}
