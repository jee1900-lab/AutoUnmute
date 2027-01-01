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
    val formatDuration: (Int) -> String,
    // Beep & Lock Screen settings
    val soundAndDisplayTitle: String,
    val beepAlertsTitle: String,
    val beepAlertsSubtitle: String,
    val testMuteBeep: String,
    val testUnmuteBeep: String,
    val lockscreenCountdownTitle: String,
    val lockscreenCountdownSubtitle: String,
    val widgetTipTitle: String,
    val widgetTipBody: String,
    // Full-Year Date Alarms
    val schedulesTabDaily: String,
    val schedulesTabYearly: String,
    val addDateAlarm: String,
    val editDateAlarm: String,
    val dateAlarmTitleLabel: String,
    val dateAlarmNoteLabel: String,
    val pickDateLabel: String,
    val pickTimeLabel: String,
    val repeatYearlyLabel: String,
    val repeatYearlySubtitle: String,
    val alsoSilenceLabel: String,
    val alsoSilenceSubtitle: String,
    val dateAlarmBellHint: String,
    val emptyDateAlarmsTitle: String,
    val emptyDateAlarmsBody: String,
    val dateAlarmPastWarning: String,
    val dateAlarmToday: String,
    val dateAlarmTomorrow: String,
    val dateAlarmDaysLeft: (Long) -> String,
    val dateAlarmExpired: String,
    val presetDoctor: String,
    val presetBill: String,
    val presetAnniversary: String,
    val presetEvent: String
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
            HistoryEventType.DATE_ALARM_TRIGGERED -> "تاریخ الارم کی گھنٹی بجی"
            HistoryEventType.DATE_ALARM_SNOOZED -> "تاریخ الارم 10 منٹ مؤخر"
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
    },
    soundAndDisplayTitle = "بیپ آواز اور لاک اسکرین",
    beepAlertsTitle = "میوٹ اور ان میوٹ پر بیپ آواز",
    beepAlertsSubtitle = "بند ہوتے وقت 3 بیپ (بیپ بیپ بیپ) اور آن ہوتے وقت 2 بیپ کی واضح آواز",
    testMuteBeep = "میوٹ بیپ چیک کریں",
    testUnmuteBeep = "ان میوٹ بیپ چیک کریں",
    lockscreenCountdownTitle = "لاک اسکرین پر کاؤنٹ ڈاؤن ٹائمر",
    lockscreenCountdownSubtitle = "موبائل جیب سے نکالتے ہی اسکرین پر لائیو باقی وقت دیکھیں",
    widgetTipTitle = "ہوم اسکرین ویجیٹ بھی دستیاب ہے",
    widgetTipBody = "اپنی اسکرین پر لائیو ٹائمر دیکھنے کے لیے 'Auto Unmute' ویجیٹ شامل کریں۔",
    schedulesTabDaily = "روزانہ شیڈول",
    schedulesTabYearly = "تاریخ و سال الارم",
    addDateAlarm = "نیا تاریخ الارم",
    editDateAlarm = "تاریخ الارم تبدیل کریں",
    dateAlarmTitleLabel = "شیڈول / یاد دہانی کا نام",
    dateAlarmNoteLabel = "تفصیل (اختیاری)",
    pickDateLabel = "تاریخ / مہینہ / سال",
    pickTimeLabel = "وقت",
    repeatYearlyLabel = "ہر سال دہرائیں",
    repeatYearlySubtitle = "اسی تاریخ اور مہینے پر ہر سال الارم بجے گا",
    alsoSilenceLabel = "الارم پر فون سائلنٹ بھی کریں",
    alsoSilenceSubtitle = "الارم کے ساتھ عارضی سائلنٹ ٹائمر بھی شروع ہو جائے گا",
    dateAlarmBellHint = "الارم کی گھنٹی اس وقت بجے گی",
    emptyDateAlarmsTitle = "ابھی کوئی تاریخ الارم نہیں",
    emptyDateAlarmsBody = "2027، 2028، 2030 یا کسی بھی سال کی تاریخ، مہینہ اور وقت سیٹ کریں — مقررہ وقت پر الارم کی طرح گھنٹی بجے گی۔",
    dateAlarmPastWarning = "یہ تاریخ اور وقت گزر چکا ہے — براہ کرم آئندہ کی تاریخ منتخب کریں۔",
    dateAlarmToday = "آج",
    dateAlarmTomorrow = "کل",
    dateAlarmDaysLeft = { days -> "$days دن باقی" },
    dateAlarmExpired = "مکمل ہو گیا",
    presetDoctor = "ڈاکٹر",
    presetBill = "بل ادائیگی",
    presetAnniversary = "سالگرہ",
    presetEvent = "اہم کام"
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
            HistoryEventType.DATE_ALARM_TRIGGERED -> "Date alarm bell rang"
            HistoryEventType.DATE_ALARM_SNOOZED -> "Date alarm snoozed 10m"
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
    },
    soundAndDisplayTitle = "Beep Alerts & Lock Screen",
    beepAlertsTitle = "Beep on Mute & Unmute",
    beepAlertsSubtitle = "Plays 3 beeps when muting and 2 rising beeps when unmuting",
    testMuteBeep = "Test Mute Beep",
    testUnmuteBeep = "Test Unmute Beep",
    lockscreenCountdownTitle = "Lock Screen Countdown Timer",
    lockscreenCountdownSubtitle = "See live ticking countdown directly on your lock screen",
    widgetTipTitle = "Home Screen Widget Available",
    widgetTipBody = "Add the 'Auto Unmute' widget to your home screen for a live countdown at a glance.",
    schedulesTabDaily = "Daily",
    schedulesTabYearly = "Date Alarms",
    addDateAlarm = "New Date Alarm",
    editDateAlarm = "Edit Date Alarm",
    dateAlarmTitleLabel = "Reminder Title",
    dateAlarmNoteLabel = "Note (optional)",
    pickDateLabel = "Date / Month / Year",
    pickTimeLabel = "Time",
    repeatYearlyLabel = "Repeat every year",
    repeatYearlySubtitle = "Rings on this date and month every year",
    alsoSilenceLabel = "Also silence phone",
    alsoSilenceSubtitle = "Start a temporary silent timer when the alarm rings",
    dateAlarmBellHint = "Alarm bell rings at this time",
    emptyDateAlarmsTitle = "No date alarms yet",
    emptyDateAlarmsBody = "Schedule any date in 2027, 2028, 2030, or up to 2100 — your phone will ring like an alarm bell when the day arrives.",
    dateAlarmPastWarning = "That date and time has already passed — please pick a future date.",
    dateAlarmToday = "Today",
    dateAlarmTomorrow = "Tomorrow",
    dateAlarmDaysLeft = { days -> "$days days left" },
    dateAlarmExpired = "Completed",
    presetDoctor = "Doctor",
    presetBill = "Bill Due",
    presetAnniversary = "Anniversary",
    presetEvent = "Event"
)

fun stringsFor(language: AppLanguage): AppStrings =
    if (language == AppLanguage.URDU) urduStrings() else englishStrings()
