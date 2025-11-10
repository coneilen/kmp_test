package com.photogallery.domain.repository

import com.photogallery.domain.model.Photo
import com.photogallery.domain.model.Tag

interface TagRepository {
    /**
     * Get all tags, sorted by name alphabetically
     */
    suspend fun getAllTags(): List<Tag>
    
    /**
     * Get a tag by ID
     * @return Tag if found, null otherwise
     */
    suspend fun getTagById(id: Long): Tag?
    
    /**
     * Create a new tag
     * @return Result with created tag or error
     */
    suspend fun createTag(name: String, color: String): Result<Tag>
    
    /**
     * Update an existing tag
     * @return Result with success or error
     */
    suspend fun updateTag(tag: Tag): Result<Unit>
    
    /**
     * Delete a tag by ID
     * @return Result with success or error
     */
    suspend fun deleteTag(id: Long): Result<Unit>
    
    /**
     * Add a tag to a photo
     * @return Result with success or error
     */
    suspend fun addTagToPhoto(photoId: Long, tagId: Long): Result<Unit>
    
    /**
     * Remove a tag from a photo
     * @return Result with success or error
     */
    suspend fun removeTagFromPhoto(photoId: Long, tagId: Long): Result<Unit>
    
    /**
     * Get all tags for a photo
     */
    suspend fun getTagsForPhoto(photoId: Long): List<Tag>
    
    /**
     * Get all photos with a specific tag
     * @param tagId ID of the tag
     * @param limit Maximum number of photos to return
     * @param offset Number of photos to skip
     */
    suspend fun getPhotosForTag(tagId: Long, limit: Int, offset: Int): List<Photo>
}
