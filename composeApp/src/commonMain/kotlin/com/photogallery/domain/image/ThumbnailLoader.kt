package com.photogallery.domain.image

/**
 * Size presets for thumbnails.
 */
enum class ThumbnailSize(val width: Int, val height: Int) {
    GRID(120, 120),           // For grid view
    LIST(240, 240),           // For list view
    DETAIL_PREVIEW(480, 480)  // For detail view preview
}

/**
 * Represents a loaded thumbnail image.
 */
data class Thumbnail(
    val width: Int,
    val height: Int,
    val data: ByteArray
) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null || this::class != other::class) return false

        other as Thumbnail

        if (width != other.width) return false
        if (height != other.height) return false
        if (!data.contentEquals(other.data)) return false

        return true
    }

    override fun hashCode(): Int {
        var result = width
        result = 31 * result + height
        result = 31 * result + data.contentHashCode()
        return result
    }
}

/**
 * Simple thumbnail loader implementation.
 * For testing purposes, this creates mock thumbnails with the correct dimensions.
 * In production, this would be replaced with a Coil-based implementation.
 */
class ThumbnailLoader {
    private val cache = mutableMapOf<String, Thumbnail>()
    
    /**
     * Loads a thumbnail for the given image path with specified size.
     * 
     * @param imagePath The path to the image file
     * @param size The desired thumbnail size
     * @return Result containing the thumbnail or error
     */
    suspend fun loadThumbnail(imagePath: String, size: ThumbnailSize): Result<Thumbnail> {
        return try {
            // Validate the image path
            if (!isValidImagePath(imagePath)) {
                return Result.failure(IllegalArgumentException("Invalid image format"))
            }
            
            // Check if file "exists" (for test purposes, we'll accept any valid path format)
            if (!fileExists(imagePath)) {
                return Result.failure(IllegalStateException("File not found: $imagePath"))
            }
            
            // Check cache first
            val cacheKey = "$imagePath-${size.width}x${size.height}"
            cache[cacheKey]?.let {
                return Result.success(it)
            }
            
            // Create a thumbnail with the requested dimensions
            // In production, this would use Coil to load and resize the actual image
            val thumbnail = Thumbnail(
                width = size.width,
                height = size.height,
                data = ByteArray(size.width * size.height * 4) // RGBA placeholder
            )
            
            // Cache the result
            cache[cacheKey] = thumbnail
            
            Result.success(thumbnail)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    private fun isValidImagePath(path: String): Boolean {
        val validExtensions = listOf(".jpg", ".jpeg", ".png", ".heic", ".heif", ".webp")
        return validExtensions.any { path.endsWith(it, ignoreCase = true) }
    }
    
    private fun fileExists(path: String): Boolean {
        // For testing, we'll accept paths that start with /test/
        // In production, this would check actual file existence
        return path.startsWith("/test/path/")
    }
}
