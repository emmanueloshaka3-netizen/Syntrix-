package com.syntrix.model

/** Project metadata shown in the UI. Scene contents are added in a later step. */
data class Project(
    val id: String,
    val name: String,
    val description: String,
    val createdAt: Long,
    val modifiedAt: Long,
)
