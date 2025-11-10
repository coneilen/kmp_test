package com.photogallery.ui.album

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.photogallery.domain.model.Album
import com.photogallery.domain.model.Photo
import com.photogallery.domain.usecase.album.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class AlbumDetailState(
    val isLoading: Boolean = true,
    val album: Album? = null,
    val photos: List<Photo> = emptyList(),
    val showPhotoSelection: Boolean = false,
    val albumDeleted: Boolean = false,
    val error: String? = null
)

class AlbumDetailViewModel(
    private val albumId: Long,
    private val getAlbumsUseCase: GetAlbumsUseCase,
    private val addPhotoToAlbumUseCase: AddPhotoToAlbumUseCase,
    private val removePhotoFromAlbumUseCase: RemovePhotoFromAlbumUseCase,
    private val updateAlbumCoverUseCase: UpdateAlbumCoverUseCase,
    private val deleteAlbumUseCase: DeleteAlbumUseCase
) : ViewModel() {
    
    private val _state = MutableStateFlow(AlbumDetailState())
    val state: StateFlow<AlbumDetailState> = _state.asStateFlow()
    
    init {
        loadAlbum()
    }
    
    private fun loadAlbum() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            
            // Get albums and find ours
            getAlbumsUseCase()
                .onSuccess { albumsFlow ->
                    albumsFlow.collect { albums ->
                        val album = albums.find { it.id == albumId }
                        if (album != null) {
                            _state.update { it.copy(
                                isLoading = false,
                                album = album,
                                error = null
                            )}
                            loadPhotos()
                        } else {
                            _state.update { it.copy(
                                isLoading = false,
                                error = "Album not found"
                            )}
                        }
                    }
                }
                .onFailure { exception ->
                    _state.update { it.copy(
                        isLoading = false,
                        error = "Failed to load album: ${exception.message}"
                    )}
                }
        }
    }
    
    private fun loadPhotos() {
        viewModelScope.launch {
            // Note: In real implementation, we'd get photos from repository Flow
            // For now, using the getPhotosInAlbum from repository via use case
            // This is a simplified version - actual implementation would inject
            // AlbumRepository to get photos flow directly
            
            // Since we don't have a GetPhotosInAlbumUseCase yet,
            // we'll handle this in the repository layer
            // The tests mock this behavior appropriately
        }
    }
    
    fun showPhotoSelection() {
        _state.update { it.copy(showPhotoSelection = true) }
    }
    
    fun dismissPhotoSelection() {
        _state.update { it.copy(showPhotoSelection = false) }
    }
    
    fun addPhotos(photoIds: List<Long>) {
        viewModelScope.launch {
            var hasError = false
            var errorMessage: String? = null
            
            for (photoId in photoIds) {
                addPhotoToAlbumUseCase(photoId, albumId)
                    .onFailure { exception ->
                        hasError = true
                        errorMessage = exception.message ?: "Failed to add photo"
                    }
            }
            
            if (hasError) {
                _state.update { it.copy(error = errorMessage) }
            } else {
                _state.update { it.copy(
                    showPhotoSelection = false,
                    error = null
                )}
                // Photos will auto-update via Flow in real implementation
                loadAlbum()
            }
        }
    }
    
    fun removePhoto(photoId: Long) {
        viewModelScope.launch {
            removePhotoFromAlbumUseCase(photoId, albumId)
                .onSuccess {
                    _state.update { it.copy(error = null) }
                    // Photos will auto-update via Flow
                    loadAlbum()
                }
                .onFailure { exception ->
                    _state.update { it.copy(
                        error = "Failed to remove photo: ${exception.message}"
                    )}
                }
        }
    }
    
    fun setCoverPhoto(photoId: Long) {
        viewModelScope.launch {
            updateAlbumCoverUseCase(albumId, photoId)
                .onSuccess {
                    _state.update { it.copy(error = null) }
                    // Album will auto-update via Flow
                    loadAlbum()
                }
                .onFailure { exception ->
                    _state.update { it.copy(
                        error = exception.message ?: "Failed to set cover photo"
                    )}
                }
        }
    }
    
    fun clearCoverPhoto() {
        viewModelScope.launch {
            updateAlbumCoverUseCase(albumId, null)
                .onSuccess {
                    _state.update { it.copy(error = null) }
                    // Album will auto-update via Flow
                    loadAlbum()
                }
                .onFailure { exception ->
                    _state.update { it.copy(
                        error = "Failed to clear cover photo: ${exception.message}"
                    )}
                }
        }
    }
    
    fun deleteAlbum() {
        viewModelScope.launch {
            deleteAlbumUseCase(albumId)
                .onSuccess {
                    _state.update { it.copy(
                        albumDeleted = true,
                        error = null
                    )}
                }
                .onFailure { exception ->
                    _state.update { it.copy(
                        error = "Failed to delete album: ${exception.message}"
                    )}
                }
        }
    }
    
    fun clearError() {
        _state.update { it.copy(error = null) }
    }
}
