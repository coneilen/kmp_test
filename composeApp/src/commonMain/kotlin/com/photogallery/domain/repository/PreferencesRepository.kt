package com.photogallery.domain.repository

import com.photogallery.domain.model.GridColumns
import com.photogallery.domain.model.ViewMode
import kotlinx.coroutines.flow.Flow

/**
 * Repository for managing user preferences.
 */
interface PreferencesRepository {
    /**
     * Gets the current grid column count preference.
     */
    suspend fun getGridColumns(): GridColumns
    
    /**
     * Sets the grid column count preference.
     */
    suspend fun setGridColumns(columns: GridColumns)
    
    /**
     * Observes changes to the grid column count preference.
     */
    fun observeGridColumns(): Flow<GridColumns>
    
    /**
     * Gets the current view mode preference (Grid or List).
     */
    suspend fun getViewMode(): ViewMode
    
    /**
     * Sets the view mode preference.
     */
    suspend fun setViewMode(mode: ViewMode)
    
    /**
     * Observes changes to the view mode preference.
     */
    fun observeViewMode(): Flow<ViewMode>
    
    /**
     * Gets whether AI tagging is enabled.
     */
    suspend fun getAITaggingEnabled(): Boolean
    
    /**
     * Sets whether AI tagging is enabled.
     */
    suspend fun setAITaggingEnabled(enabled: Boolean)
    
    /**
     * Observes changes to the AI tagging enabled preference.
     */
    fun observeAITaggingEnabled(): Flow<Boolean>
}
