package com.nebula.visuals

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.os.SystemClock
import android.view.View
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

fun rainbowColor(speed: Float): Int =
    Color.HSVToColor(floatArrayOf((SystemClock.uptimeMillis() * speed / 12f) % 360f, 0.85f, 1f))

/** Draws the reticle for both the in-app preview and the overlay. */
class CrosshairView(context: Context) : View(context) {
    var config = Config()
        set(value) { field = value; invalidate() }

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val path = Path()
    private val density = resources.displayMetrics.density

    override fun onDraw(canvas: Canvas) {
        val c = config
        val x = width / 2f
        val y = height / 2f
        val seconds = SystemClock.uptimeMillis() / 1000f
        val scale = if (c.pulse) 1f + 0.18f * sin(seconds * c.speed * 2f * PI.toFloat()) else 1f
        val arm = c.size * density * scale
        val gap = c.gap * density * scale
        val stroke = c.thickness * density
        val main = if (c.rainbow) rainbowColor(c.speed) else c.color
        val dotColor = if (c.rainbow) main else c.dotColor
        val angle = c.rotation + if (c.spin) (seconds * 90f * c.speed) % 360f else 0f

        buildShape(c.shape, x, y, arm, gap)

        fun pass(line: Int, center: Int, alpha: Float, extra: Float) {
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = stroke + extra * density
            paint.color = line
            paint.alpha = (alpha * c.opacity * 255).roundToInt().coerceIn(0, 255)
            canvas.drawPath(path, paint)
            if (c.dot || c.shape == "Dot") {
                paint.style = Paint.Style.FILL
                paint.color = center
                paint.alpha = (alpha * c.opacity * 255).roundToInt().coerceIn(0, 255)
                canvas.drawCircle(x, y, c.dotSize * density * scale + extra * density / 2f, paint)
            }
        }

        canvas.save()
        canvas.rotate(angle, x, y)
        if (c.glow) {
            val g = c.glowStrength
            pass(main, dotColor, 0.09f * g, 10f * g)
            pass(main, dotColor, 0.16f * g, 6f * g)
            pass(main, dotColor, 0.26f * g, 3f * g)
        }
        if (c.outline) pass(Color.BLACK, Color.BLACK, 1f, c.outlineWidth * 2f)
        pass(main, dotColor, 1f, 0f)
        canvas.restore()

        if ((c.spin || c.pulse || c.rainbow) && isShown) postInvalidateOnAnimation()
    }

    private fun buildShape(shape: String, x: Float, y: Float, arm: Float, gap: Float) {
        path.reset()
        fun line(x1: Float, y1: Float, x2: Float, y2: Float) {
            path.moveTo(x + x1, y + y1)
            path.lineTo(x + x2, y + y2)
        }
        fun cross(top: Boolean) {
            if (top) line(0f, -gap - arm, 0f, -gap)
            line(0f, gap, 0f, gap + arm)
            line(-gap - arm, 0f, -gap, 0f)
            line(gap, 0f, gap + arm, 0f)
        }
        when (shape) {
            "Cross" -> cross(true)
            "T-shape" -> cross(false)
            "X-shape" -> {
                val a = gap * 0.707f
                val b = (gap + arm) * 0.707f
                line(-b, -b, -a, -a); line(a, -a, b, -b)
                line(-b, b, -a, a); line(a, a, b, b)
            }
            "Circle" -> path.addCircle(x, y, gap + arm, Path.Direction.CW)
            "Cross+Circle" -> {
                cross(true)
                path.addCircle(x, y, gap + arm * 0.6f, Path.Direction.CW)
            }
            "Square" -> {
                val r = gap + arm
                path.addRect(x - r, y - r, x + r, y + r, Path.Direction.CW)
            }
            "Chevron" -> {
                path.moveTo(x - arm, y + gap + arm * 0.7f)
                path.lineTo(x, y + gap)
                path.lineTo(x + arm, y + gap + arm * 0.7f)
            }
        }
    }
}
