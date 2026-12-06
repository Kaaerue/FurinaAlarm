package com.fontaine.furinaalarm.service

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.fontaine.furinaalarm.MainActivity
import com.fontaine.furinaalarm.R
import com.fontaine.furinaalarm.data.AlarmRepository
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Pengingat tidur: notifikasi 30 menit sebelum waktu tidur, dihitung mundur
 * dari alarm terdekat dikurangi target jam tidur.
 */
object SleepReminder {
    private const val CHANNEL_ID = "sleep_reminder"
    private const val NOTIFICATION_ID = 4201
    private const val REQUEST_CODE = 4202
    private const val LEAD_MILLIS = 30 * 60_000L
    private const val MIN_AHEAD_MILLIS = 60_000L
    const val EXTRA_WAKE_AT = "wake_at"

    private fun reminderIntent(context: Context, wakeAtMillis: Long): PendingIntent {
        val intent = Intent(context, SleepReminderReceiver::class.java)
            .putExtra(EXTRA_WAKE_AT, wakeAtMillis)
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    /** Hitung ulang dan jadwalkan pengingat berikutnya (atau batalkan bila dimatikan). */
    fun reschedule(context: Context) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.cancel(reminderIntent(context, 0L))

        val repo = AlarmRepository(context)
        if (!repo.loadSleepReminder()) return

        val sleepMillis = repo.loadSleepHours() * 3_600_000L
        val now = System.currentTimeMillis()
        var bestRemindAt = 0L
        var bestWakeAt = 0L

        repo.loadAlarms().filter { it.isEnabled }.forEach { alarm ->
            var wakeAt = AlarmScheduler.calculateNextTriggerMillis(alarm)
            var remindAt = wakeAt - sleepMillis - LEAD_MILLIS
            if (remindAt <= now + MIN_AHEAD_MILLIS && alarm.repeatDays.isNotEmpty()) {
                val afterWake = LocalDateTime.ofInstant(Instant.ofEpochMilli(wakeAt), ZoneId.systemDefault())
                wakeAt = AlarmScheduler.calculateNextTriggerMillis(alarm, afterWake)
                remindAt = wakeAt - sleepMillis - LEAD_MILLIS
            }
            if (remindAt > now + MIN_AHEAD_MILLIS && (bestRemindAt == 0L || remindAt < bestRemindAt)) {
                bestRemindAt = remindAt
                bestWakeAt = wakeAt
            }
        }

        if (bestRemindAt == 0L) return
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            bestRemindAt,
            reminderIntent(context, bestWakeAt)
        )
    }

    fun notifyNow(context: Context, wakeAtMillis: Long) {
        val repo = AlarmRepository(context)
        val manager = context.getSystemService(NotificationManager::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "Pengingat tidur", NotificationManager.IMPORTANCE_DEFAULT)
                    .apply { description = "Pengingat untuk tidur tepat waktu" }
            )
        }

        val wakeText = if (wakeAtMillis > 0L) {
            Instant.ofEpochMilli(wakeAtMillis)
                .atZone(ZoneId.systemDefault())
                .format(DateTimeFormatter.ofPattern("HH:mm", Locale.US))
        } else {
            null
        }
        val text = if (wakeText != null) {
            "Alarm berbunyi pukul $wakeText. Tidur 30 menit lagi supaya dapat ${repo.loadSleepHours()} jam."
        } else {
            "Tidur 30 menit lagi supaya dapat ${repo.loadSleepHours()} jam."
        }

        val openApp = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notif_drop)
            .setContentTitle("Waktunya bersiap tidur")
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setAutoCancel(true)
            .setContentIntent(openApp)
            .build()
        manager.notify(NOTIFICATION_ID, notification)
    }
}

class SleepReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val repo = AlarmRepository(context)
        if (repo.loadSleepReminder()) {
            SleepReminder.notifyNow(context, intent.getLongExtra(SleepReminder.EXTRA_WAKE_AT, 0L))
        }
        SleepReminder.reschedule(context)
    }
}
