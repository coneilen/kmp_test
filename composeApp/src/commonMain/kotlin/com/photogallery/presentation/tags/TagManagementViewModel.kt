package com.photogallery.presentation.tags

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.photogallery.domain.model.Tag
import com.photogallery.domain.tag.CreateTagUseCase
import com.photogallery.domain.tag.DeleteTagUseCase
import com.photogallery.domain.tag.GetTagsUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class TagManagementUiState {
    object Loading : TagManagementUiState()
    data class Loaded(
        val tags: List<Tag>,
        val showCreateDialog: Boolean = false,
        val error: String? = null
    ) : TagManagementUiState()
    data class Error(val message: String) : TagManagementUiState()
}

class TagManagementViewModel(
    private val getTagsUseCase: GetTagsUseCase,
    private val createTagUseCase: CreateTagUseCase,
    private val deleteTagUseCase: DeleteTagUseCase
) : ViewModel() {

    private val _state = MutableStateFlow<TagManagementUiState>(TagManagementUiState.Loading)
    val state: StateFlow<TagManagementUiState> = _state.asStateFlow()

    init {
        loadTags()
    }

    fun loadTags() {
        viewModelScope.launch {
            _state.value = TagManagementUiState.Loading
            getTagsUseCase().fold(
                onSuccess = { tags ->
                    _state.value = TagManagementUiState.Loaded(tags = tags)
                },
                onFailure = { error ->
                    _state.value = TagManagementUiState.Error(
                        error.message ?: "Failed to load tags"
                    )
                }
            )
        }
    }

    fun showCreateDialog() {
        val currentState = _state.value
        if (currentState is TagManagementUiState.Loaded) {
            _state.value = currentState.copy(showCreateDialog = true, error = null)
        }
    }

    fun dismissCreateDialog() {
        val currentState = _state.value
        if (currentState is TagManagementUiState.Loaded) {
            _state.value = currentState.copy(showCreateDialog = false, error = null)
        }
    }

    fun createTag(name: String, color: String) {
        viewModelScope.launch {
            val currentState = _state.value
            if (currentState !is TagManagementUiState.Loaded) return@launch

            createTagUseCase(name, color).fold(
                onSuccess = {
                    // Reload tags to show the new one
                    loadTags()
                },
                onFailure = { error ->
                    _state.value = currentState.copy(
                        error = error.message ?: "Failed to create tag"
                    )
                }
            )
        }
    }

    fun deleteTag(tagId: Long) {
        viewModelScope.launch {
            val currentState = _state.value
            if (currentState !is TagManagementUiState.Loaded) return@launch

            deleteTagUseCase(tagId).fold(
                onSuccess = {
                    // Reload tags to reflect the deletion
                    loadTags()
                },
                onFailure = { error ->
                    _state.value = currentState.copy(
                        error = error.message ?: "Failed to delete tag"
                    )
                }
            )
        }
    }

    fun clearError() {
        val currentState = _state.value
        if (currentState is TagManagementUiState.Loaded) {
            _state.value = currentState.copy(error = null)
        }
    }
}
