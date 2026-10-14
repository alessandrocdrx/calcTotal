package com.alessandro.tabuada.voice

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/** Bipes e vibração de acerto/erro. */
class Feedback(context: Context) {
    private val tone = runCatching { ToneGenerator(AudioManager.STREAM_MUSIC, 60) }.getOrNull()
    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= 31) {
        (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    fun correct(sound: Boolean) {
        if (sound) tone?.startTone(ToneGenerator.TONE_PROP_ACK, 120)
    }

    fun wrong(sound: Boolean, vibrate: Boolean) {
        if (sound) tone?.startTone(ToneGenerator.TONE_PROP_NACK, 250)
        if (vibrate) runCatching { vibrator?.vibrate(VibrationEffect.createOneShot(180, VibrationEffect.DEFAULT_AMPLITUDE)) }
    }

    fun release() = tone?.release()
}
