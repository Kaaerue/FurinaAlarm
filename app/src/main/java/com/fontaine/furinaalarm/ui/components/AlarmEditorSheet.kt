package com.fontaine.furinaalarm.ui.components

import android.media.RingtoneManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AudioFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.fontaine.furinaalarm.model.AlarmItem
import com.fontaine.furinaalarm.model.FurinaPresets
import com.fontaine.furinaalarm.model.VibrationPattern
import com.fontaine.furinaalarm.model.WakeMissionType
import com.fontaine.furinaalarm.ui.theme.LocalFontaineAccents

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AlarmEditorSheet(
    initialAlarm: AlarmItem?,
    onDismiss: () -> Unit,
    onSave: (AlarmItem) -> Unit
) {
    val context = LocalContext.current
    val accents = LocalFontaineAccents.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    val timeState = rememberTimePickerState(
        initialHour = initialAlarm?.hour ?: 6,
        initialMinute = initialAlarm?.minute ?: 30,
        is24Hour = true
    )

    var label by remember { mutableStateOf(initialAlarm?.label ?: "Sidang Pagi Fontaine") }
    var furinaQuote by remember {
        mutableStateOf(initialAlarm?.furinaQuote ?: FurinaPresets.quotes.first())
    }
    var repeatDays by remember { mutableStateOf(initialAlarm?.repeatDays ?: emptySet()) }
    var missionType by remember { mutableStateOf(initialAlarm?.missionType ?: WakeMissionType.NONE) }
    var missionDifficulty by remember { mutableIntStateOf(initialAlarm?.missionDifficulty ?: 2) }
    var snoozeMinutes by remember { mutableIntStateOf(initialAlarm?.snoozeMinutes ?: 10) }
    var crescendoSeconds by remember { mutableIntStateOf(initialAlarm?.crescendoSeconds ?: 20) }
    var vibrationPattern by remember {
        mutableStateOf(initialAlarm?.vibrationPattern ?: VibrationPattern.GENTLE_WAVE)
    }
    var ringtoneUri by remember { mutableStateOf(initialAlarm?.ringtoneUri) }
    var ringtoneTitle by remember {
        mutableStateOf(initialAlarm?.ringtoneTitle ?: "Nada Alarm Default")
    }

    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            ringtoneUri = uri.toString()
            val title = runCatching {
                RingtoneManager.getRingtone(context, uri)?.getTitle(context)
            }.getOrNull() ?: uri.lastPathSegment ?: "Audio Kustom"
            ringtoneTitle = title
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = if (initialAlarm == null) "Jadwalkan Alarm Baru" else "Sunting Jadwal Alarm",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                TimePicker(state = timeState)
            }

            OutlinedTextField(
                value = label,
                onValueChange = { label = it },
                label = { Text("Nama Agenda / Label") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            )

            // Furina Quote Selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Dialog Sambutan Furina",
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = "Acak Kutipan",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.clickable {
                            furinaQuote = FurinaPresets.quotes.random()
                        }
                    )
                }
                OutlinedTextField(
                    value = furinaQuote,
                    onValueChange = { furinaQuote = it },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = accents.gold
                        )
                    }
                )
            }

            // Repeat Days
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Hari Pengulangan",
                    style = MaterialTheme.typography.titleMedium
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    FurinaPresets.dayLabels.forEach { (dayNum, shortName) ->
                        val selected = repeatDays.contains(dayNum)
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                                .clickable {
                                    repeatDays = if (selected) repeatDays - dayNum else repeatDays + dayNum
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = shortName,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

            // Anti-Oversleep Mission ("Ujian Opera Epiclese")
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Misi Anti-Ketiduran (Ujian Opera)",
                    style = MaterialTheme.typography.titleMedium
                )
                WakeMissionType.entries.forEach { type ->
                    val selected = missionType == type
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            )
                            .border(
                                width = 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                                shape = RoundedCornerShape(14.dp)
                            )
                            .clickable { missionType = type }
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = type.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = type.description,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (selected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                if (missionType != WakeMissionType.NONE) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Tingkat Ujian:",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        listOf(1 to "Mudah", 2 to "Sedang", 3 to "Sulit").forEach { (lvl, text) ->
                            FilterChip(
                                selected = missionDifficulty == lvl,
                                onClick = { missionDifficulty = lvl },
                                label = { Text(text) }
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

            // Audio, Crescendo, Vibration & Snooze
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Audio & Kenyamanan Bangun",
                    style = MaterialTheme.typography.titleMedium
                )

                OutlinedButton(
                    onClick = { audioPickerLauncher.launch(arrayOf("audio/*")) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AudioFile,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text("Nada: $ringtoneTitle")
                }

                Text(
                    text = "Volume Naik Bertahap (Crescendo): ${crescendoSeconds} detik",
                    style = MaterialTheme.typography.bodyMedium
                )
                Slider(
                    value = crescendoSeconds.toFloat(),
                    onValueChange = { crescendoSeconds = it.toInt() },
                    valueRange = 0f..60f,
                    steps = 5
                )

                Text(
                    text = "Durasi Tunda (Snooze): $snoozeMinutes menit",
                    style = MaterialTheme.typography.bodyMedium
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(5, 10, 15, 20, 30).forEach { mins ->
                        FilterChip(
                            selected = snoozeMinutes == mins,
                            onClick = { snoozeMinutes = mins },
                            label = { Text("$mins mnt") }
                        )
                    }
                }

                Text(
                    text = "Pola Getaran",
                    style = MaterialTheme.typography.bodyMedium
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    VibrationPattern.entries.forEach { pat ->
                        FilterChip(
                            selected = vibrationPattern == pat,
                            onClick = { vibrationPattern = pat },
                            label = { Text(pat.title) }
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Batal")
                }
                Button(
                    onClick = {
                        val saved = (initialAlarm ?: AlarmItem()).copy(
                            hour = timeState.hour,
                            minute = timeState.minute,
                            label = label.ifBlank { "Alarm Fontaine" },
                            furinaQuote = furinaQuote.ifBlank { FurinaPresets.quotes.first() },
                            isEnabled = true,
                            repeatDays = repeatDays,
                            missionType = missionType,
                            missionDifficulty = missionDifficulty,
                            snoozeMinutes = snoozeMinutes,
                            crescendoSeconds = crescendoSeconds,
                            vibrationPattern = vibrationPattern,
                            ringtoneUri = ringtoneUri,
                            ringtoneTitle = ringtoneTitle
                        )
                        onSave(saved)
                    },
                    modifier = Modifier.weight(1.4f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Text("Simpan Jadwal")
                }
            }
        }
    }
}
