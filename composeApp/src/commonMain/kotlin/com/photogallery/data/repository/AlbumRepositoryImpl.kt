package com.photogallery.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.photogallery.data.PhotoDatabase
import com.photogallery.domain.model.Album
import com.photogallery.domain.model.Photo
import com.photogallery.domain.repository.AlbumRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Implementation of AlbumRepository using SQLDelight.
 */
class AlbumRepositoryImpl(
    private val database: PhotoDatabase
) : AlbumRepository {
    
    private val albumQueries = database.albumQueries
    private val photoQueries = database.photoQueries
    private val junctionQueries = database.photoAlbumJunctionQueries
    
    override suspend fun getAllAlbums(): List<Album> {
        return albumQueries.getAllAlbums().executeAsList().map { it.toDomainModel() }
    }
    
    override suspend fun getAlbumById(id: Long): Album? {
        return albumQueries.getAlbumById(id).executeAsOneOrNull()?.toDomainModel()
    }
    
    override suspend fun insertAlbum(album: Album): Long {
        // Generate new ID by getting current max + 1
        val newId = (albumQueries.getAlbumCount().executeAsOne() + 1)
        
        albumQueries.insertAlbum(
            id = newId,
            name = album.name,
            coverPhotoId = album.coverPhotoId,
            dateCreated = album.dateCreated
        )
        return newId
    }
    
    override suspend fun updateAlbum(album: Album) {
        // Update album name
        albumQueries.updateAlbumName(
            name = album.name,
            id = album.id
        )
        // Update cover photo (handles both setting and clearing)
        albumQueries.updateCoverPhoto(
            coverPhotoId = album.coverPhotoId,
            id = album.id
        )
    }
    
    override suspend fun deleteAlbum(id: Long) {
        // Foreign key CASCADE will automatically delete photo-album junctions
        albumQueries.deleteAlbum(id)
    }
    
    override suspend fun getPhotosInAlbum(albumId: Long): List<Photo> {
        return junctionQueries.getPhotosInAlbum(albumId).executeAsList().map { photo ->
            Photo(
                id = photo.id,
                path = photo.path,
                fileName = photo.fileName,
                dateTaken = photo.dateTaken,
                dateModified = photo.dateModified,
                fileSize = photo.fileSize,
                width = photo.width.toInt(),
                height = photo.height.toInt(),
                mimeType = photo.mimeType,
                isFavorite = photo.isFavorite == 1L
            )
        }
    }
    
    override suspend fun addPhotoToAlbum(photoId: Long, albumId: Long) {
        junctionQueries.addPhotoToAlbum(
            photoId = photoId,
            albumId = albumId,
            dateAdded = System.currentTimeMillis()
        )
    }
    
    override suspend fun removePhotoFromAlbum(photoId: Long, albumId: Long) {
        junctionQueries.removePhotoFromAlbum(photoId, albumId)
    }
    
    override fun observeAlbums(): Flow<List<Album>> {
        return albumQueries.getAllAlbums()
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { list -> list.map { it.toDomainModel() } }
    }
    
    override fun observePhotosInAlbum(albumId: Long): Flow<List<Photo>> {
        return junctionQueries.getPhotosInAlbum(albumId)
            .asFlow()
            .mapToList(Dispatchers.Default)
            .map { list -> list.map { photo ->
                Photo(
                    id = photo.id,
                    path = photo.path,
                    fileName = photo.fileName,
                    dateTaken = photo.dateTaken,
                    dateModified = photo.dateModified,
                    fileSize = photo.fileSize,
                    width = photo.width.toInt(),
                    height = photo.height.toInt(),
                    mimeType = photo.mimeType,
                    isFavorite = photo.isFavorite == 1L
                )
            }}
    }
    
    override suspend fun getAlbumCountForPhoto(photoId: Long): Int {
        return junctionQueries.getAlbumsContainingPhoto(photoId)
            .executeAsList()
            .size
    }
}

/**
 * Extension function to convert database entity to domain model.
 */
private fun com.photogallery.data.Album.toDomainModel(): Album {
    return Album(
        id = id,
        name = name,
        coverPhotoId = coverPhotoId,
        dateCreated = dateCreated,
        dateModified = dateCreated // Using dateCreated as dateModified for now
    )
}
