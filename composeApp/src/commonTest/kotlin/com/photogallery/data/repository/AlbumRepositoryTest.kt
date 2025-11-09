package com.photogallery.data.repository

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.photogallery.data.PhotoDatabase
import com.photogallery.domain.model.Album
import com.photogallery.domain.model.Photo
import com.photogallery.domain.repository.AlbumRepository
import com.photogallery.domain.repository.PhotoRepository
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.test.assertFalse

/**
 * Tests for AlbumRepository implementation.
 * 
 * These tests verify:
 * - Album CRUD operations
 * - Photo-to-album junction operations
 * - Album cover photo logic
 * - Photo count tracking
 * - Sorting and filtering
 * 
 * Following TDD approach: These tests should FAIL initially,
 * then implementation will make them pass.
 */
class AlbumRepositoryTest {
    private lateinit var database: PhotoDatabase
    private lateinit var albumRepository: AlbumRepository
    private lateinit var photoRepository: PhotoRepository

    @BeforeTest
    fun setup() {
        database = createTestDatabase()
        albumRepository = AlbumRepositoryImpl(database)
        photoRepository = PhotoRepositoryImpl(database)
    }

    private fun createTestDatabase(): PhotoDatabase {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        PhotoDatabase.Schema.create(driver)
        return PhotoDatabase(driver)
    }

    // ========== Album CRUD Tests ==========

    @Test
    fun `getAllAlbums returns empty list when no albums exist`() = runTest {
        // When
        val albums = albumRepository.getAllAlbums()

        // Then
        assertTrue(albums.isEmpty())
    }

    @Test
    fun `insertAlbum creates new album and returns ID`() = runTest {
        // Given
        val album = Album(
            id = 0, // Will be auto-generated
            name = "Vacation 2025",
            coverPhotoId = null,
            dateCreated = System.currentTimeMillis(),
            dateModified = System.currentTimeMillis()
        )

        // When
        val albumId = albumRepository.insertAlbum(album)

        // Then
        assertTrue(albumId > 0)
        
        val retrieved = albumRepository.getAlbumById(albumId)
        assertNotNull(retrieved)
        assertEquals("Vacation 2025", retrieved.name)
    }

    @Test
    fun `getAlbumById returns null when album does not exist`() = runTest {
        // When
        val album = albumRepository.getAlbumById(999)

        // Then
        assertNull(album)
    }

    @Test
    fun `getAlbumById returns correct album`() = runTest {
        // Given
        val album = Album(
            id = 0,
            name = "Summer Photos",
            coverPhotoId = null,
            dateCreated = System.currentTimeMillis(),
            dateModified = System.currentTimeMillis()
        )
        val albumId = albumRepository.insertAlbum(album)

        // When
        val retrieved = albumRepository.getAlbumById(albumId)

        // Then
        assertNotNull(retrieved)
        assertEquals(albumId, retrieved.id)
        assertEquals("Summer Photos", retrieved.name)
    }

    @Test
    fun `updateAlbum changes album name`() = runTest {
        // Given
        val album = Album(
            id = 0,
            name = "Old Name",
            coverPhotoId = null,
            dateCreated = System.currentTimeMillis(),
            dateModified = System.currentTimeMillis()
        )
        val albumId = albumRepository.insertAlbum(album)

        // When
        val updatedAlbum = album.copy(id = albumId, name = "New Name")
        albumRepository.updateAlbum(updatedAlbum)

        // Then
        val retrieved = albumRepository.getAlbumById(albumId)
        assertNotNull(retrieved)
        assertEquals("New Name", retrieved.name)
    }

    @Test
    fun `deleteAlbum removes album from database`() = runTest {
        // Given
        val album = Album(
            id = 0,
            name = "To Delete",
            coverPhotoId = null,
            dateCreated = System.currentTimeMillis(),
            dateModified = System.currentTimeMillis()
        )
        val albumId = albumRepository.insertAlbum(album)

        // When
        albumRepository.deleteAlbum(albumId)

        // Then
        val retrieved = albumRepository.getAlbumById(albumId)
        assertNull(retrieved)
    }

    @Test
    fun `getAllAlbums returns all albums sorted by date created descending`() = runTest {
        // Given - Create 3 albums with different dates
        val now = System.currentTimeMillis()
        val album1Id = albumRepository.insertAlbum(
            Album(0, "Album 1", null, now - 2000, now - 2000)
        )
        val album2Id = albumRepository.insertAlbum(
            Album(0, "Album 2", null, now - 1000, now - 1000)
        )
        val album3Id = albumRepository.insertAlbum(
            Album(0, "Album 3", null, now, now)
        )

        // When
        val albums = albumRepository.getAllAlbums()

        // Then
        assertEquals(3, albums.size)
        // Should be sorted by date created descending (newest first)
        assertEquals(album3Id, albums[0].id)
        assertEquals(album2Id, albums[1].id)
        assertEquals(album1Id, albums[2].id)
    }

    // ========== Photo-Album Junction Tests ==========

    @Test
    fun `addPhotoToAlbum creates junction record`() = runTest {
        // Given
        val photo = createTestPhoto(1)
        val photoId = photoRepository.insertPhoto(photo)
        val albumId = albumRepository.insertAlbum(createTestAlbum("Test Album"))

        // When
        albumRepository.addPhotoToAlbum(photoId, albumId)

        // Then
        val photos = albumRepository.getPhotosInAlbum(albumId)
        assertEquals(1, photos.size)
        assertEquals(photoId, photos[0].id)
    }

    @Test
    fun `addPhotoToAlbum allows same photo in multiple albums`() = runTest {
        // Given
        val photo = createTestPhoto(1)
        val photoId = photoRepository.insertPhoto(photo)
        val album1Id = albumRepository.insertAlbum(createTestAlbum("Album 1"))
        val album2Id = albumRepository.insertAlbum(createTestAlbum("Album 2"))

        // When
        albumRepository.addPhotoToAlbum(photoId, album1Id)
        albumRepository.addPhotoToAlbum(photoId, album2Id)

        // Then
        val photosInAlbum1 = albumRepository.getPhotosInAlbum(album1Id)
        val photosInAlbum2 = albumRepository.getPhotosInAlbum(album2Id)
        assertEquals(1, photosInAlbum1.size)
        assertEquals(1, photosInAlbum2.size)
        assertEquals(photoId, photosInAlbum1[0].id)
        assertEquals(photoId, photosInAlbum2[0].id)
    }

    @Test
    fun `removePhotoFromAlbum removes junction record`() = runTest {
        // Given
        val photo = createTestPhoto(1)
        val photoId = photoRepository.insertPhoto(photo)
        val albumId = albumRepository.insertAlbum(createTestAlbum("Test Album"))
        albumRepository.addPhotoToAlbum(photoId, albumId)

        // When
        albumRepository.removePhotoFromAlbum(photoId, albumId)

        // Then
        val photos = albumRepository.getPhotosInAlbum(albumId)
        assertTrue(photos.isEmpty())
    }

    @Test
    fun `removePhotoFromAlbum does not affect other albums`() = runTest {
        // Given
        val photo = createTestPhoto(1)
        val photoId = photoRepository.insertPhoto(photo)
        val album1Id = albumRepository.insertAlbum(createTestAlbum("Album 1"))
        val album2Id = albumRepository.insertAlbum(createTestAlbum("Album 2"))
        albumRepository.addPhotoToAlbum(photoId, album1Id)
        albumRepository.addPhotoToAlbum(photoId, album2Id)

        // When
        albumRepository.removePhotoFromAlbum(photoId, album1Id)

        // Then
        val photosInAlbum1 = albumRepository.getPhotosInAlbum(album1Id)
        val photosInAlbum2 = albumRepository.getPhotosInAlbum(album2Id)
        assertTrue(photosInAlbum1.isEmpty())
        assertEquals(1, photosInAlbum2.size)
    }

    @Test
    fun `getPhotosInAlbum returns empty list for album with no photos`() = runTest {
        // Given
        val albumId = albumRepository.insertAlbum(createTestAlbum("Empty Album"))

        // When
        val photos = albumRepository.getPhotosInAlbum(albumId)

        // Then
        assertTrue(photos.isEmpty())
    }

    @Test
    fun `getPhotosInAlbum returns photos in correct order`() = runTest {
        // Given
        val now = System.currentTimeMillis()
        val photo1 = createTestPhoto(1, dateTaken = now - 2000)
        val photo2 = createTestPhoto(2, dateTaken = now - 1000)
        val photo3 = createTestPhoto(3, dateTaken = now)
        val photo1Id = photoRepository.insertPhoto(photo1)
        val photo2Id = photoRepository.insertPhoto(photo2)
        val photo3Id = photoRepository.insertPhoto(photo3)
        
        val albumId = albumRepository.insertAlbum(createTestAlbum("Test Album"))
        
        // Add photos in different order than date taken
        albumRepository.addPhotoToAlbum(photo1Id, albumId)
        Thread.sleep(10) // Ensure different dateAdded
        albumRepository.addPhotoToAlbum(photo3Id, albumId)
        Thread.sleep(10)
        albumRepository.addPhotoToAlbum(photo2Id, albumId)

        // When
        val photos = albumRepository.getPhotosInAlbum(albumId)

        // Then
        assertEquals(3, photos.size)
        // Should be sorted by dateAdded descending (most recently added first)
        assertEquals(photo2Id, photos[0].id)
        assertEquals(photo3Id, photos[1].id)
        assertEquals(photo1Id, photos[2].id)
    }

    @Test
    fun `deleteAlbum removes all photo-album junctions`() = runTest {
        // Given
        val photo1 = createTestPhoto(1)
        val photo2 = createTestPhoto(2)
        val photo1Id = photoRepository.insertPhoto(photo1)
        val photo2Id = photoRepository.insertPhoto(photo2)
        val albumId = albumRepository.insertAlbum(createTestAlbum("Test Album"))
        albumRepository.addPhotoToAlbum(photo1Id, albumId)
        albumRepository.addPhotoToAlbum(photo2Id, albumId)

        // When
        albumRepository.deleteAlbum(albumId)

        // Then - Album is deleted but photos remain
        assertNull(albumRepository.getAlbumById(albumId))
        assertNotNull(photoRepository.getPhotoById(photo1Id))
        assertNotNull(photoRepository.getPhotoById(photo2Id))
    }

    @Test
    fun `getAlbumCountForPhoto returns correct count`() = runTest {
        // Given
        val photo = createTestPhoto(1)
        val photoId = photoRepository.insertPhoto(photo)
        val album1Id = albumRepository.insertAlbum(createTestAlbum("Album 1"))
        val album2Id = albumRepository.insertAlbum(createTestAlbum("Album 2"))
        val album3Id = albumRepository.insertAlbum(createTestAlbum("Album 3"))

        albumRepository.addPhotoToAlbum(photoId, album1Id)
        albumRepository.addPhotoToAlbum(photoId, album2Id)
        albumRepository.addPhotoToAlbum(photoId, album3Id)

        // When
        val count = albumRepository.getAlbumCountForPhoto(photoId)

        // Then
        assertEquals(3, count)
    }

    @Test
    fun `getAlbumCountForPhoto returns zero when photo not in any album`() = runTest {
        // Given
        val photo = createTestPhoto(1)
        val photoId = photoRepository.insertPhoto(photo)

        // When
        val count = albumRepository.getAlbumCountForPhoto(photoId)

        // Then
        assertEquals(0, count)
    }

    // ========== Album Cover Photo Tests ==========

    @Test
    fun `updateAlbum can set cover photo`() = runTest {
        // Given
        val photo = createTestPhoto(1)
        val photoId = photoRepository.insertPhoto(photo)
        val album = createTestAlbum("Test Album")
        val albumId = albumRepository.insertAlbum(album)
        albumRepository.addPhotoToAlbum(photoId, albumId)

        // When
        val updatedAlbum = album.copy(id = albumId, coverPhotoId = photoId)
        albumRepository.updateAlbum(updatedAlbum)

        // Then
        val retrieved = albumRepository.getAlbumById(albumId)
        assertNotNull(retrieved)
        assertEquals(photoId, retrieved.coverPhotoId)
    }

    @Test
    fun `updateAlbum can clear cover photo`() = runTest {
        // Given
        val photo = createTestPhoto(1)
        val photoId = photoRepository.insertPhoto(photo)
        val album = createTestAlbum("Test Album", coverPhotoId = photoId)
        val albumId = albumRepository.insertAlbum(album)

        // When
        val updatedAlbum = album.copy(id = albumId, coverPhotoId = null)
        albumRepository.updateAlbum(updatedAlbum)

        // Then
        val retrieved = albumRepository.getAlbumById(albumId)
        assertNotNull(retrieved)
        assertNull(retrieved.coverPhotoId)
    }

    // ========== Helper Methods ==========

    private fun createTestPhoto(
        id: Int,
        fileName: String = "photo$id.jpg",
        dateTaken: Long = System.currentTimeMillis()
    ): Photo {
        return Photo(
            id = 0, // Will be auto-generated
            path = "/test/photos/$fileName",
            fileName = fileName,
            dateTaken = dateTaken,
            dateModified = dateTaken,
            fileSize = 1024L * id,
            width = 1920,
            height = 1080,
            mimeType = "image/jpeg",
            isFavorite = false
        )
    }

    private fun createTestAlbum(
        name: String,
        coverPhotoId: Long? = null,
        dateCreated: Long = System.currentTimeMillis()
    ): Album {
        return Album(
            id = 0, // Will be auto-generated
            name = name,
            coverPhotoId = coverPhotoId,
            dateCreated = dateCreated,
            dateModified = dateCreated
        )
    }
}
