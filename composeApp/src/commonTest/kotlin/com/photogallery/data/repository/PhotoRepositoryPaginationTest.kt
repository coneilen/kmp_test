package com.photogallery.data.repository

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.photogallery.data.PhotoDatabase
import com.photogallery.domain.model.Photo
import com.photogallery.domain.repository.SortBy
import kotlinx.coroutines.test.runTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Test pagination and sorting features for PhotoRepository.
 */
class PhotoRepositoryPaginationTest {
    
    private lateinit var database: PhotoDatabase
    private lateinit var repository: PhotoRepositoryImpl
    
    @BeforeTest
    fun setup() {
        // Create in-memory database
        val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
        PhotoDatabase.Schema.create(driver)
        database = PhotoDatabase(driver)
        
        repository = PhotoRepositoryImpl(database)
    }
    
    @Test
    fun `getPhotos returns paginated results with limit and offset`() = runTest {
        // Given: 10 photos in the database
        val photos = (1..10).map { i ->
            Photo(
                id = i.toLong(),
                path = "/test/photo$i.jpg",
                fileName = "photo$i.jpg",
                dateTaken = System.currentTimeMillis() - (i * 1000),
                dateModified = System.currentTimeMillis(),
                fileSize = 1000L * i,
                width = 1920,
                height = 1080,
                mimeType = "image/jpeg",
                isFavorite = false
            )
        }
        photos.forEach { repository.insertPhoto(it) }
        
        // When: Request first page (limit 5, offset 0)
        val page1 = repository.getPhotos(limit = 5, offset = 0)
        
        // Then: Should get 5 photos
        assertEquals(5, page1.size)
        assertEquals(1L, page1[0].id)
        
        // When: Request second page (limit 5, offset 5)
        val page2 = repository.getPhotos(limit = 5, offset = 5)
        
        // Then: Should get remaining 5 photos
        assertEquals(5, page2.size)
        assertEquals(6L, page2[0].id)
    }
    
    @Test
    fun `getPhotos sorts by date taken descending`() = runTest {
        // Given: Photos with different dates
        val photo1 = Photo(
            id = 1L,
            path = "/test/old.jpg",
            fileName = "old.jpg",
            dateTaken = 1000000L, // Oldest
            dateModified = System.currentTimeMillis(),
            fileSize = 1000L,
            width = 1920,
            height = 1080,
            mimeType = "image/jpeg",
            isFavorite = false
        )
        val photo2 = Photo(
            id = 2L,
            path = "/test/new.jpg",
            fileName = "new.jpg",
            dateTaken = 3000000L, // Newest
            dateModified = System.currentTimeMillis(),
            fileSize = 1000L,
            width = 1920,
            height = 1080,
            mimeType = "image/jpeg",
            isFavorite = false
        )
        val photo3 = Photo(
            id = 3L,
            path = "/test/middle.jpg",
            fileName = "middle.jpg",
            dateTaken = 2000000L, // Middle
            dateModified = System.currentTimeMillis(),
            fileSize = 1000L,
            width = 1920,
            height = 1080,
            mimeType = "image/jpeg",
            isFavorite = false
        )
        
        repository.insertPhoto(photo1)
        repository.insertPhoto(photo2)
        repository.insertPhoto(photo3)
        
        // When: Get photos sorted by date descending (default)
        val photos = repository.getPhotos(sortBy = SortBy.DATE_DESC)
        
        // Then: Should be sorted newest first
        assertEquals(3, photos.size)
        assertEquals(2L, photos[0].id) // Newest
        assertEquals(3L, photos[1].id) // Middle
        assertEquals(1L, photos[2].id) // Oldest
        assertTrue(photos[0].dateTaken > photos[1].dateTaken)
        assertTrue(photos[1].dateTaken > photos[2].dateTaken)
    }
    
    @Test
    fun `getPhotos sorts by date taken ascending`() = runTest {
        // Given: Photos with different dates
        val photo1 = Photo(
            id = 1L,
            path = "/test/old.jpg",
            fileName = "old.jpg",
            dateTaken = 1000000L, // Oldest
            dateModified = System.currentTimeMillis(),
            fileSize = 1000L,
            width = 1920,
            height = 1080,
            mimeType = "image/jpeg",
            isFavorite = false
        )
        val photo2 = Photo(
            id = 2L,
            path = "/test/new.jpg",
            fileName = "new.jpg",
            dateTaken = 3000000L, // Newest
            dateModified = System.currentTimeMillis(),
            fileSize = 1000L,
            width = 1920,
            height = 1080,
            mimeType = "image/jpeg",
            isFavorite = false
        )
        
        repository.insertPhoto(photo1)
        repository.insertPhoto(photo2)
        
        // When: Get photos sorted by date ascending
        val photos = repository.getPhotos(sortBy = SortBy.DATE_ASC)
        
        // Then: Should be sorted oldest first
        assertEquals(2, photos.size)
        assertEquals(1L, photos[0].id) // Oldest
        assertEquals(2L, photos[1].id) // Newest
        assertTrue(photos[0].dateTaken < photos[1].dateTaken)
    }
    
    @Test
    fun `getPhotos sorts by name ascending`() = runTest {
        // Given: Photos with different names
        val photoZ = Photo(
            id = 1L,
            path = "/test/zebra.jpg",
            fileName = "zebra.jpg",
            dateTaken = System.currentTimeMillis(),
            dateModified = System.currentTimeMillis(),
            fileSize = 1000L,
            width = 1920,
            height = 1080,
            mimeType = "image/jpeg",
            isFavorite = false
        )
        val photoA = Photo(
            id = 2L,
            path = "/test/apple.jpg",
            fileName = "apple.jpg",
            dateTaken = System.currentTimeMillis(),
            dateModified = System.currentTimeMillis(),
            fileSize = 1000L,
            width = 1920,
            height = 1080,
            mimeType = "image/jpeg",
            isFavorite = false
        )
        
        repository.insertPhoto(photoZ)
        repository.insertPhoto(photoA)
        
        // When: Get photos sorted by name ascending
        val photos = repository.getPhotos(sortBy = SortBy.NAME_ASC)
        
        // Then: Should be sorted alphabetically
        assertEquals(2, photos.size)
        assertEquals("apple.jpg", photos[0].fileName)
        assertEquals("zebra.jpg", photos[1].fileName)
    }
    
    @Test
    fun `getPhotos sorts by file size descending`() = runTest {
        // Given: Photos with different sizes
        val smallPhoto = Photo(
            id = 1L,
            path = "/test/small.jpg",
            fileName = "small.jpg",
            dateTaken = System.currentTimeMillis(),
            dateModified = System.currentTimeMillis(),
            fileSize = 1000L,
            width = 1920,
            height = 1080,
            mimeType = "image/jpeg",
            isFavorite = false
        )
        val largePhoto = Photo(
            id = 2L,
            path = "/test/large.jpg",
            fileName = "large.jpg",
            dateTaken = System.currentTimeMillis(),
            dateModified = System.currentTimeMillis(),
            fileSize = 5000000L,
            width = 1920,
            height = 1080,
            mimeType = "image/jpeg",
            isFavorite = false
        )
        
        repository.insertPhoto(smallPhoto)
        repository.insertPhoto(largePhoto)
        
        // When: Get photos sorted by size descending
        val photos = repository.getPhotos(sortBy = SortBy.SIZE_DESC)
        
        // Then: Should be sorted largest first
        assertEquals(2, photos.size)
        assertEquals(2L, photos[0].id) // Largest
        assertEquals(1L, photos[1].id) // Smallest
        assertTrue(photos[0].fileSize > photos[1].fileSize)
    }
    
    @Test
    fun `getPhotos combines pagination and sorting`() = runTest {
        // Given: 6 photos with different dates
        val photos = listOf(
            Photo(1L, "/test/photo1.jpg", "photo1.jpg", 1000000L, System.currentTimeMillis(), 1000L, 1920, 1080, "image/jpeg", false),
            Photo(2L, "/test/photo2.jpg", "photo2.jpg", 2000000L, System.currentTimeMillis(), 1000L, 1920, 1080, "image/jpeg", false),
            Photo(3L, "/test/photo3.jpg", "photo3.jpg", 3000000L, System.currentTimeMillis(), 1000L, 1920, 1080, "image/jpeg", false),
            Photo(4L, "/test/photo4.jpg", "photo4.jpg", 4000000L, System.currentTimeMillis(), 1000L, 1920, 1080, "image/jpeg", false),
            Photo(5L, "/test/photo5.jpg", "photo5.jpg", 5000000L, System.currentTimeMillis(), 1000L, 1920, 1080, "image/jpeg", false),
            Photo(6L, "/test/photo6.jpg", "photo6.jpg", 6000000L, System.currentTimeMillis(), 1000L, 1920, 1080, "image/jpeg", false)
        )
        photos.forEach { repository.insertPhoto(it) }
        
        // When: Get second page (offset 2, limit 3) sorted by date descending
        val page = repository.getPhotos(limit = 3, offset = 2, sortBy = SortBy.DATE_DESC)
        
        // Then: Should get photos 4, 3, 2 (newest first, skipping first 2)
        assertEquals(3, page.size)
        assertEquals(4L, page[0].id)
        assertEquals(3L, page[1].id)
        assertEquals(2L, page[2].id)
    }
}
