package com.syntrix.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.syntrix.model.Project

const val SCENE_SCHEMA_VERSION = 1
const val EMPTY_SCENE_JSON = """{"schemaVersion":1,"objects":[]}"""

/**
 * Persisted project. [sceneJson] holds editable scene data (not renderer objects);
 * it is filled in when the 3D workshop is added.
 */
@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val createdAt: Long,
    val modifiedAt: Long,
    val sceneJson: String,
    val sceneSchemaVersion: Int,
)

fun ProjectEntity.toDomain() = Project(id, name, description, createdAt, modifiedAt)
