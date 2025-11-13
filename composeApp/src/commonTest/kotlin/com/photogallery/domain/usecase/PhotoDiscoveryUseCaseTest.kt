package com.photogallery.domain.usecase

import com.photogallery.domain.model.Photo
import com.photogallery.domain.repository.PhotoRepository
import com.photogallery.domain.repository.SortBy
import com.photogallery.platform.IExifExtractor
import com.photogallery.platform.ExifMetadata
import com.photogallery.platform.IFileSystemAccess
import com.photogallery.platform.PhotoFile
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest

class PhotoDiscoveryUseCaseTest {

    @Test
    fun `discoverPhotos returns success when photos are found`() = runTest {
        // Given
        val mockFileSystem = MockFileSystemAccess(
            photos = listOf(
                PhotoFile(
                    path = "/path/to/photo1.jpg",
                    fileName = "photo1.jpg",
                    dateTaken = 1672531200000L, // 2023-01-01
                    fileSize = 1024,
                    width = 1920,
                    height = 1080,
                    mimeType = "image/jpeg"
                )
            )
        )
        val mockRepo = MockPhotoRepository()
        val useCase = PhotoDiscoveryUseCase(mockFileSystem, mockRepo, MockExifExtractor())

        // When
        val result = useCase.execute()

        // Then
        assert(result.isSuccess)
        assertEquals(1, result.getOrNull())
        assertEquals(1, mockRepo.photos.size)
        assertEquals("/path/to/photo1.jpg", mockRepo.photos.first().path)
    }

    @Test
    fun `discoverPhotos returns empty list when no photos exist`() = runTest {
        // Given
        val mockFileSystem = MockFileSystemAccess(photos = emptyList())
        val mockRepo = MockPhotoRepository()
        val useCase = PhotoDiscoveryUseCase(mockFileSystem, mockRepo, MockExifExtractor())

        // When
        val result = useCase.execute()

        // Then
        assert(result.isSuccess)
        assertEquals(0, result.getOrNull())
        assertEquals(0, mockRepo.photos.size)
    }

    @Test
    fun `discoverPhotos does not re-insert existing photos`() = runTest {
        // Given
        val existingPhoto = Photo(
            id = 1L,
            path = "/path/to/photo1.jpg",
            fileName = "photo1.jpg",
            dateTaken = 1672531200000L,
            dateModified = 1672531200000L,
            fileSize = 1024,
            width = 1920,
            height = 1080,
            mimeType = "image/jpeg",
            isFavorite = false
        )
        val mockFileSystem = MockFileSystemAccess(
            photos = listOf(
                PhotoFile(
                    path = "/path/to/photo1.jpg",
                    fileName = "photo1.jpg",
                    dateTaken = 1672531200000L,
                    fileSize = 1024,
                    width = 1920,
                    height = 1080,
                    mimeType = "image/jpeg"
                )
            )
        )
        val mockRepo = MockPhotoRepository(initialPhotos = mutableListOf(existingPhoto))
        val useCase = PhotoDiscoveryUseCase(mockFileSystem, mockRepo, MockExifExtractor())

        // When
        val result = useCase.execute()

        // Then
        assert(result.isSuccess)
        assertEquals(0, result.getOrNull()) // 0 newly discovered
        assertEquals(1, mockRepo.photos.size) // Still only 1 photo
    }

    @Test
    fun `discoverPhotos handles file system errors gracefully`() = runTest {
        // Given
        val mockFileSystem = MockFileSystemAccess(shouldThrowError = true)
        val mockRepo = MockPhotoRepository()
        val useCase = PhotoDiscoveryUseCase(mockFileSystem, mockRepo, MockExifExtractor())

        // When
        val result = useCase.execute()

        // Then
        assert(result.isFailure)
    }

    @Test
    fun `discoverPhotos sorts photos by date taken descending`() = runTest {
        // Given
        val mockFileSystem = MockFileSystemAccess(
            photos = listOf(
                PhotoFile("/path/to/photo1.jpg", "photo1.jpg", 1000L, 1024, 0, 0, ""),
                PhotoFile("/path/to/photo2.jpg", "photo2.jpg", 2000L, 2048, 0, 0, "")
            )
        )
        val mockRepo = MockPhotoRepository()
        val useCase = PhotoDiscoveryUseCase(mockFileSystem, mockRepo, MockExifExtractor())

        // When
        useCase.execute()

        // Then
        assertEquals(2, mockRepo.photos.size)
        assertEquals(2000L, mockRepo.photos[0].dateTaken)
        assertEquals(1000L, mockRepo.photos[1].dateTaken)
    }
}

// Mock implementations for testing

private class MockExifExtractor : IExifExtractor {
    override suspend fun extractMetadata(path: String): ExifMetadata = ExifMetadata()
    override suspend fun extractLocationName(latitude: Double, longitude: Double): String? = null
}

private class MockFileSystemAccess(
    private val photos: List<PhotoFile> = emptyList(),
    private val shouldThrowError: Boolean = false
) : IFileSystemAccess {
    override suspend fun getPhotos(): List<PhotoFile> {
        if (shouldThrowError) throw Exception("File system error")
        return photos
    }

    override fun streamPhotos(): kotlinx.coroutines.flow.Flow<PhotoFile> {
        if (shouldThrowError) throw Exception("File system error")
        // Sort photos by date descending to match expected behavior from file system
        return kotlinx.coroutines.flow.flowOf(*photos.sortedByDescending { it.dateTaken }.toTypedArray())
    }

    override suspend fun readPhotoBytes(path: String): ByteArray {
        return ByteArray(0)
    }
}

private class MockPhotoRepository(
    initialPhotos: MutableList<Photo> = mutableListOf()
) : PhotoRepository {
    val photos: MutableList<Photo> = initialPhotos

    override suspend fun getAllPhotos(): List<Photo> {
        return photos
    }

    override suspend fun insertPhoto(photo: Photo): Long {
        val newId = (photos.maxOfOrNull { it.id } ?: 0L) + 1
        photos.add(photo.copy(id = newId))
        return newId
    }

    override suspend fun getPhotoById(id: Long): Photo? = photos.find { it.id == id }
    override suspend fun getPhotos(limit: Int, offset: Int, sortBy: SortBy): List<Photo> = photos
    override suspend fun deletePhoto(id: Long) {}
    override suspend fun updatePhoto(photo: Photo) {}
    override fun observePhotos(): Flow<List<Photo>> = flowOf(photos)
    override suspend fun searchPhotos(query: String, limit: Int, offset: Int): List<Photo> = emptyList()
    override suspend fun filterByDate(startDate: Long?, endDate: Long?, limit: Int, offset: Int): List<Photo> = emptyList()
    override suspend fun filterByCamera(cameraModel: String, limit: Int, offset: Int): List<Photo> = emptyList()
    override suspend fun filterByTags(tagIds: List<Long>, limit: Int, offset: Int): List<Photo> = emptyList()
    override suspend fun getCameraModels(): List<String> = emptyList()
    override suspend fun getFavoritePhotos(): List<Photo> = emptyList()
    override suspend fun toggleFavorite(photoId: Long) {}
    override suspend fun insertPhotoMetadata(metadata: com.photogallery.domain.model.PhotoMetadata) {}
    override suspend fun getPhotoMetadata(photoId: Long): com.photogallery.domain.model.PhotoMetadata? = null
    override suspend fun recreateFtsTable() {}
    override suspend fun rebuildFtsIndex() {}
    override suspend fun getPhotosNeedingGeolocation(limit: Int): List<Photo> = emptyList()
    override suspend fun getPhotosNeedingAITags(limit: Int): List<Photo> = emptyList()
    override suspend fun markPhotoAsAITagged(photoId: Long): Result<Unit> = Result.success(Unit)
    override suspend fun countPhotosNeedingAITags(): Long = 0L
}
