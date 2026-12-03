package com.waqanah.app.service.worker

import android.content.Context
import androidx.glance.appwidget.updateAll
import androidx.work.CoroutineWorker
import androidx.work.ListenableWorker.Result
import androidx.work.WorkerParameters
import com.waqanah.app.ui.widget.WaqanahGlanceWidget

class QuranWidgetWorker(
    private val context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        return try {
            WaqanahGlanceWidget().updateAll(context)
            Result.success()
        } catch (_: Exception) {
            Result.failure()
        }
    }
}
