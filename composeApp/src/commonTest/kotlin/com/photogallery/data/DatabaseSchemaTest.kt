package com.photogallery.data

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.test.assertFalse

/**
 * Test-Driven Development (TDD) for Database Schema
 * 
 * These tests define the expected behavior of our database schema.
 * They will fail initially until the SQLDelight schema is implemented.
 * 
 * Coverage:
 * - Photo table CRUD operations
 * - Album table CRUD operations  
 * - Tag table CRUD operations
 * - PhotoMetadata table operations
 * - Junction tables for many-to-many relationships
 * - Query operations (sorting, filtering, searching)
 */
class DatabaseSchemaTest {
    
    // Test helper to create an in-memory test database
    private fun createTestDatabase(): PhotoDatabase {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        PhotoDatabase.Schema.create(driver)
        return PhotoDatabase(driver)
    }
    
    // ============================================================================
    // PHOTO TABLE TESTS
    // ============================================================================
    
    @Test
    fun testInsertPhoto() {
        val db = createTestDatabase()
        val photoQueries = db.photoQueries
        
        photoQueries.insertPhoto(
            id = 1L,
            path = "/storage/emulated/0/DCIM/Camera/IMG_001.jpg",
            fileName = "IMG_001.jpg",
            dateTaken = 1699459200000L, // Nov 8, 2023
            dateModified = 1699459200000L,
            fileSize = 2048576L, // 2MB
            width = 1920L,
            height = 1080L,
            mimeType = "image/jpeg",
            isFavorite = 0
        )
        
        val photo = photoQueries.getPhotoById(1L).executeAsOne()
        assertEquals(1L, photo.id)
        assertEquals("IMG_001.jpg", photo.fileName)
        assertEquals(1920L, photo.width)
        assertEquals(1080L, photo.height)
        assertEquals(0L, photo.isFavorite)
    }
    
    @Test
    fun testGetAllPhotos() {
        val db = createTestDatabase()
        val photoQueries = db.photoQueries
        
        // Insert multiple photos
        photoQueries.insertPhoto(1L, "/path/1.jpg", "1.jpg", 1000L, 1000L, 100L, 800L, 600L, "image/jpeg", 0)
        photoQueries.insertPhoto(2L, "/path/2.jpg", "2.jpg", 2000L, 2000L, 200L, 1920L, 1080L, "image/jpeg", 0)
        photoQueries.insertPhoto(3L, "/path/3.jpg", "3.jpg", 3000L, 3000L, 300L, 3840L, 2160L, "image/jpeg", 1)
        
        val photos = photoQueries.getAllPhotos().executeAsList()
        assertEquals(3, photos.size)
    }
    
    @Test
    fun testGetPhotosSortedByDateDesc() {
        val db = createTestDatabase()
        val photoQueries = db.photoQueries
        
        photoQueries.insertPhoto(1L, "/path/1.jpg", "1.jpg", 1000L, 1000L, 100L, 800L, 600L, "image/jpeg", 0)
        photoQueries.insertPhoto(2L, "/path/2.jpg", "2.jpg", 3000L, 3000L, 200L, 800L, 600L, "image/jpeg", 0)
        photoQueries.insertPhoto(3L, "/path/3.jpg", "3.jpg", 2000L, 2000L, 300L, 800L, 600L, "image/jpeg", 0)
        
        val photos = photoQueries.getPhotosSortedByDateDesc().executeAsList()
        assertEquals(3, photos.size)
        assertEquals(2L, photos[0].id) // Most recent
        assertEquals(3L, photos[1].id)
        assertEquals(1L, photos[2].id) // Oldest
    }
    
    @Test
    fun testUpdatePhotoFavoriteStatus() {
        val db = createTestDatabase()
        val photoQueries = db.photoQueries
        
        photoQueries.insertPhoto(1L, "/path/1.jpg", "1.jpg", 1000L, 1000L, 100L, 800L, 600L, "image/jpeg", 0)
        
        var photo = photoQueries.getPhotoById(1L).executeAsOne()
        assertEquals(0L, photo.isFavorite)
        
        photoQueries.updateFavoriteStatus(1, 1L)
        
        photo = photoQueries.getPhotoById(1L).executeAsOne()
        assertEquals(1L, photo.isFavorite)
    }
    
    @Test
    fun testDeletePhoto() {
        val db = createTestDatabase()
        val photoQueries = db.photoQueries
        
        photoQueries.insertPhoto(1L, "/path/1.jpg", "1.jpg", 1000L, 1000L, 100L, 800L, 600L, "image/jpeg", 0)
        
        var photos = photoQueries.getAllPhotos().executeAsList()
        assertEquals(1, photos.size)
        
        photoQueries.deletePhoto(1L)
        
        photos = photoQueries.getAllPhotos().executeAsList()
        assertEquals(0, photos.size)
    }
    
    @Test
    fun testGetFavoritePhotos() {
        val db = createTestDatabase()
        val photoQueries = db.photoQueries
        
        photoQueries.insertPhoto(1L, "/path/1.jpg", "1.jpg", 1000L, 1000L, 100L, 800L, 600L, "image/jpeg", 0)
        photoQueries.insertPhoto(2L, "/path/2.jpg", "2.jpg", 2000L, 2000L, 200L, 800L, 600L, "image/jpeg", 1)
        photoQueries.insertPhoto(3L, "/path/3.jpg", "3.jpg", 3000L, 3000L, 300L, 800L, 600L, "image/jpeg", 1)
        
        val favorites = photoQueries.getFavoritePhotos().executeAsList()
        assertEquals(2, favorites.size)
        assertTrue(favorites.all { it.isFavorite == 1L })
    }
    
    // ============================================================================
    // ALBUM TABLE TESTS
    // ============================================================================
    
    @Test
    fun testInsertAlbum() {
        val db = createTestDatabase()
        val albumQueries = db.albumQueries
        
        albumQueries.insertAlbum(
            id = 1L,
            name = "Vacation 2023",
            coverPhotoId = null,
            dateCreated = 1699459200000L
        )
        
        val album = albumQueries.getAlbumById(1L).executeAsOne()
        assertEquals(1L, album.id)
        assertEquals("Vacation 2023", album.name)
        assertEquals(null, album.coverPhotoId)
    }
    
    @Test
    fun testGetAllAlbums() {
        val db = createTestDatabase()
        val albumQueries = db.albumQueries
        
        albumQueries.insertAlbum(1L, "Album 1", null, 1000L)
        albumQueries.insertAlbum(2L, "Album 2", null, 2000L)
        
        val albums = albumQueries.getAllAlbums().executeAsList()
        assertEquals(2, albums.size)
    }
    
    @Test
    fun testUpdateAlbumCoverPhoto() {
        val db = createTestDatabase()
        val albumQueries = db.albumQueries
        val photoQueries = db.photoQueries
        
        photoQueries.insertPhoto(1L, "/path/1.jpg", "1.jpg", 1000L, 1000L, 100L, 800L, 600L, "image/jpeg", 0)
        albumQueries.insertAlbum(1L, "Album 1", null, 1000L)
        
        var album = albumQueries.getAlbumById(1L).executeAsOne()
        assertEquals(null, album.coverPhotoId)
        
        albumQueries.updateCoverPhoto(1L, 1L)
        
        album = albumQueries.getAlbumById(1L).executeAsOne()
        assertEquals(1L, album.coverPhotoId)
    }
    
    @Test
    fun testDeleteAlbum() {
        val db = createTestDatabase()
        val albumQueries = db.albumQueries
        
        albumQueries.insertAlbum(1L, "Album 1", null, 1000L)
        
        var albums = albumQueries.getAllAlbums().executeAsList()
        assertEquals(1, albums.size)
        
        albumQueries.deleteAlbum(1L)
        
        albums = albumQueries.getAllAlbums().executeAsList()
        assertEquals(0, albums.size)
    }
    
    // ============================================================================
    // PHOTO-ALBUM JUNCTION TABLE TESTS (Many-to-Many)
    // ============================================================================
    
    @Test
    fun testAddPhotoToAlbum() {
        val db = createTestDatabase()
        val photoQueries = db.photoQueries
        val albumQueries = db.albumQueries
        val photoAlbumQueries = db.photoAlbumJunctionQueries
        
        photoQueries.insertPhoto(1L, "/path/1.jpg", "1.jpg", 1000L, 1000L, 100L, 800L, 600L, "image/jpeg", 0)
        albumQueries.insertAlbum(1L, "Album 1", null, 1000L)
        
        photoAlbumQueries.addPhotoToAlbum(1L, 1L, 1000L)
        
        val photosInAlbum = photoAlbumQueries.getPhotosInAlbum(1L).executeAsList()
        assertEquals(1, photosInAlbum.size)
        assertEquals(1L, photosInAlbum[0].id)
    }
    
    @Test
    fun testGetPhotosInAlbum() {
        val db = createTestDatabase()
        val photoQueries = db.photoQueries
        val albumQueries = db.albumQueries
        val photoAlbumQueries = db.photoAlbumJunctionQueries
        
        photoQueries.insertPhoto(1L, "/path/1.jpg", "1.jpg", 1000L, 1000L, 100L, 800L, 600L, "image/jpeg", 0)
        photoQueries.insertPhoto(2L, "/path/2.jpg", "2.jpg", 2000L, 2000L, 200L, 800L, 600L, "image/jpeg", 0)
        photoQueries.insertPhoto(3L, "/path/3.jpg", "3.jpg", 3000L, 3000L, 300L, 800L, 600L, "image/jpeg", 0)
        albumQueries.insertAlbum(1L, "Album 1", null, 1000L)
        
        photoAlbumQueries.addPhotoToAlbum(1L, 1L, 1000L)
        photoAlbumQueries.addPhotoToAlbum(2L, 1L, 2000L)
        
        val photosInAlbum = photoAlbumQueries.getPhotosInAlbum(1L).executeAsList()
        assertEquals(2, photosInAlbum.size)
    }
    
    @Test
    fun testRemovePhotoFromAlbum() {
        val db = createTestDatabase()
        val photoQueries = db.photoQueries
        val albumQueries = db.albumQueries
        val photoAlbumQueries = db.photoAlbumJunctionQueries
        
        photoQueries.insertPhoto(1L, "/path/1.jpg", "1.jpg", 1000L, 1000L, 100L, 800L, 600L, "image/jpeg", 0)
        albumQueries.insertAlbum(1L, "Album 1", null, 1000L)
        photoAlbumQueries.addPhotoToAlbum(1L, 1L, 1000L)
        
        var photosInAlbum = photoAlbumQueries.getPhotosInAlbum(1L).executeAsList()
        assertEquals(1, photosInAlbum.size)
        
        photoAlbumQueries.removePhotoFromAlbum(1L, 1L)
        
        photosInAlbum = photoAlbumQueries.getPhotosInAlbum(1L).executeAsList()
        assertEquals(0, photosInAlbum.size)
    }
    
    @Test
    fun testGetAlbumsContainingPhoto() {
        val db = createTestDatabase()
        val photoQueries = db.photoQueries
        val albumQueries = db.albumQueries
        val photoAlbumQueries = db.photoAlbumJunctionQueries
        
        photoQueries.insertPhoto(1L, "/path/1.jpg", "1.jpg", 1000L, 1000L, 100L, 800L, 600L, "image/jpeg", 0)
        albumQueries.insertAlbum(1L, "Album 1", null, 1000L)
        albumQueries.insertAlbum(2L, "Album 2", null, 2000L)
        
        photoAlbumQueries.addPhotoToAlbum(1L, 1L, 1000L)
        photoAlbumQueries.addPhotoToAlbum(1L, 2L, 2000L)
        
        val albums = photoAlbumQueries.getAlbumsContainingPhoto(1L).executeAsList()
        assertEquals(2, albums.size)
    }
    
    // ============================================================================
    // TAG TABLE TESTS
    // ============================================================================
    
    @Test
    fun testInsertTag() {
        val db = createTestDatabase()
        val tagQueries = db.tagQueries
        
        val now = System.currentTimeMillis()
        tagQueries.insertTag(
            id = 1L,
            name = "Nature",
            color = "#4CAF50",
            dateCreated = now
        )
        
        val tag = tagQueries.getTagById(1L).executeAsOne()
        assertEquals(1L, tag.id)
        assertEquals("Nature", tag.name)
        assertEquals("#4CAF50", tag.color)
    }
    
    @Test
    fun testGetAllTags() {
        val db = createTestDatabase()
        val tagQueries = db.tagQueries
        
        val now = System.currentTimeMillis()
        tagQueries.insertTag(1L, "Nature", "#4CAF50", now)
        tagQueries.insertTag(2L, "Travel", "#2196F3", now)
        tagQueries.insertTag(3L, "Food", "#FF9800", now)
        
        val tags = tagQueries.getAllTags().executeAsList()
        assertEquals(3, tags.size)
    }
    
    @Test
    fun testDeleteTag() {
        val db = createTestDatabase()
        val tagQueries = db.tagQueries
        
        tagQueries.insertTag(1L, "Nature", "#4CAF50", System.currentTimeMillis())
        
        var tags = tagQueries.getAllTags().executeAsList()
        assertEquals(1, tags.size)
        
        tagQueries.deleteTag(1L)
        
        tags = tagQueries.getAllTags().executeAsList()
        assertEquals(0, tags.size)
    }
    
    // ============================================================================
    // PHOTO-TAG JUNCTION TABLE TESTS (Many-to-Many)
    // ============================================================================
    
    @Test
    fun testAddTagToPhoto() {
        val db = createTestDatabase()
        val photoQueries = db.photoQueries
        val tagQueries = db.tagQueries
        val photoTagQueries = db.photoTagJunctionQueries
        
        photoQueries.insertPhoto(1L, "/path/1.jpg", "1.jpg", 1000L, 1000L, 100L, 800L, 600L, "image/jpeg", 0)
        tagQueries.insertTag(1L, "Nature", "#4CAF50", System.currentTimeMillis())
        
        photoTagQueries.addTagToPhoto(1L, 1L)
        
        val tags = photoTagQueries.getTagsForPhoto(1L).executeAsList()
        assertEquals(1, tags.size)
        assertEquals("Nature", tags[0].name)
    }
    
    @Test
    fun testGetPhotosWithTag() {
        val db = createTestDatabase()
        val photoQueries = db.photoQueries
        val tagQueries = db.tagQueries
        val photoTagQueries = db.photoTagJunctionQueries
        
        photoQueries.insertPhoto(1L, "/path/1.jpg", "1.jpg", 1000L, 1000L, 100L, 800L, 600L, "image/jpeg", 0)
        photoQueries.insertPhoto(2L, "/path/2.jpg", "2.jpg", 2000L, 2000L, 200L, 800L, 600L, "image/jpeg", 0)
        tagQueries.insertTag(1L, "Nature", "#4CAF50", System.currentTimeMillis())
        
        photoTagQueries.addTagToPhoto(1L, 1L)
        photoTagQueries.addTagToPhoto(2L, 1L)
        
        val photos = photoTagQueries.getPhotosWithTag(1L).executeAsList()
        assertEquals(2, photos.size)
    }
    
    @Test
    fun testRemoveTagFromPhoto() {
        val db = createTestDatabase()
        val photoQueries = db.photoQueries
        val tagQueries = db.tagQueries
        val photoTagQueries = db.photoTagJunctionQueries
        
        photoQueries.insertPhoto(1L, "/path/1.jpg", "1.jpg", 1000L, 1000L, 100L, 800L, 600L, "image/jpeg", 0)
        tagQueries.insertTag(1L, "Nature", "#4CAF50", System.currentTimeMillis())
        photoTagQueries.addTagToPhoto(1L, 1L)
        
        var tags = photoTagQueries.getTagsForPhoto(1L).executeAsList()
        assertEquals(1, tags.size)
        
        photoTagQueries.removeTagFromPhoto(1L, 1L)
        
        tags = photoTagQueries.getTagsForPhoto(1L).executeAsList()
        assertEquals(0, tags.size)
    }
    
    // ============================================================================
    // PHOTO METADATA TABLE TESTS
    // ============================================================================
    
    @Test
    fun testInsertPhotoMetadata() {
        val db = createTestDatabase()
        val photoQueries = db.photoQueries
        val metadataQueries = db.photoMetadataQueries
        
        photoQueries.insertPhoto(1L, "/path/1.jpg", "1.jpg", 1000L, 1000L, 100L, 800L, 600L, "image/jpeg", 0)
        
        metadataQueries.insertMetadata(
            photoId = 1L,
            cameraModel = "Canon EOS R5",
            cameraMake = "Canon",
            lens = "RF 24-70mm F2.8 L IS USM",
            iso = 400L,
            aperture = "f/2.8",
            shutterSpeed = "1/125",
            focalLength = "50mm",
            latitude = 37.7749,
            longitude = -122.4194,
            altitude = null,
            locationName = null,
            flash = null,
            orientation = null
        )
        
        val metadata = metadataQueries.getMetadataByPhotoId(1L).executeAsOne()
        assertEquals(1L, metadata.photoId)
        assertEquals("Canon EOS R5", metadata.cameraModel)
        assertEquals(400L, metadata.iso)
        assertEquals("f/2.8", metadata.aperture)
        assertNotNull(metadata.latitude)
        assertNotNull(metadata.longitude)
    }
    
    @Test
    fun testGetMetadataByPhotoId() {
        val db = createTestDatabase()
        val photoQueries = db.photoQueries
        val metadataQueries = db.photoMetadataQueries
        
        photoQueries.insertPhoto(1L, "/path/1.jpg", "1.jpg", 1000L, 1000L, 100L, 800L, 600L, "image/jpeg", 0)
        metadataQueries.insertMetadata(1L, "Canon EOS R5", "Canon", "RF 24-70mm", 400L, "f/2.8", "1/125", "50mm", 37.7749, -122.4194, null, null, null, null)
        
        val metadata = metadataQueries.getMetadataByPhotoId(1L).executeAsOne()
        assertEquals("Canon EOS R5", metadata.cameraModel)
    }
    
    @Test
    fun testDeleteMetadata() {
        val db = createTestDatabase()
        val photoQueries = db.photoQueries
        val metadataQueries = db.photoMetadataQueries
        
        photoQueries.insertPhoto(1L, "/path/1.jpg", "1.jpg", 1000L, 1000L, 100L, 800L, 600L, "image/jpeg", 0)
        metadataQueries.insertMetadata(1L, "Canon EOS R5", "Canon", null, 400L, null, null, null, null, null, null, null, null, null)
        
        metadataQueries.deleteMetadata(1L)
        
        // This query should return null or throw if no metadata exists
        // The exact behavior depends on how we implement the query
        val result = metadataQueries.getMetadataByPhotoId(1L).executeAsOneOrNull()
        assertEquals(null, result)
    }
}
