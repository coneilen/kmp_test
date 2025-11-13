package com.photogallery.ui.screens.gallery

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.photogallery.domain.model.GridColumns
import com.photogallery.domain.model.ViewMode
import com.photogallery.domain.repository.PhotoRepository
import com.photogallery.domain.repository.PreferencesRepository
import com.photogallery.domain.repository.SortBy
import com.photogallery.domain.service.PhotoIndexer
import com.photogallery.domain.service.GeolocationWorker
import com.photogallery.domain.service.AITaggingWorker
import com.photogallery.platform.PhotoLibraryObserver
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

/**
 * ViewModel for the Photo Gallery screen.
 * Manages photo loading, pagination, sorting, view mode, and grid configuration.
 * Automatically detects and refreshes when new photos are added to the device.
 */
class PhotoGalleryViewModel(
    private val photoRepository: PhotoRepository,
    private val preferencesRepository: PreferencesRepository,
    private val photoIndexer: PhotoIndexer,
    private val photoLibraryObserver: PhotoLibraryObserver,
    private val geolocationWorker: GeolocationWorker,
    private val aiTaggingWorker: AITaggingWorker,
    private val workerManager: com.photogallery.domain.service.WorkerManager
) : ViewModel() {
    
    private val _uiState = MutableStateFlow<PhotoGalleryUiState>(PhotoGalleryUiState.Loading)
    val uiState: StateFlow<PhotoGalleryUiState> = _uiState.asStateFlow()
    
    // Expose AI tagging worker progress for UI
    val aiTaggingProgress = aiTaggingWorker.progress
    
    // Expose geolocation worker progress for UI
    val geolocationProgress = geolocationWorker.progress
    
    private var currentPage = 0
    private var currentSortBy = SortBy.DATE_DESC
    private var currentColumns = GridColumns.THREE
    private var currentViewMode = ViewMode.DEFAULT
    private var hasMorePhotos = true
    private val loadedPhotos = mutableListOf<com.photogallery.domain.model.Photo>()
    private var isIndexed = false
    
    // Debouncing for photo library changes
    private var debounceJob: Job? = null
    
    companion object {
        private const val PAGE_SIZE = 20
        private const val DEBOUNCE_DELAY_MS = 2000L // Wait 2 seconds after last change
    }
    
    init {
        viewModelScope.launch {
            // Initialize worker manager FIRST (sets up preference observation)
            workerManager.initialize()
            
            // Load saved preferences
            currentColumns = preferencesRepository.getGridColumns()
            currentViewMode = preferencesRepository.getViewMode()
            
            // Check if we have any photos already indexed
            val photoCount = try {
                photoRepository.getAllPhotos().size
            } catch (e: Exception) {
                0
            }
            
            if (photoCount > 0) {
                // Already indexed, load photos directly
                isIndexed = true
                loadPhotos()
                
                // Notify worker manager that photos are already indexed
                workerManager.onPhotosIndexed()
            } else {
                // Need to index first (will request permissions)
                indexPhotosIfNeeded()
            }
            
            // Start observing photo library changes
            observePhotoLibraryChanges()
        }
    }
    
    /**
     * Observe photo library changes and trigger automatic refresh with debouncing.
     */
    private fun observePhotoLibraryChanges() {
        viewModelScope.launch {
            photoLibraryObserver.changes.collect { hasChanges ->
                if (hasChanges && isIndexed) {
                    // Cancel previous debounce job if it exists
                    debounceJob?.cancel()
                    
                    // Start new debounce job
                    debounceJob = viewModelScope.launch {
                        delay(DEBOUNCE_DELAY_MS)
                        // Re-index and refresh after debounce period
                        reindexAndRefresh()
                    }
                }
            }
        }
    }
    
    /**
     * Re-index photos from device and refresh the view.
     * Used for automatic refresh when photo library changes are detected.
     */
    private suspend fun reindexAndRefresh() {
        try {
            // Re-index photos from device
            val result = photoIndexer.indexPhotos()
            
            if (result.isSuccess) {
                // Reload photos after successful indexing
                val currentState = _uiState.value
                if (currentState is PhotoGalleryUiState.Loaded) {
                    // Keep the UI responsive, just reload data
                    currentPage = 0
                    loadedPhotos.clear()
                    hasMorePhotos = true
                    
                    val photos = photoRepository.getPhotos(
                        limit = PAGE_SIZE,
                        offset = 0,
                        sortBy = currentSortBy
                    )
                    
                    loadedPhotos.addAll(photos)
                    hasMorePhotos = photos.size == PAGE_SIZE
                    
                    _uiState.value = currentState.copy(
                        photos = loadedPhotos.toList()
                    )
                    
                    // Notify worker manager of new photos
                    workerManager.onNewPhotosDetected()
                }
            }
        } catch (e: Exception) {
            // Silently fail for automatic refresh - don't disrupt user experience
            // Could add logging here if needed
        }
    }
    
    override fun onCleared() {
        super.onCleared()
        // Stop observing when ViewModel is cleared
        photoLibraryObserver.stopObserving()
        // Stop geolocation worker
        geolocationWorker.stop()
        // Stop AI tagging worker
        aiTaggingWorker.stop()
    }
    
    /**
     * Index photos from device (includes permission request).
     */
    fun indexPhotosIfNeeded() {
        if (isIndexed) {
            loadPhotos()
            return
        }
        
        viewModelScope.launch {
            try {
                _uiState.value = PhotoGalleryUiState.Loading
                
                // Track if we've started the worker yet
                var workerStarted = false
                
                // Start observing photos immediately so UI updates as photos are discovered
                val observeJob = viewModelScope.launch {
                    photoRepository.observePhotos().collect { photos ->
                        if (photos.isNotEmpty()) {
                            // Update UI with photos as they're added to the database
                            _uiState.value = PhotoGalleryUiState.Loaded(
                                photos = photos.sortedByDescending { it.dateTaken },
                                isLoadingMore = false,
                                columns = currentColumns,
                                viewMode = currentViewMode,
                                currentSort = currentSortBy
                            )
                            
                            // Start worker as soon as we have some photos (don't wait for all photos)
                            if (!workerStarted && photos.size >= 5) {
                                workerStarted = true
                                isIndexed = true
                                workerManager.onPhotosIndexed()
                            }
                        }
                    }
                }
                
                // Start indexing in the background
                val result = photoIndexer.indexPhotos()
                
                // Cancel observation once indexing is complete
                observeJob.cancel()
                
                if (result.isSuccess) {
                    isIndexed = true
                    // Load photos with proper pagination after indexing completes
                    loadPhotos()
                    
                    // Notify worker manager if we haven't already
                    if (!workerStarted) {
                        workerManager.onPhotosIndexed()
                    }
                } else {
                    _uiState.value = PhotoGalleryUiState.Error(
                        message = result.exceptionOrNull()?.message ?: "Failed to index photos"
                    )
                }
            } catch (e: Exception) {
                _uiState.value = PhotoGalleryUiState.Error(
                    message = e.message ?: "Failed to index photos"
                )
            }
        }
    }
    
    /**
     * Load photos from repository.
     * This will reset the page and load from the beginning.
     */
    fun loadPhotos() {
        viewModelScope.launch {
            try {
                _uiState.value = PhotoGalleryUiState.Loading
                currentPage = 0
                loadedPhotos.clear()
                hasMorePhotos = true
                
                val photos = photoRepository.getPhotos(
                    limit = PAGE_SIZE,
                    offset = 0,
                    sortBy = currentSortBy
                )
                
                loadedPhotos.addAll(photos)
                hasMorePhotos = photos.size == PAGE_SIZE
                
                _uiState.value = PhotoGalleryUiState.Loaded(
                    photos = loadedPhotos.toList(),
                    isLoadingMore = false,
                    columns = currentColumns,
                    viewMode = currentViewMode,
                    currentSort = currentSortBy
                )
            } catch (e: Exception) {
                _uiState.value = PhotoGalleryUiState.Error(
                    message = e.message ?: "Failed to load photos"
                )
            }
        }
    }
    
    /**
     * Load more photos (next page).
     * Only loads if there are more photos to load.
     */
    fun loadMore() {
        if (!hasMorePhotos) return
        
        val currentState = _uiState.value
        if (currentState !is PhotoGalleryUiState.Loaded || currentState.isLoadingMore) {
            return
        }
        
        viewModelScope.launch {
            try {
                _uiState.value = currentState.copy(isLoadingMore = true)
                currentPage++
                
                val newPhotos = photoRepository.getPhotos(
                    limit = PAGE_SIZE,
                    offset = currentPage * PAGE_SIZE,
                    sortBy = currentSortBy
                )
                
                loadedPhotos.addAll(newPhotos)
                hasMorePhotos = newPhotos.size == PAGE_SIZE
                
                _uiState.value = PhotoGalleryUiState.Loaded(
                    photos = loadedPhotos.toList(),
                    isLoadingMore = false,
                    columns = currentColumns,
                    viewMode = currentViewMode,
                    currentSort = currentSortBy
                )
            } catch (e: Exception) {
                _uiState.value = PhotoGalleryUiState.Error(
                    message = e.message ?: "Failed to load more photos"
                )
            }
        }
    }
    
    /**
     * Change the sort order and reload photos.
     */
    fun changeSortOrder(sortBy: SortBy) {
        if (currentSortBy == sortBy) {
            // Just close the menu if same sort selected
            toggleSortMenu()
            return
        }
        
        currentSortBy = sortBy
        // Close the menu
        val currentState = _uiState.value
        if (currentState is PhotoGalleryUiState.Loaded) {
            _uiState.value = currentState.copy(showSortMenu = false)
        }
        loadPhotos()
    }
    
    /**
     * Toggle the sort menu visibility.
     */
    fun toggleSortMenu() {
        val currentState = _uiState.value
        if (currentState is PhotoGalleryUiState.Loaded) {
            _uiState.value = currentState.copy(showSortMenu = !currentState.showSortMenu)
        }
    }
    
    /**
     * Refresh photos from the beginning.
     * Sets isRefreshing flag during the refresh operation.
     */
    fun refresh() {
        viewModelScope.launch {
            try {
                // Set refreshing state if we have loaded photos
                val currentState = _uiState.value
                if (currentState is PhotoGalleryUiState.Loaded) {
                    _uiState.value = currentState.copy(isRefreshing = true)
                }
                
                // Reset pagination and reload
                currentPage = 0
                loadedPhotos.clear()
                hasMorePhotos = true
                
                val photos = photoRepository.getPhotos(
                    limit = PAGE_SIZE,
                    offset = 0,
                    sortBy = currentSortBy
                )
                
                loadedPhotos.addAll(photos)
                hasMorePhotos = photos.size == PAGE_SIZE
                
                _uiState.value = PhotoGalleryUiState.Loaded(
                    photos = loadedPhotos.toList(),
                    isLoadingMore = false,
                    isRefreshing = false,
                    columns = currentColumns,
                    viewMode = currentViewMode,
                    currentSort = currentSortBy
                )
            } catch (e: Exception) {
                _uiState.value = PhotoGalleryUiState.Error(
                    message = e.message ?: "Failed to refresh photos"
                )
            }
        }
    }
    
    /**
     * Change the number of columns in the grid.
     */
    fun changeColumns(columns: GridColumns) {
        if (currentColumns == columns) return
        
        viewModelScope.launch {
            currentColumns = columns
            preferencesRepository.setGridColumns(columns)
            
            // Update current state with new column count
            val currentState = _uiState.value
            if (currentState is PhotoGalleryUiState.Loaded) {
                _uiState.value = currentState.copy(columns = columns)
            }
        }
    }
    
    /**
     * Change the view mode (Grid or List).
     */
    fun changeViewMode(mode: ViewMode) {
        if (currentViewMode == mode) return
        
        viewModelScope.launch {
            currentViewMode = mode
            preferencesRepository.setViewMode(mode)
            
            // Update current state with new view mode
            val currentState = _uiState.value
            if (currentState is PhotoGalleryUiState.Loaded) {
                _uiState.value = currentState.copy(viewMode = mode)
            }
        }
    }
}
