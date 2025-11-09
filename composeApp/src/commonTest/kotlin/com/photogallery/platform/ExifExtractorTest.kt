package com.photogallery.platform

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Tests for ExifExtractor.
 * These tests verify EXIF metadata extraction works correctly on both platforms.
 */
class ExifExtractorTest {
    
    @Test
    fun exifExtractor_extractMetadata_returnsExifMetadata() = runTest {
        // Given
        val exifExtractor = ExifExtractor()
        val testPath = "/test/photo_with_exif.jpg"
        
        // When
        val metadata = exifExtractor.extractMetadata(testPath)
        
        // Then
        assertNotNull(metadata, "Metadata should not be null")
        assertTrue(metadata is ExifMetadata, "Result should be ExifMetadata")
    }
    
    @Test
    fun exifMetadata_canBeCreatedWithAllFields() {
        // Given & When
        val metadata = ExifMetadata(
            cameraModel = "iPhone 14 Pro",
            cameraMake = "Apple",
            lensModel = "iPhone 14 Pro back dual wide camera",
            focalLength = "6.86mm",
            aperture = "f/1.78",
            iso = 100,
            exposureTime = "1/120",
            flash = false,
            gpsLatitude = 37.7749,
            gpsLongitude = -122.4194,
            gpsAltitude = 16.0,
            orientation = 1
        )
        
        // Then
        assertEquals("iPhone 14 Pro", metadata.cameraModel)
        assertEquals("Apple", metadata.cameraMake)
        assertEquals("iPhone 14 Pro back dual wide camera", metadata.lensModel)
        assertEquals("6.86mm", metadata.focalLength)
        assertEquals("f/1.78", metadata.aperture)
        assertEquals(100, metadata.iso)
        assertEquals("1/120", metadata.exposureTime)
        assertEquals(false, metadata.flash)
        assertEquals(37.7749, metadata.gpsLatitude)
        assertEquals(-122.4194, metadata.gpsLongitude)
        assertEquals(16.0, metadata.gpsAltitude)
        assertEquals(1, metadata.orientation)
    }
    
    @Test
    fun exifMetadata_canBeCreatedWithNullFields() {
        // Given & When
        val metadata = ExifMetadata()
        
        // Then
        assertNull(metadata.cameraModel)
        assertNull(metadata.cameraMake)
        assertNull(metadata.lensModel)
        assertNull(metadata.focalLength)
        assertNull(metadata.aperture)
        assertNull(metadata.iso)
        assertNull(metadata.exposureTime)
        assertNull(metadata.flash)
        assertNull(metadata.gpsLatitude)
        assertNull(metadata.gpsLongitude)
        assertNull(metadata.gpsAltitude)
        assertNull(metadata.orientation)
    }
}
