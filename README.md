# NEBULA VISUALS

**NEBULA VISUALS** is an Android visual-customisation companion prototype with a landscape-first interface, a dark purple design system and a focus on configurable visual tools. The project is currently an early UI milestone, not a finished game modification or a complete overlay utility.

Repository: https://github.com/tyuk6469/Nebula-Visuals

## Project at a glance

| Property | Current decision |
| --- | --- |
| App name | NEBULA VISUALS |
| Android application ID | `com.nebula.visuals` |
| Primary language | Kotlin |
| UI framework | Jetpack Compose + Material 3 |
| Orientation | Landscape |
| Minimum Android version | Android 8.0 (API 26) |
| Compile SDK | 35 |
| Target SDK | 35 |
| Java bytecode target | 17 |
| Root | Not required; root-dependent features are out of scope |
| Main visual identity | Near-black surfaces, violet accents, rounded panels |
| Current version | 0.1.0 (prototype) |

The initial target is a modern Android phone, with compatibility and performance to be verified on real devices. Do not assume that every feature works on every Android version or inside every full-screen game.

## Vision

The goal is to build a polished, reliable Android companion that lets a user configure permitted visual utilities and keep their preferences organised. The interface should feel like a dedicated gaming utility rather than a generic settings screen.

The project values, in order:

1. Correctness and stability.
2. Clear separation between working features, previews and planned features.
3. Compatibility with ordinary Android devices without root.
4. A consistent, high-quality user experience.
5. Performance and maintainable code.

Do not sacrifice correctness for a quick implementation. A feature should not be presented as complete until its behaviour has been implemented and verified.

## Current implementation

The current codebase contains a single-activity Jetpack Compose application.

### Navigation and dashboard
- Landscape activity with a persistent left navigation rail.
- Overview, Crosshair, Color lab, Presets and Settings sections.
- Dark visual theme with violet accent colour.
- Overview cards showing the selected local preset and prototype status.

### Crosshair editor
- Canvas-based reticle preview.
- Adjustable size, thickness, gap and opacity.
- Optional centre dot and dark outline.
- Five selectable reticle colours.
- Controls update the preview immediately.

**Important:** this is currently an in-app preview. It is not yet a floating crosshair above another application and is not guaranteed to appear over Standoff 2.

### Color lab
The current UI offers five named preview styles:
- Natural
- Vibrant
- Cinematic
- Competitive
- Ultra Contrast

At this milestone these are selectable labels and preview choices inside NEBULA. They do not change the actual rendering pipeline or colour output of Standoff 2.

### Presets
The prototype includes four selectable preset names:
- Nebula Default
- Violet Precision
- Mint Focus
- Amber Classic

Selection is currently held in Compose state. Durable storage, multiple editable profiles, import and export are not implemented yet.

### Settings
The settings screen currently explains the app's non-root approach and the status of overlay support. The first UI milestone does not request overlay permission.

## Overlay milestone (not yet built or device-tested)

- Settings are saved on the device; presets change the crosshair.
- Optional overlay: glowing crosshair, screen frame, clock and battery island, draggable menu button.
- Non-touch overlay windows use 0.8 opacity so Android 12+ lets touches pass through.
- The sections above describing no overlay and no persistence refer to the previous milestone.

## Version 0.2.0

Eight reticle shapes with colour picker, animation and position calibration; screen frame, tint, vignette and particles; configurable info island and menu button; five profile slots; share codes; accent theme.

## Version 0.3.0

The full settings menu opens over the game. All non-touch visuals share one overlay window, because stacked windows exceeded Android's obscuring opacity limit and blocked touches.

## Planned development direction

The following are goals, not claims about existing functionality. Implement them in small, testable milestones.

### 1. Stable configuration system
- Create a typed model for crosshair settings and visual preset settings.
- Add validation and sensible default values.
- Persist settings locally using DataStore or another appropriate Android storage solution.
- Support create, rename, duplicate, reset and delete for user profiles.
- Add import/export with a versioned JSON format.
- Handle invalid or older configuration files safely.

### 2. Floating crosshair research and implementation
Investigate whether a user-controlled Android overlay can display a custom reticle over other apps on supported devices.
- Use only documented Android APIs and an explicit user-granted overlay permission.
- Explain the permission before sending the user to Android settings.
- Provide a visible enable/disable control and a reliable way to stop the overlay.
- Handle service lifecycle, orientation, display cut-outs and screen-size changes.
- Do not claim compatibility with a game until it has been tested on that game and device.
- Respect Android restrictions: immersive games may hide, block or behave unpredictably with overlays.

### 3. Better preview and visual editor
- Improve preview backgrounds and contrast.
- Add a few useful reticle shapes only if they can be rendered consistently.
- Keep the preview responsive and avoid unnecessary recomposition.
- Make controls readable in landscape and at different display densities.
- Add accessibility descriptions and clear selected states.

### 4. Quality and release preparation
- Add unit tests for configuration validation and serialization.
- Add UI tests for key navigation and editing flows where practical.
- Add crash-safe defaults and useful error messages.
- Set up reproducible debug/release builds and document signing securely.
- Verify builds in CI and test on physical devices before calling a release stable.

## Explicit technical and safety boundaries

NEBULA VISUALS is not intended to modify or interfere with Standoff 2 or any other game's internal operation.

Do not implement:
- Reading or writing game process memory.
- DLL/SO injection, hooking, patching or code injection.
- Editing game files, assets, packages or network traffic.
- Hidden-player ESP, wallhacks or information unavailable through normal gameplay.
- Automated aiming, recoil control, firing, movement, input macros or gameplay bots.
- Live game-state extraction or packet inspection.
- Skin changing by replacing or spoofing game assets or inventory state.
- Any feature that bypasses anti-cheat, app security or Android permission controls.

A normal Android overlay or a local visual preview is not permission to inspect or alter the game. If a requested feature depends on privileged game access, replace it with a clearly labelled standalone preview or explain why it cannot be supported.

## Android platform reality

No-root Android apps operate inside Android's application and permission model. An app cannot freely change another app's rendering, internal camera, world lighting, weapon model, game assets or graphics settings.

An overlay, if implemented, is a separate Android window. It may be unavailable, hidden or blocked when another app uses immersive full-screen mode. Overlay permission does not grant access to the target app's internal graphics or state.

Therefore:
- Crosshair preview inside NEBULA is achievable.
- A floating crosshair is a separate feature requiring a user permission and device testing.
- Colour presets inside NEBULA do not automatically recolour another game.
- In-game day/night, weapon positioning and game graphics controls cannot be promised through a normal external app.
- A visual guide or offline simulator can be built without pretending it changes the game.

## Architecture and code conventions

Current source layout:

```text
.
├── app/
│   ├── build.gradle.kts
│   └── src/main/
│       ├── AndroidManifest.xml
│       └── java/com/nebula/visuals/
│           └── MainActivity.kt
├── .github/workflows/
│   └── android-build.yml
├── build.gradle.kts
├── gradle.properties
├── settings.gradle.kts
├── README.md
└── docs/
    └── AI_HANDOFF.md
```

The current prototype keeps most UI code in `MainActivity.kt`. This is acceptable only for the initial prototype. As features grow, split code into focused packages, for example:
- `ui/` for screens and reusable components.
- `ui/theme/` for colours, typography and shapes.
- `data/` for persistence and repositories.
- `model/` for typed settings and profiles.
- `overlay/` for a possible Android overlay service.
- `util/` for small platform-independent helpers.

Conventions:
- Prefer Kotlin and Jetpack Compose; avoid adding another UI framework without a strong reason.
- Keep composables focused and move business logic out of UI functions.
- Use immutable data models where practical.
- Keep Android permission requests explicit and user initiated.
- Avoid unnecessary dependencies; explain why each new dependency is needed.
- Do not commit API keys, signing keys, passwords, tokens or local machine secrets.
- Keep names descriptive and code readable.
- Do not silently remove existing features or change application ID/package name.
- Preserve the landscape-first experience unless a change is justified and documented.

## Build information

Open the repository in Android Studio with JDK 17 and Android SDK 35. The Android app module is `:app`; the debug variant is `:app:assembleDebug`.

The repository has a GitHub Actions workflow intended to build the debug APK and upload it as an artifact. A workflow file existing in the repository does not itself prove that a build passed. Check the latest Actions run before reporting build success.

A Gradle wrapper is not currently included in the repository. Do not claim that `./gradlew` is available unless wrapper files have been added.

## How to contribute

Before changing code:
1. Read this README and `docs/AI_HANDOFF.md`.
2. Inspect the current implementation rather than assuming planned features already exist.
3. Identify the exact files and behaviour affected.
4. Keep changes scoped to the requested task.

When implementing:
1. Prefer a small coherent change over a large rewrite.
2. Preserve existing working behaviour.
3. Add tests for non-trivial logic where practical.
4. Update documentation when actual behaviour changes.
5. Report files changed, decisions made, known limitations and whether a build/test was actually run.

## Status

**Current status: early prototype / UI milestone.**

The navigation, crosshair editor preview, colour-style selection and preset selection UI exist. Persistent profiles, a real floating overlay, device-level colour changes and integration with any game's internal rendering are not implemented.

See [AI handoff and development guide](docs/AI_HANDOFF.md) for a concise context package for contributors and other AI coding assistants.
