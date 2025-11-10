package com.photogallery.domain.usecase.album

import com.photogallery.domain.model.Album
import com.photogallery.domain.model.Photo
import com.photogallery.domain.repository.AlbumRepository
import com.photogallery.domain.repository.PhotoRepository
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlin.test.assertFalse
import kotlin.test.assertNull

/**
 * Tests for Album Use Cases.
 * 
 * These tests verify the business logic layer for album operations:
 * - GetAlbumsUseCase: Retrieve and sort albums
 * - CreateAlbumUseCase: Create new albums with validation
 * - AddPhotoToAlbumUseCase: Add photos with business rules
 * - RemovePhotoFromAlbumUseCase: Remove photos with validation
 * - DeleteAlbumUseCase: Delete albums with cascade handling
 * - UpdateAlbumCoverUseCase: Manage album cover photos
 * 
 * Following TDD: These tests should FAIL initially.
 */
class AlbumUseCasesTest {

    // ========== GetAlbumsUseCase Tests ==========

    @Test
    fun `GetAlbumsUseCase returns all albums`() = runTest {
        // Given
        val repository = MockAlbumRepository()
        val album1 = createTestAlbum(1, "Vacation", dateCreated = 1000)
        val album2 = createTestAlbum(2, "Family", dateCreated = 2000)
        repository.albums.addAll(listOf(album1, album2))
        
        val useCase = GetAlbumsUseCase(repository)

        // When
        val result = useCase()

        // Then
        assertTrue(result.isSuccess)
        val albums = mutableListOf<Album>()
        result.getOrNull()?.collect { albums.addAll(it) }
        assertEquals(2, albums.size)
    }

    @Test
    fun `GetAlbumsUseCase returns empty list when no albums exist`() = runTest {
        // Given
        val repository = MockAlbumRepository()
        val useCase = GetAlbumsUseCase(repository)

        // When
        val result = useCase()

        // Then
        assertTrue(result.isSuccess)
        val albums = mutableListOf<Album>()
        result.getOrNull()?.collect { albums.addAll(it) }
        assertTrue(albums.isEmpty())
    }

    @Test
    fun `GetAlbumsUseCase handles repository errors gracefully`() = runTest {
        // Given
        val repository = MockAlbumRepository(shouldThrowError = true)
        val useCase = GetAlbumsUseCase(repository)

        // When
        val result = useCase()

        // Then
        assertTrue(result.isFailure)
        assertNotNull(result.exceptionOrNull())
    }

    // ========== CreateAlbumUseCase Tests ==========

    @Test
    fun `CreateAlbumUseCase creates album with valid name`() = runTest {
        // Given
        val repository = MockAlbumRepository()
        val useCase = CreateAlbumUseCase(repository)

        // When
        val result = useCase("Summer Photos")

        // Then
        assertTrue(result.isSuccess)
        val album = result.getOrNull()
        assertNotNull(album)
        assertEquals("Summer Photos", album.name)
        assertEquals(1, repository.albums.size)
    }

    @Test
    fun `CreateAlbumUseCase rejects empty name`() = runTest {
        // Given
        val repository = MockAlbumRepository()
        val useCase = CreateAlbumUseCase(repository)

        // When
        val result = useCase("")

        // Then
        assertTrue(result.isFailure)
        assertEquals("Album name cannot be empty", result.exceptionOrNull()?.message)
        assertEquals(0, repository.albums.size)
    }

    @Test
    fun `CreateAlbumUseCase rejects blank name`() = runTest {
        // Given
        val repository = MockAlbumRepository()
        val useCase = CreateAlbumUseCase(repository)

        // When
        val result = useCase("   ")

        // Then
        assertTrue(result.isFailure)
        assertEquals("Album name cannot be empty", result.exceptionOrNull()?.message)
    }

    @Test
    fun `CreateAlbumUseCase trims whitespace from name`() = runTest {
        // Given
        val repository = MockAlbumRepository()
        val useCase = CreateAlbumUseCase(repository)

        // When
        val result = useCase("  Summer Photos  ")

        // Then
        assertTrue(result.isSuccess)
        assertEquals("Summer Photos", result.getOrNull()?.name)
    }

    @Test
    fun `CreateAlbumUseCase rejects name longer than 100 characters`() = runTest {
        // Given
        val repository = MockAlbumRepository()
        val useCase = CreateAlbumUseCase(repository)
        val longName = "A".repeat(101)

        // When
        val result = useCase(longName)

        // Then
        assertTrue(result.isFailure)
        assertEquals("Album name must be 100 characters or less", result.exceptionOrNull()?.message)
    }

    @Test
    fun `CreateAlbumUseCase accepts name with exactly 100 characters`() = runTest {
        // Given
        val repository = MockAlbumRepository()
        val useCase = CreateAlbumUseCase(repository)
        val maxName = "A".repeat(100)

        // When
        val result = useCase(maxName)

        // Then
        assertTrue(result.isSuccess)
        assertEquals(maxName, result.getOrNull()?.name)
    }

    @Test
    fun `CreateAlbumUseCase handles repository errors`() = runTest {
        // Given
        val repository = MockAlbumRepository(shouldThrowError = true)
        val useCase = CreateAlbumUseCase(repository)

        // When
        val result = useCase("Test Album")

        // Then
        assertTrue(result.isFailure)
    }

    // ========== AddPhotoToAlbumUseCase Tests ==========

    @Test
    fun `AddPhotoToAlbumUseCase adds photo to album successfully`() = runTest {
        // Given
        val albumRepository = MockAlbumRepository()
        val photoRepository = MockPhotoRepository()
        
        val album = createTestAlbum(1, "Test Album")
        val photo = createTestPhoto(1)
        albumRepository.albums.add(album)
        photoRepository.photos.add(photo)
        
        val useCase = AddPhotoToAlbumUseCase(albumRepository, photoRepository)

        // When
        val result = useCase(photoId = 1, albumId = 1)

        // Then
        assertTrue(result.isSuccess)
        assertTrue(albumRepository.junctions.any { it.first == 1L && it.second == 1L })
    }

    @Test
    fun `AddPhotoToAlbumUseCase fails when photo does not exist`() = runTest {
        // Given
        val albumRepository = MockAlbumRepository()
        val photoRepository = MockPhotoRepository()
        val album = createTestAlbum(1, "Test Album")
        albumRepository.albums.add(album)
        
        val useCase = AddPhotoToAlbumUseCase(albumRepository, photoRepository)

        // When
        val result = useCase(photoId = 999, albumId = 1)

        // Then
        assertTrue(result.isFailure)
        assertEquals("Photo not found", result.exceptionOrNull()?.message)
    }

    @Test
    fun `AddPhotoToAlbumUseCase fails when album does not exist`() = runTest {
        // Given
        val albumRepository = MockAlbumRepository()
        val photoRepository = MockPhotoRepository()
        val photo = createTestPhoto(1)
        photoRepository.photos.add(photo)
        
        val useCase = AddPhotoToAlbumUseCase(albumRepository, photoRepository)

        // When
        val result = useCase(photoId = 1, albumId = 999)

        // Then
        assertTrue(result.isFailure)
        assertEquals("Album not found", result.exceptionOrNull()?.message)
    }

    @Test
    fun `AddPhotoToAlbumUseCase allows adding same photo to multiple albums`() = runTest {
        // Given
        val albumRepository = MockAlbumRepository()
        val photoRepository = MockPhotoRepository()
        
        val album1 = createTestAlbum(1, "Album 1")
        val album2 = createTestAlbum(2, "Album 2")
        val photo = createTestPhoto(1)
        albumRepository.albums.addAll(listOf(album1, album2))
        photoRepository.photos.add(photo)
        
        val useCase = AddPhotoToAlbumUseCase(albumRepository, photoRepository)

        // When
        val result1 = useCase(photoId = 1, albumId = 1)
        val result2 = useCase(photoId = 1, albumId = 2)

        // Then
        assertTrue(result1.isSuccess)
        assertTrue(result2.isSuccess)
        assertEquals(2, albumRepository.junctions.count { it.first == 1L })
    }

    @Test
    fun `AddPhotoToAlbumUseCase is idempotent - adding same photo twice succeeds`() = runTest {
        // Given
        val albumRepository = MockAlbumRepository()
        val photoRepository = MockPhotoRepository()
        
        val album = createTestAlbum(1, "Test Album")
        val photo = createTestPhoto(1)
        albumRepository.albums.add(album)
        photoRepository.photos.add(photo)
        
        val useCase = AddPhotoToAlbumUseCase(albumRepository, photoRepository)

        // When
        val result1 = useCase(photoId = 1, albumId = 1)
        val result2 = useCase(photoId = 1, albumId = 1)

        // Then
        assertTrue(result1.isSuccess)
        assertTrue(result2.isSuccess)
        // Should only have one junction entry (INSERT OR REPLACE)
        assertEquals(1, albumRepository.junctions.count { it.first == 1L && it.second == 1L })
    }

    // ========== RemovePhotoFromAlbumUseCase Tests ==========

    @Test
    fun `RemovePhotoFromAlbumUseCase removes photo from album successfully`() = runTest {
        // Given
        val albumRepository = MockAlbumRepository()
        val photoRepository = MockPhotoRepository()
        
        val album = createTestAlbum(1, "Test Album")
        val photo = createTestPhoto(1)
        albumRepository.albums.add(album)
        photoRepository.photos.add(photo)
        albumRepository.junctions.add(Pair(1L, 1L))
        
        val useCase = RemovePhotoFromAlbumUseCase(albumRepository)

        // When
        val result = useCase(photoId = 1, albumId = 1)

        // Then
        assertTrue(result.isSuccess)
        assertFalse(albumRepository.junctions.any { it.first == 1L && it.second == 1L })
    }

    @Test
    fun `RemovePhotoFromAlbumUseCase succeeds even if photo not in album`() = runTest {
        // Given
        val albumRepository = MockAlbumRepository()
        val useCase = RemovePhotoFromAlbumUseCase(albumRepository)

        // When
        val result = useCase(photoId = 1, albumId = 1)

        // Then
        // Should succeed silently (idempotent)
        assertTrue(result.isSuccess)
    }

    @Test
    fun `RemovePhotoFromAlbumUseCase does not affect other albums`() = runTest {
        // Given
        val albumRepository = MockAlbumRepository()
        albumRepository.junctions.add(Pair(1L, 1L)) // Photo 1 in Album 1
        albumRepository.junctions.add(Pair(1L, 2L)) // Photo 1 in Album 2
        
        val useCase = RemovePhotoFromAlbumUseCase(albumRepository)

        // When
        val result = useCase(photoId = 1, albumId = 1)

        // Then
        assertTrue(result.isSuccess)
        assertFalse(albumRepository.junctions.any { it.first == 1L && it.second == 1L })
        assertTrue(albumRepository.junctions.any { it.first == 1L && it.second == 2L })
    }

    // ========== DeleteAlbumUseCase Tests ==========

    @Test
    fun `DeleteAlbumUseCase deletes album successfully`() = runTest {
        // Given
        val albumRepository = MockAlbumRepository()
        val album = createTestAlbum(1, "Test Album")
        albumRepository.albums.add(album)
        
        val useCase = DeleteAlbumUseCase(albumRepository)

        // When
        val result = useCase(albumId = 1)

        // Then
        assertTrue(result.isSuccess)
        assertEquals(0, albumRepository.albums.size)
    }

    @Test
    fun `DeleteAlbumUseCase removes all photo-album junctions`() = runTest {
        // Given
        val albumRepository = MockAlbumRepository()
        val album = createTestAlbum(1, "Test Album")
        albumRepository.albums.add(album)
        albumRepository.junctions.add(Pair(1L, 1L))
        albumRepository.junctions.add(Pair(2L, 1L))
        
        val useCase = DeleteAlbumUseCase(albumRepository)

        // When
        val result = useCase(albumId = 1)

        // Then
        assertTrue(result.isSuccess)
        assertEquals(0, albumRepository.albums.size)
        // Junctions should be removed by CASCADE (repository handles this)
        assertEquals(0, albumRepository.junctions.count { it.second == 1L })
    }

    @Test
    fun `DeleteAlbumUseCase succeeds even if album does not exist`() = runTest {
        // Given
        val albumRepository = MockAlbumRepository()
        val useCase = DeleteAlbumUseCase(albumRepository)

        // When
        val result = useCase(albumId = 999)

        // Then
        // Should succeed silently (idempotent)
        assertTrue(result.isSuccess)
    }

    @Test
    fun `DeleteAlbumUseCase handles repository errors`() = runTest {
        // Given
        val albumRepository = MockAlbumRepository(shouldThrowError = true)
        val useCase = DeleteAlbumUseCase(albumRepository)

        // When
        val result = useCase(albumId = 1)

        // Then
        assertTrue(result.isFailure)
    }

    // ========== UpdateAlbumCoverUseCase Tests ==========

    @Test
    fun `UpdateAlbumCoverUseCase sets cover photo successfully`() = runTest {
        // Given
        val photoRepository = MockPhotoRepository()
        val albumRepository = MockAlbumRepository(photoRepository = photoRepository)
        
        val album = createTestAlbum(1, "Test Album")
        val photo = createTestPhoto(1)
        albumRepository.albums.add(album)
        photoRepository.photos.add(photo)
        albumRepository.junctions.add(Pair(1L, 1L))
        
        val useCase = UpdateAlbumCoverUseCase(albumRepository, photoRepository)

        // When
        val result = useCase(albumId = 1, photoId = 1)

        // Then
        assertTrue(result.isSuccess)
        assertEquals(1L, albumRepository.albums[0].coverPhotoId)
    }

    @Test
    fun `UpdateAlbumCoverUseCase fails when photo not in album`() = runTest {
        // Given
        val albumRepository = MockAlbumRepository()
        val photoRepository = MockPhotoRepository()
        
        val album = createTestAlbum(1, "Test Album")
        val photo = createTestPhoto(1)
        albumRepository.albums.add(album)
        photoRepository.photos.add(photo)
        // Photo exists but NOT in album
        
        val useCase = UpdateAlbumCoverUseCase(albumRepository, photoRepository)

        // When
        val result = useCase(albumId = 1, photoId = 1)

        // Then
        assertTrue(result.isFailure)
        assertEquals("Photo must be in the album to set as cover", result.exceptionOrNull()?.message)
    }

    @Test
    fun `UpdateAlbumCoverUseCase fails when album does not exist`() = runTest {
        // Given
        val albumRepository = MockAlbumRepository()
        val photoRepository = MockPhotoRepository()
        
        val useCase = UpdateAlbumCoverUseCase(albumRepository, photoRepository)

        // When
        val result = useCase(albumId = 999, photoId = 1)

        // Then
        assertTrue(result.isFailure)
        assertEquals("Album not found", result.exceptionOrNull()?.message)
    }

    @Test
    fun `UpdateAlbumCoverUseCase fails when photo does not exist`() = runTest {
        // Given
        val albumRepository = MockAlbumRepository()
        val photoRepository = MockPhotoRepository()
        val album = createTestAlbum(1, "Test Album")
        albumRepository.albums.add(album)
        
        val useCase = UpdateAlbumCoverUseCase(albumRepository, photoRepository)

        // When
        val result = useCase(albumId = 1, photoId = 999)

        // Then
        assertTrue(result.isFailure)
        assertEquals("Photo not found", result.exceptionOrNull()?.message)
    }

    @Test
    fun `UpdateAlbumCoverUseCase can clear cover photo`() = runTest {
        // Given
        val albumRepository = MockAlbumRepository()
        val photoRepository = MockPhotoRepository()
        val album = createTestAlbum(1, "Test Album", coverPhotoId = 1)
        albumRepository.albums.add(album)
        
        val useCase = UpdateAlbumCoverUseCase(albumRepository, photoRepository)

        // When
        val result = useCase(albumId = 1, photoId = null)

        // Then
        assertTrue(result.isSuccess)
        assertNull(albumRepository.albums[0].coverPhotoId)
    }

    // ========== Helper Methods & Mock Repositories ==========

    private fun createTestAlbum(
        id: Long,
        name: String,
        coverPhotoId: Long? = null,
        dateCreated: Long = System.currentTimeMillis()
    ): Album {
        return Album(
            id = id,
            name = name,
            coverPhotoId = coverPhotoId,
            dateCreated = dateCreated,
            dateModified = dateCreated
        )
    }

    private fun createTestPhoto(id: Long): Photo {
        return Photo(
            id = id,
            path = "/test/photo$id.jpg",
            fileName = "photo$id.jpg",
            dateTaken = System.currentTimeMillis(),
            dateModified = System.currentTimeMillis(),
            fileSize = 1024L,
            width = 1920,
            height = 1080,
            mimeType = "image/jpeg",
            isFavorite = false
        )
    }
}

/**
 * Mock AlbumRepository for testing use cases.
 */
class MockAlbumRepository(
    private val shouldThrowError: Boolean = false,
    private val photoRepository: MockPhotoRepository? = null
) : AlbumRepository {
    val albums = mutableListOf<Album>()
    val junctions = mutableListOf<Pair<Long, Long>>() // (photoId, albumId)

    override suspend fun getAllAlbums(): List<Album> {
        if (shouldThrowError) throw Exception("Repository error")
        return albums.toList()
    }

    override suspend fun getAlbumById(id: Long): Album? {
        if (shouldThrowError) throw Exception("Repository error")
        return albums.find { it.id == id }
    }

    override suspend fun insertAlbum(album: Album): Long {
        if (shouldThrowError) throw Exception("Repository error")
        val newId = (albums.maxOfOrNull { it.id } ?: 0) + 1
        val newAlbum = album.copy(id = newId)
        albums.add(newAlbum)
        return newId
    }

    override suspend fun updateAlbum(album: Album) {
        if (shouldThrowError) throw Exception("Repository error")
        val index = albums.indexOfFirst { it.id == album.id }
        if (index != -1) {
            albums[index] = album
        }
    }

    override suspend fun deleteAlbum(id: Long) {
        if (shouldThrowError) throw Exception("Repository error")
        albums.removeIf { it.id == id }
        junctions.removeIf { it.second == id } // CASCADE delete
    }

    override suspend fun getPhotosInAlbum(albumId: Long): List<Photo> {
        if (shouldThrowError) throw Exception("Repository error")
        // Return photos that are in this album based on junctions
        val photoIds = junctions.filter { it.second == albumId }.map { it.first }
        return photoRepository?.photos?.filter { it.id in photoIds } ?: emptyList()
    }

    override suspend fun addPhotoToAlbum(photoId: Long, albumId: Long) {
        if (shouldThrowError) throw Exception("Repository error")
        // Remove existing junction (INSERT OR REPLACE behavior)
        junctions.removeIf { it.first == photoId && it.second == albumId }
        junctions.add(Pair(photoId, albumId))
    }

    override suspend fun removePhotoFromAlbum(photoId: Long, albumId: Long) {
        if (shouldThrowError) throw Exception("Repository error")
        junctions.removeIf { it.first == photoId && it.second == albumId }
    }

    override fun observeAlbums(): kotlinx.coroutines.flow.Flow<List<Album>> {
        if (shouldThrowError) throw Exception("Repository error")
        return kotlinx.coroutines.flow.flowOf(albums.toList())
    }
    
    override fun observePhotosInAlbum(albumId: Long): kotlinx.coroutines.flow.Flow<List<Photo>> {
        val photoIds = junctions.filter { it.second == albumId }.map { it.first }
        val photos = photoRepository?.photos?.filter { it.id in photoIds } ?: emptyList()
        return kotlinx.coroutines.flow.flowOf(photos)
    }
    
    override suspend fun getAlbumCountForPhoto(photoId: Long) = junctions.count { it.first == photoId }
}

/**
 * Mock PhotoRepository for testing use cases.
 */
class MockPhotoRepository : PhotoRepository {
    val photos = mutableListOf<Photo>()

    override suspend fun getAllPhotos() = photos.toList()
    override suspend fun getPhotoById(id: Long) = photos.find { it.id == id }
    override suspend fun insertPhoto(photo: Photo) = throw NotImplementedError()
    override suspend fun updatePhoto(photo: Photo) = throw NotImplementedError()
    override suspend fun deletePhoto(id: Long) = throw NotImplementedError()
    override fun observePhotos() = throw NotImplementedError()
    override suspend fun searchPhotos(query: String, limit: Int, offset: Int) = throw NotImplementedError()
    override suspend fun filterByDate(startDate: Long?, endDate: Long?, limit: Int, offset: Int) = throw NotImplementedError()
    override suspend fun filterByCamera(cameraModel: String, limit: Int, offset: Int) = throw NotImplementedError()
    override suspend fun filterByTags(tagIds: List<Long>, limit: Int, offset: Int) = throw NotImplementedError()
    override suspend fun getCameraModels() = throw NotImplementedError()
    override suspend fun getFavoritePhotos() = throw NotImplementedError()
    override suspend fun toggleFavorite(photoId: Long) = throw NotImplementedError()
    override suspend fun getPhotos(limit: Int, offset: Int, sortBy: com.photogallery.domain.repository.SortBy) = throw NotImplementedError()
}
