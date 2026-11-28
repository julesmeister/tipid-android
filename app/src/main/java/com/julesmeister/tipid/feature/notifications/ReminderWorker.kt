package com.julesmeister.tipid.feature.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.julesmeister.tipid.domain.repository.MealPlanRange
import com.julesmeister.tipid.domain.repository.MealPlanRepository
import com.julesmeister.tipid.domain.repository.PantryRepository
import com.julesmeister.tipid.feature.profile.TipidPreferencesStore
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import java.time.LocalDate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.first

@EntryPoint
@InstallIn(SingletonComponent::class)
interface ReminderDependencies {
    fun pantryRepository(): PantryRepository
    fun mealPlanRepository(): MealPlanRepository
}

class ReminderWorker(context: Context, parameters: WorkerParameters) :
    CoroutineWorker(context, parameters) {

    override suspend fun doWork(): Result = try {
        deliver()
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (failure: Exception) {
        Result.retry()
    }

    private suspend fun deliver(): Result {
        val prefs = TipidPreferencesStore.load(applicationContext)
        if (!prefs.notifyExpiringToday && !prefs.notifyExpiringSoon && !prefs.notifyMeals) {
            return Result.success()
        }
        if (!TipidReminderScheduler.hasPermission(applicationContext)) return Result.success()
        val deps = EntryPointAccessors.fromApplication(applicationContext, ReminderDependencies::class.java)
        val today = LocalDate.now()
        val items = deps.pantryRepository().observeAll().first()
        val meals = deps.mealPlanRepository().observeRange(MealPlanRange(today, today)).first()
        val messages = ReminderPlanner.plan(prefs, items, meals, today)
        if (messages.isEmpty()) return Result.success()
        ensureChannel()
        val manager = NotificationManagerCompat.from(applicationContext)
        for (message in messages) {
            manager.notify(message.kind.notificationId, build(message))
        }
        return Result.success()
    }

    private fun build(message: ReminderMessage): android.app.Notification {
        val launch = applicationContext.packageManager
            .getLaunchIntentForPackage(applicationContext.packageName)
        val flags = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        val pending = launch?.let { PendingIntent.getActivity(applicationContext, 0, it, flags) }
        return NotificationCompat.Builder(applicationContext, CHANNEL_ID)
            .setSmallIcon(applicationContext.applicationInfo.icon)
            .setContentTitle(message.title)
            .setContentText(message.text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message.text))
            .setAutoCancel(true)
            .setContentIntent(pending)
            .build()
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT < 26) return
        val manager = applicationContext.getSystemService(NotificationManager::class.java)
        val channel = NotificationChannel(CHANNEL_ID, "Tipid reminders", NotificationManager.IMPORTANCE_DEFAULT)
        channel.description = "Expiring ingredients and planned meals"
        manager.createNotificationChannel(channel)
    }

    private companion object {
        const val CHANNEL_ID = "tipid_reminders"
    }
}
