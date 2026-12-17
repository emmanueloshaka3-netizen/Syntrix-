package com.syntrix.core

/** Input validation for project details. Returns an error message, or null when valid. */
object ProjectValidator {
    const val MAX_NAME = 60
    const val MAX_DESCRIPTION = 500

    fun nameError(raw: String): String? {
        val name = raw.trim()
        return when {
            name.isEmpty() -> "Name is required"
            name.length > MAX_NAME -> "Name must be at most $MAX_NAME characters"
            else -> null
        }
    }

    fun descriptionError(raw: String): String? =
        if (raw.trim().length > MAX_DESCRIPTION) "Description must be at most $MAX_DESCRIPTION characters" else null
}
