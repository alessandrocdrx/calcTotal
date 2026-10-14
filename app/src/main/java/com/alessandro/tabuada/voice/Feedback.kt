package com.alessandro.tabuada.voice

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.sin

/** Sons e vibração de acerto/erro, bem distintos: acerto = arpejo agudo subindo; erro = buzina grave descendo. */
class Feedback(context: Context) {
    private val rate = 44100
    private val okSound = synth(listOf(784.0 to 90, 1047.0 to 90, 1319.0 to 200), square = false)
    private val badSound = synth(listOf(311.0 to 220, 233.0 to 380), square = true)
    private var track: AudioTrack? = null

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= 31) {
        (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    fun correct(sound: Boolean, vibrate: Boolean = false) {
        if (sound) play(okSound)
        if (vibrate) runCatching { vibrator?.vibrate(VibrationEffect.createOneShot(40, VibrationEffect.DEFAULT_AMPLITUDE)) }
    }

    fun wrong(sound: Boolean, vibrate: Boolean) {
        if (sound) play(badSound)
        if (vibrate) runCatching { vibrator?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 180, 90, 260), -1)) }
    }

    /** Notas (frequência Hz to duração ms) com envelope curto para não estalar. */
    private fun synth(notes: List<Pair<Double, Int>>, square: Boolean): ShortArray {
        val out = ArrayList<Short>()
        for ((f, ms) in notes) {
            val n = rate * ms / 1000
            val fade = rate * 8 / 1000
            for (i in 0 until n) {
                val s = sin(2 * PI * f * i / rate)
                val v = if (square) (if (s >= 0) 0.55 else -0.55) + 0.35 * s else s
                val env = min(1.0, min(i, n - i).toDouble() / fade)
                out.add((v * env * 0.9 * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767).toShort())
            }
        }
        return out.toShortArray()
    }

    private fun play(pcm: ShortArray) {
        runCatching {
            track?.release()
            track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(rate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(pcm.size * 2)
                .build()
                .also { it.write(pcm, 0, pcm.size); it.play() }
        }
    }

    fun release() {
        runCatching { track?.release() }
        track = null
    }
}
