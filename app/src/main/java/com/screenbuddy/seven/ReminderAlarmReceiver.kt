package com.screenbuddy.seven

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat

class ReminderAlarmReceiver : BroadcastReceiver() {

    companion object {
        const val EXTRA_REMINDER_ID = "extra_reminder_id"
        const val EXTRA_REMINDER_TITLE = "extra_reminder_title"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getIntExtra(EXTRA_REMINDER_ID, -1)
        val title = intent.getStringExtra(EXTRA_REMINDER_TITLE) ?: "Scheduled Reminder!"
        if (id == -1) return

        val serviceIntent = Intent(context, SevenOverlayService::class.java).apply {
            action = SevenOverlayService.ACTION_TRIGGER_REMINDER
            putExtra(EXTRA_REMINDER_ID, id)
            putExtra(EXTRA_REMINDER_TITLE, title)
        }
        ContextCompat.startForegroundService(context, serviceIntent)
    }
}
