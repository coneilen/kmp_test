package com.photogallery.platform

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Tests for IShareHandler interface
 * These tests verify the share handler contract
 */
class ShareHandlerTest {
    
    // ==================== Single Photo Share Tests ====================
    
    @Test
    fun `sharePhoto with valid path succeeds`() = runTest {
        // Given
        val handler = MockShareHandler()
        val photoPath = "/storage/photos/test.jpg"
        val mimeType = "image/jpeg"
        
        // When
        val result = handler.sharePhoto(photoPath, mimeType)
        
        // Then
        assertTrue(result.isSuccess)
        assertEquals(1, handler.sharePhotoCallCount)
        assertEquals(photoPath, handler.lastSharedPhotoPath)
        assertEquals(mimeType, handler.lastSharedMimeType)
    }
    
    @Test
    fun `sharePhoto with non-existent file fails`() = runTest {
        // Given
        val handler = MockShareHandler()
        handler.shouldFail = true
        val photoPath = "/non/existent/photo.jpg"
        val mimeType = "image/jpeg"
        
        // When
        val result = handler.sharePhoto(photoPath, mimeType)
        
        // Then
        assertTrue(result.isFailure)
        assertEquals(1, handler.sharePhotoCallCount)
    }
    
    @Test
    fun `sharePhoto with empty path fails`() = runTest {
        // Given
        val handler = MockShareHandler()
        handler.shouldFail = true
        val photoPath = ""
        val mimeType = "image/jpeg"
        
        // When
        val result = handler.sharePhoto(photoPath, mimeType)
        
        // Then
        assertTrue(result.isFailure)
    }
    
    @Test
    fun `sharePhoto with various MIME types succeeds`() = runTest {
        // Given
        val handler = MockShareHandler()
        
        // When & Then - JPEG
        var result = handler.sharePhoto("/path/photo.jpg", "image/jpeg")
        assertTrue(result.isSuccess)
        
        // When & Then - PNG
        result = handler.sharePhoto("/path/photo.png", "image/png")
        assertTrue(result.isSuccess)
        
        // When & Then - HEIC
        result = handler.sharePhoto("/path/photo.heic", "image/heic")
        assertTrue(result.isSuccess)
    }
    
    // ==================== Multiple Photos Share Tests ====================
    
    @Test
    fun `sharePhotos with valid paths succeeds`() = runTest {
        // Given
        val handler = MockShareHandler()
        val photoPaths = listOf(
            "/storage/photos/photo1.jpg",
            "/storage/photos/photo2.jpg",
            "/storage/photos/photo3.jpg"
        )
        val mimeTypes = listOf("image/jpeg", "image/jpeg", "image/jpeg")
        
        // When
        val result = handler.sharePhotos(photoPaths, mimeTypes)
        
        // Then
        assertTrue(result.isSuccess)
        assertEquals(3, result.getOrNull())
        assertEquals(1, handler.sharePhotosCallCount)
        assertEquals(photoPaths, handler.lastSharedPhotoPaths)
        assertEquals(mimeTypes, handler.lastSharedMimeTypes)
    }
    
    @Test
    fun `sharePhotos with empty list fails`() = runTest {
        // Given
        val handler = MockShareHandler()
        handler.shouldFail = true
        val photoPaths = emptyList<String>()
        val mimeTypes = emptyList<String>()
        
        // When
        val result = handler.sharePhotos(photoPaths, mimeTypes)
        
        // Then
        assertTrue(result.isFailure)
    }
    
    @Test
    fun `sharePhotos with mismatched lists fails`() = runTest {
        // Given
        val handler = MockShareHandler()
        handler.shouldFail = true
        val photoPaths = listOf("/path/photo1.jpg", "/path/photo2.jpg")
        val mimeTypes = listOf("image/jpeg") // Only one MIME type
        
        // When
        val result = handler.sharePhotos(photoPaths, mimeTypes)
        
        // Then
        assertTrue(result.isFailure)
    }
    
    @Test
    fun `sharePhotos with mixed MIME types succeeds`() = runTest {
        // Given
        val handler = MockShareHandler()
        val photoPaths = listOf(
            "/storage/photos/photo1.jpg",
            "/storage/photos/photo2.png",
            "/storage/photos/photo3.heic"
        )
        val mimeTypes = listOf("image/jpeg", "image/png", "image/heic")
        
        // When
        val result = handler.sharePhotos(photoPaths, mimeTypes)
        
        // Then
        assertTrue(result.isSuccess)
        assertEquals(3, result.getOrNull())
    }
    
    @Test
    fun `sharePhotos handles partial failures gracefully`() = runTest {
        // Given
        val handler = MockShareHandler()
        handler.shouldReturnPartialSuccess = true
        handler.partialSuccessCount = 2
        val photoPaths = listOf(
            "/storage/photos/photo1.jpg",
            "/storage/photos/invalid.jpg",
            "/storage/photos/photo3.jpg"
        )
        val mimeTypes = listOf("image/jpeg", "image/jpeg", "image/jpeg")
        
        // When
        val result = handler.sharePhotos(photoPaths, mimeTypes)
        
        // Then
        assertTrue(result.isSuccess)
        assertEquals(2, result.getOrNull()) // Only 2 succeeded
    }
    
    @Test
    fun `sharePhotos with single photo succeeds`() = runTest {
        // Given
        val handler = MockShareHandler()
        val photoPaths = listOf("/storage/photos/photo.jpg")
        val mimeTypes = listOf("image/jpeg")
        
        // When
        val result = handler.sharePhotos(photoPaths, mimeTypes)
        
        // Then
        assertTrue(result.isSuccess)
        assertEquals(1, result.getOrNull())
    }
    
    @Test
    fun `sharePhotos with large batch succeeds`() = runTest {
        // Given
        val handler = MockShareHandler()
        val photoPaths = (1..50).map { "/storage/photos/photo$it.jpg" }
        val mimeTypes = (1..50).map { "image/jpeg" }
        
        // When
        val result = handler.sharePhotos(photoPaths, mimeTypes)
        
        // Then
        assertTrue(result.isSuccess)
        assertEquals(50, result.getOrNull())
    }
    
    // ==================== Mock Implementation ====================
    
    private class MockShareHandler : IShareHandler {
        var sharePhotoCallCount = 0
        var sharePhotosCallCount = 0
        var lastSharedPhotoPath: String? = null
        var lastSharedMimeType: String? = null
        var lastSharedPhotoPaths: List<String>? = null
        var lastSharedMimeTypes: List<String>? = null
        var shouldFail = false
        var shouldReturnPartialSuccess = false
        var partialSuccessCount = 0
        
        override suspend fun sharePhoto(photoPath: String, mimeType: String): Result<Unit> {
            sharePhotoCallCount++
            lastSharedPhotoPath = photoPath
            lastSharedMimeType = mimeType
            
            return if (shouldFail || photoPath.isEmpty()) {
                Result.failure(Exception("Share failed"))
            } else {
                Result.success(Unit)
            }
        }
        
        override suspend fun sharePhotos(photoPaths: List<String>, mimeTypes: List<String>): Result<Int> {
            sharePhotosCallCount++
            lastSharedPhotoPaths = photoPaths
            lastSharedMimeTypes = mimeTypes
            
            return when {
                shouldFail || photoPaths.isEmpty() || photoPaths.size != mimeTypes.size -> {
                    Result.failure(Exception("Share failed"))
                }
                shouldReturnPartialSuccess -> {
                    Result.success(partialSuccessCount)
                }
                else -> {
                    Result.success(photoPaths.size)
                }
            }
        }
    }
}
