package com.photogallery.domain.model

/**
 * Domain model representing an album.
 */
data class Album(
    val id: Long,
    val name: String,
    val coverPhotoId: Long?,
    val dateCreated: Long,
    val dateModified: Long
)
