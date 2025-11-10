package com.photogallery.domain

import com.photogallery.domain.repository.TagRepository
import com.photogallery.domain.model.Tag
import com.photogallery.domain.model.Photo
import com.photogallery.domain.tag.GetTagsUseCase
import com.photogallery.domain.tag.CreateTagUseCase
import com.photogallery.domain.tag.AddTagToPhotoUseCase
import com.photogallery.domain.tag.RemoveTagFromPhotoUseCase
import com.photogallery.domain.tag.DeleteTagUseCase
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlin.test.assertFalse
import kotlin.test.assertIs

/**
 * Test suite for Tag Use Cases following TDD approach.
 * 
 * Coverage:
 * - GetTagsUseCase (2 tests)
 * - CreateTagUseCase (5 tests)
 * - AddTagToPhotoUseCase (4 tests)
 * - RemoveTagFromPhotoUseCase (3 tests)
 * - DeleteTagUseCase (3 tests)
 * 
 * Total: 17 tests
 */
class TagUseCasesTest {
    
    // ========== GetTagsUseCase Tests ==========
    
    @Test
    fun getTagsUseCase_returnsAllTags() = runTest {
        val repository = MockTagRepository()
        val tag1 = Tag(1, "Vacation", "#FF5722", dateCreated = 1000)
        val tag2 = Tag(2, "Family", "#4CAF50", dateCreated = 2000)
        repository.tags.add(tag1)
        repository.tags.add(tag2)
        
        val useCase = GetTagsUseCase(repository)
        val result = useCase()
        
        assertTrue(result.isSuccess)
        val tags = result.getOrNull()!!
        assertEquals(2, tags.size)
        assertEquals("Family", tags[0].name) // Sorted alphabetically
        assertEquals("Vacation", tags[1].name)
    }
    
    @Test
    fun getTagsUseCase_handlesError() = runTest {
        val repository = MockTagRepository()
        repository.shouldThrowError = true
        
        val useCase = GetTagsUseCase(repository)
        val result = useCase()
        
        assertTrue(result.isFailure)
    }
    
    // ========== CreateTagUseCase Tests ==========
    
    @Test
    fun createTagUseCase_withValidData_createsTag() = runTest {
        val repository = MockTagRepository()
        
        val useCase = CreateTagUseCase(repository)
        val result = useCase(name = "Work", color = "#2196F3")
        
        assertTrue(result.isSuccess)
        val tag = result.getOrNull()!!
        assertEquals("Work", tag.name)
        assertEquals("#2196F3", tag.color)
        assertEquals(1, repository.tags.size)
    }
    
    @Test
    fun createTagUseCase_withEmptyName_fails() = runTest {
        val repository = MockTagRepository()
        
        val useCase = CreateTagUseCase(repository)
        val result = useCase(name = "", color = "#2196F3")
        
        assertTrue(result.isFailure)
        assertEquals(0, repository.tags.size)
    }
    
    @Test
    fun createTagUseCase_withBlankName_fails() = runTest {
        val repository = MockTagRepository()
        
        val useCase = CreateTagUseCase(repository)
        val result = useCase(name = "   ", color = "#2196F3")
        
        assertTrue(result.isFailure)
        assertEquals(0, repository.tags.size)
    }
    
    @Test
    fun createTagUseCase_withInvalidColor_fails() = runTest {
        val repository = MockTagRepository()
        
        val useCase = CreateTagUseCase(repository)
        val result = useCase(name = "Work", color = "invalid")
        
        assertTrue(result.isFailure)
        assertEquals(0, repository.tags.size)
    }
    
    @Test
    fun createTagUseCase_trimsWhitespace() = runTest {
        val repository = MockTagRepository()
        
        val useCase = CreateTagUseCase(repository)
        val result = useCase(name = "  Work  ", color = "#2196F3")
        
        assertTrue(result.isSuccess)
        val tag = result.getOrNull()!!
        assertEquals("Work", tag.name)
    }
    
    // ========== AddTagToPhotoUseCase Tests ==========
    
    @Test
    fun addTagToPhotoUseCase_withValidData_addsTag() = runTest {
        val repository = MockTagRepository()
        val tag = Tag(1, "Vacation", "#FF5722", dateCreated = 1000)
        repository.tags.add(tag)
        repository.photoTagMap[1L] = mutableListOf()
        
        val useCase = AddTagToPhotoUseCase(repository)
        val result = useCase(photoId = 1L, tagId = 1L)
        
        assertTrue(result.isSuccess)
        assertEquals(1, repository.photoTagMap[1L]?.size)
    }
    
    @Test
    fun addTagToPhotoUseCase_withNonExistentTag_fails() = runTest {
        val repository = MockTagRepository()
        repository.photoTagMap[1L] = mutableListOf()
        
        val useCase = AddTagToPhotoUseCase(repository)
        val result = useCase(photoId = 1L, tagId = 999L)
        
        assertTrue(result.isFailure)
    }
    
    @Test
    fun addTagToPhotoUseCase_withNonExistentPhoto_fails() = runTest {
        val repository = MockTagRepository()
        val tag = Tag(1, "Vacation", "#FF5722", dateCreated = 1000)
        repository.tags.add(tag)
        
        val useCase = AddTagToPhotoUseCase(repository)
        val result = useCase(photoId = 999L, tagId = 1L)
        
        assertTrue(result.isFailure)
    }
    
    @Test
    fun addTagToPhotoUseCase_whenAlreadyAdded_succeeds() = runTest {
        val repository = MockTagRepository()
        val tag = Tag(1, "Vacation", "#FF5722", dateCreated = 1000)
        repository.tags.add(tag)
        repository.photoTagMap[1L] = mutableListOf(1L)
        
        val useCase = AddTagToPhotoUseCase(repository)
        val result = useCase(photoId = 1L, tagId = 1L)
        
        assertTrue(result.isSuccess)
        assertEquals(1, repository.photoTagMap[1L]?.size) // Still 1 (duplicate prevented)
    }
    
    // ========== RemoveTagFromPhotoUseCase Tests ==========
    
    @Test
    fun removeTagFromPhotoUseCase_removesTag() = runTest {
        val repository = MockTagRepository()
        repository.photoTagMap[1L] = mutableListOf(1L, 2L)
        
        val useCase = RemoveTagFromPhotoUseCase(repository)
        val result = useCase(photoId = 1L, tagId = 1L)
        
        assertTrue(result.isSuccess)
        assertEquals(1, repository.photoTagMap[1L]?.size)
        assertFalse(repository.photoTagMap[1L]?.contains(1L) ?: true)
    }
    
    @Test
    fun removeTagFromPhotoUseCase_whenNotAssociated_succeeds() = runTest {
        val repository = MockTagRepository()
        repository.photoTagMap[1L] = mutableListOf(2L)
        
        val useCase = RemoveTagFromPhotoUseCase(repository)
        val result = useCase(photoId = 1L, tagId = 1L)
        
        assertTrue(result.isSuccess)
        assertEquals(1, repository.photoTagMap[1L]?.size)
    }
    
    @Test
    fun removeTagFromPhotoUseCase_handlesError() = runTest {
        val repository = MockTagRepository()
        repository.shouldThrowError = true
        
        val useCase = RemoveTagFromPhotoUseCase(repository)
        val result = useCase(photoId = 1L, tagId = 1L)
        
        assertTrue(result.isFailure)
    }
    
    // ========== DeleteTagUseCase Tests ==========
    
    @Test
    fun deleteTagUseCase_deletesTag() = runTest {
        val repository = MockTagRepository()
        val tag = Tag(1, "Vacation", "#FF5722", dateCreated = 1000)
        repository.tags.add(tag)
        
        val useCase = DeleteTagUseCase(repository)
        val result = useCase(tagId = 1L)
        
        assertTrue(result.isSuccess)
        assertEquals(0, repository.tags.size)
    }
    
    @Test
    fun deleteTagUseCase_withNonExistentTag_fails() = runTest {
        val repository = MockTagRepository()
        
        val useCase = DeleteTagUseCase(repository)
        val result = useCase(tagId = 999L)
        
        assertTrue(result.isFailure)
    }
    
    @Test
    fun deleteTagUseCase_handlesError() = runTest {
        val repository = MockTagRepository()
        repository.shouldThrowError = true
        
        val useCase = DeleteTagUseCase(repository)
        val result = useCase(tagId = 1L)
        
        assertTrue(result.isFailure)
    }
    
    // ========== Mock Repository ==========
    
    private class MockTagRepository : TagRepository {
        val tags = mutableListOf<Tag>()
        val photoTagMap = mutableMapOf<Long, MutableList<Long>>() // photoId -> list of tagIds
        var shouldThrowError = false
        
        override suspend fun getAllTags(): List<Tag> {
            if (shouldThrowError) throw Exception("Test error")
            return tags.sortedBy { it.name }
        }
        
        override suspend fun getTagById(id: Long): Tag? {
            if (shouldThrowError) throw Exception("Test error")
            return tags.find { it.id == id }
        }
        
        override suspend fun createTag(name: String, color: String): Result<Tag> {
            if (shouldThrowError) return Result.failure(Exception("Test error"))
            
            // Validation
            val trimmedName = name.trim()
            if (trimmedName.isEmpty() || trimmedName.isBlank()) {
                return Result.failure(Exception("Tag name cannot be empty"))
            }
            if (trimmedName.length > 50) {
                return Result.failure(Exception("Tag name too long"))
            }
            if (!color.matches(Regex("^#[0-9A-Fa-f]{6}$"))) {
                return Result.failure(Exception("Invalid color format"))
            }
            
            // Check duplicates (case-insensitive)
            if (tags.any { it.name.equals(trimmedName, ignoreCase = true) }) {
                return Result.failure(Exception("Tag already exists"))
            }
            
            val newTag = Tag(
                id = (tags.maxOfOrNull { it.id } ?: 0) + 1,
                name = trimmedName,
                color = color,
                dateCreated = System.currentTimeMillis()
            )
            tags.add(newTag)
            return Result.success(newTag)
        }
        
        override suspend fun updateTag(tag: Tag): Result<Unit> {
            if (shouldThrowError) return Result.failure(Exception("Test error"))
            
            val index = tags.indexOfFirst { it.id == tag.id }
            if (index == -1) {
                return Result.failure(Exception("Tag not found"))
            }
            
            // Validation
            val trimmedName = tag.name.trim()
            if (trimmedName.isEmpty() || trimmedName.isBlank()) {
                return Result.failure(Exception("Tag name cannot be empty"))
            }
            if (trimmedName.length > 50) {
                return Result.failure(Exception("Tag name too long"))
            }
            
            // Check duplicates (case-insensitive, excluding current tag)
            if (tags.any { it.id != tag.id && it.name.equals(trimmedName, ignoreCase = true) }) {
                return Result.failure(Exception("Tag already exists"))
            }
            
            tags[index] = tag.copy(name = trimmedName)
            return Result.success(Unit)
        }
        
        override suspend fun deleteTag(id: Long): Result<Unit> {
            if (shouldThrowError) return Result.failure(Exception("Test error"))
            
            val removed = tags.removeIf { it.id == id }
            if (!removed) {
                return Result.failure(Exception("Tag not found"))
            }
            
            // Remove from all photos
            photoTagMap.values.forEach { it.remove(id) }
            return Result.success(Unit)
        }
        
        override suspend fun addTagToPhoto(photoId: Long, tagId: Long): Result<Unit> {
            if (shouldThrowError) return Result.failure(Exception("Test error"))
            
            if (!photoTagMap.containsKey(photoId)) {
                return Result.failure(Exception("Photo not found"))
            }
            if (tags.none { it.id == tagId }) {
                return Result.failure(Exception("Tag not found"))
            }
            
            val photoTags = photoTagMap[photoId]!!
            if (!photoTags.contains(tagId)) {
                photoTags.add(tagId)
            }
            return Result.success(Unit)
        }
        
        override suspend fun removeTagFromPhoto(photoId: Long, tagId: Long): Result<Unit> {
            if (shouldThrowError) return Result.failure(Exception("Test error"))
            
            photoTagMap[photoId]?.remove(tagId)
            return Result.success(Unit)
        }
        
        override suspend fun getTagsForPhoto(photoId: Long): List<Tag> {
            if (shouldThrowError) throw Exception("Test error")
            
            val tagIds = photoTagMap[photoId] ?: emptyList()
            return tags.filter { it.id in tagIds }.sortedBy { it.name }
        }
        
        override suspend fun getPhotosForTag(tagId: Long, limit: Int, offset: Int): List<Photo> {
            if (shouldThrowError) throw Exception("Test error")
            
            // Not needed for use case tests
            return emptyList()
        }
    }
}
