package com.fontaine.furinaalarm.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.fontaine.furinaalarm.ui.theme.LocalFontaineAccents
import kotlinx.coroutines.delay

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TimerScreen(modifier: Modifier = Modifier) {
    val accents = LocalFontaineAccents.current
    val presets = listOf(
        "Tea Time Macaron (15m)" to 15 * 60_000L,
        "Gladi Resik Opera (25m)" to 25 * 60_000L,
        "Sidang Agung (45m)" to 45 * 60_000L,
        "Istirahat Singkat (5m)" to 5 * 60_000L
    )

    var selectedPresetName by remember { mutableStateOf(presets[1].first) }
    var totalMillis by remember { mutableLongStateOf(presets[1].second) }
    var remainingMillis by remember { mutableLongStateOf(presets[1].second) }
    var isRunning by remember { mutableStateOf(false) }

    LaunchedEffect(isRunning) {
        while (isRunning && remainingMillis > 0L) {
            delay(200L)
            remainingMillis = (remainingMillis - 200L).coerceAtLeast(0L)
            if (remainingMillis == 0L) {
                isRunning = false
            }
        }
    }

    val progress = if (totalMillis > 0L) remainingMillis.toFloat() / totalMillis.toFloat() else 0f
    val primaryColor = MaterialTheme.colorScheme.primary
    val trackColor = MaterialTheme.colorScheme.surfaceVariant

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Text(
            text = "Timer Fokus Salon Solitaire",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground
        )

        Box(
            modifier = Modifier.size(230.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(230.dp)) {
                val stroke = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round)
                drawArc(
                    color = trackColor,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    style = stroke
                )
                drawArc(
                    color = primaryColor,
                    startAngle = -90f,
                    sweepAngle = 360f * progress,
                    useCenter = false,
                    style = stroke
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                val mins = (remainingMillis / 1000L) / 60L
                val secs = (remainingMillis / 1000L) % 60L
                Text(
                    text = String.format("%02d:%02d", mins, secs),
                    style = MaterialTheme.typography.displayLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (remainingMillis == 0L) "Waktu Selesai!" else selectedPresetName,
                    style = MaterialTheme.typography.bodyMedium,
                    color = accents.gold
                )
            }
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            presets.forEach { (name, duration) ->
                FilterChip(
                    selected = selectedPresetName == name,
                    onClick = {
                        isRunning = false
                        selectedPresetName = name
                        totalMillis = duration
                        remainingMillis = duration
                    },
                    label = { Text(name) }
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = {
                    isRunning = false
                    remainingMillis = totalMillis
                },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null)
                Spacer(modifier = Modifier.size(6.dp))
                Text("Reset")
            }

            Button(
                onClick = {
                    if (remainingMillis == 0L) remainingMillis = totalMillis
                    isRunning = !isRunning
                },
                modifier = Modifier.weight(1.4f),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(
                    imageVector = if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = null
                )
                Spacer(modifier = Modifier.size(6.dp))
                Text(if (isRunning) "Jeda" else "Mulai Fokus")
            }
        }
    }
}
