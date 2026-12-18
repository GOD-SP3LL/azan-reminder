package com.azan.reminder.notifications

import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.azan.reminder.AzanWidgetProvider
import com.azan.reminder.core.AstronomicalCalculator
import com.azan.reminder.core.PrayerPreferences
import java.util.Date
import java.util.Locale

/**
 * Drives live 5-minute pre-Azan countdown updates for both the lockscreen notification
 * and home-screen widgets (in minutes from 5m down to 1m, then per-second from 59s to 1s).
 */
class PrayerCountdownService : Service() {

    private val handler = Handler(Looper.getMainLooper())
    private var prayerKey: String = "dhuhr"
    private var targetTimeMillis: Long = 0L
    private var cityName: String = ""
    private var hasPostedInitial = false

    private val tickRunnable = object : Runnable {
        override fun run() {
            updateCountdownStep()
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            val removeNotif = intent.getBooleanExtra(EXTRA_REMOVE_NOTIFICATION, false)
            ServiceCompat.stopForeground(
                this,
                if (removeNotif) ServiceCompat.STOP_FOREGROUND_REMOVE else ServiceCompat.STOP_FOREGROUND_DETACH
            )
            stopSelf()
            return START_NOT_STICKY
        }

        val key = intent?.getStringExtra(PrayerAlarmScheduler.EXTRA_PRAYER_KEY)
        val target = intent?.getLongExtra(PrayerAlarmScheduler.EXTRA_TARGET_TIME_MILLIS, 0L) ?: 0L
        val city = intent?.getStringExtra(EXTRA_CITY_NAME)

        if (key.isNullOrBlank() || target <= 0L) {
            stopSelf()
            return START_NOT_STICKY
        }

        prayerKey = key
        targetTimeMillis = target
        cityName = city ?: PrayerPreferences(this).getCityLocation().name
        hasPostedInitial = false

        handler.removeCallbacks(tickRunnable)
        updateCountdownStep()
        return START_NOT_STICKY
    }

    private fun updateCountdownStep() {
        val now = System.currentTimeMillis()
        val remainingMillis = (targetTimeMillis - now).coerceAtLeast(0L)

        val prefs = PrayerPreferences(this)
        val city = prefs.getCityLocation()
        val displayCity = cityName.ifBlank { city.name }
        val schedule = AstronomicalCalculator.calculate(
            coordinates = city.coordinates,
            date = Date(now),
            authority = prefs.authority,
            madhab = prefs.madhab,
            adjustmentsMinutes = prefs.getAllAdjustments(),
            highLatitudeRule = prefs.highLatitudeRule
        )

        val prayerDisplayName = prayerKey.replaceFirstChar { it.uppercase(Locale.US) }
        val isInitial = !hasPostedInitial
        hasPostedInitial = true

        val notif = PrayerNotificationManager.buildPrePrayerNotification(
            context = this,
            prayerName = prayerDisplayName,
            prayerTime = Date(targetTimeMillis),
            schedule = schedule,
            cityName = displayCity,
            remainingMillis = remainingMillis,
            isSilentUpdate = !isInitial
        )

        if (isInitial) {
            val fgType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            } else {
                0
            }
            ServiceCompat.startForeground(
                this,
                PrayerNotificationManager.getNotificationId(prayerKey),
                notif,
                fgType
            )
        } else {
            PrayerNotificationManager.showPrePrayerReminder(
                context = this,
                prayerName = prayerDisplayName,
                prayerTime = Date(targetTimeMillis),
                schedule = schedule,
                cityName = displayCity,
                remainingMillis = remainingMillis,
                isSilentUpdate = true
            )
        }

        AzanWidgetProvider.updateAllWidgets(this)

        if (remainingMillis <= 0L) {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_DETACH)
            stopSelf()
            return
        }

        val nextDelayMs = if (remainingMillis > 60_000L) {
            val msUntilNextMinute = ((remainingMillis - 1L) % 60_000L) + 1L
            val msUntilOneMinuteMark = remainingMillis - 60_000L
            minOf(msUntilNextMinute, msUntilOneMinuteMark).coerceIn(100L, 60_000L)
        } else {
            val msUntilNextSecond = ((remainingMillis - 1L) % 1000L) + 1L
            msUntilNextSecond.coerceIn(200L, 1000L)
        }
        handler.postDelayed(tickRunnable, nextDelayMs)
    }

    override fun onDestroy() {
        handler.removeCallbacks(tickRunnable)
        super.onDestroy()
    }

    companion object {
        private const val ACTION_STOP = "com.azan.reminder.ACTION_STOP_COUNTDOWN"
        private const val EXTRA_CITY_NAME = "extra_city_name"
        private const val EXTRA_REMOVE_NOTIFICATION = "extra_remove_notification"

        fun start(context: Context, prayerKey: String, targetTimeMillis: Long, cityName: String) {
            val intent = Intent(context, PrayerCountdownService::class.java).apply {
                putExtra(PrayerAlarmScheduler.EXTRA_PRAYER_KEY, prayerKey)
                putExtra(PrayerAlarmScheduler.EXTRA_TARGET_TIME_MILLIS, targetTimeMillis)
                putExtra(EXTRA_CITY_NAME, cityName)
            }
            try {
                ContextCompat.startForegroundService(context, intent)
            } catch (_: Exception) {
                // Fallback to static notification + widget refresh if OS restricts foreground start
                val prefs = PrayerPreferences(context)
                val city = prefs.getCityLocation()
                val now = System.currentTimeMillis()
                val schedule = AstronomicalCalculator.calculate(
                    coordinates = city.coordinates,
                    date = Date(now),
                    authority = prefs.authority,
                    madhab = prefs.madhab,
                    adjustmentsMinutes = prefs.getAllAdjustments(),
                    highLatitudeRule = prefs.highLatitudeRule
                )
                PrayerNotificationManager.showPrePrayerReminder(
                    context = context,
                    prayerName = prayerKey.replaceFirstChar { it.uppercase(Locale.US) },
                    prayerTime = Date(targetTimeMillis),
                    schedule = schedule,
                    cityName = cityName,
                    remainingMillis = (targetTimeMillis - now).coerceAtLeast(0L)
                )
                AzanWidgetProvider.updateAllWidgets(context)
            }
        }

        fun stop(context: Context, removeNotification: Boolean = false) {
            val intent = Intent(context, PrayerCountdownService::class.java).apply {
                action = ACTION_STOP
                putExtra(EXTRA_REMOVE_NOTIFICATION, removeNotification)
            }
            try {
                context.stopService(intent)
            } catch (_: Exception) {}
        }
    }
}
