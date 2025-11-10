package com.photogallery.presentation.search

import com.photogallery.domain.model.Photo
import com.photogallery.domain.repository.SortBy

/**
 * UI state for the Search screen
 */
sealed class SearchUiState {
    /**
     * Initial state, no search performed yet
     */
    object Idle : SearchUiState()
    
    /**
     * Search is in progress
     */
    object Searching : SearchUiState()
    
    /**
     * Search completed with results
     */
    data class Results(
        val photos: List<Photo>,
        val query: String,
        val filters: SearchFilters,
        val hasMore: Boolean
    ) : SearchUiState()
    
    /**
     * Error occurred during search
     */
    data class Error(val message: String) : SearchUiState()
}

/**
 * Search filters configuration
 */
data class SearchFilters(
    val dateRange: Pair<Long?, Long?>? = null,
    val cameraModels: List<String> = emptyList(),
    val tags: List<Long> = emptyList(),
    val sortBy: SortBy = SortBy.DATE_DESC
)
