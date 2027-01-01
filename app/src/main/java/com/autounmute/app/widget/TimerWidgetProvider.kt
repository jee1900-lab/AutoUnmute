package com.autounmute.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import com.autounmute.app.MainActivity
import com.autounmute.app.R
import com.autounmute.app.data.AppLanguage
import com.autounmute.app.data.PrefsStore
import com.autounmute.app.util.ScheduleCalculator

/**
 * Home-screen / lock-screen live countdown widget powered by Chronometer countdown
 * so users can glance at remaining silent time without opening the app.
 */
class TimerWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        appWidgetIds.forEach { widgetId ->
            updateSingleWidget(context, appWidgetManager, widgetId)
        }
    }

    companion object {
        fun updateAllWidgets(context: Context) {
            runCatching {
                val manager = AppWidgetManager.getInstance(context)
                val component = ComponentName(context, TimerWidgetProvider::class.java)
                val ids = manager.getAppWidgetIds(component)
                ids.forEach { id ->
                    updateSingleWidget(context, manager, id)
                }
            }
        }

        private fun updateSingleWidget(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetId: Int
        ) {
            val prefs = PrefsStore(context)
            val isUrdu = prefs.language == AppLanguage.URDU
            val activeTimer = prefs.activeTimer
            val now = System.currentTimeMillis()
            val isRunning = activeTimer != null && activeTimer.endTimeMillis > now

            val views = RemoteViews(context.packageName, R.layout.widget_timer)

            val openAppIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            val openAppPi = PendingIntent.getActivity(
                context,
                6001,
                openAppIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, openAppPi)

            if (isRunning && activeTimer != null) {
                val endClock = ScheduleCalculator.formatTimestampClock(activeTimer.endTimeMillis)
                val remainingMs = (activeTimer.endTimeMillis - now).coerceAtLeast(0L)
                val chronometerBase = SystemClock.elapsedRealtime() + remainingMs

                views.setTextViewText(
                    R.id.widget_title,
                    if (isUrdu) "فون سائلنٹ ہے" else "Phone Silenced"
                )
                views.setTextViewText(
                    R.id.widget_subtitle,
                    if (isUrdu) "نارمل ہو گا: $endClock" else "Restores at $endClock"
                )
                views.setViewVisibility(R.id.widget_chronometer, View.VISIBLE)
                views.setViewVisibility(R.id.widget_idle_text, View.GONE)
                views.setChronometerCountDown(R.id.widget_chronometer, true)
                views.setChronometer(R.id.widget_chronometer, chronometerBase, null, true)
            } else {
                views.setTextViewText(
                    R.id.widget_title,
                    if (isUrdu) "آٹو ان میوٹ" else "Auto Unmute"
                )
                views.setTextViewText(
                    R.id.widget_subtitle,
                    if (isUrdu) "ابھی کوئی ٹائمر نہیں چل رہا" else "No active timer"
                )
                views.setViewVisibility(R.id.widget_chronometer, View.GONE)
                views.setViewVisibility(R.id.widget_idle_text, View.VISIBLE)
                views.setTextViewText(
                    R.id.widget_idle_text,
                    if (isUrdu) "نارمل" else "Normal"
                )
            }

            appWidgetManager.updateAppWidget(appWidgetId, views)
        }
    }
}
