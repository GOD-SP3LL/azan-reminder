package com.azan.reminder.ui.animations

import android.annotation.SuppressLint
import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.MotionEvent
import android.view.View
import android.view.animation.OvershootInterpolator
import android.view.animation.PathInterpolator

object IosAnimationHelper {

    // Exact iOS timing curves (cubic-bezier)
    val IOS_CURVE = PathInterpolator(0.25f, 0.1f, 0.25f, 1.0f)
    val IOS_SPRING_NAV = PathInterpolator(0.32f, 0.72f, 0.0f, 1.0f)
    val IOS_OVERSHOOT = OvershootInterpolator(1.2f)

    /**
     * Applies the signature iOS tactile spring press effect.
     * When touched down, view scales down to targetScale with subtle dim.
     * On release, it springs back to 1.0f and triggers an iOS taptic tick.
     */
    @SuppressLint("ClickableViewAccessibility")
    fun attachSpringPress(view: View, targetScale: Float = 0.96f, onClick: (() -> Unit)? = null) {
        view.setOnTouchListener { v, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    IosHaptics.selectionTick(v.context)
                    v.animate()
                        .scaleX(targetScale)
                        .scaleY(targetScale)
                        .alpha(0.85f)
                        .setDuration(120)
                        .setInterpolator(IOS_CURVE)
                        .start()
                }
                MotionEvent.ACTION_UP -> {
                    v.animate()
                        .scaleX(1.0f)
                        .scaleY(1.0f)
                        .alpha(1.0f)
                        .setDuration(220)
                        .setInterpolator(IOS_OVERSHOOT)
                        .withEndAction {
                            onClick?.invoke()
                        }
                        .start()
                    v.performClick()
                }
                MotionEvent.ACTION_CANCEL -> {
                    v.animate()
                        .scaleX(1.0f)
                        .scaleY(1.0f)
                        .alpha(1.0f)
                        .setDuration(180)
                        .setInterpolator(IOS_CURVE)
                        .start()
                }
            }
            true
        }
    }

    /**
     * iOS Sub-screen push transition (Slide in from Right with subtle scale)
     */
    fun slideInFromRight(view: View, onComplete: (() -> Unit)? = null) {
        view.alpha = 0.5f
        view.translationX = 350f
        view.animate()
            .translationX(0f)
            .alpha(1.0f)
            .setDuration(280)
            .setInterpolator(IOS_SPRING_NAV)
            .withEndAction { onComplete?.invoke() }
            .start()
    }

    /**
     * iOS Sub-screen pop transition (Slide out to Right)
     */
    fun slideOutToRight(view: View, onComplete: (() -> Unit)? = null) {
        view.animate()
            .translationX(400f)
            .alpha(0.0f)
            .setDuration(220)
            .setInterpolator(IOS_CURVE)
            .withEndAction {
                view.translationX = 0f
                view.alpha = 1.0f
                onComplete?.invoke()
            }
            .start()
    }

    /**
     * iOS Tab Switch Crossfade with subtle 0.98 -> 1.0 scale
     */
    fun tabCrossfade(view: View) {
        view.alpha = 0.0f
        view.scaleX = 0.985f
        view.scaleY = 0.985f
        view.animate()
            .alpha(1.0f)
            .scaleX(1.0f)
            .scaleY(1.0f)
            .setDuration(190)
            .setInterpolator(IOS_CURVE)
            .start()
    }

    /**
     * iOS Card subtle entry animation
     */
    fun animateCardEntry(view: View, delayMs: Long = 0) {
        view.alpha = 0f
        view.translationY = 24f
        view.animate()
            .alpha(1f)
            .translationY(0f)
            .setStartDelay(delayMs)
            .setDuration(260)
            .setInterpolator(IOS_SPRING_NAV)
            .start()
    }
}

object IosHaptics {

    /**
     * iOS Taptic Engine selection tick (e.g. segmented picker switch, list row touch)
     */
    fun selectionTick(context: Context) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val vibrator = getVibrator(context)
                vibrator?.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_TICK))
            } else {
                @Suppress("DEPRECATION")
                getVibrator(context)?.vibrate(8L)
            }
        } catch (_: Exception) {}
    }

    /**
     * iOS Taptic Engine medium impact (e.g. card tap, button click, bell toggle)
     */
    fun mediumImpact(context: Context) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val vibrator = getVibrator(context)
                vibrator?.vibrate(VibrationEffect.createPredefined(VibrationEffect.EFFECT_CLICK))
            } else {
                @Suppress("DEPRECATION")
                getVibrator(context)?.vibrate(15L)
            }
        } catch (_: Exception) {}
    }

    /**
     * Authentic double-pulse Heartbeat haptic (Lub-Dub)
     * Beat 1 (Lub): 18ms pulse
     * Pause: 70ms
     * Beat 2 (Dub): 30ms resonant pulse
     */
    fun heartbeatFeedback(context: Context) {
        try {
            val vibrator = getVibrator(context)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val timings = longArrayOf(0, 18, 70, 30)
                val amplitudes = intArrayOf(0, 190, 0, 255)
                vibrator?.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(longArrayOf(0, 18, 70, 30), -1)
            }
        } catch (_: Exception) {}
    }

    /**
     * iOS Success notification haptic (double micro-pulse)
     */
    fun successFeedback(context: Context) {
        try {
            val vibrator = getVibrator(context)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val timings = longArrayOf(0, 12, 50, 18)
                val amplitudes = intArrayOf(0, 180, 0, 255)
                vibrator?.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(25L)
            }
        } catch (_: Exception) {}
    }

    private fun getVibrator(context: Context): Vibrator? {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }
}