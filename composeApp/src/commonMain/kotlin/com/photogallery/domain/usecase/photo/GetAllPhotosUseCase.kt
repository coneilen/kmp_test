package com.photogallery.domain.usecase.photo

import com.photogallery.domain.model.Photo
import com.photogallery.domain.repository.PhotoRepository
import kotlinx.coroutines.flow.Flow

class GetAllPhotosUseCase(
    private val photoRepository: PhotoRepository
) {
    suspend operator fun invoke(): Result<Flow<List<Photo>>> {
        return try {
            Result.success(photoRepository.observePhotos())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
