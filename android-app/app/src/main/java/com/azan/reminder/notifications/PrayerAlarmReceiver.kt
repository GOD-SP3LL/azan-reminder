package com.azan.reminder.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.azan.reminder.AzanWidgetProvider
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

        val isReminder = intent.getBooleanExtra(PrayerAlarmScheduler.EXTRA_IS_REMINDER, false)
        if (isReminder) {
            val targetTimeMillis = intent.getLongExtra(PrayerAlarmScheduler.EXTRA_TARGET_TIME_MILLIS, prayerDate.time)
            if (targetTimeMillis > now) {
                PrayerCountdownService.start(context, prayerKey, targetTimeMillis, city.name)
            }
            return
        }

        // Exact Azan time reached: end any active pre-prayer countdown cleanly and post Adhan notification
        PrayerCountdownService.stop(context, removeNotification = false)
        val capitalizedName = prayerKey.replaceFirstChar { it.uppercase(Locale.US) }

        PrayerNotificationManager.showAdhanNotification(
            context = context,
            prayerName = capitalizedName,
            prayerTime = prayerDate,
            schedule = schedule,
            cityName = city.name,
            authorityTitle = prefs.authority.title
        )

        rawPrefs.edit()
            .putLong("global_last_notified_timestamp", now)
            .putLong("last_notified_ts_${prayerKey.lowercase(Locale.US)}", now)
            .apply()

        AzanWidgetProvider.updateAllWidgets(context)
        PrayerAlarmScheduler.scheduleAllPrayerAlarms(context)
    }
}
