# Auto Unmute (آٹو ان میوٹ) — Project Notes & Handoff

## Summary
- **Project:** `AutoUnmute` (saved in Antigravity project `AutoUnmute`)
- **Package:** `com.autounmute.app`
- **Repository:** https://github.com/jee1900-lab/AutoUnmute (`main` branch)
- **Current Release:** `v1.0.0` — https://github.com/jee1900-lab/AutoUnmute/releases/tag/v1.0.0
- **Direct APK Download:** https://github.com/jee1900-lab/AutoUnmute/raw/main/releases/AutoUnmute-v1.0.0.apk (`15.1 MB`, debug APK)
- **Default Language:** Urdu (`ur`, RTL) with in-app toggle to English (`en`, LTR)

## What Has Been Built (v1.0.0)
User selected **Option 3** (all features combined) plus a dedicated **Prayer Times (نماز کے اوقات)** tab:
1. **Timer Tab (`TimerScreen`)**
   - Manual temporary silent/vibrate timer (`15m–240m`, quick chips + slider).
   - Restore volume option (previous saved volume or fixed `20–100%`).
   - Live countdown ring with `+15 min`, `Restore Now`, and `Cancel` actions (mirrored in notification).
   - Quick toggle card for Auto-Detect.
2. **Prayer Tab (`PrayerScreen`)**
   - 6 configurable prayer slots: **Fajr (فجر), Dhuhr (ظہر), Jummah (جمعہ), Asr (عصر), Maghrib (مغرب), Isha (عشاء)**.
   - Exact **Silent at** and **Normal at** time pickers + quick duration chips (`10/15/20/25/30` min; Jummah `30/45/60/75` min).
   - All prayers default to **OFF** until the user sets local masjid times and enables them.
   - When **Jummah** is enabled, **Dhuhr** automatically skips Fridays.
   - Live **Next Prayer** summary card with countdown, shared Silent/Vibrate mode, restore volume slider, and Enable All / Disable All actions.
3. **Schedules Tab (`SchedulesScreen`)**
   - Custom recurring daily schedules (including overnight ranges like `23:00 → 06:30`).
   - Preset chips, day-of-week filters, edit/delete/toggle.
4. **Settings Tab (`SettingsScreen`)**
   - Auto-detect config (`Silent only` vs `Silent & Vibrate`, default duration, notify on unmute).
   - Live permissions checklist: DND Policy Access, Notifications (`POST_NOTIFICATIONS`), Exact Alarms, Battery Optimization Exemption.
   - Language switch (`اردو` / `English`).
   - Recent activity log with clear button.
5. **System Integration**
   - `RingerMonitorService` (foreground `specialUse` service listening to `RINGER_MODE_CHANGED_ACTION` with app-initiated change loop guard).
   - `QuickSilentTileService` (one-tap Quick Settings tile).
   - `AlarmScheduler` (`setExactAndAllowWhileIdle` with fallback) & `BootReceiver` (restores timers, schedules, and prayer alarms after reboot/time change).

## Key Files
- `app/src/main/java/com/autounmute/app/MainActivity.kt` — App host, RTL/LTR layout direction, 4-tab navigation.
- `app/src/main/java/com/autounmute/app/ui/Screens.kt` — Timer, Schedules, and Settings screens.
- `app/src/main/java/com/autounmute/app/ui/PrayerScreen.kt` — Prayer Times screen.
- `app/src/main/java/com/autounmute/app/ui/ScheduleEditorDialog.kt` — Add/edit custom schedule modal.
- `app/src/main/java/com/autounmute/app/ui/Strings.kt` — Full Urdu & English translations.
- `app/src/main/java/com/autounmute/app/data/PrefsStore.kt` — SharedPreferences + JSON persistence + reactive version flow.
- `app/src/main/java/com/autounmute/app/system/TimerCoordinator.kt` — Central coordinator for manual timers, auto-detect, schedules, and prayer slots.
- `app/src/main/java/com/autounmute/app/util/PrayerScheduleHelper.kt` — Prayer slots, Jummah Friday override, and next-prayer lookup.
- `app/src/main/java/com/autounmute/app/util/ScheduleCalculator.kt` — Next-trigger calculation including overnight & weekday wrap.
- `app/src/test/java/com/autounmute/app/` — Unit tests (`ScheduleCalculatorTest`, `PrayerScheduleHelperTest`).

## Build & Verification
- Last command: `gradle testDebugUnitTest assembleDebug --no-daemon`
- Result: `BUILD SUCCESSFUL` (0 errors, 0 warnings)
- Unit tests: **10/10 passed** (5 in `ScheduleCalculatorTest`, 5 in `PrayerScheduleHelperTest`)
- Note: GitHub release-asset upload via `uploads.github.com` returned HTTP 401 with the scoped integration token, so the APK is committed under `releases/AutoUnmute-v1.0.0.apk` for direct `github.com/raw` download.

## Status / Next Step
- User has tested `v1.0.0` on their phone and said it works well overall, and wants to think through some changes to request next.
- Ready to resume right from here when the user shares the desired changes (then rebuild, re-test, bump version/tag, and update `releases/` APK on GitHub).
