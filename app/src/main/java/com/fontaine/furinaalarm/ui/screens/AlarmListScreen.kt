package com.fontaine.furinaalarm.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.fontaine.furinaalarm.model.AlarmItem
import com.fontaine.furinaalarm.ui.components.AlarmCard
import com.fontaine.furinaalarm.ui.components.AlarmEditorSheet
import com.fontaine.furinaalarm.ui.components.HydroEmblem
import com.fontaine.furinaalarm.ui.theme.FontaineShape
import com.fontaine.furinaalarm.ui.tr

@Composable
fun AlarmListScreen(
    alarms: List<AlarmItem>,
    onToggleAlarm: (String, Boolean) -> Unit,
    onSaveAlarm: (AlarmItem) -> Unit,
    onDuplicateAlarm: (AlarmItem) -> Unit,
    onDeleteAlarm: (AlarmItem) -> Unit,
    onToggleSkip: (AlarmItem) -> Unit,
    modifier: Modifier = Modifier
) {
    var editingAlarm by remember { mutableStateOf<AlarmItem?>(null) }
    var isCreatingNew by remember { mutableStateOf(false) }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 180.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    text = tr("Alarm · アラーム", "Alarms"),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }

            if (alarms.isEmpty()) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        HydroEmblem(emblemSize = 44.dp)
                        Text(
                            text = tr("Belum ada alarm.\nKetuk tombol di bawah untuk membuat yang pertama.", "No alarms yet.\nTap the button below to create your first one."),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                items(alarms, key = { it.id }) { alarm ->
                    AlarmCard(
                        alarm = alarm,
                        onToggle = { enabled -> onToggleAlarm(alarm.id, enabled) },
                        onClick = { editingAlarm = alarm },
                        onDuplicate = { onDuplicateAlarm(alarm) },
                        onDelete = { onDeleteAlarm(alarm) },
                        onToggleSkip = { onToggleSkip(alarm) }
                    )
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = { isCreatingNew = true },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            shape = FontaineShape,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(start = 20.dp, end = 20.dp, top = 20.dp, bottom = 108.dp),
            icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
            text = { Text(tr("Alarm baru", "New alarm")) }
        )
    }

    if (isCreatingNew || editingAlarm != null) {
        AlarmEditorSheet(
            initialAlarm = editingAlarm,
            onDismiss = {
                isCreatingNew = false
                editingAlarm = null
            },
            onSave = { saved ->
                onSaveAlarm(saved)
                isCreatingNew = false
                editingAlarm = null
            }
        )
    }
}
