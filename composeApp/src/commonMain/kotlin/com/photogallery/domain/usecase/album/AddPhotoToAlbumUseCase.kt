package com.photogallery.domain.usecase.album

import com.photogallery.domain.repository.AlbumRepository
import com.photogallery.domain.repository.PhotoRepository

/**
 * Use case to add a photo to an album.
 * 
 * Business Logic:
 * - Validates that photo exists
 * - Validates that album exists
 * - Adds photo to album (idempotent - can add same photo multiple times)
 * - Allows same photo in multiple albums
 * - Handles repository errors gracefully
 * 
 * @param albumRepository AlbumRepository to access albums
 * @param photoRepository PhotoRepository to validate photos
 */
class AddPhotoToAlbumUseCase(
    private val albumRepository: AlbumRepository,
    private val photoRepository: PhotoRepository
) {
    /**
     * Execute the use case.
     * 
     * @param photoId ID of the photo to add
     * @param albumId ID of the album to add to
     * @return Result<Unit> indicating success or error
     */
    suspend operator fun invoke(photoId: Long, albumId: Long): Result<Unit> {
        return try {
            // Validate photo exists
            val photo = photoRepository.getPhotoById(photoId)
            if (photo == null) {
                return Result.failure(IllegalArgumentException("Photo not found"))
            }
            
            // Validate album exists
            val album = albumRepository.getAlbumById(albumId)
            if (album == null) {
                return Result.failure(IllegalArgumentException("Album not found"))
            }
            
            // Add photo to album (idempotent - INSERT OR REPLACE)
            albumRepository.addPhotoToAlbum(photoId, albumId)
            
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
