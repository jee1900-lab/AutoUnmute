package com.autounmute.app.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.autounmute.app.AutoUnmuteApp

class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val coordinator = (context.applicationContext as AutoUnmuteApp).coordinator
        when (intent.action) {
            ACTION_UNMUTE_TIMER, ACTION_RESTORE_NOW -> {
                val pendingResult = goAsync()
                coordinator.restoreNormalNow(
                    showAlert = true,
                    playBeep = true,
                    onBeepFinished = { pendingResult.finish() }
                )
            }
            ACTION_EXTEND_15M -> {
                coordinator.extendActiveTimer(15)
            }
            ACTION_CANCEL_TIMER -> {
                coordinator.cancelTimerOnly()
            }
            ACTION_SCHEDULE_START -> {
                val scheduleId = intent.getStringExtra(EXTRA_SCHEDULE_ID) ?: return
                val pendingResult = goAsync()
                coordinator.handleScheduleStart(
                    scheduleId = scheduleId,
                    onComplete = { pendingResult.finish() }
                )
            }
            ACTION_SCHEDULE_END -> {
                val scheduleId = intent.getStringExtra(EXTRA_SCHEDULE_ID) ?: return
                val pendingResult = goAsync()
                coordinator.handleScheduleEnd(
                    scheduleId = scheduleId,
                    onComplete = { pendingResult.finish() }
                )
            }
            ACTION_DATE_REMINDER -> {
                val reminderId = intent.getStringExtra(EXTRA_REMINDER_ID) ?: return
                val isSnooze = intent.getBooleanExtra(EXTRA_IS_SNOOZE, false)
                val snoozeTitle = intent.getStringExtra(EXTRA_SNOOZE_TITLE)
                val snoozeNote = intent.getStringExtra(EXTRA_SNOOZE_NOTE)
                val snoozeDateTime = intent.getStringExtra(EXTRA_SNOOZE_DATETIME)
                coordinator.handleDateReminderTriggered(
                    reminderId = reminderId,
                    isSnooze = isSnooze,
                    snoozeTitle = snoozeTitle,
                    snoozeNote = snoozeNote,
                    snoozeDateTime = snoozeDateTime
                )
            }
        }
    }

    companion object {
        const val ACTION_UNMUTE_TIMER = "com.autounmute.app.ACTION_UNMUTE_TIMER"
        const val ACTION_RESTORE_NOW = "com.autounmute.app.ACTION_RESTORE_NOW"
        const val ACTION_EXTEND_15M = "com.autounmute.app.ACTION_EXTEND_15M"
        const val ACTION_CANCEL_TIMER = "com.autounmute.app.ACTION_CANCEL_TIMER"
        const val ACTION_SCHEDULE_START = "com.autounmute.app.ACTION_SCHEDULE_START"
        const val ACTION_SCHEDULE_END = "com.autounmute.app.ACTION_SCHEDULE_END"
        const val ACTION_DATE_REMINDER = "com.autounmute.app.ACTION_DATE_REMINDER"
        const val ACTION_ALARM_DISMISSED = "com.autounmute.app.ACTION_ALARM_DISMISSED"

        const val EXTRA_SCHEDULE_ID = "extra_schedule_id"
        const val EXTRA_REMINDER_ID = "extra_reminder_id"
        const val EXTRA_IS_SNOOZE = "extra_is_snooze"
        const val EXTRA_SNOOZE_TITLE = "extra_snooze_title"
        const val EXTRA_SNOOZE_NOTE = "extra_snooze_note"
        const val EXTRA_SNOOZE_DATETIME = "extra_snooze_datetime"
    }
}
