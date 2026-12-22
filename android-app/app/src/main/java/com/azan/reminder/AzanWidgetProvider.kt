package com.azan.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.*
import android.os.Build
import android.view.View
import android.widget.RemoteViews
import com.azan.reminder.core.AstronomicalCalculator
import com.azan.reminder.core.PrayerPreferences
import com.azan.reminder.core.PrayerSchedule
import com.azan.reminder.core.UpcomingIqamath
import com.azan.reminder.ui.views.PrayerGaugeBitmapGenerator
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AzanWidgetProvider : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            ACTION_SET_WIDGET_MODE -> {
                val appWidgetId = intent.getIntExtra(EXTRA_WIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
                val mode = intent.getStringExtra(EXTRA_MODE) ?: "now"
                if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                    val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    prefs.edit().putString("widget_mode_$appWidgetId", mode).apply()

                    val appWidgetManager = AppWidgetManager.getInstance(context)
                    updateAppWidget(context, appWidgetManager, appWidgetId, isLight = false)
                }
            }
            ACTION_WIDGET_IQAMATH_TICK -> updateAllWidgets(context)
        }
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId, isLight = false)
        }
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        cancelWidgetTickIfNoWidgets(context)
    }

    companion object {
        const val ACTION_SET_WIDGET_MODE = "com.azan.reminder.ACTION_SET_WIDGET_MODE"
        const val ACTION_WIDGET_IQAMATH_TICK = "com.azan.reminder.ACTION_WIDGET_IQAMATH_TICK"
        const val EXTRA_WIDGET_ID = "extra_widget_id"
        const val EXTRA_MODE = "extra_mode"
        private const val PREFS_NAME = "azan_widget_prefs"
        private const val WIDGET_TICK_REQUEST_CODE = 812

        private val timeFormat = SimpleDateFormat("h:mm a", Locale.US)
        private val dateFormat = SimpleDateFormat("MMMM d, yyyy", Locale.US)

        fun updateAppWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int,
            isLight: Boolean = false
        ) {
            try {
                val prayerPrefs = PrayerPreferences(context)
                val city = prayerPrefs.getCityLocation()
                val now = Date()
                val adjustments = prayerPrefs.getAllAdjustments()
                val iqamathMinutes = prayerPrefs.getAllIqamathMinutes()

                val schedule = AstronomicalCalculator.calculate(
                    coordinates = city.coordinates,
                    date = now,
                    authority = prayerPrefs.authority,
                    madhab = prayerPrefs.madhab,
                    adjustmentsMinutes = adjustments,
                    highLatitudeRule = prayerPrefs.highLatitudeRule
                )

                val upcomingIqamath = AstronomicalCalculator.findUpcomingIqamath(
                    coordinates = city.coordinates,
                    now = now,
                    authority = prayerPrefs.authority,
                    madhab = prayerPrefs.madhab,
                    adjustmentsMinutes = adjustments,
                    highLatitudeRule = prayerPrefs.highLatitudeRule,
                    iqamathMinutes = iqamathMinutes,
                    todaySchedule = schedule
                )

                val widgetPrefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                val mode = widgetPrefs.getString("widget_mode_$appWidgetId", "now") ?: "now"
                val isAllPrayers = (mode == "all")

                val layoutId = if (isLight) R.layout.widget_azan_light else R.layout.widget_azan
                val views = RemoteViews(context.packageName, layoutId)

                // 1. Toggle visibility between [Now View] and [All Prayers View]
                views.setViewVisibility(R.id.widget_layout_now, if (isAllPrayers) View.GONE else View.VISIBLE)
                views.setViewVisibility(R.id.widget_layout_all, if (isAllPrayers) View.VISIBLE else View.GONE)

                // 2. Populate NOW VIEW
                populateNowView(context, views, schedule, upcomingIqamath, city.name, isLight)

                // 3. Populate ALL PRAYERS VIEW
                populateAllPrayersView(views, schedule, city.name, isLight)

                // 4. Attach Tab Switch Click Listeners
                val targetClass = if (isLight) AzanWidgetProviderLight::class.java else AzanWidgetProvider::class.java

                val showAllIntent = Intent(context, targetClass).apply {
                    action = ACTION_SET_WIDGET_MODE
                    putExtra(EXTRA_WIDGET_ID, appWidgetId)
                    putExtra(EXTRA_MODE, "all")
                }
                val showAllPending = PendingIntent.getBroadcast(
                    context, appWidgetId * 10 + 1, showAllIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(R.id.btn_now_tab_all, showAllPending)

                val showNowIntent = Intent(context, targetClass).apply {
                    action = ACTION_SET_WIDGET_MODE
                    putExtra(EXTRA_WIDGET_ID, appWidgetId)
                    putExtra(EXTRA_MODE, "now")
                }
                val showNowPending = PendingIntent.getBroadcast(
                    context, appWidgetId * 10 + 2, showNowIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(R.id.btn_all_tab_now, showNowPending)

                // 5. Open App when tapping content body
                val openAppIntent = Intent(context, MainActivity::class.java)
                val openAppPending = PendingIntent.getActivity(
                    context, appWidgetId * 10 + 3, openAppIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                views.setOnClickPendingIntent(R.id.widget_now_left_card, openAppPending)
                views.setOnClickPendingIntent(R.id.widget_prayer_arabic, openAppPending)

                appWidgetManager.updateAppWidget(appWidgetId, views)
                scheduleWidgetIqamathTick(context, upcomingIqamath, schedule)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }

        private fun populateNowView(
            context: Context,
            views: RemoteViews,
            schedule: PrayerSchedule,
            upcomingIqamath: UpcomingIqamath?,
            cityName: String,
            isLight: Boolean
        ) {
            val prayerKey = schedule.currentPrayer.lowercase(Locale.US)
            val nextPrayerKey = schedule.nextPrayer.lowercase(Locale.US)
            val accentColor = getPrayerAccentColor(prayerKey, isLight)

            val currDate = getPrayerDate(schedule, schedule.currentPrayer)
            val nextDate = getPrayerDate(schedule, schedule.nextPrayer)
            val badgeText = AstronomicalCalculator.formatInRemaining(schedule.timeRemainingMillis)

            // 1. Left Card: Circular Ring Gauge (84dp) counting down to upcoming Iqamath
            val ringProgress = upcomingIqamath?.progressPercent ?: schedule.progressPercent
            val timeRemainingStr = AstronomicalCalculator.formatCompactRemaining(
                upcomingIqamath?.remainingMillis ?: schedule.timeRemainingMillis
            )
            val ringBitmap = PrayerGaugeBitmapGenerator.generateGaugeRing(
                context,
                ringProgress,
                accentColor,
                isLight,
                84
            )
            views.setImageViewBitmap(R.id.widget_gauge_ring, ringBitmap)
            views.setTextViewText(R.id.widget_gauge_time, timeRemainingStr)
            views.setTextColor(R.id.widget_gauge_time, if (isLight) Color.parseColor("#1C1C1E") else Color.WHITE)

            if (upcomingIqamath != null) {
                val iqamathUpper = upcomingIqamath.prayerKey.uppercase(Locale.US)
                views.setTextViewText(R.id.widget_gauge_label, "until Iqamath")
                views.setTextViewText(R.id.widget_left_current_info, "$iqamathUpper ${timeFormat.format(upcomingIqamath.adhanTime)}")
                views.setTextViewText(R.id.widget_left_next_info, "→ IQAMATH ${timeFormat.format(upcomingIqamath.iqamathTime)}")
            } else {
                val nextCapital = schedule.nextPrayer.replaceFirstChar { it.uppercase() }
                views.setTextViewText(R.id.widget_gauge_label, "until $nextCapital")
                views.setTextViewText(R.id.widget_left_current_info, "${prayerKey.uppercase(Locale.US)} ${timeFormat.format(currDate)}")
                views.setTextViewText(R.id.widget_left_next_info, "→ ${nextPrayerKey.uppercase(Locale.US)} ${timeFormat.format(nextDate)}")
            }
            views.setTextColor(R.id.widget_left_next_info, if (isLight) Color.parseColor("#1C1C1E") else Color.WHITE)

            // 2. Right Section: Hero
            views.setTextViewText(R.id.widget_prayer_english, prayerKey.uppercase(Locale.US))
            views.setTextColor(R.id.widget_prayer_english, accentColor)
            views.setTextViewText(R.id.widget_prayer_since, "Since ${timeFormat.format(currDate)}")

            views.setTextViewText(R.id.widget_prayer_arabic, getArabicName(prayerKey))
            views.setTextColor(R.id.widget_prayer_arabic, if (isLight) Color.parseColor("#1C1C1E") else Color.WHITE)

            // 3. Right Section: Next Prayer Card
            views.setTextViewText(R.id.widget_next_header, "${nextPrayerKey.uppercase(Locale.US)} · UP NEXT")
            views.setTextViewText(R.id.widget_next_time, timeFormat.format(nextDate))
            views.setTextColor(R.id.widget_next_time, if (isLight) Color.parseColor("#1C1C1E") else Color.WHITE)

            views.setTextViewText(R.id.widget_next_badge, badgeText)
            views.setTextColor(R.id.widget_next_badge, if (isLight) Color.parseColor("#9A580A") else Color.parseColor("#FFB340"))

            views.setTextViewText(R.id.widget_next_arabic, getArabicName(nextPrayerKey))
            views.setTextColor(R.id.widget_next_arabic, if (isLight) Color.parseColor("#1C1C1E") else Color.WHITE)

            val nextProgressBitmap = generateProgressBarBitmap(
                schedule.progressPercent,
                accentColor,
                isLight
            )
            views.setImageViewBitmap(R.id.widget_next_progress, nextProgressBitmap)

            // 4. Full-Width Footer: Hijri Date on far-left below counter card, Location on right
            val hijriFormatted = "• ${schedule.hijriDateString}"
            views.setTextViewText(R.id.widget_footer_date, hijriFormatted)
            views.setTextColor(R.id.widget_footer_date, if (isLight) Color.parseColor("#6E6E73") else Color.parseColor("#8E8E93"))
            val cleanCity = formatCityLocation(cityName)
            views.setTextViewText(R.id.widget_footer_city, cleanCity)
            views.setTextColor(R.id.widget_footer_city, if (isLight) Color.parseColor("#1C1C1E") else Color.WHITE)
        }

        private fun populateAllPrayersView(
            views: RemoteViews,
            schedule: PrayerSchedule,
            cityName: String,
            isLight: Boolean
        ) {
            // Set Prayer Times
            views.setTextViewText(R.id.time_all_fajr, timeFormat.format(schedule.fajr))
            views.setTextViewText(R.id.time_all_sunrise, timeFormat.format(schedule.sunrise))
            views.setTextViewText(R.id.time_all_dhuhr, timeFormat.format(schedule.dhuhr))
            views.setTextViewText(R.id.time_all_asr, timeFormat.format(schedule.asr))
            views.setTextViewText(R.id.time_all_maghrib, timeFormat.format(schedule.maghrib))
            views.setTextViewText(R.id.time_all_isha, timeFormat.format(schedule.isha))

            // Set Arabic Names
            views.setTextViewText(R.id.arabic_all_fajr, "الفجر")
            views.setTextViewText(R.id.arabic_all_sunrise, "الشروق")
            views.setTextViewText(R.id.arabic_all_dhuhr, "الظهر")
            views.setTextViewText(R.id.arabic_all_asr, "العصر")
            views.setTextViewText(R.id.arabic_all_maghrib, "المغرب")
            views.setTextViewText(R.id.arabic_all_isha, "العشاء")

            // Active and Next prayer keys
            val activeKey = schedule.currentPrayer.lowercase(Locale.US)
            val nextKey = schedule.nextPrayer.lowercase(Locale.US)

            updateRowHighlight(views, "fajr", activeKey, nextKey, R.id.bg_all_fajr, R.id.dot_all_fajr, R.id.name_all_fajr, R.id.arabic_all_fajr, R.id.time_all_fajr, isLight)
            updateRowHighlight(views, "sunrise", activeKey, nextKey, R.id.bg_all_sunrise, R.id.dot_all_sunrise, R.id.name_all_sunrise, R.id.arabic_all_sunrise, R.id.time_all_sunrise, isLight)
            updateRowHighlight(views, "dhuhr", activeKey, nextKey, R.id.bg_all_dhuhr, R.id.dot_all_dhuhr, R.id.name_all_dhuhr, R.id.arabic_all_dhuhr, R.id.time_all_dhuhr, isLight)
            updateRowHighlight(views, "asr", activeKey, nextKey, R.id.bg_all_asr, R.id.dot_all_asr, R.id.name_all_asr, R.id.arabic_all_asr, R.id.time_all_asr, isLight)
            updateRowHighlight(views, "maghrib", activeKey, nextKey, R.id.bg_all_maghrib, R.id.dot_all_maghrib, R.id.name_all_maghrib, R.id.arabic_all_maghrib, R.id.time_all_maghrib, isLight)
            updateRowHighlight(views, "isha", activeKey, nextKey, R.id.bg_all_isha, R.id.dot_all_isha, R.id.name_all_isha, R.id.arabic_all_isha, R.id.time_all_isha, isLight)

            // Header: Next Prayer Countdown Pill on Left
            val nextPrayerCapital = schedule.nextPrayer.replaceFirstChar { it.uppercase() }
            val countdownText = AstronomicalCalculator.formatInRemaining(schedule.timeRemainingMillis)
            views.setTextViewText(R.id.widget_all_header_countdown, "Next: $nextPrayerCapital $countdownText")
            views.setTextColor(R.id.widget_all_header_countdown, if (isLight) Color.parseColor("#9A580A") else Color.parseColor("#FFB340"))

            // Footer: Date on Left, Clean City on Right
            val todayHeaderStr = SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(Date())
            val hijriFormatted = "• ${schedule.hijriDateString}"
            views.setTextViewText(R.id.widget_all_footer_date, "$todayHeaderStr · $hijriFormatted")
            val headerColor = if (isLight) Color.parseColor("#6E6E73") else Color.parseColor("#8E8E93")
            views.setTextColor(R.id.widget_all_footer_date, headerColor)

            val cleanCity = formatCityLocation(cityName)
            views.setTextViewText(R.id.widget_all_footer_city, cleanCity)
        }

        private fun formatCityLocation(raw: String): String {
            val parts = raw.split(",").map { it.trim() }.filter { it.isNotEmpty() }
            val distinct = linkedSetOf<String>()
            for (p in parts) {
                distinct.add(p)
            }
            return distinct.joinToString(", ")
        }

        private fun updateRowHighlight(
            views: RemoteViews,
            rowKey: String,
            activeKey: String,
            nextKey: String,
            bgActiveId: Int,
            dotId: Int,
            nameId: Int,
            arabicId: Int,
            timeId: Int,
            isLight: Boolean
        ) {
            val isActive = (rowKey == activeKey)
            val isNext = (rowKey == nextKey)

            views.setViewVisibility(bgActiveId, if (isActive) View.VISIBLE else View.GONE)

            val accentColor = getPrayerAccentColor(rowKey, isLight)
            if (isActive) {
                views.setViewVisibility(dotId, View.VISIBLE)
                views.setTextViewText(dotId, "●")
                views.setTextColor(dotId, accentColor)

                val activeTextColor = if (isLight) Color.parseColor("#1C1C1E") else Color.WHITE
                views.setTextColor(nameId, activeTextColor)
                views.setTextColor(arabicId, if (isLight) Color.parseColor("#3A3A3C") else Color.parseColor("#D1D1D6"))
                views.setTextColor(timeId, activeTextColor)
            } else if (isNext) {
                views.setViewVisibility(dotId, View.VISIBLE)
                views.setTextViewText(dotId, "○")
                views.setTextColor(dotId, accentColor)

                val inactiveColor = if (isLight) Color.parseColor("#6E6E73") else Color.parseColor("#8E8E93")
                views.setTextColor(nameId, inactiveColor)
                views.setTextColor(arabicId, if (isLight) Color.parseColor("#8E8E93") else Color.parseColor("#6E6E73"))
                views.setTextColor(timeId, inactiveColor)
            } else {
                views.setViewVisibility(dotId, View.INVISIBLE)

                val inactiveColor = if (isLight) Color.parseColor("#6E6E73") else Color.parseColor("#8E8E93")
                views.setTextColor(nameId, inactiveColor)
                views.setTextColor(arabicId, if (isLight) Color.parseColor("#8E8E93") else Color.parseColor("#6E6E73"))
                views.setTextColor(timeId, inactiveColor)
            }
        }

        fun getPrayerAccentColor(prayer: String, isLight: Boolean): Int {
            return when (prayer.lowercase(Locale.US)) {
                "fajr" -> Color.parseColor(if (isLight) "#B83A72" else "#E8A0BF")
                "sunrise" -> Color.parseColor(if (isLight) "#B86B14" else "#F2B15A")
                "dhuhr" -> Color.parseColor(if (isLight) "#1569B0" else "#8FD0FF")
                "asr" -> Color.parseColor(if (isLight) "#B86B14" else "#F2B15A")
                "maghrib" -> Color.parseColor(if (isLight) "#C23B1F" else "#FF7A59")
                "isha" -> Color.parseColor(if (isLight) "#4553C7" else "#8E9CFF")
                else -> Color.parseColor(if (isLight) "#1569B0" else "#8FD0FF")
            }
        }

        fun generateProgressBarBitmap(progressPercent: Int, accentColor: Int, isLight: Boolean): Bitmap {
            val w = 320
            val h = 6
            val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            val radius = 3f

            // Track background
            val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (isLight) Color.parseColor("#1A000000") else Color.parseColor("#26FFFFFF")
                style = Paint.Style.FILL
            }
            canvas.drawRoundRect(RectF(0f, 0f, w.toFloat(), h.toFloat()), radius, radius, trackPaint)

            // Progress fill with dynamic prayer accent color
            val fillWidth = (w * (progressPercent.coerceIn(0, 100) / 100f)).coerceAtLeast(0f)
            if (fillWidth > 0f) {
                val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = accentColor
                    style = Paint.Style.FILL
                }
                canvas.drawRoundRect(RectF(0f, 0f, fillWidth, h.toFloat()), radius, radius, fillPaint)
            }

            return bitmap
        }

        private fun getArabicName(prayer: String): String {
            return when (prayer.lowercase(Locale.US)) {
                "fajr" -> "الفجر"
                "sunrise" -> "الشروق"
                "dhuhr" -> "الظهر"
                "asr" -> "العصر"
                "maghrib" -> "المغرب"
                "isha" -> "العشاء"
                else -> "الظهر"
            }
        }

        private fun getPrayerDate(schedule: PrayerSchedule, key: String): Date {
            return when (key.lowercase(Locale.US)) {
                "fajr" -> schedule.fajr
                "sunrise" -> schedule.sunrise
                "dhuhr" -> schedule.dhuhr
                "asr" -> schedule.asr
                "maghrib" -> schedule.maghrib
                "isha" -> schedule.isha
                else -> schedule.dhuhr
            }
        }

        fun updateAllWidgets(context: Context) {
            val appWidgetManager = AppWidgetManager.getInstance(context)

            // Update Dark Widgets
            val darkComponent = ComponentName(context, AzanWidgetProvider::class.java)
            val darkIds = appWidgetManager.getAppWidgetIds(darkComponent)
            for (id in darkIds) {
                updateAppWidget(context, appWidgetManager, id, isLight = false)
            }

            // Update Light Widgets
            val lightComponent = ComponentName(context, AzanWidgetProviderLight::class.java)
            val lightIds = appWidgetManager.getAppWidgetIds(lightComponent)
            for (id in lightIds) {
                updateAppWidget(context, appWidgetManager, id, isLight = true)
            }
        }

        private fun hasAnyWidgets(context: Context): Boolean {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val darkIds = appWidgetManager.getAppWidgetIds(ComponentName(context, AzanWidgetProvider::class.java))
            val lightIds = appWidgetManager.getAppWidgetIds(ComponentName(context, AzanWidgetProviderLight::class.java))
            return darkIds.isNotEmpty() || lightIds.isNotEmpty()
        }

        private fun scheduleWidgetIqamathTick(
            context: Context,
            upcomingIqamath: UpcomingIqamath?,
            schedule: PrayerSchedule
        ) {
            if (!hasAnyWidgets(context)) {
                cancelWidgetTickIfNoWidgets(context)
                return
            }
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val nowMillis = System.currentTimeMillis()
            val nextTriggerMillis = if (upcomingIqamath != null && upcomingIqamath.isInIqamathWindow) {
                val rem = upcomingIqamath.remainingMillis
                if (rem > 60_000L) {
                    val stepMs = ((rem - 1L) % 60_000L) + 1L
                    nowMillis + stepMs.coerceAtLeast(1_000L) + 100L
                } else {
                    upcomingIqamath.iqamathTime.time + 500L
                }
            } else {
                nowMillis + schedule.timeRemainingMillis.coerceAtLeast(1_000L) + 500L
            }

            val tickIntent = Intent(context, AzanWidgetProvider::class.java).apply {
                action = ACTION_WIDGET_IQAMATH_TICK
            }
            val pending = PendingIntent.getBroadcast(
                context,
                WIDGET_TICK_REQUEST_CODE,
                tickIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                    alarmManager.setAndAllowWhileIdle(AlarmManager.RTC, nextTriggerMillis, pending)
                } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                    alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC, nextTriggerMillis, pending)
                } else {
                    alarmManager.setExact(AlarmManager.RTC, nextTriggerMillis, pending)
                }
            } catch (_: SecurityException) {
                alarmManager.set(AlarmManager.RTC, nextTriggerMillis, pending)
            }
        }

        fun cancelWidgetTickIfNoWidgets(context: Context) {
            if (hasAnyWidgets(context)) return
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
            val tickIntent = Intent(context, AzanWidgetProvider::class.java).apply {
                action = ACTION_WIDGET_IQAMATH_TICK
            }
            val existing = PendingIntent.getBroadcast(
                context,
                WIDGET_TICK_REQUEST_CODE,
                tickIntent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            )
            if (existing != null) {
                alarmManager.cancel(existing)
                existing.cancel()
            }
        }
    }
}
