package com.photogallery.domain.model

/**
 * Represents the view mode for displaying photos.
 */
enum class ViewMode {
    GRID,
    LIST;
    
    companion object {
        val DEFAULT = GRID
    }
}
