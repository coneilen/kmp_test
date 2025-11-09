package com.photogallery.domain.repository

import com.photogallery.domain.model.Tag
import kotlinx.coroutines.flow.Flow

/**
 * Repository interface for tag operations.
 * Defines the contract for accessing and managing tag data.
 */
interface TagRepository {
    /**
     * Get all tags.
     */
    suspend fun getAllTags(): List<Tag>

    /**
     * Get a tag by its ID.
     */
    suspend fun getTagById(id: Long): Tag?

    /**
     * Insert a new tag.
     */
    suspend fun insertTag(tag: Tag): Long

    /**
     * Update an existing tag.
     */
    suspend fun updateTag(tag: Tag)

    /**
     * Delete a tag by ID.
     */
    suspend fun deleteTag(id: Long)

    /**
     * Get all tags for a photo.
     */
    suspend fun getTagsForPhoto(photoId: Long): List<Tag>

    /**
     * Add a tag to a photo.
     */
    suspend fun addTagToPhoto(photoId: Long, tagId: Long)

    /**
     * Remove a tag from a photo.
     */
    suspend fun removeTagFromPhoto(photoId: Long, tagId: Long)

    /**
     * Get tags as a Flow for reactive updates.
     */
    fun observeTags(): Flow<List<Tag>>
}
