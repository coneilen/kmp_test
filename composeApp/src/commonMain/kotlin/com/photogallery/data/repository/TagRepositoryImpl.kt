package com.photogallery.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.photogallery.data.PhotoDatabase
import com.photogallery.domain.model.Tag
import com.photogallery.domain.repository.TagRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Implementation of TagRepository using SQLDelight.
 */
class TagRepositoryImpl(
    private val database: PhotoDatabase
) : TagRepository {
    
    private val tagQueries = database.tagQueries
    private val junctionQueries = database.photoTagJunctionQueries
    
    override suspend fun getAllTags(): List<Tag> {
        return tagQueries.getAllTags().executeAsList().map { it.toDomainModel() }
    }
    
    override suspend fun getTagById(id: Long): Tag? {
        return tagQueries.getTagById(id).executeAsOneOrNull()?.toDomainModel()
    }
    
    override suspend fun insertTag(tag: Tag): Long {
        tagQueries.insertTag(
            id = tag.id,
            name = tag.name,
            color = tag.color
        )
        return tag.id
    }
    
    override suspend fun updateTag(tag: Tag) {
        // Update tag name
        tagQueries.updateTagName(
            name = tag.name,
            id = tag.id
        )
        // Update tag color
        tagQueries.updateTagColor(
            color = tag.color,
            id = tag.id
        )
    }
    
    override suspend fun deleteTag(id: Long) {
        // First delete all photo-tag associations
        junctionQueries.removeTagFromAllPhotos(id)
        // Then delete the tag
        tagQueries.deleteTag(id)
    }
    
    override suspend fun getTagsForPhoto(photoId: Long): List<Tag> {
        return junctionQueries.getTagsForPhoto(photoId).executeAsList().map { tag ->
            Tag(
                id = tag.id,
                name = tag.name,
                color = tag.color,
                dateCreated = 0L // Tag table doesn't have dateCreated
            )
        }
    }
    
    override suspend fun addTagToPhoto(photoId: Long, tagId: Long) {
        junctionQueries.addTagToPhoto(photoId, tagId)
    }
    
    override suspend fun removeTagFromPhoto(photoId: Long, tagId: Long) {
        junctionQueries.removeTagFromPhoto(photoId, tagId)
    }
    
    override fun observeTags(): Flow<List<Tag>> {
        return tagQueries.getAllTags()
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { list -> list.map { it.toDomainModel() } }
    }
}

/**
 * Extension function to convert database entity to domain model.
 */
private fun com.photogallery.data.Tag.toDomainModel(): Tag {
    return Tag(
        id = id,
        name = name,
        color = color,
        dateCreated = 0L // Tag table doesn't have dateCreated field
    )
}
