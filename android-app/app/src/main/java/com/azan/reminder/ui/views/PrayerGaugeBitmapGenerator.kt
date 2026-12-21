package com.azan.reminder.ui.views

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF

object PrayerGaugeBitmapGenerator {

    fun generateGaugeRing(
        context: Context,
        progressPercent: Int,
        accentColor: Int,
        isLight: Boolean,
        sizeDp: Int = 84
    ): Bitmap {
        val density = context.resources.displayMetrics.density
        val sizePx = (sizeDp * density).toInt().coerceAtLeast(1)
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val strokeWidth = 6.5f * density
        val halfStroke = strokeWidth / 2f
        val rectF = RectF(
            halfStroke + 1f,
            halfStroke + 1f,
            sizePx - halfStroke - 1f,
            sizePx - halfStroke - 1f
        )

        // 1. Background Track Ring
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            this.strokeWidth = strokeWidth
            color = if (isLight) Color.parseColor("#E6E7EB") else Color.parseColor("#262629")
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawOval(rectF, trackPaint)

        // 2. Active Progress Arc
        val clampedPercent = progressPercent.coerceIn(0, 100)
        if (clampedPercent > 0) {
            val progressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                this.strokeWidth = strokeWidth
                color = accentColor
                strokeCap = Paint.Cap.ROUND
            }
            // Start from 12 o'clock (-90 degrees) and sweep clockwise
            val sweepAngle = (clampedPercent / 100f) * 360f
            // If near full, leave a tiny gap as seen in modern ring designs
            val finalSweep = if (sweepAngle >= 360f) 359f else sweepAngle.coerceAtLeast(2f)
            canvas.drawArc(rectF, -90f, finalSweep, false, progressPaint)
        }

        return bitmap
    }
}
