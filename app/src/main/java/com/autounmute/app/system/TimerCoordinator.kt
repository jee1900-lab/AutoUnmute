package com.autounmute.app.system

import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.autounmute.app.data.ActiveTimer
import com.autounmute.app.data.DailySchedule
import com.autounmute.app.data.HistoryEventType
import com.autounmute.app.data.PrefsStore
import com.autounmute.app.data.SilentMode
import com.autounmute.app.data.TimerSource
import com.autounmute.app.service.RingerMonitorService
import com.autounmute.app.util.ScheduleCalculator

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
        val applied = audio.applySilentMode(mode)
        if (!applied) {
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
        prefs.activeTimer = timer
        alarms.scheduleUnmuteAt(endMs)
        updateServiceNotification(timer)

        val modeText = if (mode == SilentMode.SILENT) "Silent" else "Vibrate"
        prefs.addHistory(
            HistoryEventType.MANUAL_SILENT,
            "$modeText • ${durationMinutes}m → ${ScheduleCalculator.formatTimestampClock(endMs)}"
        )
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

        prefs.addHistory(
            HistoryEventType.AUTO_DETECTED,
            "${durationMinutes}m → ${ScheduleCalculator.formatTimestampClock(endMs)}"
        )
    }

    fun restoreNormalNow(showAlert: Boolean = true): Boolean {
        val currentTimer = prefs.activeTimer
        val restoreVol = currentTimer?.restoreVolumePercent ?: prefs.defaultRestoreVolumePercent

        val restored = audio.restoreNormalMode(restoreVol)
        if (!restored) {
            prefs.addHistory(HistoryEventType.PERMISSION_MISSING, "DND access needed to unmute")
            notifications.showPermissionMissingNotification()
            return false
        }

        alarms.cancelUnmuteTimer()
        prefs.activeTimer = null
        updateServiceNotification(null)

        if (showAlert) {
            notifications.showUnmutedNotification()
        }
        prefs.addHistory(HistoryEventType.UNMUTED, ScheduleCalculator.formatTimestampClock(System.currentTimeMillis()))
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

    fun handleScheduleStart(scheduleId: String) {
        val schedule = getAllSchedules().firstOrNull { it.id == scheduleId } ?: return
        if (!schedule.enabled) return

        val now = System.currentTimeMillis()
        val endMs = ScheduleCalculator.endTimeForStart(schedule, now)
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
    }

    fun handleScheduleEnd(scheduleId: String) {
        val schedule = getAllSchedules().firstOrNull { it.id == scheduleId } ?: return
        val restored = audio.restoreNormalMode(schedule.restoreVolumePercent)
        if (!restored) {
            prefs.addHistory(HistoryEventType.PERMISSION_MISSING, schedule.name)
            notifications.showPermissionMissingNotification()
        } else {
            if (prefs.activeTimer?.scheduleId == scheduleId) {
                alarms.cancelUnmuteTimer()
                prefs.activeTimer = null
            }
            updateServiceNotification(prefs.activeTimer)
            notifications.showUnmutedNotification()
            prefs.addHistory(HistoryEventType.UNMUTED, schedule.name)
        }

        // Re-arm future occurrences
        alarms.scheduleNextFor(schedule, System.currentTimeMillis() + 60_000L)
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
    }

    fun restoreAllAfterBootOrTimeChange() {
        val now = System.currentTimeMillis()
        // 1. Re-arm active timer if still valid, or unmute immediately if missed
        val active = prefs.activeTimer
        if (active != null) {
            if (active.endTimeMillis <= now) {
                restoreNormalNow(showAlert = true)
            } else {
                alarms.scheduleUnmuteAt(active.endTimeMillis)
            }
        }

        // 2. Reschedule all daily schedules and prayer times
        alarms.rescheduleAll(getAllSchedules())

        // 3. Restart foreground monitor service if enabled
        syncMonitorServiceState()
    }

    private fun updateServiceNotification(activeTimer: ActiveTimer?) {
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
