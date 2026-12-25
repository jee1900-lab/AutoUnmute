package com.autounmute.app.ui

import android.app.TimePickerDialog
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Mosque
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.autounmute.app.data.AppLanguage
import com.autounmute.app.data.SilentMode
import com.autounmute.app.util.PrayerKey
import com.autounmute.app.util.PrayerScheduleHelper
import com.autounmute.app.util.PrayerTimeSlot
import com.autounmute.app.util.ScheduleCalculator
import kotlin.math.roundToInt

@Composable
fun PrayerScreen(
    strings: AppStrings,
    language: AppLanguage,
    nowMillis: Long,
    prayerSlots: List<PrayerTimeSlot>,
    prayerMode: SilentMode,
    prayerRestoreVolumePercent: Int,
    onUpdateSlot: (PrayerTimeSlot) -> Unit,
    onSetAllEnabled: (Boolean) -> Unit,
    onModeChange: (SilentMode) -> Unit,
    onRestoreVolumeChange: (Int) -> Unit
) {
    val jummahEnabled = prayerSlots.any { it.key == PrayerKey.JUMMAH && it.enabled }
    val allEnabled = prayerSlots.isNotEmpty() && prayerSlots.all { it.enabled }
    val nextPrayer = PrayerScheduleHelper.findNextPrayer(
        slots = prayerSlots,
        mode = prayerMode,
        restoreVolumePercent = prayerRestoreVolumePercent,
        language = language,
        fromMillis = nowMillis
    )

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header & Next Prayer Summary
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                )
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Outlined.Mosque,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                strings.prayerTitle,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        TextButton(onClick = { onSetAllEnabled(!allEnabled) }) {
                            Text(
                                if (allEnabled) strings.disableAll else strings.enableAll,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    Text(
                        strings.prayerSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (nextPrayer != null) {
                        val (slot, startMillis) = nextPrayer
                        val remaining = (startMillis - nowMillis).coerceAtLeast(0L)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    "${strings.nextPrayerLabel}: ${slot.key.label(language)}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    "${ScheduleCalculator.formatTime12h(slot.startHour, slot.startMinute)} → " +
                                        ScheduleCalculator.formatTime12h(slot.endHour, slot.endMinute),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Text(
                                ScheduleCalculator.formatRemaining(remaining),
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    } else {
                        Text(
                            strings.noPrayerEnabled,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }
        }

        // Individual Prayer Cards
        items(prayerSlots, key = { it.key.id }) { slot ->
            PrayerSlotCard(
                strings = strings,
                language = language,
                slot = slot,
                showJummahNote = slot.key == PrayerKey.DHUHR && jummahEnabled,
                onUpdate = onUpdateSlot
            )
        }

        // Global Prayer Mode & Restore Volume Settings
        item {
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        strings.prayerSettingsTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FilterChip(
                            modifier = Modifier.weight(1f),
                            selected = prayerMode == SilentMode.SILENT,
                            onClick = { onModeChange(SilentMode.SILENT) },
                            leadingIcon = {
                                Icon(
                                    Icons.Outlined.NotificationsOff,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            label = {
                                Text(
                                    strings.modeSilent,
                                    modifier = Modifier.fillMaxWidth(),
                                    textAlign = TextAlign.Center
                                )
                            }
                        )
                        FilterChip(
                            modifier = Modifier.weight(1f),
                            selected = prayerMode == SilentMode.VIBRATE,
                            onClick = { onModeChange(SilentMode.VIBRATE) },
                            leadingIcon = {
                                Icon(
                                    Icons.Outlined.Vibration,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                            },
                            label = {
                                Text(
                                    strings.modeVibrate,
                                    modifier = Modifier.fillMaxWidth(),
                                    textAlign = TextAlign.Center
                                )
                            }
                        )
                    }

                    val usePrevious = prayerRestoreVolumePercent == -1
                    val sliderVal = if (usePrevious) 70 else prayerRestoreVolumePercent

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                strings.restoreVolumeLabel,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                if (usePrevious) strings.previousVolume else "${strings.fixedVolume}: $sliderVal%",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = !usePrevious,
                            onCheckedChange = { useFixed ->
                                onRestoreVolumeChange(if (useFixed) 70 else -1)
                            }
                        )
                    }

                    if (!usePrevious) {
                        Slider(
                            value = sliderVal.toFloat(),
                            onValueChange = {
                                onRestoreVolumeChange(((it / 5f).roundToInt() * 5).coerceIn(20, 100))
                            },
                            valueRange = 20f..100f
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilledTonalButton(
                            modifier = Modifier.weight(1f),
                            onClick = { onSetAllEnabled(true) }
                        ) {
                            Text(strings.enableAll)
                        }
                        OutlinedButton(
                            modifier = Modifier.weight(1f),
                            onClick = { onSetAllEnabled(false) }
                        ) {
                            Text(strings.disableAll)
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PrayerSlotCard(
    strings: AppStrings,
    language: AppLanguage,
    slot: PrayerTimeSlot,
    showJummahNote: Boolean,
    onUpdate: (PrayerTimeSlot) -> Unit
) {
    val context = LocalContext.current
    val durationPresets = if (slot.key == PrayerKey.JUMMAH) {
        listOf(30, 45, 60, 75)
    } else {
        listOf(10, 15, 20, 25, 30)
    }

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = if (slot.enabled) {
                MaterialTheme.colorScheme.surface
            } else {
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
            }
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            slot.key.label(language),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        if (slot.key.fridayOnly) {
                            AssistChip(
                                onClick = {},
                                label = {
                                    Text(
                                        strings.fridayOnlyBadge,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            )
                        }
                    }
                    if (showJummahNote) {
                        Text(
                            strings.dhuhrSkippedOnFridayNote,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Switch(
                    checked = slot.enabled,
                    onCheckedChange = { enabled ->
                        onUpdate(slot.copy(enabled = enabled))
                    }
                )
            }

            // Start (Silent) and End (Normal) Time Pickers
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    onClick = {
                        TimePickerDialog(
                            context,
                            { _, h, m ->
                                onUpdate(PrayerScheduleHelper.withStartTimeKeepingDuration(slot, h, m))
                            },
                            slot.startHour,
                            slot.startMinute,
                            false
                        ).show()
                    }
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Outlined.NotificationsOff,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(strings.silentAtLabel, style = MaterialTheme.typography.labelSmall)
                        }
                        Text(
                            ScheduleCalculator.formatTime12h(slot.startHour, slot.startMinute),
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }

                OutlinedButton(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                    onClick = {
                        TimePickerDialog(
                            context,
                            { _, h, m ->
                                onUpdate(slot.copy(endHour = h, endMinute = m))
                            },
                            slot.endHour,
                            slot.endMinute,
                            false
                        ).show()
                    }
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Outlined.NotificationsActive,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(strings.normalAtLabel, style = MaterialTheme.typography.labelSmall)
                        }
                        Text(
                            ScheduleCalculator.formatTime12h(slot.endHour, slot.endMinute),
                            fontWeight = FontWeight.Bold,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                }
            }

            // Quick duration chips (also update End Time immediately)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    strings.formatDuration(slot.durationMinutes),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.width(2.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    durationPresets.forEach { mins ->
                        FilterChip(
                            selected = slot.durationMinutes == mins,
                            onClick = { onUpdate(PrayerScheduleHelper.withDuration(slot, mins)) },
                            label = {
                                Text(
                                    "${mins}${if (language == AppLanguage.URDU) "م" else "m"}",
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}
