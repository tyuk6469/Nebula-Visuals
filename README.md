# NEBULA VISUALS

A landscape-first Android visual companion prototype with a dark purple gaming UI.

## Stack
- Kotlin
- Jetpack Compose
- Android Gradle Plugin 8.10.1
- Minimum Android 8.0 (API 26)
- No root access required

## Current milestone
- Main navigation and dashboard
- Interactive crosshair editor with live preview
- Reticle size, thickness, gap, opacity, dot, outline and colour controls
- Five visual preview presets
- Preset selection screen
- Settings and privacy notes

## Important limitations
This project does not modify Standoff 2, inspect game memory, inject code, automate gameplay, reveal hidden players, or alter game assets. The colour presets currently affect only in-app previews. Any future overlay will use standard Android user-granted permissions and will be tested for compatibility. Android may restrict overlays in immersive/full-screen games.

## Build
Open the project in Android Studio with JDK 17 and Android SDK 35, then build the `:app` debug variant.
