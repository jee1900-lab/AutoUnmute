package com.autounmute.app.system

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.autounmute.app.data.DailySchedule
import com.autounmute.app.receiver.AlarmReceiver
import com.autounmute.app.util.ScheduleCalculator

class AlarmScheduler(private val context: Context) {

    private val alarmManager =
        context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun scheduleUnmuteAt(triggerAtMillis: Long) {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_UNMUTE_TIMER
        }
        val pi = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_UNMUTE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        setExactOrFallback(triggerAtMillis, pi)
    }

    fun cancelUnmuteTimer() {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_UNMUTE_TIMER
        }
        val pi = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_UNMUTE,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) {
            alarmManager.cancel(pi)
            pi.cancel()
        }
    }

    fun scheduleNextFor(schedule: DailySchedule, fromMillis: Long = System.currentTimeMillis()) {
        cancelSchedule(schedule.id)
        if (!schedule.enabled || schedule.daysOfWeek.isEmpty()) return

        val nextStart = ScheduleCalculator.nextStartTimeMillis(schedule, fromMillis)
        if (nextStart != null) {
            val startIntent = Intent(context, AlarmReceiver::class.java).apply {
                action = AlarmReceiver.ACTION_SCHEDULE_START
                putExtra(AlarmReceiver.EXTRA_SCHEDULE_ID, schedule.id)
            }
            val startPi = PendingIntent.getBroadcast(
                context,
                ScheduleCalculator.scheduleRequestCodeStart(schedule.id),
                startIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            setExactOrFallback(nextStart, startPi)
        }

        val nextEnd = ScheduleCalculator.nextEndTimeMillis(schedule, fromMillis)
        if (nextEnd != null) {
            val endIntent = Intent(context, AlarmReceiver::class.java).apply {
                action = AlarmReceiver.ACTION_SCHEDULE_END
                putExtra(AlarmReceiver.EXTRA_SCHEDULE_ID, schedule.id)
            }
            val endPi = PendingIntent.getBroadcast(
                context,
                ScheduleCalculator.scheduleRequestCodeEnd(schedule.id),
                endIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            setExactOrFallback(nextEnd, endPi)
        }
    }

    fun cancelSchedule(scheduleId: String) {
        val startIntent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_SCHEDULE_START
        }
        PendingIntent.getBroadcast(
            context,
            ScheduleCalculator.scheduleRequestCodeStart(scheduleId),
            startIntent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )?.let {
            alarmManager.cancel(it)
            it.cancel()
        }

        val endIntent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_SCHEDULE_END
        }
        PendingIntent.getBroadcast(
            context,
            ScheduleCalculator.scheduleRequestCodeEnd(scheduleId),
            endIntent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )?.let {
            alarmManager.cancel(it)
            it.cancel()
        }
    }

    fun rescheduleAll(schedules: List<DailySchedule>) {
        schedules.forEach { scheduleNextFor(it) }
    }

    private fun setExactOrFallback(triggerAtMillis: Long, pendingIntent: PendingIntent) {
        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
        try {
            if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAtMillis,
                    pendingIntent
                )
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }
    }

    companion object {
        private const val REQUEST_CODE_UNMUTE = 1001
    }
}
