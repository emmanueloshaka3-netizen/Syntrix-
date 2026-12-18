# SYNTRIX Alpha 0.1: no custom rules needed yet.
# Room, Compose and DataStore ship their own consumer rules.

# Filament / SceneView use JNI and reflection
-keep class com.google.android.filament.** { *; }
-keep class io.github.sceneview.** { *; }
