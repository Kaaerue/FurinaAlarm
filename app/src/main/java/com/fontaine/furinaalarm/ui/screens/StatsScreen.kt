package com.fontaine.furinaalarm.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.unit.dp
import com.fontaine.furinaalarm.model.WakeStats
import com.fontaine.furinaalarm.ui.theme.LocalFontaineAccents

@Composable
fun StatsScreen(
    stats: WakeStats,
    modifier: Modifier = Modifier
) {
    val accents = LocalFontaineAccents.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Arsip Sidang Pagi",
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatTile(
                title = "Streak Tepat Waktu",
                value = "${stats.currentStreak} Hari",
                subtitle = "Rekor: ${stats.bestStreak} Hari",
                modifier = Modifier.weight(1f)
            )
            StatTile(
                title = "Disiplin Sidang",
                value = "${stats.onTimePercentage}%",
                subtitle = "${stats.onTimeWakeUps}/${stats.totalDismissed} Bangun",
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            StatTile(
                title = "Total Alarm Selesai",
                value = "${stats.totalDismissed}",
                subtitle = "Pertunjukan selesai",
                modifier = Modifier.weight(1f)
            )
            StatTile(
                title = "Total Snooze",
                value = "${stats.totalSnoozesUsed}",
                subtitle = "Penundaan dipakai",
                modifier = Modifier.weight(1f)
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .background(MaterialTheme.colorScheme.surface)
                .border(1.dp, accents.cardBorder, RoundedCornerShape(20.dp))
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = "Evaluasi Hydro Archon",
                style = MaterialTheme.typography.titleMedium,
                color = accents.gold
            )
            val verdict = when {
                stats.totalDismissed == 0 -> "Belum ada catatan sidang pagi. Jadwalkan alarm pertamamu untuk memulai!"
                stats.onTimePercentage >= 80 -> "Luar biasa! Disiplin pagimu layak mendapat tepuk tangan meriah di Opera Epiclese!"
                else -> "Hmm, sepertinya tombol Snooze masih sering menggoda. Aktifkan Ujian Matematika atau Salon Solitaire!"
            }
            Text(
                text = "“$verdict”",
                style = MaterialTheme.typography.bodyLarge,
                fontStyle = FontStyle.Italic,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun StatTile(
    title: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    val accents = LocalFontaineAccents.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surface)
            .border(1.dp, accents.cardBorder, RoundedCornerShape(20.dp))
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.primary
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
