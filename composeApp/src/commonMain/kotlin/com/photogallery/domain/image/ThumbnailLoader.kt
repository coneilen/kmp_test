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
 * Thumbnail loader using Coil for loading and caching thumbnails.
 * 
 * This is a stub implementation that will be completed after tests are written.
 */
class ThumbnailLoader {
    /**
     * Loads a thumbnail for the given image path with specified size.
     * 
     * @param imagePath The path to the image file
     * @param size The desired thumbnail size
     * @return Result containing the thumbnail or error
     */
    suspend fun loadThumbnail(imagePath: String, size: ThumbnailSize): Result<Thumbnail> {
        // Stub implementation - will be completed in implementation phase
        return Result.failure(NotImplementedError("ThumbnailLoader not yet implemented"))
    }
}
