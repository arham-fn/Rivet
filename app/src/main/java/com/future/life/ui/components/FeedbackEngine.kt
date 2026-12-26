package com.future.life.ui.components

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

/**
 * Zero-permission, offline haptic + synthesized tone engine.
 * Safe on all API 26+ devices; falls back cleanly if vibrator/audio is unavailable.
 */
object FeedbackEngine {
    enum class Cue { TICK, COMPLETE, MILESTONE, SNOOZE, ERROR }

    fun play(
        context: Context,
        cue: Cue,
        hapticsEnabled: Boolean,
        soundsEnabled: Boolean
    ) {
        if (hapticsEnabled) vibrate(context, cue)
        if (soundsEnabled) tone(cue)
    }

    private fun vibrate(context: Context, cue: Cue) {
        runCatching {
            val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator == null || !vibrator.hasVibrator()) return
            val effect = when (cue) {
                Cue.TICK -> VibrationEffect.createOneShot(14L, 90)
                Cue.COMPLETE -> VibrationEffect.createWaveform(longArrayOf(0, 18, 32, 26), intArrayOf(0, 140, 0, 220), -1)
                Cue.MILESTONE -> VibrationEffect.createWaveform(longArrayOf(0, 20, 30, 24, 30, 42), intArrayOf(0, 150, 0, 190, 0, 255), -1)
                Cue.SNOOZE -> VibrationEffect.createOneShot(22L, 120)
                Cue.ERROR -> VibrationEffect.createWaveform(longArrayOf(0, 30, 40, 30), intArrayOf(0, 200, 0, 200), -1)
            }
            vibrator.vibrate(effect)
        }
    }

    private fun tone(cue: Cue) {
        runCatching {
            val (toneType, durationMs) = when (cue) {
                Cue.TICK -> ToneGenerator.TONE_PROP_BEEP to 30
                Cue.COMPLETE -> ToneGenerator.TONE_PROP_ACK to 70
                Cue.MILESTONE -> ToneGenerator.TONE_PROP_BEEP2 to 120
                Cue.SNOOZE -> ToneGenerator.TONE_PROP_NACK to 55
                Cue.ERROR -> ToneGenerator.TONE_SUP_ERROR to 90
            }
            val gen = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 45)
            gen.startTone(toneType, durationMs)
            // Release shortly after tone ends without blocking main thread
            android.os.Handler(android.os.Looper.getMainLooper()).postDelayed({
                runCatching { gen.release() }
            }, durationMs + 120L)
        }
    }
}
