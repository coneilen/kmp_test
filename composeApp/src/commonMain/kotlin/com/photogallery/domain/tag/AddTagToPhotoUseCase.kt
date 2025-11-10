package com.photogallery.domain.tag

import com.photogallery.domain.repository.TagRepository

/**
 * Use case to add a tag to a photo.
 * 
 * Validates:
 * - Photo exists
 * - Tag exists
 * - Prevents duplicates (handled by repository)
 * 
 * Returns success or an error.
 */
class AddTagToPhotoUseCase(
    private val tagRepository: TagRepository
) {
    suspend operator fun invoke(photoId: Long, tagId: Long): Result<Unit> {
        return try {
            // Repository handles validation and duplicate prevention
            tagRepository.addTagToPhoto(photoId, tagId)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
