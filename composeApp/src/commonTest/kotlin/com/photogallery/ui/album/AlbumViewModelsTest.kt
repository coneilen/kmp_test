package com.photogallery.ui.album

import com.photogallery.domain.model.Album
import com.photogallery.domain.model.Photo
import com.photogallery.domain.repository.AlbumRepository
import com.photogallery.domain.usecase.album.AddPhotoToAlbumUseCase
import com.photogallery.domain.usecase.album.CreateAlbumUseCase
import com.photogallery.domain.usecase.album.DeleteAlbumUseCase
import com.photogallery.domain.usecase.album.GetAlbumsUseCase
import com.photogallery.domain.usecase.album.RemovePhotoFromAlbumUseCase
import com.photogallery.domain.usecase.album.UpdateAlbumCoverUseCase
import com.photogallery.ui.album.AlbumDetailViewModel
import com.photogallery.ui.album.AlbumListViewModel
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.test.resetMain

@OptIn(ExperimentalCoroutinesApi::class)
class AlbumViewModelsTest {

    private val testDispatcher = StandardTestDispatcher()

    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `AlbumListViewModel loads albums on init`() = runTest {
        // Given
        val albums = listOf(
            Album(1, "Summer", null, 0, 0),
            Album(2, "Winter", null, 0, 0)
        )
        val mockAlbumRepo = MockAlbumRepository(albums)
        val mockGetAlbumsUseCase = GetAlbumsUseCase(mockAlbumRepo)
        
        // When
        val viewModel = AlbumListViewModel(
            getAlbumsUseCase = mockGetAlbumsUseCase,
            createAlbumUseCase = CreateAlbumUseCase(mockAlbumRepo),
            deleteAlbumUseCase = DeleteAlbumUseCase(mockAlbumRepo)
        )
        testDispatcher.scheduler.advanceUntilIdle()

        // Then
        assertEquals(albums, viewModel.state.value.albums)
    }

    @Test
    fun `AlbumDetailViewModel loads album on init`() = runTest {
        // Given
        val album = Album(1, "Test Album", null, 0, 0)
        val mockAlbumRepo = MockAlbumRepository(listOf(album))
        val mockPhotoRepo = MockPhotoRepository()

        // When
        val viewModel = AlbumDetailViewModel(
            albumId = album.id,
            albumRepository = mockAlbumRepo,
            getAlbumsUseCase = GetAlbumsUseCase(mockAlbumRepo),
            addPhotoToAlbumUseCase = AddPhotoToAlbumUseCase(mockAlbumRepo, mockPhotoRepo),
            removePhotoFromAlbumUseCase = RemovePhotoFromAlbumUseCase(mockAlbumRepo),
            updateAlbumCoverUseCase = UpdateAlbumCoverUseCase(mockAlbumRepo, mockPhotoRepo),
            deleteAlbumUseCase = DeleteAlbumUseCase(mockAlbumRepo)
        )
        testDispatcher.scheduler.advanceUntilIdle()

        // Then
        assertEquals(album, viewModel.state.value.album)
    }
}

private fun createTestPhoto(id: Long) = Photo(id, "/path/$id", "file$id", 0, 0, 0, 0, 0, "", false)

private class MockAlbumRepository(private val albums: List<Album> = emptyList()) : AlbumRepository {
    override suspend fun getAllAlbums(): List<Album> = albums
    override fun observeAlbums(): Flow<List<Album>> = flowOf(albums)
    override suspend fun getAlbumById(id: Long): Album? = albums.find { it.id == id }
    override suspend fun insertAlbum(album: Album): Long = album.id
    override suspend fun updateAlbum(album: Album) {}
    override suspend fun deleteAlbum(id: Long) {}
    override suspend fun getPhotosInAlbum(albumId: Long): List<Photo> = emptyList()
    override fun observePhotosInAlbum(albumId: Long): Flow<List<Photo>> = flowOf(emptyList())
    override suspend fun addPhotoToAlbum(photoId: Long, albumId: Long) {}
    override suspend fun removePhotoFromAlbum(photoId: Long, albumId: Long) {}
    override suspend fun getAlbumCountForPhoto(photoId: Long): Int = 0
}

private class MockPhotoRepository : com.photogallery.domain.repository.PhotoRepository {
    override suspend fun getAllPhotos(): List<Photo> = emptyList()
    override suspend fun getPhotos(limit: Int, offset: Int, sortBy: com.photogallery.domain.repository.SortBy): List<Photo> = emptyList()
    override suspend fun getPhotoById(id: Long): Photo? = null
    override suspend fun insertPhoto(photo: Photo): Long = 0
    override suspend fun updatePhoto(photo: Photo) {}
    override suspend fun deletePhoto(id: Long) {}
    override fun observePhotos(): Flow<List<Photo>> = flowOf(emptyList())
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
