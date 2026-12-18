package com.azan.reminder.notifications

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.content.res.Resources
import android.graphics.Color
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import com.azan.reminder.AzanWidgetProvider
import com.azan.reminder.MainActivity
import com.azan.reminder.R
import com.azan.reminder.core.AstronomicalCalculator
import com.azan.reminder.core.PrayerSchedule
import com.azan.reminder.ui.views.PrayerSceneBitmapGenerator
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

object PrayerNotificationManager {

    const val CHANNEL_ADHAN = "azan_adhan_v3"
    const val CHANNEL_REMINDERS = "azan_reminders_v3"
    const val CHANNEL_UPDATES = "azan_updates"

    const val ACTION_PRAYED = "com.azan.reminder.ACTION_PRAYED"
    const val ACTION_SNOOZE_5 = "com.azan.reminder.ACTION_SNOOZE_5"
    const val ACTION_REMIND_10 = "com.azan.reminder.ACTION_REMIND_10"
    const val ACTION_MUTE_TODAY = "com.azan.reminder.ACTION_MUTE_TODAY"

    private val timeFormat = SimpleDateFormat("h:mm a", Locale.US)

    private data class NotificationActionSpec(
        val label: String,
        val requestCode: Int,
        val action: String,
        val includePrayerKey: Boolean = true
    )

    private data class PrayerNotificationSpec(
        val channelId: String,
        val contentRequestCode: Int,
        val englishTitle: String,
        val collapsedSubtitle: String,
        val expandedTimeInfo: String,
        val progressPercent: Int,
        val contentTitle: String,
        val contentText: String,
        val priority: Int,
        val vibrationPattern: LongArray?,
        val silentUpdate: Boolean,
        val actions: List<NotificationActionSpec>
    )

    fun isSystemDarkMode(context: Context): Boolean {
        val systemNight = Resources.getSystem().configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        if (systemNight == Configuration.UI_MODE_NIGHT_YES) return true
        if (systemNight == Configuration.UI_MODE_NIGHT_NO) return false

        val appNight = context.applicationContext.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
        return appNight == Configuration.UI_MODE_NIGHT_YES
    }

    fun createChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

            // Clean up old silent channels so fresh HIGH importance channels take effect
            try {
                nm.deleteNotificationChannel("azan_adhan")
                nm.deleteNotificationChannel("azan_reminders")
                nm.deleteNotificationChannel("azan_adhan_v2")
                nm.deleteNotificationChannel("azan_reminders_v2")
            } catch (_: Exception) {}

            val defaultSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val audioAttributes = AudioAttributes.Builder()
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT)
                .build()

            val adhanChannel = NotificationChannel(
                CHANNEL_ADHAN,
                "Prayer Times",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Notifications on lock screen, status bar, and heads-up banner at exact prayer times"
                enableLights(true)
                lightColor = Color.parseColor("#8FD0FF")
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 400, 200, 400)
                setSound(defaultSoundUri, audioAttributes)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                setShowBadge(true)
            }

            val reminderChannel = NotificationChannel(
                CHANNEL_REMINDERS,
                "Prayer Reminders",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Pre-prayer reminders on lock screen and status bar"
                enableLights(true)
                lightColor = Color.parseColor("#8FD0FF")
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 300, 150, 300)
                setSound(defaultSoundUri, audioAttributes)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                setShowBadge(true)
            }

            val updatesChannel = NotificationChannel(
                CHANNEL_UPDATES,
                "App Updates",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Location and calculation updates"
                setSound(null, null)
                enableVibration(false)
            }

            nm.createNotificationChannel(adhanChannel)
            nm.createNotificationChannel(reminderChannel)
            nm.createNotificationChannel(updatesChannel)
        }
    }

    /**
     * Builds the lockscreen pre-prayer countdown notification (5m down to 1m in minutes,
     * then counting seconds below 1m) with a dynamically updated progress bar.
     */
    fun buildPrePrayerNotification(
        context: Context,
        prayerName: String,
        prayerTime: Date,
        schedule: PrayerSchedule,
        cityName: String,
        remainingMillis: Long = AstronomicalCalculator.PRE_PRAYER_REMINDER_MILLIS,
        isSilentUpdate: Boolean = false
    ): Notification {
        createChannels(context)
        val formattedTime = timeFormat.format(prayerTime)
        val clampedRemaining = remainingMillis.coerceAtLeast(0L)
        val remainingPhrase = AstronomicalCalculator.formatInRemaining(clampedRemaining)

        val leadMillis = AstronomicalCalculator.PRE_PRAYER_REMINDER_MILLIS
        val elapsedInWindow = (leadMillis - clampedRemaining).coerceIn(0L, leadMillis)
        val windowProgress = ((elapsedInWindow.toDouble() / leadMillis.toDouble()) * 100.0)
            .roundToInt()
            .coerceIn(2, 100)

        val spec = PrayerNotificationSpec(
            channelId = CHANNEL_REMINDERS,
            contentRequestCode = 101,
            englishTitle = prayerName.uppercase(Locale.US),
            collapsedSubtitle = "$remainingPhrase · $cityName",
            expandedTimeInfo = "$formattedTime · $remainingPhrase",
            progressPercent = windowProgress,
            contentTitle = if (clampedRemaining > 0L) "$prayerName $remainingPhrase" else "Time for $prayerName",
            contentText = "$formattedTime · $cityName",
            priority = NotificationCompat.PRIORITY_HIGH,
            vibrationPattern = if (isSilentUpdate) null else longArrayOf(0, 300, 150, 300),
            silentUpdate = isSilentUpdate,
            actions = listOf(
                NotificationActionSpec("Snooze 5 min", 102, ACTION_SNOOZE_5),
                NotificationActionSpec("Mute today", 103, ACTION_MUTE_TODAY, includePrayerKey = false)
            )
        )
        return buildPrayerNotification(context, prayerName, prayerTime, schedule, cityName, spec)
    }

    /**
     * Pre-prayer reminder notification (5 minutes before Azan)
     * Actions: Snooze 5 min | Mute today
     */
    fun showPrePrayerReminder(
        context: Context,
        prayerName: String,
        prayerTime: Date,
        schedule: PrayerSchedule,
        cityName: String,
        remainingMillis: Long = AstronomicalCalculator.PRE_PRAYER_REMINDER_MILLIS,
        isSilentUpdate: Boolean = false
    ) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val notif = buildPrePrayerNotification(
            context, prayerName, prayerTime, schedule, cityName, remainingMillis, isSilentUpdate
        )
        try {
            nm.notify(getNotificationId(prayerName), notif)
        } catch (_: SecurityException) {}
    }

    /**
     * At-prayer Adhan notification (high priority heads-up banner)
     * Actions: ✓ Prayed | Remind in 10 min
     */
    fun showAdhanNotification(
        context: Context,
        prayerName: String,
        prayerTime: Date,
        schedule: PrayerSchedule,
        cityName: String,
        authorityTitle: String
    ) {
        createChannels(context)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        val formattedTime = timeFormat.format(prayerTime)
        val spec = PrayerNotificationSpec(
            channelId = CHANNEL_ADHAN,
            contentRequestCode = 201,
            englishTitle = "$prayerName · NOW".uppercase(Locale.US),
            collapsedSubtitle = "It's time for prayer · $cityName",
            expandedTimeInfo = "$formattedTime · It's time for prayer",
            progressPercent = 100,
            contentTitle = "Time for $prayerName ($formattedTime)",
            contentText = "It's time for $prayerName · $cityName",
            priority = NotificationCompat.PRIORITY_MAX,
            vibrationPattern = longArrayOf(0, 400, 200, 400),
            silentUpdate = false,
            actions = listOf(
                NotificationActionSpec("✓ Prayed", 202, ACTION_PRAYED),
                NotificationActionSpec("Remind in 10 min", 203, ACTION_REMIND_10)
            )
        )
        val notif = buildPrayerNotification(context, prayerName, prayerTime, schedule, cityName, spec)
        try {
            nm.notify(getNotificationId(prayerName), notif)
        } catch (_: SecurityException) {}
    }

    private fun buildPrayerNotification(
        context: Context,
        prayerName: String,
        prayerTime: Date,
        schedule: PrayerSchedule,
        cityName: String,
        spec: PrayerNotificationSpec
    ): Notification {
        val prayerKey = prayerName.lowercase(Locale.US)
        val isDark = isSystemDarkMode(context)
        val isLight = !isDark
        val accentColor = AzanWidgetProvider.getPrayerAccentColor(prayerKey, isLight)
        val arabicTitle = getArabicName(prayerKey)
        val formattedTime = timeFormat.format(prayerTime)

        val collapsedLayout = if (isLight) {
            R.layout.notification_prayer_collapsed_light
        } else {
            R.layout.notification_prayer_collapsed
        }
        val collapsedViews = RemoteViews(context.packageName, collapsedLayout).apply {
            setInt(R.id.notif_dot, "setColorFilter", accentColor)
            setTextViewText(R.id.notif_collapsed_title, "${spec.englishTitle} · $formattedTime")
            setTextViewText(R.id.notif_collapsed_subtitle, spec.collapsedSubtitle)
            setTextViewText(R.id.notif_collapsed_arabic, arabicTitle)
            setTextColor(R.id.notif_collapsed_arabic, accentColor)
        }

        val expandedLayout = if (isLight) {
            R.layout.notification_prayer_expanded_light
        } else {
            R.layout.notification_prayer_expanded
        }
        val sceneBitmap = PrayerSceneBitmapGenerator.generateSceneBitmap(
            context = context,
            prayer = prayerKey,
            widthDp = 100,
            isNightMode = isDark
        )
        val progressBitmap = AzanWidgetProvider.generateProgressBarBitmap(
            progressPercent = spec.progressPercent,
            accentColor = accentColor,
            isLight = isLight
        )
        val expandedViews = RemoteViews(context.packageName, expandedLayout).apply {
            setImageViewBitmap(R.id.notif_scene_image, sceneBitmap)
            setTextViewText(R.id.notif_prayer_english, spec.englishTitle)
            setTextColor(R.id.notif_prayer_english, accentColor)
            setTextViewText(R.id.notif_prayer_arabic, arabicTitle)
            setTextViewText(R.id.notif_prayer_time_info, spec.expandedTimeInfo)
            setImageViewBitmap(R.id.notif_progress, progressBitmap)
            setTextViewText(R.id.notif_footer, "${schedule.hijriDateString} · $cityName")
        }

        val contentIntent = PendingIntent.getActivity(
            context,
            spec.contentRequestCode,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, spec.channelId)
            .setSmallIcon(R.drawable.ic_notification_azan)
            .setColor(accentColor)
            .setContentTitle(spec.contentTitle)
            .setContentText(spec.contentText)
            .setCustomContentView(collapsedViews)
            .setCustomBigContentView(expandedViews)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setContentIntent(contentIntent)
            .setPriority(spec.priority)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(NotificationCompat.CATEGORY_EVENT)
            .setOnlyAlertOnce(spec.silentUpdate)
            .setAutoCancel(true)

        if (spec.silentUpdate) {
            builder.setSilent(true)
        } else {
            val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            builder.setSound(soundUri)
            spec.vibrationPattern?.let { builder.setVibrate(it) }
        }

        for (actionSpec in spec.actions) {
            val actionIntent = PendingIntent.getBroadcast(
                context,
                actionSpec.requestCode,
                Intent(context, NotificationActionReceiver::class.java).apply {
                    action = actionSpec.action
                    if (actionSpec.includePrayerKey) {
                        putExtra("prayer_key", prayerKey)
                    }
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            builder.addAction(0, actionSpec.label, actionIntent)
        }

        return builder.build()
    }

    fun dismissNotification(context: Context, prayerKey: String) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        nm.cancel(getNotificationId(prayerKey))
    }

    fun getNotificationId(prayerKey: String): Int {
        return when (prayerKey.lowercase(Locale.US)) {
            "fajr" -> 1001
            "sunrise" -> 1002
            "dhuhr" -> 1003
            "asr" -> 1004
            "maghrib" -> 1005
            "isha" -> 1006
            else -> 1000
        }
    }

    private fun getArabicName(prayerKey: String): String {
        return when (prayerKey.lowercase(Locale.US)) {
            "fajr" -> "الفجر"
            "sunrise" -> "الشروق"
            "dhuhr" -> "الظهر"
            "asr" -> "العصر"
            "maghrib" -> "المغرب"
            "isha" -> "العشاء"
            else -> "الظهر"
        }
    }
}
