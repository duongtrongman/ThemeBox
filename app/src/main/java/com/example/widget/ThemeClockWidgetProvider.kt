package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R

class ThemeClockWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        for (appWidgetId in appWidgetIds) {
            updateSingleWidget(context, appWidgetManager, appWidgetId)
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_THEME_APPLIED) {
            updateAllWidgets(context)
        }
    }

    companion object {
        const val ACTION_THEME_APPLIED = "com.example.action.THEME_APPLIED"
        const val PREFS_NAME = "themebox_widget_prefs"
        const val KEY_THEME_NAME = "theme_name"
        const val KEY_ACCENT_HEX = "accent_hex"
        const val KEY_SURFACE_HEX = "surface_hex"
        const val KEY_IS_DARK = "is_dark"

        fun updateAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, ThemeClockWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            for (id in ids) {
                updateSingleWidget(context, manager, id)
            }
        }

        private fun updateSingleWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val themeName = prefs.getString(KEY_THEME_NAME, "ThemeBox") ?: "ThemeBox"
            val accentHex = prefs.getString(KEY_ACCENT_HEX, "#818CF8") ?: "#818CF8"
            val surfaceHex = prefs.getString(KEY_SURFACE_HEX, "#14162B") ?: "#14162B"
            val isDark = prefs.getBoolean(KEY_IS_DARK, true)

            val accentColor = runCatching { Color.parseColor(accentHex) }.getOrDefault(Color.CYAN)
            val surfaceColor = runCatching {
                val base = Color.parseColor(surfaceHex)
                Color.argb(220, Color.red(base), Color.green(base), Color.blue(base))
            }.getOrDefault(Color.argb(220, 20, 22, 43))
            val primaryTextColor = if (isDark) Color.WHITE else Color.parseColor("#18181B")
            val secondaryTextColor = if (isDark) Color.parseColor("#CBD5E1") else Color.parseColor("#52525B")

            val launchIntent = Intent(context, MainActivity::class.java)
            val pendingIntent = PendingIntent.getActivity(
                context,
                0,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val views = RemoteViews(context.packageName, R.layout.widget_theme_clock).apply {
                setInt(R.id.widget_root, "setBackgroundColor", surfaceColor)
                setTextViewText(R.id.widget_theme_badge, themeName.uppercase())
                setTextColor(R.id.widget_theme_badge, accentColor)
                setTextColor(R.id.widget_clock, primaryTextColor)
                setTextColor(R.id.widget_date, secondaryTextColor)
                setOnClickPendingIntent(R.id.widget_root, pendingIntent)
            }

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
