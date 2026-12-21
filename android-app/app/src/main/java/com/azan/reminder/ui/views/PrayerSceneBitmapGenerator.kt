package com.azan.reminder.ui.views

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.util.LruCache
import com.azan.reminder.R
import java.util.Locale

/**
 * Resolves, caches, crops, and frames high-resolution prayer sanctuary scenes
 * shared between notification thumbnails and the home hero card.
 */
object PrayerSceneBitmapGenerator {

    private const val CORNER_RADIUS_DP = 14f
    private const val HERO_FOCAL_X = 0.54f

    private val sceneCache = object : LruCache<Int, Bitmap>(6) {}

    fun normalizePrayerKey(prayer: String?): String {
        return when (prayer?.lowercase(Locale.US)?.trim()) {
            "fajr" -> "fajr"
            "sunrise" -> "sunrise"
            "dhuhr" -> "dhuhr"
            "asr" -> "asr"
            "maghrib" -> "maghrib"
            "isha" -> "isha"
            else -> "dhuhr"
        }
    }

    fun resolveSceneDrawableRes(prayer: String?): Int {
        return when (normalizePrayerKey(prayer)) {
            "fajr" -> R.drawable.scene_fajr
            "sunrise" -> R.drawable.scene_sunrise
            "dhuhr" -> R.drawable.scene_dhuhr
            "asr" -> R.drawable.scene_asr
            "maghrib" -> R.drawable.scene_maghrib
            "isha" -> R.drawable.scene_isha
            else -> R.drawable.scene_dhuhr
        }
    }

    fun decodeSceneBitmap(context: Context, prayer: String?): Bitmap? {
        val resId = resolveSceneDrawableRes(prayer)
        synchronized(sceneCache) {
            sceneCache.get(resId)?.let { cached ->
                if (!cached.isRecycled) return cached
            }
        }
        val opts = BitmapFactory.Options().apply {
            inScaled = false
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = BitmapFactory.decodeResource(context.resources, resId, opts) ?: return null
        synchronized(sceneCache) {
            sceneCache.put(resId, decoded)
        }
        return decoded
    }

    /**
     * Populates [outMatrix] with a center-crop transform biased horizontally toward [focalX]
     * so both the sanctuary pavilion and celestial bodies sit balanced across portrait crops.
     */
    fun computeCenterCropMatrix(
        srcW: Float,
        srcH: Float,
        dstW: Float,
        dstH: Float,
        focalX: Float = HERO_FOCAL_X,
        outMatrix: Matrix = Matrix()
    ): Matrix {
        outMatrix.reset()
        if (srcW <= 0f || srcH <= 0f || dstW <= 0f || dstH <= 0f) return outMatrix

        val scale = maxOf(dstW / srcW, dstH / srcH)
        val scaledW = srcW * scale
        val scaledH = srcH * scale
        val dx = -((scaledW - dstW) * focalX.coerceIn(0f, 1f))
        val dy = -((scaledH - dstH) * 0.5f)

        outMatrix.setScale(scale, scale)
        outMatrix.postTranslate(dx, dy)
        return outMatrix
    }

    /**
     * Draws an optical sapphire-glass inner bezel and subtle corner vignette so scenes
     * integrate cleanly on both dark OLED and pure white light cards.
     */
    fun drawGlassRimOverlay(
        canvas: Canvas,
        bounds: RectF,
        cornerRadius: Float,
        density: Float,
        isNightMode: Boolean
    ) {
        val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG)

        // Subtle vertical edge contrast vignette
        val topBottomH = bounds.height() * 0.18f
        if (topBottomH > 1f) {
            rimPaint.style = Paint.Style.FILL
            rimPaint.shader = LinearGradient(
                0f, bounds.top, 0f, bounds.top + topBottomH,
                Color.argb(if (isNightMode) 28 else 14, 0, 0, 0),
                Color.TRANSPARENT,
                Shader.TileMode.CLAMP
            )
            canvas.drawRect(bounds.left, bounds.top, bounds.right, bounds.top + topBottomH, rimPaint)

            rimPaint.shader = LinearGradient(
                0f, bounds.bottom - topBottomH, 0f, bounds.bottom,
                Color.TRANSPARENT,
                Color.argb(if (isNightMode) 42 else 20, 0, 0, 0),
                Shader.TileMode.CLAMP
            )
            canvas.drawRect(bounds.left, bounds.bottom - topBottomH, bounds.right, bounds.bottom, rimPaint)
            rimPaint.shader = null
        }

        // Precision 1dp inner glass specular rim stroke
        val strokeW = 1f * density
        val inset = strokeW * 0.5f
        val rimRect = RectF(
            bounds.left + inset,
            bounds.top + inset,
            bounds.right - inset,
            bounds.bottom - inset
        )
        val innerRadius = (cornerRadius - inset).coerceAtLeast(1f)

        rimPaint.style = Paint.Style.STROKE
        rimPaint.strokeWidth = strokeW
        if (isNightMode) {
            rimPaint.shader = LinearGradient(
                rimRect.left, rimRect.top, rimRect.right, rimRect.bottom,
                intArrayOf(
                    Color.argb(54, 255, 255, 255),
                    Color.argb(20, 255, 255, 255),
                    Color.argb(14, 255, 255, 255)
                ),
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP
            )
        } else {
            rimPaint.shader = LinearGradient(
                rimRect.left, rimRect.top, rimRect.right, rimRect.bottom,
                intArrayOf(
                    Color.argb(36, 15, 23, 42),
                    Color.argb(24, 15, 23, 42),
                    Color.argb(38, 15, 23, 42)
                ),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(rimRect, innerRadius, innerRadius, rimPaint)
    }

    fun generateSceneBitmap(
        context: Context,
        prayer: String,
        widthDp: Int = 114,
        heightDp: Int = widthDp,
        isNightMode: Boolean? = null
    ): Bitmap {
        val density = context.resources.displayMetrics.density
        val wPx = (widthDp * density).toInt().coerceIn(100, 480)
        val hPx = (heightDp * density).toInt().coerceIn(80, 480)
        val bitmap = Bitmap.createBitmap(wPx, hPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val cornerRadius = CORNER_RADIUS_DP * density
        val bounds = RectF(0f, 0f, wPx.toFloat(), hPx.toFloat())
        val clipPath = Path().apply {
            addRoundRect(bounds, cornerRadius, cornerRadius, Path.Direction.CW)
        }
        canvas.save()
        canvas.clipPath(clipPath)

        val srcBitmap = decodeSceneBitmap(context, prayer)
        if (srcBitmap != null) {
            val matrix = computeCenterCropMatrix(
                srcBitmap.width.toFloat(),
                srcBitmap.height.toFloat(),
                wPx.toFloat(),
                hPx.toFloat(),
                HERO_FOCAL_X
            )
            val bmpPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG or Paint.DITHER_FLAG)
            canvas.drawBitmap(srcBitmap, matrix, bmpPaint)
        } else {
            val fallbackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, 0f, hPx.toFloat(),
                    Color.parseColor("#1D1B4B"),
                    Color.parseColor("#14091F"),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRect(bounds, fallbackPaint)
        }

        val nightMode = isNightMode ?: ((context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES)
        drawGlassRimOverlay(canvas, bounds, cornerRadius, density, nightMode)
        canvas.restore()

        return bitmap
    }
}
