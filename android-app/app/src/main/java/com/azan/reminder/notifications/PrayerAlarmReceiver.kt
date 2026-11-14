package com.azan.reminder.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.azan.reminder.core.AstronomicalCalculator
import com.azan.reminder.core.PrayerPreferences
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

class PrayerAlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val prefs = PrayerPreferences(context)
        if (!prefs.prayerRemindersEnabled) return

        // Check if notifications are muted for today
        val todayStr = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
        val rawPrefs = context.getSharedPreferences("azan_prefs", Context.MODE_PRIVATE)
        val mutedDate = rawPrefs.getString("mute_today_date", "")
        if (mutedDate == todayStr) return

        val prayerKey = intent.getStringExtra(PrayerAlarmScheduler.EXTRA_PRAYER_KEY) ?: return
        val now = System.currentTimeMillis()

        // Anti-Spam Guard 1: Minimum 10 minutes between ANY two prayer notifications
        val globalLastNotified = rawPrefs.getLong("global_last_notified_timestamp", 0L)
        if (now - globalLastNotified < 10 * 60 * 1000L) {
            PrayerAlarmScheduler.scheduleNextPrayerAlarms(context)
            return
        }

        // Anti-Spam Guard 2: Minimum 3 hours between notifications for the SAME prayer
        val lastPrayerNotified = rawPrefs.getLong("last_notified_ts_${prayerKey.lowercase(Locale.US)}", 0L)
        if (now - lastPrayerNotified < 3 * 3600 * 1000L) {
            PrayerAlarmScheduler.scheduleNextPrayerAlarms(context)
            return
        }

        val city = prefs.getCityLocation()
        val schedule = AstronomicalCalculator.calculate(
            coordinates = city.coordinates,
            date = Date(now),
            authority = prefs.authority,
            madhab = prefs.madhab,
            adjustmentsMinutes = prefs.getAllAdjustments(),
            highLatitudeRule = prefs.highLatitudeRule
        )

        // Find the intended prayer time for today
        var prayerDate = when (prayerKey.lowercase(Locale.US)) {
            "fajr" -> schedule.fajr
            "sunrise" -> schedule.sunrise
            "dhuhr" -> schedule.dhuhr
            "asr" -> schedule.asr
            "maghrib" -> schedule.maghrib
            else -> schedule.isha
        }

        // Sanity Check: Notifications must be delivered ONLY on the exact time of the prayer.
        // If an alarm fires more than 15 minutes away from the actual prayer time (e.g. a stale intent from the past),
        // discard it immediately without displaying a wrong notification.
        val diffMillis = abs(now - prayerDate.time)
        if (diffMillis > 15 * 60 * 1000L) {
            // Check if it's Fajr just before midnight or next morning
            val calTomorrow = Calendar.getInstance().apply {
                timeInMillis = now
                add(Calendar.DAY_OF_YEAR, 1)
            }
            val tomorrowSchedule = AstronomicalCalculator.calculate(
                coordinates = city.coordinates,
                date = calTomorrow.time,
                authority = prefs.authority,
                madhab = prefs.madhab,
                adjustmentsMinutes = prefs.getAllAdjustments(),
                highLatitudeRule = prefs.highLatitudeRule
            )
            val tomorrowPrayerDate = when (prayerKey.lowercase(Locale.US)) {
                "fajr" -> tomorrowSchedule.fajr
                "sunrise" -> tomorrowSchedule.sunrise
                "dhuhr" -> tomorrowSchedule.dhuhr
                "asr" -> tomorrowSchedule.asr
                "maghrib" -> tomorrowSchedule.maghrib
                else -> tomorrowSchedule.isha
            }

            if (abs(now - tomorrowPrayerDate.time) <= 15 * 60 * 1000L) {
                prayerDate = tomorrowPrayerDate
            } else {
                // Stale or invalid alarm; drop and reschedule the true next prayer
                PrayerAlarmScheduler.scheduleNextPrayerAlarms(context)
                return
            }
        }

        val capitalizedName = prayerKey.replaceFirstChar { it.uppercase() }

        // Deliver notification exactly on prayer time
        PrayerNotificationManager.showAdhanNotification(
            context = context,
            prayerName = capitalizedName,
            prayerTime = prayerDate,
            schedule = schedule,
            cityName = city.name,
            authorityTitle = prefs.authority.title
        )

        // Record timestamp to enforce anti-spam cooldowns
        rawPrefs.edit()
            .putLong("global_last_notified_timestamp", now)
            .putLong("last_notified_ts_${prayerKey.lowercase(Locale.US)}", now)
            .apply()

        // Schedule next upcoming prayer alarm strictly in the future
        PrayerAlarmScheduler.scheduleNextPrayerAlarms(context)
    }
}
