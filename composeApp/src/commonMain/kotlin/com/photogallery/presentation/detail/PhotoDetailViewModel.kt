package com.photogallery.presentation.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.photogallery.domain.repository.PhotoRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * ViewModel for photo detail view.
 * 
 * Loads a single photo by ID for full-screen viewing with zoom and pan.
 */
class PhotoDetailViewModel(
    private val photoRepository: PhotoRepository
) : ViewModel() {
    
    private val _state = MutableStateFlow<PhotoDetailUiState>(PhotoDetailUiState.Loading)
    val state: StateFlow<PhotoDetailUiState> = _state.asStateFlow()
    
    /**
     * Load a photo by ID.
     * 
     * @param photoId The ID of the photo to load
     */
    fun loadPhoto(photoId: Long) {
        viewModelScope.launch {
            _state.value = PhotoDetailUiState.Loading
            
            try {
                val photo = photoRepository.getPhotoById(photoId)
                if (photo != null) {
                    _state.value = PhotoDetailUiState.Loaded(photo)
                } else {
                    _state.value = PhotoDetailUiState.Error("Photo not found")
                }
            } catch (e: Exception) {
                _state.value = PhotoDetailUiState.Error(e.message ?: "Unknown error")
            }
        }
    }
}
