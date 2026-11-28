package com.julesmeister.tipid.feature.notifications

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.julesmeister.tipid.feature.profile.TipidUserPreferences
import java.time.Duration
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

/** Schedules one reminder check every morning, or cancels it when every reminder is off. */
internal object TipidReminderScheduler {
    private const val WORK = "tipid-daily-reminders"

    private fun anyEnabled(prefs: TipidUserPreferences): Boolean =
        prefs.notifyExpiringToday || prefs.notifyExpiringSoon || prefs.notifyMeals

    fun hasPermission(context: Context): Boolean =
        Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

    fun needsPermission(context: Context, prefs: TipidUserPreferences): Boolean =
        anyEnabled(prefs) && !hasPermission(context)

    fun sync(context: Context, prefs: TipidUserPreferences) {
        try {
            val manager = WorkManager.getInstance(context)
            if (anyEnabled(prefs)) {
                val request = PeriodicWorkRequestBuilder<ReminderWorker>(24, TimeUnit.HOURS)
                    .setInitialDelay(delayUntilMorning(), TimeUnit.MILLISECONDS)
                    .build()
                manager.enqueueUniquePeriodicWork(WORK, ExistingPeriodicWorkPolicy.KEEP, request)
            } else {
                manager.cancelUniqueWork(WORK)
            }
        } catch (failure: IllegalStateException) {
            Log.w("TipidReminders", "WorkManager unavailable; reminders not scheduled.")
        }
    }

    private fun delayUntilMorning(): Long {
        val now = LocalDateTime.now()
        var next = now.toLocalDate().atTime(8, 0)
        if (!next.isAfter(now)) next = next.plusDays(1)
        return Duration.between(now, next).toMillis()
    }
}
