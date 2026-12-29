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
import androidx.lifecycle.compose.LifecycleResumeEffect

private val Bg = Color(0xFF090711)
private val Panel = Color(0xFF151020)
private val Panel2 = Color(0xFF1D1630)
private val Purple = Color(0xFF9B6DFF)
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
    COLORS("Color lab", Icons.Default.Palette),
    PRESETS("Presets", Icons.Default.Tune),
    SETTINGS("Settings", Icons.Default.Settings)
}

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

    fun update(next: Config) {
        config = next
        store.save(next)
        if (OverlayService.running) {
            context.startForegroundService(Intent(context, OverlayService::class.java))
        }
    }

    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Purple,
            background = Bg,
            surface = Panel,
            onBackground = White,
            onSurface = White
        )
    ) {
        Row(
            modifier = Modifier.fillMaxSize().background(Bg).padding(14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Column(
                modifier = Modifier.width(190.dp).fillMaxHeight()
                    .clip(RoundedCornerShape(22.dp)).background(Panel).padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Text("NEBULA", color = White, fontSize = 23.sp, fontWeight = FontWeight.Black)
                Text("VISUALS  •  0.1.0", color = Purple, fontSize = 10.sp, letterSpacing = 2.sp)
                Spacer(Modifier.height(14.dp))
                Page.entries.forEach { item ->
                    NavigationItem(item, page == item) { page = item }
                }
                Spacer(Modifier.weight(1f))
                Text("NO ROOT REQUIRED", color = Muted, fontSize = 10.sp, letterSpacing = 1.sp)
                Text("Visual companion prototype", color = Muted, fontSize = 10.sp)
            }

            Column(
                modifier = Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(page.label, color = White, fontSize = 25.sp, fontWeight = FontWeight.Bold)
                        Text("Personalise your visual setup", color = Muted, fontSize = 12.sp)
                    }
                    Surface(color = Panel2, shape = CircleShape) {
                        Text("●  LOCAL PROFILE", color = Color(0xFFBDA1FF), modifier = Modifier.padding(horizontal = 13.dp, vertical = 8.dp), fontSize = 10.sp)
                    }
                }

                when (page) {
                    Page.HOME -> HomePage(config, ::update)
                    Page.CROSSHAIR -> CrosshairPage(config, ::update)
                    Page.COLORS -> ColorPage(config.style) { update(config.copy(style = it)) }
                    Page.PRESETS -> PresetPage(config.preset) { update(config.withPreset(it)) }
                    Page.SETTINGS -> SettingsPage()
                }
            }
        }
    }
}

@Composable
private fun NavigationItem(item: Page, active: Boolean, onClick: () -> Unit) {
    val bg = if (active) Panel2 else Color.Transparent
    val fg = if (active) White else Muted
    Surface(onClick = onClick, color = bg, shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
        Row(Modifier.padding(horizontal = 11.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(item.icon, null, tint = if (active) Purple else Muted, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(10.dp))
            Text(item.label, color = fg, fontSize = 13.sp, fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal)
        }
    }
}

@Composable
private fun HomePage(config: Config, update: (Config) -> Unit) {
    OverlayCard()
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        ModuleCard("Crosshair", config.crosshair, Modifier.weight(1f)) { update(config.copy(crosshair = it)) }
        ModuleCard("Neon glow", config.glow, Modifier.weight(1f)) { update(config.copy(glow = it)) }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        ModuleCard("Screen frame", config.frame, Modifier.weight(1f)) { update(config.copy(frame = it)) }
        ModuleCard("Info island", config.island, Modifier.weight(1f)) { update(config.copy(island = it)) }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        InfoCard("PRESET", config.preset, "Crosshair preset", Modifier.weight(1f))
        InfoCard("FRAME STYLE", config.style, "Set in Color lab", Modifier.weight(1f))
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
private fun ModuleCard(name: String, enabled: Boolean, modifier: Modifier, onChange: (Boolean) -> Unit) {
    Surface(
        onClick = { onChange(!enabled) },
        color = if (enabled) Panel2 else Panel,
        shape = RoundedCornerShape(16.dp),
        modifier = modifier
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(name, color = if (enabled) White else Muted, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
            Switch(checked = enabled, onCheckedChange = onChange)
        }
    }
}

@Composable
private fun InfoCard(title: String, value: String, subtitle: String, modifier: Modifier = Modifier) {
    Surface(color = Panel, shape = RoundedCornerShape(16.dp), modifier = modifier) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(title, color = Muted, fontSize = 9.sp, letterSpacing = 1.sp)
            Text(value, color = White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Text(subtitle, color = Muted, fontSize = 10.sp)
        }
    }
}

@Composable
private fun CrosshairPage(config: Config, update: (Config) -> Unit) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(color = Panel, shape = RoundedCornerShape(18.dp), modifier = Modifier.weight(1.1f)) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("LIVE RETICLE PREVIEW", color = Muted, fontSize = 10.sp, letterSpacing = 1.sp)
                Box(Modifier.fillMaxWidth().height(220.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFF24202D)), contentAlignment = Alignment.Center) {
                    AndroidView(
                        factory = { CrosshairView(it) },
                        update = { it.config = config },
                        modifier = Modifier.size(150.dp)
                    )
                }
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(color = Panel, shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SliderSetting("Size", config.size, 4f..30f) { update(config.copy(size = it)) }
                    SliderSetting("Thickness", config.thickness, 1f..6f) { update(config.copy(thickness = it)) }
                    SliderSetting("Gap", config.gap, 0f..18f) { update(config.copy(gap = it)) }
                    SliderSetting("Opacity", config.opacity, 0.2f..1f) { update(config.copy(opacity = it)) }
                }
            }
            Surface(color = Panel, shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("RETICLE OPTIONS", color = Muted, fontSize = 10.sp)
                    ToggleRow("Center dot", config.dot) { update(config.copy(dot = it)) }
                    ToggleRow("Dark outline", config.outline) { update(config.copy(outline = it)) }
                    ToggleRow("Neon glow", config.glow) { update(config.copy(glow = it)) }
                    Text("Colour", color = Muted, fontSize = 11.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        listOf(Color(0xFFB88CFF), Color(0xFF65E6C4), Color(0xFFFFD166), Color(0xFFFF6B8A), Color.White).forEach { swatch ->
                            val argb = swatch.toArgb()
                            Surface(
                                onClick = { update(config.copy(color = argb)) },
                                color = swatch,
                                shape = CircleShape,
                                modifier = Modifier.size(27.dp).then(if (argb == config.color) Modifier.border(2.dp, White, CircleShape) else Modifier)
                            ) {}
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SliderSetting(label: String, value: Float, range: ClosedFloatingPointRange<Float>, onChange: (Float) -> Unit) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, color = White, fontSize = 12.sp, modifier = Modifier.weight(1f))
            Text(String.format("%.1f", value), color = Purple, fontSize = 11.sp)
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

@Composable
private fun ColorPage(selected: String, onSelect: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        STYLES.forEach { (name, argb) ->
            Surface(onClick = { onSelect(name) }, color = if (selected == name) Panel2 else Panel, shape = RoundedCornerShape(15.dp), modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(34.dp).clip(RoundedCornerShape(9.dp)).background(Color(argb)))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(name, color = White, fontWeight = FontWeight.SemiBold)
                        Text("Screen frame colour", color = Muted, fontSize = 10.sp)
                    }
                    if (selected == name) Icon(Icons.Default.CheckCircle, null, tint = Purple)
                }
            }
        }
        Text("A style sets the colour of the overlay screen frame. It does not recolour Standoff 2 itself.", color = Muted, fontSize = 11.sp)
    }
}

@Composable
private fun PresetPage(selected: String, onSelect: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        PRESETS.forEach { name ->
            Surface(onClick = { onSelect(name) }, color = Panel, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Bookmark, null, tint = Purple)
                    Spacer(Modifier.width(12.dp))
                    Text(name, color = White, modifier = Modifier.weight(1f))
                    if (selected == name) Icon(Icons.Default.Check, null, tint = Purple)
                }
            }
        }
        Text("A preset changes the crosshair and is saved on this device. Export/import will come later.", color = Muted, fontSize = 11.sp)
    }
}

@Composable
private fun SettingsPage() {
    Surface(color = Panel, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Application", color = White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
            Text("NEBULA VISUALS 0.1.0", color = Purple, fontSize = 12.sp)
            Text("Designed for Android without root access. The app does not read or modify Standoff 2 files, memory, network traffic, or game state.", color = Muted, fontSize = 12.sp)
            HorizontalDivider(color = Panel2)
            Text("The overlay uses Android's own permission. Stop it from Overview, the floating menu or the notification.", color = Muted, fontSize = 11.sp)
        }
    }
}
