package com.example.engine

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.ToneGenerator
import android.speech.tts.TextToSpeech
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.Locale
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

/**
 * Offline Vietnamese TTS voice coach + relaxing synthesized kalimba rest music
 * with automatic volume ducking during the final 10 seconds and crisp non-overlapping beeps.
 */
class SoundAndVoiceEngine(context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var tts: TextToSpeech? = null
    private var ttsReady = false
    private var musicJob: Job? = null
    private var musicTrack: AudioTrack? = null

    @Volatile private var musicEnabled = true
    @Volatile private var sfxEnabled = true
    @Volatile private var voiceEnabled = true
    @Volatile private var masterVolume = 0.85f
    @Volatile private var duckFactor = 1.0f

    private var lastSpeakTimeMs = 0L
    private var lastBeepTimeMs = 0L

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val viLocale = Locale("vi", "VN")
                val result = tts?.setLanguage(viLocale)
                ttsReady = result != TextToSpeech.LANG_MISSING_DATA &&
                    result != TextToSpeech.LANG_NOT_SUPPORTED
                if (ttsReady) {
                    tts?.setSpeechRate(1.0f)
                    tts?.setPitch(1.08f)
                }
            }
        }
    }

    fun updatePreferences(
        musicEnabled: Boolean,
        sfxEnabled: Boolean,
        voiceEnabled: Boolean,
        masterVolume: Float
    ) {
        this.musicEnabled = musicEnabled
        this.sfxEnabled = sfxEnabled
        this.voiceEnabled = voiceEnabled
        this.masterVolume = masterVolume.coerceIn(0f, 1f)
        musicTrack?.setVolume((this.masterVolume * duckFactor * 0.45f).coerceIn(0f, 1f))
        if (!musicEnabled) {
            stopRestMusic()
        }
    }

    fun setDucking(ducked: Boolean) {
        duckFactor = if (ducked) 0.22f else 1.0f
        musicTrack?.setVolume((masterVolume * duckFactor * 0.45f).coerceIn(0f, 1f))
    }

    fun speak(text: String, flushQueue: Boolean = true) {
        if (!voiceEnabled || !ttsReady || masterVolume <= 0.01f) return
        val now = System.currentTimeMillis()
        if (!flushQueue && now - lastSpeakTimeMs < 900L) return
        lastSpeakTimeMs = now

        val params = android.os.Bundle().apply {
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, masterVolume.coerceIn(0.1f, 1f))
        }
        val mode = if (flushQueue) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
        runCatching {
            tts?.speak(text, mode, params, "ak_${now}")
        }
    }

    fun playMilestoneChime() {
        if (!sfxEnabled || masterVolume <= 0.01f) return
        playNotesAsync(listOf(523.25, 659.25, 783.99), noteDurationMs = 95)
    }

    fun playSetCompleteFanfare() {
        if (!sfxEnabled || masterVolume <= 0.01f) return
        playNotesAsync(listOf(523.25, 659.25, 783.99, 1046.50), noteDurationMs = 130)
    }

    fun playCountdownBeep(isFinalGo: Boolean = false) {
        if (!sfxEnabled || masterVolume <= 0.01f) return
        val now = System.currentTimeMillis()
        if (now - lastBeepTimeMs < 400L) return
        lastBeepTimeMs = now

        scope.launch {
            runCatching {
                val vol = (masterVolume * 95).toInt().coerceIn(10, 100)
                val tone = ToneGenerator(AudioManager.STREAM_MUSIC, vol)
                if (isFinalGo) {
                    tone.startTone(ToneGenerator.TONE_PROP_BEEP2, 320)
                    delay(360)
                } else {
                    tone.startTone(ToneGenerator.TONE_PROP_BEEP, 160)
                    delay(200)
                }
                tone.release()
            }
        }
    }

    fun playStartWhistle() {
        if (!sfxEnabled || masterVolume <= 0.01f) return
        playNotesAsync(listOf(587.33, 880.0), noteDurationMs = 120)
    }

    fun playRestMusic() {
        if (!musicEnabled || musicJob?.isActive == true) return
        duckFactor = 1.0f
        musicJob = scope.launch {
            val sampleRate = 22050
            // Soft warm pentatonic lullaby/relax melody (C major pentatonic)
            val melody = listOf(
                261.63, 329.63, 392.00, 523.25,
                392.00, 329.63, 293.66, 392.00,
                440.00, 523.25, 392.00, 329.63,
                261.63, 293.66, 329.63, 392.00
            )
            val minBuffer = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            val track = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .setBufferSizeInBytes(maxOf(minBuffer, sampleRate))
                    .build()
            }.getOrNull() ?: return@launch

            musicTrack = track
            track.setVolume((masterVolume * duckFactor * 0.45f).coerceIn(0f, 1f))
            track.play()

            val noteSamples = (sampleRate * 0.55).toInt()
            val buffer = ShortArray(noteSamples)
            var idx = 0

            while (isActive && musicEnabled) {
                val freq = melody[idx % melody.size]
                val bassFreq = freq * 0.5
                for (i in 0 until noteSamples) {
                    val t = i.toDouble() / sampleRate
                    val env = (1.0 - exp(-t * 32.0)) * exp(-t * 3.8)
                    val wave = sin(2.0 * PI * freq * t) * 0.72 +
                        sin(2.0 * PI * bassFreq * t) * 0.28
                    buffer[i] = (wave * env * 12000.0).toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
                track.write(buffer, 0, buffer.size)
                idx++
            }
            runCatching {
                track.stop()
                track.release()
            }
            if (musicTrack === track) musicTrack = null
        }
    }

    fun stopRestMusic() {
        musicJob?.cancel()
        musicJob = null
        runCatching {
            musicTrack?.stop()
            musicTrack?.release()
        }
        musicTrack = null
        duckFactor = 1.0f
    }

    private fun playNotesAsync(freqs: List<Double>, noteDurationMs: Int) {
        scope.launch {
            val sampleRate = 22050
            val samplesPerNote = (sampleRate * noteDurationMs) / 1000
            val total = ShortArray(samplesPerNote * freqs.size)
            freqs.forEachIndexed { nIdx, freq ->
                val offset = nIdx * samplesPerNote
                for (i in 0 until samplesPerNote) {
                    val t = i.toDouble() / sampleRate
                    val env = (1.0 - exp(-t * 45.0)) * exp(-t * 7.5)
                    val valDouble = sin(2.0 * PI * freq * t) * env * 18000.0 * masterVolume
                    total[offset + i] = valDouble.toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
            }
            runCatching {
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .setBufferSizeInBytes(total.size * 2)
                    .build()
                track.write(total, 0, total.size)
                track.play()
                delay((noteDurationMs * freqs.size + 120).toLong())
                track.stop()
                track.release()
            }
        }
    }

    fun release() {
        stopRestMusic()
        runCatching {
            tts?.stop()
            tts?.shutdown()
        }
        tts = null
    }
}
