package com.photogallery.domain.usecase.album

import com.photogallery.domain.repository.AlbumRepository

/**
 * Use case to delete an album.
 * 
 * Business Logic:
 * - Deletes album from repository
 * - Cascade deletes all photo-album junctions (handled by repository)
 * - Does not delete the photos themselves
 * - Idempotent - succeeds even if album doesn't exist
 * - Handles repository errors gracefully
 * 
 * @param repository AlbumRepository to delete album from
 */
class DeleteAlbumUseCase(
    private val repository: AlbumRepository
) {
    /**
     * Execute the use case.
     * 
     * @param albumId ID of the album to delete
     * @return Result<Unit> indicating success or error
     */
    suspend operator fun invoke(albumId: Long): Result<Unit> {
        return try {
            // Delete album (cascade deletes junctions, idempotent)
            repository.deleteAlbum(albumId)
            
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
