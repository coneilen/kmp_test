package com.photogallery.domain.repository

import com.photogallery.domain.model.Photo
import com.photogallery.domain.model.PhotoMetadata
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
     * Get photos with pagination and sorting support.
     * @param limit Maximum number of photos to return
     * @param offset Number of photos to skip (for pagination)
     * @param sortBy Sort order (default: DATE_DESC)
     * @return List of photos matching the criteria
     */
    suspend fun getPhotos(
        limit: Int = Int.MAX_VALUE,
        offset: Int = 0,
        sortBy: SortBy = SortBy.DATE_DESC
    ): List<Photo>

    /**
     * Get a photo by its ID.
     */
    suspend fun getPhotoById(id: Long): Photo?
    
    /**
     * Get photo metadata (EXIF data) by photo ID.
     * @param photoId The ID of the photo
     * @return PhotoMetadata if exists, null otherwise
     */
    suspend fun getPhotoMetadata(photoId: Long): PhotoMetadata?
    
    /**
     * Insert or update photo metadata (EXIF data).
     * @param metadata The metadata to insert
     */
    suspend fun insertPhotoMetadata(metadata: PhotoMetadata)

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
     * Search photos using full-text search (FTS5).
     * Searches across fileName, tags, and camera model.
     * @param query Search term(s)
     * @param limit Maximum number of results
     * @param offset Number of results to skip (pagination)
     * @return List of matching photos sorted by date taken (descending)
     */
    suspend fun searchPhotos(
        query: String,
        limit: Int = 50,
        offset: Int = 0
    ): List<Photo>
    
    /**
     * Filter photos by date range.
     * @param startDate Optional start date (inclusive). If null, no lower bound.
     * @param endDate Optional end date (inclusive). If null, no upper bound.
     * @param limit Maximum number of results
     * @param offset Number of results to skip (pagination)
     * @return List of photos within the date range
     */
    suspend fun filterByDate(
        startDate: Long?,
        endDate: Long?,
        limit: Int = 50,
        offset: Int = 0
    ): List<Photo>
    
    /**
     * Filter photos by camera model.
     * @param cameraModel Camera model to filter by
     * @param limit Maximum number of results
     * @param offset Number of results to skip (pagination)
     * @return List of photos taken with the specified camera
     */
    suspend fun filterByCamera(
        cameraModel: String,
        limit: Int = 50,
        offset: Int = 0
    ): List<Photo>
    
    /**
     * Filter photos by tags.
     * Returns photos that have ANY of the specified tags.
     * @param tagIds List of tag IDs to filter by
     * @param limit Maximum number of results
     * @param offset Number of results to skip (pagination)
     * @return List of photos with at least one of the specified tags
     */
    suspend fun filterByTags(
        tagIds: List<Long>,
        limit: Int = 50,
        offset: Int = 0
    ): List<Photo>
    
    /**
     * Get all unique camera models from metadata.
     * Useful for filter UI to show available camera options.
     * @return List of unique camera model names, sorted alphabetically
     */
    suspend fun getCameraModels(): List<String>

    /**
     * Get favorite photos.
     */
    suspend fun getFavoritePhotos(): List<Photo>

    /**
     * Toggle favorite status of a photo.
     */
    suspend fun toggleFavorite(photoId: Long)
    
    /**
     * Recreate the FTS table with updated schema.
     * This should be called when the FTS schema changes.
     */
    suspend fun recreateFtsTable()
    
    /**
     * Rebuild the FTS index from existing photo data.
     * This should be called after app updates or when FTS index is out of sync.
     */
    suspend fun rebuildFtsIndex()
    
    /**
     * Get photos that have GPS coordinates but are missing location names.
     * Used by the geolocation worker to update location data in the background.
     * @param limit Maximum number of photos to return
     * @return List of photos needing geolocation updates
     */
    suspend fun getPhotosNeedingGeolocation(limit: Int = 50): List<Photo>
    
    /**
     * Get photos that haven't been processed by AI tagging yet.
     * Used by the AI tagging worker to process photos in batches.
     * @param limit Maximum number of photos to return
     * @return List of photos needing AI tag generation
     */
    suspend fun getPhotosNeedingAITags(limit: Int = 50): List<Photo>
    
    /**
     * Mark a photo as having been processed by AI tagging.
     * @param photoId The ID of the photo to mark
     */
    suspend fun markPhotoAsAITagged(photoId: Long): Result<Unit>
    
    /**
     * Count how many photos need AI tagging.
     * @return Number of photos that haven't been AI-tagged yet
     */
    suspend fun countPhotosNeedingAITags(): Long
}
