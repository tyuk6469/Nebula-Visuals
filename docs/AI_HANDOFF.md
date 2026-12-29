# NEBULA VISUALS — AI handoff and development guide

This document is a context package for developers and AI coding assistants. Read it before proposing or making changes. Its purpose is to reduce repeated explanations and prevent incorrect assumptions about the repository.

## 1. One-paragraph project brief

NEBULA VISUALS is a landscape-first Android visual companion prototype written in Kotlin with Jetpack Compose and Material 3. It has a dark black/purple gaming interface, an in-app crosshair editor preview, selectable colour-style labels, selectable preset names and a settings page. The intended direction is a polished, reliable, no-root Android utility with a possible user-enabled floating crosshair, local configuration profiles and a better visual editor. It must not modify game files, inspect game memory, inject code, automate gameplay, reveal hidden players or bypass anti-cheat. The current repository is an early UI prototype; do not describe planned features as implemented.

## 2. Product decisions that should be treated as established

- Product name: NEBULA VISUALS.
- Repository: `tyuk6469/Nebula-Visuals`.
- Android package/application ID: `com.nebula.visuals`.
- Language: Kotlin.
- UI: Jetpack Compose + Material 3.
- Orientation: landscape-first, currently forced landscape by the manifest.
- Minimum SDK: 26 (Android 8.0).
- Compile SDK: 35.
- Target SDK: 35.
- Java source/target and Kotlin JVM target: 17.
- Root access is not required and root-dependent functionality is out of scope.
- Visual identity: near-black background, dark purple panels, violet accent, rounded cards.
- Priority order: correctness, stability, compatibility, UX quality, then performance.
- Do not rename the package or repository without explicit approval.

## 3. Current reality: implemented versus not implemented

### Implemented in the current source
- One `MainActivity` hosting the Compose app.
- Sidebar navigation: Overview, Crosshair, Color lab, Presets, Settings.
- Dark theme and basic dashboard cards.
- Canvas-based crosshair preview.
- Crosshair size, thickness, gap and opacity sliders.
- Centre-dot and outline toggles.
- Five colour swatches.
- Five selectable colour-style names: Natural, Vibrant, Cinematic, Competitive, Ultra Contrast.
- Four selectable preset names: Nebula Default, Violet Precision, Mint Focus, Amber Classic.
- Settings copy describing platform limitations.

### Not implemented
- Floating crosshair window or overlay service.
- Overlay permission request and permission education flow.
- Persistence across app restarts.
- Actual profile CRUD (create/edit/duplicate/delete).
- Import/export.
- Functional display colour filters applied outside the app.
- Any modification of Standoff 2 or other games.
- Automated gameplay or game-state awareness.
- Unit/UI test suite.
- A verified release APK.

### Important nuance
The crosshair editor is a preview drawn inside the NEBULA app. The colour lab currently changes a selected label/state and shows preview swatches; it is not a system-wide colour filter. Preset selection is in-memory Compose state and does not survive process recreation. Keep these distinctions explicit in UI and documentation until the underlying features genuinely exist.

## 4. Suggested roadmap

Work in small milestones. Do not attempt every planned feature in one patch.

### Milestone A — stabilise and modularise
- Inspect and understand the current Compose implementation.
- Split the large activity file into screen/components and theme files without changing behaviour.
- Introduce typed UI state models.
- Add previews where useful.
- Resolve warnings and accessibility basics.
- Confirm the project builds before claiming success.

### Milestone B — configuration model and persistence
- Define a serializable immutable model, for example `CrosshairConfig`.
- Validate numeric ranges at the model/repository boundary.
- Define a `VisualProfile` model with a stable ID, display name and settings.
- Use DataStore Preferences or Proto DataStore; explain the trade-off before adding dependencies.
- Persist the active profile and editor changes.
- Add safe defaults and migration/version handling.
- Add unit tests for validation, defaults and serialization.

### Milestone C — overlay feasibility and implementation
- First research Android's current overlay/window restrictions and target SDK behaviour.
- Use documented APIs only.
- Ask for `SYSTEM_ALERT_WINDOW` through a clear user-initiated flow; do not silently request or assume permission.
- Implement a foreground/service lifecycle only if required by current Android rules.
- Add a persistent, obvious stop/disable action.
- Handle display rotation, density, cut-outs, safe areas and process/service shutdown.
- Test on real devices and across Android versions.
- Clearly disclose that full-screen or immersive games may hide or block overlays.
- Never claim the overlay works in a specific game without a real test.

### Milestone D — UX polish
- Improve crosshair shape options and preview backgrounds.
- Add profile management screens.
- Improve landscape layout for smaller screens and different density values.
- Add accessibility labels, keyboard/controller focus where relevant and contrast checks.
- Add empty, loading, permission-denied and error states.

### Milestone E — release readiness
- Add tests and CI checks.
- Add Gradle wrapper files if reproducible local builds are required.
- Document debug and release build commands.
- Configure signing only through secure CI secrets; never commit signing material.
- Verify APK installation and runtime behaviour on physical devices.
- Maintain a changelog and versioning policy.

## 5. Hard boundaries / prohibited implementation directions

Do not build features that:
- Read/write another app's process memory.
- Inject libraries, hook functions or patch game code.
- Modify game packages, assets, inventory, skins or network traffic.
- Reveal opponents through walls or expose information unavailable through normal gameplay.
- Read packets or infer hidden game state.
- Automate aim, recoil, shooting, movement, item switching or other gameplay inputs.
- Bypass anti-cheat, Android permissions or platform security.

If a feature request depends on those capabilities, explain the technical and safety boundary and offer a legitimate standalone preview or cosmetic tool instead. Do not quietly implement a substitute that falsely claims to affect the game.

## 6. Android limitations contributors must understand

A normal Android app runs in its own sandbox. Without privileged access, it cannot directly control another app's renderer, world lighting, weapon model, game assets, camera or internal graphics options.

A floating overlay is a separate Android window, not a modification of the game. It requires user permission and may be hidden or blocked by immersive/full-screen behaviour, vendor software or game policy. The existence of overlay permission does not grant game-state access.

Do not promise:
- In-game day/night controls.
- In-game weapon model position changes.
- Actual game graphics presets or saturation changes.
- Skin changes in a game's inventory or match.
- Player highlighting or grenade trajectories derived from live game state.

Allowed direction: in-app previews, standalone visual editors, local presets, user-controlled overlay utilities where permitted, and clearly labelled educational/simulation views that do not access live game state.

## 7. Codebase snapshot

Current relevant files:
- `app/src/main/java/com/nebula/visuals/MainActivity.kt` — current activity, theme, navigation and screen composables.
- `app/src/main/AndroidManifest.xml` — application declaration and landscape launcher activity.
- `app/build.gradle.kts` — Android/Kotlin plugins, SDK levels and Compose dependencies.
- `build.gradle.kts` — root plugin declarations.
- `settings.gradle.kts` — repositories and app module inclusion.
- `gradle.properties` — Gradle properties.
- `.github/workflows/android-build.yml` — CI workflow intended to assemble a debug APK.
- `README.md` — public project overview and build notes.

Current UI state is mostly held with Compose `remember` in `NebulaApp()`. It is not a persistent data layer. The project currently has no dedicated repository, domain, database or service layer. Avoid assuming architecture that is not present.

## 8. Engineering conventions

- Use Kotlin; keep Compose UI declarative.
- Prefer small composables and single-responsibility classes.
- Keep state ownership clear; hoist state when multiple components need it.
- Do not put persistence, permission orchestration or complex business rules directly into large composables.
- Use lifecycle-aware collection for flows when introducing ViewModels/StateFlows.
- Validate imported data and all external input.
- Handle permission denial and Android API differences gracefully.
- Avoid adding libraries for functionality that can be implemented simply with existing Android/Compose APIs.
- Before adding a dependency, explain its purpose and maintenance impact.
- Preserve current navigation and visual identity unless the task explicitly changes them.
- Do not remove UI controls just because their implementation is pending; mark pending behaviour clearly.
- Do not add hidden background behaviour.
- Never hardcode credentials or private signing data.
- Keep code and comments in English unless a localisation task explicitly requests another language.

## 9. Definition of done for a code change

A change is not complete just because code was written. For each task:
1. Inspect the existing relevant code and build configuration.
2. State the intended behaviour and affected files.
3. Implement the smallest complete change.
4. Check imports, API compatibility, lifecycle and state handling.
5. Add/update tests where practical.
6. Run the relevant build/tests if tools are available.
7. If not run, explicitly say they were not run.
8. Update README or this document if actual product behaviour or architecture changed.
9. Summarise what works, what remains incomplete and any device/platform caveats.

Never invent build results, test results, runtime observations, screenshots or compatibility claims.

## 10. Instructions for AI coding assistants

When you receive a task in this repository:

- Treat this file and the README as project context, not as permission to ignore the user's latest request.
- First inspect the current branch and relevant files. Repository code may have changed since this document was written.
- Do not blindly trust this snapshot if source code contradicts it; inspect and report the discrepancy.
- Do not rewrite the entire app unless specifically asked.
- Do not duplicate work already present in the repository.
- Do not make broad unrelated refactors.
- Do not add speculative features or fake UI behaviour.
- Ask a concise clarification only when a necessary product decision cannot reasonably be inferred.
- If the requested change is clear, implement it instead of returning only a plan.
- Keep the result compatible with the project's SDK and dependency versions, or explain and justify any required upgrade.
- After work, provide a concise handoff: summary, files changed, build/test status, limitations and next logical task.

## 11. Useful first task for a new contributor

A good first engineering task is to inspect the current code, verify the existing Gradle configuration and CI workflow, then propose a small refactor plan that preserves all current UI behaviour. Do not start by implementing game integration or privileged functionality.
