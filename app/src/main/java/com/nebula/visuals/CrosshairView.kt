package com.nebula.visuals

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.view.View
import kotlin.math.roundToInt

/** Draws the reticle for both the in-app preview and the overlay. */
class CrosshairView(context: Context) : View(context) {
    var config = Config()
        set(value) { field = value; invalidate() }

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND }
    private val density = resources.displayMetrics.density

    override fun onDraw(canvas: Canvas) {
        val c = config
        val x = width / 2f
        val y = height / 2f
        val arm = c.size * density
        val gap = c.gap * density
        val stroke = c.thickness * density

        fun pass(color: Int, alpha: Float, extra: Float) {
            paint.color = color
            paint.alpha = (alpha * c.opacity * 255).roundToInt()
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = stroke + extra * density
            canvas.drawLine(x, y - gap - arm, x, y - gap, paint)
            canvas.drawLine(x, y + gap, x, y + gap + arm, paint)
            canvas.drawLine(x - gap - arm, y, x - gap, y, paint)
            canvas.drawLine(x + gap, y, x + gap + arm, y, paint)
            if (c.dot) {
                paint.style = Paint.Style.FILL
                canvas.drawCircle(x, y, stroke * 0.8f + extra * density / 2f, paint)
            }
        }

        if (c.glow) {
            pass(c.color, 0.10f, 9f)
            pass(c.color, 0.18f, 6f)
            pass(c.color, 0.30f, 3.5f)
        }
        if (c.outline) pass(0xFF000000.toInt(), 1f, 1.8f)
        pass(c.color, 1f, 0f)
    }
}
