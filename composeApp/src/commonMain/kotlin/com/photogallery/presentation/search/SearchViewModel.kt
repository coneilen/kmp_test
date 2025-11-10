package com.photogallery.presentation.search

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.photogallery.domain.model.Tag
import com.photogallery.domain.repository.PhotoRepository
import com.photogallery.domain.repository.TagRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * ViewModel for Search screen with debounced search and filtering
 */
class SearchViewModel(
    private val photoRepository: PhotoRepository,
    private val tagRepository: TagRepository
) : ViewModel() {
    
    private val _uiState = MutableStateFlow<SearchUiState>(SearchUiState.Idle)
    val uiState: StateFlow<SearchUiState> = _uiState.asStateFlow()
    
    private val _showFilterSheet = MutableStateFlow(false)
    val showFilterSheet: StateFlow<Boolean> = _showFilterSheet.asStateFlow()
    
    // TODO: Implement search functionality with debouncing
    fun onSearchQueryChange(query: String) {
        // Not implemented yet - tests will fail
    }
    
    // TODO: Implement date filter
    fun applyDateFilter(startDate: Long?, endDate: Long?) {
        // Not implemented yet - tests will fail
    }
    
    // TODO: Implement camera filter
    fun applyCameraFilter(cameraModels: List<String>) {
        // Not implemented yet - tests will fail
    }
    
    // TODO: Implement tag filter
    fun applyTagFilter(tagIds: List<Long>) {
        // Not implemented yet - tests will fail
    }
    
    // TODO: Implement clear filters
    fun clearFilters() {
        // Not implemented yet - tests will fail
    }
    
    // TODO: Implement load more
    fun loadMore() {
        // Not implemented yet - tests will fail
    }
    
    // TODO: Implement toggle filter sheet
    fun toggleFilterSheet() {
        // Not implemented yet - tests will fail
    }
    
    // TODO: Implement get available camera models
    suspend fun getAvailableCameraModels(): List<String> {
        // Not implemented yet - tests will fail
        return emptyList()
    }
    
    // TODO: Implement get available tags
    suspend fun getAvailableTags(): List<Tag> {
        // Not implemented yet - tests will fail
        return emptyList()
    }
}
