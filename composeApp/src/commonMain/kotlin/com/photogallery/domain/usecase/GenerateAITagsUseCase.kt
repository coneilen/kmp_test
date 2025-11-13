package com.photogallery.domain.usecase

import com.photogallery.domain.model.Photo
import com.photogallery.domain.repository.PhotoRepository
import com.photogallery.domain.repository.TagRepository
import com.photogallery.platform.IImageTagger

/**
 * Use case to generate and apply AI tags to a photo.
 * 
 * Workflow:
 * 1. Analyze image using IImageTagger (ML Kit/Vision)
 * 2. Normalize tag labels (lowercase, trim whitespace)
 * 3. Create tags if they don't exist (reuse existing tags)
 * 4. Associate tags with the photo
 * 5. Mark photo as AI-tagged in database
 * 
 * Features:
 * - Tag normalization for consistency
 * - Duplicate prevention (reuses existing tags)
 * - Error handling at each step
 * - Default AI tag color: #2196F3 (blue - represents AI/technology)
 */
class GenerateAITagsUseCase(
    private val imageTagger: IImageTagger,
    private val tagRepository: TagRepository,
    private val photoRepository: PhotoRepository
) {
    companion object {
        /**
         * Default color for AI-generated tags.
         * Blue (#2196F3) to visually distinguish AI tags from manually created ones.
         */
        private const val AI_TAG_COLOR = "#2196F3"
    }
    
    /**
     * Generate and apply AI tags to a photo.
     * 
     * @param photo The photo to analyze and tag
     * @return Result.success if processing completed (even if no tags found),
     *         Result.failure if an error occurred during analysis or tagging
     */
    suspend operator fun invoke(photo: Photo): Result<Unit> {
        return try {
            // Step 1: Analyze image
            val analysisResult = imageTagger.analyzeImage(photo.path)
            if (analysisResult.isFailure) {
                return Result.failure(
                    analysisResult.exceptionOrNull() ?: Exception("Image analysis failed")
                )
            }
            
            val suggestions = analysisResult.getOrNull() ?: emptyList()
            
            // Step 2: Process each suggestion
            for (suggestion in suggestions) {
                // Normalize tag label (lowercase, trim whitespace)
                val normalizedLabel = suggestion.label.trim().lowercase()
                
                // Step 3: Get existing tag or create new one
                val allTags = tagRepository.getAllTags()
                val existingTag = allTags.find { it.name.equals(normalizedLabel, ignoreCase = true) }
                
                val tag = if (existingTag != null) {
                    // Reuse existing tag
                    existingTag
                } else {
                    // Create new tag
                    val tagResult = tagRepository.createTag(normalizedLabel, AI_TAG_COLOR)
                    if (tagResult.isFailure) {
                        // If tag creation fails, skip this tag and continue
                        continue
                    }
                    tagResult.getOrNull() ?: continue
                }
                
                // Step 4: Associate tag with photo (repository handles duplicates)
                val associateResult = tagRepository.addTagToPhoto(photo.id, tag.id)
                if (associateResult.isFailure) {
                    // If association fails (but not due to duplicate), return error
                    val error = associateResult.exceptionOrNull()
                    if (error?.message?.contains("already") != true) {
                        return Result.failure(error ?: Exception("Failed to associate tag with photo"))
                    }
                    // If it's a duplicate association, just continue to next tag
                }
            }
            
            // Step 5: Mark photo as AI-tagged (even if no tags were generated)
            val markResult = photoRepository.markPhotoAsAITagged(photo.id)
            if (markResult.isFailure) {
                return Result.failure(
                    markResult.exceptionOrNull() ?: Exception("Failed to mark photo as AI-tagged")
                )
            }
            
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
