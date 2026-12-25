package com.autounmute.app.util

import com.autounmute.app.data.DailySchedule
import java.util.Calendar
import java.util.Locale

object ScheduleCalculator {

    /**
     * Returns the next timestamp (strictly > [fromMillis]) when [schedule] should start silencing.
     * Returns null if disabled or no days selected or start == end.
     */
    fun nextStartTimeMillis(schedule: DailySchedule, fromMillis: Long): Long? {
        if (!schedule.enabled || schedule.daysOfWeek.isEmpty()) return null
        if (schedule.startHour == schedule.endHour && schedule.startMinute == schedule.endMinute) {
            return null
        }

        val candidate = Calendar.getInstance().apply {
            timeInMillis = fromMillis
            set(Calendar.HOUR_OF_DAY, schedule.startHour)
            set(Calendar.MINUTE, schedule.startMinute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        for (offset in 0..7) {
            val check = candidate.clone() as Calendar
            check.add(Calendar.DAY_OF_YEAR, offset)
            val day = check.get(Calendar.DAY_OF_WEEK)
            if (day in schedule.daysOfWeek && check.timeInMillis > fromMillis) {
                return check.timeInMillis
            }
        }
        return null
    }

    /**
     * Returns the next timestamp (strictly > [fromMillis]) when [schedule] should end and unmute.
     * Handles overnight ranges where the end time belongs to the day after a scheduled start day.
     */
    fun nextEndTimeMillis(schedule: DailySchedule, fromMillis: Long): Long? {
        if (!schedule.enabled || schedule.daysOfWeek.isEmpty()) return null
        if (schedule.startHour == schedule.endHour && schedule.startMinute == schedule.endMinute) {
            return null
        }

        val base = Calendar.getInstance().apply {
            timeInMillis = fromMillis
            set(Calendar.HOUR_OF_DAY, schedule.endHour)
            set(Calendar.MINUTE, schedule.endMinute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }

        for (offset in 0..8) {
            val endCal = base.clone() as Calendar
            endCal.add(Calendar.DAY_OF_YEAR, offset)
            if (endCal.timeInMillis <= fromMillis) continue

            val startDayCal = endCal.clone() as Calendar
            if (schedule.isOvernight) {
                startDayCal.add(Calendar.DAY_OF_YEAR, -1)
            }
            val startDayOfWeek = startDayCal.get(Calendar.DAY_OF_WEEK)
            if (startDayOfWeek in schedule.daysOfWeek) {
                return endCal.timeInMillis
            }
        }
        return null
    }

    /**
     * Given a schedule start instant [startMillis], computes the exact matching end instant.
     */
    fun endTimeForStart(schedule: DailySchedule, startMillis: Long): Long {
        val endCal = Calendar.getInstance().apply {
            timeInMillis = startMillis
            if (schedule.isOvernight) {
                add(Calendar.DAY_OF_YEAR, 1)
            }
            set(Calendar.HOUR_OF_DAY, schedule.endHour)
            set(Calendar.MINUTE, schedule.endMinute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (endCal.timeInMillis <= startMillis) {
            endCal.add(Calendar.DAY_OF_YEAR, 1)
        }
        return endCal.timeInMillis
    }

    /**
     * Returns true if [atMillis] falls within an active occurrence of [schedule]
     * (inclusive of start minute, exclusive of end minute).
     */
    fun isScheduleActiveAt(schedule: DailySchedule, atMillis: Long): Boolean {
        if (!schedule.enabled || schedule.daysOfWeek.isEmpty()) return false
        val startMin = schedule.startHour * 60 + schedule.startMinute
        val endMin = schedule.endHour * 60 + schedule.endMinute
        if (startMin == endMin) return false

        val cal = Calendar.getInstance().apply { timeInMillis = atMillis }
        val nowMin = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
        val today = cal.get(Calendar.DAY_OF_WEEK)

        return if (!schedule.isOvernight) {
            today in schedule.daysOfWeek && nowMin >= startMin && nowMin < endMin
        } else {
            // Overnight: either today started it and now >= startMin,
            // or yesterday started it and now < endMin.
            if (nowMin >= startMin) {
                today in schedule.daysOfWeek
            } else if (nowMin < endMin) {
                val yesterdayCal = cal.clone() as Calendar
                yesterdayCal.add(Calendar.DAY_OF_YEAR, -1)
                yesterdayCal.get(Calendar.DAY_OF_WEEK) in schedule.daysOfWeek
            } else {
                false
            }
        }
    }

    fun formatTime12h(hour24: Int, minute: Int): String {
        val period = if (hour24 < 12) "AM" else "PM"
        val hour12 = when (val h = hour24 % 12) {
            0 -> 12
            else -> h
        }
        return String.format(Locale.US, "%d:%02d %s", hour12, minute, period)
    }

    fun formatTimestampClock(millis: Long): String {
        val cal = Calendar.getInstance().apply { timeInMillis = millis }
        return formatTime12h(cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE))
    }

    fun formatRemaining(millis: Long): String {
        val totalSeconds = (millis.coerceAtLeast(0L) + 999L) / 1000L
        val hours = totalSeconds / 3600
        val minutes = (totalSeconds % 3600) / 60
        val seconds = totalSeconds % 60
        return if (hours > 0) {
            String.format(Locale.US, "%02d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    fun scheduleRequestCodeStart(scheduleId: String): Int {
        val positive = scheduleId.hashCode() and 0x7FFFFFFF
        return 10_000 + (positive % 100_000) * 2
    }

    fun scheduleRequestCodeEnd(scheduleId: String): Int {
        return scheduleRequestCodeStart(scheduleId) + 1
    }
}
