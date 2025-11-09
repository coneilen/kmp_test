package com.photogallery.platform

/**
 * Result type for photo discovery operations.
 */
data class PhotoFile(
    val path: String,
    val fileName: String,
    val dateTaken: Long,
    val fileSize: Long,
    val width: Int,
    val height: Int,
    val mimeType: String
)

/**
 * Platform-specific file system access interface.
 * Provides access to device photo library.
 */
interface IFileSystemAccess {
    /**
     * Gets all photos from the device photo library.
     * @return List of photo files
     */
    suspend fun getPhotos(): List<PhotoFile>
    
    /**
     * Reads photo bytes from the given path.
     * @param path The file path to read
     * @return ByteArray of the photo data
     */
    suspend fun readPhotoBytes(path: String): ByteArray
}

/**
 * Platform-specific file system access implementation.
 */
expect class FileSystemAccess(context: PlatformContext) : IFileSystemAccess
