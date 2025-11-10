package com.photogallery.domain.usecase.album

import com.photogallery.domain.repository.AlbumRepository
import com.photogallery.domain.repository.PhotoRepository

/**
 * Use case to update an album's cover photo.
 * 
 * Business Logic:
 * - Validates that album exists
 * - If photoId is provided:
 *   - Validates that photo exists
 *   - Validates that photo is in the album
 *   - Sets photo as cover
 * - If photoId is null:
 *   - Clears the cover photo
 * - Handles repository errors gracefully
 * 
 * @param albumRepository AlbumRepository to access albums
 * @param photoRepository PhotoRepository to validate photos
 */
class UpdateAlbumCoverUseCase(
    private val albumRepository: AlbumRepository,
    private val photoRepository: PhotoRepository
) {
    /**
     * Execute the use case.
     * 
     * @param albumId ID of the album to update
     * @param photoId ID of the photo to set as cover, or null to clear
     * @return Result<Unit> indicating success or error
     */
    suspend operator fun invoke(albumId: Long, photoId: Long?): Result<Unit> {
        return try {
            // Validate album exists
            val album = albumRepository.getAlbumById(albumId)
            if (album == null) {
                return Result.failure(IllegalArgumentException("Album not found"))
            }
            
            // If setting a cover photo
            if (photoId != null) {
                // Validate photo exists
                val photo = photoRepository.getPhotoById(photoId)
                if (photo == null) {
                    return Result.failure(IllegalArgumentException("Photo not found"))
                }
                
                // Validate photo is in the album
                val photosInAlbum = albumRepository.getPhotosInAlbum(albumId)
                val photoInAlbum = photosInAlbum.any { it.id == photoId }
                if (!photoInAlbum) {
                    return Result.failure(
                        IllegalArgumentException("Photo must be in the album to set as cover")
                    )
                }
            }
            
            // Update album cover photo
            val updatedAlbum = album.copy(coverPhotoId = photoId)
            albumRepository.updateAlbum(updatedAlbum)
            
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
