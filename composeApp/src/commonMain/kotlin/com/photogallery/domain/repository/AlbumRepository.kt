package com.photogallery.domain.repository

import com.photogallery.domain.model.Album
import com.photogallery.domain.model.Photo
import kotlinx.coroutines.flow.Flow

/**
 * Repository interface for album operations.
 * Defines the contract for accessing and managing album data.
 */
interface AlbumRepository {
    /**
     * Get all albums.
     */
    suspend fun getAllAlbums(): List<Album>
    
    /**
     * Get albums as a Flow for reactive updates.
     */
    fun observeAlbums(): Flow<List<Album>>

    /**
     * Get an album by its ID.
     */
    suspend fun getAlbumById(id: Long): Album?

    /**
     * Insert a new album.
     */
    suspend fun insertAlbum(album: Album): Long

    /**
     * Update an existing album.
     */
    suspend fun updateAlbum(album: Album)

    /**
     * Delete an album by ID.
     */
    suspend fun deleteAlbum(id: Long)

    /**
     * Get all photos in an album.
     */
    suspend fun getPhotosInAlbum(albumId: Long): List<Photo>
    
    /**
     * Get photos in an album as a Flow for reactive updates.
     */
    fun observePhotosInAlbum(albumId: Long): Flow<List<Photo>>

    /**
     * Add a photo to an album.
     */
    suspend fun addPhotoToAlbum(photoId: Long, albumId: Long)

    /**
     * Remove a photo from an album.
     */
    suspend fun removePhotoFromAlbum(photoId: Long, albumId: Long)

    /**
     * Get album count for a photo.
     */
    suspend fun getAlbumCountForPhoto(photoId: Long): Int
}
