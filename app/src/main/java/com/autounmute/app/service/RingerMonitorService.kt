package com.autounmute.app.service

import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.media.AudioManager
import android.os.Build
import android.os.IBinder
import androidx.core.app.ServiceCompat
import com.autounmute.app.AutoUnmuteApp
import com.autounmute.app.data.AutoDetectScope
import com.autounmute.app.system.NotificationHelper
import com.autounmute.app.system.TimerCoordinator

/**
 * Lightweight foreground service that dynamically registers RINGER_MODE_CHANGED_ACTION
 * so manual volume-button / quick-settings silences trigger an auto-unmute timer.
 */
class RingerMonitorService : Service() {

    private lateinit var coordinator: TimerCoordinator
    private var receiverRegistered = false
    private var lastObservedMode: Int = AudioManager.RINGER_MODE_NORMAL

    private val ringerReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action != AudioManager.RINGER_MODE_CHANGED_ACTION) return
            val newMode = intent.getIntExtra(
                AudioManager.EXTRA_RINGER_MODE,
                coordinator.audio.getCurrentRingerMode()
            )
            if (newMode == lastObservedMode) return
            val previousMode = lastObservedMode
            lastObservedMode = newMode

            // Ignore changes triggered by our own app to avoid infinite loops
            if (coordinator.prefs.isRecentAppInitiatedChange()) {
                return
            }

            when (newMode) {
                AudioManager.RINGER_MODE_NORMAL -> {
                    coordinator.clearTimerIfUserUnmutedManually()
                }
                AudioManager.RINGER_MODE_SILENT -> {
                    if (coordinator.prefs.autoDetectEnabled) {
                        coordinator.startAutoDetectedTimer()
                    }
                }
                AudioManager.RINGER_MODE_VIBRATE -> {
                    val includeVibrate =
                        coordinator.prefs.autoDetectScope == AutoDetectScope.SILENT_AND_VIBRATE
                    if (coordinator.prefs.autoDetectEnabled &&
                        includeVibrate &&
                        previousMode != AudioManager.RINGER_MODE_SILENT
                    ) {
                        coordinator.startAutoDetectedTimer()
                    }
                }
            }
        }
    }

    override fun onCreate() {
        super.onCreate()
        coordinator = (application as AutoUnmuteApp).coordinator
        lastObservedMode = coordinator.audio.getCurrentRingerMode()
        registerRingerReceiver()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        promoteToForeground()

        val activeTimer = coordinator.prefs.activeTimer
        val hasValidTimer = activeTimer != null && activeTimer.endTimeMillis > System.currentTimeMillis()
        if (!coordinator.prefs.autoDetectEnabled && !hasValidTimer) {
            stopSelf()
            return START_NOT_STICKY
        }

        if (intent?.action == ACTION_REFRESH_NOTIFICATION) {
            promoteToForeground()
        }

        return START_STICKY
    }

    override fun onDestroy() {
        unregisterRingerReceiver()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun promoteToForeground() {
        val activeTimer = coordinator.prefs.activeTimer
        val notification = coordinator.notifications.buildMonitorNotification(activeTimer)
        runCatching {
            val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            } else {
                0
            }
            ServiceCompat.startForeground(
                this,
                NotificationHelper.NOTIFICATION_MONITOR_ID,
                notification,
                type
            )
        }
    }

    private fun registerRingerReceiver() {
        if (receiverRegistered) return
        val filter = IntentFilter(AudioManager.RINGER_MODE_CHANGED_ACTION)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(ringerReceiver, filter, RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(ringerReceiver, filter)
        }
        receiverRegistered = true
    }

    private fun unregisterRingerReceiver() {
        if (!receiverRegistered) return
        runCatching { unregisterReceiver(ringerReceiver) }
        receiverRegistered = false
    }

    companion object {
        const val ACTION_REFRESH_NOTIFICATION = "com.autounmute.app.ACTION_REFRESH_NOTIFICATION"
    }
}
