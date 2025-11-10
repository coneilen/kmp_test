package com.photogallery.domain.tag

import com.photogallery.domain.repository.TagRepository

/**
 * Use case to remove a tag from a photo.
 * 
 * Returns success even if the tag was not associated with the photo.
 */
class RemoveTagFromPhotoUseCase(
    private val tagRepository: TagRepository
) {
    suspend operator fun invoke(photoId: Long, tagId: Long): Result<Unit> {
        return try {
            tagRepository.removeTagFromPhoto(photoId, tagId)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
