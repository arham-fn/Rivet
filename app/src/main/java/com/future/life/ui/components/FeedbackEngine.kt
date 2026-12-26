package com.future.life.ui.components

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log

/**
 * Zero-permission-conflict offline haptic + synthesized tone engine with diagnostic logging.
 */
object FeedbackEngine {
    private const val TAG = "RivetFeedback"

    enum class Cue { TICK, COMPLETE, MILESTONE, SNOOZE, ERROR }

    fun play(
        context: Context,
        cue: Cue,
        hapticsEnabled: Boolean,
        soundsEnabled: Boolean
    ) {
        Log.d(TAG, "play(cue=$cue, hapticsEnabled=$hapticsEnabled, soundsEnabled=$soundsEnabled)")
        if (hapticsEnabled) vibrate(context, cue)
        if (soundsEnabled) tone(cue)
    }

    fun vibrate(context: Context, cue: Cue) {
        runCatching {
            val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            if (vibrator == null || !vibrator.hasVibrator()) {
                Log.w(TAG, "vibrate skipped: vibrator=${vibrator != null}, hasVibrator=${vibrator?.hasVibrator()}")
                return
            }
            val effect = when (cue) {
                Cue.TICK -> VibrationEffect.createOneShot(18L, 120)
                Cue.COMPLETE -> VibrationEffect.createWaveform(longArrayOf(0, 22, 34, 30), intArrayOf(0, 160, 0, 240), -1)
                Cue.MILESTONE -> VibrationEffect.createWaveform(longArrayOf(0, 22, 30, 28, 30, 48), intArrayOf(0, 170, 0, 210, 0, 255), -1)
                Cue.SNOOZE -> VibrationEffect.createOneShot(26L, 140)
                Cue.ERROR -> VibrationEffect.createWaveform(longArrayOf(0, 35, 45, 35), intArrayOf(0, 220, 0, 220), -1)
            }
            vibrator.vibrate(effect)
            Log.d(TAG, "vibrate dispatched: cue=$cue")
        }.onFailure { err ->
            Log.e(TAG, "vibrate failed: ${err.message}", err)
        }
    }

    fun tone(cue: Cue) {
        runCatching {
            val (toneType, durationMs) = when (cue) {
                Cue.TICK -> ToneGenerator.TONE_PROP_BEEP to 35
                Cue.COMPLETE -> ToneGenerator.TONE_PROP_ACK to 80
                Cue.MILESTONE -> ToneGenerator.TONE_PROP_BEEP2 to 130
                Cue.SNOOZE -> ToneGenerator.TONE_PROP_NACK to 65
                Cue.ERROR -> ToneGenerator.TONE_SUP_ERROR to 95
            }
            val gen = ToneGenerator(AudioManager.STREAM_MUSIC, 85)
            val started = gen.startTone(toneType, durationMs)
            Log.d(TAG, "tone started=$started, cue=$cue, durationMs=$durationMs")
            Handler(Looper.getMainLooper()).postDelayed({
                runCatching { gen.release() }
            }, durationMs + 140L)
        }.onFailure { err ->
            Log.e(TAG, "tone failed: ${err.message}", err)
        }
    }
}
