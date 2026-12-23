# SYNTRIX Alpha 0.1 report

IMAGINE. ENGINEER. CREATE.

## 1. What was built

A native Android app (Kotlin, Jetpack Compose, Material 3) with a real 3D workshop (SceneView 2.2.1 on Filament).

| Spec area | Status |
|---|---|
| A. Home dashboard (branding, welcome, create, recent, saved, settings) | Built, seen on device |
| B. Project management (create, rename/edit, save, open, delete with confirmation, dates) | Built; create, open and date display seen on device |
| C. 3D workshop (grid, orbit, zoom, pan, lighting, selection, creation, manipulation, hierarchy) | Built; grid, axes, lighting, orbit seen on device. Hierarchy is translation-only (see limitations) |
| D. Object creation (cube, sphere, cylinder) | Built, seen on device |
| E. Object manipulation (move, rotate, resize, rename, material, delete, duplicate, select, numeric fields) | Built; colour and selection seen on device, the rest not yet checked |
| F. Undo and redo | Built (snapshot history, 100 steps); not yet checked on device |
| G. Local storage (Room, scene saved as versioned JSON, rebuilt on open) | Built; reopen-and-restore not yet checked on device |

## 2. Architecture

- `ui/` Compose screens and navigation (home, workshop, settings)
- `core/` pure Kotlin logic: validation, scene editing, hierarchy, undo/redo, crash reporter
- `data/` Room entities and DAO, repository, JSON scene codec, DataStore settings
- `model/` shared data models (project, scene object, primitive type, vector)
- `render/` the only code that touches SceneView/Filament (viewport + node registry)

Scenes are stored as editable data (id, name, type, parentId, position, rotation, dimensions, colour, metallic, roughness), never as renderer objects. Object ids are UUIDs. The saved format carries `schemaVersion`.

## 3. Dependencies

Kotlin 2.0.21, Android Gradle Plugin 8.7.3, Gradle 8.9, Compose BOM 2024.12.01 (Material 3), Navigation Compose 2.8.5, Lifecycle 2.8.7, Room 2.6.1 (KSP 2.0.21-1.0.28), DataStore 1.1.1, Coroutines 1.9.0, core-splashscreen 1.0.1, SceneView 2.2.1. minSdk 26, targetSdk/compileSdk 35. ABIs: arm64-v8a, armeabi-v7a.

## 4. Build and install

Built on GitHub Actions (JDK 17, Gradle 8.9). Upload the project zip to the repo, run "Build from zip", download the `syntrix-debug-apk` artifact and install it. The workflow picks the newest `syntrix-alpha-*.zip`.

## 5. Testing results

Checked on a real phone by the owner (screenshots and reports):
- Build succeeds on GitHub Actions; APK installs and launches.
- Splash screen and dashboard display correctly.
- Creating projects works; recent and saved lists show names and created/modified dates.
- Workshop shows the 3D ground grid, coloured axes and lighting.
- Adding cubes, spheres and cylinders works; many objects render.
- Changing colour works; the selected object is tinted cyan.

Incident found and fixed: adding the first shape crashed the app with a Filament precondition failure. Cause: material parameters were set by guessed names. Fix: materials are now built by SceneView and swapped onto the shape. A crash reporter now shows the previous crash on next launch.

NOT yet checked on a device (do not treat as working):
- Closing the app fully and reopening a project restores its objects
- Undo and redo
- Tap-to-select in the viewport (selecting from the list is the reliable path)
- Two-finger pan
- Numeric position/rotation/size fields, including negative numbers
- Rename, duplicate (including children), delete, parent picker
- Project edit/delete from the dashboard, Settings screen
- Behaviour under rotation, backgrounding, or low memory

No automated tests exist yet.

## 6. Known limitations

- Hierarchy: children follow their parent's position only. Rotation and scale are not inherited.
- The selected object is tinted cyan, which changes how its true colour looks.
- Undo history is kept only while the workshop is open.
- Deleted objects are parked out of sight and freed when the workshop closes; material instances are cached and freed with the engine.
- No explicit low-memory handling beyond Android defaults.
- Debug builds only; no release signing.
- Whole scene is re-saved on every edit (fine for small scenes).
- Decimal keyboards on some phones may not offer a minus sign.
- Ground grid is made of thin boxes, not a true line renderer.

## 7. Outstanding for later milestones

AI Inventor, AI-generated geometry, component library, materials database, parametric CAD, physics, electrical and mechanical simulation, robotics, virtual testing, knowledge centre, CAD import/export, project version history. None are started, by design.
