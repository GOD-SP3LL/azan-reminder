package com.azan.reminder.ui.views

import android.content.Context
import android.graphics.*
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.util.AttributeSet
import android.view.View
import androidx.core.graphics.PathParser
import kotlin.math.sin

/**
 * Storyboard-faithful Brand Splash Animation View
 * Implements the exact specifications from Splash animation-html / Brand-Splash.dc.html:
 * - Full Dark Mode & Light Mode support with precise hex color tokens
 * - 0.0s - 0.9s: Arch draws from base up (M34 80V52Q34 36 54 27Q74 36 74 52V80Z)
 * - 0.6s - 1.2s: Crescent moon rises into the arch (translateY 8dp -> 0, scale 0.7 -> 1.0)
 * - 1.1s - 1.7s: 5 prayer color dots pop in sequentially with overshoot bounce
 * - 1.4s - 2.0s: Arabic calligraphy ("أَذَان") & "AZAN" wordmark fade and float up
 * - 2.5s - 3.4s: Prayer dots pulse wave
 * - 6 background twinkle stars with exact timing offsets
 * - Radial glow behind emblem
 * - 350ms seamless crossfade into the Times screen
 */
class SplashOverlayView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val density = resources.displayMetrics.density
    var isNightMode: Boolean = true
        private set

    // Base Paints
    private val bgPaint = Paint().apply { style = Paint.Style.FILL }
    private val starPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

    private val archPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private val crescentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val dotPaints = Array(5) { Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL } }

    private val arabicTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 46f * density
        typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }

    private val englishTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textSize = 12f * density
        letterSpacing = 0.4f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
    }

    // Geometry - 108x108 ViewBox from Brand-Splash.dc.html
    private val rawArchPath = Path().apply {
        moveTo(34f, 80f)
        lineTo(34f, 52f)
        quadTo(34f, 36f, 54f, 27f)
        quadTo(74f, 36f, 74f, 52f)
        lineTo(74f, 80f)
        close()
    }
    private val archPathMeasure = PathMeasure(rawArchPath, false)
    private val totalArchLength = archPathMeasure.length
    private val animatedArchSegment = Path()

    // Exact Crescent Moon SVG Path from Brand-Splash.dc.html
    private val crescentPath: Path by lazy {
        Path().apply {
            var parsed = false
            try {
                val p = PathParser.createPathFromPathData("M 56.87 43.43 A 9 9 0 1 0 56.87 58.57 A 7.6 7.6 0 1 1 56.87 43.43 Z")
                addPath(p)
                parsed = true
            } catch (_: Throwable) {
                parsed = false
            }

            if (!parsed) {
                reset()
                val outerOval = RectF(45f, 42f, 63f, 60f)
                val innerOval = RectF(44.2f, 43.4f, 59.4f, 58.6f)
                arcTo(outerOval, -57f, 114f, false)
                arcTo(innerOval, 57f, -114f, false)
                close()
            }
        }
    }

    // Star data from Storyboard (normalized coordinates from 390x844 layout)
    private data class StarDef(val normX: Float, val normY: Float, val radiusDp: Float, val delaySec: Float)
    private val stars = arrayOf(
        StarDef(60f / 390f, 120f / 844f, 1.0f, 0.0f),
        StarDef(310f / 390f, 170f / 844f, 1.5f, 1.0f),
        StarDef(120f / 390f, 260f / 844f, 1.0f, 2.0f),
        StarDef(330f / 390f, 330f / 844f, 1.0f, 0.6f),
        StarDef(48f / 390f, 460f / 844f, 1.5f, 1.6f),
        StarDef(280f / 390f, 90f / 844f, 1.0f, 2.4f)
    )

    // Five Prayer Color Dots specification
    private data class DotDef(val cx: Float, val darkHex: String, val lightHex: String, val startMs: Long)
    private val dotDefs = arrayOf(
        DotDef(41.0f, "#E8A0BF", "#B83A72", 1100L), // Fajr (dawn rose)
        DotDef(47.5f, "#8FD0FF", "#1569B0", 1200L), // Sunrise/Dhuhr (sky blue)
        DotDef(54.0f, "#F2B15A", "#9A5B00", 1300L), // Asr (golden amber)
        DotDef(60.5f, "#FF7A59", "#C23B1F", 1400L), // Maghrib (sunset coral)
        DotDef(67.0f, "#8E9CFF", "#4553C7", 1500L)  // Isha (twilight indigo)
    )

    // Animation state
    private var startTime = 0L
    private var isAnimating = false
    private var isDismissScheduled = false

    var onSplashFinished: (() -> Unit)? = null

    init {
        setLayerType(LAYER_TYPE_HARDWARE, null)
        applyThemeColors()
    }

    fun setThemeMode(isNight: Boolean) {
        this.isNightMode = isNight
        applyThemeColors()
        invalidate()
    }

    private fun applyThemeColors() {
        if (isNightMode) {
            // Dark Mode Tokens from Brand-Splash.dc.html
            bgPaint.color = Color.parseColor("#0A0A0B")
            starPaint.color = Color.WHITE
            archPaint.color = Color.parseColor("#8FD0FF")
            crescentPaint.color = Color.parseColor("#F2EAD8") // Warm ivory
            arabicTextPaint.color = Color.parseColor("#FFFFFF")
            englishTextPaint.color = Color.parseColor("#98989D")

            for (i in dotDefs.indices) {
                dotPaints[i].color = Color.parseColor(dotDefs[i].darkHex)
            }
        } else {
            // Light Mode Tokens from Brand-Splash.dc.html
            bgPaint.color = Color.parseColor("#F2F2F7")
            starPaint.color = Color.parseColor("#1C1C1E")
            archPaint.color = Color.parseColor("#1569B0")
            crescentPaint.color = Color.parseColor("#1C1C1E") // Rich charcoal
            arabicTextPaint.color = Color.parseColor("#1C1C1E")
            englishTextPaint.color = Color.parseColor("#6E6E73")

            for (i in dotDefs.indices) {
                dotPaints[i].color = Color.parseColor(dotDefs[i].lightHex)
            }
        }
    }

    fun startAnimation() {
        startTime = SystemClock.uptimeMillis()
        isAnimating = true
        isDismissScheduled = false
        alpha = 1f
        visibility = VISIBLE
        invalidate()
    }

    fun dismissSplash(onComplete: (() -> Unit)? = null) {
        if (isDismissScheduled) return
        isDismissScheduled = true

        // Storyboard Full Sequence: 2.8s total reveal so user sees arch (0.9s), crescent (1.2s), dots (1.7s), wordmark (2.0s) and wave pulse
        val minDisplayDuration = 2800L
        val elapsed = SystemClock.uptimeMillis() - startTime
        val remaining = (minDisplayDuration - elapsed).coerceAtLeast(0L)

        Handler(Looper.getMainLooper()).postDelayed({
            animate()
                .alpha(0f)
                .setDuration(350L) // Storyboard Exit: 0.35s fade into Times screen
                .withEndAction {
                    isAnimating = false
                    visibility = GONE
                    onComplete?.invoke()
                    onSplashFinished?.invoke()
                }
                .start()
        }, remaining)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        if (visibility != VISIBLE) return
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        val now = SystemClock.uptimeMillis()
        if (startTime == 0L) {
            startTime = now
        }
        val elapsed = (now - startTime).coerceAtLeast(0L)
        val timeSec = elapsed / 1000f

        // 1. Draw Full Screen Background
        canvas.drawRect(0f, 0f, w, h, bgPaint)

        // 2. Background Stars (Twinkle Animation: opacity 0.2 to 1.0 in dark, 0.08 to 0.4 in light)
        for (star in stars) {
            val sx = star.normX * w
            val sy = star.normY * h
            val wave = 0.5f + 0.5f * sin(((timeSec + star.delaySec) * 2f * Math.PI / 3.0)).toFloat()
            val alphaNorm = if (isNightMode) {
                0.2f + 0.8f * wave
            } else {
                0.08f + 0.32f * wave
            }
            starPaint.alpha = (alphaNorm * 255).toInt().coerceIn(0, 255)
            canvas.drawCircle(sx, sy, star.radiusDp * density, starPaint)
        }

        // Center calculation
        val cx = w / 2f
        val cy = h * 0.42f // Center of emblem

        // Scale emblem to match 156px on 390px layout (~40% of screen width)
        val emblemSize = (w.coerceAtMost(h) * 0.42f).coerceAtLeast(140f * density)
        val scale = emblemSize / 108f

        // 3. Radial Glow Behind Emblem (Pulsing 0.06 to 0.12 opacity)
        val glowRadius = 108f * scale
        val glowBaseAlpha = if (isNightMode) 0.09f else 0.07f
        val glowPulse = glowBaseAlpha + 0.03f * sin(timeSec * 2f).toFloat()
        val glowColor = if (isNightMode) Color.parseColor("#8FD0FF") else Color.parseColor("#1569B0")
        val glowR = Color.red(glowColor)
        val glowG = Color.green(glowColor)
        val glowB = Color.blue(glowColor)

        val centerGlow = Color.argb((glowPulse * 255).toInt().coerceIn(0, 255), glowR, glowG, glowB)
        val outerGlow = Color.argb(0, glowR, glowG, glowB)
        glowPaint.shader = RadialGradient(cx, cy, glowRadius, centerGlow, outerGlow, Shader.TileMode.CLAMP)
        canvas.drawCircle(cx, cy, glowRadius, glowPaint)

        // 4. Render Emblem in 108x108 Vector Coordinate Space
        canvas.save()
        canvas.translate(cx, cy)
        canvas.scale(scale, scale)
        canvas.translate(-54f, -54f) // Center the (0,0..108,108) box

        // A. Arch Draw (0.0s to 0.9s: stroke-dashoffset 100 to 0)
        archPaint.strokeWidth = 4.5f
        val archProgress = (elapsed / 900f).coerceIn(0f, 1f)
        val archEase = 1f - (1f - archProgress) * (1f - archProgress) * (1f - archProgress)
        animatedArchSegment.reset()
        if (totalArchLength > 0f && archEase > 0f) {
            archPathMeasure.getSegment(0f, totalArchLength * archEase, animatedArchSegment, true)
            canvas.drawPath(animatedArchSegment, archPaint)
        }

        // B. Crescent Moon (0.6s to 1.2s: rises from translateY 8, scale 0.7 to 1.0)
        if (elapsed > 600) {
            val crescentProgress = ((elapsed - 600) / 600f).coerceIn(0f, 1f)
            val crescentEase = 1f - (1f - crescentProgress) * (1f - crescentProgress)
            val crescentAlpha = crescentEase
            val crescentYOffset = (1f - crescentEase) * 8f
            val crescentScale = 0.7f + 0.3f * crescentEase

            crescentPaint.alpha = (crescentAlpha * 255).toInt().coerceIn(0, 255)
            canvas.save()
            // Crescent center pivot is around (54, 51)
            canvas.translate(54f, 51f + crescentYOffset)
            canvas.scale(crescentScale, crescentScale)
            canvas.translate(-54f, -51f)
            canvas.drawPath(crescentPath, crescentPaint)
            canvas.restore()
        }

        // C. Five Prayer Dots (1.1s to 1.7s pop-in, 2.5s to 3.4s wave pulse while loading at cy = 70)
        val dotY = 70f
        val dotRadius = 2.3f

        for (i in dotDefs.indices) {
            val def = dotDefs[i]
            if (elapsed > def.startMs) {
                // Initial pop-in (250ms): 0 -> 1.35 -> 1.0
                val popP = ((elapsed - def.startMs) / 250f).coerceIn(0f, 1f)
                val popScale = when {
                    popP < 0.65f -> (popP / 0.65f) * 1.35f
                    else -> 1.35f - ((popP - 0.65f) / 0.35f) * 0.35f
                }

                // Storyboard Loading Wave: 2.5s to 3.4s pulse wave (scale 1.0 -> 1.7 -> 1.0)
                val loopTimeMs = elapsed % 4400L
                val pulseStart = 2464L + (i * 176L)
                val pulseEnd = pulseStart + 264L
                val pulseScale = if (loopTimeMs in pulseStart..pulseEnd) {
                    val frac = (loopTimeMs - pulseStart) / 264f
                    1.0f + 0.70f * sin(frac * Math.PI).toFloat()
                } else {
                    1.0f
                }

                val finalScale = popScale * pulseScale
                val alpha = (popP * 255).toInt().coerceIn(0, 255)
                dotPaints[i].alpha = alpha
                canvas.drawCircle(def.cx, dotY, dotRadius * finalScale, dotPaints[i])
            }
        }

        canvas.restore() // End of 108x108 emblem space

        // 5. Arabic Wordmark ("\u0623\u064E\u0630\u064E\u0627\u0646") & "AZAN" Subtitle (1.4s to 2.0s: fade and float up)
        if (elapsed > 1400) {
            val wordP = ((elapsed - 1400) / 600f).coerceIn(0f, 1f)
            val wordEase = 1f - (1f - wordP) * (1f - wordP)
            val wordYOffset = (1f - wordEase) * 10f * density

            arabicTextPaint.alpha = (wordEase * 255).toInt().coerceIn(0, 255)
            englishTextPaint.alpha = (wordEase * 255).toInt().coerceIn(0, 255)

            // Layout wordmark cleanly below the emblem
            val wordmarkTop = cy + (54f * scale) + (26f * density) - wordYOffset
            canvas.drawText("\u0623\u064E\u0630\u064E\u0627\u0646", cx, wordmarkTop + (38f * density), arabicTextPaint)
            canvas.drawText("AZAN", cx, wordmarkTop + (58f * density), englishTextPaint)
        }

        // Loop continuous animation as long as it's animating and visible
        if (isAnimating && visibility == VISIBLE) {
            postInvalidateOnAnimation()
        }
    }
}
