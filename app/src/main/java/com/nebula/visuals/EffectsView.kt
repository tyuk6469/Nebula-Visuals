package com.nebula.visuals

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.os.SystemClock
import android.view.View
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

/** Full-screen tint, vignette, particles and frame. */
class EffectsView(context: Context) : View(context) {
    var config = Config()
        set(value) { field = value; vignetteShader = null; invalidate() }

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val vignettePaint = Paint()
    private var vignetteShader: Shader? = null
    private val density = resources.displayMetrics.density
    private val seeds = List(120) { floatArrayOf(Random.nextFloat(), Random.nextFloat(), Random.nextFloat()) }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        vignetteShader = null
    }

    override fun onDraw(canvas: Canvas) {
        val c = config
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f) return
        if (c.tint > 0f) {
            canvas.drawColor(Color.argb((c.tint * 255).toInt(), Color.red(c.tintColor), Color.green(c.tintColor), Color.blue(c.tintColor)))
        }
        if (c.vignette > 0f) {
            val shader = vignetteShader ?: RadialGradient(
                w / 2f, h / 2f, hypot(w, h) / 2f,
                intArrayOf(Color.TRANSPARENT, Color.TRANSPARENT, Color.argb((c.vignette * 255).toInt(), 0, 0, 0)),
                floatArrayOf(0f, 0.55f, 1f), Shader.TileMode.CLAMP
            ).also { vignetteShader = it }
            vignettePaint.shader = shader
            canvas.drawRect(0f, 0f, w, h, vignettePaint)
        }
        val time = SystemClock.uptimeMillis() / 1000f
        if (c.particles != "Off") drawParticles(canvas, c, w, h, time)
        if (c.frame) drawFrame(canvas, c, w, h, time)
        val animated = c.particles != "Off" || (c.frame && (c.frameRainbow || c.framePulse))
        if (animated && isShown) postInvalidateDelayed(33)
    }

    private fun drawParticles(canvas: Canvas, c: Config, w: Float, h: Float, time: Float) {
        paint.color = c.particleColor
        for (i in 0 until c.particleCount.toInt().coerceAtMost(seeds.size)) {
            val (sx, sy, sz) = seeds[i]
            val radius = (1f + sz * 2.5f) * density
            paint.style = Paint.Style.FILL
            paint.alpha = (90 + sz * 130).toInt()
            var x = sx * w
            var y = sy * h
            when (c.particles) {
                "Snow" -> {
                    y = (sy * h + time * (25f + sz * 45f) * density) % h
                    x += sin(time + sx * 10f) * 14f * density
                    canvas.drawCircle(x, y, radius, paint)
                }
                "Stars" -> {
                    paint.alpha = (abs(sin(time * (0.5f + sz) + sx * 20f)) * 220).toInt()
                    canvas.drawCircle(x, y, radius, paint)
                }
                "Rain" -> {
                    y = (sy * h + time * (260f + sz * 240f) * density) % h
                    paint.strokeWidth = density
                    canvas.drawLine(x, y, x - 3f * density, y + 16f * density, paint)
                }
                "Bubbles" -> {
                    y = h - ((sy * h + time * (20f + sz * 35f) * density) % h)
                    paint.style = Paint.Style.STROKE
                    paint.strokeWidth = density
                    canvas.drawCircle(x, y, radius * 2.5f, paint)
                }
            }
        }
    }

    private fun drawFrame(canvas: Canvas, c: Config, w: Float, h: Float, time: Float) {
        val color = if (c.frameRainbow) rainbowColor(c.speed) else c.frameColor
        val pulse = if (c.framePulse) 0.65f + 0.35f * sin(time * c.speed * PI.toFloat() * 1.4f) else 1f
        paint.style = Paint.Style.STROKE
        paint.color = color
        listOf(1.8f to 0.12f, 1f to 0.25f, 0.3f to 1f).forEach { (widthFactor, alpha) ->
            paint.strokeWidth = c.frameWidth * widthFactor * density
            paint.alpha = (alpha * c.frameOpacity * pulse * 255).toInt().coerceIn(0, 255)
            when (c.frameShape) {
                "Full" -> canvas.drawRect(0f, 0f, w, h, paint)
                "Top & bottom" -> { canvas.drawLine(0f, 0f, w, 0f, paint); canvas.drawLine(0f, h, w, h, paint) }
                "Sides" -> { canvas.drawLine(0f, 0f, 0f, h, paint); canvas.drawLine(w, 0f, w, h, paint) }
                "Corners" -> {
                    val len = 60f * density
                    for (cx in listOf(0f, w)) for (cy in listOf(0f, h)) {
                        canvas.drawLine(cx, cy, if (cx == 0f) len else w - len, cy, paint)
                        canvas.drawLine(cx, cy, cx, if (cy == 0f) len else h - len, paint)
                    }
                }
            }
        }
    }
}
