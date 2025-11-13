package com.photogallery.presentation.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.photogallery.domain.model.Photo
import com.photogallery.domain.model.Tag
import com.photogallery.domain.repository.PhotoRepository
import com.photogallery.domain.repository.TagRepository
import com.photogallery.domain.service.GeolocationWorker
import com.photogallery.domain.service.WorkerProgress
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * ViewModel for Search screen with debounced search and filtering
 */
class SearchViewModel(
    private val photoRepository: PhotoRepository,
    private val tagRepository: TagRepository,
    private val geolocationWorker: GeolocationWorker
) : ViewModel() {
    
    companion object {
        private const val DEBOUNCE_DELAY_MS = 300L
        private const val PAGE_SIZE = 50
    }
    
    private val _uiState = MutableStateFlow<SearchUiState>(SearchUiState.Idle)
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()
    
    private val _showFilterSheet = MutableStateFlow(false)
    val showFilterSheet: StateFlow<Boolean> = _showFilterSheet.asStateFlow()
    
    // Expose geolocation worker progress
    val workerProgress: StateFlow<WorkerProgress> = geolocationWorker.progress
    
    private var searchJob: Job? = null
    private var currentQuery: String = ""
    private var currentFilters = SearchFilters()
    private var currentPhotos: List<Photo> = emptyList()
    private var currentOffset = 0
    
    /**
     * Handle search query changes with debouncing
     */
    fun onSearchQueryChange(query: String) {
        currentQuery = query.trim()
        
        // Cancel previous search job
        searchJob?.cancel()
        
        // Return to Idle if query is empty
        if (currentQuery.isEmpty()) {
            _uiState.value = SearchUiState.Idle
            currentPhotos = emptyList()
            currentOffset = 0
            return
        }
        
        // Start new debounced search
        searchJob = viewModelScope.launch {
            delay(DEBOUNCE_DELAY_MS)
            performSearch()
        }
    }
    
    /**
     * Apply date range filter
     */
    fun applyDateFilter(startDate: Long?, endDate: Long?) {
        currentFilters = currentFilters.copy(
            dateRange = if (startDate != null || endDate != null) {
                Pair(startDate, endDate)
            } else null
        )
        
        if (currentQuery.isNotEmpty()) {
            searchJob?.cancel()
            searchJob = viewModelScope.launch {
                performSearch()
            }
        }
    }
    
    /**
     * Apply camera model filter
     */
    fun applyCameraFilter(cameraModels: List<String>) {
        currentFilters = currentFilters.copy(cameraModels = cameraModels)
        
        if (currentQuery.isNotEmpty()) {
            searchJob?.cancel()
            searchJob = viewModelScope.launch {
                performSearch()
            }
        }
    }
    
    /**
     * Apply tag filter
     */
    fun applyTagFilter(tagIds: List<Long>) {
        currentFilters = currentFilters.copy(tags = tagIds)
        
        if (currentQuery.isNotEmpty()) {
            searchJob?.cancel()
            searchJob = viewModelScope.launch {
                performSearch()
            }
        }
    }
    
    /**
     * Clear all filters
     */
    fun clearFilters() {
        currentFilters = SearchFilters()
        
        if (currentQuery.isNotEmpty()) {
            searchJob?.cancel()
            searchJob = viewModelScope.launch {
                performSearch()
            }
        }
    }
    
    /**
     * Load more results (pagination)
     */
    fun loadMore() {
        val currentState = _uiState.value
        if (currentState is SearchUiState.Results && currentState.hasMore) {
            viewModelScope.launch {
                try {
                    currentOffset += PAGE_SIZE
                    val morePhotos = fetchPhotos(currentOffset)
                    currentPhotos = currentPhotos + morePhotos
                    
                    _uiState.value = SearchUiState.Results(
                        photos = currentPhotos,
                        query = currentQuery,
                        filters = currentFilters,
                        hasMore = morePhotos.size >= PAGE_SIZE
                    )
                } catch (e: Exception) {
                    // Keep current state on error
                }
            }
        }
    }
    
    /**
     * Toggle filter bottom sheet visibility
     */
    fun toggleFilterSheet() {
        _showFilterSheet.value = !_showFilterSheet.value
    }
    
    /**
     * Get available camera models for filter UI
     */
    suspend fun getAvailableCameraModels(): List<String> {
        return try {
            photoRepository.getCameraModels()
        } catch (e: Exception) {
            emptyList()
        }
    }
    
    /**
     * Get available tags for filter UI
     */
    suspend fun getAvailableTags(): List<Tag> {
        return try {
            tagRepository.getAllTags()
        } catch (e: Exception) {
            emptyList()
        }
    }
    
    /**
     * Perform search with current query and filters
     */
    private suspend fun performSearch() {
        try {
            _uiState.value = SearchUiState.Searching
            
            currentOffset = 0
            currentPhotos = fetchPhotos(0)
            
            _uiState.value = SearchUiState.Results(
                photos = currentPhotos,
                query = currentQuery,
                filters = currentFilters,
                hasMore = currentPhotos.size >= PAGE_SIZE
            )
        } catch (e: Exception) {
            _uiState.value = SearchUiState.Error(
                message = e.message ?: "Search failed"
            )
        }
    }
    
    /**
     * Fetch photos based on current query, filters, and pagination
     */
    private suspend fun fetchPhotos(offset: Int): List<Photo> {
        // Determine which search method to use based on filters
        return when {
            // If we have date filter, use filterByDate
            currentFilters.dateRange != null -> {
                val (start, end) = currentFilters.dateRange!!
                photoRepository.filterByDate(start, end, PAGE_SIZE, offset)
            }
            // If we have camera filter (single camera for now)
            currentFilters.cameraModels.isNotEmpty() -> {
                photoRepository.filterByCamera(
                    currentFilters.cameraModels.first(),
                    PAGE_SIZE,
                    offset
                )
            }
            // If we have tag filter
            currentFilters.tags.isNotEmpty() -> {
                photoRepository.filterByTags(currentFilters.tags, PAGE_SIZE, offset)
            }
            // Default: use full-text search
            else -> {
                photoRepository.searchPhotos(currentQuery, PAGE_SIZE, offset)
            }
        }
    }
}
