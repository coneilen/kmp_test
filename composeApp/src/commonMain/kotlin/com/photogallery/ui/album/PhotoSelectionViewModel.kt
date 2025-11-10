package com.photogallery.ui.album

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.photogallery.domain.model.Photo
import com.photogallery.domain.repository.AlbumRepository
import com.photogallery.domain.usecase.photo.GetAllPhotosUseCase
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class PhotoSelectionState(
    val isLoading: Boolean = true,
    val availablePhotos: List<Photo> = emptyList(),
    val selectedPhotoIds: Set<Long> = emptySet(),
    val error: String? = null
)

class PhotoSelectionViewModel(
    private val albumId: Long,
    private val getAllPhotosUseCase: GetAllPhotosUseCase,
    private val albumRepository: AlbumRepository
) : ViewModel() {
    
    private val _state = MutableStateFlow(PhotoSelectionState())
    val state: StateFlow<PhotoSelectionState> = _state.asStateFlow()
    
    val hasSelection: Boolean
        get() = _state.value.selectedPhotoIds.isNotEmpty()
    
    val selectedCount: Int
        get() = _state.value.selectedPhotoIds.size
    
    init {
        loadAvailablePhotos()
    }
    
    private fun loadAvailablePhotos() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            
            // Get all photos
            getAllPhotosUseCase()
                .onSuccess { allPhotosFlow ->
                    // Get photos in album
                    val photosInAlbumFlow = albumRepository.observePhotosInAlbum(albumId)
                    
                    // Combine flows to filter out photos already in album
                    combine(allPhotosFlow, photosInAlbumFlow) { allPhotos, albumPhotos ->
                        val albumPhotoIds = albumPhotos.map { it.id }.toSet()
                        allPhotos.filter { it.id !in albumPhotoIds }
                    }.collect { availablePhotos ->
                        _state.update { it.copy(
                            isLoading = false,
                            availablePhotos = availablePhotos,
                            error = null
                        )}
                    }
                }
                .onFailure { exception ->
                    _state.update { it.copy(
                        isLoading = false,
                        error = "Failed to load photos: ${exception.message}"
                    )}
                }
        }
    }
    
    fun togglePhotoSelection(photoId: Long) {
        _state.update { state ->
            val newSelection = if (photoId in state.selectedPhotoIds) {
                state.selectedPhotoIds - photoId
            } else {
                state.selectedPhotoIds + photoId
            }
            state.copy(selectedPhotoIds = newSelection)
        }
    }
    
    fun selectAll() {
        _state.update { state ->
            val allPhotoIds = state.availablePhotos.map { it.id }.toSet()
            state.copy(selectedPhotoIds = allPhotoIds)
        }
    }
    
    fun clearSelection() {
        _state.update { it.copy(selectedPhotoIds = emptySet()) }
    }
    
    fun isPhotoSelected(photoId: Long): Boolean {
        return photoId in _state.value.selectedPhotoIds
    }
}
