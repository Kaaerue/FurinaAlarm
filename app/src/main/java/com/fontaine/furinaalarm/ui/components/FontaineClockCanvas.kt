package com.fontaine.furinaalarm.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fontaine.furinaalarm.ui.theme.LocalFontaineAccents
import java.time.LocalDateTime
import kotlin.math.cos
import kotlin.math.sin

/**
 * Jam analog bergaya Fontaine: bingkai emas tipis, angka Romawi,
 * jarum ramping. Waktu diberikan dari luar supaya satu "ticker" bisa dipakai bersama.
 */
@Composable
fun FontaineClock(
    now: LocalDateTime,
    modifier: Modifier = Modifier,
    dialSize: Dp = 140.dp
) {
    val accents = LocalFontaineAccents.current
    val ink = MaterialTheme.colorScheme.onSurface
    val hydro = MaterialTheme.colorScheme.primary
    val gold = accents.gold
    val line = accents.cardBorder
    val measurer = rememberTextMeasurer()
    val numerals = remember {
        listOf("XII", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X", "XI")
    }
    val numeralStyle = TextStyle(
        color = ink,
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Medium,
        fontSize = (dialSize.value * 0.075f).sp
    )

    Canvas(modifier = modifier.size(dialSize)) {
        val center = Offset(this.size.width / 2f, this.size.height / 2f)
        val radius = this.size.minDimension / 2f - 3.dp.toPx()

        // Bingkai luar: garis emas + garis tipis di dalamnya
        drawCircle(color = gold, radius = radius, center = center, style = Stroke(width = 1.5.dp.toPx()))
        drawCircle(color = line, radius = radius - 4.dp.toPx(), center = center, style = Stroke(width = 1.dp.toPx()))

        // Penanda menit dan jam
        for (i in 0 until 60) {
            val a = Math.toRadians((i * 6 - 90).toDouble())
            val isHour = i % 5 == 0
            val outer = radius - 6.dp.toPx()
            val inner = if (isHour) outer - 6.dp.toPx() else outer - 2.5.dp.toPx()
            drawLine(
                color = if (isHour) gold else ink.copy(alpha = 0.30f),
                start = Offset(center.x + (inner * cos(a)).toFloat(), center.y + (inner * sin(a)).toFloat()),
                end = Offset(center.x + (outer * cos(a)).toFloat(), center.y + (outer * sin(a)).toFloat()),
                strokeWidth = if (isHour) 1.6.dp.toPx() else 0.8.dp.toPx()
            )
        }

        // Angka Romawi
        val numeralRadius = radius * 0.64f
        for (i in 0 until 12) {
            val a = Math.toRadians((i * 30 - 90).toDouble())
            val layout = measurer.measure(text = numerals[i], style = numeralStyle)
            val px = center.x + (numeralRadius * cos(a)).toFloat()
            val py = center.y + (numeralRadius * sin(a)).toFloat()
            drawText(
                textMeasurer = measurer,
                text = numerals[i],
                topLeft = Offset(px - layout.size.width / 2f, py - layout.size.height / 2f),
                style = numeralStyle
            )
        }

        // Jarum
        val seconds = now.second.toFloat()
        val minutes = now.minute + seconds / 60f
        val hours = (now.hour % 12) + minutes / 60f

        val hourAngle = Math.toRadians((hours * 30f - 90f).toDouble())
        val minuteAngle = Math.toRadians((minutes * 6f - 90f).toDouble())
        val secondAngle = Math.toRadians((seconds * 6f - 90f).toDouble())

        drawLine(
            color = ink,
            start = center,
            end = Offset(
                center.x + (radius * 0.40f * cos(hourAngle)).toFloat(),
                center.y + (radius * 0.40f * sin(hourAngle)).toFloat()
            ),
            strokeWidth = 3.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = hydro,
            start = center,
            end = Offset(
                center.x + (radius * 0.58f * cos(minuteAngle)).toFloat(),
                center.y + (radius * 0.58f * sin(minuteAngle)).toFloat()
            ),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawLine(
            color = gold,
            start = Offset(
                center.x - (radius * 0.12f * cos(secondAngle)).toFloat(),
                center.y - (radius * 0.12f * sin(secondAngle)).toFloat()
            ),
            end = Offset(
                center.x + (radius * 0.72f * cos(secondAngle)).toFloat(),
                center.y + (radius * 0.72f * sin(secondAngle)).toFloat()
            ),
            strokeWidth = 1.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawCircle(color = gold, radius = 3.5.dp.toPx(), center = center)
        drawCircle(color = hydro, radius = 1.6.dp.toPx(), center = center)
    }
}
