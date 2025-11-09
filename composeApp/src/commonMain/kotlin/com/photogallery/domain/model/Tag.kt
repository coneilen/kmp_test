package com.photogallery.domain.model

/**
 * Domain model representing a tag.
 */
data class Tag(
    val id: Long,
    val name: String,
    val color: String,
    val dateCreated: Long
)
