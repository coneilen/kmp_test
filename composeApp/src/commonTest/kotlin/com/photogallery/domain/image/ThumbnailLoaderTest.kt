package com.photogallery.domain.image

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

/**
 * Test for ThumbnailLoader functionality.
 * 
 * ThumbnailLoader should:
 * - Load thumbnails with specific sizes (grid, list, detail)
 * - Use Coil for loading with caching
 * - Handle loading errors gracefully
 * - Support different image sources (local paths, content URIs)
 */
class ThumbnailLoaderTest {
    
    @Test
    fun `loadThumbnail returns thumbnail with correct size for grid`() = runTest {
        // Given
        val loader = ThumbnailLoader()
        val imagePath = "/test/path/photo.jpg"
        val size = ThumbnailSize.GRID
        
        // When
        val result = loader.loadThumbnail(imagePath, size)
        
        // Then
        assertTrue(result.isSuccess, "Should successfully load thumbnail")
        val thumbnail = result.getOrNull()
        assertNotNull(thumbnail, "Thumbnail should not be null")
        assertEquals(120, thumbnail.width, "Grid thumbnail width should be 120")
        assertEquals(120, thumbnail.height, "Grid thumbnail height should be 120")
    }
    
    @Test
    fun `loadThumbnail returns thumbnail with correct size for list`() = runTest {
        // Given
        val loader = ThumbnailLoader()
        val imagePath = "/test/path/photo.jpg"
        val size = ThumbnailSize.LIST
        
        // When
        val result = loader.loadThumbnail(imagePath, size)
        
        // Then
        assertTrue(result.isSuccess, "Should successfully load thumbnail")
        val thumbnail = result.getOrNull()
        assertNotNull(thumbnail, "Thumbnail should not be null")
        assertEquals(240, thumbnail.width, "List thumbnail width should be 240")
        assertEquals(240, thumbnail.height, "List thumbnail height should be 240")
    }
    
    @Test
    fun `loadThumbnail returns thumbnail with correct size for detail preview`() = runTest {
        // Given
        val loader = ThumbnailLoader()
        val imagePath = "/test/path/photo.jpg"
        val size = ThumbnailSize.DETAIL_PREVIEW
        
        // When
        val result = loader.loadThumbnail(imagePath, size)
        
        // Then
        assertTrue(result.isSuccess, "Should successfully load thumbnail")
        val thumbnail = result.getOrNull()
        assertNotNull(thumbnail, "Thumbnail should not be null")
        assertEquals(480, thumbnail.width, "Detail preview thumbnail width should be 480")
        assertEquals(480, thumbnail.height, "Detail preview thumbnail height should be 480")
    }
    
    @Test
    fun `loadThumbnail handles non-existent file gracefully`() = runTest {
        // Given
        val loader = ThumbnailLoader()
        val imagePath = "/non/existent/photo.jpg"
        val size = ThumbnailSize.GRID
        
        // When
        val result = loader.loadThumbnail(imagePath, size)
        
        // Then
        assertTrue(result.isFailure, "Should fail for non-existent file")
    }
    
    @Test
    fun `loadThumbnail handles invalid image format gracefully`() = runTest {
        // Given
        val loader = ThumbnailLoader()
        val imagePath = "/test/path/invalid.txt"
        val size = ThumbnailSize.GRID
        
        // When
        val result = loader.loadThumbnail(imagePath, size)
        
        // Then
        assertTrue(result.isFailure, "Should fail for invalid image format")
    }
    
    @Test
    fun `loadThumbnail caches results for repeated requests`() = runTest {
        // Given
        val loader = ThumbnailLoader()
        val imagePath = "/test/path/photo.jpg"
        val size = ThumbnailSize.GRID
        
        // When - Load same thumbnail twice
        val result1 = loader.loadThumbnail(imagePath, size)
        val result2 = loader.loadThumbnail(imagePath, size)
        
        // Then - Both should succeed
        assertTrue(result1.isSuccess, "First load should succeed")
        assertTrue(result2.isSuccess, "Second load (from cache) should succeed")
        
        // Note: In real implementation, we'd verify cache hit via metrics or timing
        // For this test, we just verify both calls work correctly
    }
}
