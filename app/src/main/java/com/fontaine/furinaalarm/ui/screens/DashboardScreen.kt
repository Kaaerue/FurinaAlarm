package com.fontaine.furinaalarm.ui.screens

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import com.fontaine.furinaalarm.ui.tr
import com.fontaine.furinaalarm.ui.isEnglish
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fontaine.furinaalarm.model.AlarmItem
import com.fontaine.furinaalarm.model.DayCount
import com.fontaine.furinaalarm.model.DayLog
import com.fontaine.furinaalarm.model.FurinaPresets
import com.fontaine.furinaalarm.model.TimerUiState
import com.fontaine.furinaalarm.model.WakeStats
import com.fontaine.furinaalarm.service.AlarmScheduler
import com.fontaine.furinaalarm.ui.components.FontaineClock
import com.fontaine.furinaalarm.ui.components.FontaineDivider
import com.fontaine.furinaalarm.ui.components.FontainePanel
import com.fontaine.furinaalarm.ui.components.HydroEmblem
import com.fontaine.furinaalarm.ui.components.SectionLabel
import com.fontaine.furinaalarm.ui.theme.LocalFontaineAccents
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun DashboardScreen(
    alarms: List<AlarmItem>,
    stats: WakeStats,
    weekLog: List<DayLog>,
    pomodoroWeek: List<DayCount>,
    timer: TimerUiState,
    modifier: Modifier = Modifier
) {
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = LocalDateTime.now()
            delay(1000L)
        }
    }

    // Alarm aktif paling dekat, dihitung ulang tiap detik agar hitung mundur selalu benar
    val activeAlarms = alarms.filter { it.isEnabled }
    val next: Pair<AlarmItem, Long>? = activeAlarms
        .map { it to AlarmScheduler.calculateNextTriggerMillis(it, now) }
        .minByOrNull { it.second }

    val zone = ZoneId.systemDefault()
    val today = now.toLocalDate()
    val ringingToday = activeAlarms.count { alarm ->
        val trigger = AlarmScheduler.calculateNextTriggerMillis(alarm, now)
        Instant.ofEpochMilli(trigger).atZone(zone).toLocalDate() == today
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        GreetingHeader(now = now)

        NextAlarmPanel(now = now, next = next)

        TodaySummaryPanel(
            activeCount = activeAlarms.size,
            totalCount = alarms.size,
            ringingToday = ringingToday,
            timer = timer
        )

        WeekPanel(stats = stats, weekLog = weekLog)

        PomodoroPanel(week = pomodoroWeek)

        QuotePanel(date = today)

        Spacer(modifier = Modifier.height(96.dp))
    }
}

@Composable
private fun GreetingHeader(now: LocalDateTime) {
    val greeting = when {
        now.hour < 11 -> tr("Ohayō · Selamat pagi", "Good morning")
        now.hour < 15 -> tr("Konnichiwa · Selamat siang", "Good afternoon")
        now.hour < 18 -> tr("Konnichiwa · Selamat sore", "Good evening")
        else -> tr("Konbanwa · Selamat malam", "Good night")
    }
    val english = isEnglish()
    val dateFormatter = remember(english) {
        DateTimeFormatter.ofPattern(
            "EEEE, d MMMM yyyy",
            if (english) Locale.ENGLISH else Locale.forLanguageTag("id-ID")
        )
    }
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = greeting,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground
        )
        Text(
            text = now.format(dateFormatter).replaceFirstChar { it.uppercase() },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun NextAlarmPanel(now: LocalDateTime, next: Pair<AlarmItem, Long>?) {
    val accents = LocalFontaineAccents.current
    FontainePanel(modifier = Modifier.fillMaxWidth()) {
        SectionLabel(tr("Alarm berikutnya · 次のアラーム", "Next alarm"))
        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            FontaineClock(now = now)

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                if (next != null) {
                    val (alarm, triggerMillis) = next
                    Text(
                        text = tr("Berbunyi dalam", "Rings in"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = formatCountdown(triggerMillis - System.currentTimeMillis()),
                        style = MaterialTheme.typography.displayLarge.copy(
                            fontSize = 30.sp,
                            lineHeight = 36.sp
                        ),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = alarm.formattedTime(),
                        style = MaterialTheme.typography.titleLarge,
                        color = accents.gold
                    )
                } else {
                    Text(
                        text = tr("Belum ada alarm aktif", "No active alarms"),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = tr("Nyalakan atau buat alarm di tab Alarm.", "Turn one on or create one in the Alarm tab."),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        if (next != null) {
            Spacer(modifier = Modifier.height(10.dp))
            FontaineDivider()
            Spacer(modifier = Modifier.height(8.dp))
            val alarm = next.first
            Text(
                text = "${alarm.label} · ${alarm.repeatSummary(isEnglish())}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun TodaySummaryPanel(
    activeCount: Int,
    totalCount: Int,
    ringingToday: Int,
    timer: TimerUiState
) {
    val accents = LocalFontaineAccents.current
    val timerValue = if (timer.isRunning) {
        val totalSeconds = timer.remainingMillis / 1000L
        String.format(Locale.US, "%02d:%02d", totalSeconds / 60L, totalSeconds % 60L)
    } else {
        tr("Siap", "Ready")
    }

    FontainePanel(modifier = Modifier.fillMaxWidth()) {
        SectionLabel(tr("Ringkasan hari ini · 今日", "Today"))
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SummaryItem(
                value = "$activeCount/$totalCount",
                caption = tr("Alarm aktif", "Active alarms"),
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(40.dp)
                    .background(accents.cardBorder)
            )
            SummaryItem(
                value = "$ringingToday",
                caption = tr("Berbunyi hari ini", "Ringing today"),
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .height(40.dp)
                    .background(accents.cardBorder)
            )
            SummaryItem(
                value = timerValue,
                caption = tr("Timer", "Timer"),
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun SummaryItem(value: String, caption: String, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = caption,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
private fun WeekPanel(stats: WakeStats, weekLog: List<DayLog>) {
    val accents = LocalFontaineAccents.current
    FontainePanel(modifier = Modifier.fillMaxWidth()) {
        SectionLabel(tr("Seminggu terakhir · 今週", "Last 7 days"))
        Spacer(modifier = Modifier.height(12.dp))

        WeekChart(week = weekLog)

        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            LegendDot(color = MaterialTheme.colorScheme.primary, label = tr("Tepat waktu", "On time"))
            LegendDot(color = accents.gold, label = tr("Pakai snooze", "Used snooze"))
        }

        val onTimeDays = weekLog.count { it.status == 1 }
        val snoozeDays = weekLog.count { it.status == 2 }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = tr("Minggu ini: $onTimeDays hari tepat waktu, $snoozeDays hari pakai snooze.", "This week: $onTimeDays days on time, $snoozeDays days with snooze."),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(modifier = Modifier.height(12.dp))
        FontaineDivider()
        Spacer(modifier = Modifier.height(12.dp))

        Row(modifier = Modifier.fillMaxWidth()) {
            SummaryItem(
                value = "${stats.currentStreak}",
                caption = tr("Streak (hari)", "Streak (days)"),
                modifier = Modifier.weight(1f)
            )
            SummaryItem(
                value = "${stats.bestStreak}",
                caption = tr("Rekor streak", "Best streak"),
                modifier = Modifier.weight(1f)
            )
            SummaryItem(
                value = "${stats.onTimePercentage}%",
                caption = tr("Tepat waktu", "On time"),
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun PomodoroPanel(week: List<DayCount>) {
    val accents = LocalFontaineAccents.current
    val total = week.sumOf { it.count }
    val maxCount = (week.maxOfOrNull { it.count } ?: 0).coerceAtLeast(1)
    val barColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    FontainePanel(modifier = Modifier.fillMaxWidth()) {
        SectionLabel(tr("Sesi fokus · 集中", "Focus sessions"))
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(88.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            week.forEach { day ->
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    Text(
                        text = if (day.count > 0) "${day.count}" else "",
                        style = MaterialTheme.typography.labelMedium,
                        color = accents.gold
                    )
                    Box(
                        modifier = Modifier
                            .width(18.dp)
                            .height((6 + 52 * day.count / maxCount).dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(if (day.count > 0) barColor else trackColor)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = com.fontaine.furinaalarm.ui.dayShort(day.date.dayOfWeek.value).take(1),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = if (total == 0) {
                tr("Belum ada sesi fokus. Nyalakan mode Pomodoro di tab Timer.", "No focus sessions yet. Turn on Pomodoro mode in the Timer tab.")
            } else {
                tr("$total sesi fokus (25 menit) dalam 7 hari terakhir.", "$total focus sessions (25 min) in the last 7 days.")
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun LegendDot(color: androidx.compose.ui.graphics.Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(
            modifier = Modifier
                .width(8.dp)
                .height(8.dp)
                .background(color)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun WeekChart(week: List<DayLog>) {
    val accents = LocalFontaineAccents.current
    val onTimeColor = MaterialTheme.colorScheme.primary
    val snoozeColor = accents.gold
    val idleColor = accents.cardBorder
    val dayNames = remember { mapOf(1 to "Sen", 2 to "Sel", 3 to "Rab", 4 to "Kam", 5 to "Jum", 6 to "Sab", 7 to "Min") }

    Column(modifier = Modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(84.dp)
        ) {
            val count = if (week.isEmpty()) 1 else week.size
            val slot = size.width / count
            val barWidth = slot * 0.40f
            week.forEachIndexed { index, day ->
                val barHeight = when (day.status) {
                    1 -> size.height
                    2 -> size.height * 0.55f
                    else -> 3.dp.toPx()
                }
                val color = when (day.status) {
                    1 -> onTimeColor
                    2 -> snoozeColor
                    else -> idleColor
                }
                drawRoundRect(
                    color = color,
                    topLeft = Offset(slot * index + (slot - barWidth) / 2f, size.height - barHeight),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(5.dp.toPx())
                )
            }
        }
        Row(modifier = Modifier.fillMaxWidth()) {
            week.forEach { day ->
                Text(
                    text = dayNames[day.date.dayOfWeek.value] ?: "",
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun QuotePanel(date: LocalDate) {
    FontainePanel(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            HydroEmblem(emblemSize = 34.dp)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                SectionLabel(tr("Kata Furina hari ini · 今日の言葉", "Furina says today"))
                Text(
                    text = FurinaPresets.quoteOfTheDay(date),
                    style = MaterialTheme.typography.titleLarge,
                    fontStyle = FontStyle.Italic,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

private fun formatCountdown(diffMillis: Long): String {
    val totalSeconds = (diffMillis.coerceAtLeast(0L)) / 1000L
    val hours = totalSeconds / 3600L
    val minutes = (totalSeconds % 3600L) / 60L
    val seconds = totalSeconds % 60L
    return String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
}
