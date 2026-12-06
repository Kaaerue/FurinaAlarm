package com.fontaine.furinaalarm.ui.screens

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.fontaine.furinaalarm.model.ArkheMode
import com.fontaine.furinaalarm.ui.components.FontaineDivider
import com.fontaine.furinaalarm.ui.components.FontainePanel
import com.fontaine.furinaalarm.ui.components.HydroEmblem
import com.fontaine.furinaalarm.ui.components.SectionLabel
import com.fontaine.furinaalarm.ui.theme.FontaineShape
import com.fontaine.furinaalarm.ui.theme.LocalFontaineAccents

private const val GITHUB_URL = "https://github.com/Kaaerue"

@Composable
fun SettingsScreen(
    arkheMode: ArkheMode,
    timerSoundEnabled: Boolean,
    onSelectMode: (ArkheMode) -> Unit,
    onTimerSoundChange: (Boolean) -> Unit,
    onResetStats: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val accents = LocalFontaineAccents.current
    var confirmReset by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Setelan",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground
        )

        FontainePanel(modifier = Modifier.fillMaxWidth()) {
            SectionLabel("Tampilan")
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = arkheMode == ArkheMode.PNEUMA,
                    onClick = { onSelectMode(ArkheMode.PNEUMA) },
                    label = { Text("Siang (terang)") },
                    shape = FontaineShape
                )
                FilterChip(
                    selected = arkheMode == ArkheMode.OUSIA,
                    onClick = { onSelectMode(ArkheMode.OUSIA) },
                    label = { Text("Malam (gelap)") },
                    shape = FontaineShape
                )
            }
        }

        FontainePanel(modifier = Modifier.fillMaxWidth()) {
            SectionLabel("Timer")
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Bunyi saat timer selesai",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Nada dan getar singkat saat hitung mundur habis.",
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
            SectionLabel("Izin dan keandalan alarm")
            Spacer(modifier = Modifier.height(4.dp))
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                SettingLink(
                    title = "Alarm presisi",
                    subtitle = "Supaya alarm berbunyi tepat di menitnya.",
                    onClick = {
                        openSafely(context, Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM))
                    }
                )
            }
            SettingLink(
                title = "Notifikasi",
                subtitle = "Atur notifikasi alarm dan layar penuh.",
                onClick = {
                    openSafely(
                        context,
                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                    )
                }
            )
            SettingLink(
                title = "Hemat baterai",
                subtitle = "Bebaskan aplikasi ini agar alarm tidak ditunda sistem.",
                onClick = {
                    openSafely(context, Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                }
            )
        }

        FontainePanel(modifier = Modifier.fillMaxWidth()) {
            SectionLabel("Data")
            Spacer(modifier = Modifier.height(4.dp))
            SettingLink(
                title = "Reset statistik",
                subtitle = "Hapus streak dan catatan tujuh hari terakhir.",
                onClick = { confirmReset = true }
            )
        }

        FontainePanel(modifier = Modifier.fillMaxWidth()) {
            SectionLabel("Tentang")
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
                        text = "Versi ${appVersion(context)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            FontaineDivider()
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { openSafely(context, Intent(Intent.ACTION_VIEW, Uri.parse(GITHUB_URL))) }
                    .padding(vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Code,
                    contentDescription = null,
                    tint = accents.gold,
                    modifier = Modifier.size(22.dp)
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

        Spacer(modifier = Modifier.height(8.dp))
    }

    if (confirmReset) {
        AlertDialog(
            onDismissRequest = { confirmReset = false },
            title = { Text("Reset statistik?") },
            text = { Text("Streak, rekor, dan catatan tujuh hari terakhir akan dihapus. Alarm tidak ikut terhapus.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onResetStats()
                        confirmReset = false
                    }
                ) {
                    Text("Reset")
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmReset = false }) {
                    Text("Batal")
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
