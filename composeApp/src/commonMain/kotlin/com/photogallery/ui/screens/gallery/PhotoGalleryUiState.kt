package com.photogallery.ui.screens.gallery

import com.photogallery.domain.model.GridColumns
import com.photogallery.domain.model.Photo
import com.photogallery.domain.model.ViewMode

/**
 * UI state for the Photo Gallery screen.
 */
sealed class PhotoGalleryUiState {
    /**
     * Loading state - initial load or refresh.
     */
    data object Loading : PhotoGalleryUiState()
    
    /**
     * Loaded state with photos.
     * @param photos List of photos to display
     * @param isLoadingMore Whether more photos are being loaded (pagination)
     * @param isRefreshing Whether a pull-to-refresh is in progress
     * @param columns Number of columns in the grid
     * @param viewMode Current view mode (Grid or List)
     * @param currentSort Current sort order
     * @param showSortMenu Whether the sort menu is visible
     */
    data class Loaded(
        val photos: List<Photo>,
        val isLoadingMore: Boolean = false,
        val isRefreshing: Boolean = false,
        val columns: GridColumns = GridColumns.THREE,
        val viewMode: ViewMode = ViewMode.DEFAULT,
        val currentSort: com.photogallery.domain.repository.SortBy = com.photogallery.domain.repository.SortBy.DATE_DESC,
        val showSortMenu: Boolean = false
    ) : PhotoGalleryUiState()
    
    /**
     * Error state with error message.
     * @param message Error message to display
     */
    data class Error(val message: String) : PhotoGalleryUiState()
}
