package com.example.utils

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlin.math.sin

class GameSoundManager(private val context: Context) {

    private val scope = CoroutineScope(Dispatchers.Default)

    var isSoundEnabled: Boolean = true

    fun playCorrectSound() {
        if (!isSoundEnabled) return
        scope.launch {
            // Short ascending two-tone beep (C5 = 523Hz then E5 = 659Hz, 80ms each)
            playToneSequence(
                listOf(
                    Tone(523.25, 80),
                    Tone(659.25, 80)
                )
            )
        }
    }

    fun playWrongSound() {
        if (!isSoundEnabled) return
        scope.launch {
            // Descending buzz (A4 = 440Hz then F4 = 349Hz, 150ms each)
            playToneSequence(
                listOf(
                    Tone(440.0, 150, waveType = WaveType.SQUARE),
                    Tone(349.23, 150, waveType = WaveType.SQUARE)
                )
            )
        }
    }

    fun playCardMatchSound() {
        if (!isSoundEnabled) return
        scope.launch {
            // Cheerful three-note melody (C5 = 523Hz, E5 = 659Hz, G5 = 783Hz, 100ms each)
            playToneSequence(
                listOf(
                    Tone(523.25, 100),
                    Tone(659.25, 100),
                    Tone(783.99, 100)
                )
            )
        }
    }

    fun playBossHitSound() {
        if (!isSoundEnabled) return
        scope.launch {
            // Low thud (sine wave, 80Hz, 200ms, pitch drop)
            playFrequencySweep(startFreq = 120.0, endFreq = 40.0, durationMs = 200, WaveType.SINE)
        }
    }

    fun playBossAttackSound() {
        if (!isSoundEnabled) return
        scope.launch {
            // Harsh descending tone (square wave, 300Hz -> 150Hz, 300ms)
            playFrequencySweep(startFreq = 300.0, endFreq = 150.0, durationMs = 300, WaveType.SQUARE)
        }
    }

    fun playVictoryFanfare() {
        if (!isSoundEnabled) return
        scope.launch {
            // Five ascending tones (C5, D5, E5, G5, C6, 120ms each)
            playToneSequence(
                listOf(
                    Tone(523.25, 120),
                    Tone(587.33, 120),
                    Tone(659.25, 120),
                    Tone(783.99, 120),
                    Tone(1046.50, 200)
                )
            )
        }
    }

    private enum class WaveType { SINE, SQUARE }

    private data class Tone(val frequency: Double, val durationMs: Int, val waveType: WaveType = WaveType.SINE)

    private fun playToneSequence(tones: List<Tone>) {
        try {
            val sampleRate = 44100
            val totalBufferSamples = tones.sumOf { (it.durationMs * sampleRate) / 1000 }
            val buffer = ShortArray(totalBufferSamples)

            var sampleOffset = 0
            for (tone in tones) {
                val numSamples = (tone.durationMs * sampleRate) / 1000
                for (i in 0 until numSamples) {
                    val time = i.toDouble() / sampleRate
                    val angle = 2.0 * Math.PI * tone.frequency * time
                    val sampleValue = when (tone.waveType) {
                        WaveType.SINE -> sin(angle)
                        WaveType.SQUARE -> if (sin(angle) >= 0) 0.5 else -0.5
                    }
                    // Apply smooth envelope (fade out at end of tone to avoid click)
                    val fadeFactor = if (i > numSamples - 100) (numSamples - i) / 100.0 else 1.0
                    buffer[sampleOffset++] = (sampleValue * Short.MAX_VALUE * 0.3 * fadeFactor).toInt().toShort()
                }
            }

            writeAndPlayBuffer(buffer, sampleRate)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun playFrequencySweep(startFreq: Double, endFreq: Double, durationMs: Int, waveType: WaveType) {
        try {
            val sampleRate = 44100
            val numSamples = (durationMs * sampleRate) / 1000
            val buffer = ShortArray(numSamples)

            var phase = 0.0
            for (i in 0 until numSamples) {
                val t = i.toDouble() / numSamples
                val currentFreq = startFreq + (endFreq - startFreq) * t
                phase += 2.0 * Math.PI * currentFreq / sampleRate
                val sampleValue = when (waveType) {
                    WaveType.SINE -> sin(phase)
                    WaveType.SQUARE -> if (sin(phase) >= 0) 0.5 else -0.5
                }
                val fadeFactor = (1.0 - t)
                buffer[i] = (sampleValue * Short.MAX_VALUE * 0.3 * fadeFactor).toInt().toShort()
            }

            writeAndPlayBuffer(buffer, sampleRate)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun writeAndPlayBuffer(buffer: ShortArray, sampleRate: Int) {
        val audioTrack = AudioTrack.Builder()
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
            .setBufferSizeInBytes(buffer.size * 2)
            .setTransferMode(AudioTrack.MODE_STATIC)
            .build()

        audioTrack.write(buffer, 0, buffer.size)
        audioTrack.play()
        audioTrack.setNotificationMarkerPosition(buffer.size)
        audioTrack.setPlaybackPositionUpdateListener(object : AudioTrack.OnPlaybackPositionUpdateListener {
            override fun onMarkerReached(track: AudioTrack?) {
                track?.release()
            }

            override fun onPeriodicNotification(track: AudioTrack?) {}
        })
    }
}
