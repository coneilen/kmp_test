package com.photogallery.domain.usecase.album

import com.photogallery.domain.repository.AlbumRepository

/**
 * Use case to remove a photo from an album.
 * 
 * Business Logic:
 * - Removes photo from album (idempotent - succeeds even if not in album)
 * - Does not affect other albums containing the same photo
 * - Does not delete the photo itself
 * - Handles repository errors gracefully
 * 
 * @param albumRepository AlbumRepository to access albums
 */
class RemovePhotoFromAlbumUseCase(
    private val albumRepository: AlbumRepository
) {
    /**
     * Execute the use case.
     * 
     * @param photoId ID of the photo to remove
     * @param albumId ID of the album to remove from
     * @return Result<Unit> indicating success or error
     */
    suspend operator fun invoke(photoId: Long, albumId: Long): Result<Unit> {
        return try {
            // Remove photo from album (idempotent)
            albumRepository.removePhotoFromAlbum(photoId, albumId)
            
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
