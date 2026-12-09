package com.merchantspeaker.universal.service

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.merchantspeaker.universal.audio.SpeechEngine
import com.merchantspeaker.universal.data.LogLevel
import com.merchantspeaker.universal.data.ServiceHealthMonitor
import java.util.concurrent.TimeUnit

class WatchdogWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val ctx = applicationContext
        if (!ServiceUtils.isNotificationListenerEnabled(ctx)) {
            ServiceHealthMonitor.log(LogLevel.WARN, TAG, "Watchdog: Akses Notifikasi belum diberikan.")
            return Result.success()
        }

        if (!ServiceHealthMonitor.state.value.isForegroundRunning) {
            try {
                SoundboxForegroundService.start(ctx)
                ServiceHealthMonitor.log(LogLevel.INFO, TAG, "Watchdog: Memulai ulang ForegroundService.")
            } catch (e: Exception) {
                ServiceHealthMonitor.log(
                    LogLevel.WARN,
                    TAG,
                    "Watchdog: Gagal memulai ForegroundService: ${e.message}"
                )
            }
        }

        if (!ServiceHealthMonitor.state.value.isListenerConnected) {
            if (ServiceUtils.requestListenerRebind(ctx)) {
                ServiceHealthMonitor.incrementRebindCount()
                ServiceHealthMonitor.log(LogLevel.WARN, TAG, "Watchdog: Listener terputus, memicu requestRebind().")
            }
        }

        SpeechEngine.prewarm()
        return Result.success()
    }

    companion object {
        private const val TAG = "WatchdogWorker"
        private const val WORK_NAME = "universal_soundbox_watchdog"

        fun schedule(context: Context) {
            val request = PeriodicWorkRequestBuilder<WatchdogWorker>(15, TimeUnit.MINUTES).build()
            WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }
    }
}
