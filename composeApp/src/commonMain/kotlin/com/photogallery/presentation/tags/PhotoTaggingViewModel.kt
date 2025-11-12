package com.photogallery.presentation.tags

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.photogallery.domain.model.Photo
import com.photogallery.domain.model.Tag
import com.photogallery.domain.repository.PhotoRepository
import com.photogallery.domain.repository.TagRepository
import com.photogallery.domain.tag.AddTagToPhotoUseCase
import com.photogallery.domain.tag.CreateTagUseCase
import com.photogallery.domain.tag.GetTagsUseCase
import com.photogallery.domain.tag.RemoveTagFromPhotoUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class PhotoTaggingUiState {
    object Loading : PhotoTaggingUiState()
    data class Loaded(
        val photo: Photo,
        val allTags: List<Tag>,
        val photoTags: List<Tag>,
        val showCreateDialog: Boolean = false,
        val error: String? = null
    ) : PhotoTaggingUiState()
    data class Error(val message: String) : PhotoTaggingUiState()
}

class PhotoTaggingViewModel(
    private val photoRepository: PhotoRepository,
    private val tagRepository: TagRepository,
    private val getTagsUseCase: GetTagsUseCase,
    private val addTagToPhotoUseCase: AddTagToPhotoUseCase,
    private val removeTagFromPhotoUseCase: RemoveTagFromPhotoUseCase,
    private val createTagUseCase: CreateTagUseCase
) : ViewModel() {

    private val _state = MutableStateFlow<PhotoTaggingUiState>(PhotoTaggingUiState.Loading)
    val state: StateFlow<PhotoTaggingUiState> = _state.asStateFlow()

    fun loadPhotoAndTags(photoId: Long) {
        viewModelScope.launch {
            _state.value = PhotoTaggingUiState.Loading

            try {
                val photo = photoRepository.getPhotoById(photoId)
                if (photo == null) {
                    _state.value = PhotoTaggingUiState.Error("Photo not found")
                    return@launch
                }

                getTagsUseCase().fold(
                    onSuccess = { allTags ->
                        val photoTags = tagRepository.getTagsForPhoto(photoId)
                        _state.value = PhotoTaggingUiState.Loaded(
                            photo = photo,
                            allTags = allTags,
                            photoTags = photoTags
                        )
                    },
                    onFailure = { error ->
                        _state.value = PhotoTaggingUiState.Error(
                            error.message ?: "Failed to load tags"
                        )
                    }
                )
            } catch (e: Exception) {
                _state.value = PhotoTaggingUiState.Error(
                    e.message ?: "Failed to load photo"
                )
            }
        }
    }

    fun addTag(photoId: Long, tagId: Long) {
        viewModelScope.launch {
            val currentState = _state.value
            if (currentState !is PhotoTaggingUiState.Loaded) return@launch

            addTagToPhotoUseCase(photoId, tagId).fold(
                onSuccess = {
                    // Reload to update UI
                    loadPhotoAndTags(photoId)
                },
                onFailure = { error ->
                    _state.value = currentState.copy(
                        error = error.message ?: "Failed to add tag"
                    )
                }
            )
        }
    }

    fun removeTag(photoId: Long, tagId: Long) {
        viewModelScope.launch {
            val currentState = _state.value
            if (currentState !is PhotoTaggingUiState.Loaded) return@launch

            removeTagFromPhotoUseCase(photoId, tagId).fold(
                onSuccess = {
                    // Reload to update UI
                    loadPhotoAndTags(photoId)
                },
                onFailure = { error ->
                    _state.value = currentState.copy(
                        error = error.message ?: "Failed to remove tag"
                    )
                }
            )
        }
    }

    fun clearError() {
        val currentState = _state.value
        if (currentState is PhotoTaggingUiState.Loaded) {
            _state.value = currentState.copy(error = null)
        }
    }

    fun showCreateDialog() {
        val currentState = _state.value
        if (currentState is PhotoTaggingUiState.Loaded) {
            _state.value = currentState.copy(showCreateDialog = true)
        }
    }

    fun dismissCreateDialog() {
        val currentState = _state.value
        if (currentState is PhotoTaggingUiState.Loaded) {
            _state.value = currentState.copy(showCreateDialog = false)
        }
    }

    fun createTag(photoId: Long, name: String, color: String) {
        viewModelScope.launch {
            val currentState = _state.value
            if (currentState !is PhotoTaggingUiState.Loaded) return@launch

            createTagUseCase(name, color).fold(
                onSuccess = { newTag ->
                    // Dismiss dialog
                    _state.value = currentState.copy(showCreateDialog = false)
                    // Reload to show new tag and automatically add it to the photo
                    loadPhotoAndTags(photoId)
                    // Automatically add the new tag to the current photo
                    addTag(photoId, newTag.id)
                },
                onFailure = { error ->
                    _state.value = currentState.copy(
                        showCreateDialog = false,
                        error = error.message ?: "Failed to create tag"
                    )
                }
            )
        }
    }
}
