package com.azan.reminder.ui.views

import android.content.Context
import android.graphics.*

object PrayerSceneBitmapGenerator {

    fun generateSceneBitmap(context: Context, prayer: String, widthDp: Int = 114, heightDp: Int = 98): Bitmap {
        val density = context.resources.displayMetrics.density
        val wPx = (widthDp * density).toInt().coerceIn(100, 300)
        val hPx = (heightDp * density).toInt().coerceIn(80, 260)
        val bitmap = Bitmap.createBitmap(wPx, hPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val cornerRadius = 14f * density
        val clipPath = Path().apply {
            addRoundRect(
                RectF(0f, 0f, wPx.toFloat(), hPx.toFloat()),
                cornerRadius,
                cornerRadius,
                Path.Direction.CW
            )
        }
        canvas.clipPath(clipPath)

        val w = wPx.toFloat()
        val h = hPx.toFloat()

        when (prayer.lowercase()) {
            "fajr" -> drawFajr(canvas, w, h)
            "asr" -> drawAsr(canvas, w, h)
            "maghrib" -> drawMaghrib(canvas, w, h)
            "isha" -> drawIsha(canvas, w, h)
            else -> drawDhuhr(canvas, w, h)
        }

        return bitmap
    }

    private fun drawFajr(canvas: Canvas, w: Float, h: Float) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val sky = LinearGradient(
            0f, 0f, 0f, h,
            intArrayOf(Color.parseColor("#0A1330"), Color.parseColor("#3B3F82"), Color.parseColor("#D98AA0"), Color.parseColor("#FBE3B8")),
            floatArrayOf(0f, 0.45f, 0.75f, 1f),
            Shader.TileMode.CLAMP
        )
        paint.shader = sky
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.shader = null

        val starPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
            alpha = 200
        }
        canvas.drawCircle(w * 0.15f, h * 0.16f, 2f, starPaint)
        canvas.drawCircle(w * 0.42f, h * 0.10f, 1.8f, starPaint)
        canvas.drawCircle(w * 0.68f, h * 0.20f, 2.2f, starPaint)
        canvas.drawCircle(w * 0.88f, h * 0.12f, 1.8f, starPaint)

        // Moon (True uniform circular crescent)
        val moonR = w * 0.13f
        paint.color = Color.parseColor("#F7ECD2")
        paint.alpha = 190
        val moonPath = Path().apply {
            addCircle(w * 0.24f, h * 0.24f, moonR, Path.Direction.CW)
            op(Path().apply { addCircle(w * 0.28f, h * 0.22f, moonR * 0.86f, Path.Direction.CW) }, Path.Op.DIFFERENCE)
        }
        canvas.drawPath(moonPath, paint)

        // Distant Mountains
        paint.color = Color.parseColor("#7A74A8")
        paint.alpha = 230
        val mtn = Path().apply {
            moveTo(0f, h * 0.68f)
            lineTo(w * 0.2f, h * 0.56f)
            lineTo(w * 0.4f, h * 0.65f)
            lineTo(w * 0.65f, h * 0.52f)
            lineTo(w * 0.85f, h * 0.67f)
            lineTo(w, h * 0.58f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        canvas.drawPath(mtn, paint)

        // Ground & Mosque
        paint.color = Color.parseColor("#1B1A45")
        paint.alpha = 255
        val ground = Path().apply {
            moveTo(0f, h * 0.85f)
            quadTo(w * 0.5f, h * 0.79f, w, h * 0.83f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        canvas.drawPath(ground, paint)
        drawMosque(canvas, w * 0.5f, h * 0.84f, 0.82f, Color.parseColor("#0D0C28"))
    }

    private fun drawDhuhr(canvas: Canvas, w: Float, h: Float) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val sky = LinearGradient(
            0f, 0f, 0f, h,
            intArrayOf(Color.parseColor("#1F66C0"), Color.parseColor("#4F9BDD"), Color.parseColor("#A5D3F2")),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        paint.shader = sky
        canvas.drawRect(0f, 0f, w, h, paint)

        val sunR = w * 0.11f
        val sunGlow = RadialGradient(
            w * 0.72f, h * 0.20f, sunR * 3f,
            intArrayOf(Color.argb(240, 255, 255, 255), Color.argb(80, 255, 243, 200), Color.TRANSPARENT),
            floatArrayOf(0f, 0.4f, 1f),
            Shader.TileMode.CLAMP
        )
        paint.shader = sunGlow
        canvas.drawCircle(w * 0.72f, h * 0.20f, sunR * 3f, paint)

        paint.shader = null
        paint.color = Color.parseColor("#FFFDF0")
        canvas.drawCircle(w * 0.72f, h * 0.20f, sunR, paint)

        // Clouds
        paint.color = Color.WHITE
        paint.alpha = 220
        drawCloud(canvas, w * 0.25f, h * 0.24f, 30f)
        drawCloud(canvas, w * 0.82f, h * 0.38f, 24f)

        // Sand base
        paint.color = Color.parseColor("#EBD9AE")
        paint.alpha = 255
        canvas.drawRect(0f, h * 0.78f, w, h, paint)

        drawMosque(canvas, w * 0.5f, h * 0.79f, 0.95f, Color.parseColor("#F6F1E4"))

        paint.color = Color.parseColor("#E8B84F")
        canvas.drawCircle(w * 0.5f, h * 0.56f, 2.5f, paint)
    }

    private fun drawAsr(canvas: Canvas, w: Float, h: Float) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val sky = LinearGradient(
            0f, 0f, 0f, h,
            intArrayOf(Color.parseColor("#2D5F9E"), Color.parseColor("#E6B070"), Color.parseColor("#F7D79A")),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP
        )
        paint.shader = sky
        canvas.drawRect(0f, 0f, w, h, paint)

        val sunR = w * 0.10f
        val sunGlow = RadialGradient(
            w * 0.78f, h * 0.30f, sunR * 3.2f,
            intArrayOf(Color.argb(230, 255, 233, 184), Color.argb(60, 255, 200, 120), Color.TRANSPARENT),
            floatArrayOf(0f, 0.4f, 1f),
            Shader.TileMode.CLAMP
        )
        paint.shader = sunGlow
        canvas.drawCircle(w * 0.78f, h * 0.30f, sunR * 3.2f, paint)

        paint.shader = null
        paint.color = Color.parseColor("#FFF1CC")
        canvas.drawCircle(w * 0.78f, h * 0.30f, sunR, paint)

        paint.color = Color.parseColor("#B77A45")
        canvas.drawRect(0f, h * 0.80f, w, h, paint)

        drawMosque(canvas, w * 0.46f, h * 0.80f, 0.95f, Color.parseColor("#52301F"))
    }

    private fun drawMaghrib(canvas: Canvas, w: Float, h: Float) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val sky = LinearGradient(
            0f, 0f, 0f, h,
            intArrayOf(Color.parseColor("#1D1B4B"), Color.parseColor("#7A2F6E"), Color.parseColor("#E2553F"), Color.parseColor("#FFD27A")),
            floatArrayOf(0f, 0.4f, 0.7f, 1f),
            Shader.TileMode.CLAMP
        )
        paint.shader = sky
        canvas.drawRect(0f, 0f, w, h, paint)

        paint.shader = null
        paint.color = Color.parseColor("#FFE9B5")
        val sunR = w * 0.15f
        val sunRect = RectF(w * 0.54f - sunR, h * 0.77f - sunR, w * 0.54f + sunR, h * 0.77f + sunR)
        canvas.drawArc(sunRect, 180f, 180f, true, paint)

        paint.color = Color.parseColor("#26173B")
        canvas.drawRect(0f, h * 0.77f, w, h, paint)

        paint.color = Color.parseColor("#FFE9B5")
        paint.alpha = 140
        canvas.drawRoundRect(w * 0.48f, h * 0.80f, w * 0.60f, h * 0.82f, 2f, 2f, paint)
        canvas.drawRoundRect(w * 0.50f, h * 0.84f, w * 0.58f, h * 0.855f, 2f, 2f, paint)
        canvas.drawRoundRect(w * 0.52f, h * 0.87f, w * 0.56f, h * 0.885f, 2f, 2f, paint)

        drawMosque(canvas, w * 0.28f, h * 0.77f, 0.75f, Color.parseColor("#14091F"))
    }

    private fun drawIsha(canvas: Canvas, w: Float, h: Float) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        val sky = LinearGradient(
            0f, 0f, 0f, h,
            intArrayOf(Color.parseColor("#050814"), Color.parseColor("#0A1028"), Color.parseColor("#181B38"), Color.parseColor("#241E38")),
            floatArrayOf(0f, 0.4f, 0.8f, 1f),
            Shader.TileMode.CLAMP
        )
        paint.shader = sky
        canvas.drawRect(0f, 0f, w, h, paint)

        val starPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
            alpha = 240
        }
        canvas.drawCircle(w * 0.16f, h * 0.15f, 1.8f, starPaint)
        canvas.drawCircle(w * 0.45f, h * 0.10f, 1.4f, starPaint)
        canvas.drawCircle(w * 0.75f, h * 0.18f, 2.0f, starPaint)
        canvas.drawCircle(w * 0.90f, h * 0.08f, 1.6f, starPaint)

        val moonR = w * 0.14f
        val moonGlow = RadialGradient(
            w * 0.72f, h * 0.24f, moonR * 2.8f,
            intArrayOf(Color.argb(120, 200, 210, 255), Color.TRANSPARENT),
            floatArrayOf(0f, 1f),
            Shader.TileMode.CLAMP
        )
        paint.shader = moonGlow
        canvas.drawCircle(w * 0.72f, h * 0.24f, moonR * 2.8f, paint)

        paint.shader = null
        paint.color = Color.parseColor("#F4EED8")
        paint.alpha = 240
        val moon = Path().apply {
            addCircle(w * 0.72f, h * 0.24f, moonR, Path.Direction.CW)
            op(Path().apply { addCircle(w * 0.76f, h * 0.21f, moonR * 0.86f, Path.Direction.CW) }, Path.Op.DIFFERENCE)
        }
        canvas.drawPath(moon, paint)

        paint.color = Color.parseColor("#0A091A")
        val ground = Path().apply {
            moveTo(0f, h * 0.83f)
            quadTo(w * 0.4f, h * 0.79f, w, h * 0.85f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        canvas.drawPath(ground, paint)

        drawMosque(canvas, w * 0.5f, h * 0.83f, 0.85f, Color.parseColor("#05070E"))

        // Glowing arched windows
        paint.color = Color.parseColor("#E8B84F")
        paint.alpha = 220
        canvas.drawRoundRect(w * 0.44f, h * 0.78f, w * 0.47f, h * 0.82f, 3f, 3f, paint)
        canvas.drawRoundRect(w * 0.49f, h * 0.77f, w * 0.52f, h * 0.82f, 3f, 3f, paint)
        canvas.drawRoundRect(w * 0.54f, h * 0.78f, w * 0.57f, h * 0.82f, 3f, 3f, paint)
    }

    private fun drawCloud(canvas: Canvas, cx: Float, cy: Float, radius: Float) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            alpha = 220
        }
        canvas.drawCircle(cx, cy, radius * 0.7f, paint)
        canvas.drawCircle(cx - radius * 0.6f, cy + radius * 0.2f, radius * 0.5f, paint)
        canvas.drawCircle(cx + radius * 0.6f, cy + radius * 0.2f, radius * 0.5f, paint)
        canvas.drawRoundRect(cx - radius * 0.8f, cy, cx + radius * 0.8f, cy + radius * 0.5f, 6f, 6f, paint)
    }

    private fun drawMosque(canvas: Canvas, cx: Float, base: Float, scale: Float, color: Int) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.FILL
        }

        val domeR = 26f * scale
        val domePath = Path().apply {
            val rect = RectF(cx - domeR, base - domeR * 1.6f, cx + domeR, base + domeR * 0.4f)
            arcTo(rect, 180f, 180f, true)
            lineTo(cx + domeR, base)
            lineTo(cx - domeR, base)
            close()
        }
        canvas.drawPath(domePath, paint)

        val hallW = 76f * scale
        val hallH = 20f * scale
        canvas.drawRect(cx - hallW / 2, base - hallH, cx + hallW / 2, base, paint)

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