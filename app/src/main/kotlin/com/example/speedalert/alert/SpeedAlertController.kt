package com.example.speedalert.alert

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.ToneGenerator
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import com.example.speedalert.domain.AlarmPattern
import com.example.speedalert.domain.AlarmSoundMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

/**
 * Controls repeating audible alarm tones, Indonesian TTS voice warning, and vibration pulses
 * when the vehicle reaches or exceeds the configured speed limit.
 */
class SpeedAlertController(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private var alertJob: Job? = null
    private var activeSoundMode: AlarmSoundMode = AlarmSoundMode.LOUD_SIREN
    private var activeVibration = false
    private var activeTts = false
    private var activePattern: AlarmPattern = AlarmPattern.TRIPLE
    private var activeStartedAtMs = 0L
    private var currentlyOverspeeding = false

    private var ttsEngine: TextToSpeech? = null
    private var isTtsReady = false

    private val fastBeepPcmBuffer: ShortArray by lazy { generateFastBeepPcm() }
    private val loudSirenPcmBuffer: ShortArray by lazy { generateLoudSirenPcm() }
    private val tripleBeepPcmBuffer: ShortArray by lazy { generateTriplePcm(1620.0, 1620.0) }
    private val tripleSirenPcmBuffer: ShortArray by lazy { generateTriplePcm(1480.0, 1760.0) }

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

    init {
        runCatching {
            ttsEngine = TextToSpeech(appContext) { status ->
                if (status == TextToSpeech.SUCCESS) {
                    val indonesian = Locale.forLanguageTag("id-ID")
                    ttsEngine?.language = indonesian
                    isTtsReady = true
                }
            }
        }
    }

    @Synchronized
    fun updateAlertState(
        isOverspeeding: Boolean,
        soundMode: AlarmSoundMode,
        vibrationEnabled: Boolean,
        ttsEnabled: Boolean = false,
        pattern: AlarmPattern = AlarmPattern.TRIPLE,
        pauseSec: Int = AlarmPattern.DEFAULT_PAUSE_SEC,
        startedAtMs: Long = SystemClock.elapsedRealtime(),
    ) {
        val soundEnabled = soundMode != AlarmSoundMode.OFF
        val shouldRun = isOverspeeding && (soundEnabled || vibrationEnabled || ttsEnabled)
        activeSoundMode = soundMode
        activeVibration = vibrationEnabled
        activeTts = ttsEnabled

        if (!shouldRun) {
            currentlyOverspeeding = false
            alertJob?.cancel()
            alertJob = null
            runCatching { vibrator?.cancel() }
            runCatching { ttsEngine?.stop() }
            return
        }

        val isSameAlarm = pattern == activePattern && startedAtMs == activeStartedAtMs
        if (currentlyOverspeeding && isSameAlarm && alertJob?.isActive == true) {
            return
        }

        currentlyOverspeeding = true
        activePattern = pattern
        activeStartedAtMs = startedAtMs
        alertJob?.cancel()
        alertJob = scope.launch {
            if (pattern == AlarmPattern.TRIPLE) {
                runTriplePattern(startedAtMs, pauseSec)
                return@launch
            }
            var lastTtsSpokenMs = 0L
            while (isActive && currentlyOverspeeding) {
                val now = System.currentTimeMillis()
                if (activeTts && isTtsReady && now - lastTtsSpokenMs > 7_500L) {
                    lastTtsSpokenMs = now
                    speakTtsWarning()
                }
                if (activeVibration) {
                    triggerVibrationPulse()
                }
                val mode = activeSoundMode
                if (mode != AlarmSoundMode.OFF) {
                    playWarningBeep(mode)
                }
                val pauseMs = if (mode == AlarmSoundMode.LOUD_SIREN) 180L else 280L
                delay(pauseMs)
            }
        }
    }

    fun playTestAlarmPreview(
        soundMode: AlarmSoundMode,
        vibrationEnabled: Boolean,
        ttsEnabled: Boolean,
        pattern: AlarmPattern,
    ) {
        scope.launch {
            if (pattern == AlarmPattern.TRIPLE) {
                val burstMode = if (soundMode == AlarmSoundMode.OFF) AlarmSoundMode.LOUD_SIREN else soundMode
                if (vibrationEnabled) triggerTripleVibration()
                playPcm(triplePcmFor(burstMode), burstMode)
                if (ttsEnabled && isTtsReady) speakTtsWarning()
                return@launch
            }
            if (vibrationEnabled) triggerVibrationPulse()
            if (ttsEnabled && isTtsReady) speakTtsWarning()
            val modeToPlay = if (soundMode == AlarmSoundMode.OFF) AlarmSoundMode.LOUD_SIREN else soundMode
            playWarningBeep(modeToPlay)
        }
    }

    @Synchronized
    fun stop() {
        currentlyOverspeeding = false
        alertJob?.cancel()
        alertJob = null
        runCatching { vibrator?.cancel() }
        runCatching { ttsEngine?.stop() }
    }

    fun release() {
        stop()
        runCatching { ttsEngine?.shutdown() }
        ttsEngine = null
        scope.cancel()
    }

    /** Three pulses, then a pause. Each group starts at a fixed time, in step with the screen flash. */
    private suspend fun runTriplePattern(startedAtMs: Long, pauseSec: Int) {
        var lastTtsSpokenMs = 0L
        while (true) {
            delay(AlarmPattern.msUntilNextBurst(SystemClock.elapsedRealtime() - startedAtMs, pauseSec))
            if (activeVibration) triggerTripleVibration()
            val mode = activeSoundMode
            if (mode != AlarmSoundMode.OFF) {
                playPcm(triplePcmFor(mode), mode)
            } else {
                delay(AlarmPattern.BURST_MS)
            }
            // The voice uses the pause, so that it does not cover the pulses
            val now = SystemClock.elapsedRealtime()
            if (activeTts && isTtsReady && now - lastTtsSpokenMs > 7_500L) {
                lastTtsSpokenMs = now
                speakTtsWarning()
            }
        }
    }

    private fun triplePcmFor(mode: AlarmSoundMode): ShortArray =
        if (mode == AlarmSoundMode.LOUD_SIREN) tripleSirenPcmBuffer else tripleBeepPcmBuffer

    private fun triggerTripleVibration() {
        runCatching {
            val vib = vibrator ?: return
            if (!vib.hasVibrator()) return
            val off = AlarmPattern.PULSE_PERIOD_MS - AlarmPattern.PULSE_ON_MS
            val timings = LongArray(AlarmPattern.PULSE_COUNT * 2) { index ->
                when {
                    index == 0 -> 0L
                    index % 2 == 1 -> AlarmPattern.PULSE_ON_MS
                    else -> off
                }
            }
            vib.vibrate(VibrationEffect.createWaveform(timings, -1))
        }
    }

    private fun speakTtsWarning() {
        runCatching {
            ttsEngine?.speak(
                "Peringatan, kecepatan melebihi batas",
                TextToSpeech.QUEUE_FLUSH,
                null,
                "overspeed_tts",
            )
        }
    }

    private fun triggerVibrationPulse() {
        runCatching {
            val vib = vibrator ?: return
            if (!vib.hasVibrator()) return
            val effect = VibrationEffect.createOneShot(220L, VibrationEffect.DEFAULT_AMPLITUDE)
            vib.vibrate(effect)
        }
    }

    private suspend fun playWarningBeep(mode: AlarmSoundMode) {
        val pcmBuffer = when (mode) {
            AlarmSoundMode.LOUD_SIREN -> loudSirenPcmBuffer
            else -> fastBeepPcmBuffer
        }
        playPcm(pcmBuffer, mode)
    }

    private suspend fun playPcm(pcmBuffer: ShortArray, mode: AlarmSoundMode) {
        val playedWithAudioTrack = runCatching {
            val bufferBytes = pcmBuffer.size * 2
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
                track.write(pcmBuffer, 0, pcmBuffer.size)
                track.play()
                val durationMs = (pcmBuffer.size * 1000L) / SAMPLE_RATE_HZ
                delay(durationMs + 20L)
                runCatching { track.stop() }
            } finally {
                runCatching { track.stop() }
                runCatching { track.release() }
            }
            true
        }.getOrElse { error ->
            // A stopped alarm is not an audio error. Do not play the fallback tone for it.
            if (error is CancellationException) throw error
            false
        }

        if (!playedWithAudioTrack) {
            runCatching {
                val toneGenerator = ToneGenerator(AudioManager.STREAM_ALARM, 100)
                try {
                    val tone = if (mode == AlarmSoundMode.LOUD_SIREN) {
                        ToneGenerator.TONE_CDMA_EMERGENCY_RINGBACK
                    } else {
                        ToneGenerator.TONE_CDMA_ALERT_CALL_GUARD
                    }
                    toneGenerator.startTone(tone, 300)
                    delay(320L)
                } finally {
                    runCatching { toneGenerator.stopTone() }
                    runCatching { toneGenerator.release() }
                }
            }
        }
    }

    private fun generateFastBeepPcm(): ShortArray {
        val beepSamples = (SAMPLE_RATE_HZ * 0.11).toInt()
        val gapSamples = (SAMPLE_RATE_HZ * 0.05).toInt()
        val pcm = ShortArray(beepSamples * 2 + gapSamples)
        writeToneSegment(pcm, offset = 0, length = beepSamples, freqHz = 1220.0)
        writeToneSegment(pcm, offset = beepSamples + gapSamples, length = beepSamples, freqHz = 1620.0)
        return pcm
    }

    private fun generateLoudSirenPcm(): ShortArray {
        val seg = (SAMPLE_RATE_HZ * 0.14).toInt()
        val gap = (SAMPLE_RATE_HZ * 0.03).toInt()
        val pcm = ShortArray(seg * 3 + gap * 2)
        writeToneSegment(pcm, offset = 0, length = seg, freqHz = 980.0)
        writeToneSegment(pcm, offset = seg + gap, length = seg, freqHz = 1480.0)
        writeToneSegment(pcm, offset = (seg + gap) * 2, length = seg, freqHz = 1760.0)
        return pcm
    }

    /** Three equal pulses. Each pulse has a first and a second half tone. */
    private fun generateTriplePcm(firstHz: Double, secondHz: Double): ShortArray {
        fun samples(ms: Long) = (SAMPLE_RATE_HZ * ms / 1000L).toInt()
        val half = samples(AlarmPattern.PULSE_ON_MS) / 2
        val pcm = ShortArray(samples(AlarmPattern.BURST_MS))
        repeat(AlarmPattern.PULSE_COUNT) { pulse ->
            val offset = samples(pulse * AlarmPattern.PULSE_PERIOD_MS)
            if (firstHz == secondHz) {
                writeToneSegment(pcm, offset, half * 2, firstHz)
            } else {
                writeToneSegment(pcm, offset, half, firstHz)
                writeToneSegment(pcm, offset + half, half, secondHz)
            }
        }
        return pcm
    }

    private fun writeToneSegment(pcm: ShortArray, offset: Int, length: Int, freqHz: Double) {
        val fadeSamples = min(length / 6, (SAMPLE_RATE_HZ * 0.012).toInt()).coerceAtLeast(1)
        val amplitude = 0.88 * Short.MAX_VALUE
        for (i in 0 until length) {
            val env = when {
                i < fadeSamples -> i.toDouble() / fadeSamples
                i > length - fadeSamples -> (length - i).toDouble() / fadeSamples
                else -> 1.0
            }
            val angle = 2.0 * PI * freqHz * i / SAMPLE_RATE_HZ
            val sample = (sin(angle) * 0.78 + sin(angle * 2.0) * 0.22) * amplitude * env
            pcm[offset + i] = sample.toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
    }

    companion object {
        private const val SAMPLE_RATE_HZ = 22_050
    }
}
