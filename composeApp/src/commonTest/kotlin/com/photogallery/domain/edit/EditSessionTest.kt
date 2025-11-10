package com.photogallery.domain.edit

import com.photogallery.platform.AdjustmentParams
import com.photogallery.platform.CropParams
import com.photogallery.platform.ImageFilter
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

/**
 * Tests for EditSession and edit operation management.
 * Tests undo/redo, operation chaining, and state management.
 */
class EditSessionTest {
    
    // ===== EditSession Initialization =====
    
    @Test
    fun newEditSession_hasNoOperations() {
        // Given
        val session = EditSession(
            photoId = 1L,
            originalPath = "/test/photo.jpg"
        )
        
        // Then
        assertEquals(0, session.operations.size)
        assertEquals(-1, session.currentIndex)
        assertFalse(session.canUndo)
        assertFalse(session.canRedo)
        assertFalse(session.hasChanges)
        assertEquals(0, session.getCurrentOperations().size)
    }
    
    // ===== Adding Operations =====
    
    @Test
    fun addOperation_firstOperation_setsIndexToZero() {
        // Given
        val session = EditSession(photoId = 1L, originalPath = "/test/photo.jpg")
        val operation = EditOperation.Crop(CropParams(0, 0, 100, 100))
        
        // When
        val newSession = session.addOperation(operation)
        
        // Then
        assertEquals(1, newSession.operations.size)
        assertEquals(0, newSession.currentIndex)
        assertTrue(newSession.canUndo)
        assertFalse(newSession.canRedo)
        assertTrue(newSession.hasChanges)
        assertEquals(1, newSession.getCurrentOperations().size)
    }
    
    @Test
    fun addOperation_multipleOperations_increasesIndex() {
        // Given
        var session = EditSession(photoId = 1L, originalPath = "/test/photo.jpg")
        
        // When
        session = session.addOperation(EditOperation.Crop(CropParams(0, 0, 100, 100)))
        session = session.addOperation(EditOperation.Rotate(90))
        session = session.addOperation(EditOperation.Adjust(AdjustmentParams(brightness = 20f)))
        
        // Then
        assertEquals(3, session.operations.size)
        assertEquals(2, session.currentIndex)
        assertTrue(session.canUndo)
        assertFalse(session.canRedo)
        assertEquals(3, session.getCurrentOperations().size)
    }
    
    @Test
    fun addOperation_afterUndo_clearsRedoHistory() {
        // Given
        var session = EditSession(photoId = 1L, originalPath = "/test/photo.jpg")
        session = session.addOperation(EditOperation.Crop(CropParams(0, 0, 100, 100)))
        session = session.addOperation(EditOperation.Rotate(90))
        session = session.addOperation(EditOperation.Adjust(AdjustmentParams(brightness = 20f)))
        
        // Undo twice (back to crop only)
        session = session.undo()!!
        session = session.undo()!!
        
        // When - add new operation
        session = session.addOperation(EditOperation.ApplyFilter(ImageFilter.GRAYSCALE))
        
        // Then - redo history cleared, new operation added
        assertEquals(2, session.operations.size) // Crop + new filter
        assertEquals(1, session.currentIndex)
        assertFalse(session.canRedo, "Redo history should be cleared")
        assertEquals(
            EditOperation.ApplyFilter(ImageFilter.GRAYSCALE),
            session.operations[1]
        )
    }
    
    // ===== Undo Operations =====
    
    @Test
    fun undo_withOneOperation_movesToNoOperations() {
        // Given
        var session = EditSession(photoId = 1L, originalPath = "/test/photo.jpg")
        session = session.addOperation(EditOperation.Crop(CropParams(0, 0, 100, 100)))
        
        // When
        val newSession = session.undo()
        
        // Then
        assertNotNull(newSession)
        assertEquals(1, newSession.operations.size) // Operations still exist
        assertEquals(-1, newSession.currentIndex) // Index moved back
        assertFalse(newSession.canUndo)
        assertTrue(newSession.canRedo)
        assertEquals(0, newSession.getCurrentOperations().size) // No current operations
    }
    
    @Test
    fun undo_withMultipleOperations_movesBackOneStep() {
        // Given
        var session = EditSession(photoId = 1L, originalPath = "/test/photo.jpg")
        session = session.addOperation(EditOperation.Crop(CropParams(0, 0, 100, 100)))
        session = session.addOperation(EditOperation.Rotate(90))
        session = session.addOperation(EditOperation.Adjust(AdjustmentParams(brightness = 20f)))
        
        // When
        val newSession = session.undo()
        
        // Then
        assertNotNull(newSession)
        assertEquals(3, newSession.operations.size)
        assertEquals(1, newSession.currentIndex)
        assertTrue(newSession.canUndo)
        assertTrue(newSession.canRedo)
        assertEquals(2, newSession.getCurrentOperations().size)
    }
    
    @Test
    fun undo_atBeginning_returnsNull() {
        // Given
        val session = EditSession(photoId = 1L, originalPath = "/test/photo.jpg")
        
        // When
        val newSession = session.undo()
        
        // Then
        assertNull(newSession, "Cannot undo when no operations")
    }
    
    @Test
    fun undo_multipleTimes_reachesBeginning() {
        // Given
        var session = EditSession(photoId = 1L, originalPath = "/test/photo.jpg")
        session = session.addOperation(EditOperation.Crop(CropParams(0, 0, 100, 100)))
        session = session.addOperation(EditOperation.Rotate(90))
        
        // When - undo twice
        session = session.undo()!!
        session = session.undo()!!
        
        // Then
        assertEquals(2, session.operations.size)
        assertEquals(-1, session.currentIndex)
        assertFalse(session.canUndo)
        assertTrue(session.canRedo)
        assertEquals(0, session.getCurrentOperations().size)
    }
    
    // ===== Redo Operations =====
    
    @Test
    fun redo_afterUndo_movesForwardOneStep() {
        // Given
        var session = EditSession(photoId = 1L, originalPath = "/test/photo.jpg")
        session = session.addOperation(EditOperation.Crop(CropParams(0, 0, 100, 100)))
        session = session.addOperation(EditOperation.Rotate(90))
        session = session.undo()!!
        
        // When
        val newSession = session.redo()
        
        // Then
        assertNotNull(newSession)
        assertEquals(2, newSession.operations.size)
        assertEquals(1, newSession.currentIndex)
        assertTrue(newSession.canUndo)
        assertFalse(newSession.canRedo)
        assertEquals(2, newSession.getCurrentOperations().size)
    }
    
    @Test
    fun redo_atEnd_returnsNull() {
        // Given
        var session = EditSession(photoId = 1L, originalPath = "/test/photo.jpg")
        session = session.addOperation(EditOperation.Crop(CropParams(0, 0, 100, 100)))
        
        // When
        val newSession = session.redo()
        
        // Then
        assertNull(newSession, "Cannot redo when at end of operations")
    }
    
    @Test
    fun redo_multipleTimes_reachesEnd() {
        // Given
        var session = EditSession(photoId = 1L, originalPath = "/test/photo.jpg")
        session = session.addOperation(EditOperation.Crop(CropParams(0, 0, 100, 100)))
        session = session.addOperation(EditOperation.Rotate(90))
        session = session.addOperation(EditOperation.Adjust(AdjustmentParams(brightness = 20f)))
        
        // Undo all
        session = session.undo()!!
        session = session.undo()!!
        session = session.undo()!!
        
        // When - redo all
        session = session.redo()!!
        session = session.redo()!!
        session = session.redo()!!
        
        // Then
        assertEquals(3, session.operations.size)
        assertEquals(2, session.currentIndex)
        assertTrue(session.canUndo)
        assertFalse(session.canRedo)
        assertEquals(3, session.getCurrentOperations().size)
    }
    
    // ===== Reset Operations =====
    
    @Test
    fun reset_clearsAllOperations() {
        // Given
        var session = EditSession(photoId = 1L, originalPath = "/test/photo.jpg")
        session = session.addOperation(EditOperation.Crop(CropParams(0, 0, 100, 100)))
        session = session.addOperation(EditOperation.Rotate(90))
        session = session.updatePreview("/test/preview.jpg")
        
        // When
        val newSession = session.reset()
        
        // Then
        assertEquals(0, newSession.operations.size)
        assertEquals(-1, newSession.currentIndex)
        assertFalse(newSession.canUndo)
        assertFalse(newSession.canRedo)
        assertFalse(newSession.hasChanges)
        assertNull(newSession.previewPath)
        assertEquals(0, newSession.getCurrentOperations().size)
    }
    
    // ===== Preview Management =====
    
    @Test
    fun updatePreview_setsPreviewPath() {
        // Given
        val session = EditSession(photoId = 1L, originalPath = "/test/photo.jpg")
        
        // When
        val newSession = session.updatePreview("/test/preview.jpg")
        
        // Then
        assertEquals("/test/preview.jpg", newSession.previewPath)
    }
    
    @Test
    fun updatePreview_doesNotAffectOperations() {
        // Given
        var session = EditSession(photoId = 1L, originalPath = "/test/photo.jpg")
        session = session.addOperation(EditOperation.Crop(CropParams(0, 0, 100, 100)))
        
        // When
        val newSession = session.updatePreview("/test/preview.jpg")
        
        // Then
        assertEquals(1, newSession.operations.size)
        assertEquals(0, newSession.currentIndex)
        assertEquals("/test/preview.jpg", newSession.previewPath)
    }
    
    // ===== getCurrentOperations() Tests =====
    
    @Test
    fun getCurrentOperations_returnsCorrectSubset() {
        // Given
        var session = EditSession(photoId = 1L, originalPath = "/test/photo.jpg")
        val op1 = EditOperation.Crop(CropParams(0, 0, 100, 100))
        val op2 = EditOperation.Rotate(90)
        val op3 = EditOperation.Adjust(AdjustmentParams(brightness = 20f))
        
        session = session.addOperation(op1)
        session = session.addOperation(op2)
        session = session.addOperation(op3)
        
        // Undo once
        session = session.undo()!!
        
        // When
        val currentOps = session.getCurrentOperations()
        
        // Then
        assertEquals(2, currentOps.size)
        assertEquals(op1, currentOps[0])
        assertEquals(op2, currentOps[1])
    }
    
    @Test
    fun getCurrentOperations_emptyWhenNoOperations() {
        // Given
        val session = EditSession(photoId = 1L, originalPath = "/test/photo.jpg")
        
        // When
        val currentOps = session.getCurrentOperations()
        
        // Then
        assertEquals(0, currentOps.size)
    }
    
    @Test
    fun getCurrentOperations_emptyAfterUndoAll() {
        // Given
        var session = EditSession(photoId = 1L, originalPath = "/test/photo.jpg")
        session = session.addOperation(EditOperation.Crop(CropParams(0, 0, 100, 100)))
        session = session.addOperation(EditOperation.Rotate(90))
        session = session.undo()!!
        session = session.undo()!!
        
        // When
        val currentOps = session.getCurrentOperations()
        
        // Then
        assertEquals(0, currentOps.size)
    }
}
