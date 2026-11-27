package com.grayscroll.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import com.grayscroll.app.MainActivity
import com.grayscroll.app.R
import com.grayscroll.app.ui.screens.LimitReachedActivity

object NotificationHelper {

    const val CHANNEL_TRACKING = "grayscroll_tracking"
    const val CHANNEL_ALERTS = "grayscroll_alerts"
    const val FG_NOTIFICATION_ID = 1001
    private const val WARN_80_NOTIFICATION_ID = 1002
    private const val LIMIT_100_NOTIFICATION_ID = 1003

    fun createChannels(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val tracking = NotificationChannel(
            CHANNEL_TRACKING,
            "Reel Tracking Service",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Keeps on-device reel counting and focus schedules active."
            setShowBadge(false)
        }

        val alerts = NotificationChannel(
            CHANNEL_ALERTS,
            "Limit Warnings & Alerts",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Gentle 80% warnings and 100% grayscale enforcement notifications."
        }

        nm.createNotificationChannel(tracking)
        nm.createNotificationChannel(alerts)
    }

    fun buildForegroundNotification(
        context: Context,
        totalToday: Int,
        limit: Int,
        grayscaleActive: Boolean,
        activeFocusName: String?
    ): Notification {
        val openAppIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val statusText = when {
            activeFocusName != null -> "Focus Active ($activeFocusName) • Screen Grayed"
            grayscaleActive -> "$totalToday / $limit reels • Grayscale Active"
            else -> "$totalToday / $limit reels today • On-device only"
        }

        return NotificationCompat.Builder(context, CHANNEL_TRACKING)
            .setSmallIcon(R.drawable.ic_brain_launcher)
            .setContentTitle("GrayScroll Protection")
            .setContentText(statusText)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openAppIntent)
            .build()
    }

    fun showWarning80(context: Context, totalToday: Int, limit: Int, appName: String) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val openAppIntent = PendingIntent.getActivity(
            context,
            1,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_brain_launcher)
            .setContentTitle("80% of daily reel limit reached")
            .setContentText("You've watched $totalToday of $limit reels ($appName). Grayscale turns on soon.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openAppIntent)
            .build()

        nm.notify(WARN_80_NOTIFICATION_ID, notification)
    }

    fun showLimitReached(context: Context, totalToday: Int, limit: Int) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val intent = Intent(context, LimitReachedActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            2,
            intent,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ALERTS)
            .setSmallIcon(R.drawable.ic_brain_launcher)
            .setContentTitle("Daily reel limit reached ($totalToday/$limit)")
            .setContentText("Grayscale is now active until midnight. Tap to view unlock options.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        nm.notify(LIMIT_100_NOTIFICATION_ID, notification)
    }
}
