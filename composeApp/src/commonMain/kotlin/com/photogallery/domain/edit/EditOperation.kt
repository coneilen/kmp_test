package com.photogallery.domain.edit

import com.photogallery.platform.AdjustmentParams
import com.photogallery.platform.CropParams
import com.photogallery.platform.ImageFilter

/**
 * Represents a single editing operation that can be applied to a photo.
 * All operations are immutable and can be serialized for undo/redo.
 */
sealed class EditOperation {
    /**
     * Crop operation with position and dimensions.
     */
    data class Crop(val params: CropParams) : EditOperation()
    
    /**
     * Rotate operation with angle in degrees (90, 180, 270, or custom).
     */
    data class Rotate(val degrees: Int) : EditOperation()
    
    /**
     * Adjustment operation for brightness, contrast, and saturation.
     */
    data class Adjust(val params: AdjustmentParams) : EditOperation()
    
    /**
     * Filter operation with predefined filter type.
     */
    data class ApplyFilter(val filter: ImageFilter) : EditOperation()
}

/**
 * Represents an editing session for a photo.
 * Maintains operation history for undo/redo functionality.
 * All edits are non-destructive until explicitly saved.
 */
data class EditSession(
    val photoId: Long,
    val originalPath: String,
    val operations: List<EditOperation> = emptyList(),
    val currentIndex: Int = -1, // Points to last applied operation (-1 = no operations)
    val previewPath: String? = null
) {
    /**
     * Can undo if there are operations and we're not at the beginning.
     */
    val canUndo: Boolean
        get() = currentIndex >= 0
    
    /**
     * Can redo if there are operations after the current index.
     */
    val canRedo: Boolean
        get() = currentIndex < operations.size - 1
    
    /**
     * Has unsaved changes if any operations exist.
     */
    val hasChanges: Boolean
        get() = operations.isNotEmpty()
    
    /**
     * Adds a new operation to the session.
     * For all implemented operations (Adjust, Filter, Rotate), replaces the last operation of the same type.
     * This ensures non-destructive editing with absolute values rather than cumulative effects.
     * Clears any redo history after the current index.
     *
     * @param operation The operation to add
     * @return New EditSession with the operation added
     */
    fun addOperation(operation: EditOperation): EditSession {
        val currentOps = operations.take(currentIndex + 1)
        
        // All operations replace previous operation of the same type
        val newOperations = when (operation) {
            is EditOperation.Adjust -> {
                // Replace the last Adjust operation if it exists
                val lastAdjustIndex = currentOps.indexOfLast { it is EditOperation.Adjust }
                if (lastAdjustIndex >= 0) {
                    currentOps.toMutableList().apply {
                        this[lastAdjustIndex] = operation
                    }
                } else {
                    currentOps + operation
                }
            }
            
            is EditOperation.ApplyFilter -> {
                // Replace the last Filter operation if it exists
                val lastFilterIndex = currentOps.indexOfLast { it is EditOperation.ApplyFilter }
                if (lastFilterIndex >= 0) {
                    currentOps.toMutableList().apply {
                        this[lastFilterIndex] = operation
                    }
                } else {
                    currentOps + operation
                }
            }
            
            is EditOperation.Rotate -> {
                // Replace the last Rotate operation if it exists
                val lastRotateIndex = currentOps.indexOfLast { it is EditOperation.Rotate }
                if (lastRotateIndex >= 0) {
                    currentOps.toMutableList().apply {
                        this[lastRotateIndex] = operation
                    }
                } else {
                    currentOps + operation
                }
            }
            
            is EditOperation.Crop -> {
                // Crop not yet implemented, add as new operation for future compatibility
                currentOps + operation
            }
        }
        
        return copy(
            operations = newOperations,
            currentIndex = newOperations.size - 1
        )
    }
    
    /**
     * Moves back one operation (undo).
     *
     * @return New EditSession with index moved back, or null if can't undo
     */
    fun undo(): EditSession? {
        if (!canUndo) return null
        return copy(currentIndex = currentIndex - 1)
    }
    
    /**
     * Moves forward one operation (redo).
     *
     * @return New EditSession with index moved forward, or null if can't redo
     */
    fun redo(): EditSession? {
        if (!canRedo) return null
        return copy(currentIndex = currentIndex + 1)
    }
    
    /**
     * Resets to original photo (clears all operations).
     *
     * @return New EditSession with no operations
     */
    fun reset(): EditSession {
        return copy(
            operations = emptyList(),
            currentIndex = -1,
            previewPath = null
        )
    }
    
    /**
     * Gets the current list of operations to apply (up to currentIndex).
     *
     * @return List of operations from start to currentIndex (inclusive)
     */
    fun getCurrentOperations(): List<EditOperation> {
        if (currentIndex < 0) return emptyList()
        return operations.take(currentIndex + 1)
    }
    
    /**
     * Updates the preview path after applying operations.
     *
     * @param path Path to the preview image
     * @return New EditSession with updated preview path
     */
    fun updatePreview(path: String): EditSession {
        return copy(previewPath = path)
    }
}
