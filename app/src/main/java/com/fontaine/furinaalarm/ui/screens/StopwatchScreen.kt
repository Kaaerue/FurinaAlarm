package com.fontaine.furinaalarm.ui.screens

import com.fontaine.furinaalarm.ui.tr
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fontaine.furinaalarm.ui.components.FontainePanel
import com.fontaine.furinaalarm.ui.theme.FontaineShape
import com.fontaine.furinaalarm.ui.theme.LocalFontaineAccents
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
fun StopwatchScreen(modifier: Modifier = Modifier) {
    val accents = LocalFontaineAccents.current
    var isRunning by remember { mutableStateOf(false) }
    var elapsedMillis by remember { mutableLongStateOf(0L) }
    val laps = remember { mutableStateListOf<Long>() }

    LaunchedEffect(isRunning) {
        var lastTick = System.currentTimeMillis()
        while (isRunning) {
            delay(35L)
            val tickNow = System.currentTimeMillis()
            elapsedMillis += (tickNow - lastTick)
            lastTick = tickNow
        }
    }

    fun formatMillis(ms: Long): String {
        val minutes = ms / 60_000L
        val seconds = (ms / 1000L) % 60L
        val centis = (ms % 1000L) / 10L
        return String.format(Locale.US, "%02d:%02d.%02d", minutes, seconds, centis)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = tr("Stopwatch · ストップウォッチ", "Stopwatch"),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground
        )

        FontainePanel(modifier = Modifier.fillMaxWidth(), contentPadding = 24.dp) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = formatMillis(elapsedMillis),
                    style = MaterialTheme.typography.displayLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = "${laps.size} lap",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = {
                    if (isRunning) {
                        laps.add(0, elapsedMillis)
                    } else {
                        elapsedMillis = 0L
                        laps.clear()
                    }
                },
                modifier = Modifier.weight(1f),
                shape = FontaineShape
            ) {
                Icon(
                    imageVector = if (isRunning) Icons.Rounded.Flag else Icons.Rounded.Refresh,
                    contentDescription = null
                )
                Spacer(modifier = Modifier.size(6.dp))
                Text(if (isRunning) tr("Lap", "Lap") else tr("Reset", "Reset"))
            }

            Button(
                onClick = { isRunning = !isRunning },
                modifier = Modifier.weight(1.4f),
                shape = FontaineShape
            ) {
                Icon(
                    imageVector = if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = null
                )
                Spacer(modifier = Modifier.size(6.dp))
                Text(if (isRunning) tr("Jeda", "Pause") else tr("Mulai", "Start"))
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            itemsIndexed(laps) { index, lapTime ->
                val lapNumber = laps.size - index
                val prevTime = laps.getOrNull(index + 1) ?: 0L
                val split = lapTime - prevTime
                FontainePanel(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = 12.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Lap $lapNumber",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = "+${formatMillis(split)}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = accents.gold
                        )
                        Text(
                            text = formatMillis(lapTime),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
