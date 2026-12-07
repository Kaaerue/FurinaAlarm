package com.fontaine.furinaalarm.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.fontaine.furinaalarm.model.AlarmItem
import com.fontaine.furinaalarm.model.FurinaPresets
import com.fontaine.furinaalarm.model.WakeMissionType
import com.fontaine.furinaalarm.ui.theme.LocalFontaineAccents
import com.fontaine.furinaalarm.ui.dayShort
import com.fontaine.furinaalarm.ui.isEnglish
import com.fontaine.furinaalarm.ui.localBadge
import com.fontaine.furinaalarm.ui.tr
import androidx.compose.material.icons.rounded.SkipNext

@Composable
fun AlarmCard(
    alarm: AlarmItem,
    onToggle: (Boolean) -> Unit,
    onClick: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
    onToggleSkip: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accents = LocalFontaineAccents.current
    val contentAlpha = if (alarm.isEnabled) 1f else 0.55f

    FontainePanel(
        modifier = modifier.fillMaxWidth(),
        onClick = onClick
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .alpha(contentAlpha)
            ) {
                Row(verticalAlignment = Alignment.Bottom) {
                    Text(
                        text = alarm.formattedTime(),
                        style = MaterialTheme.typography.displayLarge.copy(fontSize = 38.sp, lineHeight = 44.sp),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (alarm.missionType != WakeMissionType.NONE) {
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = alarm.missionType.localBadge(),
                            style = MaterialTheme.typography.labelMedium,
                            color = accents.gold,
                            modifier = Modifier
                                .padding(bottom = 8.dp)
                                .border(1.dp, accents.gold, RoundedCornerShape(6.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
                Text(
                    text = "${alarm.label} · ${alarm.repeatSummary(isEnglish())}" +
                        if (alarm.isEnabled && alarm.skipDate != null) " · " + tr("Dilewati sekali", "Skipped once") else "",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Switch(
                checked = alarm.isEnabled,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = MaterialTheme.colorScheme.surface,
                    checkedTrackColor = MaterialTheme.colorScheme.primary,
                    uncheckedThumbColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    uncheckedTrackColor = MaterialTheme.colorScheme.surfaceVariant,
                    uncheckedBorderColor = accents.cardBorder
                )
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Kutipan dengan garis emas di kiri
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .alpha(contentAlpha),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .height(18.dp)
                    .background(accents.gold)
            )
            Text(
                text = alarm.furinaQuote,
                style = MaterialTheme.typography.bodyMedium,
                fontStyle = FontStyle.Italic,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.alpha(contentAlpha)
            ) {
                FurinaPresets.dayLabels.forEach { (dayNum, _) ->
                    val shortName = dayShort(dayNum)
                    val active = alarm.repeatDays.contains(dayNum)
                    Box(
                        modifier = Modifier
                            .size(26.dp)
                            .background(
                                color = if (active) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(8.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = shortName.take(1),
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (active) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (alarm.isEnabled && alarm.dateOverride == null) {
                    IconButton(onClick = onToggleSkip, modifier = Modifier.size(34.dp)) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = tr("Lewati sekali", "Skip once"),
                            tint = if (alarm.skipDate != null) accents.gold
                            else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                IconButton(onClick = onDuplicate, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.ContentCopy,
                        contentDescription = tr("Duplikat", "Duplicate"),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = tr("Hapus", "Delete"),
                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.85f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
