package com.photogallery.domain.usecase.album

import com.photogallery.domain.model.Album
import com.photogallery.domain.repository.AlbumRepository
import kotlinx.coroutines.flow.Flow

/**
 * Use case to retrieve all albums as a reactive Flow.
 * 
 * Business Logic:
 * - Fetches all albums from repository as a Flow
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
     * @return Result<Flow<List<Album>>> containing Flow of albums or error
     */
    suspend operator fun invoke(): Result<Flow<List<Album>>> {
        return try {
            val albumsFlow = repository.observeAlbums()
            Result.success(albumsFlow)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
