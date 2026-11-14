package com.azan.reminder.ui.views

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.*
import android.util.AttributeSet
import android.view.View
import android.view.animation.LinearInterpolator
import kotlin.math.*
import kotlin.random.Random

/**
 * Custom View that renders an intricate golden cartography art map
 * styled after modern city street poster art (midnight navy background,
 * glowing gold arterial networks, roundabouts, coastline, and pulsing GPS beacon).
 */
class CityMapArtView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private var latitude: Double = 25.0743
    private var longitude: Double = 55.1885
    private var cityName: String = "DUBAI"

    // Paint objects
    private val bgPaint = Paint().apply {
        color = Color.parseColor("#070E1B")
        style = Paint.Style.FILL
    }

    private val waterPaint = Paint().apply {
        color = Color.parseColor("#040810")
        style = Paint.Style.FILL
    }

    private val majorRoadPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#E5A93B")
        style = Paint.Style.STROKE
        strokeWidth = 3.2f
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private val majorRoadGlowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#33E5A93B")
        style = Paint.Style.STROKE
        strokeWidth = 6.0f
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }

    private val secondaryRoadPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#B8852B")
        style = Paint.Style.STROKE
        strokeWidth = 1.6f
        strokeCap = Paint.Cap.ROUND
    }

    private val minorRoadPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#4572521C")
        style = Paint.Style.STROKE
        strokeWidth = 0.8f
    }

    private val beaconPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#007AFF")
        style = Paint.Style.FILL
    }

    private val beaconPulsePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.parseColor("#33007AFF")
        style = Paint.Style.FILL
    }

    private val scrimPaint = Paint()

    // Path caches
    private val majorPaths = mutableListOf<Path>()
    private val secondaryPaths = mutableListOf<Path>()
    private val minorPaths = mutableListOf<Path>()
    private val roundaboutOvals = mutableListOf<RectF>()
    private val waterPath = Path()

    // Pulse animation
    private var pulseFraction = 0f
    private var pulseAnimator: ValueAnimator? = null

    init {
        startPulseAnimation()
    }

    private fun startPulseAnimation() {
        pulseAnimator?.cancel()
        pulseAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 1800L
            repeatCount = ValueAnimator.INFINITE
            interpolator = LinearInterpolator()
            addUpdateListener {
                pulseFraction = it.animatedValue as Float
                postInvalidateOnAnimation()
            }
            start()
        }
    }

    fun setLocation(lat: Double, lng: Double, city: String) {
        this.latitude = lat
        this.longitude = lng
        this.cityName = city
        generateRoadNetwork(width, height)
        invalidate()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        if (w > 0 && h > 0) {
            generateRoadNetwork(w, h)

            // Bottom subtle vignette scrim so poster typography is clear
            scrimPaint.shader = LinearGradient(
                0f, h * 0.40f, 0f, h.toFloat(),
                intArrayOf(
                    Color.TRANSPARENT,
                    Color.parseColor("#40070E1A"),
                    Color.parseColor("#C0070E1A"),
                    Color.parseColor("#F5070E1A")
                ),
                floatArrayOf(0f, 0.40f, 0.78f, 1.0f),
                Shader.TileMode.CLAMP
            )
        }
    }

    private fun generateRoadNetwork(w: Int, h: Int) {
        if (w <= 0 || h <= 0) return

        majorPaths.clear()
        secondaryPaths.clear()
        minorPaths.clear()
        roundaboutOvals.clear()
        waterPath.reset()

        val isDubai = cityName.contains("DUBAI", ignoreCase = true) ||
                (abs(latitude - 25.0743) < 0.6 && abs(longitude - 55.1885) < 0.6)

        if (isDubai) {
            generateDubaiCartography(w, h)
        } else {
            generateProceduralCartography(w, h)
        }
    }

    /**
     * Authentic cartographic reproduction of Dubai's iconic coastline,
     * Palm Jumeirah, Sheikh Zayed Road (E11), Al Khail Road, and arterial street grid.
     */
    private fun generateDubaiCartography(w: Int, h: Int) {
        // 1. Coastline (Persian Gulf) running diagonally from top-right to lower-left
        waterPath.moveTo(0f, 0f)
        waterPath.lineTo(w * 0.75f, 0f)
        waterPath.cubicTo(
            w * 0.45f, h * 0.20f,
            w * 0.22f, h * 0.48f,
            0f, h * 0.82f
        )
        waterPath.close()

        // 2. Palm Jumeirah: Trunk, Fronds, and Crescent Breakwater projecting into the sea
        val palmRootX = w * 0.35f
        val palmRootY = h * 0.40f
        val palmTipX = w * 0.22f
        val palmTipY = h * 0.24f

        // Palm Trunk
        val trunk = Path().apply {
            moveTo(palmRootX, palmRootY)
            lineTo(palmTipX, palmTipY)
        }
        majorPaths.add(trunk)

        // Palm Fronds (Symmetrical arching branches)
        val frondPairs = 7
        for (i in 1..frondPairs) {
            val frac = i.toFloat() / (frondPairs + 1)
            val fx = palmRootX + (palmTipX - palmRootX) * frac
            val fy = palmRootY + (palmTipY - palmRootY) * frac
            val span = (w * 0.08f) * sin(frac * PI.toFloat())

            // Perpendicular unit vector (dx, dy)
            val dx = -(palmTipY - palmRootY) / sqrt((palmTipX - palmRootX).pow(2) + (palmTipY - palmRootY).pow(2))
            val dy = (palmTipX - palmRootX) / sqrt((palmTipX - palmRootX).pow(2) + (palmTipY - palmRootY).pow(2))

            val leftFrond = Path().apply {
                moveTo(fx, fy)
                quadTo(fx + dx * span * 0.6f - dy * 6f, fy + dy * span * 0.6f + dx * 6f, fx + dx * span, fy + dy * span)
            }
            val rightFrond = Path().apply {
                moveTo(fx, fy)
                quadTo(fx - dx * span * 0.6f - dy * 6f, fy - dy * span * 0.6f + dx * 6f, fx - dx * span, fy - dy * span)
            }
            secondaryPaths.add(leftFrond)
            secondaryPaths.add(rightFrond)
        }

        // Crescent Breakwater Outer Arch
        val crescentRadius = w * 0.12f
        val crescentCenterX = palmTipX
        val crescentCenterY = palmTipY
        val crescentOval = RectF(
            crescentCenterX - crescentRadius, crescentCenterY - crescentRadius,
            crescentCenterX + crescentRadius, crescentCenterY + crescentRadius
        )
        val crescent = Path().apply {
            addArc(crescentOval, 120f, 210f)
        }
        majorPaths.add(crescent)

        // 3. Sheikh Zayed Road (E11 Highway corridor running parallel to coastline)
        val szr = Path().apply {
            moveTo(w * 0.88f, -20f)
            cubicTo(
                w * 0.58f, h * 0.22f,
                w * 0.38f, h * 0.52f,
                w * 0.12f, h + 30f
            )
        }
        majorPaths.add(szr)

        // Parallel Service Road
        val szrService = Path().apply {
            moveTo(w * 0.92f, -20f)
            cubicTo(
                w * 0.61f, h * 0.23f,
                w * 0.40f, h * 0.53f,
                w * 0.15f, h + 30f
            )
        }
        secondaryPaths.add(szrService)

        // 4. Inland Arterials: Al Khail Road (E44) & Sheikh Mohammed Bin Zayed Road (E311)
        val alKhail = Path().apply {
            moveTo(w + 20f, h * 0.10f)
            cubicTo(
                w * 0.72f, h * 0.40f,
                w * 0.55f, h * 0.68f,
                w * 0.32f, h + 30f
            )
        }
        majorPaths.add(alKhail)

        val e311 = Path().apply {
            moveTo(w + 30f, h * 0.40f)
            cubicTo(
                w * 0.82f, h * 0.62f,
                w * 0.70f, h * 0.85f,
                w * 0.52f, h + 30f
            )
        }
        majorPaths.add(e311)

        // 5. Perpendicular Connecting Boulevards (Hessa St, Umm Suqeim St, Al Meydan)
        val boulevards = listOf(
            Path().apply {
                moveTo(w * 0.32f, h * 0.38f) // Near Palm root
                cubicTo(w * 0.50f, h * 0.44f, w * 0.72f, h * 0.52f, w + 20f, h * 0.58f)
            },
            Path().apply {
                moveTo(w * 0.45f, h * 0.24f)
                cubicTo(w * 0.62f, h * 0.32f, w * 0.80f, h * 0.38f, w + 20f, h * 0.42f)
            },
            Path().apply {
                moveTo(w * 0.18f, h * 0.65f)
                cubicTo(w * 0.35f, h * 0.72f, w * 0.55f, h * 0.78f, w * 0.75f, h + 20f)
            }
        )
        secondaryPaths.addAll(boulevards)

        // 6. Roundabouts & Interchange Rings (Trade Centre, Downtown, Marina)
        val hubs = listOf(
            PointF(w * 0.56f, h * 0.28f), // Downtown Burj Khalifa interchange
            PointF(w * 0.38f, h * 0.48f), // Al Barsha / Mall interchange
            PointF(w * 0.68f, h * 0.46f), // Meydan ring
            PointF(w * 0.26f, h * 0.66f), // Marina / JLT interchange
            PointF(w * 0.55f, h * 0.70f)  // Studio City ring
        )
        for (hub in hubs) {
            val r = w * 0.038f
            roundaboutOvals.add(RectF(hub.x - r, hub.y - r, hub.x + r, hub.y + r))
            // Concentric secondary ring
            val rInner = w * 0.020f
            roundaboutOvals.add(RectF(hub.x - rInner, hub.y - rInner, hub.x + rInner, hub.y + rInner))
        }

        // 7. Dense Residential Street Grid (Jumeirah, Satwa, Al Barsha)
        val gridStep = (w / 16f).coerceAtLeast(16f)
        var x = w * 0.15f
        while (x <= w + 40f) {
            val p = Path().apply {
                moveTo(x, 0f)
                lineTo(x - w * 0.22f, h.toFloat())
            }
            minorPaths.add(p)
            x += gridStep
        }

        var y = 0f
        while (y <= h + 30f) {
            val p = Path().apply {
                moveTo(0f, y)
                lineTo(w.toFloat(), y + h * 0.25f)
            }
            minorPaths.add(p)
            y += gridStep
        }
    }

    /**
     * Procedural cartographic generation for any world city based on coordinates.
     */
    private fun generateProceduralCartography(w: Int, h: Int) {
        val seed = ((latitude * 10000).toLong() xor (longitude * 10000).toLong())
        val rng = Random(seed)

        val cx = w * 0.5f
        val cy = h * 0.42f

        // Water Body / River / Coastline
        waterPath.moveTo(0f, 0f)
        val coastEndX = w * (0.22f + rng.nextFloat() * 0.25f)
        val coastEndY = h * (0.65f + rng.nextFloat() * 0.2f)
        waterPath.quadTo(w * 0.15f, h * 0.25f, coastEndX, coastEndY)
        waterPath.lineTo(0f, coastEndY)
        waterPath.close()

        // River / Coastal Highway
        val riverHwy = Path().apply {
            moveTo(0f, h * 0.1f)
            cubicTo(w * 0.18f, h * 0.28f, coastEndX * 0.85f, coastEndY * 0.7f, w * 0.4f, h.toFloat())
        }
        majorPaths.add(riverHwy)

        // Diagonal Expressways
        val exp1 = Path().apply {
            moveTo(-20f, h * 0.75f)
            cubicTo(w * 0.3f, h * 0.55f, w * 0.65f, h * 0.35f, w + 20f, h * 0.05f)
        }
        majorPaths.add(exp1)

        val exp2 = Path().apply {
            moveTo(w * 0.1f, -20f)
            cubicTo(w * 0.45f, h * 0.3f, w * 0.55f, h * 0.65f, w * 0.85f, h + 20f)
        }
        majorPaths.add(exp2)

        // Radial Ring Roads
        val ringCount = 4
        for (r in 1..ringCount) {
            val radius = w * (0.10f + r * 0.09f)
            val ringPath = Path().apply {
                addCircle(cx, cy, radius, Path.Direction.CW)
            }
            if (r % 2 == 0) majorPaths.add(ringPath) else secondaryPaths.add(ringPath)
        }

        // Radial Avenues
        val radialSpokes = 8
        for (i in 0 until radialSpokes) {
            val angle = (i * (2 * PI / radialSpokes)).toFloat()
            val spoke = Path().apply {
                moveTo(cx + cos(angle) * (w * 0.06f), cy + sin(angle) * (w * 0.06f))
                lineTo(cx + cos(angle) * (w * 0.65f), cy + sin(angle) * (w * 0.65f))
            }
            secondaryPaths.add(spoke)
        }

        // Roundabout hubs
        val hubs = listOf(
            PointF(cx, cy),
            PointF(w * 0.32f, h * 0.52f),
            PointF(w * 0.68f, h * 0.32f),
            PointF(w * 0.52f, h * 0.68f)
        )
        for (hub in hubs) {
            val r = w * 0.032f
            roundaboutOvals.add(RectF(hub.x - r, hub.y - r, hub.x + r, hub.y + r))
        }

        // Fine grid network
        val gridStep = (w / 14f).coerceAtLeast(18f)
        var x = 0f
        while (x <= w) {
            val p = Path().apply {
                val wave = sin((x / w) * PI.toFloat() * 3f) * 12f
                moveTo(x, 0f)
                lineTo(x + wave, h.toFloat())
            }
            minorPaths.add(p)
            x += gridStep
        }

        var y = 0f
        while (y <= h) {
            val p = Path().apply {
                val wave = cos((y / h) * PI.toFloat() * 2f) * 10f
                moveTo(0f, y)
                lineTo(w.toFloat(), y + wave)
            }
            minorPaths.add(p)
            y += gridStep
        }

        // Additional connecting street fragments
        for (i in 0..16) {
            val startX = rng.nextFloat() * w
            val startY = rng.nextFloat() * h
            val len = w * (0.08f + rng.nextFloat() * 0.14f)
            val ang = rng.nextFloat() * (2 * PI.toFloat())
            val fragment = Path().apply {
                moveTo(startX, startY)
                lineTo(startX + cos(ang) * len, startY + sin(ang) * len)
            }
            secondaryPaths.add(fragment)
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        // 1. Midnight Dark Base
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

        // 2. Water / Coastline Fill
        if (!waterPath.isEmpty) {
            canvas.drawPath(waterPath, waterPaint)
        }

        // 3. Dense Minor Street Grid
        for (p in minorPaths) {
            canvas.drawPath(p, minorRoadPaint)
        }

        // 4. Secondary Boulevards & Spoke Roads
        for (p in secondaryPaths) {
            canvas.drawPath(p, secondaryRoadPaint)
        }

        // 5. Major Arterial Highways with Soft Golden Glow
        for (p in majorPaths) {
            canvas.drawPath(p, majorRoadGlowPaint)
            canvas.drawPath(p, majorRoadPaint)
        }

        // 6. Roundabout Rings
        for (oval in roundaboutOvals) {
            canvas.drawOval(oval, majorRoadPaint)
        }

        // 7. GPS Location Beacon Pulse Pin
        val beaconX = width * 0.5f
        val beaconY = height * 0.38f

        // Expanding pulse rings
        val maxPulseRadius = 28f * resources.displayMetrics.density
        val currentPulse = maxPulseRadius * pulseFraction
        beaconPulsePaint.alpha = ((1f - pulseFraction) * 160).toInt().coerceIn(0, 255)
        canvas.drawCircle(beaconX, beaconY, currentPulse, beaconPulsePaint)

        // Center blue beacon pin
        canvas.drawCircle(beaconX, beaconY, 5.5f * resources.displayMetrics.density, beaconPaint)

        // White core dot
        val whiteCorePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        canvas.drawCircle(beaconX, beaconY, 2.2f * resources.displayMetrics.density, whiteCorePaint)

        // 8. Bottom Vignette Scrim so Poster Typography is 100% Crisp
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), scrimPaint)
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        pulseAnimator?.cancel()
    }
}
