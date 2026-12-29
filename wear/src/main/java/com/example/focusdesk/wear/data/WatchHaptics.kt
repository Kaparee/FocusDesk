package com.example.focusdesk.wear.data

import android.content.Context
import android.media.AudioAttributes
import android.os.Build
import android.os.PowerManager
import android.os.VibrationAttributes
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager

object WatchHaptics {
    fun holdMillisForPattern(pattern: String): Long = when (pattern) {
        "SHORT" -> 1000L
        "STRONG" -> 5800L
        else -> 4500L
    }

    fun shouldVibrate(context: Context, mode: String): Boolean = when (mode) {
        "OFF" -> false
        "SCREEN_ON_ONLY" -> {
            val pm = context.getSystemService(Context.POWER_SERVICE) as PowerManager
            pm.isInteractive
        }
        else -> true
    }

    fun vibrateWithProfile(context: Context, mode: String, pattern: String) {
        if (!shouldVibrate(context, mode)) return
        val (timings, amplitudes) = when (pattern) {
            "SHORT" ->
                longArrayOf(220, 150, 220) to intArrayOf(220, 0, 220)
            "STRONG" ->
                longArrayOf(1200, 250, 600, 250, 600, 250, 2200) to intArrayOf(255, 0, 255, 0, 255, 0, 255)
            else ->
                longArrayOf(800, 300, 240, 200, 240, 300, 2000) to intArrayOf(255, 0, 200, 0, 200, 0, 255)
        }
        vibratePattern(context, timings, amplitudes)
    }

    private fun vibratePattern(context: Context, timings: LongArray, amplitudes: IntArray) {
        runCatching {
            val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as VibratorManager
                manager.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            }
            if (!vibrator.hasVibrator()) return

            val effect = if (vibrator.hasAmplitudeControl()) {
                VibrationEffect.createWaveform(timings, amplitudes, -1)
            } else {
                VibrationEffect.createWaveform(timings, -1)
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val attrs = VibrationAttributes.Builder()
                    .setUsage(VibrationAttributes.USAGE_ALARM)
                    .build()
                vibrator.vibrate(effect, attrs)
            } else {
                @Suppress("DEPRECATION")
                val attrs = AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .build()
                @Suppress("DEPRECATION")
                vibrator.vibrate(effect, attrs)
            }
        }
    }
}
