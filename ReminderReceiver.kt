package com.thesystem.aris

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build

class ReminderReceiver : BroadcastReceiver() {

    companion object {
        private const val CHANNEL_ID = "aris_daily_reminders"
    }

    override fun onReceive(context: Context, intent: Intent?) {
        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE)
                as NotificationManager

        createNotificationChannel(notificationManager)

        val canNotify = Build.VERSION.SDK_INT < 33 ||
            context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED

        if (canNotify) {
            val openAppIntent = Intent(context, MainActivity::class.java)

            val contentIntent = PendingIntent.getActivity(
                context,
                4102,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = if (Build.VERSION.SDK_INT >= 26) {
                android.app.Notification.Builder(context, CHANNEL_ID)
            } else {
                @Suppress("DEPRECATION")
                android.app.Notification.Builder(context)
            }
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setContentTitle("A.R.I.S. — Daily Check-in")
                .setContentText(
                    "Your next step is ready. Review your progress and choose one manageable task."
                )
                .setContentIntent(contentIntent)
                .setAutoCancel(true)
                .build()

            notificationManager.notify(4103, notification)
        }

        // Schedule the next daily reminder.
        ReminderManager.scheduleDailyReminder(context)
    }

    private fun createNotificationChannel(
        manager: NotificationManager
    ) {
        if (Build.VERSION.SDK_INT >= 26) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "A.R.I.S. Daily Reminders",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Daily progress and planning reminders"
            }

            manager.createNotificationChannel(channel)
        }
    }
}
