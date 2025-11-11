package com.photogallery.presentation.editor

import com.photogallery.domain.edit.EditSession
import com.photogallery.domain.model.Photo

sealed class PhotoEditorUiState {
    data object Loading : PhotoEditorUiState()
    
    data class Editing(
        val photo: Photo,
        val session: EditSession,
        val previewPath: String,
        val showSaveDialog: Boolean = false
    ) : PhotoEditorUiState()
    
    data object Saving : PhotoEditorUiState()
    
    data class Saved(
        val savedPath: String,
        val replacedOriginal: Boolean
    ) : PhotoEditorUiState()
    
    data class Error(val message: String) : PhotoEditorUiState()
}
