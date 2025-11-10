package com.photogallery.domain.service

import com.photogallery.domain.usecase.IPhotoDiscoveryUseCase
import com.photogallery.domain.usecase.PhotoDiscoveryUseCase
import com.photogallery.platform.IPermissionHandler
import com.photogallery.platform.PermissionStatus
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Tests for PhotoIndexer service.
 * This service orchestrates the complete photo indexing workflow including
 * permission checking, photo discovery, and progress reporting.
 */
class PhotoIndexerTest {
    
    @Test
    fun `indexPhotos requests permission before discovering photos`() = runTest {
        // Given
        val mockPermissionHandler = MockPermissionHandler(
            initialStatus = PermissionStatus.NotDetermined
        )
        val mockDiscoveryUseCase = MockPhotoDiscoveryUseCase(discoveredCount = 5)
        val indexer = PhotoIndexer(mockDiscoveryUseCase, mockPermissionHandler)
        
        // When
        val result = indexer.indexPhotos()
        
        // Then
        assertTrue(mockPermissionHandler.permissionRequested, "Should request permission")
        assertTrue(result.isSuccess, "Should succeed after permission granted")
        assertEquals(5, result.getOrNull(), "Should discover 5 photos")
    }
    
    @Test
    fun `indexPhotos fails when permission denied`() = runTest {
        // Given
        val mockPermissionHandler = MockPermissionHandler(
            initialStatus = PermissionStatus.Denied,
            shouldGrantWhenRequested = false
        )
        val mockDiscoveryUseCase = MockPhotoDiscoveryUseCase(discoveredCount = 5)
        val indexer = PhotoIndexer(mockDiscoveryUseCase, mockPermissionHandler)
        
        // When
        val result = indexer.indexPhotos()
        
        // Then
        assertTrue(result.isFailure, "Should fail when permission denied")
        assertEquals(0, mockDiscoveryUseCase.callCount, "Should not call discovery when denied")
    }
    
    @Test
    fun `indexPhotos skips permission check when already granted`() = runTest {
        // Given
        val mockPermissionHandler = MockPermissionHandler(
            initialStatus = PermissionStatus.Granted
        )
        val mockDiscoveryUseCase = MockPhotoDiscoveryUseCase(discoveredCount = 10)
        val indexer = PhotoIndexer(mockDiscoveryUseCase, mockPermissionHandler)
        
        // When
        val result = indexer.indexPhotos()
        
        // Then
        assertTrue(result.isSuccess, "Should succeed with granted permission")
        assertEquals(10, result.getOrNull(), "Should discover 10 photos")
        assertEquals(1, mockDiscoveryUseCase.callCount, "Should call discovery once")
    }
    
    @Test
    fun `indexPhotos emits progress updates during indexing`() = runTest {
        // Given
        val mockPermissionHandler = MockPermissionHandler(
            initialStatus = PermissionStatus.Granted
        )
        val mockDiscoveryUseCase = MockPhotoDiscoveryUseCase(discoveredCount = 20)
        val indexer = PhotoIndexer(mockDiscoveryUseCase, mockPermissionHandler)
        
        // Observe initial state
        val initialProgress = indexer.observeProgress().first()
        assertTrue(initialProgress is IndexProgress.Idle, "Should start in Idle state")
        
        // When - Trigger indexing
        val result = indexer.indexPhotos()
        
        // Then
        assertTrue(result.isSuccess, "Indexing should succeed")
        assertEquals(20, result.getOrNull(), "Should discover 20 photos")
        
        // Check final progress state
        val finalProgress = indexer.observeProgress().first()
        assertTrue(finalProgress is IndexProgress.Completed, "Should end in Completed state")
        assertEquals(20, (finalProgress as IndexProgress.Completed).photosDiscovered)
    }
    
    @Test
    fun `indexPhotos handles discovery errors gracefully`() = runTest {
        // Given
        val mockPermissionHandler = MockPermissionHandler(
            initialStatus = PermissionStatus.Granted
        )
        val mockDiscoveryUseCase = MockPhotoDiscoveryUseCase(shouldFail = true)
        val indexer = PhotoIndexer(mockDiscoveryUseCase, mockPermissionHandler)
        
        // When
        val result = indexer.indexPhotos()
        
        // Then
        assertTrue(result.isFailure, "Should fail when discovery fails")
        
        // Check that error progress was emitted
        val finalProgress = indexer.observeProgress().first()
        assertTrue(finalProgress is IndexProgress.Error, "Should emit Error progress")
    }
    
    @Test
    fun `indexPhotos can be called multiple times`() = runTest {
        // Given
        val mockPermissionHandler = MockPermissionHandler(
            initialStatus = PermissionStatus.Granted
        )
        val mockDiscoveryUseCase = MockPhotoDiscoveryUseCase(discoveredCount = 5)
        val indexer = PhotoIndexer(mockDiscoveryUseCase, mockPermissionHandler)
        
        // When
        val result1 = indexer.indexPhotos()
        val result2 = indexer.indexPhotos()
        
        // Then
        assertTrue(result1.isSuccess, "First call should succeed")
        assertTrue(result2.isSuccess, "Second call should succeed")
        assertEquals(2, mockDiscoveryUseCase.callCount, "Should call discovery twice")
    }
}

// Mock implementations

private class MockPermissionHandler(
    private var initialStatus: PermissionStatus,
    private val shouldGrantWhenRequested: Boolean = true
) : IPermissionHandler {
    
    var permissionRequested = false
    private var currentStatus = initialStatus
    
    override suspend fun checkPermission(): PermissionStatus {
        return currentStatus
    }
    
    override suspend fun requestPermission(): PermissionStatus {
        permissionRequested = true
        if (shouldGrantWhenRequested && currentStatus == PermissionStatus.NotDetermined) {
            currentStatus = PermissionStatus.Granted
        }
        return currentStatus
    }
}

private class MockPhotoDiscoveryUseCase(
    private val discoveredCount: Int = 0,
    private val shouldFail: Boolean = false
) : IPhotoDiscoveryUseCase {
    var callCount = 0
    
    private val useCase = PhotoDiscoveryUseCase(
        fileSystemAccess = object : com.photogallery.platform.IFileSystemAccess {
            override suspend fun getPhotos() = if (shouldFail) {
                throw Exception("Discovery failed")
            } else {
                List(discoveredCount) { index ->
                    com.photogallery.platform.PhotoFile(
                        path = "/storage/photo$index.jpg",
                        fileName = "photo$index.jpg",
                        dateTaken = System.currentTimeMillis(),
                        fileSize = 1024000,
                        width = 1920,
                        height = 1080,
                        mimeType = "image/jpeg"
                    )
                }
            }
            override suspend fun readPhotoBytes(path: String) = ByteArray(0)
        },
        photoRepository = object : com.photogallery.domain.repository.PhotoRepository {
            private val photos = mutableListOf<com.photogallery.domain.model.Photo>()
            
            override suspend fun getAllPhotos() = photos.toList()
            override suspend fun getPhotos(limit: Int, offset: Int, sortBy: com.photogallery.domain.repository.SortBy) = photos.toList()
            override suspend fun getPhotoById(id: Long) = photos.find { it.id == id }
            override suspend fun insertPhoto(photo: com.photogallery.domain.model.Photo): Long {
                photos.add(photo)
                return photo.id
            }
            override suspend fun updatePhoto(photo: com.photogallery.domain.model.Photo) {}
            override suspend fun deletePhoto(id: Long) {}
            override fun observePhotos() = kotlinx.coroutines.flow.flowOf(photos.toList())
            override suspend fun searchPhotos(query: String, limit: Int, offset: Int) = emptyList<com.photogallery.domain.model.Photo>()
            override suspend fun filterByDate(startDate: Long?, endDate: Long?, limit: Int, offset: Int) = emptyList<com.photogallery.domain.model.Photo>()
            override suspend fun filterByCamera(cameraModel: String, limit: Int, offset: Int) = emptyList<com.photogallery.domain.model.Photo>()
            override suspend fun filterByTags(tagIds: List<Long>, limit: Int, offset: Int) = emptyList<com.photogallery.domain.model.Photo>()
            override suspend fun getCameraModels() = emptyList<String>()
            override suspend fun getFavoritePhotos() = emptyList<com.photogallery.domain.model.Photo>()
            override suspend fun toggleFavorite(photoId: Long) {}
        }
    )
    
    override suspend fun execute(): Result<Int> {
        callCount++
        return useCase.execute()
    }
}
