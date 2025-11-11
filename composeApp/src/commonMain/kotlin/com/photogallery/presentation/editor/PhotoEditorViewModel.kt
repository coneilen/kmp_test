package com.photogallery.presentation.editor

import com.photogallery.domain.repository.PhotoRepository
import com.photogallery.domain.edit.EditOperation
import com.photogallery.domain.edit.EditSession
import com.photogallery.domain.edit.IImageEditor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class PhotoEditorViewModel(
    private val photoId: Long,
    private val photoRepository: PhotoRepository,
    private val imageEditor: IImageEditor
) {
    private val viewModelScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    
    private val _uiState = MutableStateFlow<PhotoEditorUiState>(PhotoEditorUiState.Loading)
    val uiState: StateFlow<PhotoEditorUiState> = _uiState.asStateFlow()
    
    fun loadPhoto() {
        viewModelScope.launch {
            try {
                val photo = photoRepository.getPhotoById(photoId)
                if (photo == null) {
                    _uiState.value = PhotoEditorUiState.Error("Photo not found")
                    return@launch
                }
                
                val session = EditSession(
                    photoId = photo.id,
                    originalPath = photo.path
                )
                
                _uiState.value = PhotoEditorUiState.Editing(
                    photo = photo,
                    session = session,
                    previewPath = photo.path
                )
            } catch (e: Exception) {
                _uiState.value = PhotoEditorUiState.Error("Failed to load photo: ${e.message}")
            }
        }
    }
    
    fun applyOperation(operation: EditOperation) {
        viewModelScope.launch {
            val currentState = _uiState.value
            if (currentState !is PhotoEditorUiState.Editing) return@launch
            
            try {
                // Apply the operation to generate a new preview
                val editedImage = when (operation) {
                    is EditOperation.Crop -> imageEditor.crop(currentState.previewPath, operation.params)
                    is EditOperation.Rotate -> imageEditor.rotate(currentState.previewPath, operation.degrees)
                    is EditOperation.Adjust -> imageEditor.adjust(currentState.previewPath, operation.params)
                    is EditOperation.ApplyFilter -> imageEditor.applyFilter(currentState.previewPath, operation.filter)
                }
                
                val newSession = currentState.session.addOperation(operation)
                    .updatePreview(editedImage.path)
                
                _uiState.value = currentState.copy(
                    session = newSession,
                    previewPath = editedImage.path
                )
            } catch (e: Exception) {
                _uiState.value = PhotoEditorUiState.Error("Failed to apply operation: ${e.message}")
            }
        }
    }
    
    fun undo() {
        viewModelScope.launch {
            val currentState = _uiState.value
            if (currentState !is PhotoEditorUiState.Editing) return@launch
            
            val newSession = currentState.session.undo() ?: return@launch
            
            // Reapply operations to generate new preview
            try {
                val previewPath = reapplyOperations(currentState.photo.path, newSession.getCurrentOperations())
                _uiState.value = currentState.copy(
                    session = newSession.updatePreview(previewPath),
                    previewPath = previewPath
                )
            } catch (e: Exception) {
                _uiState.value = PhotoEditorUiState.Error("Failed to undo: ${e.message}")
            }
        }
    }
    
    fun redo() {
        viewModelScope.launch {
            val currentState = _uiState.value
            if (currentState !is PhotoEditorUiState.Editing) return@launch
            
            val newSession = currentState.session.redo() ?: return@launch
            
            // Reapply operations to generate new preview
            try {
                val previewPath = reapplyOperations(currentState.photo.path, newSession.getCurrentOperations())
                _uiState.value = currentState.copy(
                    session = newSession.updatePreview(previewPath),
                    previewPath = previewPath
                )
            } catch (e: Exception) {
                _uiState.value = PhotoEditorUiState.Error("Failed to redo: ${e.message}")
            }
        }
    }
    
    fun reset() {
        viewModelScope.launch {
            val currentState = _uiState.value
            if (currentState !is PhotoEditorUiState.Editing) return@launch
            
            val newSession = currentState.session.reset()
            _uiState.value = currentState.copy(
                session = newSession,
                previewPath = currentState.photo.path
            )
        }
    }
    
    fun showSaveDialog() {
        val currentState = _uiState.value
        if (currentState is PhotoEditorUiState.Editing) {
            _uiState.value = currentState.copy(showSaveDialog = true)
        }
    }
    
    fun dismissSaveDialog() {
        val currentState = _uiState.value
        if (currentState is PhotoEditorUiState.Editing) {
            _uiState.value = currentState.copy(showSaveDialog = false)
        }
    }
    
    fun saveAsNew(quality: Int = 90) {
        viewModelScope.launch {
            val currentState = _uiState.value
            if (currentState !is PhotoEditorUiState.Editing) return@launch
            
            // Don't save if there are no changes
            if (!currentState.session.hasChanges) {
                return@launch
            }
            
            _uiState.value = PhotoEditorUiState.Saving
            
            try {
                // Reapply all operations to get the final edited image
                val finalPreviewPath = reapplyOperations(
                    currentState.photo.path,
                    currentState.session.getCurrentOperations()
                )
                
                // Generate destination path with "_edited" suffix
                val originalPath = currentState.photo.path
                val dotIndex = originalPath.lastIndexOf('.')
                val destinationPath = if (dotIndex > 0) {
                    "${originalPath.substring(0, dotIndex)}_edited${originalPath.substring(dotIndex)}"
                } else {
                    "${originalPath}_edited"
                }
                
                // Save the edited image to permanent storage
                val savedImage = imageEditor.saveEditedImage(finalPreviewPath, destinationPath, quality)
                
                // Get file info for new photo
                val fileName = destinationPath.substringAfterLast('/')
                val currentTime = System.currentTimeMillis()
                
                // Create new photo record
                val newPhoto = currentState.photo.copy(
                    id = currentTime, // Generate new ID based on timestamp
                    path = savedImage.path,
                    fileName = fileName,
                    dateModified = currentTime,
                    fileSize = savedImage.bytes.size.toLong(),
                    // Keep width, height, mimeType from original (should be same dimensions)
                )
                
                // Insert new photo into database
                photoRepository.insertPhoto(newPhoto)
                
                _uiState.value = PhotoEditorUiState.Saved(
                    savedPath = savedImage.path,
                    replacedOriginal = false
                )
            } catch (e: Exception) {
                _uiState.value = PhotoEditorUiState.Error("Failed to save: ${e.message}")
            }
        }
    }
    
    fun replaceOriginal(quality: Int = 90) {
        viewModelScope.launch {
            val currentState = _uiState.value
            if (currentState !is PhotoEditorUiState.Editing) return@launch
            
            // Don't save if there are no changes
            if (!currentState.session.hasChanges) {
                return@launch
            }
            
            _uiState.value = PhotoEditorUiState.Saving
            
            try {
                // Reapply all operations to get the final edited image
                val finalPreviewPath = reapplyOperations(
                    currentState.photo.path,
                    currentState.session.getCurrentOperations()
                )
                
                // Save over the original file
                val savedImage = imageEditor.saveEditedImage(
                    finalPreviewPath,
                    currentState.photo.path,
                    quality
                )
                
                // Update existing photo record
                val updatedPhoto = currentState.photo.copy(
                    dateModified = System.currentTimeMillis(),
                    fileSize = savedImage.bytes.size.toLong(),
                    // Keep width, height, mimeType (dimensions should be same)
                )
                
                photoRepository.updatePhoto(updatedPhoto)
                
                _uiState.value = PhotoEditorUiState.Saved(
                    savedPath = savedImage.path,
                    replacedOriginal = true
                )
            } catch (e: Exception) {
                _uiState.value = PhotoEditorUiState.Error("Failed to save: ${e.message}")
            }
        }
    }
    
    @Deprecated("Use saveAsNew() or replaceOriginal() instead")
    fun save(replaceOriginal: Boolean) {
        if (replaceOriginal) {
            replaceOriginal()
        } else {
            saveAsNew()
        }
    }
    
    private suspend fun reapplyOperations(sourcePath: String, operations: List<EditOperation>): String {
        var currentPath = sourcePath
        
        for (operation in operations) {
            val editedImage = when (operation) {
                is EditOperation.Crop -> imageEditor.crop(currentPath, operation.params)
                is EditOperation.Rotate -> imageEditor.rotate(currentPath, operation.degrees)
                is EditOperation.Adjust -> imageEditor.adjust(currentPath, operation.params)
                is EditOperation.ApplyFilter -> imageEditor.applyFilter(currentPath, operation.filter)
            }
            
            currentPath = editedImage.path
        }
        
        return currentPath
    }
}
