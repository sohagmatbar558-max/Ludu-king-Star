package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

class SoundEffectsManager {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Volatile
    var soundEnabled: Boolean = true

    @Volatile
    var musicEnabled: Boolean = true
        set(value) {
            field = value
            if (value) startMusicIfAllowed() else stopMusic()
        }

    private var musicJob: Job? = null
    private var musicTrack: AudioTrack? = null
    private var isForeground: Boolean = false

    fun onForegroundChanged(foreground: Boolean) {
        isForeground = foreground
        if (foreground && musicEnabled) {
            startMusicIfAllowed()
        } else {
            stopMusic()
        }
    }

    fun playDiceRoll() {
        if (!soundEnabled) return
        scope.launch {
            val freqs = listOf(420.0, 560.0, 490.0, 640.0)
            freqs.forEachIndexed { idx, freq ->
                playTone(freq, durationMs = 38, volume = 0.22)
                if (idx < freqs.lastIndex) delay(42)
            }
        }
    }

    fun playTokenHop(stepIndex: Int = 0) {
        if (!soundEnabled) return
        scope.launch {
            val baseFreq = 520.0 + (stepIndex % 6) * 48.0
            playTone(baseFreq, durationMs = 55, volume = 0.28)
        }
    }

    fun playCapture() {
        if (!soundEnabled) return
        scope.launch {
            playTone(680.0, durationMs = 80, volume = 0.35)
            delay(65)
            playTone(430.0, durationMs = 110, volume = 0.35)
            delay(90)
            playTone(280.0, durationMs = 150, volume = 0.32)
        }
    }

    fun playHomeReached() {
        if (!soundEnabled) return
        scope.launch {
            listOf(523.25, 659.25, 783.99, 1046.50).forEach { freq ->
                playTone(freq, durationMs = 95, volume = 0.30)
                delay(75)
            }
        }
    }

    fun playVictoryFanfare() {
        if (!soundEnabled) return
        scope.launch {
            val melody = listOf(
                523.25 to 110,
                659.25 to 110,
                783.99 to 110,
                1046.50 to 260,
                783.99 to 110,
                1046.50 to 360
            )
            melody.forEach { (freq, dur) ->
                playTone(freq, durationMs = dur, volume = 0.35)
                delay((dur * 0.85).toLong())
            }
        }
    }

    private fun startMusicIfAllowed() {
        if (!musicEnabled || !isForeground || musicJob?.isActive == true) return
        musicJob = scope.launch {
            val sampleRate = 22050
            val notes = doubleArrayOf(261.63, 329.63, 392.00, 523.25, 440.00, 392.00, 329.63, 293.66)
            val noteDurationSec = 0.55
            val samplesPerNote = (sampleRate * noteDurationSec).toInt()
            val totalSamples = samplesPerNote * notes.size
            val pcm = ShortArray(totalSamples)

            notes.forEachIndexed { noteIdx, freq ->
                val offset = noteIdx * samplesPerNote
                for (i in 0 until samplesPerNote) {
                    val t = i.toDouble() / sampleRate
                    val env = exp(-t * 3.8) * (1.0 - exp(-t * 60.0))
                    val sample = (sin(2.0 * PI * freq * t) * 0.65 +
                        sin(2.0 * PI * (freq * 0.5) * t) * 0.35) * env * 0.08
                    pcm[offset + i] = (sample * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
                }
            }

            try {
                val track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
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
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .setBufferSizeInBytes(pcm.size * 2)
                    .build()

                track.write(pcm, 0, pcm.size)
                track.setLoopPoints(0, totalSamples, -1)
                track.play()
                musicTrack = track

                while (isActive && musicEnabled && isForeground) {
                    delay(400)
                }
            } catch (_: Throwable) {
                // Gracefully ignore in environments without audio hardware (e.g., Robolectric JVM)
            } finally {
                releaseMusicTrack()
            }
        }
    }

    private fun stopMusic() {
        musicJob?.cancel()
        musicJob = null
        releaseMusicTrack()
    }

    private fun releaseMusicTrack() {
        try {
            musicTrack?.apply {
                if (playState == AudioTrack.PLAYSTATE_PLAYING) stop()
                release()
            }
        } catch (_: Throwable) {
        } finally {
            musicTrack = null
        }
    }

    private fun playTone(freqHz: Double, durationMs: Int, volume: Double) {
        try {
            val sampleRate = 22050
            val count = (sampleRate * durationMs / 1000.0).toInt().coerceAtLeast(1)
            val buffer = ShortArray(count)
            for (i in 0 until count) {
                val t = i.toDouble() / sampleRate
                val env = exp(-t * 14.0) * (1.0 - exp(-t * 120.0))
                val wave = sin(2.0 * PI * freqHz * t) * env * volume
                buffer[i] = (wave * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            }
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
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
                .setBufferSizeInBytes(buffer.size * 2)
                .build()
            track.write(buffer, 0, buffer.size)
            track.play()
            Thread.sleep(durationMs.toLong() + 15L)
            track.stop()
            track.release()
        } catch (_: Throwable) {
            // Safe no-op if audio device is unavailable
        }
    }

    fun release() {
        stopMusic()
    }
}
