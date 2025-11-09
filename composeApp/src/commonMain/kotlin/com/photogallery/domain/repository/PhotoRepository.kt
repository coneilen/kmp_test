package com.photogallery.domain.repository

import com.photogallery.domain.model.Photo
import kotlinx.coroutines.flow.Flow

/**
 * Repository interface for photo operations.
 * Defines the contract for accessing and managing photo data.
 */
interface PhotoRepository {
    /**
     * Get all photos sorted by date taken (descending).
     */
    suspend fun getAllPhotos(): List<Photo>

    /**
     * Get a photo by its ID.
     */
    suspend fun getPhotoById(id: Long): Photo?

    /**
     * Insert a new photo.
     */
    suspend fun insertPhoto(photo: Photo): Long

    /**
     * Update an existing photo.
     */
    suspend fun updatePhoto(photo: Photo)

    /**
     * Delete a photo by ID.
     */
    suspend fun deletePhoto(id: Long)

    /**
     * Get photos as a Flow for reactive updates.
     */
    fun observePhotos(): Flow<List<Photo>>

    /**
     * Search photos by query.
     */
    suspend fun searchPhotos(query: String): List<Photo>

    /**
     * Get favorite photos.
     */
    suspend fun getFavoritePhotos(): List<Photo>

    /**
     * Toggle favorite status of a photo.
     */
    suspend fun toggleFavorite(photoId: Long)
}
