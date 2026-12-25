package com.autounmute.app

import com.autounmute.app.data.AppLanguage
import com.autounmute.app.data.DailySchedule
import com.autounmute.app.data.SilentMode
import com.autounmute.app.util.PrayerKey
import com.autounmute.app.util.PrayerScheduleHelper
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class PrayerScheduleHelperTest {

    private fun calAt(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long {
        return Calendar.getInstance().apply {
            set(year, month - 1, day, hour, minute, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    @Test
    fun defaultSlots_containsAllSixPrayersDisabled() {
        val slots = PrayerScheduleHelper.defaultSlots()
        assertEquals(6, slots.size)
        assertTrue(slots.none { it.enabled })
        assertEquals(PrayerKey.FAJR, slots.first().key)
        assertEquals(PrayerKey.ISHA, slots.last().key)
    }

    @Test
    fun jummahEnabled_replacesDhuhrOnFriday() {
        val base = PrayerScheduleHelper.defaultSlots().map {
            when (it.key) {
                PrayerKey.DHUHR, PrayerKey.JUMMAH -> it.copy(enabled = true)
                else -> it
            }
        }
        val schedules = PrayerScheduleHelper.toDailySchedules(
            slots = base,
            mode = SilentMode.SILENT,
            restoreVolumePercent = -1,
            language = AppLanguage.URDU
        )
        val dhuhr = schedules.first { it.id == PrayerKey.DHUHR.id }
        val jummah = schedules.first { it.id == PrayerKey.JUMMAH.id }

        assertFalse(Calendar.FRIDAY in dhuhr.daysOfWeek)
        assertEquals(6, dhuhr.daysOfWeek.size)
        assertEquals(setOf(Calendar.FRIDAY), jummah.daysOfWeek)
    }

    @Test
    fun jummahDisabled_dhuhrRunsAllSevenDays() {
        val base = PrayerScheduleHelper.defaultSlots().map {
            if (it.key == PrayerKey.DHUHR) it.copy(enabled = true) else it
        }
        val schedules = PrayerScheduleHelper.toDailySchedules(
            slots = base,
            mode = SilentMode.SILENT,
            restoreVolumePercent = 70,
            language = AppLanguage.ENGLISH
        )
        val dhuhr = schedules.first { it.id == PrayerKey.DHUHR.id }
        assertEquals(DailySchedule.ALL_DAYS, dhuhr.daysOfWeek)
    }

    @Test
    fun withStartTimeKeepingDuration_andWithDuration_wrapMidnightProperly() {
        val isha = PrayerScheduleHelper.defaultSlots().first { it.key == PrayerKey.ISHA }
        val lateIsha = PrayerScheduleHelper.withStartTimeKeepingDuration(isha, 23, 50)
        assertEquals(23, lateIsha.startHour)
        assertEquals(50, lateIsha.startMinute)
        assertEquals(0, lateIsha.endHour)
        assertEquals(15, lateIsha.endMinute)
        assertEquals(25, lateIsha.durationMinutes)

        val shorter = PrayerScheduleHelper.withDuration(lateIsha, 15)
        assertEquals(0, shorter.endHour)
        assertEquals(5, shorter.endMinute)
        assertEquals(15, shorter.durationMinutes)
    }

    @Test
    fun findNextPrayer_picksJummahOnFridayAndNullWhenNoneEnabled() {
        val noneEnabled = PrayerScheduleHelper.defaultSlots()
        val fridayMorning = calAt(2026, 12, 25, 11, 0) // Dec 25, 2026 is Friday
        assertNull(
            PrayerScheduleHelper.findNextPrayer(
                noneEnabled, SilentMode.SILENT, -1, AppLanguage.URDU, fridayMorning
            )
        )

        val slots = noneEnabled.map {
            when (it.key) {
                PrayerKey.DHUHR -> it.copy(startHour = 13, startMinute = 0, endHour = 13, endMinute = 20, enabled = true)
                PrayerKey.JUMMAH -> it.copy(startHour = 13, startMinute = 15, endHour = 14, endMinute = 0, enabled = true)
                PrayerKey.ASR -> it.copy(startHour = 16, startMinute = 15, endHour = 16, endMinute = 35, enabled = true)
                else -> it
            }
        }
        val next = PrayerScheduleHelper.findNextPrayer(
            slots, SilentMode.SILENT, -1, AppLanguage.URDU, fridayMorning
        )
        assertNotNull(next)
        assertEquals(PrayerKey.JUMMAH, next!!.first.key)
        assertEquals(calAt(2026, 12, 25, 13, 15), next.second)
    }
}
