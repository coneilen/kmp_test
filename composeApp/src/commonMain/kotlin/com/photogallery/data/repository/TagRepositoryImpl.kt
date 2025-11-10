package com.photogallery.data.repository

import com.photogallery.data.PhotoDatabase
import com.photogallery.domain.model.Photo
import com.photogallery.domain.model.Tag
import com.photogallery.domain.repository.TagRepository

class TagRepositoryImpl(
    private val database: PhotoDatabase
) : TagRepository {
    
    override suspend fun getAllTags(): List<Tag> {
        TODO("Not yet implemented")
    }
    
    override suspend fun getTagById(id: Long): Tag? {
        TODO("Not yet implemented")
    }
    
    override suspend fun createTag(name: String, color: String): Result<Tag> {
        TODO("Not yet implemented")
    }
    
    override suspend fun updateTag(tag: Tag): Result<Unit> {
        TODO("Not yet implemented")
    }
    
    override suspend fun deleteTag(id: Long): Result<Unit> {
        TODO("Not yet implemented")
    }
    
    override suspend fun addTagToPhoto(photoId: Long, tagId: Long): Result<Unit> {
        TODO("Not yet implemented")
    }
    
    override suspend fun removeTagFromPhoto(photoId: Long, tagId: Long): Result<Unit> {
        TODO("Not yet implemented")
    }
    
    override suspend fun getTagsForPhoto(photoId: Long): List<Tag> {
        TODO("Not yet implemented")
    }
    
    override suspend fun getPhotosForTag(tagId: Long, limit: Int, offset: Int): List<Photo> {
        TODO("Not yet implemented")
    }
}
