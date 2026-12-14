package com.screenbuddy.seven

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class BuddyReminder(
    val id: Int,
    val title: String,
    val triggerAtMillis: Long
) {
    fun formattedTime(): String {
        val fmt = SimpleDateFormat("hh:mm a • dd MMM", Locale.getDefault())
        return fmt.format(Date(triggerAtMillis))
    }
}

object ReminderManager {
    private const val PREFS_NAME = "seven_reminders_prefs"
    private const val KEY_LIST = "reminders_json"

    fun getAllReminders(context: Context): List<BuddyReminder> {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString(KEY_LIST, "[]") ?: "[]"
        val result = mutableListOf<BuddyReminder>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                result.add(
                    BuddyReminder(
                        id = obj.getInt("id"),
                        title = obj.getString("title"),
                        triggerAtMillis = obj.getLong("triggerAtMillis")
                    )
                )
            }
        } catch (_: Exception) {
        }
        return result.sortedBy { it.triggerAtMillis }
    }

    private fun saveAll(context: Context, list: List<BuddyReminder>) {
        val arr = JSONArray()
        for (r in list) {
            val obj = JSONObject().apply {
                put("id", r.id)
                put("title", r.title)
                put("triggerAtMillis", r.triggerAtMillis)
            }
            arr.put(obj)
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LIST, arr.toString())
            .apply()
    }

    fun addReminder(context: Context, title: String, triggerAtMillis: Long): BuddyReminder {
        val id = ((System.currentTimeMillis() % 1000000L).toInt() + (100..999).random())
        val reminder = BuddyReminder(id = id, title = title.trim(), triggerAtMillis = triggerAtMillis)
        val updated = getAllReminders(context).toMutableList().apply { add(reminder) }
        saveAll(context, updated)
        scheduleAlarm(context, reminder)
        return reminder
    }

    fun snoozeReminder(context: Context, id: Int, snoozeMinutes: Int = 5): BuddyReminder? {
        val list = getAllReminders(context).toMutableList()
        val idx = list.indexOfFirst { it.id == id }
        if (idx == -1) return null
        val old = list[idx]
        val newTime = System.currentTimeMillis() + snoozeMinutes * 60_000L
        val snoozed = old.copy(triggerAtMillis = newTime)
        list[idx] = snoozed
        saveAll(context, list)
        scheduleAlarm(context, snoozed)
        return snoozed
    }

    fun completeAndRemoveReminder(context: Context, id: Int) {
        cancelAlarm(context, id)
        val updated = getAllReminders(context).filterNot { it.id == id }
        saveAll(context, updated)
    }

    private fun scheduleAlarm(context: Context, reminder: BuddyReminder) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
            putExtra(ReminderAlarmReceiver.EXTRA_REMINDER_ID, reminder.id)
            putExtra(ReminderAlarmReceiver.EXTRA_REMINDER_TITLE, reminder.title)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            reminder.id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !am.canScheduleExactAlarms()) {
                am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, reminder.triggerAtMillis, pi)
            } else {
                am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, reminder.triggerAtMillis, pi)
            }
        } catch (_: SecurityException) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, reminder.triggerAtMillis, pi)
        }
    }

    private fun cancelAlarm(context: Context, id: Int) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderAlarmReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context,
            id,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        am.cancel(pi)
    }
}
