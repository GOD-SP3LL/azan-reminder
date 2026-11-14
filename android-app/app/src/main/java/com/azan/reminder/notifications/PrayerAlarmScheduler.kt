package com.azan.reminder.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.azan.reminder.core.AstronomicalCalculator
import com.azan.reminder.core.PrayerPreferences
import java.util.Calendar
import java.util.Date

object PrayerAlarmScheduler {

    const val ACTION_PRAYER_ALARM = "com.azan.reminder.ACTION_PRAYER_ALARM"
    const val EXTRA_PRAYER_KEY = "extra_prayer_key"
    const val EXTRA_IS_REMINDER = "extra_is_reminder"

    /**
     * Schedules the next upcoming prayer notification strictly in the future.
     * Notifications are delivered ONLY on the exact time of the prayer.
     */
    fun scheduleNextPrayerAlarms(context: Context) {
        val prefs = PrayerPreferences(context)
        if (!prefs.prayerRemindersEnabled) return

        val now = System.currentTimeMillis()
        val city = prefs.getCityLocation()

        // 1. Calculate today's schedule
        val todaySchedule = AstronomicalCalculator.calculate(
            coordinates = city.coordinates,
            date = Date(now),
            authority = prefs.authority,
            madhab = prefs.madhab,
            adjustmentsMinutes = prefs.getAllAdjustments(),
            highLatitudeRule = prefs.highLatitudeRule
        )

        // 2. Calculate tomorrow's schedule in case all of today's prayers have passed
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

        // Chronological list of prayer times today and tomorrow
        val candidates = listOf(
            Pair("fajr", todaySchedule.fajr.time),
            Pair("sunrise", todaySchedule.sunrise.time),
            Pair("dhuhr", todaySchedule.dhuhr.time),
            Pair("asr", todaySchedule.asr.time),
            Pair("maghrib", todaySchedule.maghrib.time),
            Pair("isha", todaySchedule.isha.time),
            Pair("fajr", tomorrowSchedule.fajr.time),
            Pair("sunrise", tomorrowSchedule.sunrise.time),
            Pair("dhuhr", tomorrowSchedule.dhuhr.time),
            Pair("asr", tomorrowSchedule.asr.time),
            Pair("maghrib", tomorrowSchedule.maghrib.time),
            Pair("isha", tomorrowSchedule.isha.time)
        )

        // Find the first upcoming prayer strictly in the future (at least 30 seconds from now)
        val nextCandidate = candidates.firstOrNull { it.second > now + 30_000L } ?: return

        val nextKey = nextCandidate.first
        val nextTimeMillis = nextCandidate.second

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return

        // Cancel any previous pending alarms to prevent duplicate or stale notifications
        cancelAllAlarms(context)

        // Schedule the exact at-prayer alarm
        val atPrayerIntent = Intent(context, PrayerAlarmReceiver::class.java).apply {
            action = ACTION_PRAYER_ALARM
            putExtra(EXTRA_PRAYER_KEY, nextKey)
            putExtra(EXTRA_IS_REMINDER, false)
        }
        val atPrayerPending = PendingIntent.getBroadcast(
            context, 501, atPrayerIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        setExactAlarm(alarmManager, nextTimeMillis, atPrayerPending)
    }

    fun scheduleCustomDelayAlarm(context: Context, prayerKey: String, delayMinutes: Int) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val targetMillis = System.currentTimeMillis() + (delayMinutes * 60 * 1000L)

        val snoozeIntent = Intent(context, PrayerAlarmReceiver::class.java).apply {
            action = ACTION_PRAYER_ALARM
            putExtra(EXTRA_PRAYER_KEY, prayerKey)
            putExtra(EXTRA_IS_REMINDER, false)
        }
        val snoozePending = PendingIntent.getBroadcast(
            context, 503, snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        setExactAlarm(alarmManager, targetMillis, snoozePending)
    }

    fun cancelAllAlarms(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val codes = listOf(501, 502, 503)
        for (code in codes) {
            val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
                action = ACTION_PRAYER_ALARM
            }
            val pi = PendingIntent.getBroadcast(
                context, code, intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (pi != null) {
                alarmManager.cancel(pi)
                pi.cancel()
            }
        }
    }

    private fun setExactAlarm(alarmManager: AlarmManager, timeMillis: Long, pendingIntent: PendingIntent) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, timeMillis, pendingIntent)
            } else {
                alarmManager.setExact(AlarmManager.RTC_WAKEUP, timeMillis, pendingIntent)
            }
        } catch (_: SecurityException) {
            alarmManager.set(AlarmManager.RTC_WAKEUP, timeMillis, pendingIntent)
        }
    }
}
