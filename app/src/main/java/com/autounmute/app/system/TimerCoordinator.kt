package com.autounmute.app.system

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.autounmute.app.data.ActiveTimer
import com.autounmute.app.data.DailySchedule
import com.autounmute.app.data.DateReminder
import com.autounmute.app.data.HistoryEventType
import com.autounmute.app.data.PrefsStore
import com.autounmute.app.data.SilentMode
import com.autounmute.app.data.TimerSource
import com.autounmute.app.service.AlarmBellService
import com.autounmute.app.service.RingerMonitorService
import com.autounmute.app.util.DateReminderCalculator
import com.autounmute.app.util.ScheduleCalculator
import com.autounmute.app.widget.TimerWidgetProvider

/**
 * Single coordinator uniting AudioController, AlarmScheduler, NotificationHelper, and PrefsStore.
 */
class TimerCoordinator(private val context: Context) {

    val prefs = PrefsStore(context)
    val audio = AudioController(context, prefs)
    val alarms = AlarmScheduler(context)
    val notifications = NotificationHelper(context, prefs)

    fun startManualSilent(
        durationMinutes: Int,
        mode: SilentMode,
        restoreVolumePercent: Int,
        source: TimerSource = TimerSource.MANUAL,
        label: String = ""
    ): Boolean {
        if (mode == SilentMode.SILENT && !audio.hasDndAccess()) {
            prefs.addHistory(HistoryEventType.PERMISSION_MISSING, "DND access needed")
            notifications.showPermissionMissingNotification()
            return false
        }

        val durationMs = durationMinutes.coerceAtLeast(1) * 60_000L
        val endMs = System.currentTimeMillis() + durationMs
        val timer = ActiveTimer(
            endTimeMillis = endMs,
            totalDurationMillis = durationMs,
            source = source,
            targetMode = mode,
            restoreVolumePercent = restoreVolumePercent,
            label = label
        )

        // Pre-mark app-initiated change so the monitor service won't treat it as manual silence
        prefs.lastAppInitiatedChangeMillis = System.currentTimeMillis() + 1500L
        prefs.activeTimer = timer
        alarms.scheduleUnmuteAt(endMs)
        updateServiceNotification(timer)

        val modeText = if (mode == SilentMode.SILENT) "Silent" else "Vibrate"
        prefs.addHistory(
            HistoryEventType.MANUAL_SILENT,
            "$modeText • ${durationMinutes}m → ${ScheduleCalculator.formatTimestampClock(endMs)}"
        )

        // Play 3 crisp mute beeps BEFORE silencing so they are clearly audible
        BeepPlayer.playMuteBeeps(context, prefs.beepOnMuteUnmute) {
            val applied = audio.applySilentMode(mode)
            if (!applied) {
                prefs.addHistory(HistoryEventType.PERMISSION_MISSING, "DND access needed")
                notifications.showPermissionMissingNotification()
            }
        }
        return true
    }

    fun startAutoDetectedTimer() {
        if (!prefs.autoDetectEnabled) return
        val existing = prefs.activeTimer
        if (existing != null &&
            existing.endTimeMillis > System.currentTimeMillis() &&
            existing.source == TimerSource.SCHEDULE
        ) {
            // Respect active daily schedule over auto-detect default duration
            return
        }

        val durationMinutes = prefs.autoDetectDurationMinutes
        val durationMs = durationMinutes * 60_000L
        val endMs = System.currentTimeMillis() + durationMs
        val mode = if (audio.getCurrentRingerMode() == android.media.AudioManager.RINGER_MODE_VIBRATE) {
            SilentMode.VIBRATE
        } else {
            SilentMode.SILENT
        }
        val timer = ActiveTimer(
            endTimeMillis = endMs,
            totalDurationMillis = durationMs,
            source = TimerSource.AUTO_DETECT,
            targetMode = mode,
            restoreVolumePercent = prefs.defaultRestoreVolumePercent
        )
        prefs.activeTimer = timer
        alarms.scheduleUnmuteAt(endMs)
        updateServiceNotification(timer)

        // Confirmation 3-beep cue via alarm stream so it's audible even after manual mute
        BeepPlayer.playMuteBeeps(context, prefs.beepOnMuteUnmute)

        prefs.addHistory(
            HistoryEventType.AUTO_DETECTED,
            "${durationMinutes}m → ${ScheduleCalculator.formatTimestampClock(endMs)}"
        )
    }

    fun restoreNormalNow(
        showAlert: Boolean = true,
        playBeep: Boolean = true,
        onBeepFinished: () -> Unit = {}
    ): Boolean {
        val currentTimer = prefs.activeTimer
        val restoreVol = currentTimer?.restoreVolumePercent ?: prefs.defaultRestoreVolumePercent

        val restored = audio.restoreNormalMode(restoreVol)
        if (!restored) {
            prefs.addHistory(HistoryEventType.PERMISSION_MISSING, "DND access needed to unmute")
            notifications.showPermissionMissingNotification()
            onBeepFinished()
            return false
        }

        alarms.cancelUnmuteTimer()
        prefs.activeTimer = null
        updateServiceNotification(null)

        if (showAlert) {
            notifications.showUnmutedNotification()
        }
        prefs.addHistory(HistoryEventType.UNMUTED, ScheduleCalculator.formatTimestampClock(System.currentTimeMillis()))

        if (playBeep) {
            BeepPlayer.playUnmuteBeeps(context, prefs.beepOnMuteUnmute, onBeepFinished)
        } else {
            onBeepFinished()
        }
        return true
    }

    fun extendActiveTimer(extraMinutes: Int = 15) {
        val current = prefs.activeTimer ?: return
        val now = System.currentTimeMillis()
        val baseEnd = current.endTimeMillis.coerceAtLeast(now)
        val extraMs = extraMinutes * 60_000L
        val newEnd = baseEnd + extraMs
        val updated = current.copy(
            endTimeMillis = newEnd,
            totalDurationMillis = (current.totalDurationMillis + extraMs).coerceAtLeast(newEnd - now)
        )
        prefs.activeTimer = updated
        alarms.scheduleUnmuteAt(newEnd)
        updateServiceNotification(updated)
        prefs.addHistory(
            HistoryEventType.EXTENDED,
            "+${extraMinutes}m → ${ScheduleCalculator.formatTimestampClock(newEnd)}"
        )
    }

    /**
     * Cancels the countdown without changing the current phone ringer mode.
     */
    fun cancelTimerOnly() {
        alarms.cancelUnmuteTimer()
        prefs.activeTimer = null
        updateServiceNotification(null)
        prefs.addHistory(HistoryEventType.CANCELLED)
    }

    fun clearTimerIfUserUnmutedManually() {
        val current = prefs.activeTimer ?: return
        if (current.endTimeMillis > System.currentTimeMillis()) {
            alarms.cancelUnmuteTimer()
            prefs.activeTimer = null
            updateServiceNotification(null)
        }
    }

    // ---- Daily Schedules ----
    fun upsertSchedule(schedule: DailySchedule) {
        val list = prefs.getSchedules().toMutableList()
        val index = list.indexOfFirst { it.id == schedule.id }
        if (index >= 0) {
            list[index] = schedule
        } else {
            list.add(schedule)
        }
        prefs.saveSchedules(list)
        if (schedule.enabled) {
            alarms.scheduleNextFor(schedule)
        } else {
            alarms.cancelSchedule(schedule.id)
        }
    }

    fun toggleSchedule(scheduleId: String, enabled: Boolean) {
        val list = prefs.getSchedules().toMutableList()
        val index = list.indexOfFirst { it.id == scheduleId }
        if (index < 0) return
        val updated = list[index].copy(enabled = enabled)
        list[index] = updated
        prefs.saveSchedules(list)
        if (enabled) {
            alarms.scheduleNextFor(updated)
        } else {
            alarms.cancelSchedule(updated.id)
            if (prefs.activeTimer?.scheduleId == scheduleId) {
                cancelTimerOnly()
            }
        }
    }

    fun deleteSchedule(scheduleId: String) {
        val list = prefs.getSchedules().filterNot { it.id == scheduleId }
        prefs.saveSchedules(list)
        alarms.cancelSchedule(scheduleId)
        if (prefs.activeTimer?.scheduleId == scheduleId) {
            cancelTimerOnly()
        }
    }

    fun getAllSchedules(): List<DailySchedule> {
        val prayerSchedules = com.autounmute.app.util.PrayerScheduleHelper.toDailySchedules(
            slots = prefs.getPrayerSlots(),
            mode = prefs.prayerMode,
            restoreVolumePercent = prefs.prayerRestoreVolumePercent,
            language = prefs.language
        )
        return prefs.getSchedules() + prayerSchedules
    }

    fun reschedulePrayerTimes() {
        val prayerSchedules = com.autounmute.app.util.PrayerScheduleHelper.toDailySchedules(
            slots = prefs.getPrayerSlots(),
            mode = prefs.prayerMode,
            restoreVolumePercent = prefs.prayerRestoreVolumePercent,
            language = prefs.language
        )
        prayerSchedules.forEach { schedule ->
            if (schedule.enabled) {
                alarms.scheduleNextFor(schedule)
            } else {
                alarms.cancelSchedule(schedule.id)
                if (prefs.activeTimer?.scheduleId == schedule.id) {
                    cancelTimerOnly()
                }
            }
        }
    }

    fun updatePrayerSlot(updated: com.autounmute.app.util.PrayerTimeSlot) {
        val slots = prefs.getPrayerSlots().map {
            if (it.key == updated.key) updated else it
        }
        prefs.savePrayerSlots(slots)
        reschedulePrayerTimes()
    }

    fun setAllPrayersEnabled(enabled: Boolean) {
        val slots = prefs.getPrayerSlots().map { it.copy(enabled = enabled) }
        prefs.savePrayerSlots(slots)
        reschedulePrayerTimes()
    }

    fun updatePrayerMode(mode: SilentMode) {
        prefs.prayerMode = mode
        reschedulePrayerTimes()
    }

    fun updatePrayerRestoreVolume(volumePercent: Int) {
        prefs.prayerRestoreVolumePercent = volumePercent
        reschedulePrayerTimes()
    }

    fun handleScheduleStart(scheduleId: String, onComplete: () -> Unit = {}) {
        val schedule = getAllSchedules().firstOrNull { it.id == scheduleId } ?: run {
            onComplete()
            return
        }
        if (!schedule.enabled) {
            onComplete()
            return
        }

        val now = System.currentTimeMillis()
        val endMs = ScheduleCalculator.endTimeForStart(schedule, now)

        if (schedule.mode == SilentMode.SILENT && !audio.hasDndAccess()) {
            prefs.addHistory(HistoryEventType.PERMISSION_MISSING, schedule.name)
            notifications.showPermissionMissingNotification()
            alarms.scheduleNextFor(schedule, now + 60_000L)
            onComplete()
            return
        }

        // Pre-mark app-initiated change so monitor service won't treat it as manual silence
        prefs.lastAppInitiatedChangeMillis = System.currentTimeMillis() + 1500L

        BeepPlayer.playMuteBeeps(context, prefs.beepOnMuteUnmute) {
            val applied = audio.applySilentMode(schedule.mode)
            if (!applied) {
                prefs.addHistory(HistoryEventType.PERMISSION_MISSING, schedule.name)
                notifications.showPermissionMissingNotification()
            } else {
                val timer = ActiveTimer(
                    endTimeMillis = endMs,
                    totalDurationMillis = (endMs - now).coerceAtLeast(60_000L),
                    source = TimerSource.SCHEDULE,
                    targetMode = schedule.mode,
                    restoreVolumePercent = schedule.restoreVolumePercent,
                    scheduleId = schedule.id,
                    label = schedule.name
                )
                prefs.activeTimer = timer
                updateServiceNotification(timer)
                prefs.addHistory(
                    HistoryEventType.SCHEDULE_STARTED,
                    "${schedule.name} → ${ScheduleCalculator.formatTimestampClock(endMs)}"
                )
            }

            // Re-arm the next occurrence of start & end alarms
            alarms.scheduleNextFor(schedule, now + 60_000L)
            onComplete()
        }
    }

    fun handleScheduleEnd(scheduleId: String, onComplete: () -> Unit = {}) {
        val schedule = getAllSchedules().firstOrNull { it.id == scheduleId } ?: run {
            onComplete()
            return
        }
        val restored = audio.restoreNormalMode(schedule.restoreVolumePercent)
        if (!restored) {
            prefs.addHistory(HistoryEventType.PERMISSION_MISSING, schedule.name)
            notifications.showPermissionMissingNotification()
            alarms.scheduleNextFor(schedule, System.currentTimeMillis() + 60_000L)
            onComplete()
            return
        }

        if (prefs.activeTimer?.scheduleId == scheduleId) {
            alarms.cancelUnmuteTimer()
            prefs.activeTimer = null
        }
        updateServiceNotification(prefs.activeTimer)
        notifications.showUnmutedNotification()
        prefs.addHistory(HistoryEventType.UNMUTED, schedule.name)

        // Re-arm future occurrences
        alarms.scheduleNextFor(schedule, System.currentTimeMillis() + 60_000L)

        BeepPlayer.playUnmuteBeeps(context, prefs.beepOnMuteUnmute, onComplete)
    }

    // ---- Full-Year Date Reminders (Alarm Bell) ----
    fun upsertDateReminder(reminder: DateReminder) {
        val list = prefs.getDateReminders().toMutableList()
        val index = list.indexOfFirst { it.id == reminder.id }
        if (index >= 0) {
            list[index] = reminder
        } else {
            list.add(reminder)
        }
        prefs.saveDateReminders(list)
        if (reminder.enabled) {
            alarms.scheduleDateReminder(reminder)
        } else {
            alarms.cancelDateReminder(reminder.id)
        }
    }

    fun toggleDateReminder(reminderId: String, enabled: Boolean) {
        val list = prefs.getDateReminders().toMutableList()
        val index = list.indexOfFirst { it.id == reminderId }
        if (index < 0) return
        val updated = list[index].copy(enabled = enabled)
        list[index] = updated
        prefs.saveDateReminders(list)
        if (enabled) {
            alarms.scheduleDateReminder(updated)
        } else {
            alarms.cancelDateReminder(reminderId)
        }
    }

    fun deleteDateReminder(reminderId: String) {
        val list = prefs.getDateReminders().filterNot { it.id == reminderId }
        prefs.saveDateReminders(list)
        alarms.cancelDateReminder(reminderId)
    }

    fun handleDateReminderTriggered(
        reminderId: String,
        isSnooze: Boolean = false,
        snoozeTitle: String? = null,
        snoozeNote: String? = null,
        snoozeDateTime: String? = null
    ) {
        val reminder = prefs.getDateReminders().firstOrNull { it.id == reminderId }
        val title = snoozeTitle ?: reminder?.title ?: ""
        val note = snoozeNote ?: reminder?.note ?: ""
        val dateTime = snoozeDateTime ?: reminder?.let {
            DateReminderCalculator.formatDateTime(it, prefs.language)
        }.orEmpty()

        // Start alarm bell ringing foreground service + full-screen alarm screen
        val bellIntent = Intent(context, AlarmBellService::class.java).apply {
            action = AlarmBellService.ACTION_START
            putExtra(AlarmBellService.EXTRA_REMINDER_ID, reminderId)
            putExtra(AlarmBellService.EXTRA_TITLE, title)
            putExtra(AlarmBellService.EXTRA_NOTE, note)
            putExtra(AlarmBellService.EXTRA_DATE_TIME, dateTime)
        }
        runCatching {
            ContextCompat.startForegroundService(context, bellIntent)
        }

        prefs.addHistory(
            HistoryEventType.DATE_ALARM_TRIGGERED,
            if (dateTime.isNotBlank()) "$title • $dateTime" else title
        )

        if (!isSnooze && reminder != null) {
            if (reminder.alsoSilence) {
                startManualSilent(
                    durationMinutes = reminder.silenceMinutes.coerceAtLeast(5),
                    mode = prefs.defaultSilentMode,
                    restoreVolumePercent = prefs.defaultRestoreVolumePercent,
                    source = TimerSource.SCHEDULE,
                    label = reminder.title
                )
            }
            if (reminder.repeatYearly) {
                // Re-arm for next year (handles leap years like Feb 29)
                alarms.scheduleDateReminder(reminder, System.currentTimeMillis() + 60_000L)
            } else {
                // One-time date alarm completed -> disable cleanly
                toggleDateReminder(reminder.id, false)
            }
        }
    }

    fun snoozeDateReminder(
        reminderId: String,
        title: String,
        note: String,
        dateTime: String,
        minutes: Int = 10
    ) {
        val triggerAt = System.currentTimeMillis() + minutes * 60_000L
        alarms.scheduleDateReminderSnooze(reminderId, title, note, dateTime, triggerAt)
        prefs.addHistory(
            HistoryEventType.DATE_ALARM_SNOOZED,
            "$title • +${minutes}m"
        )
    }

    fun syncMonitorServiceState() {
        val shouldRun = prefs.autoDetectEnabled ||
            (prefs.activeTimer?.let { it.endTimeMillis > System.currentTimeMillis() } == true)

        val intent = Intent(context, RingerMonitorService::class.java)
        if (shouldRun) {
            runCatching {
                ContextCompat.startForegroundService(context, intent)
            }
        } else {
            runCatching {
                context.stopService(intent)
            }
        }
        TimerWidgetProvider.updateAllWidgets(context)
    }

    fun refreshTimerNotificationAndWidget() {
        updateServiceNotification(prefs.activeTimer)
    }

    fun restoreAllAfterBootOrTimeChange() {
        val now = System.currentTimeMillis()
        // 1. Re-arm active timer if still valid, or unmute immediately if missed
        val active = prefs.activeTimer
        if (active != null) {
            if (active.endTimeMillis <= now) {
                restoreNormalNow(showAlert = true, playBeep = true)
            } else {
                alarms.scheduleUnmuteAt(active.endTimeMillis)
            }
        }

        // 2. Reschedule all daily schedules and prayer times
        alarms.rescheduleAll(getAllSchedules())

        // 3. Reschedule all full-year date reminder alarms
        alarms.rescheduleAllDateReminders(prefs.getDateReminders())

        // 4. Restart foreground monitor service & refresh widget
        syncMonitorServiceState()
    }

    private fun updateServiceNotification(activeTimer: ActiveTimer?) {
        TimerWidgetProvider.updateAllWidgets(context)
        if (prefs.autoDetectEnabled || activeTimer != null) {
            syncMonitorServiceState()
            val intent = Intent(context, RingerMonitorService::class.java).apply {
                action = RingerMonitorService.ACTION_REFRESH_NOTIFICATION
            }
            runCatching {
                ContextCompat.startForegroundService(context, intent)
            }
        } else {
            notifications.updateTimerNotification(null)
        }
    }
}
