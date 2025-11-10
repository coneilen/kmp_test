package com.photogallery.ui.album

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.photogallery.domain.model.Album
import com.photogallery.domain.usecase.album.CreateAlbumUseCase
import com.photogallery.domain.usecase.album.DeleteAlbumUseCase
import com.photogallery.domain.usecase.album.GetAlbumsUseCase
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class AlbumListState(
    val isLoading: Boolean = true,
    val albums: List<Album> = emptyList(),
    val showCreateDialog: Boolean = false,
    val error: String? = null
)

class AlbumListViewModel(
    private val getAlbumsUseCase: GetAlbumsUseCase,
    private val createAlbumUseCase: CreateAlbumUseCase,
    private val deleteAlbumUseCase: DeleteAlbumUseCase
) : ViewModel() {
    
    private val _state = MutableStateFlow(AlbumListState())
    val state: StateFlow<AlbumListState> = _state.asStateFlow()
    
    init {
        loadAlbums()
    }
    
    private fun loadAlbums() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true, error = null) }
            
            getAlbumsUseCase()
                .onSuccess { albumsFlow ->
                    albumsFlow.collect { albums ->
                        _state.update { it.copy(
                            isLoading = false,
                            albums = albums,
                            error = null
                        )}
                    }
                }
                .onFailure { exception ->
                    _state.update { it.copy(
                        isLoading = false,
                        error = "Failed to load albums: ${exception.message}"
                    )}
                }
        }
    }
    
    fun showCreateDialog() {
        _state.update { it.copy(showCreateDialog = true) }
    }
    
    fun dismissCreateDialog() {
        _state.update { it.copy(showCreateDialog = false, error = null) }
    }
    
    fun createAlbum(name: String) {
        viewModelScope.launch {
            createAlbumUseCase(name)
                .onSuccess {
                    _state.update { it.copy(
                        showCreateDialog = false,
                        error = null
                    )}
                    // Albums will auto-update via Flow
                }
                .onFailure { exception ->
                    _state.update { it.copy(
                        error = exception.message ?: "Failed to create album"
                        // Keep dialog open on error
                    )}
                }
        }
    }
    
    fun deleteAlbum(albumId: Long) {
        viewModelScope.launch {
            deleteAlbumUseCase(albumId)
                .onSuccess {
                    _state.update { it.copy(error = null) }
                    // Albums will auto-update via Flow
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
    
    fun refreshAlbums() {
        loadAlbums()
    }
}
