package com.syntrix.data

import com.syntrix.core.ProjectValidator
import com.syntrix.model.Project
import java.util.UUID
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ProjectRepository(
    private val dao: ProjectDao,
    private val clock: () -> Long = System::currentTimeMillis,
) {
    fun observeProjects(): Flow<List<Project>> =
        dao.observeAll().map { list -> list.map { it.toDomain() } }

    fun observeProject(id: String): Flow<Project?> =
        dao.observeById(id).map { it?.toDomain() }

    suspend fun create(name: String, description: String): Project {
        requireValid(name, description)
        val now = clock()
        val entity = ProjectEntity(
            id = UUID.randomUUID().toString(),
            name = name.trim(),
            description = description.trim(),
            createdAt = now,
            modifiedAt = now,
            sceneJson = EMPTY_SCENE_JSON,
            sceneSchemaVersion = SCENE_SCHEMA_VERSION,
        )
        dao.insert(entity)
        return entity.toDomain()
    }

    suspend fun updateDetails(id: String, name: String, description: String) {
        requireValid(name, description)
        val existing = dao.getById(id) ?: throw NoSuchElementException("That project no longer exists")
        dao.update(
            existing.copy(
                name = name.trim(),
                description = description.trim(),
                modifiedAt = clock(),
            )
        )
    }

    suspend fun delete(id: String) = dao.delete(id)

    private fun requireValid(name: String, description: String) {
        ProjectValidator.nameError(name)?.let { throw IllegalArgumentException(it) }
        ProjectValidator.descriptionError(description)?.let { throw IllegalArgumentException(it) }
    }
}
