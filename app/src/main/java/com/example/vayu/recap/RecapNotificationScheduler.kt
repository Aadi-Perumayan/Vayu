package com.example.vayu.recap

import android.content.Context
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.example.vayu.BuildConfig
import com.example.vayu.core.model.computeNextRecapNotificationTimeMs
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RecapNotificationScheduler @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    private val prefs by lazy {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    fun scheduleNext(forceReplace: Boolean = false) {
        val nowMs = System.currentTimeMillis()
        val targetMs = computeNextRecapNotificationTimeMs(nowMs)
        val previousTargetMs = prefs.getLong(KEY_SCHEDULED_TARGET_MS, -1L)
        if (!forceReplace && previousTargetMs == targetMs) {
            return
        }
        val delayMs = (targetMs - nowMs).coerceAtLeast(1_000L)
        val request = OneTimeWorkRequestBuilder<RecapNotificationWorker>()
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork(
            UNIQUE_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request,
        )
        prefs.edit().putLong(KEY_SCHEDULED_TARGET_MS, targetMs).apply()
    }

    fun cancel() {
        WorkManager.getInstance(context).cancelUniqueWork(UNIQUE_WORK_NAME)
        prefs.edit().remove(KEY_SCHEDULED_TARGET_MS).apply()
    }

    companion object {
        const val UNIQUE_WORK_NAME = "vayu_monthly_recap_notification"
        val EXTRA_OPEN_RECAP = "${BuildConfig.APPLICATION_ID}.EXTRA_OPEN_RECAP"
        const val CHANNEL_ID = "recap_monthly_channel"
        private const val PREFS_NAME = "vayu_recap_work_state"
        private const val KEY_SCHEDULED_TARGET_MS = "scheduled_target_epoch_ms"
    }
}
