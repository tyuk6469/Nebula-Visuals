package com.nebula.visuals

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings as SystemSettings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.graphics.luminance
import androidx.compose.foundation.horizontalScroll
import androidx.lifecycle.compose.LifecycleResumeEffect

private val Bg = Color(0xFF090711)
private val Panel = Color(0xFF151020)
private val Panel2 = Color(0xFF1D1630)
private val Muted = Color(0xFF9A91AC)
private val White = Color(0xFFF6F1FF)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { NebulaApp() }
    }
}

private enum class Page(val label: String, val icon: androidx.compose.ui.graphics.vector.ImageVector) {
    HOME("Overview", Icons.Default.Dashboard),
    CROSSHAIR("Crosshair", Icons.Default.CenterFocusStrong),
    EFFECTS("Effects", Icons.Default.Palette),
    HUD("HUD", Icons.Default.Widgets),
    PROFILES("Profiles", Icons.Default.Bookmark),
    SETTINGS("Settings", Icons.Default.Settings)
}

private typealias Update = (Config) -> Unit

@Composable
private fun NebulaApp() {
    val context = LocalContext.current
    val store = remember { ConfigStore(context) }
    var page by remember { mutableStateOf(Page.HOME) }
    var config by remember { mutableStateOf(store.load()) }

    // The overlay menu can change settings while the app is in the background.
    LifecycleResumeEffect(Unit) {
        config = store.load()
        onPauseOrDispose { }
    }

    val update: Update = { next ->
        config = next
        store.save(next)
        if (OverlayService.running) {
            context.startForegroundService(Intent(context, OverlayService::class.java))
        }
    }

    NebulaTheme(config) {
        val accent = MaterialTheme.colorScheme.primary
        Row(
            modifier = Modifier.fillMaxSize().background(Bg).padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(
                modifier = Modifier.width(160.dp).fillMaxHeight()
                    .clip(RoundedCornerShape(22.dp)).background(Panel)
                    .verticalScroll(rememberScrollState()).padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text("NEBULA", color = White, fontSize = 22.sp, fontWeight = FontWeight.Black)
                Text("VISUALS  •  0.3.0", color = accent, fontSize = 10.sp, letterSpacing = 2.sp)
                Spacer(Modifier.height(6.dp))
                Page.entries.forEach { item -> NavigationItem(item, page == item) { page = item } }
            }
            Box(Modifier.weight(1f).fillMaxHeight()) {
                when (page) {
                    Page.HOME -> Scrolling { HomePage(config, update) }
                    Page.CROSSHAIR -> CrosshairPage(config, update)
                    Page.EFFECTS -> Scrolling { EffectsPage(config, update) }
                    Page.HUD -> Scrolling { HudPage(config, update) }
                    Page.PROFILES -> Scrolling { ProfilesPage(config, store, update) }
                    Page.SETTINGS -> Scrolling { SettingsPage(config, update) }
                }
            }
        }
    }
}

@Composable
private fun NebulaTheme(config: Config, content: @Composable () -> Unit) {
    val accent = Color(config.accent)
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = accent,
            onPrimary = if (accent.luminance() > 0.5f) Color.Black else Color.White,
            background = Bg,
            surface = Panel,
            onBackground = White,
            onSurface = White
        ),
        content = content
    )
}

/** The full settings menu, shown on top of the game. */
@Composable
fun OverlayMenu(config: Config, store: ConfigStore, update: (Config) -> Unit, onClose: () -> Unit, onStop: () -> Unit) {
    var page by remember { mutableStateOf(Page.CROSSHAIR) }
    NebulaTheme(config) {
        Surface(color = Bg.copy(alpha = 0.95f), contentColor = White, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxSize()) {
            Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("NEBULA", fontWeight = FontWeight.Black, fontSize = 18.sp, modifier = Modifier.weight(1f))
                    TextButton(onClick = onStop) { Text("Stop") }
                    TextButton(onClick = onClose) { Text("✕ Close") }
                }
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Page.entries.filter { it != Page.HOME }.forEach { item ->
                        FilterChip(selected = page == item, onClick = { page = item }, label = { Text(item.label) })
                    }
                }
                Box(Modifier.weight(1f).fillMaxWidth()) {
                    key(page) {
                        Scrolling {
                            when (page) {
                                Page.CROSSHAIR, Page.HOME -> CrosshairControls(config, update)
                                Page.EFFECTS -> EffectsPage(config, update)
                                Page.HUD -> HudPage(config, update)
                                Page.PROFILES -> ProfilesPage(config, store, update)
                                Page.SETTINGS -> SettingsPage(config, update)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Scrolling(content: @Composable ColumnScope.() -> Unit) {
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        content = content
    )
}

@Composable
private fun NavigationItem(item: Page, active: Boolean, onClick: () -> Unit) {
    val accent = MaterialTheme.colorScheme.primary
    Surface(onClick = onClick, color = if (active) Panel2 else Color.Transparent, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(horizontal = 10.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(item.icon, null, tint = if (active) accent else Muted, modifier = Modifier.size(17.dp))
            Spacer(Modifier.width(9.dp))
            Text(item.label, color = if (active) White else Muted, fontSize = 13.sp)
        }
    }
}

@Composable
private fun Section(title: String, content: @Composable ColumnScope.() -> Unit) {
    Surface(color = Panel, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(title, color = Muted, fontSize = 10.sp, letterSpacing = 1.sp)
            content()
        }
    }
}

@Composable
private fun HomePage(config: Config, update: Update) {
    OverlayCard()
    Section("QUICK MODULES") {
        ToggleRow("Crosshair", config.crosshair) { update(config.copy(crosshair = it)) }
        ToggleRow("Screen frame", config.frame) { update(config.copy(frame = it)) }
        ToggleRow("Info island", config.island) { update(config.copy(island = it)) }
        ChoiceRow("Particles", PARTICLES, config.particles) { update(config.copy(particles = it)) }
    }
}

@Composable
private fun OverlayCard() {
    val context = LocalContext.current
    var running by remember { mutableStateOf(OverlayService.running) }
    var allowed by remember { mutableStateOf(SystemSettings.canDrawOverlays(context)) }
    LifecycleResumeEffect(Unit) {
        running = OverlayService.running
        allowed = SystemSettings.canDrawOverlays(context)
        onPauseOrDispose { }
    }
    val askNotifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}

    Surface(color = Panel, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Overlay", color = White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                Text(
                    if (allowed) "Draws NEBULA visuals on top of other apps"
                    else "Android needs your permission to draw over other apps",
                    color = Muted, fontSize = 11.sp
                )
            }
            Button(onClick = {
                val service = Intent(context, OverlayService::class.java)
                when {
                    !allowed -> context.startActivity(
                        Intent(
                            SystemSettings.ACTION_MANAGE_OVERLAY_PERMISSION,
                            Uri.parse("package:" + context.packageName)
                        )
                    )
                    running -> {
                        context.stopService(service)
                        running = false
                    }
                    else -> {
                        if (Build.VERSION.SDK_INT >= 33) {
                            askNotifications.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                        }
                        context.startForegroundService(service)
                        running = true
                    }
                }
            }) { Text(if (!allowed) "Allow" else if (running) "Stop" else "Start") }
        }
    }
}

@Composable
private fun CrosshairPage(config: Config, update: Update) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Column(Modifier.weight(0.8f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            var light by remember { mutableStateOf(false) }
            Box(
                Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(16.dp))
                    .background(if (light) Color(0xFFB9C4CF) else Color(0xFF24202D)),
                contentAlignment = Alignment.Center
            ) {
                AndroidView(
                    factory = { CrosshairView(it) },
                    update = { it.config = config },
                    modifier = Modifier.size(200.dp)
                )
            }
            ToggleRow("Light background", light) { light = it }
            Button(onClick = { update(config.randomCrosshair()) }, modifier = Modifier.fillMaxWidth()) { Text("Random") }
        }
        Column(
            Modifier.weight(1.2f).fillMaxHeight().verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CrosshairControls(config, update)
        }
    }
}

@Composable
private fun CrosshairControls(config: Config, update: Update) {
    Section("SHAPE") {
        ToggleRow("Show crosshair", config.crosshair) { update(config.copy(crosshair = it)) }
        ChoiceRow("Shape", SHAPES, config.shape) { update(config.copy(shape = it)) }
        SliderSetting("Size", config.size, 2f..40f) { update(config.copy(size = it)) }
        SliderSetting("Thickness", config.thickness, 0.5f..10f) { update(config.copy(thickness = it)) }
        SliderSetting("Gap", config.gap, 0f..30f) { update(config.copy(gap = it)) }
        SliderSetting("Rotation", config.rotation, 0f..360f) { update(config.copy(rotation = it)) }
        SliderSetting("Opacity", config.opacity, 0.1f..1f) { update(config.copy(opacity = it)) }
    }
    Section("COLOUR") {
        ColorPicker("Lines", config.color) { update(config.copy(color = it)) }
        ToggleRow("Center dot", config.dot) { update(config.copy(dot = it)) }
        SliderSetting("Dot size", config.dotSize, 0.5f..10f) { update(config.copy(dotSize = it)) }
        ColorPicker("Dot", config.dotColor) { update(config.copy(dotColor = it)) }
    }
    Section("OUTLINE AND GLOW") {
        ToggleRow("Dark outline", config.outline) { update(config.copy(outline = it)) }
        SliderSetting("Outline width", config.outlineWidth, 0.5f..4f) { update(config.copy(outlineWidth = it)) }
        ToggleRow("Neon glow", config.glow) { update(config.copy(glow = it)) }
        SliderSetting("Glow strength", config.glowStrength, 0.2f..2.5f) { update(config.copy(glowStrength = it)) }
    }
    Section("ANIMATION") {
        ToggleRow("Rainbow", config.rainbow) { update(config.copy(rainbow = it)) }
        ToggleRow("Spin", config.spin) { update(config.copy(spin = it)) }
        ToggleRow("Pulse", config.pulse) { update(config.copy(pulse = it)) }
        SliderSetting("Speed", config.speed, 0.2f..3f) { update(config.copy(speed = it)) }
    }
    Section("POSITION CALIBRATION") {
        SliderSetting("Horizontal", config.offsetX, -100f..100f) { update(config.copy(offsetX = it)) }
        SliderSetting("Vertical", config.offsetY, -100f..100f) { update(config.copy(offsetY = it)) }
        TextButton(onClick = { update(config.copy(offsetX = 0f, offsetY = 0f)) }) { Text("Back to center") }
    }
    Button(onClick = { update(config.randomCrosshair()) }, modifier = Modifier.fillMaxWidth()) { Text("Random crosshair") }
}

@Composable
private fun EffectsPage(config: Config, update: Update) {
    Section("SCREEN FRAME") {
        ToggleRow("Show frame", config.frame) { update(config.copy(frame = it)) }
        ChoiceRow("Style", FRAMES, config.frameShape) { update(config.copy(frameShape = it)) }
        ColorPicker("Frame colour", config.frameColor) { update(config.copy(frameColor = it)) }
        SliderSetting("Width", config.frameWidth, 2f..30f) { update(config.copy(frameWidth = it)) }
        SliderSetting("Opacity", config.frameOpacity, 0.1f..1f) { update(config.copy(frameOpacity = it)) }
        ToggleRow("Rainbow", config.frameRainbow) { update(config.copy(frameRainbow = it)) }
        ToggleRow("Pulse", config.framePulse) { update(config.copy(framePulse = it)) }
    }
    Section("COLOUR FILTER (LIGHT OVERLAY TINT)") {
        SliderSetting("Strength", config.tint, 0f..0.3f) { update(config.copy(tint = it)) }
        ColorPicker("Tint colour", config.tintColor) { update(config.copy(tintColor = it)) }
        SliderSetting("Vignette", config.vignette, 0f..0.8f) { update(config.copy(vignette = it)) }
    }
    Section("PARTICLES") {
        ChoiceRow("Type", PARTICLES, config.particles) { update(config.copy(particles = it)) }
        SliderSetting("Amount", config.particleCount, 5f..120f) { update(config.copy(particleCount = it)) }
        ColorPicker("Particle colour", config.particleColor) { update(config.copy(particleColor = it)) }
    }
}

@Composable
private fun HudPage(config: Config, update: Update) {
    Section("INFO ISLAND") {
        ToggleRow("Show island", config.island) { update(config.copy(island = it)) }
        OutlinedTextField(
            value = config.nickname,
            onValueChange = { update(config.copy(nickname = it.take(16))) },
            label = { Text("Nickname") }, singleLine = true, modifier = Modifier.fillMaxWidth()
        )
        ChoiceRow("Position", POSITIONS, config.islandPosition) { update(config.copy(islandPosition = it)) }
        SliderSetting("Scale", config.islandScale, 0.7f..1.6f) { update(config.copy(islandScale = it)) }
        SliderSetting("Opacity", config.islandOpacity, 0.3f..1f) { update(config.copy(islandOpacity = it)) }
        ToggleRow("Clock", config.clock) { update(config.copy(clock = it)) }
        ToggleRow("Seconds", config.seconds) { update(config.copy(seconds = it)) }
        ToggleRow("Battery", config.battery) { update(config.copy(battery = it)) }
        ToggleRow("Battery temperature", config.temperature) { update(config.copy(temperature = it)) }
        ToggleRow("Session timer", config.session) { update(config.copy(session = it)) }
        ToggleRow("Free RAM", config.ram) { update(config.copy(ram = it)) }
    }
    Section("BREAK REMINDER (0 = OFF)") {
        SliderSetting("Every, minutes", config.breakMinutes, 0f..120f) { update(config.copy(breakMinutes = it)) }
    }
    Section("MENU BUTTON") {
        SliderSetting("Size", config.buttonSize, 30f..70f) { update(config.copy(buttonSize = it)) }
        SliderSetting("Opacity", config.buttonOpacity, 0.2f..1f) { update(config.copy(buttonOpacity = it)) }
    }
}

@Composable
private fun ProfilesPage(config: Config, store: ConfigStore, update: Update) {
    var version by remember { mutableIntStateOf(0) }
    var message by remember { mutableStateOf("") }
    val clipboard = LocalClipboardManager.current

    Section("CROSSHAIR PRESETS") {
        ChoiceRow("Tap to apply", PRESETS, "") { update(config.withPreset(it)) }
    }
    Section("MY PROFILES") {
        for (slot in 1..5) {
            val saved = remember(version, slot) { store.loadSlot(slot) }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Slot $slot: " + (saved?.let { "${it.shape}, ${it.particles.lowercase()} particles" } ?: "empty"),
                    color = White, fontSize = 12.sp, modifier = Modifier.weight(1f)
                )
                TextButton(onClick = { store.saveSlot(slot, config); version++ }) { Text("Save") }
                TextButton(onClick = { saved?.let(update) }, enabled = saved != null) { Text("Load") }
                TextButton(onClick = { store.deleteSlot(slot); version++ }, enabled = saved != null) { Text("Delete") }
            }
        }
    }
    Section("SHARE WITH FRIENDS") {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = {
                clipboard.setText(AnnotatedString(config.toJson()))
                message = "Code copied"
            }) { Text("Copy my code") }
            Button(onClick = {
                val imported = clipboard.getText()?.text?.let(Config::fromJson)
                if (imported != null) update(imported)
                message = if (imported != null) "Settings imported" else "No valid code in clipboard"
            }) { Text("Paste code") }
        }
        Text(message, color = Muted, fontSize = 11.sp)
    }
}

@Composable
private fun SettingsPage(config: Config, update: Update) {
    Section("APP THEME") {
        ColorPicker("Accent colour", config.accent) { update(config.copy(accent = it)) }
    }
    Section("RESET") {
        Button(onClick = { update(Config()) }) { Text("Reset everything") }
        Text("Saved profile slots are kept.", color = Muted, fontSize = 11.sp)
    }
    Section("ABOUT") {
        Text("NEBULA VISUALS 0.3.0. No root. It does not read or modify Standoff 2 files, memory, network traffic or game state.", color = Muted, fontSize = 11.sp)
    }
}

@Composable
private fun ChoiceRow(label: String, options: List<String>, selected: String, onSelect: (String) -> Unit) {
    Column {
        Text(label, color = White, fontSize = 12.sp)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(7.dp)) {
            options.forEach { option ->
                FilterChip(selected = option == selected, onClick = { onSelect(option) }, label = { Text(option, fontSize = 11.sp) })
            }
        }
    }
}

private val SWATCHES = listOf(
    0xFFB88CFF, 0xFF65E6C4, 0xFFFFD166, 0xFFFF6B8A, 0xFFFFFFFF,
    0xFF39FF14, 0xFF00E5FF, 0xFFFF2D2D, 0xFFFF7A00, 0xFFFF4FD8
).map { it.toInt() }

/** Swatches plus hue, saturation and brightness sliders. */
@Composable
private fun ColorPicker(label: String, value: Int, onChange: (Int) -> Unit) {
    var open by remember { mutableStateOf(false) }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = White, fontSize = 12.sp, modifier = Modifier.weight(1f))
        Box(Modifier.size(24.dp).clip(CircleShape).background(Color(value)).border(1.dp, White, CircleShape))
        TextButton(onClick = { open = !open }) { Text(if (open) "Close" else "Change") }
    }
    if (open) {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            SWATCHES.forEach { swatch ->
                Surface(onClick = { onChange(swatch) }, color = Color(swatch), shape = CircleShape, modifier = Modifier.size(28.dp)) {}
            }
        }
        // Kept separately so hue is not lost when saturation or brightness reaches zero.
        val hsv = remember { FloatArray(3).also { android.graphics.Color.colorToHSV(value, it) } }
        if (android.graphics.Color.HSVToColor(hsv) != value) android.graphics.Color.colorToHSV(value, hsv)
        fun set(index: Int, v: Float) {
            hsv[index] = v
            onChange(android.graphics.Color.HSVToColor(hsv))
        }
        SliderSetting("Hue", hsv[0], 0f..359f) { set(0, it) }
        SliderSetting("Saturation", hsv[1], 0f..1f) { set(1, it) }
        SliderSetting("Brightness", hsv[2], 0f..1f) { set(2, it) }
    }
}

@Composable
private fun SliderSetting(label: String, value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, color = White, fontSize = 12.sp, modifier = Modifier.weight(1f))
            Text(String.format("%.1f", value), color = MaterialTheme.colorScheme.primary, fontSize = 11.sp)
        }
        Slider(value = value, onValueChange = onChange, valueRange = range)
    }
}

@Composable
private fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = White, fontSize = 12.sp, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

