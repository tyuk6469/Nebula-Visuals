package com.nebula.visuals

import android.content.Context

data class Config(
    val size: Float = 12f,
    val thickness: Float = 2f,
    val gap: Float = 4f,
    val opacity: Float = 1f,
    val color: Int = 0xFFB88CFF.toInt(),
    val dot: Boolean = true,
    val outline: Boolean = true,
    val glow: Boolean = true,
    val crosshair: Boolean = true,
    val frame: Boolean = false,
    val island: Boolean = true,
    val style: String = "Vibrant",
    val preset: String = "Nebula Default"
)

val STYLES = linkedMapOf(
    "Natural" to 0xFF789B8B.toInt(),
    "Vibrant" to 0xFFB27CFF.toInt(),
    "Cinematic" to 0xFFDC9D78.toInt(),
    "Competitive" to 0xFF69B5D9.toInt(),
    "Ultra Contrast" to 0xFFE9E2FF.toInt()
)

val PRESETS = listOf("Nebula Default", "Violet Precision", "Mint Focus", "Amber Classic")

/** Changes only the crosshair look; HUD toggles and colour style stay as they are. */
fun Config.withPreset(name: String): Config {
    val (s, t, g) = when (name) {
        "Violet Precision" -> Triple(8f, 1.5f, 3f)
        "Mint Focus" -> Triple(10f, 2f, 5f)
        "Amber Classic" -> Triple(16f, 3f, 4f)
        else -> Triple(12f, 2f, 4f)
    }
    val c = when (name) {
        "Mint Focus" -> 0xFF65E6C4.toInt()
        "Amber Classic" -> 0xFFFFD166.toInt()
        else -> 0xFFB88CFF.toInt()
    }
    return copy(size = s, thickness = t, gap = g, color = c, preset = name)
}

class ConfigStore(context: Context) {
    private val prefs = context.getSharedPreferences("nebula", Context.MODE_PRIVATE)

    fun load(): Config {
        val d = Config()
        return Config(
            size = prefs.getFloat("size", d.size).coerceIn(4f, 30f),
            thickness = prefs.getFloat("thickness", d.thickness).coerceIn(1f, 6f),
            gap = prefs.getFloat("gap", d.gap).coerceIn(0f, 18f),
            opacity = prefs.getFloat("opacity", d.opacity).coerceIn(0.2f, 1f),
            color = prefs.getInt("color", d.color),
            dot = prefs.getBoolean("dot", d.dot),
            outline = prefs.getBoolean("outline", d.outline),
            glow = prefs.getBoolean("glow", d.glow),
            crosshair = prefs.getBoolean("crosshair", d.crosshair),
            frame = prefs.getBoolean("frame", d.frame),
            island = prefs.getBoolean("island", d.island),
            style = prefs.getString("style", d.style) ?: d.style,
            preset = prefs.getString("preset", d.preset) ?: d.preset
        )
    }

    fun save(c: Config) {
        prefs.edit()
            .putFloat("size", c.size).putFloat("thickness", c.thickness)
            .putFloat("gap", c.gap).putFloat("opacity", c.opacity)
            .putInt("color", c.color).putBoolean("dot", c.dot)
            .putBoolean("outline", c.outline).putBoolean("glow", c.glow)
            .putBoolean("crosshair", c.crosshair).putBoolean("frame", c.frame)
            .putBoolean("island", c.island).putString("style", c.style)
            .putString("preset", c.preset)
            .apply()
    }
}
