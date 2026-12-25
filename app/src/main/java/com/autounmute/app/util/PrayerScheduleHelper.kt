package com.autounmute.app.util

import com.autounmute.app.data.AppLanguage
import com.autounmute.app.data.DailySchedule
import com.autounmute.app.data.SilentMode
import java.util.Calendar

enum class PrayerKey(
    val id: String,
    val labelUrdu: String,
    val labelEnglish: String,
    val defaultStartHour: Int,
    val defaultStartMinute: Int,
    val defaultDurationMinutes: Int,
    val fridayOnly: Boolean = false
) {
    FAJR("prayer_fajr", "فجر", "Fajr", 5, 30, 20),
    DHUHR("prayer_dhuhr", "ظہر", "Dhuhr", 13, 0, 20),
    JUMMAH("prayer_jummah", "جمعہ", "Jummah", 13, 15, 45, fridayOnly = true),
    ASR("prayer_asr", "عصر", "Asr", 16, 15, 20),
    MAGHRIB("prayer_maghrib", "مغرب", "Maghrib", 17, 20, 15),
    ISHA("prayer_isha", "عشاء", "Isha", 19, 0, 25);

    fun label(language: AppLanguage): String =
        if (language == AppLanguage.URDU) labelUrdu else labelEnglish

    companion object {
        fun fromId(id: String): PrayerKey? = entries.firstOrNull { it.id == id }
    }
}

data class PrayerTimeSlot(
    val key: PrayerKey,
    val startHour: Int,
    val startMinute: Int,
    val endHour: Int,
    val endMinute: Int,
    val enabled: Boolean = false
) {
    val durationMinutes: Int
        get() {
            val startTotal = startHour * 60 + startMinute
            val endTotal = endHour * 60 + endMinute
            val diff = endTotal - startTotal
            return if (diff > 0) diff else (diff + 24 * 60)
        }
}

object PrayerScheduleHelper {

    const val PRAYER_ID_PREFIX = "prayer_"

    val NON_FRIDAY_DAYS: Set<Int> = setOf(
        Calendar.SATURDAY,
        Calendar.SUNDAY,
        Calendar.MONDAY,
        Calendar.TUESDAY,
        Calendar.WEDNESDAY,
        Calendar.THURSDAY
    )

    fun isPrayerScheduleId(id: String): Boolean = id.startsWith(PRAYER_ID_PREFIX)

    fun defaultSlots(): List<PrayerTimeSlot> = PrayerKey.entries.map { key ->
        val (endH, endM) = addMinutes(key.defaultStartHour, key.defaultStartMinute, key.defaultDurationMinutes)
        PrayerTimeSlot(
            key = key,
            startHour = key.defaultStartHour,
            startMinute = key.defaultStartMinute,
            endHour = endH,
            endMinute = endM,
            enabled = false
        )
    }

    fun addMinutes(hour: Int, minute: Int, addMinutes: Int): Pair<Int, Int> {
        val total = ((hour * 60 + minute + addMinutes) % (24 * 60) + (24 * 60)) % (24 * 60)
        return (total / 60) to (total % 60)
    }

    fun withDuration(slot: PrayerTimeSlot, durationMinutes: Int): PrayerTimeSlot {
        val clamped = durationMinutes.coerceIn(1, 240)
        val (endH, endM) = addMinutes(slot.startHour, slot.startMinute, clamped)
        return slot.copy(endHour = endH, endMinute = endM)
    }

    fun withStartTimeKeepingDuration(slot: PrayerTimeSlot, newStartHour: Int, newStartMinute: Int): PrayerTimeSlot {
        val currentDuration = slot.durationMinutes.coerceIn(1, 240)
        val (endH, endM) = addMinutes(newStartHour, newStartMinute, currentDuration)
        return slot.copy(
            startHour = newStartHour,
            startMinute = newStartMinute,
            endHour = endH,
            endMinute = endM
        )
    }

    /**
     * Converts configured prayer slots to standard DailySchedule items so alarms,
     * foreground timer UI, and boot recovery all share one single reliable pipeline.
     *
     * When Jummah is enabled, Dhuhr automatically runs Saturday–Thursday and Jummah runs Friday.
     */
    fun toDailySchedules(
        slots: List<PrayerTimeSlot>,
        mode: SilentMode,
        restoreVolumePercent: Int,
        language: AppLanguage
    ): List<DailySchedule> {
        val jummahEnabled = slots.any { it.key == PrayerKey.JUMMAH && it.enabled }

        return slots.map { slot ->
            val days = when {
                slot.key.fridayOnly -> setOf(Calendar.FRIDAY)
                slot.key == PrayerKey.DHUHR && jummahEnabled -> NON_FRIDAY_DAYS
                else -> DailySchedule.ALL_DAYS
            }
            DailySchedule(
                id = slot.key.id,
                name = slot.key.label(language),
                startHour = slot.startHour,
                startMinute = slot.startMinute,
                endHour = slot.endHour,
                endMinute = slot.endMinute,
                daysOfWeek = days,
                mode = mode,
                restoreVolumePercent = restoreVolumePercent,
                enabled = slot.enabled
            )
        }
    }

    /**
     * Finds the next upcoming enabled prayer occurrence after [fromMillis].
     * Returns pair of (PrayerTimeSlot, triggerTimeMillis), or null if none enabled.
     */
    fun findNextPrayer(
        slots: List<PrayerTimeSlot>,
        mode: SilentMode,
        restoreVolumePercent: Int,
        language: AppLanguage,
        fromMillis: Long
    ): Pair<PrayerTimeSlot, Long>? {
        val schedulesById = toDailySchedules(slots, mode, restoreVolumePercent, language)
            .associateBy { it.id }

        var best: Pair<PrayerTimeSlot, Long>? = null
        for (slot in slots) {
            if (!slot.enabled) continue
            val schedule = schedulesById[slot.key.id] ?: continue
            val nextStart = ScheduleCalculator.nextStartTimeMillis(schedule, fromMillis) ?: continue
            if (best == null || nextStart < best.second) {
                best = slot to nextStart
            }
        }
        return best
    }
}
