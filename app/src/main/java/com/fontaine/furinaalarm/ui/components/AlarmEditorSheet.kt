package com.fontaine.furinaalarm.ui.components

import com.fontaine.furinaalarm.R
import com.fontaine.furinaalarm.ui.tr
import com.fontaine.furinaalarm.ui.dayShort
import com.fontaine.furinaalarm.ui.localTitle
import com.fontaine.furinaalarm.ui.localDescription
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

    var label by remember { mutableStateOf(initialAlarm?.label ?: "Alarm") }
    var furinaQuote by remember {
        mutableStateOf(initialAlarm?.furinaQuote ?: FurinaPresets.quotes.first())
    }
    var repeatDays by remember { mutableStateOf(initialAlarm?.repeatDays ?: emptySet()) }
    var specificDate by remember { mutableStateOf(initialAlarm?.dateOverride) }
    var showDatePicker by remember { mutableStateOf(false) }
    var missionType by remember { mutableStateOf(initialAlarm?.missionType ?: WakeMissionType.NONE) }
    var missionDifficulty by remember { mutableIntStateOf(initialAlarm?.missionDifficulty ?: 2) }
    var snoozeMinutes by remember { mutableIntStateOf(initialAlarm?.snoozeMinutes ?: 10) }
    var crescendoSeconds by remember { mutableIntStateOf(initialAlarm?.crescendoSeconds ?: 20) }
    var vibrationPattern by remember {
        mutableStateOf(initialAlarm?.vibrationPattern ?: VibrationPattern.GENTLE_WAVE)
    }
    var ringtoneUri by remember { mutableStateOf(initialAlarm?.ringtoneUri) }
    var ringtoneTitle by remember {
        mutableStateOf(initialAlarm?.ringtoneTitle ?: "Nada bawaan")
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
        containerColor = MaterialTheme.colorScheme.background,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp)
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
                text = if (initialAlarm == null) tr("Alarm baru", "New alarm") else tr("Ubah alarm", "Edit alarm"),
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
                label = { Text(tr("Label", "Label")) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            )

            // Furina Quote Selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = tr("Kata-kata Furina", "Furina's words"),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = tr("Acak", "Shuffle"),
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
                    shape = RoundedCornerShape(12.dp),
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
                    text = tr("Ulangi", "Repeat"),
                    style = MaterialTheme.typography.titleMedium
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    FurinaPresets.dayLabels.forEach { (dayNum, _) ->
                        val shortName = dayShort(dayNum)
                        val selected = repeatDays.contains(dayNum)
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.surfaceVariant
                                )
                                .clickable {
                                    repeatDays = if (selected) repeatDays - dayNum else repeatDays + dayNum
                                    specificDate = null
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

            OutlinedButton(
                onClick = { showDatePicker = true },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    specificDate?.let { tr("Tanggal tertentu: $it", "Specific date: $it") }
                        ?: tr("Atau pilih tanggal tertentu", "Or pick a specific date")
                )
            }
            if (specificDate != null) {
                Text(
                    text = tr("Hapus tanggal (kembali ke alarm biasa)", "Clear date (back to a normal alarm)"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.clickable { specificDate = null }
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))

            // Anti-Oversleep Mission ("Ujian Opera Epiclese")
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = tr("Misi bangun · 起床ミッション", "Wake-up mission"),
                    style = MaterialTheme.typography.titleMedium
                )
                WakeMissionType.entries.forEach { type ->
                    val selected = missionType == type
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                            )
                            .border(
                                width = 1.dp,
                                color = if (selected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { missionType = type }
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = type.localTitle(),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = type.localDescription(),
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
                            text = tr("Tingkat:", "Level:"),
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.weight(1f)
                        )
                        listOf(1 to tr("Mudah", "Easy"), 2 to tr("Sedang", "Medium"), 3 to tr("Sulit", "Hard")).forEach { (lvl, text) ->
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
                    text = tr("Suara dan getar", "Sound and vibration"),
                    style = MaterialTheme.typography.titleMedium
                )

                val packageName = context.packageName
                val builtInTones = listOf(
                    Triple(tr("Tetesan Fontaine", "Fontaine droplets"), R.raw.furina_tetesan, "Tetesan Fontaine"),
                    Triple(tr("Lonceng opera", "Opera bells"), R.raw.furina_lonceng, "Lonceng opera"),
                    Triple(tr("Harpa salon", "Salon harp"), R.raw.furina_harpa, "Harpa salon")
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = ringtoneUri == null,
                        onClick = {
                            ringtoneUri = null
                            ringtoneTitle = "Nada bawaan"
                        },
                        label = { Text(tr("Bawaan HP", "Phone default")) },
                        shape = RoundedCornerShape(12.dp)
                    )
                    builtInTones.forEach { (label, resId, storedTitle) ->
                        val uriString = "android.resource://$packageName/$resId"
                        FilterChip(
                            selected = ringtoneUri == uriString,
                            onClick = {
                                ringtoneUri = uriString
                                ringtoneTitle = storedTitle
                            },
                            label = { Text(label) },
                            shape = RoundedCornerShape(12.dp)
                        )
                    }
                }

                OutlinedButton(
                    onClick = { audioPickerLauncher.launch(arrayOf("audio/*")) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AudioFile,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(tr("Nada: $ringtoneTitle · pilih dari file", "Tone: $ringtoneTitle · pick from file"))
                }

                Text(
                    text = tr("Volume naik bertahap: ${crescendoSeconds} detik", "Volume fades in over ${crescendoSeconds} seconds"),
                    style = MaterialTheme.typography.bodyMedium
                )
                Slider(
                    value = crescendoSeconds.toFloat(),
                    onValueChange = { crescendoSeconds = it.toInt() },
                    valueRange = 0f..60f,
                    steps = 5
                )

                Text(
                    text = tr("Tunda (snooze): $snoozeMinutes menit", "Snooze: $snoozeMinutes minutes"),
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
                    text = tr("Pola getar", "Vibration pattern"),
                    style = MaterialTheme.typography.bodyMedium
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    VibrationPattern.entries.forEach { pat ->
                        FilterChip(
                            selected = vibrationPattern == pat,
                            onClick = { vibrationPattern = pat },
                            label = { Text(pat.localTitle()) }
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
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(tr("Batal", "Cancel"))
                }
                Button(
                    onClick = {
                        val saved = (initialAlarm ?: AlarmItem()).copy(
                            hour = timeState.hour,
                            minute = timeState.minute,
                            label = label.ifBlank { "Alarm" },
                            furinaQuote = furinaQuote.ifBlank { FurinaPresets.quotes.first() },
                            isEnabled = true,
                            skipDate = null,
                            repeatDays = if (specificDate != null) emptySet() else repeatDays,
                            dateOverride = specificDate,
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
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(tr("Simpan", "Save"))
                }
            }
        }
    }

    if (showDatePicker) {
        val zeroUtc = java.time.ZoneOffset.UTC
        val pickerState = androidx.compose.material3.rememberDatePickerState(
            initialSelectedDateMillis = (specificDate?.let { runCatching { java.time.LocalDate.parse(it) }.getOrNull() }
                ?: java.time.LocalDate.now())
                .atStartOfDay(zeroUtc).toInstant().toEpochMilli()
        )
        androidx.compose.material3.DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                androidx.compose.material3.TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            specificDate = java.time.Instant.ofEpochMilli(millis).atZone(zeroUtc).toLocalDate().toString()
                            repeatDays = emptySet()
                        }
                        showDatePicker = false
                    }
                ) { Text(tr("Pilih", "Select")) }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { showDatePicker = false }) {
                    Text(tr("Batal", "Cancel"))
                }
            }
        ) {
            androidx.compose.material3.DatePicker(state = pickerState)
        }
    }
}
