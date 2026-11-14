package com.azan.reminder.ui.views

import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.Choreographer
import android.view.View
import kotlin.math.*

class MosqueSkyView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    var currentPrayer: String = "dhuhr"
        set(value) {
            field = value
            invalidate()
        }

    private val cornerRadius = 12f * resources.displayMetrics.density
    private val clipPath = Path()
    private val rectF = RectF()

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val starPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.FILL
    }

    // Ambient Animation State (60fps/120fps Choreographer engine)
    private var animTime: Float = 0f
    private var isAnimating: Boolean = false
    private var lastFrameNanos: Long = 0L

    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (!isAttachedToWindow || visibility != VISIBLE) {
                isAnimating = false
                return
            }

            if (lastFrameNanos > 0L) {
                val dt = (frameTimeNanos - lastFrameNanos) / 1_000_000_000f
                animTime += dt.coerceIn(0f, 0.1f)
            }
            lastFrameNanos = frameTimeNanos

            invalidate()

            if (isAnimating) {
                Choreographer.getInstance().postFrameCallback(this)
            }
        }
    }

    private fun startAnimation() {
        if (!isAnimating && isAttachedToWindow && visibility == VISIBLE) {
            isAnimating = true
            lastFrameNanos = 0L
            Choreographer.getInstance().postFrameCallback(frameCallback)
        }
    }

    private fun stopAnimation() {
        if (isAnimating) {
            isAnimating = false
            Choreographer.getInstance().removeFrameCallback(frameCallback)
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        startAnimation()
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        stopAnimation()
    }

    override fun onVisibilityChanged(changedView: View, visibility: Int) {
        super.onVisibilityChanged(changedView, visibility)
        if (visibility == VISIBLE && isAttachedToWindow) {
            startAnimation()
        } else {
            stopAnimation()
        }
    }

    override fun onWindowVisibilityChanged(visibility: Int) {
        super.onWindowVisibilityChanged(visibility)
        if (visibility == VISIBLE && isAttachedToWindow) {
            startAnimation()
        } else {
            stopAnimation()
        }
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        rectF.set(0f, 0f, w.toFloat(), h.toFloat())
        clipPath.reset()
        clipPath.addRoundRect(rectF, cornerRadius, cornerRadius, Path.Direction.CW)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        canvas.save()
        canvas.clipPath(clipPath)

        val w = width.toFloat()
        val h = height.toFloat()

        when (currentPrayer.lowercase()) {
            "fajr" -> drawFajrScene(canvas, w, h)
            "asr" -> drawAsrScene(canvas, w, h)
            "maghrib" -> drawMaghribScene(canvas, w, h)
            "isha" -> drawIshaScene(canvas, w, h)
            else -> drawDhuhrScene(canvas, w, h)
        }

        canvas.restore()
    }

    private fun drawFajrScene(canvas: Canvas, w: Float, h: Float) {
        // Sky gradient
        val sky = LinearGradient(
            0f, 0f, 0f, h,
            intArrayOf(Color.parseColor("#0A1330"), Color.parseColor("#3B3F82"), Color.parseColor("#D98AA0"), Color.parseColor("#FBE3B8")),
            floatArrayOf(0f, 0.45f, 0.75f, 1f),
            Shader.TileMode.CLAMP
        )
        paint.shader = sky
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.shader = null

        // Animated Twinkling Dawn Stars
        val a1 = (130 + 110 * sin(animTime * 2.2f + 0.4f)).toInt().coerceIn(35, 245)
        val a2 = (130 + 110 * sin(animTime * 2.8f + 1.8f)).toInt().coerceIn(35, 245)
        val a3 = (130 + 110 * sin(animTime * 1.9f + 3.1f)).toInt().coerceIn(35, 245)
        val a4 = (130 + 110 * sin(animTime * 3.1f + 4.3f)).toInt().coerceIn(35, 245)

        starPaint.alpha = a1; canvas.drawCircle(w * 0.15f, h * 0.18f, 2.0f, starPaint)
        starPaint.alpha = a2; canvas.drawCircle(w * 0.38f, h * 0.12f, 1.8f, starPaint)
        starPaint.alpha = a3; canvas.drawCircle(w * 0.65f, h * 0.22f, 2.2f, starPaint)
        starPaint.alpha = a4; canvas.drawCircle(w * 0.85f, h * 0.14f, 1.8f, starPaint)

        // Animated Crescent Moon Halo Glow
        val moonGlowRadius = 26f + 4f * sin(animTime * 1.5f)
        val moonGlow = RadialGradient(
            w * 0.22f, h * 0.28f, moonGlowRadius,
            intArrayOf(Color.argb(90, 250, 240, 210), Color.TRANSPARENT),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP
        )
        paint.shader = moonGlow
        canvas.drawCircle(w * 0.22f, h * 0.28f, moonGlowRadius, paint)
        paint.shader = null

        // Crescent Moon
        paint.color = Color.parseColor("#F7ECD2")
        paint.alpha = 210
        val moonPath = Path().apply {
            addCircle(w * 0.22f, h * 0.28f, 16f, Path.Direction.CW)
            op(Path().apply { addCircle(w * 0.26f, h * 0.26f, 14f, Path.Direction.CW) }, Path.Op.DIFFERENCE)
        }
        canvas.drawPath(moonPath, paint)

        // Distant Mountains
        paint.color = Color.parseColor("#7A74A8")
        paint.alpha = 230
        val mtn1 = Path().apply {
            moveTo(0f, h * 0.65f)
            lineTo(w * 0.2f, h * 0.52f)
            lineTo(w * 0.4f, h * 0.62f)
            lineTo(w * 0.65f, h * 0.48f)
            lineTo(w * 0.85f, h * 0.64f)
            lineTo(w, h * 0.55f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        canvas.drawPath(mtn1, paint)

        // Foreground Hills & Mosque silhouette
        paint.color = Color.parseColor("#1B1A45")
        paint.alpha = 255
        val ground = Path().apply {
            moveTo(0f, h * 0.85f)
            quadTo(w * 0.5f, h * 0.78f, w, h * 0.82f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        canvas.drawPath(ground, paint)

        drawMosqueSilhouette(canvas, w * 0.5f, h * 0.82f, 0.75f, Color.parseColor("#0D0C28"))
    }

    private fun drawDhuhrScene(canvas: Canvas, w: Float, h: Float) {
        // Bright midday blue sky
        val sky = LinearGradient(
            0f, 0f, 0f, h,
            intArrayOf(Color.parseColor("#1F66C0"), Color.parseColor("#4F9BDD"), Color.parseColor("#A5D3F2")),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        paint.shader = sky
        canvas.drawRect(0f, 0f, w, h, paint)

        // Animated Sun radial glow breath
        val sunPulse = 1.0f + 0.05f * sin(animTime * 1.6f)
        val sunGlow = RadialGradient(
            w * 0.72f, h * 0.2f, (w * 0.4f) * sunPulse,
            intArrayOf(Color.argb(240, 255, 255, 255), Color.argb(80, 255, 243, 200), Color.TRANSPARENT),
            floatArrayOf(0f, 0.4f, 1f),
            Shader.TileMode.CLAMP
        )
        paint.shader = sunGlow
        canvas.drawCircle(w * 0.72f, h * 0.2f, (w * 0.4f) * sunPulse, paint)

        // Sun disk
        paint.shader = null
        paint.color = Color.parseColor("#FFFDF0")
        canvas.drawCircle(w * 0.72f, h * 0.2f, 14f, paint)

        // Animated Drifting Clouds (smooth wrapping)
        paint.color = Color.WHITE
        paint.alpha = 220
        val cloud1X = ((w * 0.25f + animTime * 12f) % (w + 80f)) - 40f
        val cloud2X = ((w * 0.8f + animTime * 7f) % (w + 80f)) - 40f
        drawCloud(canvas, cloud1X, h * 0.26f, 32f)
        drawCloud(canvas, cloud2X, h * 0.42f, 26f)

        // Sand base
        paint.color = Color.parseColor("#EBD9AE")
        paint.alpha = 255
        canvas.drawRect(0f, h * 0.75f, w, h, paint)

        // White Mosque with gold finial
        drawMosqueSilhouette(canvas, w * 0.5f, h * 0.76f, 0.95f, Color.parseColor("#F6F1E4"))

        // Golden dome finial with gentle sparkle
        paint.color = Color.parseColor("#E8B84F")
        val finialR = 2.5f + 0.4f * sin(animTime * 2.5f)
        canvas.drawCircle(w * 0.5f, h * 0.53f, finialR, paint)
    }

    private fun drawAsrScene(canvas: Canvas, w: Float, h: Float) {
        // Golden afternoon sky
        val sky = LinearGradient(
            0f, 0f, 0f, h,
            intArrayOf(Color.parseColor("#2D5F9E"), Color.parseColor("#E6B070"), Color.parseColor("#F7D79A")),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        paint.shader = sky
        canvas.drawRect(0f, 0f, w, h, paint)

        // Animated Lowered sun breathing glow
        val sunPulse = 1.0f + 0.04f * sin(animTime * 1.3f)
        val sunGlow = RadialGradient(
            w * 0.78f, h * 0.35f, (w * 0.4f) * sunPulse,
            intArrayOf(Color.argb(230, 255, 233, 184), Color.argb(60, 255, 200, 120), Color.TRANSPARENT),
            floatArrayOf(0f, 0.4f, 1f),
            Shader.TileMode.CLAMP
        )
        paint.shader = sunGlow
        canvas.drawCircle(w * 0.78f, h * 0.35f, (w * 0.4f) * sunPulse, paint)

        paint.shader = null
        paint.color = Color.parseColor("#FFF1CC")
        canvas.drawCircle(w * 0.78f, h * 0.35f, 12f, paint)

        // Animated afternoon wisps
        val wispX = ((w * 0.3f + animTime * 9f) % (w + 80f)) - 40f
        paint.color = Color.argb(160, 255, 240, 210)
        drawCloud(canvas, wispX, h * 0.22f, 22f)

        // Warm brown sand ground
        paint.color = Color.parseColor("#B77A45")
        canvas.drawRect(0f, h * 0.78f, w, h, paint)

        // Mosque silhouette
        drawMosqueSilhouette(canvas, w * 0.46f, h * 0.78f, 0.95f, Color.parseColor("#52301F"))
    }

    private fun drawMaghribScene(canvas: Canvas, w: Float, h: Float) {
        // Sunset twilight gradient
        val sky = LinearGradient(
            0f, 0f, 0f, h,
            intArrayOf(Color.parseColor("#1D1B4B"), Color.parseColor("#7A2F6E"), Color.parseColor("#E2553F"), Color.parseColor("#FFD27A")),
            floatArrayOf(0f, 0.4f, 0.7f, 1f),
            Shader.TileMode.CLAMP
        )
        paint.shader = sky
        canvas.drawRect(0f, 0f, w, h, paint)

        // Setting sun glow
        val sunGlow = RadialGradient(
            w * 0.54f, h * 0.75f, (w * 0.35f) * (1f + 0.04f * sin(animTime * 1.5f)),
            intArrayOf(Color.argb(130, 255, 210, 120), Color.TRANSPARENT),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP
        )
        paint.shader = sunGlow
        canvas.drawCircle(w * 0.54f, h * 0.75f, (w * 0.35f) * (1f + 0.04f * sin(animTime * 1.5f)), paint)
        paint.shader = null

        // Setting sun on horizon
        paint.color = Color.parseColor("#FFE9B5")
        val sunRect = RectF(w * 0.4f, h * 0.65f, w * 0.68f, h * 0.85f)
        canvas.drawArc(sunRect, 180f, 180f, true, paint)

        // Sea / Reflection
        paint.color = Color.parseColor("#26173B")
        canvas.drawRect(0f, h * 0.75f, w, h, paint)

        // Animated Shimmering Water Ripples
        val waveShift1 = sin(animTime * 2.8f) * 3f
        val waveShift2 = sin(animTime * 2.8f + 1.2f) * 2.5f
        val waveShift3 = sin(animTime * 2.8f + 2.4f) * 2f

        paint.color = Color.parseColor("#FFE9B5")
        paint.alpha = (140 + (25 * sin(animTime * 2f))).toInt().coerceIn(100, 180)
        canvas.drawRoundRect(w * 0.48f - waveShift1, h * 0.78f, w * 0.60f + waveShift1, h * 0.80f, 2f, 2f, paint)
        canvas.drawRoundRect(w * 0.50f - waveShift2, h * 0.82f, w * 0.58f + waveShift2, h * 0.835f, 2f, 2f, paint)
        canvas.drawRoundRect(w * 0.52f - waveShift3, h * 0.85f, w * 0.56f + waveShift3, h * 0.865f, 2f, 2f, paint)

        // Dark Mosque silhouette
        drawMosqueSilhouette(canvas, w * 0.28f, h * 0.75f, 0.72f, Color.parseColor("#14091F"))
    }

    private fun drawIshaScene(canvas: Canvas, w: Float, h: Float) {
        // Deep night sky
        val sky = LinearGradient(
            0f, 0f, 0f, h,
            intArrayOf(Color.parseColor("#050814"), Color.parseColor("#0A1028"), Color.parseColor("#181B38"), Color.parseColor("#241E38")),
            floatArrayOf(0f, 0.4f, 0.8f, 1f),
            Shader.TileMode.CLAMP
        )
        paint.shader = sky
        canvas.drawRect(0f, 0f, w, h, paint)

        // Animated Twinkling Constellation Stars
        val a1 = (140 + 100 * sin(animTime * 2.1f + 0.2f)).toInt().coerceIn(40, 245)
        val a2 = (140 + 100 * sin(animTime * 2.7f + 1.5f)).toInt().coerceIn(40, 245)
        val a3 = (140 + 100 * sin(animTime * 1.8f + 2.8f)).toInt().coerceIn(40, 245)
        val a4 = (140 + 100 * sin(animTime * 3.3f + 4.1f)).toInt().coerceIn(40, 245)
        val a5 = (140 + 100 * sin(animTime * 2.4f + 5.2f)).toInt().coerceIn(40, 245)

        starPaint.alpha = a1; canvas.drawCircle(w * 0.16f, h * 0.15f, 1.8f, starPaint)
        starPaint.alpha = a2; canvas.drawCircle(w * 0.45f, h * 0.12f, 1.4f, starPaint)
        starPaint.alpha = a3; canvas.drawCircle(w * 0.75f, h * 0.22f, 2.0f, starPaint)
        starPaint.alpha = a4; canvas.drawCircle(w * 0.90f, h * 0.10f, 1.6f, starPaint)
        starPaint.alpha = a5; canvas.drawCircle(w * 0.32f, h * 0.32f, 1.5f, starPaint)

        // Animated Soft lunar halo glow breath
        val moonPulse = 1.0f + 0.05f * sin(animTime * 1.2f)
        val moonGlow = RadialGradient(
            w * 0.72f, h * 0.26f, (w * 0.35f) * moonPulse,
            intArrayOf(Color.argb(120, 200, 210, 255), Color.TRANSPARENT),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP
        )
        paint.shader = moonGlow
        canvas.drawCircle(w * 0.72f, h * 0.26f, (w * 0.35f) * moonPulse, paint)

        // Crescent Moon
        paint.shader = null
        paint.color = Color.parseColor("#F4EED8")
        paint.alpha = 240
        val moon = Path().apply {
            addCircle(w * 0.72f, h * 0.26f, 18f, Path.Direction.CW)
            op(Path().apply { addCircle(w * 0.76f, h * 0.23f, 15f, Path.Direction.CW) }, Path.Op.DIFFERENCE)
        }
        canvas.drawPath(moon, paint)

        // Dark hill ground
        paint.color = Color.parseColor("#0A091A")
        val ground = Path().apply {
            moveTo(0f, h * 0.82f)
            quadTo(w * 0.4f, h * 0.78f, w, h * 0.84f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        canvas.drawPath(ground, paint)

        // Dark Mosque with illuminated arched windows
        drawMosqueSilhouette(canvas, w * 0.5f, h * 0.82f, 0.85f, Color.parseColor("#05070E"))

        // Animated warm lantern window flicker inside the mosque
        val flicker = (sin(animTime * 4.2f) * cos(animTime * 2.3f)).toFloat()
        val winAlpha = (210 + (35 * flicker)).toInt().coerceIn(160, 250)
        paint.color = Color.parseColor("#E8B84F")
        paint.alpha = winAlpha
        canvas.drawRoundRect(w * 0.44f, h * 0.77f, w * 0.47f, h * 0.81f, 3f, 3f, paint)
        canvas.drawRoundRect(w * 0.49f, h * 0.76f, w * 0.52f, h * 0.81f, 3f, 3f, paint)
        canvas.drawRoundRect(w * 0.54f, h * 0.77f, w * 0.57f, h * 0.81f, 3f, 3f, paint)
    }

    private fun drawCloud(canvas: Canvas, cx: Float, cy: Float, radius: Float) {
        canvas.drawCircle(cx, cy, radius * 0.7f, paint)
        canvas.drawCircle(cx - radius * 0.6f, cy + radius * 0.2f, radius * 0.5f, paint)
        canvas.drawCircle(cx + radius * 0.6f, cy + radius * 0.2f, radius * 0.5f, paint)
        canvas.drawRoundRect(cx - radius * 0.8f, cy, cx + radius * 0.8f, cy + radius * 0.5f, 6f, 6f, paint)
    }

    private fun drawMosqueSilhouette(canvas: Canvas, cx: Float, base: Float, scale: Float, color: Int) {
        paint.color = color
        paint.alpha = 255

        val domeR = 26f * scale
        val domePath = Path().apply {
            val rect = RectF(cx - domeR, base - domeR * 1.6f, cx + domeR, base + domeR * 0.4f)
            arcTo(rect, 180f, 180f, true)
            lineTo(cx + domeR, base)
            lineTo(cx - domeR, base)
            close()
        }
        canvas.drawPath(domePath, paint)

        // Main hall base
        val hallW = 76f * scale
        val hallH = 20f * scale
        canvas.drawRect(cx - hallW / 2, base - hallH, cx + hallW / 2, base, paint)

        // Left Minaret
        val minW = 6f * scale
        val minH = 55f * scale
        val leftMinX = cx - hallW * 0.45f
        canvas.drawRect(leftMinX, base - minH, leftMinX + minW, base, paint)
        val leftCap = Path().apply {
            moveTo(leftMinX - 2f * scale, base - minH)
            lineTo(leftMinX + minW / 2, base - minH - 12f * scale)
            lineTo(leftMinX + minW + 2f * scale, base - minH)
            close()
        }
        canvas.drawPath(leftCap, paint)

        // Right Minaret
        val rightMinX = cx + hallW * 0.45f - minW
        canvas.drawRect(rightMinX, base - minH, rightMinX + minW, base, paint)
        val rightCap = Path().apply {
            moveTo(rightMinX - 2f * scale, base - minH)
            lineTo(rightMinX + minW / 2, base - minH - 12f * scale)
            lineTo(rightMinX + minW + 2f * scale, base - minH)
            close()
        }
        canvas.drawPath(rightCap, paint)
    }
}
