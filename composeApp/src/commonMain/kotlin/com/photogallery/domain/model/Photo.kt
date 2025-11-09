package com.photogallery.domain.model

/**
 * Domain model representing a photo.
 */
data class Photo(
    val id: Long,
    val path: String,
    val fileName: String,
    val dateTaken: Long,
    val dateModified: Long,
    val fileSize: Long,
    val width: Int,
    val height: Int,
    val mimeType: String,
    val isFavorite: Boolean = false
)
