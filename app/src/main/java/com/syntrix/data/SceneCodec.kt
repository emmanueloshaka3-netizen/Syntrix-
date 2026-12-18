package com.syntrix.data

import com.syntrix.model.PrimitiveType
import com.syntrix.model.SceneData
import com.syntrix.model.SceneObject
import com.syntrix.model.Vec3
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/** Converts scene data to and from the versioned JSON stored in the project row. */
object SceneCodec {

    fun encode(scene: SceneData): String {
        val objects = JSONArray()
        scene.objects.forEach { o ->
            objects.put(
                JSONObject()
                    .put("id", o.id)
                    .put("name", o.name)
                    .put("type", o.type.name)
                    .put("parentId", o.parentId ?: JSONObject.NULL)
                    .put("position", vec(o.position))
                    .put("rotation", vec(o.rotationDeg))
                    .put("dimensions", vec(o.dimensions))
                    .put("color", o.colorArgb)
                    .put("metallic", o.metallic.toDouble())
                    .put("roughness", o.roughness.toDouble())
            )
        }
        return JSONObject()
            .put("schemaVersion", SCENE_SCHEMA_VERSION)
            .put("objects", objects)
            .toString()
    }

    fun decode(json: String): SceneData {
        val root = try {
            JSONObject(json)
        } catch (e: JSONException) {
            throw IllegalArgumentException("Scene data is corrupted")
        }
        if (root.optInt("schemaVersion", 1) > SCENE_SCHEMA_VERSION) {
            throw IllegalArgumentException("This project was saved by a newer version of SYNTRIX")
        }
        return try {
            val array = root.optJSONArray("objects") ?: JSONArray()
            SceneData(
                (0 until array.length()).map { i ->
                    val o = array.getJSONObject(i)
                    SceneObject(
                        id = o.getString("id"),
                        name = o.getString("name"),
                        type = PrimitiveType.valueOf(o.getString("type")),
                        parentId = if (o.isNull("parentId")) null else o.getString("parentId"),
                        position = readVec(o.getJSONArray("position")),
                        rotationDeg = readVec(o.getJSONArray("rotation")),
                        dimensions = readVec(o.getJSONArray("dimensions")),
                        colorArgb = o.getInt("color"),
                        metallic = o.optDouble("metallic", 0.0).toFloat(),
                        roughness = o.optDouble("roughness", 0.5).toFloat(),
                    )
                }
            )
        } catch (e: JSONException) {
            throw IllegalArgumentException("Scene data is corrupted")
        } catch (e: IllegalArgumentException) {
            throw IllegalArgumentException("Scene data is corrupted")
        }
    }

    private fun vec(v: Vec3) =
        JSONArray().put(v.x.toDouble()).put(v.y.toDouble()).put(v.z.toDouble())

    private fun readVec(a: JSONArray) =
        Vec3(a.getDouble(0).toFloat(), a.getDouble(1).toFloat(), a.getDouble(2).toFloat())
}
