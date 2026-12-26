package com.future.life.notify

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.future.life.R
import com.future.life.domain.FocusMode

const val EXTRA_ROUTE = "future.route"
const val ACTION_OPEN_ROUTE = "com.future.life.action.OPEN_ROUTE"
const val CHANNEL_REMINDERS = "future_reminders"
const val CHANNEL_FOCUS = "future_focus"
const val FOCUS_NOTIFICATION_ID = 404

class NotificationHelper(private val context: Context) {
    private val manager = NotificationManagerCompat.from(context)

    init {
        createChannels()
    }

    private fun createChannels() {
        val systemManager = context.getSystemService(NotificationManager::class.java) ?: return
        val reminders = NotificationChannel(
            CHANNEL_REMINDERS,
            "Reminders",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Habit, task, event, routine, and goal reminders"
            enableVibration(true)
        }
        val focus = NotificationChannel(
            CHANNEL_FOCUS,
            "Focus timer",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Alerts when a focus session or break ends"
            enableVibration(true)
        }
        systemManager.createNotificationChannel(reminders)
        systemManager.createNotificationChannel(focus)
    }

    fun canPostNotifications(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(context, android.Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        } else {
            manager.areNotificationsEnabled()
        }
    }

    private fun contentIntent(route: String, requestCode: Int): PendingIntent {
        val base = context.packageManager.getLaunchIntentForPackage(context.packageName)
            ?: Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER).setPackage(context.packageName)
        val intent = Intent(base).apply {
            action = ACTION_OPEN_ROUTE
            addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            putExtra(EXTRA_ROUTE, route)
        }
        return PendingIntent.getActivity(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun notifyReminder(requestCode: Int, title: String, body: String, route: String) {
        if (!canPostNotifications()) return
        val notification = NotificationCompat.Builder(context, CHANNEL_REMINDERS)
            .setSmallIcon(R.drawable.ic_stat_future)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(contentIntent(route, requestCode))
            .build()
        try {
            manager.notify(requestCode, notification)
        } catch (_: SecurityException) {
        }
    }

    fun notifyFocusFinished(mode: FocusMode, label: String) {
        if (!canPostNotifications()) return
        val isFocus = mode == FocusMode.FOCUS
        val title = if (isFocus) {
            if (label.isBlank()) "Focus session complete" else "Focus complete · $label"
        } else {
            "Break finished"
        }
        val body = if (isFocus) "Well done. Step away, stretch, and take a mindful break." else "Ready when you are — begin your next focus block."
        val notification = NotificationCompat.Builder(context, CHANNEL_FOCUS)
            .setSmallIcon(R.drawable.ic_stat_future)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setContentIntent(contentIntent("focus", FOCUS_NOTIFICATION_ID))
            .build()
        try {
            manager.notify(FOCUS_NOTIFICATION_ID, notification)
        } catch (_: SecurityException) {
        }
    }

    fun cancelFocusNotification() {
        manager.cancel(FOCUS_NOTIFICATION_ID)
    }
}
