package com.autounmute.app.ui

import android.media.AudioManager
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.AccessAlarm
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DoNotDisturbOn
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.NotificationsPaused
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.autounmute.app.data.ActiveTimer
import com.autounmute.app.data.AppLanguage
import com.autounmute.app.data.AutoDetectScope
import com.autounmute.app.data.DailySchedule
import com.autounmute.app.data.DateReminder
import com.autounmute.app.data.HistoryEntry
import com.autounmute.app.data.SilentMode
import com.autounmute.app.util.DateReminderCalculator
import com.autounmute.app.util.ScheduleCalculator
import java.util.Calendar
import kotlin.math.roundToInt

data class PermissionsSnapshot(
    val hasDnd: Boolean,
    val hasNotifications: Boolean,
    val hasExactAlarm: Boolean,
    val ignoresBatteryOpt: Boolean
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TimerScreen(
    strings: AppStrings,
    nowMillis: Long,
    currentRingerMode: Int,
    activeTimer: ActiveTimer?,
    permissions: PermissionsSnapshot,
    defaultManualMinutes: Int,
    defaultSilentMode: SilentMode,
    defaultRestoreVolumePercent: Int,
    autoDetectEnabled: Boolean,
    autoDetectMinutes: Int,
    onGrantDnd: () -> Unit,
    onStartSilent: (minutes: Int, mode: SilentMode, restoreVolPercent: Int) -> Unit,
    onExtend15: () -> Unit,
    onRestoreNow: () -> Unit,
    onCancelTimer: () -> Unit,
    onToggleAutoDetect: (Boolean) -> Unit
) {
    var selectedMinutes by remember(defaultManualMinutes) { mutableIntStateOf(defaultManualMinutes) }
    var selectedMode by remember(defaultSilentMode) { mutableStateOf(defaultSilentMode) }
    var usePreviousVol by remember(defaultRestoreVolumePercent) {
        mutableStateOf(defaultRestoreVolumePercent == -1)
    }
    var fixedVolPercent by remember(defaultRestoreVolumePercent) {
        mutableIntStateOf(if (defaultRestoreVolumePercent in 1..100) defaultRestoreVolumePercent else 70)
    }

    val isTimerActive = activeTimer != null && activeTimer.endTimeMillis > nowMillis

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Permission banner when DND is missing
        if (!permissions.hasDnd) {
            item {
                Card(
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                    ),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Outlined.WarningAmber,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Text(
                                strings.dndRequiredTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                        }
                        Text(
                            strings.dndRequiredBody,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                        Button(
                            onClick = onGrantDnd,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.secondary
                            )
                        ) {
                            Text(strings.grantPermission)
                        }
                    }
                }
            }
        }

        // Current Phone Status Header Pill
        item {
            CurrentRingerStatusCard(
                strings = strings,
                currentRingerMode = currentRingerMode
            )
        }

        // Active Countdown Timer Card
        if (isTimerActive && activeTimer != null) {
            item {
                ActiveTimerCard(
                    strings = strings,
                    timer = activeTimer,
                    nowMillis = nowMillis,
                    onExtend15 = onExtend15,
                    onRestoreNow = onRestoreNow,
                    onCancelTimer = onCancelTimer
                )
            }
        }

        // Manual Temporary Silent Timer Card
        item {
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.elevatedCardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Column {
                        Text(
                            strings.tempSilentTitle,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            strings.tempSilentSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // Duration quick presets
                    Text(
                        "${strings.durationLabel}: ${strings.formatDuration(selectedMinutes)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(15, 30, 45, 60, 120).forEach { mins ->
                            FilterChip(
                                selected = selectedMinutes == mins,
                                onClick = { selectedMinutes = mins },
                                label = { Text(strings.formatDuration(mins)) }
                            )
                        }
                    }

                    Slider(
                        value = selectedMinutes.toFloat().coerceIn(5f, 240f),
                        onValueChange = {
                            selectedMinutes = ((it / 5f).roundToInt() * 5).coerceIn(5, 240)
                        },
                        valueRange = 5f..240f
                    )

                    // Mode selector
                    Text(
                        strings.targetModeLabel,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FilterChip(
                            modifier = Modifier.weight(1f),
                            selected = selectedMode == SilentMode.SILENT,
                            onClick = { selectedMode = SilentMode.SILENT },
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
                            selected = selectedMode == SilentMode.VIBRATE,
                            onClick = { selectedMode = SilentMode.VIBRATE },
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

                    // Restore volume selector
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
                                if (usePreviousVol) strings.previousVolume else "${strings.fixedVolume}: $fixedVolPercent%",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = !usePreviousVol,
                            onCheckedChange = { usePreviousVol = !it }
                        )
                    }
                    if (!usePreviousVol) {
                        Slider(
                            value = fixedVolPercent.toFloat(),
                            onValueChange = { fixedVolPercent = (it / 5f).roundToInt() * 5 },
                            valueRange = 20f..100f
                        )
                    }

                    Button(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(14.dp),
                        onClick = {
                            onStartSilent(
                                selectedMinutes,
                                selectedMode,
                                if (usePreviousVol) -1 else fixedVolPercent
                            )
                        }
                    ) {
                        Icon(Icons.Outlined.NotificationsPaused, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            strings.startSilentTimer,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }

        // Auto-detect Quick Card
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                )
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            strings.autoDetectTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            if (autoDetectEnabled) {
                                strings.autoDetectSubtitleOn(autoDetectMinutes)
                            } else {
                                strings.autoDetectSubtitleOff
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Switch(
                        checked = autoDetectEnabled,
                        onCheckedChange = onToggleAutoDetect
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun CurrentRingerStatusCard(
    strings: AppStrings,
    currentRingerMode: Int
) {
    val (label, icon, tint, bg) = when (currentRingerMode) {
        AudioManager.RINGER_MODE_SILENT -> Quad(
            strings.modeSilent,
            Icons.Outlined.NotificationsOff,
            MaterialTheme.colorScheme.secondary,
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
        )
        AudioManager.RINGER_MODE_VIBRATE -> Quad(
            strings.modeVibrate,
            Icons.Outlined.Vibration,
            MaterialTheme.colorScheme.secondary,
            MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
        )
        else -> Quad(
            strings.modeNormal,
            Icons.Outlined.NotificationsActive,
            MaterialTheme.colorScheme.primary,
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
        )
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = bg,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(tint.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(20.dp))
            }
            Text(
                label,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = tint
            )
        }
    }
}

@Composable
private fun ActiveTimerCard(
    strings: AppStrings,
    timer: ActiveTimer,
    nowMillis: Long,
    onExtend15: () -> Unit,
    onRestoreNow: () -> Unit,
    onCancelTimer: () -> Unit
) {
    val remainingMs = (timer.endTimeMillis - nowMillis).coerceAtLeast(0L)
    val totalMs = timer.totalDurationMillis.coerceAtLeast(1L)
    val targetProgress = (remainingMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(targetValue = targetProgress, label = "countdown")

    val primaryColor = MaterialTheme.colorScheme.secondary
    val trackColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.2f)

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f)
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            val sourceText = if (timer.label.isNotBlank()) {
                "${strings.sourceLabel(timer.source)} • ${timer.label}"
            } else {
                strings.sourceLabel(timer.source)
            }
            AssistChip(
                onClick = {},
                label = { Text(sourceText) },
                leadingIcon = {
                    Icon(
                        Icons.Outlined.AccessAlarm,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                }
            )

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(170.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawArc(
                        color = trackColor,
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawArc(
                        color = primaryColor,
                        startAngle = -90f,
                        sweepAngle = 360f * animatedProgress,
                        useCenter = false,
                        style = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        ScheduleCalculator.formatRemaining(remainingMs),
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        "${strings.restoresAt} ${ScheduleCalculator.formatTimestampClock(timer.endTimeMillis)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    modifier = Modifier.weight(1.3f),
                    onClick = onRestoreNow
                ) {
                    Icon(Icons.AutoMirrored.Outlined.VolumeUp, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(strings.restoreNow, maxLines = 1)
                }
                FilledTonalButton(
                    modifier = Modifier.weight(1f),
                    onClick = onExtend15
                ) {
                    Text(strings.extend15, maxLines = 1)
                }
            }

            TextButton(onClick = onCancelTimer) {
                Text(strings.cancelTimer, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SchedulesScreen(
    strings: AppStrings,
    language: AppLanguage,
    nowMillis: Long,
    showYearlySubTab: Boolean,
    onSubTabChange: (Boolean) -> Unit,
    schedules: List<DailySchedule>,
    dateReminders: List<DateReminder>,
    onAddClick: () -> Unit,
    onAddPreset: (DailySchedule) -> Unit,
    onEditClick: (DailySchedule) -> Unit,
    onToggleSchedule: (String, Boolean) -> Unit,
    onDeleteSchedule: (String) -> Unit,
    onAddDateAlarmClick: () -> Unit,
    onEditDateAlarmClick: (DateReminder) -> Unit,
    onToggleDateAlarm: (String, Boolean) -> Unit,
    onDeleteDateAlarm: (String) -> Unit
) {
    val sortedReminders = remember(dateReminders, nowMillis) {
        dateReminders.sortedBy { reminder ->
            DateReminderCalculator.nextTriggerTimeMillis(reminder, nowMillis) ?: Long.MAX_VALUE
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Segmented toggle between Daily recurring schedules & Full-Year Date Alarms
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    modifier = Modifier.weight(1f),
                    selected = !showYearlySubTab,
                    onClick = { onSubTabChange(false) },
                    leadingIcon = {
                        Icon(
                            Icons.Outlined.Schedule,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    label = {
                        Text(
                            strings.schedulesTabDaily,
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Center,
                            maxLines = 1
                        )
                    }
                )
                FilterChip(
                    modifier = Modifier.weight(1f),
                    selected = showYearlySubTab,
                    onClick = { onSubTabChange(true) },
                    leadingIcon = {
                        Icon(
                            Icons.Outlined.CalendarMonth,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    label = {
                        Text(
                            strings.schedulesTabYearly,
                            modifier = Modifier.fillMaxWidth(),
                            textAlign = TextAlign.Center,
                            maxLines = 1
                        )
                    }
                )
            }
        }

        if (!showYearlySubTab) {
            item {
                Text(
                    strings.quickPresets,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
                Spacer(modifier = Modifier.height(6.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AssistChip(
                        onClick = {
                            onAddPreset(
                                DailySchedule(
                                    name = strings.presetSleep,
                                    startHour = 23,
                                    startMinute = 0,
                                    endHour = 6,
                                    endMinute = 30,
                                    daysOfWeek = DailySchedule.ALL_DAYS,
                                    mode = SilentMode.SILENT
                                )
                            )
                        },
                        label = { Text("${strings.presetSleep} (11PM–6:30AM)") },
                        leadingIcon = { Icon(Icons.Outlined.Add, null, modifier = Modifier.size(16.dp)) }
                    )
                    AssistChip(
                        onClick = {
                            onAddPreset(
                                DailySchedule(
                                    name = strings.presetMeeting,
                                    startHour = 9,
                                    startMinute = 0,
                                    endHour = 10,
                                    endMinute = 0,
                                    daysOfWeek = DailySchedule.WEEKDAYS,
                                    mode = SilentMode.VIBRATE
                                )
                            )
                        },
                        label = { Text("${strings.presetMeeting} (9–10AM)") },
                        leadingIcon = { Icon(Icons.Outlined.Add, null, modifier = Modifier.size(16.dp)) }
                    )
                    AssistChip(
                        onClick = {
                            onAddPreset(
                                DailySchedule(
                                    name = strings.presetPrayer,
                                    startHour = 13,
                                    startMinute = 15,
                                    endHour = 13,
                                    endMinute = 45,
                                    daysOfWeek = setOf(Calendar.FRIDAY),
                                    mode = SilentMode.SILENT
                                )
                            )
                        },
                        label = { Text(strings.presetPrayer) },
                        leadingIcon = { Icon(Icons.Outlined.Add, null, modifier = Modifier.size(16.dp)) }
                    )
                }
            }

            if (schedules.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Outlined.Schedule,
                                contentDescription = null,
                                modifier = Modifier.size(48.dp),
                                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                            )
                            Text(
                                strings.emptySchedulesTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                strings.emptySchedulesBody,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Button(onClick = onAddClick) {
                                Icon(Icons.Outlined.Add, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.addSchedule)
                            }
                        }
                    }
                }
            } else {
                items(schedules, key = { it.id }) { schedule ->
                    ScheduleCard(
                        strings = strings,
                        schedule = schedule,
                        onEdit = { onEditClick(schedule) },
                        onToggle = { onToggleSchedule(schedule.id, it) },
                        onDelete = { onDeleteSchedule(schedule.id) }
                    )
                }
            }
        } else {
            if (sortedReminders.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                Icons.Outlined.Alarm,
                                contentDescription = null,
                                modifier = Modifier.size(48.dp),
                                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.7f)
                            )
                            Text(
                                strings.emptyDateAlarmsTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                strings.emptyDateAlarmsBody,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Button(onClick = onAddDateAlarmClick) {
                                Icon(Icons.Outlined.Add, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(strings.addDateAlarm)
                            }
                        }
                    }
                }
            } else {
                items(sortedReminders, key = { it.id }) { reminder ->
                    DateReminderCard(
                        strings = strings,
                        language = language,
                        nowMillis = nowMillis,
                        reminder = reminder,
                        onEdit = { onEditDateAlarmClick(reminder) },
                        onToggle = { onToggleDateAlarm(reminder.id, it) },
                        onDelete = { onDeleteDateAlarm(reminder.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun DateReminderCard(
    strings: AppStrings,
    language: AppLanguage,
    nowMillis: Long,
    reminder: DateReminder,
    onEdit: () -> Unit,
    onToggle: (Boolean) -> Unit,
    onDelete: () -> Unit
) {
    val dateTimeText = DateReminderCalculator.formatDateTime(reminder, language)
    val daysLeft = DateReminderCalculator.daysUntil(reminder, nowMillis)
    val badgeText = when {
        !reminder.enabled && !reminder.repeatYearly &&
            DateReminderCalculator.nextTriggerTimeMillis(reminder.copy(enabled = true), nowMillis) == null ->
            strings.dateAlarmExpired
        daysLeft == 0L -> strings.dateAlarmToday
        daysLeft == 1L -> strings.dateAlarmTomorrow
        daysLeft != null -> strings.dateAlarmDaysLeft(daysLeft)
        else -> null
    }

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        reminder.title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        dateTimeText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium
                    )
                }
                Switch(
                    checked = reminder.enabled,
                    onCheckedChange = onToggle
                )
            }

            if (reminder.note.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    reminder.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (badgeText != null) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                        ) {
                            Text(
                                text = badgeText,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    if (reminder.repeatYearly) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                Icons.Outlined.Repeat,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            Text(
                                strings.repeatYearlyLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
                Row {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Outlined.Edit, contentDescription = strings.editDateAlarm)
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            Icons.Outlined.DeleteOutline,
                            contentDescription = strings.deleteSchedule,
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ScheduleCard(
    strings: AppStrings,
    schedule: DailySchedule,
    onEdit: () -> Unit,
    onToggle: (Boolean) -> Unit,
    onDelete: () -> Unit
) {
    val startText = ScheduleCalculator.formatTime12h(schedule.startHour, schedule.startMinute)
    val endText = ScheduleCalculator.formatTime12h(schedule.endHour, schedule.endMinute)
    val daysText = when (schedule.daysOfWeek) {
        DailySchedule.ALL_DAYS -> strings.everyDay
        DailySchedule.WEEKDAYS -> strings.weekdays
        else -> listOf(
            Calendar.MONDAY, Calendar.TUESDAY, Calendar.WEDNESDAY,
            Calendar.THURSDAY, Calendar.FRIDAY, Calendar.SATURDAY, Calendar.SUNDAY
        ).filter { it in schedule.daysOfWeek }
            .joinToString(" • ") { strings.dayShort(it) }
    }

    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        schedule.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "$startText → $endText" + if (schedule.isOvernight) " (${strings.overnightBadge})" else "",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium
                    )
                }
                Switch(
                    checked = schedule.enabled,
                    onCheckedChange = onToggle
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        daysText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    val modeLabel = if (schedule.mode == SilentMode.SILENT) strings.modeSilent else strings.modeVibrate
                    val volLabel = if (schedule.restoreVolumePercent == -1) {
                        strings.previousVolume
                    } else {
                        "${schedule.restoreVolumePercent}%"
                    }
                    Text(
                        "$modeLabel • ${strings.restoreVolumeLabel}: $volLabel",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Outlined.Edit, contentDescription = strings.editSchedule)
                    }
                    IconButton(onClick = onDelete) {
                        Icon(
                            Icons.Outlined.DeleteOutline,
                            contentDescription = strings.deleteSchedule,
                            tint = MaterialTheme.colorScheme.error
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    strings: AppStrings,
    language: AppLanguage,
    autoDetectEnabled: Boolean,
    autoDetectMinutes: Int,
    autoDetectScope: AutoDetectScope,
    notifyOnUnmute: Boolean,
    beepOnMuteUnmute: Boolean,
    showLockscreenCountdown: Boolean,
    permissions: PermissionsSnapshot,
    history: List<HistoryEntry>,
    onLanguageChange: (AppLanguage) -> Unit,
    onToggleAutoDetect: (Boolean) -> Unit,
    onAutoDetectMinutesChange: (Int) -> Unit,
    onAutoDetectScopeChange: (AutoDetectScope) -> Unit,
    onToggleNotifyOnUnmute: (Boolean) -> Unit,
    onToggleBeepOnMuteUnmute: (Boolean) -> Unit,
    onToggleLockscreenCountdown: (Boolean) -> Unit,
    onTestMuteBeep: () -> Unit,
    onTestUnmuteBeep: () -> Unit,
    onGrantDnd: () -> Unit,
    onGrantNotifications: () -> Unit,
    onGrantExactAlarm: () -> Unit,
    onGrantBatteryOpt: () -> Unit,
    onClearHistory: () -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Beep Alerts & Lock Screen Countdown Card
        item {
            ElevatedCard(shape = RoundedCornerShape(20.dp)) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        strings.soundAndDisplayTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                strings.beepAlertsTitle,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                strings.beepAlertsSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = beepOnMuteUnmute,
                            onCheckedChange = onToggleBeepOnMuteUnmute
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            modifier = Modifier.weight(1f),
                            onClick = onTestMuteBeep
                        ) {
                            Icon(
                                Icons.AutoMirrored.Outlined.VolumeUp,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(strings.testMuteBeep, maxLines = 1, style = MaterialTheme.typography.labelMedium)
                        }
                        OutlinedButton(
                            modifier = Modifier.weight(1f),
                            onClick = onTestUnmuteBeep
                        ) {
                            Icon(
                                Icons.Outlined.NotificationsActive,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(strings.testUnmuteBeep, maxLines = 1, style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    HorizontalDivider()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                strings.lockscreenCountdownTitle,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                            Text(
                                strings.lockscreenCountdownSubtitle,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = showLockscreenCountdown,
                            onCheckedChange = onToggleLockscreenCountdown
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                Icons.Outlined.PhoneAndroid,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column {
                                Text(
                                    strings.widgetTipTitle,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    strings.widgetTipBody,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        // Auto-detect Settings
        item {
            ElevatedCard(shape = RoundedCornerShape(20.dp)) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                strings.autoDetectTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                if (autoDetectEnabled) {
                                    strings.autoDetectSubtitleOn(autoDetectMinutes)
                                } else {
                                    strings.autoDetectSubtitleOff
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(checked = autoDetectEnabled, onCheckedChange = onToggleAutoDetect)
                    }

                    HorizontalDivider()

                    Text(
                        "${strings.durationLabel}: ${strings.formatDuration(autoDetectMinutes)}",
                        style = MaterialTheme.typography.labelLarge
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(15, 30, 45, 60, 90, 120).forEach { mins ->
                            FilterChip(
                                selected = autoDetectMinutes == mins,
                                onClick = { onAutoDetectMinutesChange(mins) },
                                label = { Text(strings.formatDuration(mins)) }
                            )
                        }
                    }

                    Text(strings.autoDetectScopeLabel, style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = autoDetectScope == AutoDetectScope.SILENT_ONLY,
                            onClick = { onAutoDetectScopeChange(AutoDetectScope.SILENT_ONLY) },
                            label = { Text(strings.scopeSilentOnly) }
                        )
                        FilterChip(
                            selected = autoDetectScope == AutoDetectScope.SILENT_AND_VIBRATE,
                            onClick = { onAutoDetectScopeChange(AutoDetectScope.SILENT_AND_VIBRATE) },
                            label = { Text(strings.scopeSilentAndVibrate) }
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(strings.notifyOnUnmute, style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = notifyOnUnmute, onCheckedChange = onToggleNotifyOnUnmute)
                    }
                }
            }
        }

        // Permissions Checklist
        item {
            ElevatedCard(shape = RoundedCornerShape(20.dp)) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        strings.permissionsTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    PermissionRow(
                        icon = Icons.Outlined.DoNotDisturbOn,
                        label = strings.permDnd,
                        granted = permissions.hasDnd,
                        strings = strings,
                        onAction = onGrantDnd
                    )
                    PermissionRow(
                        icon = Icons.Outlined.NotificationsActive,
                        label = strings.permNotifications,
                        granted = permissions.hasNotifications,
                        strings = strings,
                        onAction = onGrantNotifications
                    )
                    PermissionRow(
                        icon = Icons.Outlined.AccessAlarm,
                        label = strings.permExactAlarm,
                        granted = permissions.hasExactAlarm,
                        strings = strings,
                        onAction = onGrantExactAlarm
                    )
                    PermissionRow(
                        icon = Icons.Outlined.BatteryChargingFull,
                        label = strings.permBattery,
                        granted = permissions.ignoresBatteryOpt,
                        strings = strings,
                        onAction = onGrantBatteryOpt
                    )
                }
            }
        }

        // Language selector
        item {
            ElevatedCard(shape = RoundedCornerShape(20.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Outlined.Language, contentDescription = null)
                        Text(
                            strings.languageTitle,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = language == AppLanguage.URDU,
                            onClick = { onLanguageChange(AppLanguage.URDU) },
                            label = { Text("اردو") }
                        )
                        FilterChip(
                            selected = language == AppLanguage.ENGLISH,
                            onClick = { onLanguageChange(AppLanguage.ENGLISH) },
                            label = { Text("English") }
                        )
                    }
                }
            }
        }

        // Recent Activity History
        item {
            ElevatedCard(shape = RoundedCornerShape(20.dp)) {
                Column(
                    modifier = Modifier.padding(16.dp),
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
                            Icon(Icons.Outlined.History, contentDescription = null)
                            Text(
                                strings.activityTitle,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (history.isNotEmpty()) {
                            TextButton(onClick = onClearHistory) {
                                Text(strings.clearActivity)
                            }
                        }
                    }

                    if (history.isEmpty()) {
                        Text(
                            strings.noActivityYet,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        history.take(10).forEachIndexed { idx, entry ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        strings.historyLabel(entry.eventType),
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.Medium
                                    )
                                    if (entry.detail.isNotBlank()) {
                                        Text(
                                            entry.detail,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Text(
                                    ScheduleCalculator.formatTimestampClock(entry.timestampMillis),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (idx < history.take(10).lastIndex) {
                                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun PermissionRow(
    icon: ImageVector,
    label: String,
    granted: Boolean,
    strings: AppStrings,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (granted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.secondary
            )
            Text(label, style = MaterialTheme.typography.bodyMedium)
        }
        if (granted) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    Icons.Outlined.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    strings.granted,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
        } else {
            OutlinedButton(
                onClick = onAction,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp)
            ) {
                Text(strings.grantPermission, style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
