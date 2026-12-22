package com.azan.reminder.ui.views

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import kotlin.math.min

/**
 * Renders the circular countdown ring gauge used inside the hero counter card,
 * matching the home-screen widget's stroke weight, round caps, and active prayer accent.
 */
class HeroCountdownRingView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val density = resources.displayMetrics.density
    private val strokeWidth = 6.5f * density
    private val rectF = RectF()

    private var progressPercent: Int = 35
    private var accentColor: Int = Color.parseColor("#007AFF")
    private var trackColor: Int = Color.parseColor("#E6E7EB")

    private val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeWidth = this@HeroCountdownRingView.strokeWidth
        color = trackColor
    }

    private val progressPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeWidth = this@HeroCountdownRingView.strokeWidth
        color = accentColor
    }

    fun setRingState(progressPercent: Int, accentColor: Int, isLight: Boolean) {
        val clamped = progressPercent.coerceIn(0, 100)
        val resolvedTrack = if (isLight) Color.parseColor("#E6E7EB") else Color.parseColor("#262629")
        if (this.progressPercent == clamped && this.accentColor == accentColor && this.trackColor == resolvedTrack) {
            return
        }
        this.progressPercent = clamped
        this.accentColor = accentColor
        this.trackColor = resolvedTrack
        trackPaint.color = resolvedTrack
        progressPaint.color = accentColor
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val side = min(width, height).toFloat()
        if (side <= strokeWidth) return

        val halfStroke = strokeWidth / 2f
        val left = (width - side) / 2f + halfStroke + 1f
        val top = (height - side) / 2f + halfStroke + 1f
        val right = left + side - strokeWidth - 2f
        val bottom = top + side - strokeWidth - 2f
        rectF.set(left, top, right, bottom)

        canvas.drawOval(rectF, trackPaint)

        if (progressPercent > 0) {
            val sweepAngle = (progressPercent / 100f) * 360f
            val finalSweep = if (sweepAngle >= 360f) 359f else sweepAngle.coerceAtLeast(2f)
            canvas.drawArc(rectF, -90f, finalSweep, false, progressPaint)
        }
    }
}
