# SYNTRIX (Alpha 0.1, batch 1)

Universal AI Invention and Simulation Laboratory. IMAGINE. ENGINEER. CREATE.

## Build (no Android Studio needed)
1. Create a GitHub repo and upload the contents of this folder (keep the folder layout).
2. Open the repo's Actions tab, run "Build SYNTRIX" (it also runs on every push to main).
3. When the run is green, download the `syntrix-debug-apk` artifact, unzip it and install the APK.
4. If the run fails, copy the first red error from the log and send it to Claude to fix.

Local build (needs JDK 17, Android SDK 35, Gradle 8.9): `gradle assembleDebug`

## Stack
Kotlin 2.0.21, AGP 8.7.3, Compose BOM 2024.12.01 (Material 3), Navigation 2.8.5,
Room 2.6.1 (KSP), DataStore 1.1.1, Coroutines 1.9.0, core-splashscreen 1.0.1. minSdk 26, targetSdk 35.

## Done in this batch
Project skeleton, CI build, SYNTRIX theme/logo/splash, dashboard, project create/edit/open/delete
(with confirmation), Room storage, DataStore setting, input validation.

## Batch 2 (3D viewport)
SceneView 2.2.1 viewport: ground grid + axes, orbit/zoom/pan, add cube/sphere/cylinder, select via list or tap, scene saved to Room and restored on reopen.

## Batch 3 (editing)
Numeric position / rotation / size, rename, colour + metallic + roughness, duplicate, delete,
undo/redo (snapshot history, 100 steps, per workshop session), all saved to Room.

## Rendering note
Materials are swapped onto renderables using SceneView-built instances (no parameter names). Instances are cached per look and released with the engine.

## Batch 6 (hierarchy)
Parent/child objects: parent picker, tree-ordered list, children follow parent position (rotation and scale not inherited yet), duplicate copies the subtree, delete removes children.
See docs/ALPHA-0.1-REPORT.md and docs/ALPHA-0.2-PROMPT.md.

## Diagnostics
A crash on the previous run is shown in a dialog on the next launch (copyable). Render errors show in red at the top of the viewport.

## Not done yet
Hierarchy is stored in the file format (parentId) but shown as a flat list.
Undo history is not kept after leaving the workshop.
