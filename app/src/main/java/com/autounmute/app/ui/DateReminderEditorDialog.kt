package com.autounmute.app.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.padding
import com.autounmute.app.data.AppLanguage
import com.autounmute.app.data.DateReminder
import com.autounmute.app.util.DateReminderCalculator
import com.autounmute.app.util.ScheduleCalculator
import java.util.Calendar
import java.util.UUID

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DateReminderEditorDialog(
    strings: AppStrings,
    language: AppLanguage,
    existing: DateReminder?,
    onDismiss: () -> Unit,
    onSave: (DateReminder) -> Unit
) {
    val context = LocalContext.current
    val initialCal = remember {
        Calendar.getInstance().apply {
            add(Calendar.DAY_OF_YEAR, 1)
            set(Calendar.HOUR_OF_DAY, 9)
            set(Calendar.MINUTE, 0)
        }
    }

    var title by remember(existing) { mutableStateOf(existing?.title ?: "") }
    var note by remember(existing) { mutableStateOf(existing?.note ?: "") }
    var year by remember(existing) {
        mutableIntStateOf(existing?.year ?: initialCal.get(Calendar.YEAR))
    }
    var month by remember(existing) {
        mutableIntStateOf(existing?.month ?: (initialCal.get(Calendar.MONTH) + 1))
    }
    var day by remember(existing) {
        mutableIntStateOf(existing?.day ?: initialCal.get(Calendar.DAY_OF_MONTH))
    }
    var hour by remember(existing) {
        mutableIntStateOf(existing?.hour ?: initialCal.get(Calendar.HOUR_OF_DAY))
    }
    var minute by remember(existing) {
        mutableIntStateOf(existing?.minute ?: initialCal.get(Calendar.MINUTE))
    }
    var repeatYearly by remember(existing) { mutableStateOf(existing?.repeatYearly ?: false) }
    var alsoSilence by remember(existing) { mutableStateOf(existing?.alsoSilence ?: false) }
    var silenceMinutes by remember(existing) { mutableIntStateOf(existing?.silenceMinutes ?: 30) }

    val previewReminder = DateReminder(
        id = existing?.id ?: "preview",
        title = title,
        note = note,
        year = year,
        month = month,
        day = day,
        hour = hour,
        minute = minute,
        repeatYearly = repeatYearly,
        alsoSilence = alsoSilence,
        silenceMinutes = silenceMinutes,
        enabled = true
    )
    val now = System.currentTimeMillis()
    val daysLeft = DateReminderCalculator.daysUntil(previewReminder, now)
    val isInPast = !repeatYearly && DateReminderCalculator.nextTriggerTimeMillis(previewReminder, now) == null

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (existing == null) strings.addDateAlarm else strings.editDateAlarm,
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
                    value = title,
                    onValueChange = { title = it },
                    label = { Text(strings.dateAlarmTitleLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(
                        strings.presetMeeting,
                        strings.presetDoctor,
                        strings.presetBill,
                        strings.presetAnniversary,
                        strings.presetEvent
                    ).forEach { preset ->
                        FilterChip(
                            selected = title == preset,
                            onClick = { title = preset },
                            label = { Text(preset) }
                        )
                    }
                }

                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text(strings.dateAlarmNoteLabel) },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )

                // Date (Day / Month / Year up to 2100) & Time Pickers
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        modifier = Modifier.weight(1.25f),
                        onClick = {
                            val picker = DatePickerDialog(
                                context,
                                { _, selectedYear, selectedMonthZeroBased, selectedDay ->
                                    year = selectedYear
                                    month = selectedMonthZeroBased + 1
                                    day = selectedDay
                                },
                                year,
                                month - 1,
                                day
                            )
                            val maxCal = Calendar.getInstance().apply {
                                set(2100, Calendar.DECEMBER, 31, 23, 59)
                            }
                            picker.datePicker.maxDate = maxCal.timeInMillis
                            picker.show()
                        }
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.CalendarMonth,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(strings.pickDateLabel, style = MaterialTheme.typography.labelSmall)
                            }
                            Text(
                                DateReminderCalculator.formatDate(year, month, day, language),
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }

                    OutlinedButton(
                        modifier = Modifier.weight(1f),
                        onClick = {
                            TimePickerDialog(
                                context,
                                { _, h, m ->
                                    hour = h
                                    minute = m
                                },
                                hour,
                                minute,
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
                                    Icons.Outlined.Schedule,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(strings.pickTimeLabel, style = MaterialTheme.typography.labelSmall)
                            }
                            Text(
                                ScheduleCalculator.formatTime12h(hour, minute),
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }

                // Live countdown / alarm bell preview pill
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isInPast) {
                        MaterialTheme.colorScheme.errorContainer
                    } else {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            Icons.Outlined.Alarm,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                            tint = if (isInPast) {
                                MaterialTheme.colorScheme.onErrorContainer
                            } else {
                                MaterialTheme.colorScheme.primary
                            }
                        )
                        Text(
                            text = when {
                                isInPast -> strings.dateAlarmPastWarning
                                daysLeft == 0L -> "${strings.dateAlarmToday} • ${strings.dateAlarmBellHint}"
                                daysLeft == 1L -> "${strings.dateAlarmTomorrow} • ${strings.dateAlarmBellHint}"
                                daysLeft != null -> "${strings.dateAlarmDaysLeft(daysLeft)} • ${strings.dateAlarmBellHint}"
                                else -> strings.dateAlarmBellHint
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isInPast) {
                                MaterialTheme.colorScheme.onErrorContainer
                            } else {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            }
                        )
                    }
                }

                // Repeat yearly toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings.repeatYearlyLabel, style = MaterialTheme.typography.labelLarge)
                        Text(
                            strings.repeatYearlySubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = repeatYearly,
                        onCheckedChange = { repeatYearly = it }
                    )
                }

                // Optional: also silence phone when alarm rings
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings.alsoSilenceLabel, style = MaterialTheme.typography.labelLarge)
                        Text(
                            strings.alsoSilenceSubtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Switch(
                        checked = alsoSilence,
                        onCheckedChange = { alsoSilence = it }
                    )
                }

                if (alsoSilence) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(15, 30, 45, 60).forEach { mins ->
                            FilterChip(
                                selected = silenceMinutes == mins,
                                onClick = { silenceMinutes = mins },
                                label = { Text(strings.formatDuration(mins)) }
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))
            }
        },
        confirmButton = {
            Button(
                enabled = !isInPast,
                onClick = {
                    val finalTitle = title.trim().ifEmpty { strings.presetEvent }
                    onSave(
                        DateReminder(
                            id = existing?.id ?: UUID.randomUUID().toString(),
                            title = finalTitle,
                            note = note.trim(),
                            year = year,
                            month = month,
                            day = day,
                            hour = hour,
                            minute = minute,
                            repeatYearly = repeatYearly,
                            alsoSilence = alsoSilence,
                            silenceMinutes = silenceMinutes,
                            enabled = true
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
