package com.photogallery.platform

import com.photogallery.platform.IExifExtractor

/**
 * EXIF metadata extracted from a photo.
 */
data class ExifMetadata(
    val cameraModel: String? = null,
    val cameraMake: String? = null,
    val lensModel: String? = null,
    val focalLength: String? = null,
    val aperture: String? = null,
    val iso: Int? = null,
    val exposureTime: String? = null,
    val flash: Boolean? = null,
    val gpsLatitude: Double? = null,
    val gpsLongitude: Double? = null,
    val gpsAltitude: Double? = null,
    val locationName: String? = null,
    val orientation: Int? = null
)

/**
 * Platform-specific EXIF metadata extractor.
 * Extracts EXIF data from photos.
 */
expect class ExifExtractor(platformContext: PlatformContext) : IExifExtractor {
    /**
     * Extracts EXIF metadata from a photo.
     * @param path The file path of the photo
     * @return ExifMetadata with extracted information
     */
    override suspend fun extractMetadata(path: String): ExifMetadata
}
