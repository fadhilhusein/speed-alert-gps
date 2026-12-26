package com.example.speedalert.alert

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

/**
 * Controls the repeating audible alarm beep and vibration pulses when the vehicle
 * reaches or exceeds the configured speed limit.
 */
class SpeedAlertController(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private var alertJob: Job? = null
    private var activeSound = false
    private var activeVibration = false
    private var currentlyOverspeeding = false

    private val alarmPcmBuffer: ShortArray by lazy { generateDualToneWarningPcm() }

    private val vibrator: Vibrator? by lazy {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = appContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
                manager?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
        }.getOrNull()
    }

    @Synchronized
    fun updateAlertState(
        isOverspeeding: Boolean,
        soundEnabled: Boolean,
        vibrationEnabled: Boolean,
    ) {
        val shouldRun = isOverspeeding && (soundEnabled || vibrationEnabled)
        activeSound = soundEnabled
        activeVibration = vibrationEnabled

        if (!shouldRun) {
            currentlyOverspeeding = false
            alertJob?.cancel()
            alertJob = null
            runCatching { vibrator?.cancel() }
            return
        }

        if (currentlyOverspeeding && alertJob?.isActive == true) {
            return
        }

        currentlyOverspeeding = true
        alertJob?.cancel()
        alertJob = scope.launch {
            while (isActive && currentlyOverspeeding) {
                if (activeVibration) {
                    triggerVibrationPulse()
                }
                if (activeSound) {
                    playWarningBeep()
                }
                delay(ALERT_REPEAT_PAUSE_MS)
            }
        }
    }

    @Synchronized
    fun stop() {
        currentlyOverspeeding = false
        alertJob?.cancel()
        alertJob = null
        runCatching { vibrator?.cancel() }
    }

    fun release() {
        stop()
        scope.cancel()
    }

    private fun triggerVibrationPulse() {
        runCatching {
            val vib = vibrator ?: return
            if (!vib.hasVibrator()) return
            val effect = VibrationEffect.createOneShot(220L, VibrationEffect.DEFAULT_AMPLITUDE)
            vib.vibrate(effect)
        }
    }

    private suspend fun playWarningBeep() {
        val playedWithAudioTrack = runCatching {
            val bufferBytes = alarmPcmBuffer.size * 2
            val minBuf = AudioTrack.getMinBufferSize(
                SAMPLE_RATE_HZ,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            )
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setSampleRate(SAMPLE_RATE_HZ)
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(maxOf(bufferBytes, minBuf))
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            try {
                track.write(alarmPcmBuffer, 0, alarmPcmBuffer.size)
                track.play()
                val durationMs = (alarmPcmBuffer.size * 1000L) / SAMPLE_RATE_HZ
                delay(durationMs + 25L)
                runCatching { track.stop() }
            } finally {
                runCatching { track.stop() }
                runCatching { track.release() }
            }
            true
        }.getOrDefault(false)

        if (!playedWithAudioTrack) {
            runCatching {
                val toneGenerator = ToneGenerator(AudioManager.STREAM_ALARM, 100)
                try {
                    toneGenerator.startTone(ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD, 300)
                    delay(320L)
                } finally {
                    runCatching { toneGenerator.stopTone() }
                    runCatching { toneGenerator.release() }
                }
            }
        }
    }

    /**
     * Synthesizes a crisp dual-tone automotive warning beep (1180 Hz followed by 1580 Hz)
     * with smooth attack/release envelopes to eliminate audio pops.
     */
    private fun generateDualToneWarningPcm(): ShortArray {
        val beepSamples = (SAMPLE_RATE_HZ * 0.13).toInt()
        val gapSamples = (SAMPLE_RATE_HZ * 0.06).toInt()
        val totalSamples = beepSamples * 2 + gapSamples
        val pcm = ShortArray(totalSamples)

        writeToneSegment(pcm, offset = 0, length = beepSamples, freqHz = 1180.0)
        writeToneSegment(pcm, offset = beepSamples + gapSamples, length = beepSamples, freqHz = 1580.0)
        return pcm
    }

    private fun writeToneSegment(pcm: ShortArray, offset: Int, length: Int, freqHz: Double) {
        val fadeSamples = min(length / 6, (SAMPLE_RATE_HZ * 0.012).toInt()).coerceAtLeast(1)
        val amplitude = 0.85 * Short.MAX_VALUE
        for (i in 0 until length) {
            val env = when {
                i < fadeSamples -> i.toDouble() / fadeSamples
                i > length - fadeSamples -> (length - i).toDouble() / fadeSamples
                else -> 1.0
            }
            val angle = 2.0 * PI * freqHz * i / SAMPLE_RATE_HZ
            // Blend fundamental with slight 2nd harmonic for high-clarity cockpit beep
            val sample = (sin(angle) * 0.8 + sin(angle * 2.0) * 0.2) * amplitude * env
            pcm[offset + i] = sample.toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    companion object {
        private const val SAMPLE_RATE_HZ = 22_050
        private const val ALERT_REPEAT_PAUSE_MS = 320L
    }
}
