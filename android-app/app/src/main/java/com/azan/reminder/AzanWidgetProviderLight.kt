package com.azan.reminder

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent

class AzanWidgetProviderLight : AppWidgetProvider() {

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == AzanWidgetProvider.ACTION_SET_WIDGET_MODE) {
            val appWidgetId = intent.getIntExtra(AzanWidgetProvider.EXTRA_WIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            val mode = intent.getStringExtra(AzanWidgetProvider.EXTRA_MODE) ?: "now"
            if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
                val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                prefs.edit().putString("widget_mode_$appWidgetId", mode).apply()

                val appWidgetManager = AppWidgetManager.getInstance(context)
                AzanWidgetProvider.updateAppWidget(context, appWidgetManager, appWidgetId, isLight = true)
            }
        }
    }

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        for (appWidgetId in appWidgetIds) {
            AzanWidgetProvider.updateAppWidget(context, appWidgetManager, appWidgetId, isLight = true)
        }
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        AzanWidgetProvider.cancelWidgetTickIfNoWidgets(context)
    }

    companion object {
        private const val PREFS_NAME = "azan_widget_prefs"

        fun updateAllWidgets(context: Context) {
            val appWidgetManager = AppWidgetManager.getInstance(context)
            val thisWidget = ComponentName(context, AzanWidgetProviderLight::class.java)
            val allWidgetIds = appWidgetManager.getAppWidgetIds(thisWidget)
            for (id in allWidgetIds) {
                AzanWidgetProvider.updateAppWidget(context, appWidgetManager, id, isLight = true)
            }
        }
    }
}
