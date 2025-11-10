package com.photogallery.presentation.detail

import com.photogallery.domain.model.Photo

/**
 * UI state for photo detail view.
 */
sealed class PhotoDetailUiState {
    /**
     * Loading the photo.
     */
    data object Loading : PhotoDetailUiState()
    
    /**
     * Photo loaded successfully.
     * 
     * @param photo The photo to display
     */
    data class Loaded(
        val photo: Photo
    ) : PhotoDetailUiState()
    
    /**
     * Error loading the photo.
     * 
     * @param message Error message
     */
    data class Error(
        val message: String
    ) : PhotoDetailUiState()
}
