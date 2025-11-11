package com.photogallery.domain.edit

import com.photogallery.platform.AdjustmentParams
import com.photogallery.platform.CropParams
import com.photogallery.platform.EditedImage
import com.photogallery.platform.ImageEditor
import com.photogallery.platform.ImageFilter

/**
 * Interface wrapper for ImageEditor to enable testing.
 * Delegates all calls to the actual ImageEditor implementation.
 */
interface IImageEditor {
    suspend fun crop(sourcePath: String, cropParams: CropParams): EditedImage
    suspend fun rotate(sourcePath: String, degrees: Int): EditedImage
    suspend fun adjust(sourcePath: String, adjustments: AdjustmentParams): EditedImage
    suspend fun applyFilter(sourcePath: String, filter: ImageFilter): EditedImage
    
    /**
     * Save an edited image to permanent storage with quality control.
     * @param sourcePath Path to the temporary edited image
     * @param destinationPath Path where the image should be saved
     * @param quality JPEG quality (50-100)
     * @return EditedImage with final saved path and bytes
     */
    suspend fun saveEditedImage(sourcePath: String, destinationPath: String, quality: Int): EditedImage
}

/**
 * Default implementation that delegates to the platform ImageEditor.
 */
class ImageEditorWrapper(private val imageEditor: ImageEditor) : IImageEditor {
    override suspend fun crop(sourcePath: String, cropParams: CropParams): EditedImage {
        return imageEditor.crop(sourcePath, cropParams)
    }
    
    override suspend fun rotate(sourcePath: String, degrees: Int): EditedImage {
        return imageEditor.rotate(sourcePath, degrees)
    }
    
    override suspend fun adjust(sourcePath: String, adjustments: AdjustmentParams): EditedImage {
        return imageEditor.adjust(sourcePath, adjustments)
    }
    
    override suspend fun applyFilter(sourcePath: String, filter: ImageFilter): EditedImage {
        return imageEditor.applyFilter(sourcePath, filter)
    }
    
    override suspend fun saveEditedImage(sourcePath: String, destinationPath: String, quality: Int): EditedImage {
        return imageEditor.saveEditedImage(sourcePath, destinationPath, quality)
    }
}
