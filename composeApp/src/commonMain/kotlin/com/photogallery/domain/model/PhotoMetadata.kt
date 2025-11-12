package com.photogallery.domain.model

/**
 * Domain model representing photo metadata (EXIF data).
 */
data class PhotoMetadata(
    val photoId: Long,
    val cameraModel: String?,
    val cameraMake: String?,
    val lens: String?,
    val iso: Int?,
    val aperture: String?,
    val shutterSpeed: String?,
    val focalLength: String?,
    val latitude: Double?,
    val longitude: Double?,
    val altitude: Double?,
    val locationName: String?,
    val flash: Boolean?,
    val orientation: Int?
)
