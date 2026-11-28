package com.azan.reminder.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.azan.reminder.core.AstronomicalCalculator
import com.azan.reminder.core.PrayerPreferences
import com.azan.reminder.core.PrayerSchedule
import java.util.Calendar
import java.util.Date
import java.util.Locale

object PrayerAlarmScheduler {

    const val ACTION_PRAYER_ALARM = "com.azan.reminder.ACTION_PRAYER_ALARM"
    const val EXTRA_PRAYER_KEY = "extra_prayer_key"
    const val EXTRA_IS_REMINDER = "extra_is_reminder"

    val PRAYER_KEYS = listOf("fajr", "sunrise", "dhuhr", "asr", "maghrib", "isha")

    fun getRequestCode(prayerKey: String): Int {
        return when (prayerKey.lowercase(Locale.US)) {
            "fajr" -> 601
            "sunrise" -> 602
            "dhuhr" -> 603
            "asr" -> 604
            "maghrib" -> 605
            "isha" -> 606
            else -> 600
        }
    }

    /**
     * Schedules exact, reliable alarms for ALL prayers that the user has enabled.
     * Each prayer has its own independent alarm slot so no prayer is missed.
     */
    fun scheduleAllPrayerAlarms(context: Context) {
        val prefs = PrayerPreferences(context)
        if (!prefs.prayerRemindersEnabled) {
            cancelAllAlarms(context)
            return
        }

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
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

        // 2. Calculate tomorrow's schedule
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

        for (prayerKey in PRAYER_KEYS) {
            val isEnabled = prefs.isPrayerNotificationEnabled(prayerKey)
            if (!isEnabled) {
                cancelPrayerAlarm(context, prayerKey)
                continue
            }

            val todayTime = getPrayerTime(todaySchedule, prayerKey)
            val tomorrowTime = getPrayerTime(tomorrowSchedule, prayerKey)

            // If today's prayer time is at least 10 seconds in the future, schedule for today;
            // otherwise, schedule for tomorrow.
            val targetMillis = if (todayTime > now + 10_000L) todayTime else tomorrowTime

            val requestCode = getRequestCode(prayerKey)
            val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
                action = ACTION_PRAYER_ALARM
                putExtra(EXTRA_PRAYER_KEY, prayerKey)
                putExtra(EXTRA_IS_REMINDER, false)
            }
            val pendingIntent = PendingIntent.getBroadcast(
                context, requestCode, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            setExactAlarm(alarmManager, targetMillis, pendingIntent)
        }
    }

    /**
     * Backwards-compatible alias for existing call sites.
     */
    fun scheduleNextPrayerAlarms(context: Context) {
        scheduleAllPrayerAlarms(context)
    }

    fun cancelPrayerAlarm(context: Context, prayerKey: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val requestCode = getRequestCode(prayerKey)
        val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
            action = ACTION_PRAYER_ALARM
        }
        val pi = PendingIntent.getBroadcast(
            context, requestCode, intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) {
            alarmManager.cancel(pi)
            pi.cancel()
        }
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
        val codes = listOf(501, 502, 503, 601, 602, 603, 604, 605, 606)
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

    private fun getPrayerTime(schedule: PrayerSchedule, prayerKey: String): Long {
        return when (prayerKey.lowercase(Locale.US)) {
            "fajr" -> schedule.fajr.time
            "sunrise" -> schedule.sunrise.time
            "dhuhr" -> schedule.dhuhr.time
            "asr" -> schedule.asr.time
            "maghrib" -> schedule.maghrib.time
            "isha" -> schedule.isha.time
            else -> schedule.dhuhr.time
        }
    }

    private fun setExactAlarm(alarmManager: AlarmManager, timeMillis: Long, pendingIntent: PendingIntent) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, timeMillis, pendingIntent)
                } else {
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, timeMillis, pendingIntent)
                }
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, timeMillis, pendingIntent)
            } else {
                alarmManager.setExact(AlarmManager.RTC_WAKEUP, timeMillis, pendingIntent)
            }
        } catch (_: SecurityException) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, timeMillis, pendingIntent)
            } else {
                alarmManager.set(AlarmManager.RTC_WAKEUP, timeMillis, pendingIntent)
            }
        }
    }
}
