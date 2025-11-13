package com.photogallery.domain.usecase.album

import com.photogallery.domain.model.Album
import com.photogallery.domain.model.Photo
import com.photogallery.domain.repository.AlbumRepository
import com.photogallery.domain.repository.PhotoRepository
import com.photogallery.domain.repository.SortBy
import com.photogallery.domain.usecase.album.CreateAlbumUseCase
import com.photogallery.domain.usecase.album.GetAlbumsUseCase
import com.photogallery.domain.usecase.album.AddPhotoToAlbumUseCase
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest

class AlbumUseCasesTest {

    @Test
    fun `GetAlbumsUseCase returns albums from repository`() = runTest {
        // Given
        val albums = listOf(
            Album(1, "Vacation", null, 0, 0),
            Album(2, "Family", null, 0, 0)
        )
        val mockRepo = MockAlbumRepository(albums = albums.toMutableList())
        val useCase = GetAlbumsUseCase(mockRepo)

        // When
        val result = useCase()

        // Then
        assertTrue(result.isSuccess)
    }

    @Test
    fun `CreateAlbumUseCase creates an album`() = runTest {
        // Given
        val repository = MockAlbumRepository()
        val useCase = CreateAlbumUseCase(repository)

        // When
        val result = useCase("New Album")

        // Then
        assertTrue(result.isSuccess)
        assertEquals(1, repository.albums.size)
        assertEquals("New Album", repository.albums.first().name)
    }

    @Test
    fun `AddPhotoToAlbumUseCase adds photos to album`() = runTest {
        // Given
        val albumId = 1L
        val photo1 = createTestPhoto(101L)
        
        val mockAlbumRepo = MockAlbumRepository(albums = mutableListOf(Album(albumId, "Test", null, 0, 0)))
        val mockPhotoRepo = MockPhotoRepository(listOf(photo1))
        val useCase = AddPhotoToAlbumUseCase(mockAlbumRepo, mockPhotoRepo)

        // When
        val result = useCase(photo1.id, albumId)

        // Then
        assertTrue(result.isSuccess)
    }
}

private fun createTestPhoto(id: Long) = Photo(id, "/path/$id", "file$id", 0, 0, 0, 0, 0, "", false)

/**
 * Mock AlbumRepository for testing use cases.
 */
class MockAlbumRepository(
    private val shouldThrowError: Boolean = false,
    albums: List<Album> = emptyList()
) : AlbumRepository {
    val albums = mutableListOf<Album>()
    private val junctions = mutableMapOf<Long, MutableList<Long>>() // albumId to List(photoId)

    init {
        this.albums.addAll(albums)
    }

    override suspend fun getAllAlbums(): List<Album> {
        if (shouldThrowError) throw Exception("Repository error")
        return albums.toList()
    }

    override fun observeAlbums(): Flow<List<Album>> = flowOf(albums)

    override suspend fun getAlbumById(id: Long): Album? {
        if (shouldThrowError) throw Exception("Repository error")
        return albums.find { it.id == id }
    }

    override suspend fun insertAlbum(album: Album): Long {
        if (shouldThrowError) throw Exception("Repository error")
        val newId = (albums.maxOfOrNull { it.id } ?: 0) + 1
        val newAlbum = album.copy(id = newId)
        albums.add(newAlbum)
        return newId
    }

    override suspend fun updateAlbum(album: Album) {
        if (shouldThrowError) throw Exception("Repository error")
        val index = albums.indexOfFirst { it.id == album.id }
        if (index != -1) {
            albums[index] = album
        }
    }

    override suspend fun deleteAlbum(id: Long) {
        if (shouldThrowError) throw Exception("Repository error")
        albums.removeIf { it.id == id }
        junctions.remove(id)
    }

    override suspend fun getPhotosInAlbum(albumId: Long): List<Photo> = emptyList()

    override suspend fun addPhotoToAlbum(photoId: Long, albumId: Long) {
        junctions.getOrPut(albumId) { mutableListOf() }.add(photoId)
    }

    override suspend fun removePhotoFromAlbum(photoId: Long, albumId: Long) {
        junctions[albumId]?.remove(photoId)
    }

    override fun observePhotosInAlbum(albumId: Long): Flow<List<Photo>> = flowOf(emptyList())
    
    override suspend fun getAlbumCountForPhoto(photoId: Long): Int {
        return junctions.values.count { it.contains(photoId) }
    }
}

private class MockPhotoRepository(val photos: List<Photo> = emptyList()) : PhotoRepository {
    override suspend fun getAllPhotos(): List<Photo> = photos
    override suspend fun getPhotos(limit: Int, offset: Int, sortBy: SortBy): List<Photo> = photos
    override suspend fun getPhotoById(id: Long): Photo? = photos.find { it.id == id }
    override suspend fun insertPhoto(photo: Photo): Long = 0L
    override suspend fun updatePhoto(photo: Photo) {}
    override suspend fun deletePhoto(id: Long) {}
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
