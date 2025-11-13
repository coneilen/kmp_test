package com.photogallery.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.photogallery.data.PhotoDatabase
import com.photogallery.domain.model.Photo
import com.photogallery.domain.model.PhotoMetadata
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
    private val photoFtsQueries = database.photoFtsQueries
    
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
    
    override suspend fun getPhotoMetadata(photoId: Long): PhotoMetadata? {
        return database.photoMetadataQueries.getMetadataByPhotoId(photoId)
            .executeAsOneOrNull()
            ?.toDomainModel()
    }
    
    override suspend fun insertPhotoMetadata(metadata: PhotoMetadata) {
        database.photoMetadataQueries.insertMetadata(
            photoId = metadata.photoId,
            cameraModel = metadata.cameraModel,
            cameraMake = metadata.cameraMake,
            lens = metadata.lens,
            iso = metadata.iso?.toLong(),
            aperture = metadata.aperture,
            shutterSpeed = metadata.shutterSpeed,
            focalLength = metadata.focalLength,
            latitude = metadata.latitude,
            longitude = metadata.longitude,
            altitude = metadata.altitude,
            locationName = metadata.locationName,
            flash = metadata.flash?.let { if (it) 1L else 0L },
            orientation = metadata.orientation?.toLong()
        )
        
        // Update FTS index with camera model
        if (metadata.cameraModel != null) {
            photoFtsQueries.updateCameraModelInFts(metadata.cameraModel, metadata.photoId)
        }
        
        // Update FTS index with location name
        if (metadata.locationName != null) {
            photoFtsQueries.updateLocationNameInFts(metadata.locationName, metadata.photoId)
        }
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
        
        // Add to FTS index
        photoFtsQueries.addPhotoToFts(
            photoId = newId,
            fileName = photo.fileName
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
        
        // Remove from FTS index
        photoFtsQueries.removePhotoFromFts(id)
    }
    
    override fun observePhotos(): Flow<List<Photo>> {
        return queries.getAllPhotos()
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { list -> list.map { it.toDomainModel() } }
    }
    
    override suspend fun searchPhotos(
        query: String,
        limit: Int,
        offset: Int
    ): List<Photo> {
        // Use FTS4 full-text search
        // SQLDelight generates odd parameter names for FTS queries
        return photoFtsQueries.searchPhotos(
            PhotoFts = query,
            value_ = limit.toLong(),
            value__ = offset.toLong()
        ).executeAsList().map { it.toDomainModel() }
    }
    
    override suspend fun filterByDate(
        startDate: Long?,
        endDate: Long?,
        limit: Int,
        offset: Int
    ): List<Photo> {
        return queries.filterPhotosByDateRange(
            startDate = startDate,
            endDate = endDate,
            limit = limit.toLong(),
            offset = offset.toLong()
        ).executeAsList().map { it.toDomainModel() }
    }
    
    override suspend fun filterByCamera(
        cameraModel: String,
        limit: Int,
        offset: Int
    ): List<Photo> {
        // Use the existing metadata query which joins Photo and PhotoMetadata
        return database.photoMetadataQueries.getPhotosByCameraModel(cameraModel)
            .executeAsList()
            .map { it.toDomainModel() }
            .drop(offset)
            .take(limit)
    }
    
    override suspend fun filterByTags(
        tagIds: List<Long>,
        limit: Int,
        offset: Int
    ): List<Photo> {
        if (tagIds.isEmpty()) {
            return emptyList()
        }
        
        // SQLDelight doesn't support IN clause directly with parameters in KMP
        // We need to build the query dynamically or use a different approach
        // For now, we'll use a simple approach: query for each tag and combine
        val photoIds = mutableSetOf<Long>()
        for (tagId in tagIds) {
            val photos = database.photoTagJunctionQueries.getPhotosWithTag(tagId).executeAsList()
            photoIds.addAll(photos.map { it.id })
        }
        
        // Get the photos by their IDs
        val allPhotos = photoIds.mapNotNull { photoId ->
            queries.getPhotoById(photoId).executeAsOneOrNull()?.toDomainModel()
        }
        
        // Sort by date taken descending and apply pagination
        return allPhotos
            .sortedByDescending { it.dateTaken }
            .drop(offset)
            .take(limit)
    }
    
    override suspend fun getCameraModels(): List<String> {
        return database.photoMetadataQueries.getUniqueCameraModels()
            .executeAsList()
            .filterNotNull()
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
    
    override suspend fun recreateFtsTable() {
        photoFtsQueries.dropFtsTable()
        photoFtsQueries.createFtsTable()
    }
    
    override suspend fun rebuildFtsIndex() {
        photoFtsQueries.rebuildFtsIndex()
    }
    
    override suspend fun getPhotosNeedingGeolocation(limit: Int): List<Photo> {
        return database.photoMetadataQueries.getPhotosNeedingGeolocation(limit.toLong())
            .executeAsList()
            .map { it.toDomainModel() }
    }
    
    override suspend fun getPhotosNeedingAITags(limit: Int): List<Photo> {
        return queries.getPhotosNeedingAITags(limit.toLong())
            .executeAsList()
            .map { it.toDomainModel() }
    }
    
    override suspend fun markPhotoAsAITagged(photoId: Long): Result<Unit> {
        return try {
            queries.markPhotoAsAITagged(photoId)
            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    override suspend fun countPhotosNeedingAITags(): Long {
        return queries.countPhotosNeedingAITags().executeAsOne()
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

/**
 * Extension function to convert database PhotoMetadata to domain model.
 */
private fun com.photogallery.data.PhotoMetadata.toDomainModel(): PhotoMetadata {
    return PhotoMetadata(
        photoId = photoId,
        cameraModel = cameraModel,
        cameraMake = cameraMake,
        lens = lens,
        iso = iso?.toInt(),
        aperture = aperture,
        shutterSpeed = shutterSpeed,
        focalLength = focalLength,
        latitude = latitude,
        longitude = longitude,
        altitude = altitude,
        locationName = locationName,
        flash = flash?.let { it != 0L },
        orientation = orientation?.toInt()
    )
}
