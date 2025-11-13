package com.photogallery.ui.screens.gallery

import app.cash.turbine.test
import com.photogallery.domain.model.GridColumns
import com.photogallery.domain.model.Photo
import com.photogallery.domain.model.ViewMode
import com.photogallery.domain.repository.PhotoRepository
import com.photogallery.domain.repository.PreferencesRepository
import com.photogallery.domain.repository.SortBy
import com.photogallery.domain.service.PhotoIndexer
import com.photogallery.domain.service.GeolocationWorker
import com.photogallery.domain.usecase.IPhotoDiscoveryUseCase
import com.photogallery.platform.IPermissionHandler
import com.photogallery.platform.PermissionStatus
import com.photogallery.platform.PhotoLibraryObserver
import com.photogallery.ui.screens.gallery.PhotoGalleryUiState
import com.photogallery.ui.screens.gallery.PhotoGalleryViewModel
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.test.resetMain

@OptIn(ExperimentalCoroutinesApi::class)
class PhotoGalleryViewModelTest {
    
    private val testDispatcher = StandardTestDispatcher()
    private lateinit var viewModel: PhotoGalleryViewModel
    private lateinit var mockRepository: MockPhotoRepository
    private lateinit var mockPreferences: MockPreferencesRepository
    private lateinit var mockPhotoIndexer: PhotoIndexer
    private lateinit var mockObserver: MockPhotoLibraryObserver
    private lateinit var mockGeolocationWorker: GeolocationWorker
    
    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        val mockDiscovery = MockPhotoDiscoveryUseCase()
        val mockPermission = MockPermissionHandler(PermissionStatus.Granted)
        mockPhotoIndexer = PhotoIndexer(mockDiscovery, mockPermission)
        mockObserver = MockPhotoLibraryObserver()
        mockGeolocationWorker = createMockGeolocationWorker()
    }
    
    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }
    
    @Test
    fun `initial state is Loading`() = runTest(testDispatcher) {
        // Given
        mockRepository = MockPhotoRepository(emptyList())
        mockPreferences = MockPreferencesRepository()
        
        // When
        viewModel = PhotoGalleryViewModel(mockRepository, mockPreferences, mockPhotoIndexer, mockObserver, mockGeolocationWorker)
        
        // Then
        viewModel.uiState.test {
            assertEquals(PhotoGalleryUiState.Loading, awaitItem())
        }
    }
    
    @Test
    fun `loadPhotos updates state to Loaded with photos`() = runTest(testDispatcher) {
        // Given
        val photos = (1..5).map { createTestPhoto(it.toLong()) }
        mockRepository = MockPhotoRepository(photos)
        mockPreferences = MockPreferencesRepository()
        
        // When
        viewModel = PhotoGalleryViewModel(mockRepository, mockPreferences, mockPhotoIndexer, mockObserver, mockGeolocationWorker)
        testDispatcher.scheduler.advanceUntilIdle()
        
        // Then
        viewModel.uiState.test {
            val state = awaitItem()
            assertIs<PhotoGalleryUiState.Loaded>(state)
            assertEquals(5, state.photos.size)
        }
    }

    private fun createTestPhoto(id: Long): Photo {
        return Photo(id, "/path/$id", "file$id", 0, 0, 0, 0, 0, "", false)
    }
}

private class MockPhotoRepository(
    private val initialPhotos: List<Photo> = emptyList(),
) : PhotoRepository {
    private var photos = initialPhotos.toMutableList()
    
    override suspend fun getPhotos(limit: Int, offset: Int, sortBy: SortBy): List<Photo> {
        val sorted = when(sortBy) {
            SortBy.DATE_DESC -> photos.sortedByDescending { it.dateTaken }
            SortBy.DATE_ASC -> photos.sortedBy { it.dateTaken }
            else -> photos
        }
        return sorted.drop(offset).take(limit)
    }
    
    override suspend fun getPhotoById(id: Long): Photo? = photos.find { it.id == id }
    override suspend fun insertPhoto(photo: Photo): Long {
        photos.add(photo)
        return photo.id
    }
    override suspend fun getAllPhotos(): List<Photo> = photos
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
}

private class MockPreferencesRepository(
    initialColumns: GridColumns = GridColumns.THREE,
    initialViewMode: ViewMode = ViewMode.GRID
) : PreferencesRepository {
    private val columnsFlow = MutableStateFlow(initialColumns)
    private val viewModeFlow = MutableStateFlow(initialViewMode)
    
    override suspend fun setGridColumns(columns: GridColumns) {
        columnsFlow.value = columns
    }
    override fun observeGridColumns(): Flow<GridColumns> = columnsFlow
    override suspend fun setViewMode(mode: ViewMode) {
        viewModeFlow.value = mode
    }
    override fun observeViewMode(): Flow<ViewMode> = viewModeFlow

    override suspend fun getGridColumns(): GridColumns = columnsFlow.value
    override suspend fun getViewMode(): ViewMode = viewModeFlow.value
}

// Mocks needed for PhotoIndexer dependency
private class MockPhotoDiscoveryUseCase : IPhotoDiscoveryUseCase {
    override suspend fun execute(): Result<Int> = Result.success(0)
}
private class MockPermissionHandler(private val status: PermissionStatus) : IPermissionHandler {
    override suspend fun checkPermission(): PermissionStatus = status
    override suspend fun requestPermission(): PermissionStatus = status
}

private class MockPhotoLibraryObserver : PhotoLibraryObserver {
    override val changes: Flow<Boolean> = flowOf()
    override fun startObserving() {}
    override fun stopObserving() {}
}

// Create a test-specific instance with mocked dependencies
private fun createMockGeolocationWorker(): GeolocationWorker {
    return GeolocationWorker(
        photoRepository = MockPhotoRepository(),
        exifExtractor = MockExifExtractor()
    )
}

private class MockExifExtractor : com.photogallery.platform.IExifExtractor {
    override suspend fun extractMetadata(path: String): com.photogallery.platform.ExifMetadata {
        return com.photogallery.platform.ExifMetadata()
    }
    
    override suspend fun extractLocationName(latitude: Double, longitude: Double): String? {
        return null
    }
}
