package com.azan.reminder

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews

class AzanWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            updateAppWidget(context, appWidgetManager, appWidgetId)
        }
    }

    companion object {
        fun updateAppWidget(context: Context, appWidgetManager: AppWidgetManager, appWidgetId: Int) {
            val prefs = context.getSharedPreferences("azan_widget_prefs", Context.MODE_PRIVATE)
            val currentPrayer = prefs.getString("current_prayer", "Dhuhr") ?: "Dhuhr"
            val currentArabic = prefs.getString("current_arabic", "الظهر") ?: "الظهر"
            val currentTime = prefs.getString("current_time", "1:03 PM") ?: "1:03 PM"
            val nextPrayerInfo = prefs.getString("next_prayer_info", "in 5h 6m · Asr 6:09 PM") ?: "in 5h 6m · Asr 6:09 PM"
            val cityName = prefs.getString("city_name", "New York, NY") ?: "New York, NY"
            val qiblaInfo = prefs.getString("qibla_info", "Qibla: 58° NE") ?: "Qibla: 58° NE"

            val views = RemoteViews(context.packageName, R.layout.widget_azan)
            views.setTextViewText(R.id.widget_english_name, currentPrayer.uppercase())
            views.setTextViewText(R.id.widget_arabic_name, currentArabic)
            views.setTextViewText(R.id.widget_time, currentTime)
            views.setTextViewText(R.id.widget_countdown, nextPrayerInfo)
            views.setTextViewText(R.id.widget_city, cityName)
            views.setTextViewText(R.id.widget_qibla, qiblaInfo)

            val intent = Intent(context, MainActivity::class.java)
            val pendingIntent = PendingIntent.getActivity(
                context, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, pendingIntent)

            appWidgetManager.updateAppWidget(appWidgetId, views)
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
