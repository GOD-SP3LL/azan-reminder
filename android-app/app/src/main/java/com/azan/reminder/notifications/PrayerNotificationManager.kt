package com.azan.reminder.notifications

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.widget.RemoteViews
import androidx.core.app.NotificationCompat
import com.azan.reminder.MainActivity
import com.azan.reminder.R
import com.azan.reminder.core.PrayerSchedule
import com.azan.reminder.ui.views.PrayerSceneBitmapGenerator
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PrayerNotificationManager {

    const val CHANNEL_ADHAN = "azan_adhan_v3"
    const val CHANNEL_REMINDERS = "azan_reminders_v3"
    const val CHANNEL_UPDATES = "azan_updates"

    const val ACTION_PRAYED = "com.azan.reminder.ACTION_PRAYED"
    const val ACTION_SNOOZE_5 = "com.azan.reminder.ACTION_SNOOZE_5"
    const val ACTION_REMIND_10 = "com.azan.reminder.ACTION_REMIND_10"
    const val ACTION_MUTE_TODAY = "com.azan.reminder.ACTION_MUTE_TODAY"

    private val timeFormat = SimpleDateFormat("h:mm a", Locale.US)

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

            // 1. Prayer Times Notifications (Alerting on Status bar, Lockscreen, and Heads-up)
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
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
                setShowBadge(true)
            }

            // 2. Reminders (Alerting on Lockscreen & status bar)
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
                lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
                setShowBadge(true)
            }

            // 3. Updates (Low importance, silent)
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
     * Pre-prayer reminder notification (e.g. 10 minutes before)
     * Actions: Snooze 5 min | Mute today
     */
    fun showPrePrayerReminder(
        context: Context,
        prayerName: String,
        prayerTime: Date,
        schedule: PrayerSchedule,
        cityName: String,
        minutesBefore: Int = 10
    ) {
        createChannels(context)
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        val prayerKey = prayerName.lowercase(Locale.US)
        val accentColor = getPrayerAccentColor(prayerKey)
        val englishTitle = prayerName.uppercase(Locale.US)
        val arabicTitle = getArabicName(prayerKey)
        val formattedTime = timeFormat.format(prayerTime)

        // Collapsed RemoteViews (Displayed by default on Status Bar and Lockscreen)
        val collapsedViews = RemoteViews(context.packageName, R.layout.notification_prayer_collapsed).apply {
            setInt(R.id.notif_dot, "setBackgroundColor", accentColor)
            setTextViewText(R.id.notif_collapsed_title, "$englishTitle · $formattedTime")
            setTextViewText(R.id.notif_collapsed_subtitle, "in $minutesBefore min · $cityName")
            setTextViewText(R.id.notif_collapsed_arabic, arabicTitle)
            setTextColor(R.id.notif_collapsed_arabic, accentColor)
        }

        // Expanded RemoteViews
        val expandedViews = RemoteViews(context.packageName, R.layout.notification_prayer_expanded)
        val sceneBitmap = PrayerSceneBitmapGenerator.generateSceneBitmap(context, prayerKey, 100)
        expandedViews.setImageViewBitmap(R.id.notif_scene_image, sceneBitmap)
        expandedViews.setTextViewText(R.id.notif_prayer_english, englishTitle)
        expandedViews.setTextColor(R.id.notif_prayer_english, accentColor)
        expandedViews.setTextViewText(R.id.notif_prayer_arabic, arabicTitle)
        expandedViews.setTextViewText(R.id.notif_prayer_time_info, "$formattedTime · in $minutesBefore min")
        expandedViews.setProgressBar(R.id.notif_progress, 100, 80, false)
        expandedViews.setTextViewText(R.id.notif_footer, "${schedule.hijriDateString} · $cityName")

        // Content intent
        val contentIntent = PendingIntent.getActivity(
            context, 101,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Actions: Snooze 5 min & Mute today
        val snoozeIntent = PendingIntent.getBroadcast(
            context, 102,
            Intent(context, NotificationActionReceiver::class.java).apply {
                action = ACTION_SNOOZE_5
                putExtra("prayer_key", prayerKey)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val muteIntent = PendingIntent.getBroadcast(
            context, 103,
            Intent(context, NotificationActionReceiver::class.java).apply {
                action = ACTION_MUTE_TODAY
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val notif = NotificationCompat.Builder(context, CHANNEL_REMINDERS)
            .setSmallIcon(R.drawable.ic_notification_azan)
            .setColor(accentColor)
            .setContentTitle("$prayerName in $minutesBefore minutes")
            .setContentText("$formattedTime · $cityName")
            .setCustomContentView(collapsedViews)
            .setCustomBigContentView(expandedViews)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setContentIntent(contentIntent)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(NotificationCompat.CATEGORY_EVENT)
            .setAutoCancel(true)
            .setSound(soundUri)
            .setVibrate(longArrayOf(0, 300, 150, 300))
            .addAction(0, "Snooze 5 min", snoozeIntent)
            .addAction(0, "Mute today", muteIntent)
            .build()

        nm.notify(getNotificationId(prayerKey), notif)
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

        val prayerKey = prayerName.lowercase(Locale.US)
        val accentColor = getPrayerAccentColor(prayerKey)
        val englishTitle = "$prayerName · NOW".uppercase(Locale.US)
        val arabicTitle = getArabicName(prayerKey)
        val formattedTime = timeFormat.format(prayerTime)

        // Collapsed RemoteViews (Displayed by default on Status Bar and Lockscreen)
        val collapsedViews = RemoteViews(context.packageName, R.layout.notification_prayer_collapsed).apply {
            setInt(R.id.notif_dot, "setBackgroundColor", accentColor)
            setTextViewText(R.id.notif_collapsed_title, "$englishTitle · $formattedTime")
            setTextViewText(R.id.notif_collapsed_subtitle, "It's time for prayer · $cityName")
            setTextViewText(R.id.notif_collapsed_arabic, arabicTitle)
            setTextColor(R.id.notif_collapsed_arabic, accentColor)
        }

        // Expanded RemoteViews
        val expandedViews = RemoteViews(context.packageName, R.layout.notification_prayer_expanded)
        val sceneBitmap = PrayerSceneBitmapGenerator.generateSceneBitmap(context, prayerKey, 100)
        expandedViews.setImageViewBitmap(R.id.notif_scene_image, sceneBitmap)
        expandedViews.setTextViewText(R.id.notif_prayer_english, englishTitle)
        expandedViews.setTextColor(R.id.notif_prayer_english, accentColor)
        expandedViews.setTextViewText(R.id.notif_prayer_arabic, arabicTitle)
        expandedViews.setTextViewText(R.id.notif_prayer_time_info, "$formattedTime · It's time for prayer")
        expandedViews.setProgressBar(R.id.notif_progress, 100, 100, false)
        expandedViews.setTextViewText(R.id.notif_footer, "${schedule.hijriDateString} · $cityName")

        val contentIntent = PendingIntent.getActivity(
            context, 201,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Actions: Prayed & Remind in 10 min
        val prayedIntent = PendingIntent.getBroadcast(
            context, 202,
            Intent(context, NotificationActionReceiver::class.java).apply {
                action = ACTION_PRAYED
                putExtra("prayer_key", prayerKey)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val remind10Intent = PendingIntent.getBroadcast(
            context, 203,
            Intent(context, NotificationActionReceiver::class.java).apply {
                action = ACTION_REMIND_10
                putExtra("prayer_key", prayerKey)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val notif = NotificationCompat.Builder(context, CHANNEL_ADHAN)
            .setSmallIcon(R.drawable.ic_notification_azan)
            .setColor(accentColor)
            .setContentTitle("Time for $prayerName ($formattedTime)")
            .setContentText("It's time for $prayerName · $cityName")
            .setCustomContentView(collapsedViews)
            .setCustomBigContentView(expandedViews)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setContentIntent(contentIntent)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setCategory(NotificationCompat.CATEGORY_EVENT)
            .setAutoCancel(true)
            .setSound(soundUri)
            .setVibrate(longArrayOf(0, 400, 200, 400))
            .addAction(0, "✓ Prayed", prayedIntent)
            .addAction(0, "Remind in 10 min", remind10Intent)
            .build()

        nm.notify(getNotificationId(prayerKey), notif)
    }

    fun dismissNotification(context: Context, prayerKey: String) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        nm.cancel(getNotificationId(prayerKey))
    }

    private fun getNotificationId(prayerKey: String): Int {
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

    private fun getPrayerAccentColor(prayerKey: String): Int {
        return when (prayerKey.lowercase(Locale.US)) {
            "fajr" -> Color.parseColor("#FF8FA3")
            "asr" -> Color.parseColor("#FFA726")
            "maghrib" -> Color.parseColor("#FF6F61")
            "isha" -> Color.parseColor("#9BB5FF")
            else -> Color.parseColor("#8FD0FF")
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