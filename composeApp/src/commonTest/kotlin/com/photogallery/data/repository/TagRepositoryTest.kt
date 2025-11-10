package com.photogallery.data.repository

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.photogallery.data.PhotoDatabase
import com.photogallery.domain.model.Photo
import com.photogallery.domain.model.Tag
import com.photogallery.domain.repository.PhotoRepository
import com.photogallery.domain.repository.TagRepository
import kotlinx.coroutines.test.runTest
import kotlin.test.*

/**
 * Comprehensive test suite for TagRepository implementation.
 * Tests all CRUD operations, photo-tag relationships, and edge cases.
 */
class TagRepositoryTest {
    
    private lateinit var database: PhotoDatabase
    private lateinit var tagRepository: TagRepository
    private lateinit var photoRepository: PhotoRepository
    
    @BeforeTest
    fun setup() {
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        PhotoDatabase.Schema.create(driver)
        database = PhotoDatabase(driver)
        
        tagRepository = TagRepositoryImpl(database)
        photoRepository = PhotoRepositoryImpl(database)
    }
    
    @AfterTest
    fun teardown() {
        database.photoQueries.deleteAllPhotos()
        database.tagQueries.deleteAllTags()
    }
    
    // Helper function to create a test photo
    private suspend fun createTestPhoto(fileName: String): Photo {
        val now = System.currentTimeMillis()
        val photo = Photo(
            id = 0,  // Will be auto-generated
            path = "/test/$fileName",
            fileName = fileName,
            dateTaken = now,
            dateModified = now,
            fileSize = 1024L,
            width = 800,
            height = 600,
            mimeType = "image/jpeg",
            isFavorite = false
        )
        val photoId = photoRepository.insertPhoto(photo)
        return photoRepository.getPhotoById(photoId)!!
    }
    
    // Test 1: getAllTags returns empty list when no tags exist
    @Test
    fun getAllTags_whenEmpty_returnsEmptyList() = runTest {
        val tags = tagRepository.getAllTags()
        assertTrue(tags.isEmpty())
    }
    
    // Test 2: createTag creates a new tag successfully
    @Test
    fun createTag_withValidData_createsTag() = runTest {
        val result = tagRepository.createTag("Vacation", "#FF5722")
        
        assertTrue(result.isSuccess)
        val tag = result.getOrNull()
        assertNotNull(tag)
        assertEquals("Vacation", tag.name)
        assertEquals("#FF5722", tag.color)
        assertTrue(tag.id > 0)
    }
    
    // Test 3: createTag fails with empty name
    @Test
    fun createTag_withEmptyName_fails() = runTest {
        val result = tagRepository.createTag("", "#FF5722")
        
        assertTrue(result.isFailure)
        assertEquals("Tag name cannot be empty", result.exceptionOrNull()?.message)
    }
    
    // Test 4: createTag fails with blank name
    @Test
    fun createTag_withBlankName_fails() = runTest {
        val result = tagRepository.createTag("   ", "#FF5722")
        
        assertTrue(result.isFailure)
        assertEquals("Tag name cannot be empty", result.exceptionOrNull()?.message)
    }
    
    // Test 5: createTag fails with name too long
    @Test
    fun createTag_withNameTooLong_fails() = runTest {
        val longName = "a".repeat(51)
        val result = tagRepository.createTag(longName, "#FF5722")
        
        assertTrue(result.isFailure)
        assertEquals("Tag name cannot exceed 50 characters", result.exceptionOrNull()?.message)
    }
    
    // Test 6: createTag trims whitespace from name
    @Test
    fun createTag_trimsWhitespace() = runTest {
        val result = tagRepository.createTag("  Vacation  ", "#FF5722")
        
        assertTrue(result.isSuccess)
        val tag = result.getOrNull()
        assertNotNull(tag)
        assertEquals("Vacation", tag.name)
    }
    
    // Test 7: createTag fails with duplicate name (case-insensitive)
    @Test
    fun createTag_withDuplicateName_fails() = runTest {
        tagRepository.createTag("Vacation", "#FF5722")
        val result = tagRepository.createTag("vacation", "#2196F3")
        
        assertTrue(result.isFailure)
        assertEquals("Tag with name 'vacation' already exists", result.exceptionOrNull()?.message)
    }
    
    // Test 8: getAllTags returns all tags sorted by name
    @Test
    fun getAllTags_returnsSortedTags() = runTest {
        tagRepository.createTag("Zebra", "#FF5722")
        tagRepository.createTag("Apple", "#2196F3")
        tagRepository.createTag("Mango", "#4CAF50")
        
        val tags = tagRepository.getAllTags()
        
        assertEquals(3, tags.size)
        assertEquals("Apple", tags[0].name)
        assertEquals("Mango", tags[1].name)
        assertEquals("Zebra", tags[2].name)
    }
    
    // Test 9: getTagById returns correct tag
    @Test
    fun getTagById_returnsCorrectTag() = runTest {
        val created = tagRepository.createTag("Vacation", "#FF5722").getOrThrow()
        
        val retrieved = tagRepository.getTagById(created.id)
        
        assertNotNull(retrieved)
        assertEquals(created.id, retrieved.id)
        assertEquals("Vacation", retrieved.name)
        assertEquals("#FF5722", retrieved.color)
    }
    
    // Test 10: getTagById returns null for non-existent ID
    @Test
    fun getTagById_withNonExistentId_returnsNull() = runTest {
        val tag = tagRepository.getTagById(999L)
        assertNull(tag)
    }
    
    // Test 11: updateTag updates name and color
    @Test
    fun updateTag_updatesSuccessfully() = runTest {
        val created = tagRepository.createTag("Vacation", "#FF5722").getOrThrow()
        
        val updated = created.copy(name = "Holiday", color = "#2196F3")
        val result = tagRepository.updateTag(updated)
        
        assertTrue(result.isSuccess)
        
        val retrieved = tagRepository.getTagById(created.id)
        assertNotNull(retrieved)
        assertEquals("Holiday", retrieved.name)
        assertEquals("#2196F3", retrieved.color)
    }
    
    // Test 12: updateTag fails with empty name
    @Test
    fun updateTag_withEmptyName_fails() = runTest {
        val created = tagRepository.createTag("Vacation", "#FF5722").getOrThrow()
        
        val updated = created.copy(name = "")
        val result = tagRepository.updateTag(updated)
        
        assertTrue(result.isFailure)
        assertEquals("Tag name cannot be empty", result.exceptionOrNull()?.message)
    }
    
    // Test 13: updateTag fails with duplicate name
    @Test
    fun updateTag_withDuplicateName_fails() = runTest {
        tagRepository.createTag("Vacation", "#FF5722")
        val tag2 = tagRepository.createTag("Work", "#2196F3").getOrThrow()
        
        val updated = tag2.copy(name = "Vacation")
        val result = tagRepository.updateTag(updated)
        
        assertTrue(result.isFailure)
        assertEquals("Tag with name 'Vacation' already exists", result.exceptionOrNull()?.message)
    }
    
    // Test 14: updateTag fails with non-existent ID
    @Test
    fun updateTag_withNonExistentId_fails() = runTest {
        val tag = Tag(id = 999L, name = "NonExistent", color = "#FF5722", dateCreated = System.currentTimeMillis())
        val result = tagRepository.updateTag(tag)
        
        assertTrue(result.isFailure)
        assertEquals("Tag not found", result.exceptionOrNull()?.message)
    }
    
    // Test 15: deleteTag deletes successfully
    @Test
    fun deleteTag_deletesSuccessfully() = runTest {
        val created = tagRepository.createTag("Vacation", "#FF5722").getOrThrow()
        
        val result = tagRepository.deleteTag(created.id)
        assertTrue(result.isSuccess)
        
        val retrieved = tagRepository.getTagById(created.id)
        assertNull(retrieved)
    }
    
    // Test 16: deleteTag cascades to PhotoTagJunction
    @Test
    fun deleteTag_cascadesToJunctionTable() = runTest {
        val photo = createTestPhoto("test.jpg")
        val tag = tagRepository.createTag("Vacation", "#FF5722").getOrThrow()
        
        tagRepository.addTagToPhoto(photo.id, tag.id)
        
        // Verify tag is associated with photo
        assertEquals(1, tagRepository.getTagsForPhoto(photo.id).size)
        
        // Delete tag
        tagRepository.deleteTag(tag.id)
        
        // Verify junction table entry is removed
        assertEquals(0, tagRepository.getTagsForPhoto(photo.id).size)
    }
    
    // Test 17: deleteTag fails with non-existent ID
    @Test
    fun deleteTag_withNonExistentId_fails() = runTest {
        val result = tagRepository.deleteTag(999L)
        
        assertTrue(result.isFailure)
        assertEquals("Tag not found", result.exceptionOrNull()?.message)
    }
    
    // Test 18: addTagToPhoto adds successfully
    @Test
    fun addTagToPhoto_addsSuccessfully() = runTest {
        val photo = createTestPhoto("test.jpg")
        val tag = tagRepository.createTag("Vacation", "#FF5722").getOrThrow()
        
        val result = tagRepository.addTagToPhoto(photo.id, tag.id)
        assertTrue(result.isSuccess)
        
        val tags = tagRepository.getTagsForPhoto(photo.id)
        assertEquals(1, tags.size)
        assertEquals(tag.id, tags[0].id)
    }
    
    // Test 19: addTagToPhoto prevents duplicate associations
    @Test
    fun addTagToPhoto_preventsDuplicates() = runTest {
        val photo = createTestPhoto("test.jpg")
        val tag = tagRepository.createTag("Vacation", "#FF5722").getOrThrow()
        
        tagRepository.addTagToPhoto(photo.id, tag.id)
        val result = tagRepository.addTagToPhoto(photo.id, tag.id)
        
        // Should succeed but not create duplicate
        assertTrue(result.isSuccess)
        
        val tags = tagRepository.getTagsForPhoto(photo.id)
        assertEquals(1, tags.size)
    }
    
    // Test 20: addTagToPhoto fails with non-existent photo
    @Test
    fun addTagToPhoto_withNonExistentPhoto_fails() = runTest {
        val tag = tagRepository.createTag("Vacation", "#FF5722").getOrThrow()
        
        val result = tagRepository.addTagToPhoto(999L, tag.id)
        
        assertTrue(result.isFailure)
        assertEquals("Photo not found", result.exceptionOrNull()?.message)
    }
    
    // Test 21: addTagToPhoto fails with non-existent tag
    @Test
    fun addTagToPhoto_withNonExistentTag_fails() = runTest {
        val photo = createTestPhoto("test.jpg")
        
        val result = tagRepository.addTagToPhoto(photo.id, 999L)
        
        assertTrue(result.isFailure)
        assertEquals("Tag not found", result.exceptionOrNull()?.message)
    }
    
    // Test 22: removeTagFromPhoto removes successfully
    @Test
    fun removeTagFromPhoto_removesSuccessfully() = runTest {
        val photo = createTestPhoto("test.jpg")
        val tag = tagRepository.createTag("Vacation", "#FF5722").getOrThrow()
        
        tagRepository.addTagToPhoto(photo.id, tag.id)
        
        val result = tagRepository.removeTagFromPhoto(photo.id, tag.id)
        assertTrue(result.isSuccess)
        
        val tags = tagRepository.getTagsForPhoto(photo.id)
        assertEquals(0, tags.size)
    }
    
    // Test 23: removeTagFromPhoto succeeds even if not associated
    @Test
    fun removeTagFromPhoto_whenNotAssociated_succeeds() = runTest {
        val photo = createTestPhoto("test.jpg")
        val tag = tagRepository.createTag("Vacation", "#FF5722").getOrThrow()
        
        val result = tagRepository.removeTagFromPhoto(photo.id, tag.id)
        assertTrue(result.isSuccess)
    }
    
    // Test 24: getTagsForPhoto returns multiple tags
    @Test
    fun getTagsForPhoto_returnsMultipleTags() = runTest {
        val photo = createTestPhoto("test.jpg")
        val tag1 = tagRepository.createTag("Vacation", "#FF5722").getOrThrow()
        val tag2 = tagRepository.createTag("Beach", "#2196F3").getOrThrow()
        val tag3 = tagRepository.createTag("Summer", "#4CAF50").getOrThrow()
        
        tagRepository.addTagToPhoto(photo.id, tag1.id)
        tagRepository.addTagToPhoto(photo.id, tag2.id)
        tagRepository.addTagToPhoto(photo.id, tag3.id)
        
        val tags = tagRepository.getTagsForPhoto(photo.id)
        
        assertEquals(3, tags.size)
        // Should be sorted by name
        assertEquals("Beach", tags[0].name)
        assertEquals("Summer", tags[1].name)
        assertEquals("Vacation", tags[2].name)
    }
    
    // Test 25: getTagsForPhoto returns empty for photo with no tags
    @Test
    fun getTagsForPhoto_withNoTags_returnsEmpty() = runTest {
        val photo = createTestPhoto("test.jpg")
        
        val tags = tagRepository.getTagsForPhoto(photo.id)
        assertEquals(0, tags.size)
    }
    
    // Test 26: getPhotosForTag returns photos with tag
    @Test
    fun getPhotosForTag_returnsPhotosWithTag() = runTest {
        val photo1 = createTestPhoto("photo1.jpg")
        val photo2 = createTestPhoto("photo2.jpg")
        val photo3 = createTestPhoto("photo3.jpg")
        val tag = tagRepository.createTag("Vacation", "#FF5722").getOrThrow()
        
        tagRepository.addTagToPhoto(photo1.id, tag.id)
        tagRepository.addTagToPhoto(photo2.id, tag.id)
        // photo3 not tagged
        
        val photos = tagRepository.getPhotosForTag(tag.id, limit = 10, offset = 0)
        
        assertEquals(2, photos.size)
        assertTrue(photos.any { it.id == photo1.id })
        assertTrue(photos.any { it.id == photo2.id })
    }
    
    // Test 27: getPhotosForTag supports pagination
    @Test
    fun getPhotosForTag_supportsPagination() = runTest {
        val tag = tagRepository.createTag("Vacation", "#FF5722").getOrThrow()
        
        // Create 5 photos with the tag
        repeat(5) { i ->
            val photo = createTestPhoto("photo$i.jpg")
            tagRepository.addTagToPhoto(photo.id, tag.id)
        }
        
        val firstPage = tagRepository.getPhotosForTag(tag.id, limit = 2, offset = 0)
        val secondPage = tagRepository.getPhotosForTag(tag.id, limit = 2, offset = 2)
        
        assertEquals(2, firstPage.size)
        assertEquals(2, secondPage.size)
        // Ensure different photos
        assertNotEquals(firstPage[0].id, secondPage[0].id)
    }
    
    // Test 28: getPhotosForTag returns empty for tag with no photos
    @Test
    fun getPhotosForTag_withNoPhotos_returnsEmpty() = runTest {
        val tag = tagRepository.createTag("Vacation", "#FF5722").getOrThrow()
        
        val photos = tagRepository.getPhotosForTag(tag.id, limit = 10, offset = 0)
        assertEquals(0, photos.size)
    }
}
