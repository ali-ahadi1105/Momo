package com.example.core

import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import java.util.Calendar

object MomoNotificationHelper {
    const val CHANNEL_TIMER = "momo_focus_timer"
    const val CHANNEL_REMINDERS = "momo_daily_reminders"

    const val NOTIFICATION_ID_TIMER_ONGOING = 1001
    const val NOTIFICATION_ID_TIMER_COMPLETE = 1002
    const val NOTIFICATION_ID_WATER = 2001
    const val NOTIFICATION_ID_HABIT = 2002

    const val EXTRA_REMINDER_TYPE = "momo_reminder_type"
    const val TYPE_WATER = "water"
    const val TYPE_HABIT = "habit"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(NotificationManager::class.java) ?: return
            val timerChannel = NotificationChannel(
                CHANNEL_TIMER,
                "Focus Timer",
                NotificationManager.IMPORTANCE_LOW,
            ).apply {
                description = "Shows live countdown progress while Momo focuses with you."
                setShowBadge(false)
            }
            val reminderChannel = NotificationChannel(
                CHANNEL_REMINDERS,
                "Hydration & Habit Reminders",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "Gentle reminders to sip water and check in on daily habits."
            }
            manager.createNotificationChannel(timerChannel)
            manager.createNotificationChannel(reminderChannel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                android.Manifest.permission.POST_NOTIFICATIONS,
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun buildOngoingTimerNotification(
        context: Context,
        taskTitle: String,
        remainingSeconds: Int,
        isPaused: Boolean,
        pauseResumeAction: PendingIntent,
        stopAction: PendingIntent,
    ): Notification {
        ensureChannels(context)
        val openIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val timeText = DateUtils.formatTimer(remainingSeconds)
        val statusText = if (isPaused) "Paused · $timeText" else "Focusing · $timeText"

        return NotificationCompat.Builder(context, CHANNEL_TIMER)
            .setSmallIcon(R.drawable.ic_stat_momo)
            .setContentTitle(taskTitle.ifBlank { "Focus session" })
            .setContentText(statusText)
            .setOngoing(!isPaused)
            .setOnlyAlertOnce(true)
            .setContentIntent(openIntent)
            .addAction(0, if (isPaused) "Resume" else "Pause", pauseResumeAction)
            .addAction(0, "End", stopAction)
            .build()
    }

    fun postTimerCompleteNotification(
        context: Context,
        taskTitle: String,
        xpEarned: Int,
    ) {
        ensureChannels(context)
        if (!hasNotificationPermission(context)) return

        val openIntent = PendingIntent.getActivity(
            context,
            1,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_REMINDERS)
            .setSmallIcon(R.drawable.ic_stat_momo)
            .setContentTitle("Sprint complete! +$xpEarned XP")
            .setContentText("Momo is proud of you for finishing \"${taskTitle.ifBlank { "your session" }}\".")
            .setAutoCancel(true)
            .setContentIntent(openIntent)
            .build()

        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID_TIMER_COMPLETE, notification)
    }

    fun postReminderNotification(context: Context, type: String) {
        ensureChannels(context)
        if (!hasNotificationPermission(context)) return

        val openIntent = PendingIntent.getActivity(
            context,
            if (type == TYPE_WATER) 10 else 11,
            Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val (title, body, id) = if (type == TYPE_WATER) {
            Triple(
                "Time for a sip of water",
                "Momo says a quick glass helps keep your Focus Garden blooming.",
                NOTIFICATION_ID_WATER,
            )
        } else {
            Triple(
                "Daily habit check-in",
                "Take 2 calm minutes for a stretch, eye break, or breath reset.",
                NOTIFICATION_ID_HABIT,
            )
        }
        val notification = NotificationCompat.Builder(context, CHANNEL_REMINDERS)
            .setSmallIcon(R.drawable.ic_stat_momo)
            .setContentTitle(title)
            .setContentText(body)
            .setAutoCancel(true)
            .setContentIntent(openIntent)
            .build()

        NotificationManagerCompat.from(context).notify(id, notification)
    }

    fun scheduleWaterReminder(context: Context, enabled: Boolean) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = Intent(context, MomoReminderReceiver::class.java).apply {
            putExtra(EXTRA_REMINDER_TYPE, TYPE_WATER)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            201,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        if (enabled) {
            val triggerAt = System.currentTimeMillis() + 2 * 60 * 60 * 1000L
            alarmManager.setInexactRepeating(
                AlarmManager.RTC_WAKEUP,
                triggerAt,
                2 * 60 * 60 * 1000L,
                pendingIntent,
            )
        } else {
            alarmManager.cancel(pendingIntent)
        }
    }

    fun scheduleHabitReminder(context: Context, enabled: Boolean, hourOfDay: Int = 18) {
        val alarmManager = context.getSystemService(AlarmManager::class.java) ?: return
        val intent = Intent(context, MomoReminderReceiver::class.java).apply {
            putExtra(EXTRA_REMINDER_TYPE, TYPE_HABIT)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            202,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        if (enabled) {
            val cal = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, hourOfDay.coerceIn(7, 22))
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                if (timeInMillis <= System.currentTimeMillis()) {
                    add(Calendar.DAY_OF_YEAR, 1)
                }
            }
            alarmManager.setInexactRepeating(
                AlarmManager.RTC_WAKEUP,
                cal.timeInMillis,
                AlarmManager.INTERVAL_DAY,
                pendingIntent,
            )
        } else {
            alarmManager.cancel(pendingIntent)
        }
    }
}

class MomoReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent?) {
        val type = intent?.getStringExtra(MomoNotificationHelper.EXTRA_REMINDER_TYPE)
            ?: MomoNotificationHelper.TYPE_WATER
        MomoNotificationHelper.postReminderNotification(context, type)
    }
}
