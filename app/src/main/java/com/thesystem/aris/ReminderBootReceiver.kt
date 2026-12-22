package com.thesystem.aris

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class ReminderBootReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != Intent.ACTION_BOOT_COMPLETED) return

        val preferences = context.getSharedPreferences(
            "THE_SYSTEM_MEMORY",
            Context.MODE_PRIVATE
        )

        val reminderEnabled = preferences.getBoolean(
            "reminder_enabled",
            false
        )

        if (reminderEnabled) {
            ReminderManager.scheduleDailyReminder(context, 18, 0)
        }
    }
}
