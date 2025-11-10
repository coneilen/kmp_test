package com.photogallery.domain.usecase.album

import com.photogallery.domain.model.Album
import com.photogallery.domain.repository.AlbumRepository

/**
 * Use case to retrieve all albums.
 * 
 * Business Logic:
 * - Fetches all albums from repository
 * - Returns albums sorted by date created (handled by repository)
 * - Handles repository errors gracefully
 * 
 * @param repository AlbumRepository to fetch albums from
 */
class GetAlbumsUseCase(
    private val repository: AlbumRepository
) {
    /**
     * Execute the use case.
     * 
     * @return Result<List<Album>> containing albums or error
     */
    suspend operator fun invoke(): Result<List<Album>> {
        return try {
            val albums = repository.getAllAlbums()
            Result.success(albums)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
