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

    fun scheduleDateReminder(
        reminder: com.autounmute.app.data.DateReminder,
        fromMillis: Long = System.currentTimeMillis()
    ) {
        cancelDateReminder(reminder.id)
        if (!reminder.enabled) return
        val triggerAt = com.autounmute.app.util.DateReminderCalculator
            .nextTriggerTimeMillis(reminder, fromMillis) ?: return

        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_DATE_REMINDER
            putExtra(AlarmReceiver.EXTRA_REMINDER_ID, reminder.id)
            putExtra(AlarmReceiver.EXTRA_IS_SNOOZE, false)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            com.autounmute.app.util.DateReminderCalculator.requestCodeFor(reminder.id),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        setAlarmClockOrFallback(triggerAt, pi)
    }

    fun scheduleDateReminderSnooze(
        reminderId: String,
        title: String,
        note: String,
        dateTime: String,
        triggerAtMillis: Long
    ) {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_DATE_REMINDER
            putExtra(AlarmReceiver.EXTRA_REMINDER_ID, reminderId)
            putExtra(AlarmReceiver.EXTRA_IS_SNOOZE, true)
            putExtra(AlarmReceiver.EXTRA_SNOOZE_TITLE, title)
            putExtra(AlarmReceiver.EXTRA_SNOOZE_NOTE, note)
            putExtra(AlarmReceiver.EXTRA_SNOOZE_DATETIME, dateTime)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            com.autounmute.app.util.DateReminderCalculator.snoozeRequestCodeFor(reminderId),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        setAlarmClockOrFallback(triggerAtMillis, pi)
    }

    fun cancelDateReminder(reminderId: String) {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            action = AlarmReceiver.ACTION_DATE_REMINDER
        }
        PendingIntent.getBroadcast(
            context,
            com.autounmute.app.util.DateReminderCalculator.requestCodeFor(reminderId),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )?.let {
            alarmManager.cancel(it)
            it.cancel()
        }
        PendingIntent.getBroadcast(
            context,
            com.autounmute.app.util.DateReminderCalculator.snoozeRequestCodeFor(reminderId),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )?.let {
            alarmManager.cancel(it)
            it.cancel()
        }
    }

    fun rescheduleAllDateReminders(reminders: List<com.autounmute.app.data.DateReminder>) {
        reminders.forEach { scheduleDateReminder(it) }
    }

    private fun setAlarmClockOrFallback(triggerAtMillis: Long, pendingIntent: PendingIntent) {
        val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
        try {
            if (canExact) {
                val showIntent = Intent(context, com.autounmute.app.MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                }
                val showPi = PendingIntent.getActivity(
                    context,
                    REQUEST_CODE_ALARM_CLOCK_SHOW,
                    showIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
                alarmManager.setAlarmClock(
                    AlarmManager.AlarmClockInfo(triggerAtMillis, showPi),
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
        private const val REQUEST_CODE_ALARM_CLOCK_SHOW = 1002
    }
}
