package com.azan.reminder

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.view.View
import android.widget.RemoteViews
import com.azan.reminder.core.AstronomicalCalculator
import com.azan.reminder.core.PrayerPreferences
import com.azan.reminder.core.PrayerSchedule
import com.azan.reminder.ui.views.PrayerSceneBitmapGenerator
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class AzanWidgetProvider : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_SET_WIDGET_MODE) {
            val appWidgetId = intent.getIntExtra(EXTRA_WIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            val mode = intent.getStringExtra(EXTRA_MODE) ?: "now"
            if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                prefs.edit().putString("widget_mode_$appWidgetId", mode).apply()

                val appWidgetManager = AppWidgetManager.getInstance(context)
                updateAppWidget(context, appWidgetManager, appWidgetId)
            }
        }
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }
    }

    companion object {
        const val ACTION_SET_WIDGET_MODE = "com.azan.reminder.ACTION_SET_WIDGET_MODE"
        const val EXTRA_WIDGET_ID = "extra_widget_id"
        const val EXTRA_MODE = "extra_mode"
        private const val PREFS_NAME = "azan_widget_prefs"

        private val timeFormat = SimpleDateFormat("h:mm a", Locale.US)
        private val dateFormat = SimpleDateFormat("MMMM d, yyyy", Locale.US)

        fun updateAppWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
            val prayerPrefs = PrayerPreferences(context)
            val city = prayerPrefs.getCityLocation()

            val schedule = AstronomicalCalculator.calculate(
                coordinates = city.coordinates,
                date = Date(),
                authority = prayerPrefs.authority,
                madhab = prayerPrefs.madhab,
                adjustmentsMinutes = prayerPrefs.getAllAdjustments(),
                highLatitudeRule = prayerPrefs.highLatitudeRule
            )

            val widgetPrefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val mode = widgetPrefs.getString("widget_mode_$appWidgetId", "now") ?: "now"
            val isAllPrayers = (mode == "all")

            val views = RemoteViews(context.packageName, R.layout.widget_azan)

            // 1. Toggle visibility between [Now View] and [All Prayers View]
            views.setViewVisibility(R.id.widget_layout_now, if (isAllPrayers) View.GONE else View.VISIBLE)
            views.setViewVisibility(R.id.widget_layout_all, if (isAllPrayers) View.VISIBLE else View.GONE)

            // 2. Populate NOW VIEW
            populateNowView(context, views, schedule, city.name)

            // 3. Populate ALL PRAYERS VIEW
            populateAllPrayersView(views, schedule, city.name)

            // 4. Attach Tab Switch Click Listeners
            // Clicking "All Prayers" while in Now mode
            val showAllIntent = Intent(context, AzanWidgetProvider::class.java).apply {
                action = ACTION_SET_WIDGET_MODE
                putExtra(EXTRA_WIDGET_ID, appWidgetId)
                putExtra(EXTRA_MODE, "all")
            }
            val showAllPending = PendingIntent.getBroadcast(
                context, appWidgetId * 10 + 1, showAllIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.btn_now_tab_all, showAllPending)

            // Clicking "Now" while in All Prayers mode
            val showNowIntent = Intent(context, AzanWidgetProvider::class.java).apply {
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
            views.setOnClickPendingIntent(R.id.widget_scene_image, openAppPending)
            views.setOnClickPendingIntent(R.id.widget_prayer_arabic, openAppPending)

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }

        private fun populateNowView(context: Context, views: RemoteViews, schedule: PrayerSchedule, cityName: String) {
            val prayerKey = schedule.currentPrayer.lowercase(Locale.US)

            // Render crisp vector-drawn scene bitmap
            val sceneBitmap = PrayerSceneBitmapGenerator.generateSceneBitmap(context, prayerKey, 120)
            views.setImageViewBitmap(R.id.widget_scene_image, sceneBitmap)

            // Prayer Accent Color & Names
            val (accentColor, prayerEnglish) = getPrayerAccentAndTitle(prayerKey)
            views.setTextViewText(R.id.widget_prayer_english, prayerEnglish)
            views.setTextColor(R.id.widget_prayer_english, accentColor)

            views.setTextViewText(R.id.widget_prayer_arabic, getArabicName(prayerKey))

            // Current Prayer info & countdown
            views.setViewVisibility(R.id.widget_next_arabic, View.GONE)
            val currentDate = getPrayerDate(schedule, schedule.currentPrayer)
            views.setTextViewText(R.id.widget_next_time, timeFormat.format(currentDate))
            val hoursRemaining = schedule.timeRemainingMillis / (3600 * 1000L)
            val minsRemaining = (schedule.timeRemainingMillis % (3600 * 1000L)) / (60 * 1000L)
            val countdownText = if (hoursRemaining > 0) "${hoursRemaining}h ${minsRemaining}m left" else "${minsRemaining}m left"
            views.setTextViewText(R.id.widget_countdown, countdownText)

            // Progress bar
            views.setProgressBar(R.id.widget_progress, 100, schedule.progressPercent, false)

            // Footer
            views.setTextViewText(R.id.widget_footer, "${schedule.hijriDateString} · $cityName")
        }

        private fun populateAllPrayersView(views: RemoteViews, schedule: PrayerSchedule, cityName: String) {
            // Set Prayer Times
            views.setTextViewText(R.id.time_all_fajr, timeFormat.format(schedule.fajr))
            views.setTextViewText(R.id.time_all_sunrise, timeFormat.format(schedule.sunrise))
            views.setTextViewText(R.id.time_all_dhuhr, timeFormat.format(schedule.dhuhr))
            views.setTextViewText(R.id.time_all_asr, timeFormat.format(schedule.asr))
            views.setTextViewText(R.id.time_all_maghrib, timeFormat.format(schedule.maghrib))
            views.setTextViewText(R.id.time_all_isha, timeFormat.format(schedule.isha))

            // Highlight Active Prayer Row
            val activeKey = schedule.currentPrayer.lowercase(Locale.US)

            updateRowHighlight(views, "fajr", activeKey, R.id.row_all_fajr, R.id.dot_all_fajr, R.id.name_all_fajr, R.id.time_all_fajr)
            updateRowHighlight(views, "sunrise", activeKey, R.id.row_all_sunrise, R.id.dot_all_sunrise, R.id.name_all_sunrise, R.id.time_all_sunrise)
            updateRowHighlight(views, "dhuhr", activeKey, R.id.row_all_dhuhr, R.id.dot_all_dhuhr, R.id.name_all_dhuhr, R.id.time_all_dhuhr)
            updateRowHighlight(views, "asr", activeKey, R.id.row_all_asr, R.id.dot_all_asr, R.id.name_all_asr, R.id.time_all_asr)
            updateRowHighlight(views, "maghrib", activeKey, R.id.row_all_maghrib, R.id.dot_all_maghrib, R.id.name_all_maghrib, R.id.time_all_maghrib)
            updateRowHighlight(views, "isha", activeKey, R.id.row_all_isha, R.id.dot_all_isha, R.id.name_all_isha, R.id.time_all_isha)

            // Footer
            val todayStr = dateFormat.format(Date())
            views.setTextViewText(R.id.widget_all_footer_date, "$todayStr · ${schedule.hijriDateString}")
            views.setTextViewText(R.id.widget_all_footer_city, cityName)
        }

        private fun updateRowHighlight(
            views: RemoteViews,
            rowKey: String,
            activeKey: String,
            rowLayoutId: Int,
            dotId: Int,
            nameId: Int,
            timeId: Int
        ) {
            val isActive = (rowKey == activeKey)
            if (isActive) {
                views.setInt(rowLayoutId, "setBackgroundResource", R.drawable.bg_widget_row_active)
                views.setViewVisibility(dotId, View.VISIBLE)
                views.setTextColor(nameId, Color.WHITE)
                views.setTextColor(timeId, Color.WHITE)
            } else {
                views.setInt(rowLayoutId, "setBackgroundResource", 0)
                views.setViewVisibility(dotId, View.GONE)
                views.setTextColor(nameId, Color.parseColor("#8E8E93"))
                views.setTextColor(timeId, Color.parseColor("#8E8E93"))
            }
        }

        private fun getPrayerAccentAndTitle(prayer: String): Pair<Int, String> {
            return when (prayer.lowercase(Locale.US)) {
                "fajr" -> Pair(Color.parseColor("#FF8FA3"), "FAJR")
                "asr" -> Pair(Color.parseColor("#FFA726"), "ASR")
                "maghrib" -> Pair(Color.parseColor("#FF6F61"), "MAGHRIB")
                "isha" -> Pair(Color.parseColor("#9BB5FF"), "ISHA")
                else -> Pair(Color.parseColor("#8FD0FF"), "DHUHR")
            }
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
            val thisWidget = ComponentName(context, AzanWidgetProvider::class.java)
            val allWidgetIds = appWidgetManager.getAppWidgetIds(thisWidget)
            for (id in allWidgetIds) {
                updateAppWidget(context, appWidgetManager, id)
            }
        }
    }
}