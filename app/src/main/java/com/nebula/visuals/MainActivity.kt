package com.nebula.visuals

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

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
    var page by remember { mutableStateOf(Page.HOME) }
    var reticleSize by remember { mutableFloatStateOf(22f) }
    var thickness by remember { mutableFloatStateOf(2f) }
    var gap by remember { mutableFloatStateOf(5f) }
    var opacity by remember { mutableFloatStateOf(1f) }
    var selectedColor by remember { mutableStateOf(Color(0xFFB88CFF)) }
    var selectedPreset by remember { mutableStateOf("Vibrant") }
    var showDot by remember { mutableStateOf(true) }
    var outline by remember { mutableStateOf(true) }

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
                    Page.HOME -> HomePage(selectedPreset)
                    Page.CROSSHAIR -> CrosshairPage(
                        reticleSize, { reticleSize = it },
                        thickness, { thickness = it },
                        gap, { gap = it },
                        opacity, { opacity = it },
                        selectedColor, { selectedColor = it },
                        showDot, { showDot = it },
                        outline, { outline = it }
                    )
                    Page.COLORS -> ColorPage(selectedPreset) { selectedPreset = it }
                    Page.PRESETS -> PresetPage(selectedPreset) { selectedPreset = it }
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
private fun HomePage(preset: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        InfoCard("PROFILE", "Default", "Local configuration", Modifier.weight(1f))
        InfoCard("COLOR PRESET", preset, "Preview filter selection", Modifier.weight(1f))
        InfoCard("ROOT ACCESS", "Not needed", "Standard Android APIs", Modifier.weight(1f))
    }
    Surface(color = Panel, shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Welcome to NEBULA", color = White, fontSize = 19.sp, fontWeight = FontWeight.Bold)
            Text("Your visual workspace is ready. Start in Crosshair to customise a reticle preview, or open Color lab to compare display styles.", color = Muted, fontSize = 13.sp)
            Text("This first milestone is the interface and local visual editor. Overlay support and device-level display options need separate compatibility testing.", color = Muted, fontSize = 11.sp)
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
private fun CrosshairPage(
    reticleSize: Float, onSize: (Float) -> Unit,
    thickness: Float, onThickness: (Float) -> Unit,
    gap: Float, onGap: (Float) -> Unit,
    opacity: Float, onOpacity: (Float) -> Unit,
    color: Color, onColor: (Color) -> Unit,
    dot: Boolean, onDot: (Boolean) -> Unit,
    outline: Boolean, onOutline: (Boolean) -> Unit
) {
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(color = Panel, shape = RoundedCornerShape(18.dp), modifier = Modifier.weight(1.1f).heightIn(min = 260.dp)) {
            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                Text("LIVE RETICLE PREVIEW", color = Muted, fontSize = 10.sp, letterSpacing = 1.sp)
                Box(Modifier.fillMaxWidth().weight(1f).clip(RoundedCornerShape(12.dp)).background(Color(0xFF24202D)), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.size(150.dp)) {
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val arm = reticleSize.coerceIn(8f, 48f)
                        val stroke = thickness.coerceIn(1f, 6f)
                        val gapPx = gap.coerceIn(0f, 18f)
                        val c = color.copy(alpha = opacity.coerceIn(0.2f, 1f))
                        val lines = listOf(
                            Offset(center.x, center.y - gapPx - arm) to Offset(center.x, center.y - gapPx),
                            Offset(center.x, center.y + gapPx) to Offset(center.x, center.y + gapPx + arm),
                            Offset(center.x - gapPx - arm, center.y) to Offset(center.x - gapPx, center.y),
                            Offset(center.x + gapPx, center.y) to Offset(center.x + gapPx + arm, center.y)
                        )
                        lines.forEach { (a, b) ->
                            if (outline) drawLine(Color.Black.copy(alpha = c.alpha), a, b, strokeWidth = stroke + 2.5f, cap = StrokeCap.Round)
                            drawLine(c, a, b, strokeWidth = stroke, cap = StrokeCap.Round)
                        }
                        if (dot) drawCircle(c, radius = stroke * 0.8f, center = center)
                    }
                }
            }
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Surface(color = Panel, shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SliderSetting("Size", size, 8f..48f, onSize)
                    SliderSetting("Thickness", thickness, 1f..6f, onThickness)
                    SliderSetting("Gap", gap, 0f..18f, onGap)
                    SliderSetting("Opacity", opacity, 0.2f..1f, onOpacity)
                }
            }
            Surface(color = Panel, shape = RoundedCornerShape(18.dp)) {
                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("RETICLE OPTIONS", color = Muted, fontSize = 10.sp)
                    ToggleRow("Center dot", dot, onDot)
                    ToggleRow("Dark outline", outline, onOutline)
                    Text("Colour", color = Muted, fontSize = 11.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        listOf(Color(0xFFB88CFF), Color(0xFF65E6C4), Color(0xFFFFD166), Color(0xFFFF6B8A), Color.White).forEach { swatch ->
                            Surface(
                                onClick = { onColor(swatch) },
                                color = swatch,
                                shape = CircleShape,
                                modifier = Modifier.size(27.dp).then(if (swatch == color) Modifier.border(2.dp, White, CircleShape) else Modifier)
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
    val presets = listOf("Natural", "Vibrant", "Cinematic", "Competitive", "Ultra Contrast")
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        presets.forEachIndexed { index, name ->
            Surface(onClick = { onSelect(name) }, color = if (selected == name) Panel2 else Panel, shape = RoundedCornerShape(15.dp), modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(15.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(34.dp).clip(RoundedCornerShape(9.dp)).background(listOf(Color(0xFF789B8B), Color(0xFFB27CFF), Color(0xFFDC9D78), Color(0xFF69B5D9), Color(0xFFE9E2FF))[index]))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(name, color = White, fontWeight = FontWeight.SemiBold)
                        Text("In-app preview style", color = Muted, fontSize = 10.sp)
                    }
                    if (selected == name) Icon(Icons.Default.CheckCircle, null, tint = Purple)
                }
            }
        }
        Text("These presets currently style previews inside NEBULA. They do not promise to recolour Standoff 2 itself.", color = Muted, fontSize = 11.sp)
    }
}

@Composable
private fun PresetPage(selected: String, onSelect: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        listOf("Nebula Default", "Violet Precision", "Mint Focus", "Amber Classic").forEach { name ->
            Surface(onClick = { onSelect(name) }, color = Panel, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Bookmark, null, tint = Purple)
                    Spacer(Modifier.width(12.dp))
                    Text(name, color = White, modifier = Modifier.weight(1f))
                    if (selected == name) Icon(Icons.Default.Check, null, tint = Purple)
                }
            }
        }
        Text("Preset selection is local to this prototype. Export/import and persistent profiles will be added in a later milestone.", color = Muted, fontSize = 11.sp)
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
            Text("Overlay permission is not requested in this initial UI milestone. A later overlay implementation will use Android's standard user-controlled permission flow.", color = Muted, fontSize = 11.sp)
        }
    }
}
