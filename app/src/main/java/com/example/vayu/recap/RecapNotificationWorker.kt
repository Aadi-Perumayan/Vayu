package com.example.vayu.recap

import android.Manifest
import android.app.ActivityManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.vayu.MainActivity
import com.example.vayu.R
import com.example.vayu.core.model.RecapPeriod
import com.example.vayu.core.model.StatsClock
import com.example.vayu.core.model.resolvePendingRecapPeriod
import com.example.vayu.data.repository.LibraryRepository
import com.example.vayu.data.repository.PreferencesRepository
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.time.format.DateTimeFormatter
import java.util.Locale

class RecapNotificationWorker(
    appContext: Context,
    workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {

    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface RecapWorkerEntryPoint {
        fun preferencesRepository(): PreferencesRepository
        fun libraryRepository(): LibraryRepository
        fun statsClock(): StatsClock
        fun scheduler(): RecapNotificationScheduler
    }

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val entryPoint = EntryPointAccessors.fromApplication(
            applicationContext,
            RecapWorkerEntryPoint::class.java,
        )
        val prefsRepo = entryPoint.preferencesRepository()
        if (!prefsRepo.recapNotificationEnabled.first()) {
            return@withContext Result.success()
        }

        val scheduler = entryPoint.scheduler()
        try {
            if (!isAppInForeground(applicationContext)) {
                val clock = entryPoint.statsClock()
                val nowMs = clock.nowEpochMs()
                val offsetMinutes = clock.currentUtcOffsetMinutes(nowMs)
                val lastShown = prefsRepo.getRecapLastShownPeriod()
                val sessions = entryPoint.libraryRepository().observeStatsPlayHistory().first()
                val pending = resolvePendingRecapPeriod(
                    nowEpochMs = nowMs,
                    utcOffsetMinutes = offsetMinutes,
                    lastShownPeriodKey = lastShown,
                    sessions = sessions,
                )
                if (pending != null && hasNotificationPermission(applicationContext)) {
                    postNotification(applicationContext, pending)
                }
            }
        } finally {
            scheduler.scheduleNext(forceReplace = true)
        }
        Result.success()
    }

    private fun hasNotificationPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.POST_NOTIFICATIONS,
        ) == PackageManager.PERMISSION_GRANTED

    private fun isAppInForeground(context: Context): Boolean {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return false
        val processes = am.runningAppProcesses ?: return false
        val pkg = context.packageName
        return processes.any { proc ->
            proc.processName == pkg &&
                proc.importance == ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND
        }
    }

    private fun postNotification(context: Context, period: RecapPeriod) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            ?: return
        val channel = NotificationChannel(
            RecapNotificationScheduler.CHANNEL_ID,
            context.getString(R.string.recap_notification_channel_name),
            NotificationManager.IMPORTANCE_DEFAULT,
        )
        manager.createNotificationChannel(channel)

        val message = when (period) {
            is RecapPeriod.Month -> {
                val monthName = period.yearMonth.atDay(1)
                    .format(DateTimeFormatter.ofPattern("MMMM", Locale.getDefault()))
                context.getString(R.string.recap_banner_monthly, monthName)
            }
            is RecapPeriod.Year -> context.getString(R.string.recap_banner_yearly, period.year)
        }

        val launchIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(RecapNotificationScheduler.EXTRA_OPEN_RECAP, true)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            NOTIFICATION_ID,
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )

        val notification = NotificationCompat.Builder(context, RecapNotificationScheduler.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_vayu)
            .setContentTitle(context.getString(R.string.app_name))
            .setContentText(message)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        manager.notify(NOTIFICATION_ID, notification)
    }

    private companion object {
        const val NOTIFICATION_ID = 4201
    }
}
