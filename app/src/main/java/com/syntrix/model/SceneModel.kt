package com.syntrix.model

enum class PrimitiveType(val label: String) {
    CUBE("Cube"),
    SPHERE("Sphere"),
    CYLINDER("Cylinder"),
}

data class Vec3(val x: Float, val y: Float, val z: Float) {
    companion object {
        val ZERO = Vec3(0f, 0f, 0f)
        val ONE = Vec3(1f, 1f, 1f)
    }
}

/**
 * Editable scene object. Pure data: no renderer types, so it can be saved, copied and undone.
 * [parentId] is part of the saved format for the hierarchy; the UI lists objects flat for now.
 */
data class SceneObject(
    val id: String,
    val name: String,
    val type: PrimitiveType,
    val parentId: String? = null,
    val position: Vec3 = Vec3.ZERO,
    val rotationDeg: Vec3 = Vec3.ZERO,
    val dimensions: Vec3 = Vec3.ONE,
    val colorArgb: Int = DEFAULT_COLOR,
    val metallic: Float = 0f,
    val roughness: Float = 0.5f,
) {
    companion object {
        const val DEFAULT_COLOR: Int = 0xFF9FB3C8.toInt()
    }
}

data class SceneData(val objects: List<SceneObject> = emptyList())
