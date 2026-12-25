package com.autounmute.app.ui

import com.autounmute.app.data.AppLanguage
import com.autounmute.app.data.HistoryEventType
import com.autounmute.app.data.TimerSource
import java.util.Calendar

data class AppStrings(
    val appTitle: String,
    val tabTimer: String,
    val tabPrayer: String,
    val tabSchedules: String,
    val tabSettings: String,
    val prayerTitle: String,
    val prayerSubtitle: String,
    val nextPrayerLabel: String,
    val noPrayerEnabled: String,
    val enableAll: String,
    val disableAll: String,
    val silentAtLabel: String,
    val normalAtLabel: String,
    val fridayOnlyBadge: String,
    val dhuhrSkippedOnFridayNote: String,
    val prayerSettingsTitle: String,
    val modeNormal: String,
    val modeVibrate: String,
    val modeSilent: String,
    val dndRequiredTitle: String,
    val dndRequiredBody: String,
    val grantPermission: String,
    val granted: String,
    val needed: String,
    val activeTimerTitle: String,
    val restoresAt: String,
    val extend15: String,
    val restoreNow: String,
    val cancelTimer: String,
    val tempSilentTitle: String,
    val tempSilentSubtitle: String,
    val durationLabel: String,
    val targetModeLabel: String,
    val restoreVolumeLabel: String,
    val previousVolume: String,
    val fixedVolume: String,
    val startSilentTimer: String,
    val minutesShort: String,
    val hoursShort: String,
    val autoDetectTitle: String,
    val autoDetectSubtitleOn: (Int) -> String,
    val autoDetectSubtitleOff: String,
    val autoDetectScopeLabel: String,
    val scopeSilentOnly: String,
    val scopeSilentAndVibrate: String,
    val notifyOnUnmute: String,
    val schedulesTitle: String,
    val addSchedule: String,
    val editSchedule: String,
    val deleteSchedule: String,
    val save: String,
    val cancel: String,
    val scheduleNameLabel: String,
    val startTimeLabel: String,
    val endTimeLabel: String,
    val daysLabel: String,
    val everyDay: String,
    val weekdays: String,
    val overnightBadge: String,
    val emptySchedulesTitle: String,
    val emptySchedulesBody: String,
    val quickPresets: String,
    val presetPrayer: String,
    val presetMeeting: String,
    val presetSleep: String,
    val presetStudy: String,
    val permissionsTitle: String,
    val permDnd: String,
    val permNotifications: String,
    val permExactAlarm: String,
    val permBattery: String,
    val languageTitle: String,
    val activityTitle: String,
    val clearActivity: String,
    val noActivityYet: String,
    val missingDndToast: String,
    val sourceLabel: (TimerSource) -> String,
    val historyLabel: (HistoryEventType) -> String,
    val dayShort: (Int) -> String,
    val formatDuration: (Int) -> String
)

private fun urduStrings() = AppStrings(
    appTitle = "آٹو ان میوٹ",
    tabTimer = "ٹائمر",
    tabPrayer = "نماز",
    tabSchedules = "شیڈول",
    tabSettings = "سیٹنگز",
    prayerTitle = "نماز کے اوقات",
    prayerSubtitle = "ہر نماز کا شروع (سائلنٹ) اور ختم (نارمل) وقت خود طے کریں",
    nextPrayerLabel = "اگلی نماز",
    noPrayerEnabled = "ابھی کوئی نماز آن نہیں ہے — اپنے مقامی اوقات سیٹ کر کے آن کریں",
    enableAll = "سب آن کریں",
    disableAll = "سب بند کریں",
    silentAtLabel = "بند (سائلنٹ)",
    normalAtLabel = "آن (نارمل)",
    fridayOnlyBadge = "صرف جمعہ",
    dhuhrSkippedOnFridayNote = "جمعہ کے دن جمعہ ٹائم لاگو ہو گا",
    prayerSettingsTitle = "نماز کے دوران سیٹنگز",
    modeNormal = "نارمل",
    modeVibrate = "وائبریٹ",
    modeSilent = "سائلنٹ",
    dndRequiredTitle = "DND اجازت ضروری ہے",
    dndRequiredBody = "فون کو سائلنٹ اور واپس نارمل کرنے کے لیے براہ کرم 'Do Not Disturb' اجازت آن کریں۔",
    grantPermission = "اجازت دیں",
    granted = "فعال",
    needed = "درکار",
    activeTimerTitle = "عارضی سائلنٹ فعال ہے",
    restoresAt = "واپس نارمل ہو گا:",
    extend15 = "+15 منٹ",
    restoreNow = "ابھی نارمل کریں",
    cancelTimer = "ٹائمر منسوخ",
    tempSilentTitle = "عارضی سائلنٹ ٹائمر",
    tempSilentSubtitle = "مقررہ وقت کے بعد فون خود بخود نارمل موڈ پر واپس آ جائے گا",
    durationLabel = "دورانیہ",
    targetModeLabel = "فون موڈ",
    restoreVolumeLabel = "بحال ہونے پر والیوم",
    previousVolume = "پچھلا والیوم",
    fixedVolume = "مقررہ والیوم",
    startSilentTimer = "سائلنٹ ٹائمر شروع کریں",
    minutesShort = "منٹ",
    hoursShort = "گھنٹہ",
    autoDetectTitle = "خودکار سائلنٹ شناخت",
    autoDetectSubtitleOn = { min -> "فون سائلنٹ کرنے کے $min منٹ بعد خود نارمل ہو جائے گا" },
    autoDetectSubtitleOff = "بند ہے — دستی سائلنٹ پر ٹائمر نہیں لگے گا",
    autoDetectScopeLabel = "کون سا موڈ پہچانا جائے",
    scopeSilentOnly = "صرف سائلنٹ",
    scopeSilentAndVibrate = "سائلنٹ اور وائبریٹ",
    notifyOnUnmute = "نارمل ہونے پر اطلاع دیں",
    schedulesTitle = "روزانہ کے شیڈول",
    addSchedule = "نیا شیڈول",
    editSchedule = "شیڈول تبدیل کریں",
    deleteSchedule = "حذف کریں",
    save = "محفوظ کریں",
    cancel = "منسوخ",
    scheduleNameLabel = "شیڈول کا نام",
    startTimeLabel = "شروع ہونے کا وقت",
    endTimeLabel = "ختم ہونے کا وقت",
    daysLabel = "دن منتخب کریں",
    everyDay = "روزانہ",
    weekdays = "پیر تا جمعہ",
    overnightBadge = "رات بھر",
    emptySchedulesTitle = "ابھی کوئی شیڈول نہیں",
    emptySchedulesBody = "نماز، میٹنگ یا رات کے آرام کے لیے روزانہ کا خودکار شیڈول شامل کریں۔",
    quickPresets = "فوری شیڈول",
    presetPrayer = "نماز",
    presetMeeting = "میٹنگ",
    presetSleep = "رات کا آرام",
    presetStudy = "مطالعہ",
    permissionsTitle = "اجازتیں اور سسٹم سیٹ اپ",
    permDnd = "Do Not Disturb رسائی",
    permNotifications = "نوٹیفکیشن اجازت",
    permExactAlarm = "درست وقت کے الارم",
    permBattery = "بیٹری کی پابندی سے استثنا",
    languageTitle = "زبان",
    activityTitle = "حالیہ سرگرمی",
    clearActivity = "صاف کریں",
    noActivityYet = "ابھی کوئی سرگرمی ریکارڈ نہیں ہوئی",
    missingDndToast = "پہلے DND رسائی کی اجازت دیں",
    sourceLabel = { source ->
        when (source) {
            TimerSource.MANUAL -> "دستی ٹائمر"
            TimerSource.AUTO_DETECT -> "خودکار شناخت"
            TimerSource.SCHEDULE -> "روزانہ شیڈول"
            TimerSource.QUICK_TILE -> "کوئیک ٹائل"
        }
    },
    historyLabel = { type ->
        when (type) {
            HistoryEventType.MANUAL_SILENT -> "دستی سائلنٹ شروع ہوا"
            HistoryEventType.AUTO_DETECTED -> "سائلنٹ خودکار طور پر پہچانا گیا"
            HistoryEventType.SCHEDULE_STARTED -> "شیڈول شروع ہوا"
            HistoryEventType.UNMUTED -> "فون نارمل موڈ پر واپس آیا"
            HistoryEventType.EXTENDED -> "ٹائمر میں اضافہ کیا گیا"
            HistoryEventType.CANCELLED -> "ٹائمر منسوخ کیا گیا"
            HistoryEventType.PERMISSION_MISSING -> "DND اجازت موجود نہیں تھی"
        }
    },
    dayShort = { calDay ->
        when (calDay) {
            Calendar.MONDAY -> "پیر"
            Calendar.TUESDAY -> "منگل"
            Calendar.WEDNESDAY -> "بدھ"
            Calendar.THURSDAY -> "جمعرات"
            Calendar.FRIDAY -> "جمعہ"
            Calendar.SATURDAY -> "ہفتہ"
            Calendar.SUNDAY -> "اتوار"
            else -> ""
        }
    },
    formatDuration = { min ->
        when {
            min < 60 -> "$min منٹ"
            min % 60 == 0 -> "${min / 60} گھنٹہ"
            else -> "${min / 60} گھنٹہ ${min % 60} منٹ"
        }
    }
)

private fun englishStrings() = AppStrings(
    appTitle = "Auto Unmute",
    tabTimer = "Timer",
    tabPrayer = "Prayer",
    tabSchedules = "Schedules",
    tabSettings = "Settings",
    prayerTitle = "Prayer Times",
    prayerSubtitle = "Set exact silent and auto-unmute times for each prayer",
    nextPrayerLabel = "Next Prayer",
    noPrayerEnabled = "No prayers enabled yet — set your local times and turn them on",
    enableAll = "Enable All",
    disableAll = "Disable All",
    silentAtLabel = "Silent at",
    normalAtLabel = "Normal at",
    fridayOnlyBadge = "Friday only",
    dhuhrSkippedOnFridayNote = "Jummah replaces Dhuhr on Fridays",
    prayerSettingsTitle = "Prayer Silent Settings",
    modeNormal = "Normal",
    modeVibrate = "Vibrate",
    modeSilent = "Silent",
    dndRequiredTitle = "DND Access Required",
    dndRequiredBody = "Grant Do Not Disturb access so the app can switch between Silent and Normal mode.",
    grantPermission = "Grant",
    granted = "Active",
    needed = "Needed",
    activeTimerTitle = "Temporary Silent Active",
    restoresAt = "Restores at",
    extend15 = "+15 min",
    restoreNow = "Unmute Now",
    cancelTimer = "Cancel Timer",
    tempSilentTitle = "Temporary Silent Timer",
    tempSilentSubtitle = "Automatically switches your phone back to Normal mode when time runs out",
    durationLabel = "Duration",
    targetModeLabel = "Mode",
    restoreVolumeLabel = "Restore Volume",
    previousVolume = "Previous",
    fixedVolume = "Fixed",
    startSilentTimer = "Start Silent Timer",
    minutesShort = "min",
    hoursShort = "hr",
    autoDetectTitle = "Auto-Detect Silent Mode",
    autoDetectSubtitleOn = { min -> "Auto-restores $min min after you silence the phone" },
    autoDetectSubtitleOff = "Off — manual silences won't start a timer",
    autoDetectScopeLabel = "Trigger when changed to",
    scopeSilentOnly = "Silent only",
    scopeSilentAndVibrate = "Silent & Vibrate",
    notifyOnUnmute = "Notify when restored to Normal",
    schedulesTitle = "Daily Schedules",
    addSchedule = "New Schedule",
    editSchedule = "Edit Schedule",
    deleteSchedule = "Delete",
    save = "Save",
    cancel = "Cancel",
    scheduleNameLabel = "Schedule Name",
    startTimeLabel = "Start Time",
    endTimeLabel = "End Time",
    daysLabel = "Repeat Days",
    everyDay = "Every day",
    weekdays = "Weekdays",
    overnightBadge = "Overnight",
    emptySchedulesTitle = "No schedules yet",
    emptySchedulesBody = "Add recurring silent windows for prayer, meetings, study, or sleep.",
    quickPresets = "Quick Presets",
    presetPrayer = "Prayer",
    presetMeeting = "Meeting",
    presetSleep = "Sleep",
    presetStudy = "Study",
    permissionsTitle = "Permissions & System Setup",
    permDnd = "Do Not Disturb Access",
    permNotifications = "Notifications",
    permExactAlarm = "Exact Alarms",
    permBattery = "Battery Optimization Exemption",
    languageTitle = "Language",
    activityTitle = "Recent Activity",
    clearActivity = "Clear",
    noActivityYet = "No activity recorded yet",
    missingDndToast = "Please grant Do Not Disturb access first",
    sourceLabel = { source ->
        when (source) {
            TimerSource.MANUAL -> "Manual Timer"
            TimerSource.AUTO_DETECT -> "Auto-Detected"
            TimerSource.SCHEDULE -> "Daily Schedule"
            TimerSource.QUICK_TILE -> "Quick Tile"
        }
    },
    historyLabel = { type ->
        when (type) {
            HistoryEventType.MANUAL_SILENT -> "Manual silent started"
            HistoryEventType.AUTO_DETECTED -> "Auto-detected silence"
            HistoryEventType.SCHEDULE_STARTED -> "Schedule started"
            HistoryEventType.UNMUTED -> "Restored to Normal"
            HistoryEventType.EXTENDED -> "Timer extended"
            HistoryEventType.CANCELLED -> "Timer cancelled"
            HistoryEventType.PERMISSION_MISSING -> "DND permission missing"
        }
    },
    dayShort = { calDay ->
        when (calDay) {
            Calendar.MONDAY -> "Mon"
            Calendar.TUESDAY -> "Tue"
            Calendar.WEDNESDAY -> "Wed"
            Calendar.THURSDAY -> "Thu"
            Calendar.FRIDAY -> "Fri"
            Calendar.SATURDAY -> "Sat"
            Calendar.SUNDAY -> "Sun"
            else -> ""
        }
    },
    formatDuration = { min ->
        when {
            min < 60 -> "${min}m"
            min % 60 == 0 -> "${min / 60}h"
            else -> "${min / 60}h ${min % 60}m"
        }
    }
)

fun stringsFor(language: AppLanguage): AppStrings =
    if (language == AppLanguage.URDU) urduStrings() else englishStrings()
