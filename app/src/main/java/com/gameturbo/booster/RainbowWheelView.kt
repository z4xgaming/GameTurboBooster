package com.gameturbo.booster

import android.content.Context
import android.graphics.*
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.LinearLayout

class RainbowWheelView(context: Context) : View(context) {
    private var angle = 0f
    private var spinning = true
    private val handler = Handler(Looper.getMainLooper())
    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 7f }
    private val spokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val rainbowColors = intArrayOf(
        Color.parseColor("#FF1744"), Color.parseColor("#FF9100"), Color.parseColor("#FFEA00"),
        Color.parseColor("#00E676"), Color.parseColor("#00E5FF"), Color.parseColor("#2979FF"),
        Color.parseColor("#D500F9"), Color.parseColor("#FF1744")
    )
    private var sweepShader: SweepGradient? = null
    private val matrix = Matrix()
    private val ticker = object : Runnable {
        override fun run() {
            if (spinning) { angle = (angle + 7f) % 360f; invalidate(); handler.postDelayed(this, 35) }
        }
    }
    fun setSpinning(enable: Boolean) {
        spinning = enable; handler.removeCallbacks(ticker); if (enable) handler.post(ticker); invalidate()
    }
    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        val cx = w / 2f; val cy = h / 2f
        sweepShader = SweepGradient(cx, cy, rainbowColors, null)
        ringPaint.shader = sweepShader
    }
    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val w = width.toFloat(); val h = height.toFloat()
        if (w <= 0 || h <= 0) return
        val cx = w / 2f; val cy = h / 2f; val radius = (Math.min(w, h) / 2f) - 9f
        sweepShader?.let { matrix.setRotate(angle, cx, cy); it.setLocalMatrix(matrix) }
        canvas.drawCircle(cx, cy, radius, ringPaint)
        for (i in 0 until 8) {
            val deg = angle + (i * 45f); val rad = Math.toRadians(deg.toDouble())
            val x1 = cx + Math.cos(rad).toFloat() * (radius - 12f); val y1 = cy + Math.sin(rad).toFloat() * (radius - 12f)
            val x2 = cx + Math.cos(rad).toFloat() * (radius - 2f); val y2 = cy + Math.sin(rad).toFloat() * (radius - 2f)
            spokePaint.color = rainbowColors[i % rainbowColors.size]
            canvas.drawCircle(x1, y1, 4.5f, spokePaint); canvas.drawCircle(x2, y2, 3f, spokePaint)
        }
    }
    override fun onAttachedToWindow() { super.onAttachedToWindow(); handler.removeCallbacks(ticker); if (spinning) handler.post(ticker) }
    override fun onDetachedFromWindow() { super.onDetachedFromWindow(); handler.removeCallbacks(ticker) }
}

class EdgeChakraPanelLayout(context: Context) : LinearLayout(context) {
    private var angle = 0f
    private var running = true
    private var colorMode = "RAINBOW"
    private val handler = Handler(Looper.getMainLooper())
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 12f }
    private val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val rectF = RectF()
    private val rainbow = intArrayOf(
        Color.parseColor("#FF1744"), Color.parseColor("#FF9100"), Color.parseColor("#FFEA00"),
        Color.parseColor("#00E676"), Color.parseColor("#00E5FF"), Color.parseColor("#2979FF"),
        Color.parseColor("#D500F9"), Color.parseColor("#FF1744")
    )
    private val ticker = object : Runnable {
        override fun run() { if (running) { angle = (angle + 5.5f) % 360f; invalidate(); handler.postDelayed(this, 30) } }
    }
    fun setColorMode(mode: String) { colorMode = mode; invalidate() }
    fun setChakraRunning(enable: Boolean) {
        running = enable; handler.removeCallbacks(ticker); if (enable) handler.post(ticker); invalidate()
    }
    private fun activeColors(): IntArray = when (colorMode) {
        "RED" -> intArrayOf(Color.parseColor("#FF1744"), Color.parseColor("#FF5252"), Color.parseColor("#FF1744"))
        "CYAN" -> intArrayOf(Color.parseColor("#00E5FF"), Color.parseColor("#18FFFF"), Color.parseColor("#00E5FF"))
        "GREEN" -> intArrayOf(Color.parseColor("#00E676"), Color.parseColor("#69F0AE"), Color.parseColor("#00E676"))
        "GOLD" -> intArrayOf(Color.parseColor("#FFD400"), Color.parseColor("#FFAB00"), Color.parseColor("#FFD400"))
        "PURPLE" -> intArrayOf(Color.parseColor("#D500F9"), Color.parseColor("#E040FB"), Color.parseColor("#D500F9"))
        else -> rainbow
    }
    private fun perimeterPoint(t: Float): PointF {
        val w = width.toFloat(); val h = height.toFloat()
        val r = 28f; val top = 12f; val left = 12f; val right = w - 12f; val bottom = h - 12f
        val sTop = (right - left - 2 * r).coerceAtLeast(10f)
        val sRight = (bottom - top - 2 * r).coerceAtLeast(10f)
        val quarter = (Math.PI * r / 2.0).toFloat()
        val total = 2 * (sTop + sRight) + 4 * quarter
        var dist = ((t % 1f + 1f) % 1f) * total
        if (dist <= sTop) return PointF(left + r + dist, top)
        dist -= sTop
        if (dist <= quarter) { val a = -90f + (dist / quarter) * 90f; val rad = Math.toRadians(a.toDouble()); return PointF(right - r + Math.cos(rad).toFloat() * r, top + r + Math.sin(rad).toFloat() * r) }
        dist -= quarter
        if (dist <= sRight) return PointF(right, top + r + dist)
        dist -= sRight
        if (dist <= quarter) { val a = (dist / quarter) * 90f; val rad = Math.toRadians(a.toDouble()); return PointF(right - r + Math.cos(rad).toFloat() * r, bottom - r + Math.sin(rad).toFloat() * r) }
        dist -= quarter
        if (dist <= sTop) return PointF(right - r - dist, bottom)
        dist -= sTop
        if (dist <= quarter) { val a = 90f + (dist / quarter) * 90f; val rad = Math.toRadians(a.toDouble()); return PointF(left + r + Math.cos(rad).toFloat() * r, bottom - r + Math.sin(rad).toFloat() * r) }
        dist -= quarter
        if (dist <= sRight) return PointF(left, bottom - r - dist)
        dist -= sRight
        val a = 180f + (dist / quarter) * 90f; val rad = Math.toRadians(a.toDouble())
        return PointF(left + r + Math.cos(rad).toFloat() * r, top + r + Math.sin(rad).toFloat() * r)
    }
    override fun dispatchDraw(canvas: Canvas) {
        super.dispatchDraw(canvas)
        val w = width.toFloat(); val h = height.toFloat()
        if (w <= 0 || h <= 0) return
        val colors = activeColors()
        rectF.set(12f, 12f, w - 12f, h - 12f)
        glowPaint.color = Color.parseColor("#33FFD400")
        canvas.drawRoundRect(rectF, 28f, 28f, glowPaint)
        val headT = angle / 360f; val steps = 26
        for (i in 0 until steps) {
            val pt = perimeterPoint(headT - i * 0.008f)
            val ratio = 1f - (i.toFloat() / steps)
            val col = colors[i % colors.size]
            val alpha = (ratio * 255).toInt().coerceIn(35, 255)
            val radius = 5f + ratio * 9f
            dotPaint.color = Color.argb(alpha / 2, Color.red(col), Color.green(col), Color.blue(col))
            canvas.drawCircle(pt.x, pt.y, radius + 5f, dotPaint)
            dotPaint.color = Color.argb(alpha, Color.red(col), Color.green(col), Color.blue(col))
            canvas.drawCircle(pt.x, pt.y, radius, dotPaint)
        }
        val head = perimeterPoint(headT)
        for (k in 0 until 8) {
            val a = Math.toRadians((angle * 3 + k * 45).toDouble())
            dotPaint.color = rainbow[k % rainbow.size]
            canvas.drawCircle(head.x + Math.cos(a).toFloat() * 13f, head.y + Math.sin(a).toFloat() * 13f, 3.5f, dotPaint)
        }
    }
    override fun onAttachedToWindow() { super.onAttachedToWindow(); handler.removeCallbacks(ticker); if (running) handler.post(ticker) }
    override fun onDetachedFromWindow() { super.onDetachedFromWindow(); handler.removeCallbacks(ticker) }
}
