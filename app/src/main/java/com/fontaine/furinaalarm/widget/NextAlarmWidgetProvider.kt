package com.fontaine.furinaalarm.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import com.fontaine.furinaalarm.MainActivity
import com.fontaine.furinaalarm.R
import com.fontaine.furinaalarm.data.AlarmRepository
import com.fontaine.furinaalarm.service.AlarmScheduler
import java.time.LocalDateTime

/** Widget layar utama: alarm berikutnya dengan hitung mundur. */
class NextAlarmWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        val views = buildViews(context)
        appWidgetIds.forEach { appWidgetManager.updateAppWidget(it, views) }
    }

    companion object {
        fun refresh(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, NextAlarmWidgetProvider::class.java))
            if (ids.isEmpty()) return
            val views = buildViews(context)
            ids.forEach { manager.updateAppWidget(it, views) }
        }

        private fun buildViews(context: Context): RemoteViews {
            val views = RemoteViews(context.packageName, R.layout.widget_next_alarm)

            val now = LocalDateTime.now()
            val next = AlarmRepository(context).loadAlarms()
                .filter { it.isEnabled }
                .map { it to AlarmScheduler.calculateNextTriggerMillis(it, now) }
                .minByOrNull { it.second }

            if (next != null) {
                val (alarm, triggerMillis) = next
                val remaining = (triggerMillis - System.currentTimeMillis()).coerceAtLeast(0L)
                views.setTextViewText(R.id.widget_time, alarm.formattedTime())
                views.setTextViewText(R.id.widget_name, alarm.label)
                views.setViewVisibility(R.id.widget_countdown, View.VISIBLE)
                views.setChronometerCountDown(R.id.widget_countdown, true)
                views.setChronometer(
                    R.id.widget_countdown,
                    SystemClock.elapsedRealtime() + remaining,
                    null,
                    true
                )
            } else {
                views.setTextViewText(R.id.widget_time, "--:--")
                views.setTextViewText(R.id.widget_name, "Tidak ada alarm aktif")
                views.setViewVisibility(R.id.widget_countdown, View.GONE)
            }

            val openApp = PendingIntent.getActivity(
                context,
                0,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.widget_root, openApp)
            return views
        }
    }
}
