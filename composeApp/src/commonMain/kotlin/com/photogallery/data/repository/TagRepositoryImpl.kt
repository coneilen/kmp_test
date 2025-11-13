package com.photogallery.data.repository

import com.photogallery.data.PhotoDatabase
import com.photogallery.domain.model.Photo
import com.photogallery.domain.model.Tag
import com.photogallery.domain.repository.TagRepository

class TagRepositoryImpl(
    private val database: PhotoDatabase
) : TagRepository {
    
    private val tagQueries = database.tagQueries
    private val photoQueries = database.photoQueries
    private val photoTagQueries = database.photoTagJunctionQueries
    private val photoFtsQueries = database.photoFtsQueries
    
    override suspend fun getAllTags(): List<Tag> {
        return tagQueries.getAllTags().executeAsList().map { it.toDomainModel() }
    }
    
    override suspend fun getTagById(id: Long): Tag? {
        return tagQueries.getTagById(id).executeAsOneOrNull()?.toDomainModel()
    }
    
    override suspend fun createTag(name: String, color: String): Result<Tag> {
        return try {
            val trimmedName = name.trim()
            
            // Validation
            if (trimmedName.isEmpty()) {
                return Result.failure(IllegalArgumentException("Tag name cannot be empty"))
            }
            
            if (trimmedName.length > 50) {
                return Result.failure(IllegalArgumentException("Tag name cannot exceed 50 characters"))
            }
            
            // Check for duplicate (case-insensitive)
            // Check all existing tags manually since SQLite LIKE is case-insensitive
            val allTags = tagQueries.getAllTags().executeAsList()
            val duplicate = allTags.find { it.name.equals(trimmedName, ignoreCase = true) }
            if (duplicate != null) {
                return Result.failure(IllegalArgumentException("Tag with name '$trimmedName' already exists"))
            }
            
            // Generate new ID
            val newId = (tagQueries.getTagCount().executeAsOne() + 1)
            val dateCreated = System.currentTimeMillis()
            
            // Insert tag
            tagQueries.insertTag(newId, trimmedName, color, dateCreated)
            
            // Return created tag
            val createdTag = Tag(
                id = newId,
                name = trimmedName,
                color = color,
                dateCreated = dateCreated
            )
            Result.success(createdTag)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override suspend fun updateTag(tag: Tag): Result<Unit> {
        return try {
            val trimmedName = tag.name.trim()
            
            // Validation
            if (trimmedName.isEmpty()) {
                return Result.failure(IllegalArgumentException("Tag name cannot be empty"))
            }
            
            if (trimmedName.length > 50) {
                return Result.failure(IllegalArgumentException("Tag name cannot exceed 50 characters"))
            }
            
            // Check if tag exists
            val existing = tagQueries.getTagById(tag.id).executeAsOneOrNull()
            if (existing == null) {
                return Result.failure(IllegalArgumentException("Tag not found"))
            }
            
            // Check for duplicate name (excluding current tag) - case-insensitive
            val allTags = tagQueries.getAllTags().executeAsList()
            val duplicate = allTags.find { 
                it.name.equals(trimmedName, ignoreCase = true) && it.id != tag.id
            }
            if (duplicate != null) {
                return Result.failure(IllegalArgumentException("Tag with name '$trimmedName' already exists"))
            }
            
            // Update tag
            tagQueries.updateTag(trimmedName, tag.color, tag.id)
            
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override suspend fun deleteTag(id: Long): Result<Unit> {
        return try {
            // Check if tag exists
            val existing = tagQueries.getTagById(id).executeAsOneOrNull()
            if (existing == null) {
                return Result.failure(IllegalArgumentException("Tag not found"))
            }
            
            // Delete tag (cascade will handle junction table)
            tagQueries.deleteTag(id)
            
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override suspend fun addTagToPhoto(photoId: Long, tagId: Long): Result<Unit> {
        return try {
            // Check if photo exists
            val photo = photoQueries.getPhotoById(photoId).executeAsOneOrNull()
            if (photo == null) {
                return Result.failure(IllegalArgumentException("Photo not found"))
            }
            
            // Check if tag exists
            val tag = tagQueries.getTagById(tagId).executeAsOneOrNull()
            if (tag == null) {
                return Result.failure(IllegalArgumentException("Tag not found"))
            }
            
            // Add tag to photo (INSERT OR REPLACE handles duplicates)
            photoTagQueries.addTagToPhoto(photoId, tagId)
            
            // Update FTS index with all tags for this photo
            val allTags = photoTagQueries.getTagsForPhoto(photoId).executeAsList()
            val tagNames = allTags.joinToString(" ") { it.name }
            photoFtsQueries.updateTagsInFts(tagNames, photoId)
            
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override suspend fun removeTagFromPhoto(photoId: Long, tagId: Long): Result<Unit> {
        return try {
            // Remove tag from photo (succeeds even if not associated)
            photoTagQueries.removeTagFromPhoto(photoId, tagId)
            
            // Update FTS index with remaining tags for this photo
            val allTags = photoTagQueries.getTagsForPhoto(photoId).executeAsList()
            val tagNames = allTags.joinToString(" ") { it.name }
            photoFtsQueries.updateTagsInFts(tagNames, photoId)
            
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override suspend fun getTagsForPhoto(photoId: Long): List<Tag> {
        return photoTagQueries.getTagsForPhoto(photoId).executeAsList().map { it.toDomainModel() }
    }
    
    override suspend fun getPhotosForTag(tagId: Long, limit: Int, offset: Int): List<Photo> {
        return photoTagQueries.getPhotosWithTagPaginated(tagId, limit.toLong(), offset.toLong())
            .executeAsList()
            .map { it.toDomainModel() }
    }
}

// Extension function to convert database model to domain model
private fun com.photogallery.data.Tag.toDomainModel(): Tag {
    return Tag(
        id = id,
        name = name,
        color = color,
        dateCreated = dateCreated
    )
}

// Extension function to convert database model to domain model
private fun com.photogallery.data.Photo.toDomainModel(): Photo {
    return Photo(
        id = id,
        path = path,
        fileName = fileName,
        dateTaken = dateTaken,
        dateModified = dateModified,
        fileSize = fileSize,
        width = width.toInt(),
        height = height.toInt(),
        mimeType = mimeType,
        isFavorite = isFavorite != 0L
    )
}
