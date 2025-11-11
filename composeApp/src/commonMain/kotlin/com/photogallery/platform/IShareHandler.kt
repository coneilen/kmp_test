package com.photogallery.platform

/**
 * Platform-specific share handler interface
 * Handles sharing photos using native platform share dialogs
 */
interface IShareHandler {
    /**
     * Share a single photo
     * @param photoPath Absolute path to the photo file
     * @param mimeType MIME type of the photo (e.g., "image/jpeg")
     * @return Result indicating success or failure
     */
    suspend fun sharePhoto(photoPath: String, mimeType: String): Result<Unit>
    
    /**
     * Share multiple photos
     * @param photoPaths List of absolute paths to photo files
     * @param mimeTypes List of MIME types corresponding to each photo
     * @return Result indicating success or failure with count of successfully shared photos
     */
    suspend fun sharePhotos(photoPaths: List<String>, mimeTypes: List<String>): Result<Int>
}

/**
 * Platform-specific share handler implementation
 * expect/actual pattern for Android and iOS
 */
expect class ShareHandler : IShareHandler
