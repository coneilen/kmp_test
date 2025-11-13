package com.photogallery.domain.usecase

import com.photogallery.domain.model.Photo
import com.photogallery.domain.model.Tag
import com.photogallery.domain.repository.PhotoRepository
import com.photogallery.domain.repository.TagRepository
import com.photogallery.platform.IImageTagger
import com.photogallery.platform.TagSuggestion
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Tests for GenerateAITagsUseCase.
 * 
 * Tests AI-driven tag generation including:
 * - Successful tag generation and application
 * - Tag normalization (lowercase, trimming)
 * - Duplicate tag handling (existing tags reused)
 * - Error handling (analysis failure, repository errors)
 * - Photo marking as AI-tagged
 * - Empty result handling
 * - High/low confidence filtering
 */
class GenerateAITagsUseCaseTest {
    
    private val mockPhotoRepository = MockAITagPhotoRepository()
    private val mockTagRepository = MockTagRepository()
    private val mockImageTagger = MockImageTagger()
    
    private val useCase = GenerateAITagsUseCase(
        imageTagger = mockImageTagger,
        tagRepository = mockTagRepository,
        photoRepository = mockPhotoRepository
    )
    
    private val testPhoto = Photo(
        id = 1L,
        path = "/path/to/photo.jpg",
        fileName = "photo.jpg",
        dateTaken = 1000L,
        dateModified = 1000L,
        fileSize = 1024L,
        width = 800,
        height = 600,
        mimeType = "image/jpeg",
        isFavorite = false
    )
    
    @Test
    fun `successful tag generation and application`() = runTest {
        // Given: Image tagger returns suggestions
        mockImageTagger.suggestions = listOf(
            TagSuggestion("Sunset", 0.95f),
            TagSuggestion("Ocean", 0.88f),
            TagSuggestion("Beach", 0.82f)
        )
        
        // When: Generate AI tags
        val result = useCase(testPhoto)
        
        // Then: Success result
        assertTrue(result.isSuccess)
        
        // Then: Tags were created (normalized to lowercase)
        assertEquals(3, mockTagRepository.createdTags.size)
        assertTrue(mockTagRepository.createdTags.any { it.name == "sunset" })
        assertTrue(mockTagRepository.createdTags.any { it.name == "ocean" })
        assertTrue(mockTagRepository.createdTags.any { it.name == "beach" })
        
        // Then: Tags were associated with photo
        assertEquals(3, mockTagRepository.photoTags[testPhoto.id]?.size)
        
        // Then: Photo was marked as AI-tagged
        assertTrue(mockPhotoRepository.markedAsAITagged.contains(testPhoto.id))
    }
    
    @Test
    fun `tag normalization - lowercase and trimming`() = runTest {
        // Given: Suggestions with mixed case and whitespace
        mockImageTagger.suggestions = listOf(
            TagSuggestion("  Mountain  ", 0.92f),
            TagSuggestion("FOREST", 0.87f),
            TagSuggestion("Tree", 0.81f)
        )
        
        // When: Generate AI tags
        val result = useCase(testPhoto)
        
        // Then: Tags normalized
        assertTrue(result.isSuccess)
        assertTrue(mockTagRepository.createdTags.any { it.name == "mountain" })
        assertTrue(mockTagRepository.createdTags.any { it.name == "forest" })
        assertTrue(mockTagRepository.createdTags.any { it.name == "tree" })
    }
    
    @Test
    fun `duplicate tag handling - existing tags reused`() = runTest {
        // Given: Existing tag in repository
        val existingTag = Tag(id = 100L, name = "sunset", color = "#FF5722", dateCreated = 1000L)
        mockTagRepository.existingTags["sunset"] = existingTag
        
        mockImageTagger.suggestions = listOf(
            TagSuggestion("Sunset", 0.95f),  // Will normalize to "sunset"
            TagSuggestion("Beach", 0.82f)
        )
        
        // When: Generate AI tags
        val result = useCase(testPhoto)
        
        // Then: Existing tag was reused, new tag created
        assertTrue(result.isSuccess)
        assertEquals(1, mockTagRepository.createdTags.size)  // Only "beach" created
        assertTrue(mockTagRepository.createdTags.any { it.name == "beach" })
        
        // Then: Both tags associated with photo
        assertEquals(2, mockTagRepository.photoTags[testPhoto.id]?.size)
        assertTrue(mockTagRepository.photoTags[testPhoto.id]?.contains(existingTag.id) == true)
    }
    
    @Test
    fun `error handling - image analysis failure`() = runTest {
        // Given: Image tagger fails
        mockImageTagger.shouldFail = true
        
        // When: Generate AI tags
        val result = useCase(testPhoto)
        
        // Then: Failure result
        assertTrue(result.isFailure)
        
        // Then: No tags created
        assertEquals(0, mockTagRepository.createdTags.size)
        
        // Then: Photo not marked as AI-tagged
        assertTrue(!mockPhotoRepository.markedAsAITagged.contains(testPhoto.id))
    }
    
    @Test
    fun `error handling - tag creation failure`() = runTest {
        // Given: Image tagger succeeds but tag creation fails
        mockImageTagger.suggestions = listOf(
            TagSuggestion("Sunset", 0.95f)
        )
        mockTagRepository.shouldFailOnCreate = true
        
        // When: Generate AI tags
        val result = useCase(testPhoto)
        
        // Then: Success result (implementation is resilient - skips failed tags)
        assertTrue(result.isSuccess)
        
        // Then: Photo was still marked as AI-tagged (processed even if no tags created)
        assertTrue(mockPhotoRepository.markedAsAITagged.contains(testPhoto.id))
        
        // Then: No tags were successfully created due to failure
        assertEquals(0, mockTagRepository.createdTags.size)
    }
    
    @Test
    fun `empty results handling`() = runTest {
        // Given: Image tagger returns no suggestions
        mockImageTagger.suggestions = emptyList()
        
        // When: Generate AI tags
        val result = useCase(testPhoto)
        
        // Then: Success with no tags created
        assertTrue(result.isSuccess)
        assertEquals(0, mockTagRepository.createdTags.size)
        
        // Then: Photo still marked as AI-tagged (processed, just no tags found)
        assertTrue(mockPhotoRepository.markedAsAITagged.contains(testPhoto.id))
    }
    
    @Test
    fun `confidence filtering - only high confidence tags`() = runTest {
        // Given: Mix of high and low confidence suggestions
        mockImageTagger.suggestions = listOf(
            TagSuggestion("Person", 0.95f),    // High confidence
            TagSuggestion("Building", 0.72f),  // Medium confidence
            TagSuggestion("Blur", 0.45f)       // Low confidence (filtered by tagger)
        )
        
        // When: Generate AI tags
        val result = useCase(testPhoto)
        
        // Then: Only high/medium confidence tags created (tagger already filtered)
        assertTrue(result.isSuccess)
        assertEquals(2, mockTagRepository.createdTags.size)
        assertTrue(mockTagRepository.createdTags.any { it.name == "person" })
        assertTrue(mockTagRepository.createdTags.any { it.name == "building" })
        assertTrue(!mockTagRepository.createdTags.any { it.name == "blur" })
    }
    
    @Test
    fun `prevents duplicate associations`() = runTest {
        // Given: Tag already associated with photo
        val existingTag = Tag(id = 100L, name = "sunset", color = "#FF5722", dateCreated = 1000L)
        mockTagRepository.existingTags["sunset"] = existingTag
        mockTagRepository.photoTags[testPhoto.id] = mutableSetOf(existingTag.id)
        
        mockImageTagger.suggestions = listOf(
            TagSuggestion("Sunset", 0.95f)
        )
        
        // When: Generate AI tags
        val result = useCase(testPhoto)
        
        // Then: Success without error
        assertTrue(result.isSuccess)
        
        // Then: Tag not duplicated
        assertEquals(1, mockTagRepository.photoTags[testPhoto.id]?.size)
    }
    
    @Test
    fun `handles special characters in tags`() = runTest {
        // Given: Suggestions with special characters
        mockImageTagger.suggestions = listOf(
            TagSuggestion("Red-tailed Hawk", 0.92f),
            TagSuggestion("St. Peter's Basilica", 0.88f)
        )
        
        // When: Generate AI tags
        val result = useCase(testPhoto)
        
        // Then: Special characters preserved (lowercase only)
        assertTrue(result.isSuccess)
        assertTrue(mockTagRepository.createdTags.any { it.name == "red-tailed hawk" })
        assertTrue(mockTagRepository.createdTags.any { it.name == "st. peter's basilica" })
    }
    
    @Test
    fun `processes batch of photos independently`() = runTest {
        // Given: Multiple photos
        val photo2 = testPhoto.copy(id = 2L, path = "/path/to/photo2.jpg")
        
        mockImageTagger.suggestionsMap[testPhoto.path] = listOf(
            TagSuggestion("Sunset", 0.95f)
        )
        mockImageTagger.suggestionsMap[photo2.path] = listOf(
            TagSuggestion("Mountain", 0.90f)
        )
        
        // When: Process both photos
        val result1 = useCase(testPhoto)
        val result2 = useCase(photo2)
        
        // Then: Both succeed independently
        assertTrue(result1.isSuccess)
        assertTrue(result2.isSuccess)
        
        // Then: Different tags created
        assertEquals(2, mockTagRepository.createdTags.size)
        
        // Then: Both photos marked as AI-tagged
        assertTrue(mockPhotoRepository.markedAsAITagged.contains(testPhoto.id))
        assertTrue(mockPhotoRepository.markedAsAITagged.contains(photo2.id))
    }
}

// Mock implementations

private class MockAITagPhotoRepository : PhotoRepository {
    val markedAsAITagged = mutableSetOf<Long>()
    
    override suspend fun markPhotoAsAITagged(photoId: Long): Result<Unit> {
        markedAsAITagged.add(photoId)
        return Result.success(Unit)
    }
    
    override suspend fun getPhotosNeedingAITags(limit: Int): List<Photo> = emptyList()
    override suspend fun countPhotosNeedingAITags(): Long = 0L
    
    // Minimal implementation of required methods
    override suspend fun getAllPhotos(): List<Photo> = emptyList()
    override suspend fun getPhotos(limit: Int, offset: Int, sortBy: com.photogallery.domain.repository.SortBy): List<Photo> = emptyList()
    override suspend fun getPhotoById(id: Long): Photo? = null
    override suspend fun getPhotoMetadata(photoId: Long): com.photogallery.domain.model.PhotoMetadata? = null
    override suspend fun insertPhotoMetadata(metadata: com.photogallery.domain.model.PhotoMetadata) {}
    override suspend fun insertPhoto(photo: Photo): Long = 0L
    override suspend fun updatePhoto(photo: Photo) {}
    override suspend fun deletePhoto(id: Long) {}
    override fun observePhotos(): kotlinx.coroutines.flow.Flow<List<Photo>> = kotlinx.coroutines.flow.emptyFlow()
    override suspend fun searchPhotos(query: String, limit: Int, offset: Int): List<Photo> = emptyList()
    override suspend fun filterByDate(startDate: Long?, endDate: Long?, limit: Int, offset: Int): List<Photo> = emptyList()
    override suspend fun filterByCamera(cameraModel: String, limit: Int, offset: Int): List<Photo> = emptyList()
    override suspend fun filterByTags(tagIds: List<Long>, limit: Int, offset: Int): List<Photo> = emptyList()
    override suspend fun getCameraModels(): List<String> = emptyList()
    override suspend fun getFavoritePhotos(): List<Photo> = emptyList()
    override suspend fun toggleFavorite(photoId: Long) {}
    override suspend fun recreateFtsTable() {}
    override suspend fun rebuildFtsIndex() {}
    override suspend fun getPhotosNeedingGeolocation(limit: Int): List<Photo> = emptyList()
}

private class MockTagRepository : TagRepository {
    val createdTags = mutableListOf<Tag>()
    val existingTags = mutableMapOf<String, Tag>()  // name -> Tag
    val photoTags = mutableMapOf<Long, MutableSet<Long>>()  // photoId -> Set<tagId>
    var shouldFailOnCreate = false
    var nextTagId = 1L
    
    override suspend fun getAllTags(): List<Tag> = createdTags + existingTags.values
    
    override suspend fun getTagById(id: Long): Tag? = 
        createdTags.find { it.id == id } ?: existingTags.values.find { it.id == id }
    
    override suspend fun createTag(name: String, color: String): Result<Tag> {
        if (shouldFailOnCreate) {
            return Result.failure(Exception("Tag creation failed"))
        }
        
        // Check if tag already exists
        existingTags[name]?.let { return Result.success(it) }
        
        val tag = Tag(id = nextTagId++, name = name, color = color, dateCreated = System.currentTimeMillis())
        createdTags.add(tag)
        existingTags[name] = tag
        return Result.success(tag)
    }
    
    override suspend fun updateTag(tag: Tag): Result<Unit> = Result.success(Unit)
    
    override suspend fun deleteTag(id: Long): Result<Unit> = Result.success(Unit)
    
    override suspend fun addTagToPhoto(photoId: Long, tagId: Long): Result<Unit> {
        val tags = photoTags.getOrPut(photoId) { mutableSetOf() }
        tags.add(tagId)
        return Result.success(Unit)
    }
    
    override suspend fun removeTagFromPhoto(photoId: Long, tagId: Long): Result<Unit> {
        photoTags[photoId]?.remove(tagId)
        return Result.success(Unit)
    }
    
    override suspend fun getTagsForPhoto(photoId: Long): List<Tag> {
        val tagIds = photoTags[photoId] ?: return emptyList()
        return tagIds.mapNotNull { tagId -> getTagById(tagId) }
    }
    
    override suspend fun getPhotosForTag(tagId: Long, limit: Int, offset: Int): List<Photo> = emptyList()
}

private class MockImageTagger : IImageTagger {
    var suggestions = emptyList<TagSuggestion>()
    var suggestionsMap = mutableMapOf<String, List<TagSuggestion>>()
    var shouldFail = false
    
    override suspend fun analyzeImage(path: String): Result<List<TagSuggestion>> {
        if (shouldFail) {
            return Result.failure(Exception("Image analysis failed"))
        }
        
        // Check path-specific suggestions first
        val pathSuggestions = suggestionsMap[path] ?: suggestions
        
        // Filter by confidence threshold (mimic real implementation behavior)
        val filtered = pathSuggestions.filter { it.confidence >= confidenceThreshold }
        return Result.success(filtered)
    }
    
    override val confidenceThreshold: Float = 0.7f
}
