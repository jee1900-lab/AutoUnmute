# Auto Unmute (آٹو ان میوٹ) — Project Notes & Handoff

## Summary
- **Project:** `AutoUnmute` (saved in Antigravity project `AutoUnmute`)
- **Package:** `com.autounmute.app`
- **Repository:** https://github.com/jee1900-lab/AutoUnmute
- **Current Version:** `v1.1.0` (`versionCode = 2`)
- **Default Language:** Urdu (`ur`, RTL) with in-app toggle to English (`en`, LTR)

## What's New in v1.1.0
1. **Beep Alerts on Mute & Unmute (`BeepPlayer.kt`)**
   - Plays **3 crisp descending beeps** (`beep-beep-beep`) with subtle vibration **before** muting (manual timer, daily/prayer schedule) or via alarm stream upon auto-detection.
   - Plays **2 crisp rising beeps** when unmuting / restoring Normal mode.
   - Synthesized cleanly via `AudioTrack` PCM sine waves with 10ms fade-in/fade-out envelopes (no pops, zero extra audio asset bloat).
   - Settings card **"بیپ آواز اور لاک اسکرین" (Beep Alerts & Lock Screen)** with toggle (default ON) and live **Test Mute Beep** / **Test Unmute Beep** buttons.
2. **Live Lock-Screen Countdown Timer + Widget**
   - Upgraded ongoing silent timer notification to a dedicated silent lock-screen-visible channel (`auto_unmute_timer_lockscreen`, `IMPORTANCE_DEFAULT`, `VISIBILITY_PUBLIC`) with native Android countdown chronometer (`setUsesChronometer(true)` + `setChronometerCountDown(true)`), live progress bar, and quick action buttons (`ابھی نارمل کریں`, `+15 منٹ`, `منسوخ`).
   - Added toggle in Settings (`لاک اسکرین پر کاؤنٹ ڈاؤن ٹائمر`, default ON).
   - Added native home/lock-screen countdown widget (`TimerWidgetProvider`, `res/layout/widget_timer.xml`, `widgetCategory="home_screen|keyguard"`).
3. **Full-Year Date Schedule & Alarm Bell (`DateReminder`, `AlarmBellService`, `AlarmRingingActivity`)**
   - Inside the **Schedules (شیڈول)** tab, added a segmented switcher: **روزانہ شیڈول (Daily)** | **تاریخ و سال الارم (Date Alarms)**.
   - Users can pick any **date, month, and year** (2027, 2028, 2030, 2032, 2035, 2040, up to 2100) + exact time.
   - Supports optional **Repeat every year** (including leap-year Feb 29 handling) and optional **Also silence phone** when the alarm rings.
   - Uses `AlarmManager.setAlarmClock` for exact wake-up even in Doze mode; re-arms across reboots/time changes via `BootReceiver`.
   - Rings a looping **alarm bell** (`AlarmBellService` with `USAGE_ALARM` + vibration + 2-minute safety auto-stop) and opens a full-screen lock-screen alarm screen (`AlarmRingingActivity`) with **Dismiss** and **Snooze 10 min** actions.
   - Cards show countdown badges (`آج`, `کل`, `X دن باقی`, `مکمل ہو گیا`).

## Key Files Added / Updated (v1.1.0)
- `app/src/main/java/com/autounmute/app/system/BeepPlayer.kt` — Synthesized 3-beep mute & 2-beep unmute alerts.
- `app/src/main/java/com/autounmute/app/util/DateReminderCalculator.kt` — Multi-year date calculation, leap-year handling, days-until badges, Urdu/English formatting.
- `app/src/main/java/com/autounmute/app/service/AlarmBellService.kt` — Foreground looping alarm bell service with full-screen notification.
- `app/src/main/java/com/autounmute/app/AlarmRingingActivity.kt` — Lock-screen alarm UI with Dismiss and Snooze 10m.
- `app/src/main/java/com/autounmute/app/widget/TimerWidgetProvider.kt` — Live countdown home/lock-screen widget.
- `app/src/main/java/com/autounmute/app/ui/DateReminderEditorDialog.kt` — Full-year DatePickerDialog + TimePickerDialog modal.
- `app/src/main/res/layout/widget_timer.xml`, `app/src/main/res/xml/timer_widget_info.xml`, `app/src/main/res/drawable/widget_bg.xml` — Widget layout & metadata.
- `app/src/test/java/com/autounmute/app/DateReminderCalculatorTest.kt` — 6 new unit tests covering 2027–2040 dates, leap years, yearly repeats, and formatting.

## What Was Built in v1.0.0
1. **Timer Tab (`TimerScreen`)** — Manual temporary silent/vibrate timer (`15m–240m`), restore volume, live countdown ring, auto-detect quick card.
2. **Prayer Tab (`PrayerScreen`)** — 6 configurable prayer slots (Fajr, Dhuhr, Jummah overriding Dhuhr on Fridays, Asr, Maghrib, Isha).
3. **Schedules Tab (`SchedulesScreen`)** — Custom recurring daily schedules (including overnight ranges).
4. **Settings Tab (`SettingsScreen`)** — Auto-detect config, live permissions checklist, Urdu/English language switch, recent activity log.
5. **System Integration** — `RingerMonitorService`, `QuickSilentTileService`, `AlarmScheduler`, `BootReceiver`.

## Build & Verification (v1.1.0)
- Command: `gradle testDebugUnitTest assembleDebug --no-daemon` (using Google Maven Central mirror init script when `repo.maven.apache.org` rate-limits).
- Result: `BUILD SUCCESSFUL` (0 errors, 0 warnings).
- Unit tests: **16/16 passed** (`DateReminderCalculatorTest`: 6, `PrayerScheduleHelperTest`: 5, `ScheduleCalculatorTest`: 5).
- APK artifact: `releases/AutoUnmute-v1.1.0.apk`.
