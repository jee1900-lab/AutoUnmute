package com.autounmute.app

import com.autounmute.app.data.DailySchedule
import com.autounmute.app.util.ScheduleCalculator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class ScheduleCalculatorTest {

    private fun calAt(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long {
        return Calendar.getInstance().apply {
            set(year, month - 1, day, hour, minute, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    @Test
    fun sameDaySchedule_computesNextStartAndActiveWindow() {
        // Dec 25, 2026 is a Friday
        val fridaySchedule = DailySchedule(
            id = "jummah",
            name = "Prayer",
            startHour = 13,
            startMinute = 0,
            endHour = 13,
            endMinute = 45,
            daysOfWeek = setOf(Calendar.FRIDAY),
            enabled = true
        )

        val beforeStart = calAt(2026, 12, 25, 12, 30)
        val expectedStart = calAt(2026, 12, 25, 13, 0)
        assertEquals(expectedStart, ScheduleCalculator.nextStartTimeMillis(fridaySchedule, beforeStart))
        assertFalse(ScheduleCalculator.isScheduleActiveAt(fridaySchedule, beforeStart))

        val during = calAt(2026, 12, 25, 13, 15)
        assertTrue(ScheduleCalculator.isScheduleActiveAt(fridaySchedule, during))

        val expectedEnd = calAt(2026, 12, 25, 13, 45)
        assertEquals(expectedEnd, ScheduleCalculator.nextEndTimeMillis(fridaySchedule, during))

        // After Friday ends, next start should be next Friday (Jan 1, 2027)
        val after = calAt(2026, 12, 25, 14, 0)
        val nextFriday = calAt(2027, 1, 1, 13, 0)
        assertEquals(nextFriday, ScheduleCalculator.nextStartTimeMillis(fridaySchedule, after))
    }

    @Test
    fun overnightSchedule_handlesNextDayEndAndActiveCheck() {
        // Sleep Mon-Fri 23:00 -> 06:30 next morning
        val sleep = DailySchedule(
            id = "sleep",
            name = "Sleep",
            startHour = 23,
            startMinute = 0,
            endHour = 6,
            endMinute = 30,
            daysOfWeek = setOf(Calendar.FRIDAY), // Friday night 23:00 -> Saturday 06:30
            enabled = true
        )

        assertTrue(sleep.isOvernight)

        // Friday Dec 25, 2026 23:30 -> active
        val fridayNight = calAt(2026, 12, 25, 23, 30)
        assertTrue(ScheduleCalculator.isScheduleActiveAt(sleep, fridayNight))

        // Saturday Dec 26, 2026 05:00 -> still active from Friday night
        val saturdayMorning = calAt(2026, 12, 26, 5, 0)
        assertTrue(ScheduleCalculator.isScheduleActiveAt(sleep, saturdayMorning))
        assertEquals(
            calAt(2026, 12, 26, 6, 30),
            ScheduleCalculator.nextEndTimeMillis(sleep, saturdayMorning)
        )

        // Saturday Dec 26, 2026 07:00 -> no longer active
        val saturdayLater = calAt(2026, 12, 26, 7, 0)
        assertFalse(ScheduleCalculator.isScheduleActiveAt(sleep, saturdayLater))
    }

    @Test
    fun endTimeForStart_addsDayForOvernight() {
        val sleep = DailySchedule(
            id = "s",
            name = "Sleep",
            startHour = 22,
            startMinute = 30,
            endHour = 6,
            endMinute = 0,
            enabled = true
        )
        val start = calAt(2026, 12, 25, 22, 30)
        val expectedEnd = calAt(2026, 12, 26, 6, 0)
        assertEquals(expectedEnd, ScheduleCalculator.endTimeForStart(sleep, start))
    }

    @Test
    fun disabledOrZeroLengthSchedule_returnsNull() {
        val disabled = DailySchedule(
            id = "d",
            name = "Off",
            startHour = 10,
            startMinute = 0,
            endHour = 11,
            endMinute = 0,
            enabled = false
        )
        val now = calAt(2026, 12, 25, 9, 0)
        assertNull(ScheduleCalculator.nextStartTimeMillis(disabled, now))
        assertNull(ScheduleCalculator.nextEndTimeMillis(disabled, now))

        val zeroLen = disabled.copy(enabled = true, endHour = 10, endMinute = 0)
        assertNull(ScheduleCalculator.nextStartTimeMillis(zeroLen, now))
    }

    @Test
    fun formatters_produceExpectedOutput() {
        assertEquals("12:00 AM", ScheduleCalculator.formatTime12h(0, 0))
        assertEquals("12:30 PM", ScheduleCalculator.formatTime12h(12, 30))
        assertEquals("9:05 PM", ScheduleCalculator.formatTime12h(21, 5))
        assertEquals("05:00", ScheduleCalculator.formatRemaining(5 * 60_000L))
        assertEquals("01:05:30", ScheduleCalculator.formatRemaining((3600 + 5 * 60 + 30) * 1000L))
        assertNotNull(ScheduleCalculator.scheduleRequestCodeStart("abc"))
        assertEquals(
            ScheduleCalculator.scheduleRequestCodeStart("abc") + 1,
            ScheduleCalculator.scheduleRequestCodeEnd("abc")
        )
    }
}
