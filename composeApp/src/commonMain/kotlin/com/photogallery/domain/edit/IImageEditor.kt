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
}
