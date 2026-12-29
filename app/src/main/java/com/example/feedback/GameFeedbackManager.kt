package com.example.feedback

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.sin

class GameFeedbackManager(context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val sampleRate = 44100

    private val vibrator: Vibrator? = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(VibratorManager::class.java)
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    } catch (_: Exception) {
        null
    }

    private val eatPcm = synthesizeSweep(startHz = 520f, endHz = 1040f, durationMs = 95, volume = 0.28f)
    private val bonusPcm = synthesizeArpeggio(floatArrayOf(659f, 880f, 1318f), noteMs = 55, volume = 0.30f)
    private val startPcm = synthesizeArpeggio(floatArrayOf(392f, 587f), noteMs = 60, volume = 0.22f)
    private val pausePcm = synthesizeSweep(startHz = 480f, endHz = 320f, durationMs = 65, volume = 0.16f)
    private val turnPcm = synthesizeSweep(startHz = 300f, endHz = 360f, durationMs = 20, volume = 0.08f)
    private val gameOverPcm = synthesizeSweep(startHz = 420f, endHz = 95f, durationMs = 360, volume = 0.30f)

    fun onEatFood(soundEnabled: Boolean, vibrationEnabled: Boolean) {
        if (soundEnabled) playPcm(eatPcm)
        if (vibrationEnabled) vibrate(durationMs = 28L, amplitude = 150)
    }

    fun onEatBonus(soundEnabled: Boolean, vibrationEnabled: Boolean) {
        if (soundEnabled) playPcm(bonusPcm)
        if (vibrationEnabled) vibratePattern(longArrayOf(0, 28, 35, 45))
    }

    fun onTurn(soundEnabled: Boolean, vibrationEnabled: Boolean) {
        if (soundEnabled) playPcm(turnPcm)
        if (vibrationEnabled) vibrate(durationMs = 10L, amplitude = 55)
    }

    fun onGameStart(soundEnabled: Boolean, vibrationEnabled: Boolean) {
        if (soundEnabled) playPcm(startPcm)
        if (vibrationEnabled) vibrate(durationMs = 22L, amplitude = 110)
    }

    fun onPauseToggle(soundEnabled: Boolean, vibrationEnabled: Boolean) {
        if (soundEnabled) playPcm(pausePcm)
        if (vibrationEnabled) vibrate(durationMs = 16L, amplitude = 90)
    }

    fun onGameOver(soundEnabled: Boolean, vibrationEnabled: Boolean) {
        if (soundEnabled) playPcm(gameOverPcm)
        if (vibrationEnabled) vibratePattern(longArrayOf(0, 80, 40, 140))
    }

    private fun playPcm(samples: ShortArray) {
        scope.launch {
            var track: AudioTrack? = null
            try {
                val byteCount = samples.size * 2
                track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setSampleRate(sampleRate)
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .setBufferSizeInBytes(byteCount)
                    .build()

                track.write(samples, 0, samples.size)
                track.play()
                val playMs = (samples.size * 1000L) / sampleRate + 60L
                delay(playMs)
            } catch (_: Exception) {
                // Gracefully ignore audio failures on restricted/headless environments
            } finally {
                try {
                    track?.stop()
                    track?.release()
                } catch (_: Exception) {
                }
            }
        }
    }

    private fun vibrate(durationMs: Long, amplitude: Int) {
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
        }
    }

    private fun vibratePattern(timings: LongArray) {
        val vib = vibrator ?: return
        if (!vib.hasVibrator()) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vib.vibrate(VibrationEffect.createWaveform(timings, -1))
            } else {
                @Suppress("DEPRECATION")
                vib.vibrate(timings, -1)
            }
        } catch (_: Exception) {
        }
    }

    private fun synthesizeSweep(
        startHz: Float,
        endHz: Float,
        durationMs: Int,
        volume: Float
    ): ShortArray {
        val count = (sampleRate * durationMs) / 1000
        val out = ShortArray(count)
        var phase = 0.0
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val freq = startHz + (endHz - startHz) * t
            phase += 2.0 * PI * freq / sampleRate
            // Smooth attack and decay envelope to prevent clicks
            val envelope = when {
                t < 0.06f -> t / 0.06f
                else -> (1f - (t - 0.06f) / 0.94f).coerceAtLeast(0f)
            }
            val wave = sin(phase) * 0.75 + sin(phase * 2.0) * 0.25
            out[i] = (wave * envelope * volume * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    private fun synthesizeArpeggio(
        freqs: FloatArray,
        noteMs: Int,
        volume: Float
    ): ShortArray {
        val samplesPerNote = (sampleRate * noteMs) / 1000
        val out = ShortArray(samplesPerNote * freqs.size)
        var phase = 0.0
        freqs.forEachIndexed { idx, freq ->
            val offset = idx * samplesPerNote
            for (i in 0 until samplesPerNote) {
                val t = i.toFloat() / samplesPerNote
                phase += 2.0 * PI * freq / sampleRate
                val env = if (t < 0.1f) t / 0.1f else (1f - (t - 0.1f) / 0.9f).coerceAtLeast(0f)
                val sample = sin(phase) * env * volume * Short.MAX_VALUE
                out[offset + i] = sample.toInt().toShort()
            }
        }
        return out
    }

    fun release() {
        scope.cancel()
    }
}
