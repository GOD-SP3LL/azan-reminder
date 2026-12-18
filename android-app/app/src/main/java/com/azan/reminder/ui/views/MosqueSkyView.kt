package com.azan.reminder.ui.views

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.os.SystemClock
import android.util.AttributeSet
import android.view.Choreographer
import android.view.View
import kotlin.math.sin

/**
 * Renders the hero prayer sanctuary photography card with focal-balanced cropping,
 * smooth prayer-period crossfades, subtle atmospheric light shimmer, and glass rim framing.
 */
class MosqueSkyView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    var currentPrayer: String = "dhuhr"
        set(value) {
            val normalized = PrayerSceneBitmapGenerator.normalizePrayerKey(value)
            if (normalized == normalizedPrayer && currentBitmap != null) return
            val oldBitmap = currentBitmap
            val nextBitmap = PrayerSceneBitmapGenerator.decodeSceneBitmap(context, normalized)
            if (oldBitmap != null && nextBitmap != null && oldBitmap !== nextBitmap) {
                previousBitmap = oldBitmap
                previousPrayer = normalizedPrayer
                transitionStartMs = SystemClock.uptimeMillis()
            }
            normalizedPrayer = normalized
            currentBitmap = nextBitmap
            field = value
            updateDrawMatrices()
            invalidate()
        }

    private val density = resources.displayMetrics.density
    private val cornerRadius = 14f * density
    private val clipPath = Path()
    private val bounds = RectF()

    private var normalizedPrayer: String = "dhuhr"
    private var previousPrayer: String? = null
    private var currentBitmap: Bitmap? = null
    private var previousBitmap: Bitmap? = null
    private var transitionStartMs: Long = 0L

    private val currentMatrix = Matrix()
    private val previousMatrix = Matrix()
    private val pointScratch = FloatArray(2)

    private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)
    private val atmospherePaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val starPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.FILL
    }
    private val shimmerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private data class GlowAnchor(
        val normX: Float,
        val normY: Float,
        val radiusFactor: Float,
        val colorArgb: Int,
        val speed: Float,
        val phase: Float = 0f
    )

    private data class StarAnchor(
        val normX: Float,
        val normY: Float,
        val radiusDp: Float,
        val speed: Float,
        val phase: Float
    )

    private data class AtmosphereProfile(
        val primaryGlow: GlowAnchor,
        val sanctuaryGlow: GlowAnchor? = null,
        val stars: List<StarAnchor> = emptyList(),
        val waterShimmerX: Float? = null,
        val waterShimmerColor: Int = Color.WHITE
    )

    private val profiles = mapOf(
        "fajr" to AtmosphereProfile(
            primaryGlow = GlowAnchor(0.768f, 0.205f, 0.22f, Color.argb(24, 215, 228, 255), 1.2f),
            sanctuaryGlow = GlowAnchor(0.340f, 0.545f, 0.16f, Color.argb(28, 255, 198, 118), 2.1f, 0.7f),
            stars = listOf(
                StarAnchor(0.17f, 0.08f, 1.0f, 2.0f, 0.3f),
                StarAnchor(0.32f, 0.14f, 0.9f, 2.5f, 1.7f),
                StarAnchor(0.58f, 0.10f, 1.1f, 1.8f, 3.2f)
            )
        ),
        "sunrise" to AtmosphereProfile(
            primaryGlow = GlowAnchor(0.715f, 0.548f, 0.32f, Color.argb(26, 255, 222, 168), 1.3f),
            waterShimmerX = 0.715f,
            waterShimmerColor = Color.argb(38, 255, 232, 185)
        ),
        "dhuhr" to AtmosphereProfile(
            primaryGlow = GlowAnchor(0.845f, 0.245f, 0.34f, Color.argb(22, 255, 255, 255), 1.1f),
            waterShimmerX = 0.855f,
            waterShimmerColor = Color.argb(32, 240, 250, 255)
        ),
        "asr" to AtmosphereProfile(
            primaryGlow = GlowAnchor(0.782f, 0.452f, 0.34f, Color.argb(24, 255, 218, 148), 1.2f),
            waterShimmerX = 0.782f,
            waterShimmerColor = Color.argb(34, 255, 222, 160)
        ),
        "maghrib" to AtmosphereProfile(
            primaryGlow = GlowAnchor(0.708f, 0.592f, 0.30f, Color.argb(26, 255, 184, 120), 1.4f),
            sanctuaryGlow = GlowAnchor(0.340f, 0.545f, 0.15f, Color.argb(26, 255, 188, 102), 2.3f, 1.1f),
            waterShimmerX = 0.708f,
            waterShimmerColor = Color.argb(34, 255, 206, 145)
        ),
        "isha" to AtmosphereProfile(
            primaryGlow = GlowAnchor(0.758f, 0.215f, 0.26f, Color.argb(24, 198, 216, 255), 1.15f),
            sanctuaryGlow = GlowAnchor(0.340f, 0.545f, 0.16f, Color.argb(30, 255, 190, 96), 2.2f, 0.5f),
            stars = listOf(
                StarAnchor(0.16f, 0.11f, 1.0f, 2.2f, 0.2f),
                StarAnchor(0.42f, 0.09f, 0.9f, 2.7f, 1.4f),
                StarAnchor(0.60f, 0.15f, 1.0f, 1.9f, 2.9f),
                StarAnchor(0.88f, 0.12f, 0.9f, 2.4f, 4.1f)
            ),
            waterShimmerX = 0.758f,
            waterShimmerColor = Color.argb(28, 215, 228, 255)
        )
    )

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

    init {
        currentBitmap = PrayerSceneBitmapGenerator.decodeSceneBitmap(context, normalizedPrayer)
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
        bounds.set(0f, 0f, w.toFloat(), h.toFloat())
        clipPath.reset()
        clipPath.addRoundRect(bounds, cornerRadius, cornerRadius, Path.Direction.CW)
        updateDrawMatrices()
    }

    private fun updateDrawMatrices() {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        currentBitmap?.let { bmp ->
            PrayerSceneBitmapGenerator.computeCenterCropMatrix(
                bmp.width.toFloat(), bmp.height.toFloat(), w, h, outMatrix = currentMatrix
            )
        }
        previousBitmap?.let { bmp ->
            PrayerSceneBitmapGenerator.computeCenterCropMatrix(
                bmp.width.toFloat(), bmp.height.toFloat(), w, h, outMatrix = previousMatrix
            )
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        canvas.save()
        canvas.clipPath(clipPath)

        val nowMs = SystemClock.uptimeMillis()
        val prev = previousBitmap
        val curr = currentBitmap
        val crossfadeProgress = if (prev != null && transitionStartMs > 0L) {
            ((nowMs - transitionStartMs) / TRANSITION_MS.toFloat()).coerceIn(0f, 1f)
        } else {
            1f
        }

        if (prev != null && crossfadeProgress < 1f) {
            bitmapPaint.alpha = 255
            canvas.drawBitmap(prev, previousMatrix, bitmapPaint)
            if (curr != null) {
                val eased = 1f - (1f - crossfadeProgress) * (1f - crossfadeProgress)
                bitmapPaint.alpha = (eased * 255f).toInt().coerceIn(0, 255)
                canvas.drawBitmap(curr, currentMatrix, bitmapPaint)
            }
        } else {
            previousBitmap = null
            previousPrayer = null
            if (curr != null) {
                bitmapPaint.alpha = 255
                canvas.drawBitmap(curr, currentMatrix, bitmapPaint)
            }
        }

        // Subtle atmospheric shimmer aligned to the current artwork's light anchors
        curr?.let { bmp ->
            drawAtmosphere(canvas, w, bmp.width.toFloat(), bmp.height.toFloat())
        }

        val isNightMode = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        PrayerSceneBitmapGenerator.drawGlassRimOverlay(canvas, bounds, cornerRadius, density, isNightMode)

        canvas.restore()
    }

    private fun drawAtmosphere(canvas: Canvas, viewWidth: Float, srcW: Float, srcH: Float) {
        val profile = profiles[normalizedPrayer] ?: return

        drawGlowAnchor(canvas, viewWidth, srcW, srcH, profile.primaryGlow)
        profile.sanctuaryGlow?.let { drawGlowAnchor(canvas, viewWidth, srcW, srcH, it) }

        for (star in profile.stars) {
            pointScratch[0] = star.normX * srcW
            pointScratch[1] = star.normY * srcH
            currentMatrix.mapPoints(pointScratch)
            val sx = pointScratch[0]
            val sy = pointScratch[1]
            if (sx in 4f..(bounds.right - 4f) && sy in 4f..(bounds.bottom * 0.55f)) {
                val wave = 0.5f + 0.5f * sin(animTime * star.speed + star.phase)
                starPaint.alpha = (35 + wave * 125).toInt().coerceIn(25, 160)
                canvas.drawCircle(sx, sy, star.radiusDp * density, starPaint)
            }
        }

        profile.waterShimmerX?.let { shimmerNormX ->
            val r = Color.red(profile.waterShimmerColor)
            val g = Color.green(profile.waterShimmerColor)
            val b = Color.blue(profile.waterShimmerColor)
            val baseAlpha = Color.alpha(profile.waterShimmerColor)
            for (i in 0 until 3) {
                pointScratch[0] = shimmerNormX * srcW
                pointScratch[1] = (0.71f + i * 0.055f) * srcH
                currentMatrix.mapPoints(pointScratch)
                val cx = pointScratch[0]
                val cy = pointScratch[1]
                val halfW = (11f - i * 2.5f) * density + sin(animTime * 1.9f + i * 1.3f) * (1.8f * density)
                val pulse = 0.5f + 0.5f * sin(animTime * 2.1f + i * 1.1f)
                shimmerPaint.shader = LinearGradient(
                    cx - halfW, cy, cx + halfW, cy,
                    intArrayOf(
                        Color.TRANSPARENT,
                        Color.argb((baseAlpha * pulse).toInt().coerceIn(0, 60), r, g, b),
                        Color.TRANSPARENT
                    ),
                    floatArrayOf(0f, 0.5f, 1f),
                    Shader.TileMode.CLAMP
                )
                canvas.drawRoundRect(
                    cx - halfW, cy - 0.8f * density,
                    cx + halfW, cy + 0.8f * density,
                    density, density,
                    shimmerPaint
                )
            }
            shimmerPaint.shader = null
        }
    }

    private fun drawGlowAnchor(
        canvas: Canvas,
        viewWidth: Float,
        srcW: Float,
        srcH: Float,
        glow: GlowAnchor
    ) {
        pointScratch[0] = glow.normX * srcW
        pointScratch[1] = glow.normY * srcH
        currentMatrix.mapPoints(pointScratch)
        val gx = pointScratch[0]
        val gy = pointScratch[1]

        val wave = 0.55f + 0.45f * sin(animTime * glow.speed + glow.phase)
        val radius = viewWidth * glow.radiusFactor * (0.94f + 0.08f * wave)
        val centerAlpha = (Color.alpha(glow.colorArgb) * wave).toInt().coerceIn(0, 64)
        val r = Color.red(glow.colorArgb)
        val g = Color.green(glow.colorArgb)
        val b = Color.blue(glow.colorArgb)

        atmospherePaint.shader = RadialGradient(
            gx, gy, radius,
            intArrayOf(Color.argb(centerAlpha, r, g, b), Color.TRANSPARENT),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP
        )
        canvas.drawCircle(gx, gy, radius, atmospherePaint)
        atmospherePaint.shader = null
    }

    private companion object {
        const val TRANSITION_MS = 360L
    }
}
