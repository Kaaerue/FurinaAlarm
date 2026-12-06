package com.fontaine.furinaalarm.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.fontaine.furinaalarm.ui.theme.LocalFontaineAccents

/**
 * Panel kertas dengan sudut membulat dan garis ganda tipis,
 * terinspirasi bingkai panel di UI Genshin Impact.
 */
@Composable
fun FontainePanel(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    contentPadding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val accents = LocalFontaineAccents.current
    val paper = MaterialTheme.colorScheme.surface
    val line = accents.cardBorder
    val clickModifier = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
    val corner = 14.dp
    val shape = RoundedCornerShape(corner)

    Column(
        modifier = modifier
            .clip(shape)
            .background(paper)
            .drawBehind {
                val stroke = 1.dp.toPx()
                val half = stroke / 2f
                val radius = corner.toPx()
                drawRoundRect(
                    color = line,
                    topLeft = Offset(half, half),
                    size = Size(size.width - stroke, size.height - stroke),
                    cornerRadius = CornerRadius(radius - half),
                    style = Stroke(width = stroke)
                )

                val inset = 4.dp.toPx()
                drawRoundRect(
                    color = line.copy(alpha = 0.55f),
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - inset * 2f, size.height - inset * 2f),
                    cornerRadius = CornerRadius(radius - inset),
                    style = Stroke(width = stroke)
                )
            }
            .then(clickModifier)
            .padding(contentPadding),
        content = content
    )
}

/** Garis tipis dengan belah ketupat kecil di tengah. */
@Composable
fun FontaineDivider(modifier: Modifier = Modifier) {
    val accents = LocalFontaineAccents.current
    val line = accents.cardBorder
    val gold = accents.gold
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(10.dp)
    ) {
        val cy = size.height / 2f
        val cx = size.width / 2f
        val gap = 8.dp.toPx()
        val stroke = 1.dp.toPx()
        drawLine(color = line, start = Offset(0f, cy), end = Offset(cx - gap, cy), strokeWidth = stroke)
        drawLine(color = line, start = Offset(cx + gap, cy), end = Offset(size.width, cy), strokeWidth = stroke)
        val r = 3.dp.toPx()
        val diamond = Path().apply {
            moveTo(cx, cy - r)
            lineTo(cx + r, cy)
            lineTo(cx, cy + r)
            lineTo(cx - r, cy)
            close()
        }
        drawPath(diamond, color = gold)
    }
}

/** Label bagian: belah ketupat emas + teks kapital kecil. */
@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    val accents = LocalFontaineAccents.current
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .rotate(45f)
                .background(accents.gold)
        )
        Text(
            text = text.uppercase(),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/** Lambang tetesan Hydro dengan cincin emas. */
@Composable
fun HydroEmblem(modifier: Modifier = Modifier, emblemSize: Dp = 28.dp) {
    val accents = LocalFontaineAccents.current
    val drop = MaterialTheme.colorScheme.primary
    val gold = accents.gold
    Canvas(modifier = modifier.size(emblemSize)) {
        val w = size.width
        val h = size.height
        drawCircle(
            color = gold,
            radius = w / 2f - 1.dp.toPx(),
            center = Offset(w / 2f, h / 2f),
            style = Stroke(width = 1.2.dp.toPx())
        )
        val path = Path().apply {
            moveTo(w * 0.5f, h * 0.20f)
            cubicTo(w * 0.62f, h * 0.38f, w * 0.74f, h * 0.48f, w * 0.74f, h * 0.62f)
            cubicTo(w * 0.74f, h * 0.76f, w * 0.63f, h * 0.82f, w * 0.5f, h * 0.82f)
            cubicTo(w * 0.37f, h * 0.82f, w * 0.26f, h * 0.76f, w * 0.26f, h * 0.62f)
            cubicTo(w * 0.26f, h * 0.48f, w * 0.38f, h * 0.38f, w * 0.5f, h * 0.20f)
            close()
        }
        drawPath(path, color = drop)
    }
}
