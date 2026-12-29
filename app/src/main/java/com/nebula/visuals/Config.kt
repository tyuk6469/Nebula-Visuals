package com.nebula.visuals

import android.content.Context
import android.graphics.Color
import org.json.JSONObject

val SHAPES = listOf("Cross", "T-shape", "X-shape", "Dot", "Circle", "Cross+Circle", "Square", "Chevron")
val PARTICLES = listOf("Off", "Snow", "Stars", "Rain", "Bubbles")
val FRAMES = listOf("Full", "Corners", "Top & bottom", "Sides")
val POSITIONS = listOf("Left", "Center", "Right")

data class Config(
    // Crosshair
    val crosshair: Boolean = true,
    val shape: String = "Cross",
    val size: Float = 12f,
    val thickness: Float = 2f,
    val gap: Float = 4f,
    val opacity: Float = 1f,
    val rotation: Float = 0f,
    val offsetX: Float = 0f,
    val offsetY: Float = 0f,
    val color: Int = 0xFFB88CFF.toInt(),
    val dot: Boolean = true,
    val dotSize: Float = 1.6f,
    val dotColor: Int = 0xFFB88CFF.toInt(),
    val outline: Boolean = true,
    val outlineWidth: Float = 1f,
    val glow: Boolean = true,
    val glowStrength: Float = 1f,
    val rainbow: Boolean = false,
    val spin: Boolean = false,
    val pulse: Boolean = false,
    val speed: Float = 1f,
    // Screen effects
    val frame: Boolean = false,
    val frameShape: String = "Full",
    val frameColor: Int = 0xFFB27CFF.toInt(),
    val frameWidth: Float = 10f,
    val frameOpacity: Float = 0.8f,
    val frameRainbow: Boolean = false,
    val framePulse: Boolean = false,
    val tint: Float = 0f,
    val tintColor: Int = 0xFF69B5D9.toInt(),
    val vignette: Float = 0f,
    val particles: String = "Off",
    val particleCount: Float = 30f,
    val particleColor: Int = 0xFFFFFFFF.toInt(),
    // HUD
    val island: Boolean = true,
    val islandPosition: String = "Center",
    val islandScale: Float = 1f,
    val islandOpacity: Float = 1f,
    val nickname: String = "NEBULA",
    val clock: Boolean = true,
    val seconds: Boolean = false,
    val battery: Boolean = true,
    val temperature: Boolean = false,
    val session: Boolean = true,
    val ram: Boolean = false,
    val breakMinutes: Float = 0f,
    // Menu button and app look
    val buttonSize: Float = 46f,
    val buttonOpacity: Float = 0.9f,
    val accent: Int = 0xFF9B6DFF.toInt()
) {
    fun toJson(): String = JSONObject().also { j ->
        for (f in Config::class.java.declaredFields) {
            if (java.lang.reflect.Modifier.isStatic(f.modifiers)) continue
            f.isAccessible = true
            j.put(f.name, f.get(this))
        }
    }.toString()

    companion object {
        /** Missing or out-of-range values fall back to safe ones. Returns null for invalid text. */
        fun fromJson(text: String): Config? = try {
            val j = JSONObject(text)
            val d = Config()
            fun f(key: String, def: Float, min: Float, max: Float): Float {
                val v = j.optDouble(key, def.toDouble()).toFloat()
                return if (v.isNaN()) def else v.coerceIn(min, max)
            }
            fun b(key: String, def: Boolean) = j.optBoolean(key, def)
            fun i(key: String, def: Int) = j.optInt(key, def)
            fun s(key: String, def: String, allowed: List<String>) =
                j.optString(key, def).takeIf { it in allowed } ?: def
            Config(
                b("crosshair", d.crosshair), s("shape", d.shape, SHAPES),
                f("size", d.size, 2f, 40f), f("thickness", d.thickness, 0.5f, 10f),
                f("gap", d.gap, 0f, 30f), f("opacity", d.opacity, 0.1f, 1f),
                f("rotation", d.rotation, 0f, 360f), f("offsetX", d.offsetX, -100f, 100f),
                f("offsetY", d.offsetY, -100f, 100f), i("color", d.color),
                b("dot", d.dot), f("dotSize", d.dotSize, 0.5f, 10f), i("dotColor", d.dotColor),
                b("outline", d.outline), f("outlineWidth", d.outlineWidth, 0.5f, 4f),
                b("glow", d.glow), f("glowStrength", d.glowStrength, 0.2f, 2.5f),
                b("rainbow", d.rainbow), b("spin", d.spin), b("pulse", d.pulse),
                f("speed", d.speed, 0.2f, 3f),
                b("frame", d.frame), s("frameShape", d.frameShape, FRAMES),
                i("frameColor", d.frameColor), f("frameWidth", d.frameWidth, 2f, 30f),
                f("frameOpacity", d.frameOpacity, 0.1f, 1f),
                b("frameRainbow", d.frameRainbow), b("framePulse", d.framePulse),
                f("tint", d.tint, 0f, 0.3f), i("tintColor", d.tintColor),
                f("vignette", d.vignette, 0f, 0.8f), s("particles", d.particles, PARTICLES),
                f("particleCount", d.particleCount, 5f, 120f), i("particleColor", d.particleColor),
                b("island", d.island), s("islandPosition", d.islandPosition, POSITIONS),
                f("islandScale", d.islandScale, 0.7f, 1.6f),
                f("islandOpacity", d.islandOpacity, 0.3f, 1f),
                j.optString("nickname", d.nickname).take(16),
                b("clock", d.clock), b("seconds", d.seconds), b("battery", d.battery),
                b("temperature", d.temperature), b("session", d.session), b("ram", d.ram),
                f("breakMinutes", d.breakMinutes, 0f, 120f),
                f("buttonSize", d.buttonSize, 30f, 70f),
                f("buttonOpacity", d.buttonOpacity, 0.2f, 1f), i("accent", d.accent)
            )
        } catch (e: org.json.JSONException) {
            null
        }
    }
}

val PRESETS = listOf("Nebula Default", "Violet Precision", "Mint Focus", "Amber Classic", "Pro Dot", "Sniper Ring", "Rainbow Spin")

/** Changes only the crosshair; effects and HUD stay as they are. */
fun Config.withPreset(name: String): Config {
    val base = copy(
        shape = "Cross", size = 12f, thickness = 2f, gap = 4f, opacity = 1f, rotation = 0f,
        color = 0xFFB88CFF.toInt(), dotColor = 0xFFB88CFF.toInt(), dot = true, dotSize = 1.6f,
        outline = true, glow = true, rainbow = false, spin = false, pulse = false
    )
    fun tint(c: Long) = base.copy(color = c.toInt(), dotColor = c.toInt())
    return when (name) {
        "Violet Precision" -> base.copy(size = 8f, thickness = 1.5f, gap = 3f)
        "Mint Focus" -> tint(0xFF65E6C4).copy(size = 10f, gap = 5f)
        "Amber Classic" -> tint(0xFFFFD166).copy(size = 16f, thickness = 3f)
        "Pro Dot" -> tint(0xFF39FF14).copy(shape = "Dot", dotSize = 3f, glow = false)
        "Sniper Ring" -> tint(0xFFFF4D6D).copy(shape = "Cross+Circle", size = 14f, gap = 6f, thickness = 1.5f)
        "Rainbow Spin" -> base.copy(shape = "X-shape", rainbow = true, spin = true)
        else -> base
    }
}

fun Config.randomCrosshair(): Config {
    val c = Color.HSVToColor(floatArrayOf((0..359).random().toFloat(), 0.8f, 1f))
    return copy(
        shape = SHAPES.random(), size = (5..22).random().toFloat(),
        thickness = (1..5).random().toFloat(), gap = (0..10).random().toFloat(),
        rotation = listOf(0f, 0f, 45f).random(), color = c, dotColor = c,
        dot = listOf(true, false).random()
    )
}

class ConfigStore(context: Context) {
    private val prefs = context.getSharedPreferences("nebula", Context.MODE_PRIVATE)

    fun load(): Config = prefs.getString("config", null)?.let(Config::fromJson) ?: Config()
    fun save(config: Config) = prefs.edit().putString("config", config.toJson()).apply()

    fun loadSlot(slot: Int): Config? = prefs.getString("slot$slot", null)?.let(Config::fromJson)
    fun saveSlot(slot: Int, config: Config) = prefs.edit().putString("slot$slot", config.toJson()).apply()
    fun deleteSlot(slot: Int) = prefs.edit().remove("slot$slot").apply()
}
