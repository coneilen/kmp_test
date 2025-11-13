package com.photogallery.presentation.editor

import com.photogallery.domain.repository.PhotoRepository
import com.photogallery.domain.edit.EditOperation
import com.photogallery.domain.edit.EditSession
import com.photogallery.domain.edit.IImageEditor
import com.photogallery.domain.model.Photo
import com.photogallery.platform.AdjustmentParams
import com.photogallery.platform.CropParams
import com.photogallery.platform.EditedImage
import com.photogallery.platform.ImageFilter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class PhotoEditorViewModelTest {
    
    private val testDispatcher = UnconfinedTestDispatcher()
    private lateinit var mockPhotoRepository: MockPhotoRepository
    private lateinit var mockImageEditor: MockImageEditorImpl
    private lateinit var viewModel: PhotoEditorViewModel
    
    private val testPhoto = Photo(
        id = 1L,
        path = "/storage/photos/test.jpg",
        fileName = "test.jpg",
        dateTaken = System.currentTimeMillis(),
        dateModified = System.currentTimeMillis(),
        fileSize = 1024000L,
        width = 1920,
        height = 1080,
        mimeType = "image/jpeg",
        isFavorite = false
    )
    
    @BeforeTest
    fun setup() {
        Dispatchers.setMain(testDispatcher)
        mockPhotoRepository = MockPhotoRepository()
        mockImageEditor = MockImageEditorImpl()
        mockPhotoRepository.photos[testPhoto.id] = testPhoto
    }
    
    @AfterTest
    fun tearDown() {
        Dispatchers.resetMain()
    }
    
    private fun createViewModel(photoId: Long = testPhoto.id): PhotoEditorViewModel {
        return PhotoEditorViewModel(
            photoId = photoId,
            photoRepository = mockPhotoRepository,
            imageEditor = mockImageEditor
        )
    }
    
    // ==================== Initialization & Loading Tests ====================
    
    @Test
    fun `initial state is Loading`() = runTest {
        viewModel = createViewModel()
        val state = viewModel.uiState.first()
        assertIs<PhotoEditorUiState.Loading>(state)
    }
    
    @Test
    fun `loadPhoto successfully transitions to Editing state`() = runTest {
        viewModel = createViewModel()
        viewModel.loadPhoto()
        
        val state = viewModel.uiState.first()
        assertIs<PhotoEditorUiState.Editing>(state)
        assertEquals(testPhoto, state.photo)
        assertNotNull(state.session)
        assertEquals(testPhoto.id, state.session.photoId)
        assertEquals(testPhoto.path, state.session.originalPath)
        assertTrue(state.session.operations.isEmpty())
    }
    
    @Test
    fun `loadPhoto with non-existent photo shows Error`() = runTest {
        viewModel = createViewModel(photoId = 999L)
        viewModel.loadPhoto()
        
        val state = viewModel.uiState.first()
        assertIs<PhotoEditorUiState.Error>(state)
        assertTrue(state.message.contains("not found", ignoreCase = true))
    }
    
    @Test
    fun `Editing state contains preview path`() = runTest {
        viewModel = createViewModel()
        viewModel.loadPhoto()
        
        val state = viewModel.uiState.first() as PhotoEditorUiState.Editing
        assertNotNull(state.previewPath)
        assertEquals(testPhoto.path, state.previewPath) // Initially same as original
    }
    
    // ==================== Apply Operations Tests ====================
    
    @Test
    fun `applyOperation adds crop operation to session`() = runTest {
        viewModel = createViewModel()
        viewModel.loadPhoto()
        
        val cropParams = CropParams(x = 100, y = 100, width = 500, height = 500)
        viewModel.applyOperation(EditOperation.Crop(cropParams))
        
        val state = viewModel.uiState.first() as PhotoEditorUiState.Editing
        assertEquals(1, state.session.operations.size)
        assertIs<EditOperation.Crop>(state.session.operations[0])
        assertTrue(state.session.hasChanges)
    }
    
    @Test
    fun `applyOperation adds rotate operation to session`() = runTest {
        viewModel = createViewModel()
        viewModel.loadPhoto()
        
        viewModel.applyOperation(EditOperation.Rotate(90))
        
        val state = viewModel.uiState.first() as PhotoEditorUiState.Editing
        assertEquals(1, state.session.operations.size)
        val operation = state.session.operations[0] as EditOperation.Rotate
        assertEquals(90, operation.degrees)
    }
    
    @Test
    fun `applyOperation chains multiple operations correctly`() = runTest {
        viewModel = createViewModel()
        viewModel.loadPhoto()
        
        viewModel.applyOperation(EditOperation.Rotate(90))
        viewModel.applyOperation(EditOperation.Adjust(AdjustmentParams(brightness = 0.2f)))
        viewModel.applyOperation(EditOperation.ApplyFilter(ImageFilter.GRAYSCALE))
        
        val state = viewModel.uiState.first() as PhotoEditorUiState.Editing
        assertEquals(3, state.session.operations.size)
        assertIs<EditOperation.Rotate>(state.session.operations[0])
        assertIs<EditOperation.Adjust>(state.session.operations[1])
        assertIs<EditOperation.ApplyFilter>(state.session.operations[2])
    }
    
    @Test
    fun `applyOperation updates preview path`() = runTest {
        viewModel = createViewModel()
        viewModel.loadPhoto()
        
        mockImageEditor.shouldReturnPreviewPath = "/cache/preview_1.jpg"
        viewModel.applyOperation(EditOperation.Rotate(90))
        
        val newState = viewModel.uiState.first() as PhotoEditorUiState.Editing
        assertNotNull(newState.previewPath)
        assertEquals("/cache/preview_1.jpg", newState.previewPath)
    }
    
    @Test
    fun `applyOperation handles image editor errors gracefully`() = runTest {
        viewModel = createViewModel()
        viewModel.loadPhoto()
        
        // Get initial editing state
        val initialState = viewModel.uiState.first() as PhotoEditorUiState.Editing
        
        // Now make it fail
        mockImageEditor.shouldFail = true
        viewModel.applyOperation(EditOperation.Rotate(90))
        
        val state = viewModel.uiState.first()
        assertIs<PhotoEditorUiState.Error>(state)
        assertTrue(state.message.contains("Failed", ignoreCase = true))
    }
    
    // ==================== Undo/Redo Tests ====================
    
    @Test
    fun `undo reverts last operation`() = runTest {
        viewModel = createViewModel()
        viewModel.loadPhoto()
        
        // Apply different types of operations so they don't replace each other
        viewModel.applyOperation(EditOperation.Rotate(90))
        val afterFirst = viewModel.uiState.first() as PhotoEditorUiState.Editing
        assertEquals(1, afterFirst.session.operations.size)
        
        viewModel.applyOperation(EditOperation.Adjust(AdjustmentParams(brightness = 0.2f)))
        val afterSecond = viewModel.uiState.first() as PhotoEditorUiState.Editing
        assertEquals(2, afterSecond.session.operations.size)
        
        // Now undo
        viewModel.undo()
        
        val state = viewModel.uiState.first() as PhotoEditorUiState.Editing
        assertEquals(1, state.session.getCurrentOperations().size)
        assertTrue(state.session.canRedo)
    }
    
    @Test
    fun `undo when no operations does nothing`() = runTest {
        viewModel = createViewModel()
        viewModel.loadPhoto()
        
        val beforeState = viewModel.uiState.first() as PhotoEditorUiState.Editing
        viewModel.undo()
        val afterState = viewModel.uiState.first() as PhotoEditorUiState.Editing
        
        assertEquals(beforeState.session, afterState.session)
        assertFalse(afterState.session.canUndo)
    }
    
    @Test
    fun `redo reapplies undone operation`() = runTest {
        viewModel = createViewModel()
        viewModel.loadPhoto()
        
        viewModel.applyOperation(EditOperation.Rotate(90))
        viewModel.undo()
        viewModel.redo()
        
        val state = viewModel.uiState.first() as PhotoEditorUiState.Editing
        assertEquals(1, state.session.getCurrentOperations().size)
        assertTrue(state.session.canUndo)
        assertFalse(state.session.canRedo)
    }
    
    @Test
    fun `redo when nothing to redo does nothing`() = runTest {
        viewModel = createViewModel()
        viewModel.loadPhoto()
        
        viewModel.applyOperation(EditOperation.Rotate(90))
        
        val beforeState = viewModel.uiState.first() as PhotoEditorUiState.Editing
        viewModel.redo()
        val afterState = viewModel.uiState.first() as PhotoEditorUiState.Editing
        
        assertEquals(beforeState.session, afterState.session)
        assertFalse(afterState.session.canRedo)
    }
    
    // ==================== Save Functionality Tests ====================
    
    @Test
    fun `save successfully completes with new file`() = runTest {
        viewModel = createViewModel()
        viewModel.loadPhoto()
        viewModel.applyOperation(EditOperation.Rotate(90))
        
        mockImageEditor.shouldReturnSavedPath = "/storage/photos/test_edited.jpg"
        viewModel.save(replaceOriginal = false)
        
        val state = viewModel.uiState.first()
        assertIs<PhotoEditorUiState.Saved>(state)
        assertEquals("/storage/photos/test_edited.jpg", state.savedPath)
        assertFalse(state.replacedOriginal)
    }
    
    @Test
    fun `save with replaceOriginal flag set to true`() = runTest {
        viewModel = createViewModel()
        viewModel.loadPhoto()
        viewModel.applyOperation(EditOperation.Rotate(90))
        
        mockImageEditor.shouldReturnSavedPath = testPhoto.path
        viewModel.save(replaceOriginal = true)
        
        val state = viewModel.uiState.first()
        assertIs<PhotoEditorUiState.Saved>(state)
        assertTrue(state.replacedOriginal)
    }
    
    @Test
    fun `save handles errors gracefully`() = runTest {
        viewModel = createViewModel()
        viewModel.loadPhoto()
        viewModel.applyOperation(EditOperation.Rotate(90))
        
        mockImageEditor.shouldFail = true
        viewModel.save(replaceOriginal = false)
        
        val state = viewModel.uiState.first()
        assertIs<PhotoEditorUiState.Error>(state)
        assertTrue(state.message.contains("save", ignoreCase = true))
    }
    
    @Test
    fun `save with no changes does nothing`() = runTest {
        viewModel = createViewModel()
        viewModel.loadPhoto()
        
        val beforeState = viewModel.uiState.first() as PhotoEditorUiState.Editing
        viewModel.save(replaceOriginal = false)
        val afterState = viewModel.uiState.first()
        
        // Should remain in Editing state since no changes
        assertIs<PhotoEditorUiState.Editing>(afterState)
        assertEquals(beforeState, afterState)
    }
    
    // ==================== State Management Tests ====================
    
    @Test
    fun `canUndo reflects session state`() = runTest {
        viewModel = createViewModel()
        viewModel.loadPhoto()
        
        var state = viewModel.uiState.first() as PhotoEditorUiState.Editing
        assertFalse(state.session.canUndo)
        
        viewModel.applyOperation(EditOperation.Rotate(90))
        state = viewModel.uiState.first() as PhotoEditorUiState.Editing
        assertTrue(state.session.canUndo)
    }
    
    @Test
    fun `canRedo reflects session state`() = runTest {
        viewModel = createViewModel()
        viewModel.loadPhoto()
        viewModel.applyOperation(EditOperation.Rotate(90))
        
        var state = viewModel.uiState.first() as PhotoEditorUiState.Editing
        assertFalse(state.session.canRedo)
        
        viewModel.undo()
        state = viewModel.uiState.first() as PhotoEditorUiState.Editing
        assertTrue(state.session.canRedo)
    }
    
    @Test
    fun `hasChanges tracks modifications`() = runTest {
        viewModel = createViewModel()
        viewModel.loadPhoto()
        
        var state = viewModel.uiState.first() as PhotoEditorUiState.Editing
        assertFalse(state.session.hasChanges)
        
        viewModel.applyOperation(EditOperation.Rotate(90))
        state = viewModel.uiState.first() as PhotoEditorUiState.Editing
        assertTrue(state.session.hasChanges)
    }
    
    @Test
    fun `reset clears all operations`() = runTest {
        viewModel = createViewModel()
        viewModel.loadPhoto()
        
        viewModel.applyOperation(EditOperation.Rotate(90))
        viewModel.applyOperation(EditOperation.Adjust(AdjustmentParams(brightness = 0.2f)))
        
        viewModel.reset()
        
        val state = viewModel.uiState.first() as PhotoEditorUiState.Editing
        assertTrue(state.session.operations.isEmpty())
        assertFalse(state.session.hasChanges)
        assertFalse(state.session.canUndo)
        assertFalse(state.session.canRedo)
    }
    
    // ==================== Save Workflow Tests ====================
    
    @Test
    fun `saveAsNew creates new photo in database`() = runTest {
        viewModel = createViewModel()
        viewModel.loadPhoto()
        
        // Apply an operation to have changes
        viewModel.applyOperation(EditOperation.Rotate(90))
        
        // Save as new
        mockImageEditor.shouldReturnSavedPath = "/storage/photos/test_edited.jpg"
        viewModel.saveAsNew(quality = 90)
        
        val state = viewModel.uiState.first() as PhotoEditorUiState.Saved
        assertEquals("/storage/photos/test_edited.jpg", state.savedPath)
        assertFalse(state.replacedOriginal)
        
        // Verify new photo was inserted
        val insertedPhoto = mockPhotoRepository.lastInsertedPhoto
        assertNotNull(insertedPhoto)
        assertEquals("/storage/photos/test_edited.jpg", insertedPhoto.path)
        assertEquals("test_edited.jpg", insertedPhoto.fileName)
    }
    
    @Test
    fun `replaceOriginal updates existing photo in database`() = runTest {
        viewModel = createViewModel()
        viewModel.loadPhoto()
        
        // Apply an operation to have changes
        viewModel.applyOperation(EditOperation.Rotate(90))
        
        // Replace original
        mockImageEditor.shouldReturnSavedPath = "/storage/photos/test.jpg"
        viewModel.replaceOriginal(quality = 90)
        
        val state = viewModel.uiState.first() as PhotoEditorUiState.Saved
        assertEquals("/storage/photos/test.jpg", state.savedPath)
        assertTrue(state.replacedOriginal)
        
        // Verify photo was updated
        assertTrue(mockPhotoRepository.wasPhotoUpdated)
        val updatedPhoto = mockPhotoRepository.lastUpdatedPhoto
        assertNotNull(updatedPhoto)
        assertEquals(testPhoto.id, updatedPhoto.id)
        assertEquals("/storage/photos/test.jpg", updatedPhoto.path)
    }
    
    @Test
    fun `save methods do nothing when no changes`() = runTest {
        viewModel = createViewModel()
        viewModel.loadPhoto()
        
        // Don't apply any operations
        
        viewModel.saveAsNew(quality = 90)
        
        // Should still be in Editing state
        val state = viewModel.uiState.first()
        assertIs<PhotoEditorUiState.Editing>(state)
        
        // No photo should be inserted
        assertNull(mockPhotoRepository.lastInsertedPhoto)
    }
    
    @Test
    fun `saveAsNew handles errors gracefully`() = runTest {
        viewModel = createViewModel()
        viewModel.loadPhoto()
        
        viewModel.applyOperation(EditOperation.Rotate(90))
        
        // Make save fail
        mockImageEditor.shouldFail = true
        
        viewModel.saveAsNew(quality = 90)
        
        val state = viewModel.uiState.first() as PhotoEditorUiState.Error
        assertTrue(state.message.contains("Failed to save"))
    }
    
    @Test
    fun `showSaveDialog updates state`() = runTest {
        viewModel = createViewModel()
        viewModel.loadPhoto()
        
        viewModel.applyOperation(EditOperation.Rotate(90))
        
        viewModel.showSaveDialog()
        
        val state = viewModel.uiState.first() as PhotoEditorUiState.Editing
        assertTrue(state.showSaveDialog)
    }
    
    @Test
    fun `dismissSaveDialog updates state`() = runTest {
        viewModel = createViewModel()
        viewModel.loadPhoto()
        
        viewModel.applyOperation(EditOperation.Rotate(90))
        viewModel.showSaveDialog()
        
        viewModel.dismissSaveDialog()
        
        val state = viewModel.uiState.first() as PhotoEditorUiState.Editing
        assertFalse(state.showSaveDialog)
    }
    
    // ==================== Mock Implementations ====================
    
    private class MockPhotoRepository : PhotoRepository {
        val photos = mutableMapOf<Long, Photo>()
        var lastInsertedPhoto: Photo? = null
        var lastUpdatedPhoto: Photo? = null
        var wasPhotoUpdated = false
        
        override suspend fun getPhotoById(id: Long): Photo? = photos[id]
        
        override suspend fun insertPhoto(photo: Photo): Long {
            lastInsertedPhoto = photo
            photos[photo.id] = photo
            return photo.id
        }
        
        override suspend fun updatePhoto(photo: Photo) {
            lastUpdatedPhoto = photo
            wasPhotoUpdated = true
            photos[photo.id] = photo
        }
        
        // Other methods not needed for these tests
        override suspend fun getAllPhotos(): List<Photo> = emptyList()
        override suspend fun getPhotos(limit: Int, offset: Int, sortBy: com.photogallery.domain.repository.SortBy): List<Photo> = emptyList()
        override suspend fun deletePhoto(id: Long) {}
        override fun observePhotos(): kotlinx.coroutines.flow.Flow<List<Photo>> = kotlinx.coroutines.flow.flowOf(emptyList())
        override suspend fun searchPhotos(query: String, limit: Int, offset: Int): List<Photo> = emptyList()
        override suspend fun filterByDate(startDate: Long?, endDate: Long?, limit: Int, offset: Int): List<Photo> = emptyList()
        override suspend fun filterByCamera(cameraModel: String, limit: Int, offset: Int): List<Photo> = emptyList()
        override suspend fun filterByTags(tagIds: List<Long>, limit: Int, offset: Int): List<Photo> = emptyList()
        override suspend fun getCameraModels(): List<String> = emptyList()
        override suspend fun getFavoritePhotos(): List<Photo> = emptyList()
        override suspend fun toggleFavorite(photoId: Long) {}
        override suspend fun insertPhotoMetadata(metadata: com.photogallery.domain.model.PhotoMetadata) {}
        override suspend fun getPhotoMetadata(photoId: Long): com.photogallery.domain.model.PhotoMetadata? = null
    override suspend fun recreateFtsTable() {}
    override suspend fun rebuildFtsIndex() {}
    override suspend fun getPhotosNeedingGeolocation(limit: Int): List<Photo> = emptyList()
    override suspend fun getPhotosNeedingAITags(limit: Int): List<Photo> = emptyList()
    override suspend fun markPhotoAsAITagged(photoId: Long): Result<Unit> = Result.success(Unit)
    override suspend fun countPhotosNeedingAITags(): Long = 0L
    }
    
    private class MockImageEditorImpl : IImageEditor {
        var shouldFail = false
        var shouldReturnPreviewPath: String? = null
        var shouldReturnSavedPath: String? = null
        
        override suspend fun crop(sourcePath: String, cropParams: CropParams): EditedImage {
            if (shouldFail) throw Exception("Crop failed")
            val path = shouldReturnPreviewPath ?: "/cache/cropped.jpg"
            return EditedImage(path, ByteArray(0))
        }
        
        override suspend fun rotate(sourcePath: String, degrees: Int): EditedImage {
            if (shouldFail) throw Exception("Rotate failed")
            val path = shouldReturnPreviewPath ?: shouldReturnSavedPath ?: "/cache/rotated.jpg"
            return EditedImage(path, ByteArray(0))
        }
        
        override suspend fun adjust(sourcePath: String, adjustments: AdjustmentParams): EditedImage {
            if (shouldFail) throw Exception("Adjust failed")
            val path = shouldReturnPreviewPath ?: "/cache/adjusted.jpg"
            return EditedImage(path, ByteArray(0))
        }
        
        override suspend fun applyFilter(sourcePath: String, filter: ImageFilter): EditedImage {
            if (shouldFail) throw Exception("Filter failed")
            val path = shouldReturnPreviewPath ?: "/cache/filtered.jpg"
            return EditedImage(path, ByteArray(0))
        }
        
        override suspend fun saveEditedImage(sourcePath: String, destinationPath: String, quality: Int): EditedImage {
            if (shouldFail) throw Exception("Save failed")
            val path = shouldReturnSavedPath ?: destinationPath
            return EditedImage(path, ByteArray(0))
        }
    }
}
