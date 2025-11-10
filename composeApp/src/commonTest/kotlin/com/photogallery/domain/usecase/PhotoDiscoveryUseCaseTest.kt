package com.photogallery.domain.usecase

import com.photogallery.domain.model.Photo
import com.photogallery.domain.repository.PhotoRepository
import com.photogallery.platform.IFileSystemAccess
import com.photogallery.platform.PhotoFile
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Tests for PhotoDiscoveryUseCase.
 * This use case orchestrates photo discovery from the file system
 * and syncs them with the database.
 */
class PhotoDiscoveryUseCaseTest {
    
    @Test
    fun `discoverPhotos returns success when photos are found`() = runTest {
        // Given
        val mockFileSystem = MockFileSystemAccess(
            photos = listOf(
                PhotoFile(
                    path = "/storage/photo1.jpg",
                    fileName = "photo1.jpg",
                    dateTaken = 1699459200000L,
                    fileSize = 1024000,
                    width = 1920,
                    height = 1080,
                    mimeType = "image/jpeg"
                ),
                PhotoFile(
                    path = "/storage/photo2.jpg",
                    fileName = "photo2.jpg",
                    dateTaken = 1699545600000L,
                    fileSize = 2048000,
                    width = 3840,
                    height = 2160,
                    mimeType = "image/jpeg"
                )
            )
        )
        val mockRepo = MockPhotoRepository()
        val useCase = PhotoDiscoveryUseCase(mockFileSystem, mockRepo)
        
        // When
        val result = useCase.execute()
        
        // Then
        assertTrue(result.isSuccess, "Discovery should succeed")
        assertEquals(2, result.getOrNull(), "Should discover 2 photos")
        assertEquals(2, mockRepo.photos.size, "Should insert 2 photos into database")
    }
    
    @Test
    fun `discoverPhotos returns empty list when no photos exist`() = runTest {
        // Given
        val mockFileSystem = MockFileSystemAccess(photos = emptyList())
        val mockRepo = MockPhotoRepository()
        val useCase = PhotoDiscoveryUseCase(mockFileSystem, mockRepo)
        
        // When
        val result = useCase.execute()
        
        // Then
        assertTrue(result.isSuccess)
        assertEquals(0, result.getOrNull())
        assertTrue(mockRepo.photos.isEmpty())
    }
    
    @Test
    fun `discoverPhotos filters duplicate photos by path`() = runTest {
        // Given
        val existingPhoto = Photo(
            id = 1,
            path = "/storage/photo1.jpg",
            fileName = "photo1.jpg",
            dateTaken = 1699459200000L,
            dateModified = 1699459200000L,
            fileSize = 1024000,
            width = 1920,
            height = 1080,
            mimeType = "image/jpeg",
            isFavorite = false
        )
        val mockFileSystem = MockFileSystemAccess(
            photos = listOf(
                PhotoFile(
                    path = "/storage/photo1.jpg", // Duplicate
                    fileName = "photo1.jpg",
                    dateTaken = 1699459200000L,
                    fileSize = 1024000,
                    width = 1920,
                    height = 1080,
                    mimeType = "image/jpeg"
                ),
                PhotoFile(
                    path = "/storage/photo2.jpg", // New
                    fileName = "photo2.jpg",
                    dateTaken = 1699545600000L,
                    fileSize = 2048000,
                    width = 3840,
                    height = 2160,
                    mimeType = "image/jpeg"
                )
            )
        )
        val mockRepo = MockPhotoRepository(existingPhotos = listOf(existingPhoto))
        val useCase = PhotoDiscoveryUseCase(mockFileSystem, mockRepo)
        
        // When
        val result = useCase.execute()
        
        // Then
        assertTrue(result.isSuccess)
        assertEquals(1, result.getOrNull(), "Should discover only 1 new photo")
        assertEquals(2, mockRepo.photos.size, "Should have 2 total photos (1 existing + 1 new)")
    }
    
    @Test
    fun `discoverPhotos handles file system errors gracefully`() = runTest {
        // Given
        val mockFileSystem = MockFileSystemAccess(shouldThrowError = true)
        val mockRepo = MockPhotoRepository()
        val useCase = PhotoDiscoveryUseCase(mockFileSystem, mockRepo)
        
        // When
        val result = useCase.execute()
        
        // Then
        assertTrue(result.isFailure, "Should return failure on error")
        assertTrue(mockRepo.photos.isEmpty(), "Should not insert any photos on error")
    }
    
    @Test
    fun `discoverPhotos sorts photos by date taken descending`() = runTest {
        // Given
        val mockFileSystem = MockFileSystemAccess(
            photos = listOf(
                PhotoFile(
                    path = "/storage/photo1.jpg",
                    fileName = "photo1.jpg",
                    dateTaken = 1699459200000L, // Older
                    fileSize = 1024000,
                    width = 1920,
                    height = 1080,
                    mimeType = "image/jpeg"
                ),
                PhotoFile(
                    path = "/storage/photo2.jpg",
                    fileName = "photo2.jpg",
                    dateTaken = 1699545600000L, // Newer
                    fileSize = 2048000,
                    width = 3840,
                    height = 2160,
                    mimeType = "image/jpeg"
                )
            )
        )
        val mockRepo = MockPhotoRepository()
        val useCase = PhotoDiscoveryUseCase(mockFileSystem, mockRepo)
        
        // When
        useCase.execute()
        
        // Then
        val photos = mockRepo.photos
        assertTrue(photos[0].dateTaken > photos[1].dateTaken, "First photo should be newer")
    }
}

// Mock implementations for testing

private class MockFileSystemAccess(
    private val photos: List<PhotoFile> = emptyList(),
    private val shouldThrowError: Boolean = false
) : IFileSystemAccess {
    
    override suspend fun getPhotos(): List<PhotoFile> {
        if (shouldThrowError) {
            throw Exception("File system access error")
        }
        return photos
    }
    
    override suspend fun readPhotoBytes(path: String): ByteArray {
        return ByteArray(0)
    }
}

private class MockPhotoRepository(
    existingPhotos: List<Photo> = emptyList()
) : PhotoRepository {
    
    val photos = existingPhotos.toMutableList()
    
    override suspend fun insertPhoto(photo: Photo): Long {
        photos.add(photo)
        return photo.id
    }
    
    override suspend fun getPhotoById(id: Long): Photo? {
        return photos.find { it.id == id }
    }
    
    override suspend fun getAllPhotos(): List<Photo> {
        return photos
    }
    
    override suspend fun getPhotos(limit: Int, offset: Int, sortBy: com.photogallery.domain.repository.SortBy): List<Photo> {
        return photos
    }
    
    override suspend fun deletePhoto(id: Long) {
        photos.removeAll { it.id == id }
    }
    
    override suspend fun updatePhoto(photo: Photo) {
        val index = photos.indexOfFirst { it.id == photo.id }
        if (index >= 0) {
            photos[index] = photo
        }
    }
    
    override fun observePhotos(): Flow<List<Photo>> {
        return flowOf(photos)
    }
    
    override suspend fun searchPhotos(query: String, limit: Int, offset: Int): List<Photo> {
        return photos.filter { it.fileName.contains(query, ignoreCase = true) }
            .drop(offset)
            .take(limit)
    }
    
    override suspend fun filterByDate(startDate: Long?, endDate: Long?, limit: Int, offset: Int): List<Photo> {
        return photos.filter { photo ->
            (startDate == null || photo.dateTaken >= startDate) &&
            (endDate == null || photo.dateTaken <= endDate)
        }.drop(offset).take(limit)
    }
    
    override suspend fun filterByCamera(cameraModel: String, limit: Int, offset: Int): List<Photo> {
        return emptyList()
    }
    
    override suspend fun filterByTags(tagIds: List<Long>, limit: Int, offset: Int): List<Photo> {
        return emptyList()
    }
    
    override suspend fun getCameraModels(): List<String> {
        return emptyList()
    }
    
    override suspend fun getFavoritePhotos(): List<Photo> {
        return photos.filter { it.isFavorite }
    }
    
    override suspend fun toggleFavorite(photoId: Long) {
        val photo = photos.find { it.id == photoId }
        if (photo != null) {
            val index = photos.indexOf(photo)
            photos[index] = photo.copy(isFavorite = !photo.isFavorite)
        }
    }
}
