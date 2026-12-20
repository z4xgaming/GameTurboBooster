package com.gameturbo.booster

import android.content.Context
import android.graphics.*
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.LinearLayout

// Panel ke poore border (red marked line) ke UPAR chamkeela neon color border
class NeonBorderLayout(context: Context) : LinearLayout(context) {

    private var enabled = true
    private var theme = "RGB_RAINBOW"
    private var speed = 1.4f
    private var glowLevel = "HIGH" // LOW, MEDIUM, HIGH
    private var angle = 0f
    private val handler = Handler(Looper.getMainLooper())

    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val corePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val innerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val cometPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }

    private val rectF = RectF()
    private val innerRectF = RectF()
    private val matrix = Matrix()
    private var gradient: SweepGradient? = null

    private val rgb = intArrayOf(
        Color.parseColor("#FF1744"), Color.parseColor("#FF9100"), Color.parseColor("#FFEA00"),
        Color.parseColor("#00E676"), Color.parseColor("#00E5FF"), Color.parseColor("#2979FF"),
        Color.parseColor("#D500F9"), Color.parseColor("#FF4081"), Color.parseColor("#FF1744")
    )

    private val ticker = object : Runnable {
        override fun run() {
            if (enabled) {
                angle = (angle + 4.5f * speed) % 360f
                invalidate()
                handler.postDelayed(this, 28)
            }
        }
    }

    init {
        setWillNotDraw(false)
    }

    fun configure(isEnabled: Boolean, colorTheme: String, spd: Float, glow: String) {
        enabled = isEnabled
        theme = colorTheme
        speed = spd
        glowLevel = glow
        rebuildShader()
        handler.removeCallbacks(ticker)
        if (enabled) handler.post(ticker)
        invalidate()
    }

    private fun palette(): IntArray = when (theme) {
        "CYBER_CYAN" -> intArrayOf(Color.parseColor("#00E5FF"), Color.parseColor("#2979FF"), Color.parseColor("#D500F9"), Color.parseColor("#00E5FF"))
        "FIRE" -> intArrayOf(Color.parseColor("#FF1744"), Color.parseColor("#FF9100"), Color.parseColor("#FFEA00"), Color.parseColor("#FF1744"))
        "MATRIX" -> intArrayOf(Color.parseColor("#00E676"), Color.parseColor("#B2FF59"), Color.parseColor("#00BFA5"), Color.parseColor("#00E676"))
        "GOLD" -> intArrayOf(Color.parseColor("#FFD400"), Color.parseColor("#FFAB00"), Color.parseColor("#FFF59D"), Color.parseColor("#FFD400"))
        "PURPLE" -> intArrayOf(Color.parseColor("#AA00FF"), Color.parseColor("#D500F9"), Color.parseColor("#EA80FC"), Color.parseColor("#AA00FF"))
        else -> rgb
    }

    private fun rebuildShader() {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0 || h <= 0) return
        val cx = w / 2f
        val cy = h / 2f
        val colors = palette()
        gradient = SweepGradient(cx, cy, colors, null)
        glowPaint.shader = gradient
        corePaint.shader = gradient
        innerPaint.shader = gradient
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        rebuildShader()
    }

    private fun perimeterPoint(t: Float): PointF {
        val w = width.toFloat()
        val h = height.toFloat()
        val pad = 6f
        val r = 26f
        val left = pad
        val top = pad
        val right = w - pad
        val bottom = h - pad

        val sTop = (right - left - 2 * r).coerceAtLeast(10f)
        val sSide = (bottom - top - 2 * r).coerceAtLeast(10f)
        val qArc = (Math.PI * r / 2.0).toFloat()
        val total = 2 * (sTop + sSide) + 4 * qArc
        var d = ((t % 1f + 1f) % 1f) * total

        if (d <= sTop) return PointF(left + r + d, top)
        d -= sTop
        if (d <= qArc) {
            val a = -90f + (d / qArc) * 90f
            val rad = Math.toRadians(a.toDouble())
            return PointF(right - r + Math.cos(rad).toFloat() * r, top + r + Math.sin(rad).toFloat() * r)
        }
        d -= qArc
        if (d <= sSide) return PointF(right, top + r + d)
        d -= sSide
        if (d <= qArc) {
            val a = (d / qArc) * 90f
            val rad = Math.toRadians(a.toDouble())
            return PointF(right - r + Math.cos(rad).toFloat() * r, bottom - r + Math.sin(rad).toFloat() * r)
        }
        d -= qArc
        if (d <= sTop) return PointF(right - r - d, bottom)
        d -= sTop
        if (d <= qArc) {
            val a = 90f + (d / qArc) * 90f
            val rad = Math.toRadians(a.toDouble())
            return PointF(left + r + Math.cos(rad).toFloat() * r, bottom - r + Math.sin(rad).toFloat() * r)
        }
        d -= qArc
        if (d <= sSide) return PointF(left, bottom - r - d)
        d -= sSide
        val a = 180f + (d / qArc) * 90f
        val rad = Math.toRadians(a.toDouble())
        return PointF(left + r + Math.cos(rad).toFloat() * r, top + r + Math.sin(rad).toFloat() * r)
    }

    override fun dispatchDraw(canvas: Canvas) {
        super.dispatchDraw(canvas)
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0 || h <= 0) return

        val strokeBase = when (glowLevel) {
            "LOW" -> 4f
            "MEDIUM" -> 6f
            else -> 8f
        }
        val glowWidth = when (glowLevel) {
            "LOW" -> 9f
            "MEDIUM" -> 14f
            else -> 20f
        }

        val pad = 6f
        rectF.set(pad, pad, w - pad, h - pad)
        innerRectF.set(pad + 3f, pad + 3f, w - pad - 3f, h - pad - 3f)

        if (!enabled) {
            val plain = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 3f
                color = Color.parseColor("#88FFD400")
            }
            canvas.drawRoundRect(rectF, 26f, 26f, plain)
            return
        }

        gradient?.let {
            matrix.setRotate(angle, w / 2f, h / 2f)
            it.setLocalMatrix(matrix)
        }

        // 1. Outer Neon Glow directly ON border line
        glowPaint.strokeWidth = glowWidth
        glowPaint.alpha = when (glowLevel) { "LOW" -> 70; "MEDIUM" -> 110; else -> 150 }
        canvas.drawRoundRect(rectF, 26f, 26f, glowPaint)

        // 2. Main Bright Color Border
        corePaint.strokeWidth = strokeBase
        corePaint.alpha = 255
        canvas.drawRoundRect(rectF, 26f, 26f, corePaint)

        // 3. Inner crisp highlight
        innerPaint.strokeWidth = 2f
        innerPaint.alpha = 190
        canvas.drawRoundRect(innerRectF, 24f, 24f, innerPaint)

        // 4. Moving Spark Comet ON TOP of border
        val colors = palette()
        val headT = angle / 360f
        for (i in 0 until 14) {
            val pt = perimeterPoint(headT - i * 0.008f)
            val ratio = 1f - (i / 14f)
            val col = colors[i % colors.size]
            cometPaint.color = Color.argb((ratio * 255).toInt().coerceIn(30, 255), Color.red(col), Color.green(col), Color.blue(col))
            canvas.drawCircle(pt.x, pt.y, 4f + ratio * 6f, cometPaint)
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        handler.removeCallbacks(ticker)
        if (enabled) handler.post(ticker)
    }

    override fun onDetachedFromWindow() {
        super.onDetachedFromWindow()
        handler.removeCallbacks(ticker)
    }
}

// Naya Feature: Screen ke center me Neon Aim Crosshair (Free Fire/BGMI ke liye)
class CrosshairOverlayView(context: Context) : FrameLayout(context) {

    private var color = Color.parseColor("#00E5FF")
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 4f
        this.color = color
    }
    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
        this.color = color
    }

    fun setCrosshairColor(c: Int) {
        color = c
        paint.color = c
        dotPaint.color = c
        invalidate()
    }

    override fun dispatchDraw(canvas: Canvas) {
        super.dispatchDraw(canvas)
        val cx = width / 2f
        val cy = height / 2f
        val r = 18f
        canvas.drawCircle(cx, cy, r, paint)
        canvas.drawLine(cx - 34f, cy, cx - 8f, cy, paint)
        canvas.drawLine(cx + 8f, cy, cx + 34f, cy, paint)
        canvas.drawLine(cx, cy - 34f, cx, cy - 8f, paint)
        canvas.drawLine(cx, cy + 8f, cx, cy + 34f, paint)
        canvas.drawCircle(cx, cy, 3.5f, dotPaint)
    }
}
