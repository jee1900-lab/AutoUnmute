package com.autounmute.app.data

import java.util.Calendar
import java.util.UUID

enum class SilentMode {
    SILENT,
    VIBRATE
}

enum class AppLanguage(val code: String) {
    URDU("ur"),
    ENGLISH("en");

    companion object {
        fun fromCode(code: String?): AppLanguage =
            entries.firstOrNull { it.code == code } ?: URDU
    }
}

enum class TimerSource {
    MANUAL,
    AUTO_DETECT,
    SCHEDULE,
    QUICK_TILE
}

enum class AutoDetectScope {
    SILENT_ONLY,
    SILENT_AND_VIBRATE
}

enum class HistoryEventType {
    MANUAL_SILENT,
    AUTO_DETECTED,
    SCHEDULE_STARTED,
    UNMUTED,
    EXTENDED,
    CANCELLED,
    PERMISSION_MISSING,
    DATE_ALARM_TRIGGERED,
    DATE_ALARM_SNOOZED
}

data class ActiveTimer(
    val endTimeMillis: Long,
    val totalDurationMillis: Long,
    val source: TimerSource,
    val targetMode: SilentMode,
    val restoreVolumePercent: Int, // -1 means restore previous volume
    val scheduleId: String? = null,
    val label: String = ""
)

data class DailySchedule(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val startHour: Int,
    val startMinute: Int,
    val endHour: Int,
    val endMinute: Int,
    val daysOfWeek: Set<Int> = ALL_DAYS,
    val mode: SilentMode = SilentMode.SILENT,
    val restoreVolumePercent: Int = -1, // -1 means previous saved volume
    val enabled: Boolean = true
) {
    val isOvernight: Boolean
        get() = (startHour * 60 + startMinute) > (endHour * 60 + endMinute)

    companion object {
        val ALL_DAYS: Set<Int> = setOf(
            Calendar.MONDAY,
            Calendar.TUESDAY,
            Calendar.WEDNESDAY,
            Calendar.THURSDAY,
            Calendar.FRIDAY,
            Calendar.SATURDAY,
            Calendar.SUNDAY
        )

        val WEEKDAYS: Set<Int> = setOf(
            Calendar.MONDAY,
            Calendar.TUESDAY,
            Calendar.WEDNESDAY,
            Calendar.THURSDAY,
            Calendar.FRIDAY
        )
    }
}

data class HistoryEntry(
    val id: String = UUID.randomUUID().toString(),
    val timestampMillis: Long = System.currentTimeMillis(),
    val eventType: HistoryEventType,
    val detail: String = ""
)

data class DateReminder(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val note: String = "",
    val year: Int,
    val month: Int, // 1..12
    val day: Int,   // 1..31
    val hour: Int,  // 0..23
    val minute: Int, // 0..59
    val repeatYearly: Boolean = false,
    val alsoSilence: Boolean = false,
    val silenceMinutes: Int = 30,
    val enabled: Boolean = true
)
