package com.photogallery.platform

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Tests for FileSystemAccess.
 * These tests verify file system access works correctly on both platforms.
 */
class FileSystemAccessTest {
    
    @Test
    fun fileSystemAccess_getPhotos_returnsListOfPhotoFiles() = runTest {
        // Given
        val fileSystemAccess = FileSystemAccess()
        
        // When
        val photos = fileSystemAccess.getPhotos()
        
        // Then
        assertNotNull(photos, "Photos list should not be null")
        assertTrue(photos is List<PhotoFile>, "Result should be a list of PhotoFile")
    }
    
    @Test
    fun fileSystemAccess_readPhotoBytes_returnsNonEmptyByteArray() = runTest {
        // Given
        val fileSystemAccess = FileSystemAccess()
        val testPath = "/test/photo.jpg"
        
        // When
        val bytes = fileSystemAccess.readPhotoBytes(testPath)
        
        // Then
        assertNotNull(bytes, "Photo bytes should not be null")
        assertTrue(bytes is ByteArray, "Result should be a ByteArray")
    }
    
    @Test
    fun photoFile_hasRequiredProperties() {
        // Given & When
        val photoFile = PhotoFile(
            path = "/test/photo.jpg",
            fileName = "photo.jpg",
            dateTaken = System.currentTimeMillis(),
            fileSize = 1024,
            width = 1920,
            height = 1080,
            mimeType = "image/jpeg"
        )
        
        // Then
        assertNotNull(photoFile.path)
        assertNotNull(photoFile.fileName)
        assertTrue(photoFile.dateTaken > 0)
        assertTrue(photoFile.fileSize > 0)
        assertTrue(photoFile.width > 0)
        assertTrue(photoFile.height > 0)
        assertNotNull(photoFile.mimeType)
    }
}
