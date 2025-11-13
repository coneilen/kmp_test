package com.photogallery.platform

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/**
 * Unit tests for IImageTagger interface.
 * Uses mock implementation to test the contract without requiring actual ML models.
 */
class ImageTaggerTest {
    
    @Test
    fun analyzeImage_withValidPath_returnsSuccess() = runTest {
        val tagger = MockImageTagger()
        
        val result = tagger.analyzeImage("/path/to/photo.jpg")
        
        assertTrue(result.isSuccess)
    }
    
    @Test
    fun analyzeImage_withValidPath_returnsSuggestions() = runTest {
        val tagger = MockImageTagger()
        
        val result = tagger.analyzeImage("/path/to/photo.jpg")
        
        val suggestions = result.getOrNull()
        assertEquals(3, suggestions?.size)
    }
    
    @Test
    fun analyzeImage_filtersLowConfidenceTags() = runTest {
        val tagger = MockImageTagger()
        
        val result = tagger.analyzeImage("/path/to/photo.jpg")
        
        val suggestions = result.getOrNull() ?: emptyList()
        assertTrue(suggestions.all { it.confidence >= tagger.confidenceThreshold })
    }
    
    @Test
    fun analyzeImage_sortsByConfidenceDescending() = runTest {
        val tagger = MockImageTagger()
        
        val result = tagger.analyzeImage("/path/to/photo.jpg")
        
        val suggestions = result.getOrNull() ?: emptyList()
        for (i in 0 until suggestions.size - 1) {
            assertTrue(suggestions[i].confidence >= suggestions[i + 1].confidence)
        }
    }
    
    @Test
    fun analyzeImage_withInvalidPath_returnsFailure() = runTest {
        val tagger = MockImageTagger()
        
        val result = tagger.analyzeImage("/invalid/path.jpg")
        
        assertTrue(result.isFailure)
    }
    
    @Test
    fun analyzeImage_withNonExistentFile_returnsFailure() = runTest {
        val tagger = MockImageTagger()
        
        val result = tagger.analyzeImage("/nonexistent/file.jpg")
        
        assertTrue(result.isFailure)
    }
    
    @Test
    fun analyzeImage_withEmptyResults_returnsEmptyList() = runTest {
        val tagger = MockImageTagger(returnEmpty = true)
        
        val result = tagger.analyzeImage("/path/to/blank.jpg")
        
        assertTrue(result.isSuccess)
        assertTrue(result.getOrNull()?.isEmpty() ?: false)
    }
    
    @Test
    fun confidenceThreshold_isPointSeven() {
        val tagger = MockImageTagger()
        
        assertEquals(0.7f, tagger.confidenceThreshold)
    }
    
    @Test
    fun tagSuggestion_containsLabelAndConfidence() {
        val suggestion = TagSuggestion("landscape", 0.85f)
        
        assertEquals("landscape", suggestion.label)
        assertEquals(0.85f, suggestion.confidence)
    }
    
    @Test
    fun analyzeImage_withCorruptedImage_returnsFailure() = runTest {
        val tagger = MockImageTagger()
        
        val result = tagger.analyzeImage("/path/to/corrupted.jpg")
        
        assertTrue(result.isFailure)
    }
}

/**
 * Mock implementation of IImageTagger for testing.
 * Simulates ML model behavior without requiring actual inference.
 */
class MockImageTagger(
    private val returnEmpty: Boolean = false
) : IImageTagger {
    
    override val confidenceThreshold: Float = 0.7f
    
    override suspend fun analyzeImage(path: String): Result<List<TagSuggestion>> {
        // Simulate different scenarios based on path
        return when {
            path.contains("invalid") -> Result.failure(Exception("Invalid path"))
            path.contains("nonexistent") -> Result.failure(Exception("File not found"))
            path.contains("corrupted") -> Result.failure(Exception("Corrupted image"))
            path.contains("blank") || returnEmpty -> Result.success(emptyList())
            else -> Result.success(
                listOf(
                    TagSuggestion("landscape", 0.95f),
                    TagSuggestion("sunset", 0.87f),
                    TagSuggestion("nature", 0.72f)
                )
            )
        }
    }
}
