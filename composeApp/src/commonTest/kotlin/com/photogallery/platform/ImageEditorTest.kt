package com.photogallery.platform

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

/**
 * Tests for ImageEditor.
 * These tests verify image editing operations work correctly on both platforms.
 */
class ImageEditorTest {
    
    @Test
    fun imageEditor_crop_returnsEditedImage() = runTest {
        // Given
        val imageEditor = ImageEditor()
        val sourcePath = "/test/photo.jpg"
        val cropParams = CropParams(x = 100, y = 100, width = 500, height = 500)
        
        // When
        val editedImage = imageEditor.crop(sourcePath, cropParams)
        
        // Then
        assertNotNull(editedImage, "Edited image should not be null")
        assertTrue(editedImage is EditedImage, "Result should be EditedImage")
        assertNotNull(editedImage.path)
        assertNotNull(editedImage.bytes)
    }
    
    @Test
    fun imageEditor_rotate_returnsEditedImage() = runTest {
        // Given
        val imageEditor = ImageEditor()
        val sourcePath = "/test/photo.jpg"
        val degrees = 90
        
        // When
        val editedImage = imageEditor.rotate(sourcePath, degrees)
        
        // Then
        assertNotNull(editedImage, "Edited image should not be null")
        assertTrue(editedImage is EditedImage, "Result should be EditedImage")
        assertNotNull(editedImage.path)
        assertNotNull(editedImage.bytes)
    }
    
    @Test
    fun imageEditor_adjust_returnsEditedImage() = runTest {
        // Given
        val imageEditor = ImageEditor()
        val sourcePath = "/test/photo.jpg"
        val adjustments = AdjustmentParams(
            brightness = 20f,
            contrast = 10f,
            saturation = -5f
        )
        
        // When
        val editedImage = imageEditor.adjust(sourcePath, adjustments)
        
        // Then
        assertNotNull(editedImage, "Edited image should not be null")
        assertTrue(editedImage is EditedImage, "Result should be EditedImage")
        assertNotNull(editedImage.path)
        assertNotNull(editedImage.bytes)
    }
    
    @Test
    fun imageEditor_applyFilter_returnsEditedImage() = runTest {
        // Given
        val imageEditor = ImageEditor()
        val sourcePath = "/test/photo.jpg"
        val filter = ImageFilter.GRAYSCALE
        
        // When
        val editedImage = imageEditor.applyFilter(sourcePath, filter)
        
        // Then
        assertNotNull(editedImage, "Edited image should not be null")
        assertTrue(editedImage is EditedImage, "Result should be EditedImage")
        assertNotNull(editedImage.path)
        assertNotNull(editedImage.bytes)
    }
    
    @Test
    fun cropParams_hasCorrectProperties() {
        // Given & When
        val cropParams = CropParams(x = 100, y = 200, width = 300, height = 400)
        
        // Then
        assertEquals(100, cropParams.x)
        assertEquals(200, cropParams.y)
        assertEquals(300, cropParams.width)
        assertEquals(400, cropParams.height)
    }
    
    @Test
    fun adjustmentParams_hasCorrectDefaults() {
        // Given & When
        val adjustments = AdjustmentParams()
        
        // Then
        assertEquals(0f, adjustments.brightness)
        assertEquals(0f, adjustments.contrast)
        assertEquals(0f, adjustments.saturation)
    }
    
    @Test
    fun adjustmentParams_canSetCustomValues() {
        // Given & When
        val adjustments = AdjustmentParams(
            brightness = 50f,
            contrast = -25f,
            saturation = 30f
        )
        
        // Then
        assertEquals(50f, adjustments.brightness)
        assertEquals(-25f, adjustments.contrast)
        assertEquals(30f, adjustments.saturation)
    }
    
    @Test
    fun imageFilter_allFiltersAvailable() {
        // Given & When & Then
        val filters = ImageFilter.values()
        
        assertTrue(filters.contains(ImageFilter.NONE))
        assertTrue(filters.contains(ImageFilter.GRAYSCALE))
        assertTrue(filters.contains(ImageFilter.SEPIA))
        assertTrue(filters.contains(ImageFilter.VINTAGE))
        assertTrue(filters.contains(ImageFilter.COOL))
        assertTrue(filters.contains(ImageFilter.WARM))
    }
}
