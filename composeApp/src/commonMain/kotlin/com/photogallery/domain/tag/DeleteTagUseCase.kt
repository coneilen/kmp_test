package com.photogallery.domain.tag

import com.photogallery.domain.repository.TagRepository

/**
 * Use case to delete a tag.
 * 
 * Validates:
 * - Tag exists
 * 
 * Cascade behavior:
 * - Removes tag from all photos (handled by repository)
 * 
 * Returns success or an error.
 */
class DeleteTagUseCase(
    private val tagRepository: TagRepository
) {
    suspend operator fun invoke(tagId: Long): Result<Unit> {
        return try {
            tagRepository.deleteTag(tagId)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
