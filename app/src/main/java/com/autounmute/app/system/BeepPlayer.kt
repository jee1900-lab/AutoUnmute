package com.autounmute.app.system

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

/**
 * Generates crisp synthesized beep alerts for Mute (3 beeps) and Unmute (2 ascending beeps)
 * using AudioTrack on the alarm stream so they are clearly audible even when ringer is silent.
 */
object BeepPlayer {

    private const val SAMPLE_RATE = 44100
    private val executor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "AutoUnmute-BeepPlayer").apply { isDaemon = true }
    }
    private val isPlaying = AtomicBoolean(false)

    private data class ToneSegment(
        val frequencyHz: Double,
        val durationMs: Int,
        val silenceAfterMs: Int,
        val amplitude: Double = 0.75
    )

    private val MUTE_PATTERN = listOf(
        ToneSegment(frequencyHz = 920.0, durationMs = 130, silenceAfterMs = 95, amplitude = 0.8),
        ToneSegment(frequencyHz = 820.0, durationMs = 130, silenceAfterMs = 95, amplitude = 0.8),
        ToneSegment(frequencyHz = 700.0, durationMs = 170, silenceAfterMs = 60, amplitude = 0.85)
    )

    private val UNMUTE_PATTERN = listOf(
        ToneSegment(frequencyHz = 660.0, durationMs = 130, silenceAfterMs = 90, amplitude = 0.78),
        ToneSegment(frequencyHz = 990.0, durationMs = 210, silenceAfterMs = 60, amplitude = 0.85)
    )

    /**
     * Plays 3 distinct beep-beep-beep tones asynchronously, then runs [onComplete] on the
     * background thread (used to switch the device to silent AFTER the beeps finish).
     */
    fun playMuteBeeps(context: Context, enabled: Boolean, onComplete: () -> Unit = {}) {
        if (!enabled) {
            onComplete()
            return
        }
        executor.execute {
            try {
                playPattern(context.applicationContext, MUTE_PATTERN, vibrateOnEach = true)
            } finally {
                onComplete()
            }
        }
    }

    /**
     * Plays 2 clear ascending beep tones asynchronously to signal that sound is restored.
     */
    fun playUnmuteBeeps(context: Context, enabled: Boolean, onComplete: () -> Unit = {}) {
        if (!enabled) {
            onComplete()
            return
        }
        executor.execute {
            try {
                playPattern(context.applicationContext, UNMUTE_PATTERN, vibrateOnEach = true)
            } finally {
                onComplete()
            }
        }
    }

    private fun playPattern(
        context: Context,
        segments: List<ToneSegment>,
        vibrateOnEach: Boolean
    ) {
        if (!isPlaying.compareAndSet(false, true)) {
            return
        }
        var track: AudioTrack? = null
        try {
            val pcm = synthesizePattern(segments)
            val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
            val alarmVol = audioManager.getStreamVolume(AudioManager.STREAM_ALARM)
            val usage = if (alarmVol > 0) {
                AudioAttributes.USAGE_ALARM
            } else {
                AudioAttributes.USAGE_NOTIFICATION_EVENT
            }
            val contentType = AudioAttributes.CONTENT_TYPE_SONIFICATION

            val attrs = AudioAttributes.Builder()
                .setUsage(usage)
                .setContentType(contentType)
                .build()

            val format = AudioFormat.Builder()
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(SAMPLE_RATE)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build()

            val byteCount = pcm.size * 2
            track = AudioTrack(
                attrs,
                format,
                byteCount,
                AudioTrack.MODE_STATIC,
                AudioManager.AUDIO_SESSION_ID_GENERATE
            )
            track.write(pcm, 0, pcm.size)

            if (vibrateOnEach) {
                vibratePattern(context, segments)
            }

            track.play()

            val totalMs = segments.sumOf { it.durationMs + it.silenceAfterMs }
            Thread.sleep(totalMs.toLong() + 40L)
        } catch (_: Throwable) {
            // Best-effort beep playback: never crash the app or block muting/unmuting
        } finally {
            runCatching { track?.stop() }
            runCatching { track?.release() }
            isPlaying.set(false)
        }
    }

    private fun synthesizePattern(segments: List<ToneSegment>): ShortArray {
        val totalSamples = segments.sumOf { seg ->
            ((seg.durationMs + seg.silenceAfterMs) * SAMPLE_RATE) / 1000
        }
        val output = ShortArray(totalSamples)
        var cursor = 0
        val fadeSamples = (SAMPLE_RATE * 10) / 1000 // 10ms soft fade in/out to avoid pops

        for (seg in segments) {
            val toneSamples = (seg.durationMs * SAMPLE_RATE) / 1000
            val silenceSamples = (seg.silenceAfterMs * SAMPLE_RATE) / 1000
            val actualFade = min(fadeSamples, toneSamples / 3).coerceAtLeast(1)

            for (i in 0 until toneSamples) {
                val t = i.toDouble() / SAMPLE_RATE.toDouble()
                val env = when {
                    i < actualFade -> i.toDouble() / actualFade.toDouble()
                    i >= toneSamples - actualFade -> (toneSamples - 1 - i).toDouble() / actualFade.toDouble()
                    else -> 1.0
                }
                val sample = sin(2.0 * PI * seg.frequencyHz * t) * seg.amplitude * env
                output[cursor++] = (sample * Short.MAX_VALUE).toInt()
                    .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                    .toShort()
            }
            cursor += silenceSamples
        }
        return output
    }

    private fun vibratePattern(context: Context, segments: List<ToneSegment>) {
        runCatching {
            val timings = mutableListOf<Long>()
            timings.add(0L)
            segments.forEach { seg ->
                timings.add(seg.durationMs.toLong())
                timings.add(seg.silenceAfterMs.toLong())
            }
            val arr = timings.toLongArray()
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                vm.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            if (vibrator.hasVibrator()) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    vibrator.vibrate(VibrationEffect.createWaveform(arr, -1))
                } else {
                    @Suppress("DEPRECATION")
                    vibrator.vibrate(arr, -1)
                }
            }
        }
    }
}
