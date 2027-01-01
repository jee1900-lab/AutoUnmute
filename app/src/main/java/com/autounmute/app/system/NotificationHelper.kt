package com.autounmute.app.system

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.autounmute.app.MainActivity
import com.autounmute.app.R
import com.autounmute.app.data.ActiveTimer
import com.autounmute.app.data.AppLanguage
import com.autounmute.app.data.PrefsStore
import com.autounmute.app.receiver.AlarmReceiver
import com.autounmute.app.util.ScheduleCalculator

class NotificationHelper(
    private val context: Context,
    private val prefs: PrefsStore
) {
    private val manager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    fun ensureChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val isUrdu = prefs.language == AppLanguage.URDU

            val monitorChannel = NotificationChannel(
                CHANNEL_MONITOR,
                if (isUrdu) "خودکار سائلنٹ نگرانی" else "Auto-Detect Monitor",
                NotificationManager.IMPORTANCE_MIN
            ).apply {
                description = if (isUrdu) {
                    "فون سائلنٹ ہونے پر خودکار ٹائمر لگانے کے لیے ہلکی سروس"
                } else {
                    "Keeps listening for ringer mode changes"
                }
                setShowBadge(false)
            }

            val timerChannel = NotificationChannel(
                CHANNEL_TIMER,
                if (isUrdu) "چلتا ہوا سائلنٹ ٹائمر" else "Active Silent Timer",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = if (isUrdu) {
                    "باقی وقت اور فوری نارمل کرنے کے بٹن دکھاتا ہے"
                } else {
                    "Shows remaining silent time and quick actions"
                }
                setSound(null, null)
                enableVibration(false)
            }

            val lockscreenTimerChannel = NotificationChannel(
                CHANNEL_TIMER_LOCKSCREEN,
                if (isUrdu) "لاک اسکرین کاؤنٹ ڈاؤن ٹائمر" else "Lock Screen Countdown Timer",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = if (isUrdu) {
                    "موبائل جیب سے نکالتے ہی لاک اسکرین پر لائیو کاؤنٹ ڈاؤن دکھاتا ہے"
                } else {
                    "Shows live ticking countdown directly on the lock screen"
                }
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                setSound(null, null)
                enableVibration(false)
                setShowBadge(false)
            }

            val eventChannel = NotificationChannel(
                CHANNEL_EVENTS,
                if (isUrdu) "آٹو ان میوٹ اطلاعات" else "Auto Unmute Alerts",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = if (isUrdu) {
                    "جب فون خود بخود نارمل موڈ پر واپس آئے"
                } else {
                    "Notifies when your phone is restored to normal mode"
                }
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                setShowBadge(true)
            }

            manager.createNotificationChannel(monitorChannel)
            manager.createNotificationChannel(timerChannel)
            manager.createNotificationChannel(lockscreenTimerChannel)
            manager.createNotificationChannel(eventChannel)
        }
    }

    fun buildMonitorNotification(activeTimer: ActiveTimer?): Notification {
        ensureChannels()
        val isUrdu = prefs.language == AppLanguage.URDU
        val openAppPi = openAppPendingIntent()
        val now = System.currentTimeMillis()

        return if (activeTimer != null && activeTimer.endTimeMillis > now) {
            val showOnLockscreen = prefs.showLockscreenCountdown
            val channelId = if (showOnLockscreen) CHANNEL_TIMER_LOCKSCREEN else CHANNEL_TIMER
            val endClock = ScheduleCalculator.formatTimestampClock(activeTimer.endTimeMillis)
            val remainingMs = (activeTimer.endTimeMillis - now).coerceAtLeast(0L)
            val totalMs = activeTimer.totalDurationMillis.coerceAtLeast(1L)
            val progressMax = (totalMs / 1000L).coerceIn(1L, Int.MAX_VALUE.toLong()).toInt()
            val progressVal = (remainingMs / 1000L).coerceIn(0L, progressMax.toLong()).toInt()

            val title = if (activeTimer.label.isNotBlank()) {
                if (isUrdu) "سائلنٹ (${activeTimer.label})" else "Silenced • ${activeTimer.label}"
            } else {
                if (isUrdu) "فون عارضی سائلنٹ ہے" else "Phone temporarily silenced"
            }
            val text = if (isUrdu) {
                "خود بخود نارمل ہو گا: $endClock"
            } else {
                "Auto-restores at $endClock"
            }
            NotificationCompat.Builder(context, channelId)
                .setSmallIcon(R.drawable.ic_bell_off)
                .setContentTitle(title)
                .setContentText(text)
                .setSubText(if (isUrdu) "باقی وقت" else "Remaining")
                .setContentIntent(openAppPi)
                .setWhen(activeTimer.endTimeMillis)
                .setShowWhen(true)
                .setUsesChronometer(true)
                .setChronometerCountDown(true)
                .setProgress(progressMax, progressVal, false)
                .setCategory(NotificationCompat.CATEGORY_PROGRESS)
                .setVisibility(
                    if (showOnLockscreen) NotificationCompat.VISIBILITY_PUBLIC
                    else NotificationCompat.VISIBILITY_PRIVATE
                )
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setSilent(true)
                .addAction(
                    0,
                    if (isUrdu) "ابھی نارمل کریں" else "Unmute Now",
                    actionPendingIntent(AlarmReceiver.ACTION_RESTORE_NOW, 2001)
                )
                .addAction(
                    0,
                    if (isUrdu) "+15 منٹ" else "+15m",
                    actionPendingIntent(AlarmReceiver.ACTION_EXTEND_15M, 2002)
                )
                .addAction(
                    0,
                    if (isUrdu) "منسوخ" else "Cancel",
                    actionPendingIntent(AlarmReceiver.ACTION_CANCEL_TIMER, 2003)
                )
                .setPriority(
                    if (showOnLockscreen) NotificationCompat.PRIORITY_HIGH
                    else NotificationCompat.PRIORITY_LOW
                )
                .build()
        } else {
            val title = if (isUrdu) {
                "آٹو ان میوٹ فعال ہے"
            } else {
                "Auto Unmute is active"
            }
            val text = if (isUrdu) {
                "سائلنٹ کرنے کے ${prefs.autoDetectDurationMinutes} منٹ بعد خود نارمل ہو گا"
            } else {
                "Auto-restores ${prefs.autoDetectDurationMinutes}m after silencing"
            }
            NotificationCompat.Builder(context, CHANNEL_MONITOR)
                .setSmallIcon(R.drawable.ic_bell)
                .setContentTitle(title)
                .setContentText(text)
                .setContentIntent(openAppPi)
                .setOngoing(true)
                .setSilent(true)
                .setPriority(NotificationCompat.PRIORITY_MIN)
                .build()
        }
    }

    fun showUnmutedNotification() {
        if (!prefs.notifyOnAutoUnmute) return
        ensureChannels()
        val isUrdu = prefs.language == AppLanguage.URDU
        val notification = NotificationCompat.Builder(context, CHANNEL_EVENTS)
            .setSmallIcon(R.drawable.ic_bell)
            .setContentTitle(if (isUrdu) "فون نارمل موڈ پر واپس آ گیا" else "Phone restored to Normal")
            .setContentText(
                if (isUrdu) "آپ کا رنگر اور والیوم بحال کر دیا گیا ہے"
                else "Your ringer mode and volume have been restored"
            )
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setContentIntent(openAppPendingIntent())
            .setAutoCancel(true)
            .build()
        runCatching { manager.notify(NOTIFICATION_EVENT_ID, notification) }
    }

    fun showPermissionMissingNotification() {
        ensureChannels()
        val isUrdu = prefs.language == AppLanguage.URDU
        val notification = NotificationCompat.Builder(context, CHANNEL_EVENTS)
            .setSmallIcon(R.drawable.ic_bell_off)
            .setContentTitle(if (isUrdu) "DND اجازت درکار ہے" else "DND access required")
            .setContentText(
                if (isUrdu) "فون کو سائلنٹ/نارمل کرنے کے لیے ایپ کھول کر اجازت دیں"
                else "Open Auto Unmute to grant Do Not Disturb access"
            )
            .setContentIntent(openAppPendingIntent())
            .setAutoCancel(true)
            .build()
        runCatching { manager.notify(NOTIFICATION_PERMISSION_ID, notification) }
    }

    fun updateTimerNotification(activeTimer: ActiveTimer?) {
        runCatching {
            if (activeTimer != null && activeTimer.endTimeMillis > System.currentTimeMillis()) {
                manager.notify(NOTIFICATION_TIMER_ID, buildMonitorNotification(activeTimer))
            } else {
                manager.cancel(NOTIFICATION_TIMER_ID)
            }
        }
    }

    private fun openAppPendingIntent(): PendingIntent {
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }
        return PendingIntent.getActivity(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun actionPendingIntent(action: String, requestCode: Int): PendingIntent {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
            this.action = action
        }
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        const val CHANNEL_MONITOR = "auto_unmute_monitor"
        const val CHANNEL_TIMER = "auto_unmute_timer"
        const val CHANNEL_TIMER_LOCKSCREEN = "auto_unmute_timer_lockscreen"
        const val CHANNEL_EVENTS = "auto_unmute_events"

        const val NOTIFICATION_MONITOR_ID = 101
        const val NOTIFICATION_TIMER_ID = 102
        const val NOTIFICATION_EVENT_ID = 103
        const val NOTIFICATION_PERMISSION_ID = 104
    }
}
