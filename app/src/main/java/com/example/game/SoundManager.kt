package com.example.game

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin

class SoundManager(context: Context) {
    private val appContext = context.applicationContext
    private val audioExecutor = Executors.newCachedThreadPool()

    @Volatile
    var isMuted: Boolean = false

    private val vibrator: Vibrator? = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            appContext.getSystemService(VibratorManager::class.java)?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            appContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    } catch (_: Exception) {
        null
    }

    fun playCatch(streak: Int) {
        vibratePulse(durationMs = 18L, amplitude = 95)
        if (isMuted) return
        val semitoneShift = min(streak, 10) * 0.55f
        val pitchFactor = Math.pow(2.0, semitoneShift / 12.0).toFloat()
        audioExecutor.execute {
            val part1 = synthTone(
                startFreq = 660f * pitchFactor,
                endFreq = 880f * pitchFactor,
                durationMs = 85,
                volume = 0.24f,
                waveform = Waveform.SINE_BRIGHT,
            )
            val part2 = synthTone(
                startFreq = 990f * pitchFactor,
                endFreq = 1320f * pitchFactor,
                durationMs = 120,
                volume = 0.20f,
                waveform = Waveform.SINE_BRIGHT,
            )
            playPcm(concatWithOverlap(part1, part2, overlapSamples = (SAMPLE_RATE * 0.03f).toInt()))
        }
    }

    fun playMiss() {
        vibratePulse(durationMs = 65L, amplitude = 175)
        if (isMuted) return
        audioExecutor.execute {
            val samples = synthTone(
                startFreq = 260f,
                endFreq = 115f,
                durationMs = 230,
                volume = 0.26f,
                waveform = Waveform.TRIANGLE,
            )
            playPcm(samples)
        }
    }

    fun playGameOver() {
        vibratePulse(durationMs = 110L, amplitude = 200)
        if (isMuted) return
        audioExecutor.execute {
            val notes = listOf(440f, 370f, 311f, 220f)
            val segments = notes.mapIndexed { idx, freq ->
                synthTone(
                    startFreq = freq,
                    endFreq = freq * 0.96f,
                    durationMs = if (idx == notes.lastIndex) 320 else 130,
                    volume = 0.22f,
                    waveform = Waveform.TRIANGLE,
                )
            }
            playPcm(concat(segments))
        }
    }

    fun playNewBest() {
        if (isMuted) return
        audioExecutor.execute {
            val notes = listOf(523.25f, 659.25f, 783.99f, 1046.50f)
            val segments = notes.mapIndexed { idx, freq ->
                synthTone(
                    startFreq = freq,
                    endFreq = freq,
                    durationMs = if (idx == notes.lastIndex) 260 else 95,
                    volume = 0.21f,
                    waveform = Waveform.SINE_BRIGHT,
                )
            }
            playPcm(concat(segments))
        }
    }

    fun playButtonTap() {
        if (isMuted) return
        audioExecutor.execute {
            val samples = synthTone(
                startFreq = 520f,
                endFreq = 690f,
                durationMs = 55,
                volume = 0.16f,
                waveform = Waveform.SINE,
            )
            playPcm(samples)
        }
    }

    fun release() {
        audioExecutor.shutdownNow()
    }

    private fun vibratePulse(durationMs: Long, amplitude: Int) {
        if (isMuted) return
        val vib = vibrator ?: return
        if (!vib.hasVibrator()) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib.vibrate(VibrationEffect.createOneShot(durationMs, amplitude.coerceIn(1, 255)))
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(durationMs)
            }
        } catch (_: Exception) {
            // Ignore haptic issues on devices without actuator support
        }
    }

    private enum class Waveform { SINE, SINE_BRIGHT, TRIANGLE }

    private fun synthTone(
        startFreq: Float,
        endFreq: Float,
        durationMs: Int,
        volume: Float,
        waveform: Waveform,
    ): ShortArray {
        val count = (SAMPLE_RATE * durationMs / 1000f).toInt().coerceAtLeast(1)
        val buffer = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val freq = startFreq + (endFreq - startFreq) * t
            phase += 2.0 * PI * freq / SAMPLE_RATE

            val raw = when (waveform) {
                Waveform.SINE -> sin(phase)
                Waveform.SINE_BRIGHT -> sin(phase) * 0.78 + sin(phase * 2.0) * 0.22
                Waveform.TRIANGLE -> {
                    val norm = ((phase / (2.0 * PI)) % 1.0 + 1.0) % 1.0
                    4.0 * kotlin.math.abs(norm - 0.5) - 1.0
                }
            }

            // Smooth attack and exponential release to avoid clicks
            val attack = min(1f, i / (SAMPLE_RATE * 0.006f))
            val release = exp(-3.4f * t).toFloat()
            val envelope = attack * release * volume
            buffer[i] = (raw * envelope * Short.MAX_VALUE).toInt().coerceIn(
                Short.MIN_VALUE.toInt(),
                Short.MAX_VALUE.toInt(),
            ).toShort()
        }
        return buffer
    }

    private fun concat(arrays: List<ShortArray>): ShortArray {
        val total = arrays.sumOf { it.size }
        val result = ShortArray(total)
        var offset = 0
        for (arr in arrays) {
            arr.copyInto(result, offset)
            offset += arr.size
        }
        return result
    }

    private fun concatWithOverlap(first: ShortArray, second: ShortArray, overlapSamples: Int): ShortArray {
        val overlap = overlapSamples.coerceIn(0, min(first.size, second.size))
        val total = first.size + second.size - overlap
        val result = ShortArray(total)
        first.copyInto(result, 0)
        val secondStart = first.size - overlap
        for (i in second.indices) {
            val idx = secondStart + i
            val mixed = result[idx].toInt() + second[i].toInt()
            result[idx] = mixed.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return result
    }

    private fun playPcm(samples: ShortArray) {
        var track: AudioTrack? = null
        try {
            val bufferBytes = samples.size * 2
            track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build(),
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build(),
                )
                .setBufferSizeInBytes(bufferBytes)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()
            track.write(samples, 0, samples.size)
            track.play()
            val sleepMs = (samples.size * 1000L / SAMPLE_RATE) + 40L
            Thread.sleep(sleepMs)
        } catch (_: Exception) {
            // Safe fallback if audio device unavailable in container/emulator
        } finally {
            try {
                track?.stop()
                track?.release()
            } catch (_: Exception) {
            }
        }
    }

    companion object {
        private const val SAMPLE_RATE = 22050
    }
}
