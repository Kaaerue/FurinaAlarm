package com.fontaine.furinaalarm.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.fontaine.furinaalarm.ui.tr
import com.fontaine.furinaalarm.model.TimerPresets
import com.fontaine.furinaalarm.model.TimerUiState
import com.fontaine.furinaalarm.ui.components.FontainePanel
import com.fontaine.furinaalarm.ui.components.SectionLabel
import com.fontaine.furinaalarm.ui.theme.FontaineShape
import com.fontaine.furinaalarm.ui.theme.LocalFontaineAccents
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TimerScreen(
    state: TimerUiState,
    onSelectPreset: (String, Long) -> Unit,
    onToggle: () -> Unit,
    onReset: () -> Unit,
    onPomodoroChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val accents = LocalFontaineAccents.current
    val progress = if (state.totalMillis > 0L) {
        state.remainingMillis.toFloat() / state.totalMillis.toFloat()
    } else {
        0f
    }
    val primaryColor = MaterialTheme.colorScheme.primary
    val trackColor = accents.cardBorder
    val goldColor = accents.gold

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = tr("Timer · タイマー", "Timer"),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground
        )

        FontainePanel(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier.size(220.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(220.dp)) {
                        val strokeWidth = 8.dp.toPx()
                        val inset = strokeWidth / 2f + 2.dp.toPx()
                        val arcSize = androidx.compose.ui.geometry.Size(
                            this.size.width - inset * 2f,
                            this.size.height - inset * 2f
                        )
                        val topLeft = androidx.compose.ui.geometry.Offset(inset, inset)
                        drawArc(
                            color = trackColor,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = 1.5.dp.toPx())
                        )
                        drawArc(
                            color = primaryColor,
                            startAngle = -90f,
                            sweepAngle = 360f * progress,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                        )
                    }

                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        val totalSeconds = state.remainingMillis / 1000L
                        Text(
                            text = String.format(Locale.US, "%02d:%02d", totalSeconds / 60L, totalSeconds % 60L),
                            style = MaterialTheme.typography.displayLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (state.remainingMillis == 0L) tr("Selesai", "Done") else state.presetName,
                            style = MaterialTheme.typography.bodyMedium,
                            color = goldColor
                        )
                    }
                }
            }
        }

        FontainePanel(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr("Mode Pomodoro", "Pomodoro mode"),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (state.pomodoro) {
                            (if (state.onBreak) tr("Istirahat", "Break") else tr("Fokus", "Focus")) +
                                " · " + tr("putaran ${state.pomodoroRound}", "round ${state.pomodoroRound}")
                        } else {
                            tr("Fokus 25 menit, istirahat 5 menit, bergantian otomatis.", "25 min focus, 5 min break, switching automatically.")
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = state.pomodoro, onCheckedChange = onPomodoroChange)
            }
        }

        if (!state.pomodoro) FontainePanel(modifier = Modifier.fillMaxWidth()) {
            SectionLabel(tr("Durasi · 時間", "Duration"))
            Spacer(modifier = Modifier.size(10.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TimerPresets.items.forEach { (name, duration) ->
                    FilterChip(
                        selected = state.presetName == name,
                        onClick = { onSelectPreset(name, duration) },
                        label = { Text(name) },
                        shape = FontaineShape
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = onReset,
                modifier = Modifier.weight(1f),
                shape = FontaineShape
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null)
                Spacer(modifier = Modifier.size(6.dp))
                Text(tr("Reset", "Reset"))
            }

            Button(
                onClick = onToggle,
                modifier = Modifier.weight(1.4f),
                shape = FontaineShape
            ) {
                Icon(
                    imageVector = if (state.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = null
                )
                Spacer(modifier = Modifier.size(6.dp))
                Text(if (state.isRunning) tr("Jeda", "Pause") else tr("Mulai", "Start"))
            }
        }

        Spacer(modifier = Modifier.size(80.dp))
    }
}
