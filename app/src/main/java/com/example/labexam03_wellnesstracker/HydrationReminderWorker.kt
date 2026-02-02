package com.example.labexam03_wellnesstracker

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

class HydrationReminderWorker(ctx: Context, params: WorkerParameters) : Worker(ctx, params) {

    override fun doWork(): Result {
        val prefs = Prefs(applicationContext)

        // Read interval and "next allowed time"
        val intervalMin = prefs.getString(Prefs.KEY_HYDRATION_INTERVAL_MIN, "60")
            .toLongOrNull()?.coerceAtLeast(15) ?: 60
        val intervalMs = TimeUnit.MINUTES.toMillis(intervalMin)
        var nextAt = prefs.getString(Prefs.KEY_HYDRATION_NEXT_AT, "0").toLongOrNull() ?: 0L
        val now = System.currentTimeMillis()

        // If never set, start a full interval from now and skip this run
        if (nextAt == 0L) {
            nextAt = now + intervalMs
            prefs.putString(Prefs.KEY_HYDRATION_NEXT_AT, nextAt.toString())
            return Result.success()
        }

        // Too early? do nothing.
        if (now < nextAt) {
            return Result.success()
        }

        // It's time — show notification
        val msg = safeString(R.string.hydration_text, "It’s time to drink water 💧")
        notifyNow(msg)

        // Move the next allowed time forward by one interval
        val newNext = now + intervalMs
        prefs.putString(Prefs.KEY_HYDRATION_NEXT_AT, newNext.toString())

        // If the user set a short interval (<15), PeriodicWork won’t help.
        // Re-enqueue ourselves as a OneTimeWork with the same short delay.
        val enabled = prefs.getBoolean(Prefs.KEY_HYDRATION_ENABLED, false)
        if (enabled && intervalMin < 15) {
            val req = OneTimeWorkRequestBuilder<HydrationReminderWorker>()
                .setInitialDelay(intervalMin, TimeUnit.MINUTES)
                .build()
            WorkManager.getInstance(applicationContext).enqueueUniqueWork(
                "hydration_quick",
                ExistingWorkPolicy.REPLACE,
                req
            )
        }

        return Result.success()
    }

    /** Safe string fetch with fallback. */
    private fun safeString(resId: Int, fallback: String): String = try {
        applicationContext.getString(resId).ifBlank { fallback }
    } catch (_: Exception) { fallback }

    private fun notifyNow(text: String) {
        // Android 13+ runtime permission
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(
                applicationContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val channelId = "hydration"
        val nmCompat = NotificationManagerCompat.from(applicationContext)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Hydration Reminders",
                NotificationManager.IMPORTANCE_DEFAULT
            )
            nmCompat.createNotificationChannel(channel)
        }

        val n = NotificationCompat.Builder(applicationContext, channelId)
            .setSmallIcon(R.mipmap.ic_launcher) // ideally a 24dp monochrome icon
            .setContentTitle("Hydration reminder")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setShowWhen(true)
            .build()

        nmCompat.notify((System.currentTimeMillis() % Int.MAX_VALUE).toInt(), n)
    }
}
