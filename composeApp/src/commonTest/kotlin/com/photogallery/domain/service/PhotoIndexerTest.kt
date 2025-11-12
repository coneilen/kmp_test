package com.photogallery.domain.service

import com.photogallery.domain.service.IndexProgress
import com.photogallery.domain.service.PhotoIndexer
import com.photogallery.domain.usecase.IPhotoDiscoveryUseCase
import com.photogallery.platform.IPermissionHandler
import com.photogallery.platform.PermissionStatus
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.test.resetMain

@OptIn(ExperimentalCoroutinesApi::class)
class PhotoIndexerTest {

    private val testDispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `observeProgress starts with Idle state`() = runTest {
        // Given
        val indexer = PhotoIndexer(
            photoDiscoveryUseCase = MockPhotoDiscoveryUseCase(),
            permissionHandler = MockPermissionHandler(PermissionStatus.Granted)
        )

        // When
        val initialState = indexer.observeProgress().first()

        // Then
        assertEquals(IndexProgress.Idle, initialState)
    }

    @Test
    fun `indexPhotos returns success when permission granted`() = runTest {
        // Given
        val indexer = PhotoIndexer(
            photoDiscoveryUseCase = MockPhotoDiscoveryUseCase(discoveredCount = 5),
            permissionHandler = MockPermissionHandler(PermissionStatus.Granted)
        )

        // When
        val result = indexer.indexPhotos()

        // Then
        assert(result.isSuccess)
        assertEquals(5, result.getOrNull())
    }

    @Test
    fun `indexPhotos returns failure when permission denied`() = runTest {
        // Given
        val indexer = PhotoIndexer(
            photoDiscoveryUseCase = MockPhotoDiscoveryUseCase(),
            permissionHandler = MockPermissionHandler(PermissionStatus.Denied)
        )

        // When
        val result = indexer.indexPhotos()

        // Then
        assert(result.isFailure)
        assertIs<SecurityException>(result.exceptionOrNull())
    }

    @Test
    fun `indexPhotos returns failure on discovery error`() = runTest {
        // Given
        val indexer = PhotoIndexer(
            photoDiscoveryUseCase = MockPhotoDiscoveryUseCase(shouldFail = true),
            permissionHandler = MockPermissionHandler(PermissionStatus.Granted)
        )

        // When
        val result = indexer.indexPhotos()

        // Then
        assert(result.isFailure)
    }

    @Test
    fun `indexPhotos emits correct progress states`() = runTest {
        // Given
        val discoveredCount = 10
        val indexer = PhotoIndexer(
            photoDiscoveryUseCase = MockPhotoDiscoveryUseCase(discoveredCount = discoveredCount),
            permissionHandler = MockPermissionHandler(PermissionStatus.Granted)
        )
        
        // When - execute and wait for completion
        val result = indexer.indexPhotos()
        testDispatcher.scheduler.advanceUntilIdle()

        // Then - verify successful completion
        assert(result.isSuccess)
        assertEquals(discoveredCount, result.getOrNull())
        
        // Verify final state is Completed
        val finalState = indexer.observeProgress().first()
        assertIs<IndexProgress.Completed>(finalState)
        assertEquals(discoveredCount, (finalState as IndexProgress.Completed).photosDiscovered)
    }
}

// Mock Implementations

private class MockPermissionHandler(private val status: PermissionStatus) : IPermissionHandler {
    override suspend fun checkPermission() = status
    override suspend fun requestPermission() = status
}

private class MockPhotoDiscoveryUseCase(
    private val discoveredCount: Int = 0,
    private val shouldFail: Boolean = false
) : IPhotoDiscoveryUseCase {
    override suspend fun execute(): Result<Int> {
        return if (shouldFail) {
            Result.failure(Exception("Discovery failed"))
        } else {
            Result.success(discoveredCount)
        }
    }
}
