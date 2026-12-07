package com.fontaine.furinaalarm.service

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.fontaine.furinaalarm.MainActivity
import com.fontaine.furinaalarm.model.AlarmItem
import com.fontaine.furinaalarm.widget.NextAlarmWidgetProvider
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

object AlarmScheduler {

    fun calculateNextTriggerMillis(alarm: AlarmItem, now: LocalDateTime = LocalDateTime.now()): Long {
        var millis = computeNext(alarm, now)
        val skip = alarm.skipDate
        if (skip != null) {
            val zone = ZoneId.systemDefault()
            val triggerAt = Instant.ofEpochMilli(millis).atZone(zone)
            if (triggerAt.toLocalDate().toString() == skip) {
                millis = computeNext(alarm, triggerAt.toLocalDateTime())
            }
        }
        return millis
    }

    private fun computeNext(alarm: AlarmItem, now: LocalDateTime): Long {
        val fixedDate = alarm.dateOverride?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
        if (fixedDate != null) {
            val at = fixedDate.atTime(alarm.hour, alarm.minute)
            if (at.isAfter(now)) {
                return at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            }
        }
        var candidate = now
            .withHour(alarm.hour)
            .withMinute(alarm.minute)
            .withSecond(0)
            .withNano(0)

        if (alarm.repeatDays.isEmpty()) {
            if (!candidate.isAfter(now)) {
                candidate = candidate.plusDays(1)
            }
            return candidate.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        }

        // Find earliest matching ISO-8601 day of week (1=Mon .. 7=Sun)
        for (offset in 0..7) {
            val checkDate = candidate.plusDays(offset.toLong())
            val isoDay = checkDate.dayOfWeek.value
            if (alarm.repeatDays.contains(isoDay) && checkDate.isAfter(now)) {
                return checkDate.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            }
        }

        return candidate.plusDays(1).atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
    }

    fun formatTimeUntil(triggerMillis: Long): String {
        val diffMillis = triggerMillis - System.currentTimeMillis()
        if (diffMillis <= 0L) return "Segera berbunyi"
        val duration = Duration.ofMillis(diffMillis)
        val days = duration.toDays()
        val hours = duration.toHours() % 24
        val minutes = duration.toMinutes() % 60
        return buildString {
            append("Dalam ")
            if (days > 0) append("${days}h ")
            if (hours > 0) append("${hours}j ")
            append("${minutes}m")
        }
    }

    /** Dipanggil setelah jadwal berubah: segarkan widget dan hitung ulang pengingat tidur. */
    fun onScheduleChanged(context: Context) {
        runCatching { NextAlarmWidgetProvider.refresh(context) }
        runCatching { SleepReminder.reschedule(context) }
    }

    fun scheduleAlarm(context: Context, alarm: AlarmItem) {
        if (!alarm.isEnabled) {
            cancelAlarm(context, alarm)
            return
        }
        val triggerAtMillis = calculateNextTriggerMillis(alarm)
        scheduleExactAt(context, alarm.id, triggerAtMillis, isSnooze = false)
        onScheduleChanged(context)
    }

    fun scheduleSnooze(context: Context, alarm: AlarmItem) {
        val triggerAtMillis = System.currentTimeMillis() + (alarm.snoozeMinutes * 60_000L)
        scheduleExactAt(context, alarm.id, triggerAtMillis, isSnooze = true)
    }

    private fun scheduleExactAt(
        context: Context,
        alarmId: String,
        triggerAtMillis: Long,
        isSnooze: Boolean
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

        val receiverIntent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_TRIGGER_ALARM
            putExtra(AlarmReceiver.EXTRA_ALARM_ID, alarmId)
            putExtra(AlarmReceiver.EXTRA_IS_SNOOZE, isSnooze)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            alarmId.hashCode(),
            receiverIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val showIntent = Intent(context, MainActivity::class.java)
        val showPendingIntent = PendingIntent.getActivity(
            context,
            0,
            showIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            } else {
                val clockInfo = AlarmManager.AlarmClockInfo(triggerAtMillis, showPendingIntent)
                alarmManager.setAlarmClock(clockInfo, pendingIntent)
            }
        } catch (e: SecurityException) {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }
    }

    fun cancelAlarm(context: Context, alarm: AlarmItem) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val receiverIntent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_TRIGGER_ALARM
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            alarm.id.hashCode(),
            receiverIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
        onScheduleChanged(context)
    }

    fun rescheduleAll(context: Context, alarms: List<AlarmItem>) {
        alarms.forEach { alarm ->
            if (alarm.isEnabled) {
                scheduleAlarm(context, alarm)
            } else {
                cancelAlarm(context, alarm)
            }
        }
    }
}
