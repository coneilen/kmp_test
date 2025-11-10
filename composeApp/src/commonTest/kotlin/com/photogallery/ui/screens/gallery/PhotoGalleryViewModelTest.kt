package com.photogallery.ui.screens.gallery

import app.cash.turbine.test
import com.photogallery.domain.model.GridColumns
import com.photogallery.domain.model.Photo
import com.photogallery.domain.repository.PhotoRepository
import com.photogallery.domain.repository.PreferencesRepository
import com.photogallery.domain.repository.SortBy
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/**
 * Test for PhotoGalleryViewModel.
 * Tests photo loading, pagination, sorting, and UI state management.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class PhotoGalleryViewModelTest {
    
    private val testDispatcher = StandardTestDispatcher()
    private lateinit var viewModel: PhotoGalleryViewModel
    private lateinit var mockRepository: MockPhotoRepository
    private lateinit var mockPreferences: MockPreferencesRepository
    
    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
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
        viewModel = PhotoGalleryViewModel(mockRepository, mockPreferences)
        
        // Then
        viewModel.uiState.test {
            val state = awaitItem()
            assertTrue(state is PhotoGalleryUiState.Loading)
        }
    }
    
    @Test
    fun `loadPhotos updates state to Loaded with photos`() = runTest(testDispatcher) {
        // Given: Repository with 5 photos
        val photos = (1..5).map { createTestPhoto(it.toLong()) }
        mockRepository = MockPhotoRepository(photos)
        mockPreferences = MockPreferencesRepository()
        
        // When: ViewModel is created (init calls loadPhotos)
        viewModel = PhotoGalleryViewModel(mockRepository, mockPreferences)
        testDispatcher.scheduler.advanceUntilIdle()
        
        // Then: State should be Loaded with 5 photos
        viewModel.uiState.test {
            val state = awaitItem()
            assertTrue(state is PhotoGalleryUiState.Loaded)
            assertEquals(5, state.photos.size)
            assertEquals(false, state.isLoadingMore)
        }
    }
    
    @Test
    fun `loadMore loads next page of photos`() = runTest(testDispatcher) {
        // Given: Repository with 25 photos (more than PAGE_SIZE of 20)
        val photos = (1..25).map { createTestPhoto(it.toLong()) }
        mockRepository = MockPhotoRepository(photos)
        mockPreferences = MockPreferencesRepository()
        
        // When: ViewModel is created (init loads first page)
        viewModel = PhotoGalleryViewModel(mockRepository, mockPreferences)
        testDispatcher.scheduler.advanceUntilIdle()
        
        // Then: Should have first 20 photos
        viewModel.uiState.test {
            var state = awaitItem() as PhotoGalleryUiState.Loaded
            assertEquals(20, state.photos.size)
            
            // When: Load more
            viewModel.loadMore()
            testDispatcher.scheduler.advanceUntilIdle()
            
            // Then: Should have isLoadingMore=true first, then all 25 photos
            state = awaitItem() as PhotoGalleryUiState.Loaded
            assertEquals(20, state.photos.size)
            assertEquals(true, state.isLoadingMore)
            
            state = awaitItem() as PhotoGalleryUiState.Loaded
            assertEquals(25, state.photos.size)
            assertEquals(false, state.isLoadingMore)
        }
    }
    
    @Test
    fun `changeSortOrder reloads photos with new sort`() = runTest(testDispatcher) {
        // Given: Repository with photos
        val photos = listOf(
            createTestPhoto(1L, "zebra.jpg", 1000000L),
            createTestPhoto(2L, "apple.jpg", 2000000L),
            createTestPhoto(3L, "banana.jpg", 3000000L)
        )
        mockRepository = MockPhotoRepository(photos)
        mockPreferences = MockPreferencesRepository()
        
        // When: ViewModel is created (init loads with default sort)
        viewModel = PhotoGalleryViewModel(mockRepository, mockPreferences)
        testDispatcher.scheduler.advanceUntilIdle()
        
        // Then: Photos should be loaded with DATE_DESC
        viewModel.uiState.test {
            val loadedState = awaitItem() as PhotoGalleryUiState.Loaded
            assertEquals(SortBy.DATE_DESC, mockRepository.lastSortBy)
            
            // When: Change sort to NAME_ASC
            viewModel.changeSortOrder(SortBy.NAME_ASC)
            testDispatcher.scheduler.advanceUntilIdle()
            
            // Then: Should see Loading state, then Loaded with new sort
            val loadingState = awaitItem()
            assertTrue(loadingState is PhotoGalleryUiState.Loading)
            
            val newLoadedState = awaitItem() as PhotoGalleryUiState.Loaded
            assertEquals(SortBy.NAME_ASC, mockRepository.lastSortBy)
        }
    }
    
    @Test
    fun `refresh reloads photos from beginning`() = runTest(testDispatcher) {
        // Given: Repository with photos
        val photos = (1..25).map { createTestPhoto(it.toLong()) }
        mockRepository = MockPhotoRepository(photos)
        mockPreferences = MockPreferencesRepository()
        
        // When: ViewModel is created and loads initial photos
        viewModel = PhotoGalleryViewModel(mockRepository, mockPreferences)
        testDispatcher.scheduler.advanceUntilIdle()
        
        // Load more photos
        viewModel.loadMore()
        testDispatcher.scheduler.advanceUntilIdle()
        
        // Then: Should have 25 photos
        viewModel.uiState.test {
            // Skip intermediate states and get current loaded state
            val loadedState = awaitItem() as PhotoGalleryUiState.Loaded
            assertEquals(25, loadedState.photos.size)
            
            // When: Refresh
            viewModel.refresh()
            testDispatcher.scheduler.advanceUntilIdle()
            
            // Then: Should see isRefreshing=true, then reset to first page (20 photos)
            val refreshingState = awaitItem() as PhotoGalleryUiState.Loaded
            assertEquals(true, refreshingState.isRefreshing)
            
            val refreshedState = awaitItem() as PhotoGalleryUiState.Loaded
            assertEquals(false, refreshedState.isRefreshing)
            assertEquals(20, refreshedState.photos.size)
            assertEquals(0, mockRepository.lastOffset) // Reset to beginning
        }
    }
    
    @Test
    fun `error during load updates state to Error`() = runTest(testDispatcher) {
        // Given: Repository that throws error
        mockRepository = MockPhotoRepository(emptyList(), shouldFail = true)
        mockPreferences = MockPreferencesRepository()
        viewModel = PhotoGalleryViewModel(mockRepository, mockPreferences)
        
        // When: Load photos
        viewModel.loadPhotos()
        testDispatcher.scheduler.advanceUntilIdle()
        
        // Then: State should be Error
        viewModel.uiState.test {
            val state = awaitItem()
            assertTrue(state is PhotoGalleryUiState.Error)
            assertTrue(state.message.contains("Failed to load"))
        }
    }
    
    @Test
    fun `loadMore does nothing when all photos loaded`() = runTest(testDispatcher) {
        // Given: Repository with exactly 20 photos (one page)
        val photos = (1..20).map { createTestPhoto(it.toLong()) }
        mockRepository = MockPhotoRepository(photos)
        mockPreferences = MockPreferencesRepository()
        
        // When: ViewModel is created (init loads photos)
        viewModel = PhotoGalleryViewModel(mockRepository, mockPreferences)
        testDispatcher.scheduler.advanceUntilIdle()
        
        // Then: Should have 20 photos
        viewModel.uiState.test {
            val state = awaitItem() as PhotoGalleryUiState.Loaded
            assertEquals(20, state.photos.size)
            
            // When: Try to load more (will make one call to discover no more photos)
            viewModel.loadMore()
            testDispatcher.scheduler.advanceUntilIdle()
            
            // Then: Should see isLoadingMore=true, then same photos (no new ones)
            val loadingMoreState = awaitItem() as PhotoGalleryUiState.Loaded
            assertEquals(20, loadingMoreState.photos.size)
            assertEquals(true, loadingMoreState.isLoadingMore)
            
            val finalState = awaitItem() as PhotoGalleryUiState.Loaded
            assertEquals(20, finalState.photos.size)
            assertEquals(false, finalState.isLoadingMore)
            
            // When: Try to load more again (should do nothing now)
            val callCountBefore = mockRepository.getPhotosCallCount
            viewModel.loadMore()
            testDispatcher.scheduler.advanceUntilIdle()
            
            // Then: Should not make another call (hasMorePhotos is now false)
            assertEquals(callCountBefore, mockRepository.getPhotosCallCount)
        }
    }
    
    @Test
    fun `default column count is THREE`() = runTest(testDispatcher) {
        // Given
        val photos = (1..5).map { createTestPhoto(it.toLong()) }
        mockRepository = MockPhotoRepository(photos)
        mockPreferences = MockPreferencesRepository()
        
        // When
        viewModel = PhotoGalleryViewModel(mockRepository, mockPreferences)
        testDispatcher.scheduler.advanceUntilIdle()
        
        // Then
        viewModel.uiState.test {
            val state = awaitItem() as PhotoGalleryUiState.Loaded
            assertEquals(GridColumns.THREE, state.columns)
        }
    }
    
    @Test
    fun `changeColumns updates state with new column count`() = runTest(testDispatcher) {
        // Given
        val photos = (1..5).map { createTestPhoto(it.toLong()) }
        mockRepository = MockPhotoRepository(photos)
        mockPreferences = MockPreferencesRepository()
        viewModel = PhotoGalleryViewModel(mockRepository, mockPreferences)
        testDispatcher.scheduler.advanceUntilIdle()
        
        // When
        viewModel.uiState.test {
            val initialState = awaitItem() as PhotoGalleryUiState.Loaded
            assertEquals(GridColumns.THREE, initialState.columns)
            
            // Change to FOUR columns
            viewModel.changeColumns(GridColumns.FOUR)
            testDispatcher.scheduler.advanceUntilIdle()
            
            // Then
            val updatedState = awaitItem() as PhotoGalleryUiState.Loaded
            assertEquals(GridColumns.FOUR, updatedState.columns)
            assertEquals(GridColumns.FOUR, mockPreferences.savedColumns)
        }
    }
    
    @Test
    fun `changeColumns saves preference`() = runTest(testDispatcher) {
        // Given
        val photos = (1..5).map { createTestPhoto(it.toLong()) }
        mockRepository = MockPhotoRepository(photos)
        mockPreferences = MockPreferencesRepository()
        viewModel = PhotoGalleryViewModel(mockRepository, mockPreferences)
        testDispatcher.scheduler.advanceUntilIdle()
        
        // When
        viewModel.changeColumns(GridColumns.FIVE)
        testDispatcher.scheduler.advanceUntilIdle()
        
        // Then
        assertEquals(GridColumns.FIVE, mockPreferences.savedColumns)
    }
    
    @Test
    fun `loads saved column preference on init`() = runTest(testDispatcher) {
        // Given: Preferences with FOUR columns saved
        val photos = (1..5).map { createTestPhoto(it.toLong()) }
        mockRepository = MockPhotoRepository(photos)
        mockPreferences = MockPreferencesRepository(initialColumns = GridColumns.FOUR)
        
        // When: Create ViewModel
        viewModel = PhotoGalleryViewModel(mockRepository, mockPreferences)
        testDispatcher.scheduler.advanceUntilIdle()
        
        // Then: State should have FOUR columns
        viewModel.uiState.test {
            val state = awaitItem() as PhotoGalleryUiState.Loaded
            assertEquals(GridColumns.FOUR, state.columns)
        }
    }
    
    @Test
    fun `refresh sets isRefreshing flag during refresh`() = runTest(testDispatcher) {
        // Given: ViewModel with loaded photos
        val photos = (1..25).map { createTestPhoto(it.toLong()) }
        mockRepository = MockPhotoRepository(photos)
        mockPreferences = MockPreferencesRepository()
        viewModel = PhotoGalleryViewModel(mockRepository, mockPreferences)
        testDispatcher.scheduler.advanceUntilIdle()
        
        // When: Refresh
        viewModel.uiState.test {
            val loadedState = awaitItem() as PhotoGalleryUiState.Loaded
            assertEquals(false, loadedState.isRefreshing)
            
            viewModel.refresh()
            testDispatcher.scheduler.advanceUntilIdle()
            
            // Then: Should see isRefreshing=true, then false
            val refreshingState = awaitItem() as PhotoGalleryUiState.Loaded
            assertEquals(true, refreshingState.isRefreshing)
            
            val refreshedState = awaitItem() as PhotoGalleryUiState.Loaded
            assertEquals(false, refreshedState.isRefreshing)
            assertEquals(20, refreshedState.photos.size) // Reset to first page
        }
    }
    
    @Test
    fun `toggleSortMenu changes showSortMenu state`() = runTest(testDispatcher) {
        // Given: ViewModel with loaded photos
        val photos = (1..5).map { createTestPhoto(it.toLong()) }
        mockRepository = MockPhotoRepository(photos)
        mockPreferences = MockPreferencesRepository()
        viewModel = PhotoGalleryViewModel(mockRepository, mockPreferences)
        testDispatcher.scheduler.advanceUntilIdle()
        
        // When: Toggle sort menu
        viewModel.uiState.test {
            val loadedState = awaitItem() as PhotoGalleryUiState.Loaded
            assertEquals(false, loadedState.showSortMenu)
            
            viewModel.toggleSortMenu()
            testDispatcher.scheduler.advanceUntilIdle()
            
            // Then: showSortMenu should be true
            val menuOpenState = awaitItem() as PhotoGalleryUiState.Loaded
            assertEquals(true, menuOpenState.showSortMenu)
            
            // When: Toggle again
            viewModel.toggleSortMenu()
            testDispatcher.scheduler.advanceUntilIdle()
            
            // Then: showSortMenu should be false
            val menuClosedState = awaitItem() as PhotoGalleryUiState.Loaded
            assertEquals(false, menuClosedState.showSortMenu)
        }
    }
    
    @Test
    fun `changeSortOrder closes sort menu`() = runTest(testDispatcher) {
        // Given: ViewModel with menu open
        val photos = (1..5).map { createTestPhoto(it.toLong()) }
        mockRepository = MockPhotoRepository(photos)
        mockPreferences = MockPreferencesRepository()
        viewModel = PhotoGalleryViewModel(mockRepository, mockPreferences)
        testDispatcher.scheduler.advanceUntilIdle()
        
        viewModel.toggleSortMenu()
        testDispatcher.scheduler.advanceUntilIdle()
        
        // When: Change sort order
        viewModel.uiState.test {
            // Skip to current state with menu open
            val menuOpenState = awaitItem() as PhotoGalleryUiState.Loaded
            assertEquals(true, menuOpenState.showSortMenu)
            
            viewModel.changeSortOrder(SortBy.NAME_ASC)
            testDispatcher.scheduler.advanceUntilIdle()
            
            // Then: Menu should close first
            val menuClosedState = awaitItem() as PhotoGalleryUiState.Loaded
            assertEquals(false, menuClosedState.showSortMenu)
            
            // Then: Should see Loading state
            val loadingState = awaitItem()
            assertTrue(loadingState is PhotoGalleryUiState.Loading)
            
            // Then: Should load with new sort
            val loadedState = awaitItem() as PhotoGalleryUiState.Loaded
            assertEquals(SortBy.NAME_ASC, mockRepository.lastSortBy)
        }
    }
    
    @Test
    fun `default view mode is GRID`() = runTest(testDispatcher) {
        // Given
        val photos = (1..5).map { createTestPhoto(it.toLong()) }
        mockRepository = MockPhotoRepository(photos)
        mockPreferences = MockPreferencesRepository()
        
        // When
        viewModel = PhotoGalleryViewModel(mockRepository, mockPreferences)
        testDispatcher.scheduler.advanceUntilIdle()
        
        // Then
        viewModel.uiState.test {
            val state = awaitItem() as PhotoGalleryUiState.Loaded
            assertEquals(com.photogallery.domain.model.ViewMode.GRID, state.viewMode)
        }
    }
    
    @Test
    fun `changeViewMode updates state with new view mode`() = runTest(testDispatcher) {
        // Given
        val photos = (1..5).map { createTestPhoto(it.toLong()) }
        mockRepository = MockPhotoRepository(photos)
        mockPreferences = MockPreferencesRepository()
        viewModel = PhotoGalleryViewModel(mockRepository, mockPreferences)
        testDispatcher.scheduler.advanceUntilIdle()
        
        // When
        viewModel.uiState.test {
            val initialState = awaitItem() as PhotoGalleryUiState.Loaded
            assertEquals(com.photogallery.domain.model.ViewMode.GRID, initialState.viewMode)
            
            // Change to LIST view mode
            viewModel.changeViewMode(com.photogallery.domain.model.ViewMode.LIST)
            testDispatcher.scheduler.advanceUntilIdle()
            
            // Then
            val updatedState = awaitItem() as PhotoGalleryUiState.Loaded
            assertEquals(com.photogallery.domain.model.ViewMode.LIST, updatedState.viewMode)
            assertEquals(com.photogallery.domain.model.ViewMode.LIST, mockPreferences.savedViewMode)
        }
    }
    
    @Test
    fun `changeViewMode saves preference`() = runTest(testDispatcher) {
        // Given
        val photos = (1..5).map { createTestPhoto(it.toLong()) }
        mockRepository = MockPhotoRepository(photos)
        mockPreferences = MockPreferencesRepository()
        viewModel = PhotoGalleryViewModel(mockRepository, mockPreferences)
        testDispatcher.scheduler.advanceUntilIdle()
        
        // When
        viewModel.changeViewMode(com.photogallery.domain.model.ViewMode.LIST)
        testDispatcher.scheduler.advanceUntilIdle()
        
        // Then
        assertEquals(com.photogallery.domain.model.ViewMode.LIST, mockPreferences.savedViewMode)
    }
    
    @Test
    fun `loads saved view mode preference on init`() = runTest(testDispatcher) {
        // Given: Preferences with LIST view mode saved
        val photos = (1..5).map { createTestPhoto(it.toLong()) }
        mockRepository = MockPhotoRepository(photos)
        mockPreferences = MockPreferencesRepository(initialViewMode = com.photogallery.domain.model.ViewMode.LIST)
        
        // When: Create ViewModel
        viewModel = PhotoGalleryViewModel(mockRepository, mockPreferences)
        testDispatcher.scheduler.advanceUntilIdle()
        
        // Then: State should have LIST view mode
        viewModel.uiState.test {
            val state = awaitItem() as PhotoGalleryUiState.Loaded
            assertEquals(com.photogallery.domain.model.ViewMode.LIST, state.viewMode)
        }
    }
    
    private fun createTestPhoto(
        id: Long,
        fileName: String = "photo$id.jpg",
        dateTaken: Long = System.currentTimeMillis()
    ): Photo {
        return Photo(
            id = id,
            path = "/test/$fileName",
            fileName = fileName,
            dateTaken = dateTaken,
            dateModified = System.currentTimeMillis(),
            fileSize = 1000L,
            width = 1920,
            height = 1080,
            mimeType = "image/jpeg",
            isFavorite = false
        )
    }
}

/**
 * Mock PhotoRepository for testing.
 */
private class MockPhotoRepository(
    private val photos: List<Photo>,
    private val shouldFail: Boolean = false
) : PhotoRepository {
    
    var lastLimit: Int = 0
    var lastOffset: Int = 0
    var lastSortBy: SortBy = SortBy.DATE_DESC
    var getPhotosCallCount: Int = 0
    
    override suspend fun getPhotos(limit: Int, offset: Int, sortBy: SortBy): List<Photo> {
        getPhotosCallCount++
        lastLimit = limit
        lastOffset = offset
        lastSortBy = sortBy
        
        if (shouldFail) {
            throw Exception("Failed to load photos")
        }
        
        // Simulate pagination
        return photos.drop(offset).take(limit)
    }
    
    override suspend fun getAllPhotos(): List<Photo> = photos
    override suspend fun getPhotoById(id: Long): Photo? = photos.find { it.id == id }
    override suspend fun insertPhoto(photo: Photo): Long = photo.id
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
}

/**
 * Mock PreferencesRepository for testing.
 */
private class MockPreferencesRepository(
    initialColumns: GridColumns = GridColumns.THREE,
    initialViewMode: com.photogallery.domain.model.ViewMode = com.photogallery.domain.model.ViewMode.DEFAULT
) : PreferencesRepository {
    
    var savedColumns: GridColumns = initialColumns
        private set
    
    var savedViewMode: com.photogallery.domain.model.ViewMode = initialViewMode
        private set
    
    private val columnsFlow = MutableStateFlow(initialColumns)
    private val viewModeFlow = MutableStateFlow(initialViewMode)
    
    override suspend fun getGridColumns(): GridColumns {
        return savedColumns
    }
    
    override suspend fun setGridColumns(columns: GridColumns) {
        savedColumns = columns
        columnsFlow.value = columns
    }
    
    override fun observeGridColumns(): Flow<GridColumns> {
        return columnsFlow
    }
    
    override suspend fun getViewMode(): com.photogallery.domain.model.ViewMode {
        return savedViewMode
    }
    
    override suspend fun setViewMode(mode: com.photogallery.domain.model.ViewMode) {
        savedViewMode = mode
        viewModeFlow.value = mode
    }
    
    override fun observeViewMode(): Flow<com.photogallery.domain.model.ViewMode> {
        return viewModeFlow
    }
}
