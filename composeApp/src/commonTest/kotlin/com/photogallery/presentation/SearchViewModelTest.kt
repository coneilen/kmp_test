package com.photogallery.presentation.search

import app.cash.turbine.test
import com.photogallery.domain.model.Photo
import com.photogallery.domain.model.Tag
import com.photogallery.domain.repository.PhotoRepository
import com.photogallery.domain.repository.TagRepository
import com.photogallery.domain.repository.SortBy
import com.photogallery.domain.service.GeolocationWorker
import com.photogallery.domain.service.WorkerProgress
import com.photogallery.presentation.search.SearchViewModel
import com.photogallery.presentation.search.SearchUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.coroutines.test.resetMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class SearchViewModelTest {
    
    private lateinit var photoRepository: MockPhotoRepository
    private lateinit var tagRepository: MockTagRepository
    private lateinit var geolocationWorker: MockGeolocationWorker
    private lateinit var viewModel: SearchViewModel
    private val testDispatcher = StandardTestDispatcher()
    
    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        photoRepository = MockPhotoRepository()
        tagRepository = MockTagRepository()
        geolocationWorker = MockGeolocationWorker()
        viewModel = SearchViewModel(photoRepository, tagRepository, geolocationWorker)
    }

    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }
    
    // Test 1: Initial state should be Idle
    @Test
    fun searchViewModel_initialState_isIdle() = runTest {
        viewModel.uiState.test {
            val state = awaitItem()
            assertTrue(state is SearchUiState.Idle)
        }
    }
    
    // Test 2: Search query with debouncing (should wait 300ms)
    @Test
    fun searchViewModel_searchQuery_debounces300ms() = runTest {
        photoRepository.setSearchResults(listOf(createTestPhoto(1)))
        
        viewModel.uiState.test {
            // Skip initial Idle state
            awaitItem()
            
            // Type query
            viewModel.onSearchQueryChange("sunset")
            
            // Should not search immediately
            advanceTimeBy(100)
            expectNoEvents()
            
            // Should search after 300ms
            advanceTimeBy(200)
            testDispatcher.scheduler.advanceUntilIdle()
            
            // Should get Searching state
            val searchingState = awaitItem()
            assertTrue(searchingState is SearchUiState.Searching)
            
            // Should get Results state
            val resultsState = awaitItem()
            assertTrue(resultsState is SearchUiState.Results)
            assertEquals(1, (resultsState as SearchUiState.Results).photos.size)
        }
    }
    
    // Test 3: Empty query should return to Idle state
    @Test
    fun searchViewModel_emptyQuery_returnsToIdle() = runTest {
        viewModel.uiState.test {
            // Skip initial Idle state
            awaitItem()
            
            // Set non-empty query first
            viewModel.onSearchQueryChange("sunset")
            advanceTimeBy(300)
            testDispatcher.scheduler.advanceUntilIdle()
            skipItems(2) // Skip Searching and Results
            
            // Clear query
            viewModel.onSearchQueryChange("")
            
            val state = awaitItem()
            assertTrue(state is SearchUiState.Idle)
        }
    }
    
    // Test 4: Search with no results
    @Test
    fun searchViewModel_searchWithNoResults_showsEmptyResults() = runTest {
        photoRepository.setSearchResults(emptyList())
        
        viewModel.uiState.test {
            awaitItem() // Skip Idle
            
            viewModel.onSearchQueryChange("nonexistent")
            advanceTimeBy(300)
            testDispatcher.scheduler.advanceUntilIdle()
            
            skipItems(1) // Skip Searching
            
            val resultsState = awaitItem()
            assertTrue(resultsState is SearchUiState.Results)
            assertTrue((resultsState as SearchUiState.Results).photos.isEmpty())
        }
    }
    
    // Test 5: Search with date filter
    @Test
    fun searchViewModel_applyDateFilter_filtersResults() = runTest {
        val startDate = 1000000L
        val endDate = 2000000L
        photoRepository.setFilterByDateResults(listOf(createTestPhoto(1)))
        
        viewModel.uiState.test {
            awaitItem() // Skip Idle
            
            viewModel.onSearchQueryChange("photo")
            viewModel.applyDateFilter(startDate, endDate)
            advanceTimeBy(300)
            testDispatcher.scheduler.advanceUntilIdle()
            
            skipItems(1) // Skip Searching
            
            val resultsState = awaitItem()
            assertTrue(resultsState is SearchUiState.Results)
            assertEquals(startDate, (resultsState as SearchUiState.Results).filters.dateRange?.first)
            assertEquals(endDate, resultsState.filters.dateRange?.second)
        }
    }
    
    // Test 6: Search with camera filter
    @Test
    fun searchViewModel_applyCameraFilter_filtersResults() = runTest {
        val cameraModel = "Canon EOS"
        photoRepository.setFilterByCameraResults(listOf(createTestPhoto(1)))
        
        viewModel.uiState.test {
            awaitItem() // Skip Idle
            
            viewModel.onSearchQueryChange("photo")
            viewModel.applyCameraFilter(listOf(cameraModel))
            advanceTimeBy(300)
            testDispatcher.scheduler.advanceUntilIdle()
            
            skipItems(1) // Skip Searching
            
            val resultsState = awaitItem()
            assertTrue(resultsState is SearchUiState.Results)
            assertEquals(listOf(cameraModel), (resultsState as SearchUiState.Results).filters.cameraModels)
        }
    }
    
    // Test 7: Search with tag filter
    @Test
    fun searchViewModel_applyTagFilter_filtersResults() = runTest {
        val tagIds = listOf(1L, 2L)
        photoRepository.setFilterByTagsResults(listOf(createTestPhoto(1)))
        
        viewModel.uiState.test {
            awaitItem() // Skip Idle
            
            viewModel.onSearchQueryChange("photo")
            viewModel.applyTagFilter(tagIds)
            advanceTimeBy(300)
            testDispatcher.scheduler.advanceUntilIdle()
            
            skipItems(1) // Skip Searching
            
            val resultsState = awaitItem()
            assertTrue(resultsState is SearchUiState.Results)
            assertEquals(tagIds, (resultsState as SearchUiState.Results).filters.tags)
        }
    }
    
    // Test 8: Clear all filters
    @Test
    fun searchViewModel_clearFilters_resetsToNoFilters() = runTest {
        photoRepository.setSearchResults(listOf(createTestPhoto(1)))
        
        viewModel.uiState.test {
            awaitItem() // Skip Idle
            
            // Apply filters
            viewModel.onSearchQueryChange("photo")
            viewModel.applyDateFilter(1000L, 2000L)
            viewModel.applyCameraFilter(listOf("Canon"))
            viewModel.applyTagFilter(listOf(1L))
            advanceTimeBy(300)
            testDispatcher.scheduler.advanceUntilIdle()
            
            skipItems(1) // Skip Searching
            awaitItem() // Results with filters
            
            // Clear filters
            viewModel.clearFilters()
            advanceTimeBy(300)
            testDispatcher.scheduler.advanceUntilIdle()
            
            skipItems(1) // Skip Searching
            
            val resultsState = awaitItem()
            assertTrue(resultsState is SearchUiState.Results)
            val filters = (resultsState as SearchUiState.Results).filters
            assertEquals(null, filters.dateRange)
            assertTrue(filters.cameraModels.isEmpty())
            assertTrue(filters.tags.isEmpty())
        }
    }
    
    // Test 9: Load more results (pagination)
    @Test
    fun searchViewModel_loadMore_loadsPaginatedResults() = runTest {
        // Set up 50 initial results (full page) + 10 more for second page
        photoRepository.setSearchResults(
            List(50) { createTestPhoto(it.toLong()) }
        )
        
        viewModel.uiState.test {
            awaitItem() // Skip Idle
            
            viewModel.onSearchQueryChange("photo")
            advanceTimeBy(300)
            testDispatcher.scheduler.advanceUntilIdle()
            
            skipItems(1) // Skip Searching
            
            val firstResults = awaitItem()
            assertTrue(firstResults is SearchUiState.Results)
            assertEquals(50, (firstResults as SearchUiState.Results).photos.size)
            assertTrue(firstResults.hasMore) // Full page means might be more
            
            // Load more - add 10 more results to simulate more data
            photoRepository.addSearchResults(List(10) { createTestPhoto((50 + it).toLong()) })
            viewModel.loadMore()
            testDispatcher.scheduler.advanceUntilIdle()
            
            val moreResults = awaitItem()
            assertTrue(moreResults is SearchUiState.Results)
            assertEquals(60, (moreResults as SearchUiState.Results).photos.size)
            assertFalse((moreResults as SearchUiState.Results).hasMore) // Partial page means no more
        }
    }
    
    // Test 10: Toggle filter sheet visibility
    @Test
    fun searchViewModel_toggleFilterSheet_changesVisibility() = runTest {
        assertFalse(viewModel.showFilterSheet.value)
        
        viewModel.toggleFilterSheet()
        assertTrue(viewModel.showFilterSheet.value)
        
        viewModel.toggleFilterSheet()
        assertFalse(viewModel.showFilterSheet.value)
    }
    
    // Test 11: Get available camera models
    @Test
    fun searchViewModel_getAvailableCameraModels_returnsModels() = runTest {
        val cameras = listOf("Canon EOS", "Nikon D750", "Sony A7")
        photoRepository.setCameraModels(cameras)
        
        val result = viewModel.getAvailableCameraModels()
        assertEquals(cameras, result)
    }
    
    // Test 12: Get available tags
    @Test
    fun searchViewModel_getAvailableTags_returnsTags() = runTest {
        val tags = listOf(
            Tag(1, "Vacation", "#FF0000", 0),
            Tag(2, "Family", "#00FF00", 0)
        )
        tagRepository.setTags(tags)
        
        val result = viewModel.getAvailableTags()
        assertEquals(tags, result)
    }
    
    // Test 13: Error handling during search
    @Test
    fun searchViewModel_searchError_showsErrorState() = runTest {
        photoRepository.setShouldThrowError(true)
        
        viewModel.uiState.test {
            awaitItem() // Skip Idle
            
            viewModel.onSearchQueryChange("photo")
            advanceTimeBy(300)
            testDispatcher.scheduler.advanceUntilIdle()
            
            skipItems(1) // Skip Searching
            
            val errorState = awaitItem()
            assertTrue(errorState is SearchUiState.Error)
        }
    }
    
    // Test 14: Rapid typing should cancel previous searches (debounce behavior)
    @Test
    fun searchViewModel_rapidTyping_cancelsEarlierSearches() = runTest {
        photoRepository.setSearchResults(listOf(createTestPhoto(1)))
        
        viewModel.uiState.test {
            awaitItem() // Skip Idle
            
            // Type multiple queries rapidly
            viewModel.onSearchQueryChange("s")
            advanceTimeBy(100)
            viewModel.onSearchQueryChange("su")
            advanceTimeBy(100)
            viewModel.onSearchQueryChange("sun")
            advanceTimeBy(100)
            viewModel.onSearchQueryChange("sunset")
            
            // Wait for debounce
            advanceTimeBy(300)
            testDispatcher.scheduler.advanceUntilIdle()
            
            // Should only search for "sunset" (last query)
            skipItems(1) // Skip Searching
            
            val resultsState = awaitItem()
            assertTrue(resultsState is SearchUiState.Results)
            assertEquals("sunset", (resultsState as SearchUiState.Results).query)
        }
    }
    
    // Helper functions
    private fun createTestPhoto(id: Long): Photo {
        return Photo(
            id = id,
            path = "/path/photo$id.jpg",
            fileName = "photo$id.jpg",
            dateTaken = System.currentTimeMillis(),
            dateModified = System.currentTimeMillis(),
            fileSize = 1024L,
            width = 1920,
            height = 1080,
            mimeType = "image/jpeg"
        )
    }
    
    // Mock repositories
    class MockPhotoRepository : PhotoRepository {
        private var searchResults = emptyList<Photo>()
        private var filterByDateResults = emptyList<Photo>()
        private var filterByCameraResults = emptyList<Photo>()
        private var filterByTagsResults = emptyList<Photo>()
        private var cameraModels = emptyList<String>()
        private var shouldThrowError = false
        
        fun setSearchResults(results: List<Photo>) {
            searchResults = results.toList()
        }
        
        fun addSearchResults(results: List<Photo>) {
            searchResults = searchResults + results
        }
        
        fun setFilterByDateResults(results: List<Photo>) {
            filterByDateResults = results
        }
        
        fun setFilterByCameraResults(results: List<Photo>) {
            filterByCameraResults = results
        }
        
        fun setFilterByTagsResults(results: List<Photo>) {
            filterByTagsResults = results
        }
        
        fun setCameraModels(models: List<String>) {
            cameraModels = models
        }
        
        fun setShouldThrowError(shouldThrow: Boolean) {
            shouldThrowError = shouldThrow
        }
        
        override suspend fun getPhotoById(id: Long): Photo? = null
        override suspend fun insertPhoto(photo: Photo): Long = 0
        override suspend fun updatePhoto(photo: Photo) {}
        override suspend fun deletePhoto(id: Long) {}
        override suspend fun getAllPhotos(): List<Photo> = emptyList()
        override fun observePhotos(): Flow<List<Photo>> = flowOf(emptyList())
        
        override suspend fun getPhotos(limit: Int, offset: Int, sortBy: SortBy): List<Photo> {
            return emptyList()
        }
        
        override suspend fun searchPhotos(query: String, limit: Int, offset: Int): List<Photo> {
            if (shouldThrowError) throw Exception("Search error")
            return searchResults.drop(offset).take(limit)
        }
        
        override suspend fun filterByDate(
            startDate: Long?,
            endDate: Long?,
            limit: Int,
            offset: Int
        ): List<Photo> {
            if (shouldThrowError) throw Exception("Filter error")
            return filterByDateResults.drop(offset).take(limit)
        }
        
        override suspend fun filterByCamera(
            cameraModel: String,
            limit: Int,
            offset: Int
        ): List<Photo> {
            if (shouldThrowError) throw Exception("Filter error")
            return filterByCameraResults.drop(offset).take(limit)
        }
        
        override suspend fun filterByTags(
            tagIds: List<Long>,
            limit: Int,
            offset: Int
        ): List<Photo> {
            if (shouldThrowError) throw Exception("Filter error")
            return filterByTagsResults.drop(offset).take(limit)
        }
        
        override suspend fun getCameraModels(): List<String> {
            return cameraModels
        }
        
        override suspend fun getFavoritePhotos(): List<Photo> {
            return emptyList()
        }
        
        override suspend fun toggleFavorite(photoId: Long) {
            // Not needed for search tests
        }

        override suspend fun insertPhotoMetadata(metadata: com.photogallery.domain.model.PhotoMetadata) {
            // No-op
        }

        override suspend fun getPhotoMetadata(photoId: Long): com.photogallery.domain.model.PhotoMetadata? = null
    override suspend fun recreateFtsTable() {}
    override suspend fun rebuildFtsIndex() {}
    override suspend fun getPhotosNeedingGeolocation(limit: Int): List<Photo> = emptyList()
    override suspend fun getPhotosNeedingAITags(limit: Int): List<Photo> = emptyList()
    override suspend fun markPhotoAsAITagged(photoId: Long): Result<Unit> = Result.success(Unit)
    override suspend fun countPhotosNeedingAITags(): Long = 0L
    }
    
    class MockTagRepository : TagRepository {
        private var tags = emptyList<Tag>()

        fun setTags(newTags: List<Tag>) {
            tags = newTags
        }
        override suspend fun getAllTags(): List<Tag> = tags
        override suspend fun getTagById(id: Long): Tag? = null
        override suspend fun createTag(name: String, color: String): Result<Tag> = Result.failure(NotImplementedError())
        override suspend fun updateTag(tag: Tag): Result<Unit> = Result.failure(NotImplementedError())
        override suspend fun deleteTag(id: Long): Result<Unit> = Result.success(Unit)
        override suspend fun addTagToPhoto(photoId: Long, tagId: Long): Result<Unit> = Result.failure(NotImplementedError())
        override suspend fun removeTagFromPhoto(photoId: Long, tagId: Long): Result<Unit> = Result.failure(NotImplementedError())
        override suspend fun getTagsForPhoto(photoId: Long): List<Tag> = emptyList()
        override suspend fun getPhotosForTag(tagId: Long, limit: Int, offset: Int): List<Photo> = emptyList()
    }
    
    class MockGeolocationWorker : GeolocationWorker(
        photoRepository = object : PhotoRepository {
            override suspend fun getPhotoById(id: Long): Photo? = null
            override suspend fun insertPhoto(photo: Photo): Long = 0
            override suspend fun updatePhoto(photo: Photo) {}
            override suspend fun deletePhoto(id: Long) {}
            override suspend fun getAllPhotos(): List<Photo> = emptyList()
            override fun observePhotos(): Flow<List<Photo>> = flowOf(emptyList())
            override suspend fun getPhotos(limit: Int, offset: Int, sortBy: SortBy): List<Photo> = emptyList()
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
        },
        exifExtractor = object : com.photogallery.platform.IExifExtractor {
            override suspend fun extractMetadata(path: String): com.photogallery.platform.ExifMetadata = 
                com.photogallery.platform.ExifMetadata()
            override suspend fun extractLocationName(latitude: Double, longitude: Double): String? = null
        }
    )
}
