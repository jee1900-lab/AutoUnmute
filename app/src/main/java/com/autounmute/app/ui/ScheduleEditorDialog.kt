package com.autounmute.app.ui

import android.app.TimePickerDialog
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.autounmute.app.data.DailySchedule
import com.autounmute.app.data.SilentMode
import com.autounmute.app.util.ScheduleCalculator
import java.util.Calendar
import kotlin.math.roundToInt

private val orderedDays = listOf(
    Calendar.MONDAY,
    Calendar.TUESDAY,
    Calendar.WEDNESDAY,
    Calendar.THURSDAY,
    Calendar.FRIDAY,
    Calendar.SATURDAY,
    Calendar.SUNDAY
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ScheduleEditorDialog(
    strings: AppStrings,
    existing: DailySchedule?,
    onDismiss: () -> Unit,
    onSave: (DailySchedule) -> Unit
) {
    val context = LocalContext.current
    var name by remember(existing) { mutableStateOf(existing?.name ?: "") }
    var startHour by remember(existing) { mutableIntStateOf(existing?.startHour ?: 22) }
    var startMinute by remember(existing) { mutableIntStateOf(existing?.startMinute ?: 0) }
    var endHour by remember(existing) { mutableIntStateOf(existing?.endHour ?: 6) }
    var endMinute by remember(existing) { mutableIntStateOf(existing?.endMinute ?: 30) }
    var days by remember(existing) { mutableStateOf(existing?.daysOfWeek ?: DailySchedule.ALL_DAYS) }
    var mode by remember(existing) { mutableStateOf(existing?.mode ?: SilentMode.SILENT) }
    var usePreviousVol by remember(existing) {
        mutableStateOf((existing?.restoreVolumePercent ?: -1) == -1)
    }
    var fixedVol by remember(existing) {
        mutableIntStateOf(if ((existing?.restoreVolumePercent ?: -1) in 1..100) existing!!.restoreVolumePercent else 70)
    }

    val isSameTime = startHour == endHour && startMinute == endMinute

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (existing == null) strings.addSchedule else strings.editSchedule,
                fontWeight = FontWeight.SemiBold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(strings.scheduleNameLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        strings.presetPrayer,
                        strings.presetMeeting,
                        strings.presetSleep,
                        strings.presetStudy
                    ).forEach { preset ->
                        FilterChip(
                            selected = name == preset,
                            onClick = { name = preset },
                            label = { Text(preset) }
                        )
                    }
                }

                // Start & End Time Pickers
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        modifier = Modifier.weight(1f),
                        onClick = {
                            TimePickerDialog(
                                context,
                                { _, h, m ->
                                    startHour = h
                                    startMinute = m
                                },
                                startHour,
                                startMinute,
                                false
                            ).show()
                        }
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(strings.startTimeLabel, style = MaterialTheme.typography.labelSmall)
                            Text(
                                ScheduleCalculator.formatTime12h(startHour, startMinute),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    OutlinedButton(
                        modifier = Modifier.weight(1f),
                        onClick = {
                            TimePickerDialog(
                                context,
                                { _, h, m ->
                                    endHour = h
                                    endMinute = m
                                },
                                endHour,
                                endMinute,
                                false
                            ).show()
                        }
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(strings.endTimeLabel, style = MaterialTheme.typography.labelSmall)
                            Text(
                                ScheduleCalculator.formatTime12h(endHour, endMinute),
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Repeat Days
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.daysLabel, style = MaterialTheme.typography.labelLarge)
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(onClick = { days = DailySchedule.ALL_DAYS }) {
                            Text(strings.everyDay, style = MaterialTheme.typography.labelSmall)
                        }
                        TextButton(onClick = { days = DailySchedule.WEEKDAYS }) {
                            Text(strings.weekdays, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    orderedDays.forEach { calDay ->
                        val selected = calDay in days
                        FilterChip(
                            selected = selected,
                            onClick = {
                                days = if (selected && days.size > 1) {
                                    days - calDay
                                } else {
                                    days + calDay
                                }
                            },
                            label = { Text(strings.dayShort(calDay)) }
                        )
                    }
                }

                // Mode selector
                Text(strings.targetModeLabel, style = MaterialTheme.typography.labelLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = mode == SilentMode.SILENT,
                        onClick = { mode = SilentMode.SILENT },
                        label = { Text(strings.modeSilent) }
                    )
                    FilterChip(
                        selected = mode == SilentMode.VIBRATE,
                        onClick = { mode = SilentMode.VIBRATE },
                        label = { Text(strings.modeVibrate) }
                    )
                }

                // Restore volume
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strings.restoreVolumeLabel, style = MaterialTheme.typography.labelLarge)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            if (usePreviousVol) strings.previousVolume else "$fixedVol%",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(end = 8.dp)
                        )
                        Switch(
                            checked = !usePreviousVol,
                            onCheckedChange = { usePreviousVol = !it }
                        )
                    }
                }

                if (!usePreviousVol) {
                    Slider(
                        value = fixedVol.toFloat(),
                        onValueChange = { fixedVol = (it / 5f).roundToInt() * 5 },
                        valueRange = 20f..100f
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))
            }
        },
        confirmButton = {
            Button(
                enabled = !isSameTime && days.isNotEmpty(),
                onClick = {
                    val finalName = name.trim().ifEmpty { strings.presetMeeting }
                    onSave(
                        DailySchedule(
                            id = existing?.id ?: java.util.UUID.randomUUID().toString(),
                            name = finalName,
                            startHour = startHour,
                            startMinute = startMinute,
                            endHour = endHour,
                            endMinute = endMinute,
                            daysOfWeek = days,
                            mode = mode,
                            restoreVolumePercent = if (usePreviousVol) -1 else fixedVol,
                            enabled = existing?.enabled ?: true
                        )
                    )
                }
            ) {
                Text(strings.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(strings.cancel)
            }
        }
    )
}
