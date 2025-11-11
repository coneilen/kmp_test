package com.photogallery.platform

/**
 * Crop parameters for image editing.
 */
data class CropParams(
    val x: Int,
    val y: Int,
    val width: Int,
    val height: Int
)

/**
 * Image adjustment parameters.
 */
data class AdjustmentParams(
    val brightness: Float = 0f,    // -100 to +100
    val contrast: Float = 0f,      // -100 to +100
    val saturation: Float = 0f     // -100 to +100
)

/**
 * Available image filters.
 */
enum class ImageFilter {
    NONE,
    GRAYSCALE,
    SEPIA,
    VINTAGE,
    COOL,
    WARM
}

/**
 * Result of an image editing operation.
 */
data class EditedImage(
    val path: String,
    val bytes: ByteArray
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null || this::class != other::class) return false

        other as EditedImage

        if (path != other.path) return false
        if (!bytes.contentEquals(other.bytes)) return false

        return true
    }

    override fun hashCode(): Int {
        var result = path.hashCode()
        result = 31 * result + bytes.contentHashCode()
        return result
    }
}

/**
 * Platform-specific image editor.
 * Provides image manipulation capabilities.
 */
expect class ImageEditor {
    /**
     * Crops an image.
     * @param sourcePath The source image path
     * @param cropParams Crop parameters
     * @return Edited image with cropped data
     */
    suspend fun crop(sourcePath: String, cropParams: CropParams): EditedImage
    
    /**
     * Rotates an image.
     * @param sourcePath The source image path
     * @param degrees Rotation angle in degrees (0, 90, 180, 270)
     * @return Edited image with rotated data
     */
    suspend fun rotate(sourcePath: String, degrees: Int): EditedImage
    
    /**
     * Applies adjustments to an image.
     * @param sourcePath The source image path
     * @param adjustments Adjustment parameters
     * @return Edited image with adjustments applied
     */
    suspend fun adjust(sourcePath: String, adjustments: AdjustmentParams): EditedImage
    
    /**
     * Applies a filter to an image.
     * @param sourcePath The source image path
     * @param filter The filter to apply
     * @return Edited image with filter applied
     */
    suspend fun applyFilter(sourcePath: String, filter: ImageFilter): EditedImage
    
    /**
     * Saves an edited image to permanent storage with quality control.
     * @param sourcePath Path to the temporary edited image
     * @param destinationPath Path where the image should be saved
     * @param quality JPEG quality (50-100)
     * @return EditedImage with final saved path and bytes
     */
    suspend fun saveEditedImage(sourcePath: String, destinationPath: String, quality: Int): EditedImage
}
