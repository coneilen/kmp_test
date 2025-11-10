package com.photogallery.domain.tag

import com.photogallery.domain.model.Tag
import com.photogallery.domain.repository.TagRepository

/**
 * Use case to create a new tag.
 * 
 * Validates:
 * - Tag name is not empty/blank
 * - Color format is valid hex (#RRGGBB)
 * - Trims whitespace from tag name
 * 
 * Returns the created tag or an error.
 */
class CreateTagUseCase(
    private val tagRepository: TagRepository
) {
    suspend operator fun invoke(name: String, color: String): Result<Tag> {
        return try {
            // Validate tag name
            val trimmedName = name.trim()
            if (trimmedName.isEmpty() || trimmedName.isBlank()) {
                return Result.failure(Exception("Tag name cannot be empty"))
            }
            
            // Validate color format (hex color: #RRGGBB)
            if (!color.matches(Regex("^#[0-9A-Fa-f]{6}$"))) {
                return Result.failure(Exception("Color must be a valid hex color (#RRGGBB)"))
            }
            
            // Create tag through repository (repository handles duplicate checking)
            tagRepository.createTag(trimmedName, color)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
