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
                coordinator.restoreNormalNow(showAlert = true)
            }
            ACTION_EXTEND_15M -> {
                coordinator.extendActiveTimer(15)
            }
            ACTION_CANCEL_TIMER -> {
                coordinator.cancelTimerOnly()
            }
            ACTION_SCHEDULE_START -> {
                val scheduleId = intent.getStringExtra(EXTRA_SCHEDULE_ID) ?: return
                coordinator.handleScheduleStart(scheduleId)
            }
            ACTION_SCHEDULE_END -> {
                val scheduleId = intent.getStringExtra(EXTRA_SCHEDULE_ID) ?: return
                coordinator.handleScheduleEnd(scheduleId)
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
        const val EXTRA_SCHEDULE_ID = "extra_schedule_id"
    }
}
