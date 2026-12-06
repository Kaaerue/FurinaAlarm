package com.fontaine.furinaalarm.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fontaine.furinaalarm.model.AlarmItem
import com.fontaine.furinaalarm.service.AlarmScheduler
import com.fontaine.furinaalarm.ui.theme.LocalFontaineAccents
import kotlinx.coroutines.delay
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun FontaineClockHero(
    nextAlarmPair: Pair<AlarmItem, Long>?,
    modifier: Modifier = Modifier
) {
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = LocalDateTime.now()
            delay(250L)
        }
    }

    val accents = LocalFontaineAccents.current
    val primaryColor = MaterialTheme.colorScheme.primary
    val secondaryColor = MaterialTheme.colorScheme.secondary
    val surfaceColor = MaterialTheme.colorScheme.surface
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface

    val infiniteTransition = rememberInfiniteTransition(label = "hydro_ripple")
    val ripplePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ripple_phase"
    )

    val dateFormatter = remember {
        DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy", Locale("id", "ID"))
    }
    val timeFormatter = remember {
        DateTimeFormatter.ofPattern("HH:mm:ss")
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(28.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.85f),
                        surfaceColor
                    )
                )
            )
            .border(1.dp, accents.cardBorder.copy(alpha = 0.75f), RoundedCornerShape(28.dp))
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Ornate Fontaine Analog Dial
        Box(
            modifier = Modifier.size(188.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(188.dp)) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val radius = size.minDimension / 2f - 8.dp.toPx()

                // Expanding Hydro Aura Ripple
                val rippleRadius = radius * (0.65f + 0.35f * ripplePhase)
                drawCircle(
                    color = primaryColor.copy(alpha = (1f - ripplePhase) * 0.25f),
                    radius = rippleRadius,
                    center = center,
                    style = Stroke(width = 2.dp.toPx())
                )

                // Outer Regency Gold & Hydro Bezel
                drawCircle(
                    brush = Brush.sweepGradient(
                        listOf(accents.gold, primaryColor, secondaryColor, accents.gold)
                    ),
                    radius = radius,
                    center = center,
                    style = Stroke(width = 2.5.dp.toPx())
                )

                // Inner Astrolabe Ring
                drawCircle(
                    color = primaryColor.copy(alpha = 0.22f),
                    radius = radius * 0.76f,
                    center = center,
                    style = Stroke(width = 1.dp.toPx())
                )

                // 60 Minute Ticks & 12 Gold Opera Markers
                for (i in 0 until 60) {
                    val angleRad = Math.toRadians((i * 6 - 90).toDouble())
                    val isHour = i % 5 == 0
                    val innerR = if (isHour) radius * 0.83f else radius * 0.91f
                    val outerR = radius * 0.95f
                    val start = Offset(
                        x = center.x + (innerR * cos(angleRad)).toFloat(),
                        y = center.y + (innerR * sin(angleRad)).toFloat()
                    )
                    val end = Offset(
                        x = center.x + (outerR * cos(angleRad)).toFloat(),
                        y = center.y + (outerR * sin(angleRad)).toFloat()
                    )
                    drawLine(
                        color = if (isHour) accents.gold else onSurfaceColor.copy(alpha = 0.28f),
                        start = start,
                        end = end,
                        strokeWidth = if (isHour) 2.5.dp.toPx() else 1.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                }

                // Decorative Hydro Droplet Crest at 12 o'clock
                val crestPath = Path().apply {
                    moveTo(center.x, center.y - radius * 0.72f)
                    lineTo(center.x + 5.dp.toPx(), center.y - radius * 0.60f)
                    lineTo(center.x, center.y - radius * 0.52f)
                    lineTo(center.x - 5.dp.toPx(), center.y - radius * 0.60f)
                    close()
                }
                drawPath(crestPath, color = primaryColor.copy(alpha = 0.75f))

                // Clock Hands
                val seconds = now.second + now.nano / 1_000_000_000f
                val minutes = now.minute + seconds / 60f
                val hours = (now.hour % 12) + minutes / 60f

                val hourAngle = Math.toRadians((hours * 30f - 90f).toDouble())
                val minuteAngle = Math.toRadians((minutes * 6f - 90f).toDouble())
                val secondAngle = Math.toRadians((seconds * 6f - 90f).toDouble())

                // Hour Hand
                drawLine(
                    color = onSurfaceColor,
                    start = center,
                    end = Offset(
                        x = center.x + (radius * 0.50f * cos(hourAngle)).toFloat(),
                        y = center.y + (radius * 0.50f * sin(hourAngle)).toFloat()
                    ),
                    strokeWidth = 4.dp.toPx(),
                    cap = StrokeCap.Round
                )

                // Minute Hand
                drawLine(
                    color = primaryColor,
                    start = center,
                    end = Offset(
                        x = center.x + (radius * 0.72f * cos(minuteAngle)).toFloat(),
                        y = center.y + (radius * 0.72f * sin(minuteAngle)).toFloat()
                    ),
                    strokeWidth = 2.8.dp.toPx(),
                    cap = StrokeCap.Round
                )

                // Second Hand (Opera Gold)
                drawLine(
                    color = accents.gold,
                    start = Offset(
                        x = center.x - (radius * 0.16f * cos(secondAngle)).toFloat(),
                        y = center.y - (radius * 0.16f * sin(secondAngle)).toFloat()
                    ),
                    end = Offset(
                        x = center.x + (radius * 0.80f * cos(secondAngle)).toFloat(),
                        y = center.y + (radius * 0.80f * sin(secondAngle)).toFloat()
                    ),
                    strokeWidth = 1.5.dp.toPx(),
                    cap = StrokeCap.Round
                )

                // Center Hydro Gem
                drawCircle(color = accents.gold, radius = 5.dp.toPx(), center = center)
                drawCircle(color = primaryColor, radius = 2.5.dp.toPx(), center = center)
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = now.format(timeFormatter),
            style = MaterialTheme.typography.displayLarge,
            color = MaterialTheme.colorScheme.onSurface
        )

        Text(
            text = now.format(dateFormatter).replaceFirstChar { it.uppercase() },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(14.dp))

        // Next Alarm Status Pill
        Row(
            modifier = Modifier
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f))
                .border(1.dp, primaryColor.copy(alpha = 0.35f), CircleShape)
                .padding(horizontal = 14.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = if (nextAlarmPair != null) Icons.Rounded.NotificationsActive else Icons.Rounded.WaterDrop,
                contentDescription = null,
                tint = accents.gold,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = if (nextAlarmPair != null) {
                    val (alarm, millis) = nextAlarmPair
                    "${alarm.formattedTime()} • ${AlarmScheduler.formatTimeUntil(millis)}"
                } else {
                    "Tidak ada alarm aktif di jadwal sidang"
                },
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
        }
    }
}
