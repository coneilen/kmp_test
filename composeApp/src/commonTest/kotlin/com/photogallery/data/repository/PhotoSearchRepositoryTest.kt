package com.photogallery.data.repository

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.photogallery.data.PhotoDatabase
import com.photogallery.domain.model.Photo
import com.photogallery.domain.repository.PhotoRepository
import kotlinx.coroutines.test.runTest
import kotlin.test.*

/**
 * Tests for photo search functionality including FTS4 full-text search.
 * Following TDD approach - these tests should fail initially.
 */
class PhotoSearchRepositoryTest {
    
    private lateinit var driver: SqlDriver
    private lateinit var database: PhotoDatabase
    private lateinit var repository: PhotoRepository
    
    @BeforeTest
    fun setup() {
        driver = createTestDriver()
        database = createTestDatabase(driver)
        repository = PhotoRepositoryImpl(database)
        
        // Clear all data before each test
        database.photoQueries.deleteAllPhotos()
        database.photoFtsQueries.clearFtsIndex()
    }
    
    @AfterTest
    fun teardown() {
        driver.close()
    }
    
    // ===== Helper Functions =====
    
    private fun createTestDriver(): SqlDriver {
        return JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY).also { driver ->
            PhotoDatabase.Schema.create(driver)
        }
    }
    
    private fun createTestDatabase(driver: SqlDriver): PhotoDatabase {
        return PhotoDatabase(driver)
    }
    
    // ===== FTS5 Full-Text Search Tests =====
    
    @Test
    fun searchPhotos_byFileName_returnsMatchingPhotos() = runTest {
        // Given: Photos with different file names
        val photo1 = createTestPhoto(id = 1, fileName = "vacation_beach.jpg")
        val photo2 = createTestPhoto(id = 2, fileName = "work_meeting.jpg")
        val photo3 = createTestPhoto(id = 3, fileName = "family_vacation.jpg")
        
        repository.insertPhoto(photo1)
        repository.insertPhoto(photo2)
        repository.insertPhoto(photo3)
        
        // FTS index is automatically populated by insertPhoto()
        
        // When: Searching for "vacation"
        val results = repository.searchPhotos(query = "vacation", limit = 50, offset = 0)
        
        // Then: Should return photos 1 and 3
        assertEquals(2, results.size)
        assertTrue(results.any { it.id == 1L })
        assertTrue(results.any { it.id == 3L })
        assertFalse(results.any { it.id == 2L })
    }
    
    @Test
    fun searchPhotos_byPartialFileName_returnsMatchingPhotos() = runTest {
        // Given: Photos with various names
        val photo1 = createTestPhoto(id = 1, fileName = "sunset_2023.jpg")
        val photo2 = createTestPhoto(id = 2, fileName = "sunrise_2024.jpg")
        val photo3 = createTestPhoto(id = 3, fileName = "mountain_view.jpg")
        
        repository.insertPhoto(photo1)
        repository.insertPhoto(photo2)
        repository.insertPhoto(photo3)
        
        // FTS index is automatically populated by insertPhoto()
        
        // When: Searching for term "sun*" (FTS4 prefix matching with wildcard)
        val results = repository.searchPhotos(query = "sun*", limit = 50, offset = 0)
        
        // Then: Should return photos with "sun" prefix in name (both sunset and sunrise)
        assertEquals(2, results.size)
        assertTrue(results.any { it.id == 1L })
        assertTrue(results.any { it.id == 2L })
    }
    
    @Test
    fun searchPhotos_withNoMatches_returnsEmptyList() = runTest {
        // Given: Photos that don't match search term
        val photo1 = createTestPhoto(id = 1, fileName = "beach.jpg")
        val photo2 = createTestPhoto(id = 2, fileName = "mountain.jpg")
        
        repository.insertPhoto(photo1)
        repository.insertPhoto(photo2)
        
        // FTS index is automatically populated by insertPhoto()
        
        // When: Searching for term that doesn't exist
        val results = repository.searchPhotos(query = "nonexistent", limit = 50, offset = 0)
        
        // Then: Should return empty list
        assertTrue(results.isEmpty())
    }
    
    @Test
    fun searchPhotos_caseInsensitive_returnsMatches() = runTest {
        // Given: Photos with mixed case names
        val photo1 = createTestPhoto(id = 1, fileName = "VACATION.jpg")
        val photo2 = createTestPhoto(id = 2, fileName = "Beach.jpg")
        
        repository.insertPhoto(photo1)
        repository.insertPhoto(photo2)
        
        // FTS index is automatically populated by insertPhoto()
        
        // When: Searching with lowercase
        val results = repository.searchPhotos(query = "vacation", limit = 50, offset = 0)
        
        // Then: Should find the photo regardless of case
        assertEquals(1, results.size)
        assertEquals(1L, results[0].id)
    }
    
    @Test
    fun searchPhotos_withPagination_returnsCorrectSubset() = runTest {
        // Given: Many photos matching search term
        repeat(25) { i ->
            val photo = createTestPhoto(
                id = i.toLong() + 1,
                fileName = "photo_$i.jpg"
            )
            repository.insertPhoto(photo)
        }
        
        // FTS index is automatically populated by insertPhoto()
        
        // When: Searching with pagination (limit 10, offset 5)
        val results = repository.searchPhotos(
            query = "photo",
            limit = 10,
            offset = 5
        )
        
        // Then: Should return 10 photos starting from index 5
        assertEquals(10, results.size)
    }
    
    // ===== Filter by Date Range Tests =====
    
    @Test
    fun filterByDate_withStartAndEndDate_returnsPhotosInRange() = runTest {
        // Given: Photos taken at different times
        val jan1 = 1704067200000L  // 2024-01-01 00:00:00
        val feb1 = 1706745600000L  // 2024-02-01 00:00:00
        val mar1 = 1709251200000L  // 2024-03-01 00:00:00
        
        val photo1 = createTestPhoto(id = 1, dateTaken = jan1)
        val photo2 = createTestPhoto(id = 2, dateTaken = feb1)
        val photo3 = createTestPhoto(id = 3, dateTaken = mar1)
        
        repository.insertPhoto(photo1)
        repository.insertPhoto(photo2)
        repository.insertPhoto(photo3)
        
        // When: Filtering from Jan 15 to Feb 15
        val startDate = jan1 + (14 * 24 * 60 * 60 * 1000L)  // Jan 15
        val endDate = feb1 + (14 * 24 * 60 * 60 * 1000L)    // Feb 15
        
        val results = repository.filterByDate(startDate = startDate, endDate = endDate)
        
        // Then: Should return only photo2 (Feb 1)
        assertEquals(1, results.size)
        assertEquals(2L, results[0].id)
    }
    
    @Test
    fun filterByDate_withOnlyStartDate_returnsPhotosAfter() = runTest {
        // Given: Photos taken at different times
        val jan1 = 1704067200000L
        val feb1 = 1706745600000L
        val mar1 = 1709251200000L
        
        val photo1 = createTestPhoto(id = 1, dateTaken = jan1)
        val photo2 = createTestPhoto(id = 2, dateTaken = feb1)
        val photo3 = createTestPhoto(id = 3, dateTaken = mar1)
        
        repository.insertPhoto(photo1)
        repository.insertPhoto(photo2)
        repository.insertPhoto(photo3)
        
        // When: Filtering from Feb 1 onwards
        val results = repository.filterByDate(startDate = feb1, endDate = null)
        
        // Then: Should return photo2 and photo3
        assertEquals(2, results.size)
        assertTrue(results.any { it.id == 2L })
        assertTrue(results.any { it.id == 3L })
    }
    
    @Test
    fun filterByDate_withOnlyEndDate_returnsPhotosBefore() = runTest {
        // Given: Photos taken at different times
        val jan1 = 1704067200000L
        val feb1 = 1706745600000L
        val mar1 = 1709251200000L
        
        val photo1 = createTestPhoto(id = 1, dateTaken = jan1)
        val photo2 = createTestPhoto(id = 2, dateTaken = feb1)
        val photo3 = createTestPhoto(id = 3, dateTaken = mar1)
        
        repository.insertPhoto(photo1)
        repository.insertPhoto(photo2)
        repository.insertPhoto(photo3)
        
        // When: Filtering up to Feb 1
        val results = repository.filterByDate(startDate = null, endDate = feb1)
        
        // Then: Should return photo1 and photo2
        assertEquals(2, results.size)
        assertTrue(results.any { it.id == 1L })
        assertTrue(results.any { it.id == 2L })
    }
    
    // ===== Filter by Camera Model Tests =====
    
    @Test
    fun filterByCamera_returnsPhotosWithMatchingCamera() = runTest {
        // Given: Photos with different cameras and metadata
        val photo1 = createTestPhoto(id = 1, fileName = "photo1.jpg")
        val photo2 = createTestPhoto(id = 2, fileName = "photo2.jpg")
        val photo3 = createTestPhoto(id = 3, fileName = "photo3.jpg")
        
        repository.insertPhoto(photo1)
        repository.insertPhoto(photo2)
        repository.insertPhoto(photo3)
        
        // Add metadata with camera info
        database.photoMetadataQueries.insertMetadata(
            photoId = 1,
            cameraModel = "iPhone 13 Pro",
            cameraMake = "Apple",
            lens = null,
            iso = 100,
            aperture = "f/1.8",
            shutterSpeed = "1/100",
            focalLength = "26mm",
            latitude = null,
            longitude = null,
            altitude = null,
            locationName = null,
            flash = null,
            orientation = null
        )
        
        database.photoMetadataQueries.insertMetadata(
            photoId = 2,
            cameraModel = "Canon EOS R5",
            cameraMake = "Canon",
            lens = "RF 24-70mm",
            iso = 400,
            aperture = "f/2.8",
            shutterSpeed = "1/250",
            focalLength = "50mm",
            latitude = null,
            longitude = null,
            altitude = null,
            locationName = null,
            flash = null,
            orientation = null
        )
        
        database.photoMetadataQueries.insertMetadata(
            photoId = 3,
            cameraModel = "iPhone 13 Pro",
            cameraMake = "Apple",
            lens = null,
            iso = 200,
            aperture = "f/1.8",
            shutterSpeed = "1/120",
            focalLength = "26mm",
            latitude = null,
            longitude = null,
            altitude = null,
            locationName = null,
            flash = null,
            orientation = null
        )
        
        // When: Filtering by "iPhone 13 Pro"
        val results = repository.filterByCamera(cameraModel = "iPhone 13 Pro")
        
        // Then: Should return photos 1 and 3
        assertEquals(2, results.size)
        assertTrue(results.any { it.id == 1L })
        assertTrue(results.any { it.id == 3L })
    }
    
    @Test
    fun getCameraModels_returnsUniqueModels() = runTest {
        // Given: Photos with various cameras
        val photo1 = createTestPhoto(id = 1, fileName = "photo1.jpg")
        val photo2 = createTestPhoto(id = 2, fileName = "photo2.jpg")
        val photo3 = createTestPhoto(id = 3, fileName = "photo3.jpg")
        
        repository.insertPhoto(photo1)
        repository.insertPhoto(photo2)
        repository.insertPhoto(photo3)
        
        database.photoMetadataQueries.insertMetadata(
            photoId = 1,
            cameraModel = "iPhone 13 Pro",
            cameraMake = "Apple",
            lens = null, iso = 100, aperture = null,
            shutterSpeed = null, focalLength = null,
            latitude = null, longitude = null,
            altitude = null, locationName = null, flash = null, orientation = null
        )
        
        database.photoMetadataQueries.insertMetadata(
            photoId = 2,
            cameraModel = "Canon EOS R5",
            cameraMake = "Canon",
            lens = null, iso = 400, aperture = null,
            shutterSpeed = null, focalLength = null,
            latitude = null, longitude = null,
            altitude = null, locationName = null, flash = null, orientation = null
        )
        
        database.photoMetadataQueries.insertMetadata(
            photoId = 3,
            cameraModel = "iPhone 13 Pro",  // Duplicate
            cameraMake = "Apple",
            lens = null, iso = 200, aperture = null,
            shutterSpeed = null, focalLength = null,
            latitude = null, longitude = null,
            altitude = null, locationName = null, flash = null, orientation = null
        )
        
        // When: Getting all camera models
        val models = repository.getCameraModels()
        
        // Then: Should return unique models sorted
        assertEquals(2, models.size)
        assertEquals("Canon EOS R5", models[0])
        assertEquals("iPhone 13 Pro", models[1])
    }
    
    // ===== Filter by Tags Tests =====
    
    @Test
    fun filterByTags_returnsPhotosWithAllTags() = runTest {
        // Given: Photos with various tags
        val photo1 = createTestPhoto(id = 1, fileName = "photo1.jpg")
        val photo2 = createTestPhoto(id = 2, fileName = "photo2.jpg")
        val photo3 = createTestPhoto(id = 3, fileName = "photo3.jpg")
        
        repository.insertPhoto(photo1)
        repository.insertPhoto(photo2)
        repository.insertPhoto(photo3)
        
        // Create tags
        val now = System.currentTimeMillis()
        database.tagQueries.insertTag(id = 1, name = "Vacation", color = "#FF5722", dateCreated = now)
        database.tagQueries.insertTag(id = 2, name = "Beach", color = "#2196F3", dateCreated = now)
        database.tagQueries.insertTag(id = 3, name = "Family", color = "#4CAF50", dateCreated = now)
        
        // Tag photos
        database.photoTagJunctionQueries.addTagToPhoto(photoId = 1, tagId = 1) // Vacation
        database.photoTagJunctionQueries.addTagToPhoto(photoId = 1, tagId = 2) // Beach
        
        database.photoTagJunctionQueries.addTagToPhoto(photoId = 2, tagId = 1) // Vacation
        database.photoTagJunctionQueries.addTagToPhoto(photoId = 2, tagId = 3) // Family
        
        database.photoTagJunctionQueries.addTagToPhoto(photoId = 3, tagId = 2) // Beach
        
        // When: Filtering by "Vacation" tag
        val results = repository.filterByTags(tagIds = listOf(1))
        
        // Then: Should return photos 1 and 2
        assertEquals(2, results.size)
        assertTrue(results.any { it.id == 1L })
        assertTrue(results.any { it.id == 2L })
    }
    
    @Test
    fun filterByTags_withMultipleTags_returnsPhotosWithAnyTag() = runTest {
        // Given: Photos with various tags
        val photo1 = createTestPhoto(id = 1, fileName = "photo1.jpg")
        val photo2 = createTestPhoto(id = 2, fileName = "photo2.jpg")
        val photo3 = createTestPhoto(id = 3, fileName = "photo3.jpg")
        
        repository.insertPhoto(photo1)
        repository.insertPhoto(photo2)
        repository.insertPhoto(photo3)
        
        // Create tags
        val now = System.currentTimeMillis()
        database.tagQueries.insertTag(id = 1, name = "Vacation", color = "#FF5722", dateCreated = now)
        database.tagQueries.insertTag(id = 2, name = "Beach", color = "#2196F3", dateCreated = now)
        database.tagQueries.insertTag(id = 3, name = "Family", color = "#4CAF50", dateCreated = now)
        
        // Tag photos
        database.photoTagJunctionQueries.addTagToPhoto(photoId = 1, tagId = 1)
        database.photoTagJunctionQueries.addTagToPhoto(photoId = 2, tagId = 2)
        database.photoTagJunctionQueries.addTagToPhoto(photoId = 3, tagId = 3)
        
        // When: Filtering by "Vacation" OR "Beach" tags
        val results = repository.filterByTags(tagIds = listOf(1, 2))
        
        // Then: Should return photos 1 and 2
        assertEquals(2, results.size)
        assertTrue(results.any { it.id == 1L })
        assertTrue(results.any { it.id == 2L })
    }
    
    // ===== Helper Functions =====
    
    private fun createTestPhoto(
        id: Long,
        fileName: String = "test_photo_$id.jpg",
        dateTaken: Long = System.currentTimeMillis()
    ): Photo {
        return Photo(
            id = id,
            path = "/test/photos/$fileName",
            fileName = fileName,
            dateTaken = dateTaken,
            dateModified = dateTaken,
            fileSize = 1024 * 1024, // 1MB
            width = 1920,
            height = 1080,
            mimeType = "image/jpeg",
            isFavorite = false
        )
    }
}
