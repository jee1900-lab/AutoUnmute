package com.autounmute.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import com.autounmute.app.AlarmRingingActivity
import com.autounmute.app.AutoUnmuteApp
import com.autounmute.app.R
import com.autounmute.app.data.AppLanguage
import com.autounmute.app.receiver.AlarmReceiver
import com.autounmute.app.system.BeepPlayer

/**
 * Foreground service that rings a looping alarm bell + vibration for full-year date reminders,
 * shows a full-screen high-priority notification, and auto-stops after 2 minutes.
 */
class AlarmBellService : Service() {

    private var mediaPlayer: MediaPlayer? = null
    private var vibrator: Vibrator? = null
    private val handler = Handler(Looper.getMainLooper())
    private var autoStopRunnable: Runnable? = null

    private var currentReminderId: String = ""
    private var currentTitle: String = ""
    private var currentNote: String = ""
    private var currentDateTime: String = ""

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_STOP -> {
                stopAlarmAndSelf()
                return START_NOT_STICKY
            }
            ACTION_SNOOZE -> {
                val reminderId = intent.getStringExtra(EXTRA_REMINDER_ID) ?: currentReminderId
                val title = intent.getStringExtra(EXTRA_TITLE) ?: currentTitle
                val note = intent.getStringExtra(EXTRA_NOTE) ?: currentNote
                val dateTime = intent.getStringExtra(EXTRA_DATE_TIME) ?: currentDateTime
                if (reminderId.isNotBlank()) {
                    val coordinator = (application as AutoUnmuteApp).coordinator
                    coordinator.snoozeDateReminder(reminderId, title, note, dateTime, 10)
                }
                stopAlarmAndSelf()
                return START_NOT_STICKY
            }
            else -> {
                currentReminderId = intent?.getStringExtra(EXTRA_REMINDER_ID).orEmpty()
                currentTitle = intent?.getStringExtra(EXTRA_TITLE).orEmpty()
                currentNote = intent?.getStringExtra(EXTRA_NOTE).orEmpty()
                currentDateTime = intent?.getStringExtra(EXTRA_DATE_TIME).orEmpty()

                startForegroundAlarmNotification()
                startRinging()
                scheduleAutoStop()
            }
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        stopRinging()
        autoStopRunnable?.let { handler.removeCallbacks(it) }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun startForegroundAlarmNotification() {
        val prefs = (application as AutoUnmuteApp).coordinator.prefs
        val isUrdu = prefs.language == AppLanguage.URDU
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_DATE_ALARM,
                if (isUrdu) "تاریخ کے الارم" else "Date Schedule Alarms",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = if (isUrdu) {
                    "مقررہ تاریخ اور وقت پر بجنے والا الارم"
                } else {
                    "Rings like an alarm bell when a scheduled date arrives"
                }
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                setSound(null, null) // Sound played directly by MediaPlayer on USAGE_ALARM
                enableVibration(false)
                setBypassDnd(true)
            }
            nm.createNotificationChannel(channel)
        }

        val fullScreenIntent = Intent(this, AlarmRingingActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(EXTRA_REMINDER_ID, currentReminderId)
            putExtra(EXTRA_TITLE, currentTitle)
            putExtra(EXTRA_NOTE, currentNote)
            putExtra(EXTRA_DATE_TIME, currentDateTime)
        }
        val fullScreenPi = PendingIntent.getActivity(
            this,
            5001,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val dismissIntent = Intent(this, AlarmBellService::class.java).apply {
            action = ACTION_STOP
        }
        val dismissPi = PendingIntent.getService(
            this,
            5002,
            dismissIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val snoozeIntent = Intent(this, AlarmBellService::class.java).apply {
            action = ACTION_SNOOZE
            putExtra(EXTRA_REMINDER_ID, currentReminderId)
            putExtra(EXTRA_TITLE, currentTitle)
            putExtra(EXTRA_NOTE, currentNote)
            putExtra(EXTRA_DATE_TIME, currentDateTime)
        }
        val snoozePi = PendingIntent.getService(
            this,
            5003,
            snoozeIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val heading = if (isUrdu) "آج کا شیڈول الارم!" else "Scheduled Date Alarm!"
        val body = buildString {
            append(currentTitle.ifBlank { heading })
            if (currentDateTime.isNotBlank()) {
                append(" • ")
                append(currentDateTime)
            }
        }

        val notification = NotificationCompat.Builder(this, CHANNEL_DATE_ALARM)
            .setSmallIcon(R.drawable.ic_bell)
            .setContentTitle(heading)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(
                if (currentNote.isNotBlank()) "$body\n$currentNote" else body
            ))
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setContentIntent(fullScreenPi)
            .setFullScreenIntent(fullScreenPi, true)
            .addAction(
                0,
                if (isUrdu) "بند کریں" else "Dismiss",
                dismissPi
            )
            .addAction(
                0,
                if (isUrdu) "+10 منٹ" else "Snooze 10m",
                snoozePi
            )
            .build()

        runCatching {
            val type = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            } else {
                0
            }
            ServiceCompat.startForeground(
                this,
                NOTIFICATION_ALARM_ID,
                notification,
                type
            )
        }

        // Also launch activity directly if permitted (covers older Android / unlocked screen)
        runCatching { startActivity(fullScreenIntent) }
    }

    private fun startRinging() {
        stopRinging()
        val alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)

        if (alarmUri != null) {
            val started = runCatching {
                mediaPlayer = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ALARM)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    setDataSource(this@AlarmBellService, alarmUri)
                    isLooping = true
                    prepare()
                    start()
                }
            }.isSuccess
            if (!started) {
                BeepPlayer.playUnmuteBeeps(this, enabled = true)
            }
        } else {
            BeepPlayer.playUnmuteBeeps(this, enabled = true)
        }

        runCatching {
            vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vm.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            if (vibrator?.hasVibrator() == true) {
                val pattern = longArrayOf(0L, 600L, 400L, 600L, 400L)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator?.vibrate(VibrationEffect.createWaveform(pattern, 0))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator?.vibrate(pattern, 0)
                }
            }
        }
    }

    private fun stopRinging() {
        runCatching {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        }
        mediaPlayer = null
        runCatching { vibrator?.cancel() }
        vibrator = null
    }

    private fun scheduleAutoStop() {
        autoStopRunnable?.let { handler.removeCallbacks(it) }
        val r = Runnable { stopAlarmAndSelf() }
        autoStopRunnable = r
        handler.postDelayed(r, AUTO_STOP_MILLIS)
    }

    private fun stopAlarmAndSelf() {
        stopRinging()
        autoStopRunnable?.let { handler.removeCallbacks(it) }
        sendBroadcast(Intent(AlarmReceiver.ACTION_ALARM_DISMISSED).setPackage(packageName))
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    companion object {
        const val CHANNEL_DATE_ALARM = "auto_unmute_date_alarm"
        const val NOTIFICATION_ALARM_ID = 205

        const val ACTION_START = "com.autounmute.app.ALARM_BELL_START"
        const val ACTION_STOP = "com.autounmute.app.ALARM_BELL_STOP"
        const val ACTION_SNOOZE = "com.autounmute.app.ALARM_BELL_SNOOZE"

        const val EXTRA_REMINDER_ID = "extra_reminder_id"
        const val EXTRA_TITLE = "extra_reminder_title"
        const val EXTRA_NOTE = "extra_reminder_note"
        const val EXTRA_DATE_TIME = "extra_reminder_datetime"

        private const val AUTO_STOP_MILLIS = 120_000L // 2 minutes safety stop
    }
}
