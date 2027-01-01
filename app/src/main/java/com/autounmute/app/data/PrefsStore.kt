package com.autounmute.app.data

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject

class PrefsStore(context: Context) {

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _version = MutableStateFlow(0L)
    val version: StateFlow<Long> = _version.asStateFlow()

    private fun notifyChanged() {
        _version.value = System.currentTimeMillis()
    }

    // ---- Language ----
    var language: AppLanguage
        get() = AppLanguage.fromCode(prefs.getString(KEY_LANGUAGE, AppLanguage.URDU.code))
        set(value) {
            prefs.edit().putString(KEY_LANGUAGE, value.code).apply()
            notifyChanged()
        }

    // ---- Auto-detect settings ----
    var autoDetectEnabled: Boolean
        get() = prefs.getBoolean(KEY_AUTO_DETECT_ENABLED, true)
        set(value) {
            prefs.edit().putBoolean(KEY_AUTO_DETECT_ENABLED, value).apply()
            notifyChanged()
        }

    var autoDetectDurationMinutes: Int
        get() = prefs.getInt(KEY_AUTO_DETECT_MINUTES, 30)
        set(value) {
            prefs.edit().putInt(KEY_AUTO_DETECT_MINUTES, value.coerceIn(1, 720)).apply()
            notifyChanged()
        }

    var autoDetectScope: AutoDetectScope
        get() {
            val raw = prefs.getString(KEY_AUTO_DETECT_SCOPE, AutoDetectScope.SILENT_AND_VIBRATE.name)
            return runCatching { AutoDetectScope.valueOf(raw!!) }
                .getOrDefault(AutoDetectScope.SILENT_AND_VIBRATE)
        }
        set(value) {
            prefs.edit().putString(KEY_AUTO_DETECT_SCOPE, value.name).apply()
            notifyChanged()
        }

    var notifyOnAutoUnmute: Boolean
        get() = prefs.getBoolean(KEY_NOTIFY_ON_UNMUTE, true)
        set(value) {
            prefs.edit().putBoolean(KEY_NOTIFY_ON_UNMUTE, value).apply()
            notifyChanged()
        }

    var beepOnMuteUnmute: Boolean
        get() = prefs.getBoolean(KEY_BEEP_ON_MUTE_UNMUTE, true)
        set(value) {
            prefs.edit().putBoolean(KEY_BEEP_ON_MUTE_UNMUTE, value).apply()
            notifyChanged()
        }

    var showLockscreenCountdown: Boolean
        get() = prefs.getBoolean(KEY_SHOW_LOCKSCREEN_COUNTDOWN, true)
        set(value) {
            prefs.edit().putBoolean(KEY_SHOW_LOCKSCREEN_COUNTDOWN, value).apply()
            notifyChanged()
        }

    // ---- Manual timer defaults ----
    var defaultManualMinutes: Int
        get() = prefs.getInt(KEY_DEFAULT_MANUAL_MINUTES, 30)
        set(value) {
            prefs.edit().putInt(KEY_DEFAULT_MANUAL_MINUTES, value.coerceIn(1, 720)).apply()
            notifyChanged()
        }

    var defaultSilentMode: SilentMode
        get() {
            val raw = prefs.getString(KEY_DEFAULT_SILENT_MODE, SilentMode.SILENT.name)
            return runCatching { SilentMode.valueOf(raw!!) }.getOrDefault(SilentMode.SILENT)
        }
        set(value) {
            prefs.edit().putString(KEY_DEFAULT_SILENT_MODE, value.name).apply()
            notifyChanged()
        }

    /** -1 means restore previous volume saved before muting; 1..100 sets a fixed percent. */
    var defaultRestoreVolumePercent: Int
        get() = prefs.getInt(KEY_DEFAULT_RESTORE_VOLUME, -1)
        set(value) {
            prefs.edit().putInt(KEY_DEFAULT_RESTORE_VOLUME, value.coerceIn(-1, 100)).apply()
            notifyChanged()
        }

    var savedPreviousRingVolume: Int
        get() = prefs.getInt(KEY_SAVED_RING_VOLUME, -1)
        set(value) {
            prefs.edit().putInt(KEY_SAVED_RING_VOLUME, value).apply()
        }

    // ---- Loop prevention timestamp for app-initiated ringer changes ----
    var lastAppInitiatedChangeMillis: Long
        get() = prefs.getLong(KEY_LAST_APP_CHANGE, 0L)
        set(value) {
            prefs.edit().putLong(KEY_LAST_APP_CHANGE, value).apply()
        }

    fun isRecentAppInitiatedChange(windowMillis: Long = 3500L): Boolean {
        val diff = System.currentTimeMillis() - lastAppInitiatedChangeMillis
        return diff in 0L..windowMillis
    }

    // ---- Active Timer ----
    var activeTimer: ActiveTimer?
        get() {
            val raw = prefs.getString(KEY_ACTIVE_TIMER, null) ?: return null
            return runCatching {
                val obj = JSONObject(raw)
                ActiveTimer(
                    endTimeMillis = obj.getLong("endTimeMillis"),
                    totalDurationMillis = obj.getLong("totalDurationMillis"),
                    source = TimerSource.valueOf(obj.getString("source")),
                    targetMode = SilentMode.valueOf(obj.getString("targetMode")),
                    restoreVolumePercent = obj.optInt("restoreVolumePercent", -1),
                    scheduleId = if (obj.isNull("scheduleId")) null else obj.optString("scheduleId"),
                    label = obj.optString("label", "")
                )
            }.getOrNull()
        }
        set(value) {
            if (value == null) {
                prefs.edit().remove(KEY_ACTIVE_TIMER).apply()
            } else {
                val obj = JSONObject().apply {
                    put("endTimeMillis", value.endTimeMillis)
                    put("totalDurationMillis", value.totalDurationMillis)
                    put("source", value.source.name)
                    put("targetMode", value.targetMode.name)
                    put("restoreVolumePercent", value.restoreVolumePercent)
                    put("scheduleId", value.scheduleId ?: JSONObject.NULL)
                    put("label", value.label)
                }
                prefs.edit().putString(KEY_ACTIVE_TIMER, obj.toString()).apply()
            }
            notifyChanged()
        }

    // ---- Daily Schedules ----
    fun getSchedules(): List<DailySchedule> {
        val raw = prefs.getString(KEY_SCHEDULES, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    val daysArr = obj.getJSONArray("daysOfWeek")
                    val days = mutableSetOf<Int>()
                    for (j in 0 until daysArr.length()) {
                        days.add(daysArr.getInt(j))
                    }
                    add(
                        DailySchedule(
                            id = obj.getString("id"),
                            name = obj.getString("name"),
                            startHour = obj.getInt("startHour"),
                            startMinute = obj.getInt("startMinute"),
                            endHour = obj.getInt("endHour"),
                            endMinute = obj.getInt("endMinute"),
                            daysOfWeek = days,
                            mode = SilentMode.valueOf(obj.optString("mode", SilentMode.SILENT.name)),
                            restoreVolumePercent = obj.optInt("restoreVolumePercent", -1),
                            enabled = obj.optBoolean("enabled", true)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveSchedules(schedules: List<DailySchedule>) {
        val arr = JSONArray()
        schedules.forEach { schedule ->
            val daysArr = JSONArray()
            schedule.daysOfWeek.sorted().forEach { daysArr.put(it) }
            val obj = JSONObject().apply {
                put("id", schedule.id)
                put("name", schedule.name)
                put("startHour", schedule.startHour)
                put("startMinute", schedule.startMinute)
                put("endHour", schedule.endHour)
                put("endMinute", schedule.endMinute)
                put("daysOfWeek", daysArr)
                put("mode", schedule.mode.name)
                put("restoreVolumePercent", schedule.restoreVolumePercent)
                put("enabled", schedule.enabled)
            }
            arr.put(obj)
        }
        prefs.edit().putString(KEY_SCHEDULES, arr.toString()).apply()
        notifyChanged()
    }

    // ---- Activity History (last 25 events) ----
    fun getHistory(): List<HistoryEntry> {
        val raw = prefs.getString(KEY_HISTORY, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        HistoryEntry(
                            id = obj.getString("id"),
                            timestampMillis = obj.getLong("timestampMillis"),
                            eventType = HistoryEventType.valueOf(obj.getString("eventType")),
                            detail = obj.optString("detail", "")
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun addHistory(eventType: HistoryEventType, detail: String = "") {
        val current = getHistory().toMutableList()
        current.add(0, HistoryEntry(eventType = eventType, detail = detail))
        val trimmed = current.take(MAX_HISTORY)
        val arr = JSONArray()
        trimmed.forEach { entry ->
            arr.put(
                JSONObject().apply {
                    put("id", entry.id)
                    put("timestampMillis", entry.timestampMillis)
                    put("eventType", entry.eventType.name)
                    put("detail", entry.detail)
                }
            )
        }
        prefs.edit().putString(KEY_HISTORY, arr.toString()).apply()
        notifyChanged()
    }

    fun clearHistory() {
        prefs.edit().remove(KEY_HISTORY).apply()
        notifyChanged()
    }

    // ---- Prayer Times ----
    var prayerMode: SilentMode
        get() {
            val raw = prefs.getString(KEY_PRAYER_MODE, SilentMode.SILENT.name)
            return runCatching { SilentMode.valueOf(raw!!) }.getOrDefault(SilentMode.SILENT)
        }
        set(value) {
            prefs.edit().putString(KEY_PRAYER_MODE, value.name).apply()
            notifyChanged()
        }

    var prayerRestoreVolumePercent: Int
        get() = prefs.getInt(KEY_PRAYER_RESTORE_VOLUME, -1)
        set(value) {
            prefs.edit().putInt(KEY_PRAYER_RESTORE_VOLUME, value.coerceIn(-1, 100)).apply()
            notifyChanged()
        }

    fun getPrayerSlots(): List<com.autounmute.app.util.PrayerTimeSlot> {
        val defaults = com.autounmute.app.util.PrayerScheduleHelper.defaultSlots()
        val raw = prefs.getString(KEY_PRAYER_SLOTS, null) ?: return defaults
        return runCatching {
            val arr = JSONArray(raw)
            val loaded = mutableMapOf<String, com.autounmute.app.util.PrayerTimeSlot>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                val key = com.autounmute.app.util.PrayerKey.fromId(obj.getString("id")) ?: continue
                loaded[key.id] = com.autounmute.app.util.PrayerTimeSlot(
                    key = key,
                    startHour = obj.getInt("startHour"),
                    startMinute = obj.getInt("startMinute"),
                    endHour = obj.getInt("endHour"),
                    endMinute = obj.getInt("endMinute"),
                    enabled = obj.optBoolean("enabled", false)
                )
            }
            defaults.map { loaded[it.key.id] ?: it }
        }.getOrDefault(defaults)
    }

    fun savePrayerSlots(slots: List<com.autounmute.app.util.PrayerTimeSlot>) {
        val arr = JSONArray()
        slots.forEach { slot ->
            arr.put(
                JSONObject().apply {
                    put("id", slot.key.id)
                    put("startHour", slot.startHour)
                    put("startMinute", slot.startMinute)
                    put("endHour", slot.endHour)
                    put("endMinute", slot.endMinute)
                    put("enabled", slot.enabled)
                }
            )
        }
        prefs.edit().putString(KEY_PRAYER_SLOTS, arr.toString()).apply()
        notifyChanged()
    }

    // ---- Full-Year Date Reminders ----
    fun getDateReminders(): List<DateReminder> {
        val raw = prefs.getString(KEY_DATE_REMINDERS, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.getJSONObject(i)
                    add(
                        DateReminder(
                            id = obj.getString("id"),
                            title = obj.getString("title"),
                            note = obj.optString("note", ""),
                            year = obj.getInt("year"),
                            month = obj.getInt("month"),
                            day = obj.getInt("day"),
                            hour = obj.getInt("hour"),
                            minute = obj.getInt("minute"),
                            repeatYearly = obj.optBoolean("repeatYearly", false),
                            alsoSilence = obj.optBoolean("alsoSilence", false),
                            silenceMinutes = obj.optInt("silenceMinutes", 30),
                            enabled = obj.optBoolean("enabled", true)
                        )
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    fun saveDateReminders(reminders: List<DateReminder>) {
        val arr = JSONArray()
        reminders.forEach { r ->
            arr.put(
                JSONObject().apply {
                    put("id", r.id)
                    put("title", r.title)
                    put("note", r.note)
                    put("year", r.year)
                    put("month", r.month)
                    put("day", r.day)
                    put("hour", r.hour)
                    put("minute", r.minute)
                    put("repeatYearly", r.repeatYearly)
                    put("alsoSilence", r.alsoSilence)
                    put("silenceMinutes", r.silenceMinutes)
                    put("enabled", r.enabled)
                }
            )
        }
        prefs.edit().putString(KEY_DATE_REMINDERS, arr.toString()).apply()
        notifyChanged()
    }

    companion object {
        private const val PREFS_NAME = "auto_unmute_prefs"
        private const val MAX_HISTORY = 25

        private const val KEY_LANGUAGE = "language"
        private const val KEY_AUTO_DETECT_ENABLED = "auto_detect_enabled"
        private const val KEY_AUTO_DETECT_MINUTES = "auto_detect_minutes"
        private const val KEY_AUTO_DETECT_SCOPE = "auto_detect_scope"
        private const val KEY_NOTIFY_ON_UNMUTE = "notify_on_unmute"
        private const val KEY_BEEP_ON_MUTE_UNMUTE = "beep_on_mute_unmute"
        private const val KEY_SHOW_LOCKSCREEN_COUNTDOWN = "show_lockscreen_countdown"
        private const val KEY_DEFAULT_MANUAL_MINUTES = "default_manual_minutes"
        private const val KEY_DEFAULT_SILENT_MODE = "default_silent_mode"
        private const val KEY_DEFAULT_RESTORE_VOLUME = "default_restore_volume"
        private const val KEY_SAVED_RING_VOLUME = "saved_ring_volume"
        private const val KEY_LAST_APP_CHANGE = "last_app_change"
        private const val KEY_ACTIVE_TIMER = "active_timer"
        private const val KEY_SCHEDULES = "schedules"
        private const val KEY_DATE_REMINDERS = "date_reminders"
        private const val KEY_HISTORY = "history"
        private const val KEY_PRAYER_SLOTS = "prayer_slots"
        private const val KEY_PRAYER_MODE = "prayer_mode"
        private const val KEY_PRAYER_RESTORE_VOLUME = "prayer_restore_volume"
    }
}
