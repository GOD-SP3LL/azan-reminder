package com.azan.reminder.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.azan.reminder.core.AstronomicalCalculator
import com.azan.reminder.core.PrayerPreferences
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PrayerAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val prefs = PrayerPreferences(context)
        if (!prefs.prayerRemindersEnabled) return

        val prayerKey = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_PRAYER_KEY) ?: return
        if (!prefs.isPrayerNotificationEnabled(prayerKey)) {
            // Notifications for this specific prayer were turned off by user
            return
        }

        // Check if notifications are muted for today
        val todayStr = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
        val rawPrefs = context.getSharedPreferences("azan_prefs", Context.MODE_PRIVATE)
        val mutedDate = rawPrefs.getString("mute_today_date", "")
        if (mutedDate == todayStr) return

        val now = System.currentTimeMillis()
        val city = prefs.getCityLocation()
        val schedule = AstronomicalCalculator.calculate(
            coordinates = city.coordinates,
            date = Date(now),
            authority = prefs.authority,
            madhab = prefs.madhab,
            adjustmentsMinutes = prefs.getAllAdjustments(),
            highLatitudeRule = prefs.highLatitudeRule
        )

        val prayerDate = when (prayerKey.lowercase(Locale.US)) {
            "fajr" -> schedule.fajr
            "sunrise" -> schedule.sunrise
            "dhuhr" -> schedule.dhuhr
            "asr" -> schedule.asr
            "maghrib" -> schedule.maghrib
            else -> schedule.isha
        }

        val capitalizedName = prayerKey.replaceFirstChar { it.uppercase() }

        // Deliver notification on lockscreen, status bar, and heads-up banner
        PrayerNotificationManager.showAdhanNotification(
            context = context,
            prayerName = capitalizedName,
            prayerTime = prayerDate,
            schedule = schedule,
            cityName = city.name,
            authorityTitle = prefs.authority.title
        )

        // Record timestamp
        rawPrefs.edit()
            .putLong("global_last_notified_timestamp", now)
            .putLong("last_notified_ts_${prayerKey.lowercase(Locale.US)}", now)
            .apply()

        // Update home screen widgets to immediately reflect current prayer
        com.azan.reminder.AzanWidgetProvider.updateAllWidgets(context)

        // Reschedule alarms for upcoming prayers
        PrayerAlarmScheduler.scheduleAllPrayerAlarms(context)
    }
}
