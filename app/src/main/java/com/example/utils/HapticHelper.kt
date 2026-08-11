package com.example.utils

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.util.Log
import com.example.data.model.ReviewRating

class HapticHelper(context: Context) {
    private val vibrator: Vibrator? = try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vibratorManager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    } catch (e: Exception) {
        Log.e("HapticHelper", "Failed to initialize Vibrator", e)
        null
    }

    var isHapticEnabled: Boolean = true

    fun vibrateSuccess() {
        if (!isHapticEnabled || vibrator == null) return
        try {
            if (!vibrator.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator.vibrate(VibrationEffect.createOneShot(50L, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(50L)
            }
        } catch (e: Exception) {
            Log.e("HapticHelper", "Error vibrating success", e)
        }
    }

    fun vibrateError() {
        if (!isHapticEnabled || vibrator == null) return
        try {
            if (!vibrator.hasVibrator()) return
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val timings = longArrayOf(0, 50, 50, 50)
                val amplitudes = intArrayOf(0, 200, 0, 200)
                vibrator.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator.vibrate(longArrayOf(0, 50, 50, 50), -1)
            }
        } catch (e: Exception) {
            Log.e("HapticHelper", "Error vibrating error", e)
        }
    }

    fun triggerFeedback(rating: ReviewRating) {
        if (!isHapticEnabled || vibrator == null) return

        try {
            if (!vibrator.hasVibrator()) return

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                when (rating) {
                    ReviewRating.AGAIN -> {
                        val timings = longArrayOf(0, 50, 50, 50)
                        val amplitudes = intArrayOf(0, 200, 0, 200)
                        vibrator.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
                    }
                    ReviewRating.HARD -> {
                        vibrator.vibrate(VibrationEffect.createOneShot(80L, VibrationEffect.DEFAULT_AMPLITUDE))
                    }
                    ReviewRating.GOOD -> {
                        vibrator.vibrate(VibrationEffect.createOneShot(50L, VibrationEffect.DEFAULT_AMPLITUDE))
                    }
                    ReviewRating.EASY -> {
                        vibrator.vibrate(VibrationEffect.createOneShot(150L, VibrationEffect.DEFAULT_AMPLITUDE))
                    }
                }
            } else {
                @Suppress("DEPRECATION")
                when (rating) {
                    ReviewRating.AGAIN -> vibrator.vibrate(longArrayOf(0, 50, 50, 50), -1)
                    ReviewRating.HARD -> vibrator.vibrate(80L)
                    ReviewRating.GOOD -> vibrator.vibrate(50L)
                    ReviewRating.EASY -> vibrator.vibrate(150L)
                }
            }
        } catch (e: Exception) {
            Log.e("HapticHelper", "Error triggering haptic feedback", e)
        }
    }
}
