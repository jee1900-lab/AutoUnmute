package com.autounmute.app.system

import android.app.AlarmManager
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import com.autounmute.app.data.PrefsStore
import com.autounmute.app.data.SilentMode
import kotlin.math.roundToInt

class AudioController(
    private val context: Context,
    private val prefs: PrefsStore
) {
    private val audioManager =
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val notificationManager =
        context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    fun hasDndAccess(): Boolean = notificationManager.isNotificationPolicyAccessGranted

    fun canScheduleExactAlarms(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            am.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun isIgnoringBatteryOptimizations(): Boolean {
        val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        return pm.isIgnoringBatteryOptimizations(context.packageName)
    }

    fun getCurrentRingerMode(): Int = audioManager.ringerMode

    fun getCurrentRingVolumePercent(): Int {
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_RING).coerceAtLeast(1)
        val cur = audioManager.getStreamVolume(AudioManager.STREAM_RING)
        return ((cur.toFloat() / max) * 100f).roundToInt()
    }

    fun getMaxRingVolume(): Int =
        audioManager.getStreamMaxVolume(AudioManager.STREAM_RING).coerceAtLeast(1)

    fun saveCurrentRingVolumeIfNormal() {
        if (audioManager.ringerMode == AudioManager.RINGER_MODE_NORMAL) {
            val cur = audioManager.getStreamVolume(AudioManager.STREAM_RING)
            if (cur > 0) {
                prefs.savedPreviousRingVolume = cur
            }
        }
    }

    /**
     * Switches device into Silent or Vibrate mode.
     * Returns true if applied successfully, false if DND access is missing or blocked.
     */
    fun applySilentMode(mode: SilentMode): Boolean {
        if (mode == SilentMode.SILENT && !hasDndAccess()) {
            return false
        }
        return try {
            saveCurrentRingVolumeIfNormal()
            prefs.lastAppInitiatedChangeMillis = System.currentTimeMillis()
            val target = when (mode) {
                SilentMode.SILENT -> AudioManager.RINGER_MODE_SILENT
                SilentMode.VIBRATE -> AudioManager.RINGER_MODE_VIBRATE
            }
            audioManager.ringerMode = target
            true
        } catch (_: SecurityException) {
            false
        }
    }

    /**
     * Restores device to Normal ring mode and sets volume.
     * If [restoreVolumePercent] is -1, restores previously saved ring volume (or ~70%).
     * Returns true if restored successfully.
     */
    fun restoreNormalMode(restoreVolumePercent: Int = -1): Boolean {
        val currentlySilentOrDnd =
            audioManager.ringerMode == AudioManager.RINGER_MODE_SILENT ||
                notificationManager.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL

        if (currentlySilentOrDnd && !hasDndAccess()) {
            return false
        }

        return try {
            prefs.lastAppInitiatedChangeMillis = System.currentTimeMillis()
            if (hasDndAccess() &&
                notificationManager.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL
            ) {
                notificationManager.setInterruptionFilter(NotificationManager.INTERRUPTION_FILTER_ALL)
            }
            audioManager.ringerMode = AudioManager.RINGER_MODE_NORMAL

            val maxVol = getMaxRingVolume()
            val targetVol = if (restoreVolumePercent in 1..100) {
                ((restoreVolumePercent / 100f) * maxVol).roundToInt().coerceIn(1, maxVol)
            } else {
                val saved = prefs.savedPreviousRingVolume
                if (saved > 0) saved.coerceIn(1, maxVol) else (maxVol * 0.7f).roundToInt().coerceAtLeast(1)
            }
            audioManager.setStreamVolume(AudioManager.STREAM_RING, targetVol, 0)
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun openDndSettingsIntent(): Intent =
        Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

    fun openExactAlarmSettingsIntent(): Intent {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        } else {
            Intent(Settings.ACTION_SETTINGS).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
        }
    }

    fun openBatteryOptimizationIntent(): Intent =
        Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
            data = Uri.parse("package:${context.packageName}")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
}
