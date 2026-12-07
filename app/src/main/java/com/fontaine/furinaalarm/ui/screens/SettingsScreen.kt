package com.fontaine.furinaalarm.ui.screens

import androidx.compose.runtime.mutableIntStateOf
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.fontaine.furinaalarm.R
import com.fontaine.furinaalarm.model.AppLanguage
import com.fontaine.furinaalarm.model.ArkheMode
import com.fontaine.furinaalarm.ui.isEnglish
import com.fontaine.furinaalarm.ui.tr
import com.fontaine.furinaalarm.ui.components.FontaineDivider
import com.fontaine.furinaalarm.ui.components.FontainePanel
import com.fontaine.furinaalarm.ui.components.HydroEmblem
import com.fontaine.furinaalarm.ui.components.SectionLabel
import com.fontaine.furinaalarm.ui.theme.FontaineShape
import com.fontaine.furinaalarm.ui.theme.LocalFontaineAccents
import com.fontaine.furinaalarm.update.AppUpdater
import com.fontaine.furinaalarm.update.ReleaseInfo
import kotlinx.coroutines.launch
import java.io.File

private const val GITHUB_URL = "https://github.com/Kaaerue"

private sealed interface UpdateState {
    object Idle : UpdateState
    object Checking : UpdateState
    object UpToDate : UpdateState
    class Available(val release: ReleaseInfo) : UpdateState
    class Downloading(val progress: Float) : UpdateState
    class Ready(val file: File) : UpdateState
    class Failed(val message: String) : UpdateState
}

@Composable
fun SettingsScreen(
    arkheMode: ArkheMode,
    dynamicColor: Boolean,
    timerSoundEnabled: Boolean,
    sleepReminder: Boolean,
    sleepHours: Int,
    language: AppLanguage,
    onLanguageChange: (AppLanguage) -> Unit,
    onExportBackup: (Uri, (Boolean) -> Unit) -> Unit,
    onImportBackup: (Uri, (Boolean) -> Unit) -> Unit,
    onImportSchedule: (Uri, Int, (Int) -> Unit) -> Unit,
    onSleepReminderChange: (Boolean) -> Unit,
    onSleepHoursChange: (Int) -> Unit,
    onSelectMode: (ArkheMode) -> Unit,
    onDynamicColorChange: (Boolean) -> Unit,
    onTimerSoundChange: (Boolean) -> Unit,
    onResetStats: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val accents = LocalFontaineAccents.current
    var confirmReset by remember { mutableStateOf(false) }
    var updateState by remember { mutableStateOf<UpdateState>(UpdateState.Idle) }
    val scope = rememberCoroutineScope()
    val installedCode = remember { AppUpdater.installedVersionCode(context) }
    val english = isEnglish()

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            onExportBackup(uri) { ok ->
                Toast.makeText(
                    context,
                    if (ok) (if (english) "Backup saved." else "Backup tersimpan.")
                    else (if (english) "Backup failed." else "Backup gagal."),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }
    var scheduleOffset by remember { mutableIntStateOf(60) }
    val scheduleLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onImportSchedule(uri, scheduleOffset) { count ->
                val message = when {
                    count < 0 -> if (english) "Could not read that calendar file." else "Berkas kalender tidak bisa dibaca."
                    count == 0 -> if (english) "No classes found to make alarms from." else "Tidak ada jadwal yang bisa dijadikan alarm."
                    else -> if (english) "$count alarms created." else "$count alarm dibuat."
                }
                Toast.makeText(context, message, Toast.LENGTH_LONG).show()
            }
        }
    }
    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onImportBackup(uri) { ok ->
                Toast.makeText(
                    context,
                    if (ok) (if (english) "Backup restored." else "Backup dipulihkan.")
                    else (if (english) "That file is not a valid Furina Alarm backup." else "Berkas ini bukan backup Furina Alarm yang valid."),
                    Toast.LENGTH_LONG
                ).show()
            }
        }
    }

    fun checkForUpdate() {
        updateState = UpdateState.Checking
        scope.launch {
            updateState = try {
                val latest = AppUpdater.fetchLatest()
                if (latest != null && latest.versionNumber > installedCode) {
                    UpdateState.Available(latest)
                } else {
                    UpdateState.UpToDate
                }
            } catch (e: Exception) {
                UpdateState.Failed(if (english) "Could not check for updates. Check your internet connection." else "Tidak bisa memeriksa pembaruan. Periksa koneksi internet.")
            }
        }
    }

    fun downloadUpdate(release: ReleaseInfo) {
        updateState = UpdateState.Downloading(0f)
        scope.launch {
            updateState = try {
                val file = AppUpdater.download(context, release) { progress ->
                    updateState = UpdateState.Downloading(progress)
                }
                UpdateState.Ready(file)
            } catch (e: Exception) {
                UpdateState.Failed(if (english) "Download failed. Try again." else "Unduhan gagal. Coba lagi.")
            }
        }
    }

    LaunchedEffect(Unit) {
        checkForUpdate()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = tr("Setelan · 設定", "Settings"),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground
        )

        FontainePanel(modifier = Modifier.fillMaxWidth()) {
            SectionLabel(tr("Tampilan · 表示", "Appearance"))
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = arkheMode == ArkheMode.PNEUMA,
                    onClick = { onSelectMode(ArkheMode.PNEUMA) },
                    label = { Text(tr("Siang (terang)", "Day (light)")) },
                    shape = FontaineShape
                )
                FilterChip(
                    selected = arkheMode == ArkheMode.OUSIA,
                    onClick = { onSelectMode(ArkheMode.OUSIA) },
                    label = { Text(tr("Malam (gelap)", "Night (dark)")) },
                    shape = FontaineShape
                )
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = tr("Warna dinamis (Material You)", "Dynamic color (Material You)"),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = tr("Ikuti warna wallpaper HP-mu.", "Follow your wallpaper colors."),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = dynamicColor,
                        onCheckedChange = onDynamicColorChange,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.surface,
                            checkedTrackColor = MaterialTheme.colorScheme.primary,
                            uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                            uncheckedBorderColor = accents.cardBorder
                        )
                    )
                }
            }
        }

        FontainePanel(modifier = Modifier.fillMaxWidth()) {
            SectionLabel(tr("Bahasa · 言語", "Language"))
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                AppLanguage.values().forEach { option ->
                    FilterChip(
                        selected = language == option,
                        onClick = { onLanguageChange(option) },
                        label = { Text(option.label) },
                        shape = FontaineShape
                    )
                }
            }
        }

        FontainePanel(modifier = Modifier.fillMaxWidth()) {
            SectionLabel(tr("Timer", "Timer"))
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr("Bunyi saat timer selesai", "Sound when timer ends"),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = tr("Nada dan getar singkat saat hitung mundur habis.", "A short tone and vibration when the countdown ends."),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = timerSoundEnabled,
                    onCheckedChange = onTimerSoundChange,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = MaterialTheme.colorScheme.surface,
                        checkedTrackColor = MaterialTheme.colorScheme.primary,
                        uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                        uncheckedBorderColor = accents.cardBorder
                    )
                )
            }
        }

        FontainePanel(modifier = Modifier.fillMaxWidth()) {
            SectionLabel(tr("Pengingat tidur · 就寝", "Sleep reminder"))
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tr("Ingatkan waktu tidur", "Remind me to sleep"),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = tr("Notifikasi 30 menit sebelum waktu tidur, dihitung dari alarm terdekat.", "A notification 30 minutes before bedtime, based on your nearest alarm."),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = sleepReminder,
                    onCheckedChange = onSleepReminderChange,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = MaterialTheme.colorScheme.surface,
                        checkedTrackColor = MaterialTheme.colorScheme.primary,
                        uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                        uncheckedBorderColor = accents.cardBorder
                    )
                )
            }
            if (sleepReminder) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = tr("Target tidur", "Sleep goal"),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(6, 7, 8, 9).forEach { hours ->
                        FilterChip(
                            selected = sleepHours == hours,
                            onClick = { onSleepHoursChange(hours) },
                            label = { Text(if (english) "$hours h" else "$hours jam") },
                            shape = FontaineShape
                        )
                    }
                }
            }
        }

        FontainePanel(modifier = Modifier.fillMaxWidth()) {
            SectionLabel(tr("Pembaruan · 更新", "Updates"))
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = tr("Versi terpasang: ${appVersion(context)} (build $installedCode)", "Installed version: ${appVersion(context)} (build $installedCode)"),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))

            when (val state = updateState) {
                is UpdateState.Idle -> {
                    OutlinedButton(onClick = { checkForUpdate() }, shape = FontaineShape) {
                        Text(tr("Periksa pembaruan", "Check for updates"))
                    }
                }
                is UpdateState.Checking -> {
                    Text(
                        text = tr("Memeriksa pembaruan...", "Checking for updates..."),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                is UpdateState.UpToDate -> {
                    Text(
                        text = tr("Aplikasi sudah versi terbaru.", "The app is up to date."),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(onClick = { checkForUpdate() }, shape = FontaineShape) {
                        Text(tr("Periksa lagi", "Check again"))
                    }
                }
                is UpdateState.Available -> {
                    Text(
                        text = "Versi baru tersedia: ${state.release.tag}",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(onClick = { downloadUpdate(state.release) }, shape = FontaineShape) {
                        Text(tr("Unduh pembaruan", "Download update"))
                    }
                }
                is UpdateState.Downloading -> {
                    Text(
                        text = tr("Mengunduh... ${(state.progress * 100).toInt()}%", "Downloading... ${(state.progress * 100).toInt()}%"),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    LinearProgressIndicator(
                        progress = { state.progress },
                        modifier = Modifier.fillMaxWidth(),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = accents.cardBorder
                    )
                }
                is UpdateState.Ready -> {
                    Text(
                        text = tr("Unduhan selesai. Android akan meminta konfirmasi pemasangan.", "Download complete. Android will ask you to confirm the install."),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = {
                            if (AppUpdater.canInstall(context)) {
                                AppUpdater.install(context, state.file)
                            } else {
                                AppUpdater.openUnknownSourcesSettings(context)
                            }
                        },
                        shape = FontaineShape
                    ) {
                        Text(tr("Pasang sekarang", "Install now"))
                    }
                    if (!AppUpdater.canInstall(context)) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = tr("Izinkan aplikasi ini memasang aplikasi lain dulu, lalu kembali dan ketuk Pasang lagi.", "Allow this app to install other apps first, then come back and tap Install again."),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                is UpdateState.Failed -> {
                    Text(
                        text = state.message,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.error
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    OutlinedButton(onClick = { checkForUpdate() }, shape = FontaineShape) {
                        Text(tr("Coba lagi", "Try again"))
                    }
                }
            }
        }

        FontainePanel(modifier = Modifier.fillMaxWidth()) {
            SectionLabel(tr("Izin dan keandalan alarm", "Permissions and reliability"))
            Spacer(modifier = Modifier.height(4.dp))
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                SettingLink(
                    title = tr("Alarm presisi", "Exact alarms"),
                    subtitle = tr("Supaya alarm berbunyi tepat di menitnya.", "So alarms ring right on the minute."),
                    onClick = {
                        openSafely(context, Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM))
                    }
                )
            }
            SettingLink(
                title = tr("Notifikasi", "Notifications"),
                subtitle = tr("Atur notifikasi alarm dan layar penuh.", "Manage alarm and full-screen notifications."),
                onClick = {
                    openSafely(
                        context,
                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                    )
                }
            )
            SettingLink(
                title = tr("Hemat baterai", "Battery optimization"),
                subtitle = tr("Bebaskan aplikasi ini agar alarm tidak ditunda sistem.", "Exempt this app so the system does not delay alarms."),
                onClick = {
                    openSafely(context, Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                }
            )
        }

        FontainePanel(modifier = Modifier.fillMaxWidth()) {
            SectionLabel(tr("Jadwal kuliah · 時間割", "Class schedule"))
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = tr(
                    "Impor berkas kalender (.ics) dan alarm dibuat otomatis sebelum kelas pertama tiap hari.",
                    "Import a calendar file (.ics) and alarms are created before your first class each day."
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = tr("Bunyi sebelum kelas", "Ring before class"),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(30, 60, 90, 120).forEach { minutes ->
                    FilterChip(
                        selected = scheduleOffset == minutes,
                        onClick = { scheduleOffset = minutes },
                        label = { Text(if (english) "$minutes min" else "$minutes mnt") },
                        shape = FontaineShape
                    )
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            SettingLink(
                title = tr("Impor jadwal (.ics)", "Import schedule (.ics)"),
                subtitle = tr("Kelas berulang jadi alarm mingguan, kelas sekali jadi alarm per tanggal.", "Recurring classes become weekly alarms, one-off classes become dated alarms."),
                onClick = { scheduleLauncher.launch(arrayOf("*/*")) }
            )
        }

        FontainePanel(modifier = Modifier.fillMaxWidth()) {
            SectionLabel(tr("Backup · バックアップ", "Backup"))
            Spacer(modifier = Modifier.height(4.dp))
            SettingLink(
                title = tr("Ekspor backup", "Export backup"),
                subtitle = tr("Simpan semua alarm dan setelan ke satu berkas.", "Save all alarms and settings to a single file."),
                onClick = { exportLauncher.launch("furina-alarm-backup.json") }
            )
            FontaineDivider()
            SettingLink(
                title = tr("Pulihkan backup", "Restore backup"),
                subtitle = tr("Ganti alarm dan setelan sekarang dengan isi berkas backup.", "Replace current alarms and settings with a backup file."),
                onClick = { importLauncher.launch(arrayOf("*/*")) }
            )
        }

        FontainePanel(modifier = Modifier.fillMaxWidth()) {
            SectionLabel(tr("Data · データ", "Data"))
            Spacer(modifier = Modifier.height(4.dp))
            SettingLink(
                title = tr("Reset statistik", "Reset statistics"),
                subtitle = tr("Hapus streak dan catatan tujuh hari terakhir.", "Clear your streak and the last seven days."),
                onClick = { confirmReset = true }
            )
        }

        FontainePanel(modifier = Modifier.fillMaxWidth()) {
            SectionLabel(tr("Tentang · について", "About"))
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                HydroEmblem(emblemSize = 36.dp)
                Column {
                    Text(
                        text = "Furina Alarm",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = tr("Versi ${appVersion(context)}", "Version ${appVersion(context)}"),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            FontaineDivider()
            Spacer(modifier = Modifier.height(4.dp))
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { openSafely(context, Intent(Intent.ACTION_VIEW, Uri.parse(GITHUB_URL))) }
                    .padding(vertical = 8.dp, horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_github),
                    contentDescription = "GitHub",
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(32.dp)
                )
                Column {
                    Text(
                        text = "GitHub",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "github.com/Kaaerue",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(96.dp))
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text(tr("Reset statistik?", "Reset statistics?")) },
            text = { Text(tr("Streak, rekor, dan catatan tujuh hari terakhir akan dihapus. Alarm tidak ikut terhapus.", "Your streak, best streak and last seven days will be cleared. Alarms are not deleted.")) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onResetStats()
                        confirmReset = false
                    }
                ) {
                    Text(tr("Reset", "Reset"))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }) {
                    Text(tr("Batal", "Cancel"))
                }
            }
        )
    }
}

@Composable
private fun SettingLink(title: String, subtitle: String, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun openSafely(context: Context, intent: Intent) {
    try {
        context.startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        // Pengaturan tidak tersedia di perangkat ini; abaikan.
    }
}

private fun appVersion(context: Context): String {
    return try {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.0"
    } catch (e: Exception) {
        "1.0"
    }
}
