package com.photogallery.domain.tag

import com.photogallery.domain.model.Tag
import com.photogallery.domain.repository.TagRepository

/**
 * Use case to retrieve all tags from the repository.
 * 
 * Returns a sorted list of all tags (sorted by name).
 */
class GetTagsUseCase(
    private val tagRepository: TagRepository
) {
    suspend operator fun invoke(): Result<List<Tag>> {
        return try {
            val tags = tagRepository.getAllTags()
            Result.success(tags)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
