package com.photogallery.domain.service

import com.photogallery.domain.usecase.PhotoDiscoveryUseCase
import com.photogallery.platform.IPermissionHandler
import com.photogallery.platform.PermissionStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.toList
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
        
        // When
        val progressUpdates = mutableListOf<IndexProgress>()
        indexer.observeProgress().collect { progress ->
            progressUpdates.add(progress)
            if (progress is IndexProgress.Completed) {
                return@collect
            }
        }
        
        // Trigger indexing
        indexer.indexPhotos()
        
        // Then
        assertTrue(progressUpdates.any { it is IndexProgress.Started }, "Should emit Started")
        assertTrue(progressUpdates.any { it is IndexProgress.Discovering }, "Should emit Discovering")
        assertTrue(progressUpdates.any { it is IndexProgress.Completed }, "Should emit Completed")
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
) {
    var callCount = 0
    
    suspend fun execute(): Result<Int> {
        callCount++
        return if (shouldFail) {
            Result.failure(Exception("Discovery failed"))
        } else {
            Result.success(discoveredCount)
        }
    }
}

/**
 * Sealed class representing photo indexing progress states.
 */
sealed class IndexProgress {
    object Idle : IndexProgress()
    object Started : IndexProgress()
    object CheckingPermissions : IndexProgress()
    object Discovering : IndexProgress()
    data class Completed(val photosDiscovered: Int) : IndexProgress()
    data class Error(val message: String) : IndexProgress()
}
