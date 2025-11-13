package com.photogallery.data.repository

import com.photogallery.domain.model.GridColumns
import com.photogallery.domain.model.ViewMode
import com.photogallery.domain.repository.PreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow

/**
 * In-memory implementation of PreferencesRepository.
 * For production, this should be backed by DataStore or platform-specific persistence.
 */
class InMemoryPreferencesRepository : PreferencesRepository {
    
    private val gridColumnsFlow = MutableStateFlow(GridColumns.THREE)
    private val viewModeFlow = MutableStateFlow(ViewMode.DEFAULT)
    private val aiTaggingEnabledFlow = MutableStateFlow(true) // Default: enabled
    
    override suspend fun getGridColumns(): GridColumns {
        return gridColumnsFlow.value
    }
    
    override suspend fun setGridColumns(columns: GridColumns) {
        gridColumnsFlow.value = columns
    }
    
    override fun observeGridColumns(): Flow<GridColumns> {
        return gridColumnsFlow
    }
    
    override suspend fun getViewMode(): ViewMode {
        return viewModeFlow.value
    }
    
    override suspend fun setViewMode(mode: ViewMode) {
        viewModeFlow.value = mode
    }
    
    override fun observeViewMode(): Flow<ViewMode> {
        return viewModeFlow
    }
    
    override suspend fun getAITaggingEnabled(): Boolean {
        return aiTaggingEnabledFlow.value
    }
    
    override suspend fun setAITaggingEnabled(enabled: Boolean) {
        aiTaggingEnabledFlow.value = enabled
    }
    
    override fun observeAITaggingEnabled(): Flow<Boolean> {
        return aiTaggingEnabledFlow
    }
}

