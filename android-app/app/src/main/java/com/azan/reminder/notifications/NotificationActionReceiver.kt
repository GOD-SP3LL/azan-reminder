package com.azan.reminder.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.widget.Toast
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class NotificationActionReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val prayerKey = intent.getStringExtra("prayer_key") ?: "prayer"

        when (intent.action) {
            PrayerNotificationManager.ACTION_PRAYED -> {
                PrayerCountdownService.stop(context, removeNotification = true)
                PrayerNotificationManager.dismissNotification(context, prayerKey)
                Toast.makeText(context, "Marked as prayed", Toast.LENGTH_SHORT).show()
            }
            PrayerNotificationManager.ACTION_SNOOZE_5 -> {
                PrayerCountdownService.stop(context, removeNotification = true)
                PrayerNotificationManager.dismissNotification(context, prayerKey)
                PrayerAlarmScheduler.scheduleCustomDelayAlarm(context, prayerKey, 5)
                Toast.makeText(context, "Snoozed for 5 minutes", Toast.LENGTH_SHORT).show()
            }
            PrayerNotificationManager.ACTION_REMIND_10 -> {
                PrayerCountdownService.stop(context, removeNotification = true)
                PrayerNotificationManager.dismissNotification(context, prayerKey)
                PrayerAlarmScheduler.scheduleCustomDelayAlarm(context, prayerKey, 10)
                Toast.makeText(context, "Will remind in 10 minutes", Toast.LENGTH_SHORT).show()
            }
            PrayerNotificationManager.ACTION_MUTE_TODAY -> {
                PrayerCountdownService.stop(context, removeNotification = true)
                PrayerNotificationManager.dismissNotification(context, prayerKey)
                val todayStr = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
                val prefs = context.getSharedPreferences("azan_prefs", Context.MODE_PRIVATE)
                prefs.edit().putString("mute_today_date", todayStr).apply()
                Toast.makeText(context, "Reminders muted for today", Toast.LENGTH_SHORT).show()
            }
        }
    }
}