package com.photogallery.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.photogallery.data.PhotoDatabase
import com.photogallery.domain.model.Photo
import com.photogallery.domain.repository.PhotoRepository
import com.photogallery.domain.repository.SortBy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Implementation of PhotoRepository using SQLDelight.
 */
class PhotoRepositoryImpl(
    private val database: PhotoDatabase
) : PhotoRepository {
    
    private val queries = database.photoQueries
    
    override suspend fun getAllPhotos(): List<Photo> {
        return queries.getAllPhotos().executeAsList().map { it.toDomainModel() }
    }
    
    override suspend fun getPhotos(
        limit: Int,
        offset: Int,
        sortBy: SortBy
    ): List<Photo> {
        val results = when (sortBy) {
            SortBy.DATE_DESC -> queries.getPhotosByDateDesc(limit.toLong(), offset.toLong())
            SortBy.DATE_ASC -> queries.getPhotosByDateAsc(limit.toLong(), offset.toLong())
            SortBy.NAME_ASC -> queries.getPhotosByNameAsc(limit.toLong(), offset.toLong())
            SortBy.NAME_DESC -> queries.getPhotosByNameDesc(limit.toLong(), offset.toLong())
            SortBy.SIZE_DESC -> queries.getPhotosBySizeDesc(limit.toLong(), offset.toLong())
            SortBy.SIZE_ASC -> queries.getPhotosBySizeAsc(limit.toLong(), offset.toLong())
        }
        return results.executeAsList().map { it.toDomainModel() }
    }
    
    override suspend fun getPhotoById(id: Long): Photo? {
        return queries.getPhotoById(id).executeAsOneOrNull()?.toDomainModel()
    }
    
    override suspend fun insertPhoto(photo: Photo): Long {
        // Generate new ID by getting current max + 1
        val newId = (queries.getPhotoCount().executeAsOne() + 1)
        
        queries.insertPhoto(
            id = newId,
            path = photo.path,
            fileName = photo.fileName,
            dateTaken = photo.dateTaken,
            dateModified = photo.dateModified,
            fileSize = photo.fileSize,
            width = photo.width.toLong(),
            height = photo.height.toLong(),
            mimeType = photo.mimeType,
            isFavorite = if (photo.isFavorite) 1L else 0L
        )
        return newId
    }
    
    override suspend fun updatePhoto(photo: Photo) {
        // SQLDelight doesn't have a full updatePhoto query, so we update specific fields
        // For now, we can just update favorite status since that's what we need
        queries.updateFavoriteStatus(
            isFavorite = if (photo.isFavorite) 1L else 0L,
            id = photo.id
        )
    }
    
    override suspend fun deletePhoto(id: Long) {
        queries.deletePhoto(id)
    }
    
    override fun observePhotos(): Flow<List<Photo>> {
        return queries.getAllPhotos()
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { list -> list.map { it.toDomainModel() } }
    }
    
    override suspend fun searchPhotos(query: String): List<Photo> {
        return queries.searchPhotosByName(query).executeAsList().map { it.toDomainModel() }
    }
    
    override suspend fun getFavoritePhotos(): List<Photo> {
        return queries.getFavoritePhotos().executeAsList().map { it.toDomainModel() }
    }
    
    override suspend fun toggleFavorite(photoId: Long) {
        val photo = queries.getPhotoById(photoId).executeAsOneOrNull()
        if (photo != null) {
            val newFavoriteStatus = if (photo.isFavorite == 1L) 0L else 1L
            queries.updateFavoriteStatus(newFavoriteStatus, photoId)
        }
    }
}

/**
 * Extension function to convert database entity to domain model.
 */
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
        isFavorite = isFavorite == 1L
    )
}
