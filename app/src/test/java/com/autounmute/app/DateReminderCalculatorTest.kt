package com.autounmute.app

import com.autounmute.app.data.AppLanguage
import com.autounmute.app.data.DateReminder
import com.autounmute.app.util.DateReminderCalculator
import com.autounmute.app.util.ScheduleCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class DateReminderCalculatorTest {

    private fun calAt(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long {
        return Calendar.getInstance().apply {
            clear()
            set(year, month - 1, day, hour, minute, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    @Test
    fun oneTimeFutureDates_acrossYears2027To2040() {
        val now = calAt(2027, 1, 1, 12, 0)
        for (targetYear in listOf(2027, 2028, 2030, 2032, 2035, 2040)) {
            val reminder = DateReminder(
                id = "r-$targetYear",
                title = "Future Event $targetYear",
                year = targetYear,
                month = 6,
                day = 15,
                hour = 10,
                minute = 30,
                repeatYearly = false,
                enabled = true
            )
            val expected = calAt(targetYear, 6, 15, 10, 30)
            assertEquals(expected, DateReminderCalculator.nextTriggerTimeMillis(reminder, now))
        }
    }

    @Test
    fun oneTimePastOrDisabled_returnsNull() {
        val now = calAt(2027, 5, 10, 14, 0)
        val past = DateReminder(
            id = "past",
            title = "Past",
            year = 2027,
            month = 5,
            day = 10,
            hour = 13,
            minute = 59,
            repeatYearly = false,
            enabled = true
        )
        assertNull(DateReminderCalculator.nextTriggerTimeMillis(past, now))

        val disabled = past.copy(year = 2030, enabled = false)
        assertNull(DateReminderCalculator.nextTriggerTimeMillis(disabled, now))
    }

    @Test
    fun yearlyRepeat_rollsOverToNextYearWhenPassed() {
        val now = calAt(2027, 3, 20, 10, 0)
        val reminder = DateReminder(
            id = "anniv",
            title = "Annual",
            year = 2027,
            month = 3,
            day = 20,
            hour = 9,
            minute = 0,
            repeatYearly = true,
            enabled = true
        )
        assertEquals(
            calAt(2028, 3, 20, 9, 0),
            DateReminderCalculator.nextTriggerTimeMillis(reminder, now)
        )
    }

    @Test
    fun leapDayYearlyRepeat_skipsNonLeapYears() {
        assertTrue(DateReminderCalculator.isLeapYear(2028))
        assertFalse(DateReminderCalculator.isLeapYear(2029))
        assertFalse(DateReminderCalculator.isLeapYear(2030))
        assertTrue(DateReminderCalculator.isLeapYear(2032))

        val afterLeap2028 = calAt(2028, 3, 1, 0, 0)
        val leapReminder = DateReminder(
            id = "leap",
            title = "Leap Day",
            year = 2028,
            month = 2,
            day = 29,
            hour = 8,
            minute = 0,
            repeatYearly = true,
            enabled = true
        )
        assertEquals(
            calAt(2032, 2, 29, 8, 0),
            DateReminderCalculator.nextTriggerTimeMillis(leapReminder, afterLeap2028)
        )
    }

    @Test
    fun daysUntil_computesTodayTomorrowAndFutureDays() {
        val now = calAt(2027, 1, 1, 8, 0)

        val today = DateReminder(
            id = "today",
            title = "Today",
            year = 2027,
            month = 1,
            day = 1,
            hour = 18,
            minute = 0
        )
        assertEquals(0L, DateReminderCalculator.daysUntil(today, now))

        val tomorrow = today.copy(id = "tmrw", day = 2, hour = 9)
        assertEquals(1L, DateReminderCalculator.daysUntil(tomorrow, now))

        val later = today.copy(id = "later", day = 11, hour = 9)
        assertEquals(10L, DateReminderCalculator.daysUntil(later, now))
    }

    @Test
    fun formattingAndRequestCodes_behaveProperly() {
        assertEquals("15 مارچ 2027", DateReminderCalculator.formatDate(2027, 3, 15, AppLanguage.URDU))
        assertEquals("15 Mar 2027", DateReminderCalculator.formatDate(2027, 3, 15, AppLanguage.ENGLISH))

        val req = DateReminderCalculator.requestCodeFor("abc")
        val snoozeReq = DateReminderCalculator.snoozeRequestCodeFor("abc")
        assertEquals(req + 1, snoozeReq)
        assertNotEquals(ScheduleCalculator.scheduleRequestCodeStart("abc"), req)
    }
}
