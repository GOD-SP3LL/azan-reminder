package com.azan.reminder.ui.views

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.content.Context
import android.content.res.Configuration
import android.graphics.*
import android.util.AttributeSet
import android.view.Choreographer
import android.view.View
import android.view.animation.PathInterpolator
import com.azan.reminder.ui.animations.IosHaptics
import kotlin.math.*

/**
 * Minimalist, ultra-fluid AMOLED Qibla Compass View.
 * Matches exact high-precision design with 2 INDEPENDENT CIRCLES:
 * 1. Outer Circle: Free-floating dark dial with full 360° graduation ticks (major, intermediate, minor),
 *    fixed top lubber cursor (▼), and independent rotational physics.
 * 2. Inner Circle: Recessed concentric disc with separating ring, inner cardinal markers (N, E, S, W),
 *    sky-blue perimeter arc, tapered pointer needle, hollow center pivot, and circular Kaaba medallion badge.
 * Powered by a 60fps/120fps Choreographer physics engine for silky-smooth, fluid motion.
 */
class QiblaCompassView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    private val density = resources.displayMetrics.density

    // Compass target & live interpolated states
    private var targetAzimuth: Float = 0f
    private var currentOuterAzimuth: Float = 0f

    private var targetQiblaBearing: Float = 58f
    private var currentNeedleAngle: Float = 58f

    private var pitchAngle: Float = 0f
    private var rollAngle: Float = 0f
    private var isAligned: Boolean = false

    // Entry / Calibration spin animation offset (circling into facing direction)
    private var introSpinOffset: Float = 0f
    private var introAnimator: ValueAnimator? = null

    /**
     * Optional callback invoked when the user taps the compass to trigger manual recalibration.
     */
    var onCalibrationRequested: (() -> Unit)? = null

    init {
        setOnClickListener {
            playCalibrationSpinAnimation()
            onCalibrationRequested?.invoke()
        }
    }

    /**
     * Plays a fluid, damped circling animation (720° spin down to 0°) that smoothly
     * transitions into the live heading/Qibla direction.
     */
    fun playCalibrationSpinAnimation(onComplete: (() -> Unit)? = null) {
        if (introAnimator?.isRunning == true) return
        introAnimator?.cancel()
        // 2 full revolutions (720°) with authentic fluid deceleration
        introAnimator = ValueAnimator.ofFloat(720f, 0f).apply {
            duration = 1600L
            interpolator = PathInterpolator(0.16f, 1f, 0.3f, 1f) // Ultra-fluid deceleration curve
            addUpdateListener { anim ->
                introSpinOffset = anim.animatedValue as Float
                invalidate()
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    introSpinOffset = 0f
                    onComplete?.invoke()
                }
            })
            start()
        }
    }

    // 60fps/120fps Choreographer physics animation
    private var isPhysicsRunning = false
    private val frameCallback = object : Choreographer.FrameCallback {
        override fun doFrame(frameTimeNanos: Long) {
            if (!isAttachedToWindow) {
                isPhysicsRunning = false
                return
            }

            // Defensive recovery against corrupt or NaN state
            if (currentOuterAzimuth.isNaN() || currentOuterAzimuth.isInfinite()) {
                currentOuterAzimuth = if (targetAzimuth.isNaN() || targetAzimuth.isInfinite()) 0f else targetAzimuth
            }
            if (currentNeedleAngle.isNaN() || currentNeedleAngle.isInfinite()) {
                currentNeedleAngle = if (targetAzimuth.isNaN() || targetAzimuth.isInfinite()) 0f else (targetQiblaBearing - targetAzimuth + 360f) % 360f
            }
            if (targetAzimuth.isNaN() || targetAzimuth.isInfinite()) {
                targetAzimuth = 0f
            }
            if (targetQiblaBearing.isNaN() || targetQiblaBearing.isInfinite()) {
                targetQiblaBearing = 0f
            }

            // 1. Interpolate Outer Circle (Azimuth Heading)
            var deltaOuter = targetAzimuth - currentOuterAzimuth
            while (deltaOuter < -180f) deltaOuter += 360f
            while (deltaOuter > 180f) deltaOuter -= 360f

            // 2. Interpolate Inner Circle / Needle (Qibla Direction)
            val targetNeedle = (targetQiblaBearing - targetAzimuth + 360f) % 360f
            var deltaInner = targetNeedle - currentNeedleAngle
            while (deltaInner < -180f) deltaInner += 360f
            while (deltaInner > 180f) deltaInner -= 360f

            // Smooth spring damping (independent fluidity)
            val outerMoving = abs(deltaOuter) > 0.05f
            val innerMoving = abs(deltaInner) > 0.05f

            if (outerMoving) {
                currentOuterAzimuth = (currentOuterAzimuth + deltaOuter * 0.18f + 360f) % 360f
            } else {
                currentOuterAzimuth = targetAzimuth
            }

            if (innerMoving) {
                currentNeedleAngle = (currentNeedleAngle + deltaInner * 0.22f + 360f) % 360f
            } else {
                currentNeedleAngle = targetNeedle
            }

            checkAlignment()
            invalidate()

            if (outerMoving || innerMoving) {
                Choreographer.getInstance().postFrameCallback(this)
            } else {
                isPhysicsRunning = false
            }
        }
    }

    // Paint caches
    private val dialOuterBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val dialInnerBgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val ringDividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }

    private val lubberPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val tickMajorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }

    private val tickMediumPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }

    private val tickMinorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }

    private val cardinalPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        textAlign = Paint.Align.CENTER
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    private val blueArcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }

    private val goldArcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        color = Color.parseColor("#F5C042")
    }

    private val ripplePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        color = Color.parseColor("#F5C042")
    }

    private val needlePath = Path()
    private val needlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val needleTailPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }

    private val pivotRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }

    private val pivotCenterPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }

    private val kaabaBodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#15161A")
    }

    private val kaabaBorderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }

    private val kaabaGoldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        color = Color.parseColor("#F5C042")
    }

    // Geometry caches
    private val lubberPath = Path()
    private val innerArcRect = RectF()
    private val kaabaRect = RectF()

    // Alignment state & animations
    private var alignFillProgress: Float = 0f
    private var alignFillAnimator: ValueAnimator? = null
    private var rippleProgress: Float = 0f
    private var rippleAnimator: ValueAnimator? = null
    private var lastNeedleAngle: Float = 0f
    private var lastHeartbeatTime: Long = 0L
    private var approachFromRight: Boolean = false

    fun setHeading(azimuth: Float, pitch: Float = 0f, roll: Float = 0f) {
        if (azimuth.isNaN() || azimuth.isInfinite()) return
        targetAzimuth = (azimuth + 360f) % 360f
        pitchAngle = if (pitch.isNaN() || pitch.isInfinite()) 0f else pitch
        rollAngle = if (roll.isNaN() || roll.isInfinite()) 0f else roll
        startPhysicsIfNeeded()
    }

    fun setQiblaBearing(bearing: Float) {
        if (bearing.isNaN() || bearing.isInfinite()) return
        targetQiblaBearing = (bearing + 360f) % 360f
        startPhysicsIfNeeded()
    }

    /**
     * Instantly resets the compass interpolation state to the latest target heading
     * and bearing, eliminating any interpolation lag or stale heading freeze.
     */
    fun resetCompassPhysics() {
        if (!targetAzimuth.isNaN() && !targetAzimuth.isInfinite()) {
            currentOuterAzimuth = targetAzimuth
        }
        if (!targetQiblaBearing.isNaN() && !targetQiblaBearing.isInfinite() && !targetAzimuth.isNaN()) {
            currentNeedleAngle = (targetQiblaBearing - targetAzimuth + 360f) % 360f
        }
        startPhysicsIfNeeded()
        invalidate()
    }

    private fun startPhysicsIfNeeded() {
        if (!isPhysicsRunning) {
            isPhysicsRunning = true
            Choreographer.getInstance().postFrameCallback(frameCallback)
        }
    }

    private fun checkAlignment() {
        var signedAngle = currentNeedleAngle
        if (signedAngle > 180f) signedAngle -= 360f

        val diff = abs(signedAngle)
        val alignedNow = diff <= 4.0f

        // Track approach direction while outside alignment
        // If needle is to the right (> 0°), user is rotating left -> approach from right
        // If needle is to the left (< 0°), user is rotating right -> approach from left
        if (!isAligned && diff > 1.2f) {
            approachFromRight = signedAngle > 0f
        }

        // Detect if needle passed directly over the Qibla (zero crossing) while rotating
        var prevSigned = lastNeedleAngle
        if (prevSigned > 180f) prevSigned -= 360f

        val crossedZero = (prevSigned * signedAngle < 0f) && (abs(signedAngle - prevSigned) < 30f)
        lastNeedleAngle = currentNeedleAngle

        val now = System.currentTimeMillis()
        val justEntered = alignedNow && !isAligned
        // Heartbeat trigger: on enter, on zero crossing, or recurring heartbeat every 1400ms while aligned
        val heartbeatInterval = 1400L
        val shouldTriggerHeartbeat = (justEntered || crossedZero || (alignedNow && (now - lastHeartbeatTime > heartbeatInterval)))
            && (introSpinOffset < 5f)

        if (shouldTriggerHeartbeat && (now - lastHeartbeatTime > 650L)) {
            lastHeartbeatTime = now
            triggerHeartbeatRipple()
        }

        if (alignedNow != isAligned) {
            isAligned = alignedNow
            onAlignmentChanged(alignedNow)
        }
    }

    private fun triggerHeartbeatRipple() {
        // 1. Tactile Heartbeat Haptic (physical Lub-Dub dual pulse)
        IosHaptics.heartbeatFeedback(context)

        // 2. Synchronized Visual Ripple Waves (bursts in exact lockstep)
        rippleAnimator?.cancel()
        rippleAnimator = ValueAnimator.ofFloat(0f, 1.0f).apply {
            duration = 1100L
            interpolator = PathInterpolator(0.12f, 0.7f, 0.1f, 1f)
            addUpdateListener { anim ->
                rippleProgress = anim.animatedValue as Float
                invalidate()
            }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    rippleProgress = 0f
                    invalidate()
                }
            })
            start()
        }
    }

    private fun onAlignmentChanged(aligned: Boolean) {
        if (aligned) {
            // Animate gold line filling around the inner circle perimeter (0 -> 1 over 550ms)
            alignFillAnimator?.cancel()
            alignFillAnimator = ValueAnimator.ofFloat(alignFillProgress, 1.0f).apply {
                duration = 550L
                interpolator = PathInterpolator(0.16f, 1f, 0.3f, 1f)
                addUpdateListener { anim ->
                    alignFillProgress = anim.animatedValue as Float
                    invalidate()
                }
                start()
            }
        } else {
            // Smoothly collapse gold line when leaving Qibla position
            alignFillAnimator?.cancel()
            alignFillAnimator = ValueAnimator.ofFloat(alignFillProgress, 0f).apply {
                duration = 300L
                interpolator = PathInterpolator(0.4f, 0f, 0.2f, 1f)
                addUpdateListener { anim ->
                    alignFillProgress = anim.animatedValue as Float
                    invalidate()
                }
                start()
            }
            // Note: We deliberately do NOT cancel rippleAnimator so that if the user rotates
            // over/past the Qibla direction, the outward ripple wave completes gracefully!
        }
    }

    fun isFacingKaaba(): Boolean = isAligned
    fun getHeading(): Float = currentOuterAzimuth
    fun getNeedleRotation(): Float = currentNeedleAngle

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return

        val cx = w / 2f
        val cy = h / 2f
        val dialRadius = min(w, h) / 2f - (14f * density)
        if (dialRadius <= 20f) return

        val innerRadius = dialRadius * 0.76f
        val isNight = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) == Configuration.UI_MODE_NIGHT_YES

        // ==========================================
        // CIRCLE 1: OUTER DIAL CIRCLE
        // ==========================================
        // Outer Disc Background
        dialOuterBgPaint.color = if (isNight) Color.parseColor("#15171C") else Color.parseColor("#F7F8FA")
        canvas.drawCircle(cx, cy, dialRadius, dialOuterBgPaint)

        // Outer Border
        ringDividerPaint.color = if (isNight) Color.parseColor("#282B33") else Color.parseColor("#E0E2E8")
        ringDividerPaint.strokeWidth = 1.2f * density
        canvas.drawCircle(cx, cy, dialRadius, ringDividerPaint)

        // Draw Fixed Top Lubber Line Cursor (▼ at 12 o'clock)
        drawTopLubberCursor(canvas, cx, cy, dialRadius, isNight)

        // Draw Rotating Outer Dial Ring (Graduation Ticks only, rotated by -currentOuterAzimuth)
        drawOuterTickRing(canvas, cx, cy, dialRadius, innerRadius, isNight)

        // ==========================================
        // CIRCLE 2: INNER DIAL CIRCLE (Independent)
        // ==========================================
        // Inner Concentric Disc (Recessed surface: obsidian dark at night, pure white in daylight)
        dialInnerBgPaint.color = if (isNight) Color.parseColor("#0E1014") else Color.parseColor("#FFFFFF")
        canvas.drawCircle(cx, cy, innerRadius, dialInnerBgPaint)

        // Inner Circle Separating Ring Border
        ringDividerPaint.strokeWidth = 1.4f * density
        canvas.drawCircle(cx, cy, innerRadius, ringDividerPaint)

        // Draw Inner Cardinals & Sky-Blue Arc
        drawInnerDialCardinalsAndArc(canvas, cx, cy, innerRadius, isNight)

        // Draw Independent Rotating Qibla Needle & Circular Kaaba Medallion Badge
        drawQiblaNeedleAndKaabaBadge(canvas, cx, cy, innerRadius, isNight)
    }

    private fun drawTopLubberCursor(canvas: Canvas, cx: Float, cy: Float, radius: Float, isNight: Boolean) {
        val lubberTipY = cy - radius - (2f * density)
        val lubberBaseY = lubberTipY - (9f * density)
        val halfW = 5.5f * density

        lubberPath.reset()
        lubberPath.moveTo(cx, lubberTipY)
        lubberPath.lineTo(cx - halfW, lubberBaseY)
        lubberPath.lineTo(cx + halfW, lubberBaseY)
        lubberPath.close()

        // Soft titanium off-white for comfortable contrast instead of blinding pure white
        lubberPaint.color = if (isNight) Color.parseColor("#E2E6EE") else Color.parseColor("#1C1C1E")
        canvas.drawPath(lubberPath, lubberPaint)
    }

    /**
     * Circle 1: Outer graduation ring with major, intermediate, and minor ticks.
     * Rotates smoothly to track magnetic North.
     */
    private fun drawOuterTickRing(canvas: Canvas, cx: Float, cy: Float, outerR: Float, innerR: Float, isNight: Boolean) {
        canvas.save()
        // Rotate outer ring by negative azimuth so 0° tracks Magnetic North + circling intro spin
        canvas.rotate(-currentOuterAzimuth + introSpinOffset, cx, cy)

        val majorColor = if (isNight) Color.parseColor("#D4D8E2") else Color.parseColor("#1C1C1E")
        val mediumColor = if (isNight) Color.parseColor("#8E93A4") else Color.parseColor("#3A3A3C")
        val minorColor = if (isNight) Color.parseColor("#484C5A") else Color.parseColor("#C7C7CC")

        tickMajorPaint.color = majorColor
        tickMajorPaint.strokeWidth = 2.0f * density

        tickMediumPaint.color = mediumColor
        tickMediumPaint.strokeWidth = 1.4f * density

        tickMinorPaint.color = minorColor
        tickMinorPaint.strokeWidth = 0.9f * density

        for (deg in 0 until 360 step 3) {
            val rad = Math.toRadians(deg.toDouble())
            val sinA = sin(rad).toFloat()
            val cosA = cos(rad).toFloat()

            when {
                // Major Cardinals at 0, 90, 180, 270
                deg % 90 == 0 -> {
                    val tickLen = 9.5f * density
                    val startR = outerR - tickLen
                    canvas.drawLine(
                        cx + sinA * startR, cy - cosA * startR,
                        cx + sinA * outerR, cy - cosA * outerR,
                        tickMajorPaint
                    )
                }
                // Intermediate ticks at every 30°
                deg % 30 == 0 -> {
                    val tickLen = 6.5f * density
                    val startR = outerR - tickLen
                    canvas.drawLine(
                        cx + sinA * startR, cy - cosA * startR,
                        cx + sinA * outerR, cy - cosA * outerR,
                        tickMediumPaint
                    )
                }
                // Minor ticks
                else -> {
                    val tickLen = 4.0f * density
                    val startR = outerR - tickLen
                    canvas.drawLine(
                        cx + sinA * startR, cy - cosA * startR,
                        cx + sinA * outerR, cy - cosA * outerR,
                        tickMinorPaint
                    )
                }
            }
        }
        canvas.restore()
    }

    /**
     * Circle 2: Inner Cardinal directions (N, E, S, W) and curved perimeter degree arc.
     */
    private fun drawInnerDialCardinalsAndArc(canvas: Canvas, cx: Float, cy: Float, innerR: Float, isNight: Boolean) {
        // Soft titanium off-white for North and muted gray for other cardinals
        val cardinalWhite = if (isNight) Color.parseColor("#E2E6EE") else Color.parseColor("#1C1C1E")
        val cardinalMuted = if (isNight) Color.parseColor("#8E8E93") else Color.parseColor("#636366")

        // Draw Cardinal Letters (N at top, E, S, W)
        cardinalPaint.textSize = 15f * density
        cardinalPaint.color = cardinalWhite
        canvas.drawText("N", cx, cy - innerR + (22f * density), cardinalPaint)

        cardinalPaint.textSize = 13.5f * density
        cardinalPaint.color = cardinalMuted
        canvas.drawText("E", cx + innerR - (18f * density), cy + (4.5f * density), cardinalPaint)
        canvas.drawText("S", cx, cy + innerR - (14f * density), cardinalPaint)
        canvas.drawText("W", cx - innerR + (18f * density), cy + (4.5f * density), cardinalPaint)

        // Draw Sky-Blue Perimeter Arc along the edge of Inner Circle
        // Hidden when facing Qibla: "there wont be any blue line on the inner circle"
        val arcRadius = innerR - (1.5f * density)
        innerArcRect.set(cx - arcRadius, cy - arcRadius, cx + arcRadius, cy + arcRadius)

        val blueAlpha = ((1f - alignFillProgress) * 255).toInt().coerceIn(0, 255)
        if (blueAlpha > 0 && !isAligned) {
            blueArcPaint.color = if (isNight) Color.parseColor("#70B6F6") else Color.parseColor("#007AFF")
            blueArcPaint.alpha = blueAlpha
            blueArcPaint.strokeWidth = 2.8f * density

            val liveAngle = (currentNeedleAngle + introSpinOffset * 0.85f + 360f) % 360f
            var shortestSweep = liveAngle
            while (shortestSweep < -180f) shortestSweep += 360f
            while (shortestSweep > 180f) shortestSweep -= 360f

            if (abs(shortestSweep) > 0.5f) {
                canvas.drawArc(innerArcRect, -90f, shortestSweep, false, blueArcPaint)
            }
        }

        // Gold Perimeter Line running around the inner circle perimeter
        // Starts from the OPPOSITE side of approach and sweeps towards the approach side
        if (alignFillProgress > 0.001f) {
            val needleRot = currentNeedleAngle + introSpinOffset * 0.85f
            val markerAngle = needleRot - 90f
            val badgeRadius = 13f * density
            val markerHalfAngleDeg = Math.toDegrees(
                asin(((badgeRadius + 1.5f * density) / arcRadius).toDouble().coerceIn(-1.0, 1.0))
            ).toFloat()

            // If approaching from right: opposite side is LEFT (markerAngle - markerHalfAngleDeg)
            // and sweeps counter-clockwise (negative sweep).
            // If approaching from left: opposite side is RIGHT (markerAngle + markerHalfAngleDeg)
            // and sweeps clockwise (positive sweep).
            val startAngle = if (approachFromRight) {
                markerAngle - markerHalfAngleDeg
            } else {
                markerAngle + markerHalfAngleDeg
            }
            val maxSweep = 360f - (2f * markerHalfAngleDeg)
            val sweepSign = if (approachFromRight) -1f else 1f
            val currentSweep = maxSweep * alignFillProgress * sweepSign

            goldArcPaint.strokeWidth = 3.2f * density
            goldArcPaint.alpha = (alignFillProgress * 255).toInt().coerceIn(0, 255)
            canvas.drawArc(innerArcRect, startAngle, currentSweep, false, goldArcPaint)
        }

        // Heartbeat-Synchronized Ripple Waves (dual pulses in lockstep with physical vibration)
        if (rippleProgress > 0.001f && rippleProgress < 1.0f) {
            // Beat 1 ("Lub" pulse at t = 0ms): Initiates with physical beat 1
            val p1 = rippleProgress
            val wave1R = arcRadius + (p1 * 32f * density)
            val wave1Alpha = ((1f - p1) * 0.82f * 255).toInt().coerceIn(0, 255)
            ripplePaint.strokeWidth = (2.8f * (1f - p1 * 0.45f)) * density
            ripplePaint.color = Color.parseColor("#F5C042")
            ripplePaint.alpha = wave1Alpha
            canvas.drawCircle(cx, cy, wave1R, ripplePaint)

            // Beat 2 ("Dub" pulse at t = 88ms): Fires in exact lockstep with physical beat 2
            val beat2Delay = 0.080f // 88ms / 1100ms
            if (rippleProgress > beat2Delay) {
                val p2 = (rippleProgress - beat2Delay) / (1f - beat2Delay)
                val wave2R = arcRadius + (p2 * 36f * density)
                val wave2Alpha = ((1f - p2) * 1.0f * 255).toInt().coerceIn(0, 255)
                ripplePaint.strokeWidth = (3.4f * (1f - p2 * 0.45f)) * density
                ripplePaint.color = Color.parseColor("#F5C042")
                ripplePaint.alpha = wave2Alpha
                canvas.drawCircle(cx, cy, wave2R, ripplePaint)
            }

            // Harmonic trail wave (subtle diastolic echo at t = 180ms)
            val echoDelay = 0.165f // 180ms / 1100ms
            if (rippleProgress > echoDelay) {
                val p3 = (rippleProgress - echoDelay) / (1f - echoDelay)
                val wave3R = arcRadius + (p3 * 20f * density)
                val wave3Alpha = ((1f - p3) * 0.38f * 255).toInt().coerceIn(0, 255)
                ripplePaint.strokeWidth = (1.6f * (1f - p3 * 0.45f)) * density
                ripplePaint.alpha = wave3Alpha
                canvas.drawCircle(cx, cy, wave3R, ripplePaint)
            }
        }
    }

    /**
     * Circle 2 Pointer: Tapered needle and circular Kaaba medallion badge.
     * Rotates independently with smooth physics. Transitions to gold upon alignment.
     */
    private fun drawQiblaNeedleAndKaabaBadge(canvas: Canvas, cx: Float, cy: Float, innerR: Float, isNight: Boolean) {
        canvas.save()
        // Rotate needle independently with smooth calibration spin
        canvas.rotate(currentNeedleAngle + introSpinOffset * 0.85f, cx, cy)

        val normalAccent = if (isNight) Color.parseColor("#70B6F6") else Color.parseColor("#007AFF")
        val goldAccent = Color.parseColor("#F5C042")
        val accentColor = if (alignFillProgress > 0.001f) {
            blendColors(normalAccent, goldAccent, alignFillProgress)
        } else {
            normalAccent
        }
        val pivotBg = if (isNight) Color.parseColor("#0E1014") else Color.parseColor("#FFFFFF")

        // 1. Counterweight Tail (pointing downward at 180°)
        needleTailPaint.color = if (isNight) Color.parseColor("#3D404A") else Color.parseColor("#B0B3BC")
        needleTailPaint.strokeWidth = 2.4f * density
        canvas.drawLine(cx, cy + (5f * density), cx, cy + (18f * density), needleTailPaint)

        // 2. Tapered Needle Pointer Shaft (from center to Kaaba badge)
        val kaabaCenterY = cy - innerR + (14f * density)
        needlePath.reset()
        val halfBaseW = 2.2f * density
        needlePath.moveTo(cx - halfBaseW, cy)
        needlePath.lineTo(cx, kaabaCenterY + (12f * density))
        needlePath.lineTo(cx + halfBaseW, cy)
        needlePath.close()

        needlePaint.color = accentColor
        canvas.drawPath(needlePath, needlePaint)

        // 3. Center Pivot (Hollow Ring matching screenshot)
        val pivotRadius = 6.0f * density
        pivotCenterPaint.color = pivotBg
        canvas.drawCircle(cx, cy, pivotRadius, pivotCenterPaint)

        pivotRingPaint.color = accentColor
        pivotRingPaint.strokeWidth = 2.0f * density
        canvas.drawCircle(cx, cy, pivotRadius, pivotRingPaint)

        // 4. Circular Kaaba Medallion Badge (Matching uploaded screenshot!)
        drawCircularKaabaBadge(canvas, cx, kaabaCenterY, accentColor)

        canvas.restore()
    }

    /**
     * Renders the Circular Kaaba Medallion Badge:
     * - Distinct circular border in Sky Blue / Radiant Emerald
     * - Charcoal interior circle
     * - Centered Kaaba cube with golden Kiswah band
     */
    private fun drawCircularKaabaBadge(canvas: Canvas, kx: Float, ky: Float, accentColor: Int) {
        val badgeRadius = 13f * density

        // Charcoal interior disc
        kaabaBodyPaint.color = Color.parseColor("#15161A")
        canvas.drawCircle(kx, ky, badgeRadius, kaabaBodyPaint)

        // Sky-Blue / Emerald circular border
        kaabaBorderPaint.color = accentColor
        kaabaBorderPaint.strokeWidth = 1.6f * density
        canvas.drawCircle(kx, ky, badgeRadius, kaabaBorderPaint)

        // Miniature Kaaba Cube inside
        val cubeW = 11f * density
        val cubeH = 10f * density
        val halfW = cubeW / 2f
        val halfH = cubeH / 2f
        kaabaRect.set(kx - halfW, ky - halfH, kx + halfW, ky + halfH)

        // Dark Cube Body
        val cubePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#08090B")
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(kaabaRect, 1.8f * density, 1.8f * density, cubePaint)

        // Gold Kiswah Band
        val bandTop = ky - halfH + (2.0f * density)
        val bandBottom = bandTop + (2.2f * density)
        val bandRect = RectF(kx - halfW, bandTop, kx + halfW, bandBottom)
        canvas.drawRect(bandRect, kaabaGoldPaint)
    }

    private fun blendColors(from: Int, to: Int, ratio: Float): Int {
        val rClamp = ratio.coerceIn(0f, 1f)
        val inverse = 1f - rClamp
        val a = (Color.alpha(from) * inverse + Color.alpha(to) * rClamp).toInt()
        val r = (Color.red(from) * inverse + Color.red(to) * rClamp).toInt()
        val g = (Color.green(from) * inverse + Color.green(to) * rClamp).toInt()
        val b = (Color.blue(from) * inverse + Color.blue(to) * rClamp).toInt()
        return Color.argb(a, r, g, b)
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        startPhysicsIfNeeded()
        playCalibrationSpinAnimation()
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        Choreographer.getInstance().removeFrameCallback(frameCallback)
        introAnimator?.cancel()
        alignFillAnimator?.cancel()
        rippleAnimator?.cancel()
        isPhysicsRunning = false
    }
}
