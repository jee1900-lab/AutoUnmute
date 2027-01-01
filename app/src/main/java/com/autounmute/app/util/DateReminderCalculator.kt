package com.autounmute.app.util

import com.autounmute.app.data.AppLanguage
import com.autounmute.app.data.DateReminder
import java.util.Calendar
import java.util.concurrent.TimeUnit

object DateReminderCalculator {

    private val URDU_MONTHS = listOf(
        "جنوری", "فروری", "مارچ", "اپریل", "مئی", "جون",
        "جولائی", "اگست", "ستمبر", "اکتوبر", "نومبر", "دسمبر"
    )

    private val ENGLISH_MONTHS = listOf(
        "Jan", "Feb", "Mar", "Apr", "May", "Jun",
        "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
    )

    fun isLeapYear(year: Int): Boolean {
        return (year % 4 == 0 && year % 100 != 0) || (year % 400 == 0)
    }

    fun isValidDate(year: Int, month: Int, day: Int): Boolean {
        if (year !in 2020..2100) return false
        if (month !in 1..12) return false
        val maxDay = maxDayOfMonth(year, month)
        return day in 1..maxDay
    }

    fun maxDayOfMonth(year: Int, month: Int): Int = when (month) {
        1, 3, 5, 7, 8, 10, 12 -> 31
        4, 6, 9, 11 -> 30
        2 -> if (isLeapYear(year)) 29 else 28
        else -> 31
    }

    /**
     * Returns the next trigger timestamp (strictly > [fromMillis]) for [reminder].
     * For one-time reminders, returns null if the date/time is already in the past.
     * For yearly repeating reminders, finds the next valid year (handling Feb 29 leap years).
     */
    fun nextTriggerTimeMillis(reminder: DateReminder, fromMillis: Long): Long? {
        if (!reminder.enabled) return null

        if (!reminder.repeatYearly) {
            if (!isValidDate(reminder.year, reminder.month, reminder.day)) return null
            val target = buildCalendar(
                reminder.year,
                reminder.month,
                reminder.day,
                reminder.hour,
                reminder.minute
            )
            return if (target.timeInMillis > fromMillis) target.timeInMillis else null
        }

        // Yearly repeating reminder
        val nowCal = Calendar.getInstance().apply { timeInMillis = fromMillis }
        val startYear = maxOf(reminder.year, nowCal.get(Calendar.YEAR))

        // Search up to 8 years ahead (guarantees finding a leap year for Feb 29)
        for (offset in 0..8) {
            val candidateYear = startYear + offset
            if (!isValidDate(candidateYear, reminder.month, reminder.day)) continue
            val candidate = buildCalendar(
                candidateYear,
                reminder.month,
                reminder.day,
                reminder.hour,
                reminder.minute
            )
            if (candidate.timeInMillis > fromMillis) {
                return candidate.timeInMillis
            }
        }
        return null
    }

    /**
     * Computes calendar days between [fromMillis] (local midnight) and the next trigger date.
     * Returns 0 for today, 1 for tomorrow, etc., or null if disabled/expired.
     */
    fun daysUntil(reminder: DateReminder, fromMillis: Long): Long? {
        val next = nextTriggerTimeMillis(reminder, fromMillis) ?: return null
        val startDay = startOfDayMillis(fromMillis)
        val targetDay = startOfDayMillis(next)
        return TimeUnit.MILLISECONDS.toDays(targetDay - startDay).coerceAtLeast(0L)
    }

    fun formatDate(year: Int, month: Int, day: Int, language: AppLanguage): String {
        val monthIdx = (month - 1).coerceIn(0, 11)
        val monthName = if (language == AppLanguage.URDU) {
            URDU_MONTHS[monthIdx]
        } else {
            ENGLISH_MONTHS[monthIdx]
        }
        return "$day $monthName $year"
    }

    fun formatDateTime(reminder: DateReminder, language: AppLanguage): String {
        val date = formatDate(reminder.year, reminder.month, reminder.day, language)
        val time = ScheduleCalculator.formatTime12h(reminder.hour, reminder.minute)
        return "$date • $time"
    }

    fun requestCodeFor(reminderId: String): Int {
        val positive = reminderId.hashCode() and 0x7FFFFFFF
        return 300_000 + (positive % 100_000) * 2
    }

    fun snoozeRequestCodeFor(reminderId: String): Int {
        return requestCodeFor(reminderId) + 1
    }

    private fun buildCalendar(year: Int, month: Int, day: Int, hour: Int, minute: Int): Calendar {
        return Calendar.getInstance().apply {
            clear()
            set(year, month - 1, day, hour, minute, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }

    private fun startOfDayMillis(millis: Long): Long {
        return Calendar.getInstance().apply {
            timeInMillis = millis
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }
}
