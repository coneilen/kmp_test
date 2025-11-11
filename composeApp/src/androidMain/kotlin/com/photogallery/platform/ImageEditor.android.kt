package com.photogallery.platform

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Paint
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File

/**
 * Android implementation of ImageEditor.
 * Uses Android Canvas/Bitmap APIs for image manipulation.
 */
actual class ImageEditor(private val context: Context) {
    
    /**
     * Crops an image using Android Bitmap APIs.
     * CropParams x, y, width, height are all percentages (0-100) of the image dimensions.
     */
    actual suspend fun crop(sourcePath: String, cropParams: CropParams): EditedImage = 
        withContext(Dispatchers.IO) {
            val sourceBitmap = loadBitmap(sourcePath)
            val sourceWidth = sourceBitmap.width
            val sourceHeight = sourceBitmap.height
            
            println("CROP DEBUG: Source image: ${sourceWidth}x${sourceHeight}")
            println("CROP DEBUG: Crop params: x=${cropParams.x}%, y=${cropParams.y}%, w=${cropParams.width}%, h=${cropParams.height}%")
            
            // Convert percentages to pixels
            val cropX = ((cropParams.x / 100f) * sourceWidth).toInt().coerceIn(0, sourceWidth - 1)
            val cropY = ((cropParams.y / 100f) * sourceHeight).toInt().coerceIn(0, sourceHeight - 1)
            val cropWidth = ((cropParams.width / 100f) * sourceWidth).toInt().coerceIn(1, sourceWidth - cropX)
            val cropHeight = ((cropParams.height / 100f) * sourceHeight).toInt().coerceIn(1, sourceHeight - cropY)
            
            println("CROP DEBUG: Crop pixels: x=$cropX, y=$cropY, w=$cropWidth, h=$cropHeight")
            println("CROP DEBUG: Result will be: ${cropWidth}x${cropHeight}")
            
            val croppedBitmap = Bitmap.createBitmap(
                sourceBitmap,
                cropX,
                cropY,
                cropWidth,
                cropHeight
            )
            
            val bytes = bitmapToBytes(croppedBitmap)
            val tempFile = saveBitmapToTempFile(croppedBitmap)
            
            sourceBitmap.recycle()
            croppedBitmap.recycle()
            
            EditedImage(
                path = tempFile.absolutePath,
                bytes = bytes
            )
        }
    
    /**
     * Rotates an image using Android Matrix APIs.
     */
    actual suspend fun rotate(sourcePath: String, degrees: Int): EditedImage = 
        withContext(Dispatchers.IO) {
            val sourceBitmap = loadBitmap(sourcePath)
            
            val matrix = Matrix().apply {
                postRotate(degrees.toFloat())
            }
            
            val rotatedBitmap = Bitmap.createBitmap(
                sourceBitmap,
                0,
                0,
                sourceBitmap.width,
                sourceBitmap.height,
                matrix,
                true
            )
            
            val bytes = bitmapToBytes(rotatedBitmap)
            val tempFile = saveBitmapToTempFile(rotatedBitmap)
            
            sourceBitmap.recycle()
            rotatedBitmap.recycle()
            
            EditedImage(
                path = tempFile.absolutePath,
                bytes = bytes
            )
        }
    
    /**
     * Applies adjustments (brightness, contrast, saturation) to an image.
     */
    actual suspend fun adjust(sourcePath: String, adjustments: AdjustmentParams): EditedImage = 
        withContext(Dispatchers.IO) {
            val sourceBitmap = loadBitmap(sourcePath)
            
            val adjustedBitmap = Bitmap.createBitmap(
                sourceBitmap.width,
                sourceBitmap.height,
                sourceBitmap.config ?: Bitmap.Config.ARGB_8888
            )
            
            val canvas = Canvas(adjustedBitmap)
            val paint = Paint()
            
            // Create color matrix for adjustments
            val colorMatrix = ColorMatrix()
            
            // Saturation: 0 = grayscale, 1 = original, >1 = more saturated
            val saturationValue = 1f + (adjustments.saturation / 100f)
            colorMatrix.setSaturation(saturationValue.coerceIn(0f, 2f))
            
            // Brightness and contrast adjustments
            val brightnessValue = adjustments.brightness / 100f
            val contrastValue = 1f + (adjustments.contrast / 100f)
            
            val brightnessMatrix = ColorMatrix(
                floatArrayOf(
                    contrastValue, 0f, 0f, 0f, brightnessValue * 255,
                    0f, contrastValue, 0f, 0f, brightnessValue * 255,
                    0f, 0f, contrastValue, 0f, brightnessValue * 255,
                    0f, 0f, 0f, 1f, 0f
                )
            )
            
            colorMatrix.postConcat(brightnessMatrix)
            paint.colorFilter = ColorMatrixColorFilter(colorMatrix)
            
            canvas.drawBitmap(sourceBitmap, 0f, 0f, paint)
            
            val bytes = bitmapToBytes(adjustedBitmap)
            val tempFile = saveBitmapToTempFile(adjustedBitmap)
            
            sourceBitmap.recycle()
            adjustedBitmap.recycle()
            
            EditedImage(
                path = tempFile.absolutePath,
                bytes = bytes
            )
        }
    
    /**
     * Applies a filter to an image.
     */
    actual suspend fun applyFilter(sourcePath: String, filter: ImageFilter): EditedImage = 
        withContext(Dispatchers.IO) {
            val sourceBitmap = loadBitmap(sourcePath)
            
            val filteredBitmap = Bitmap.createBitmap(
                sourceBitmap.width,
                sourceBitmap.height,
                sourceBitmap.config ?: Bitmap.Config.ARGB_8888
            )
            
            val canvas = Canvas(filteredBitmap)
            val paint = Paint()
            
            when (filter) {
                ImageFilter.NONE -> {
                    canvas.drawBitmap(sourceBitmap, 0f, 0f, paint)
                }
                ImageFilter.GRAYSCALE -> {
                    val colorMatrix = ColorMatrix()
                    colorMatrix.setSaturation(0f)
                    paint.colorFilter = ColorMatrixColorFilter(colorMatrix)
                    canvas.drawBitmap(sourceBitmap, 0f, 0f, paint)
                }
                ImageFilter.SEPIA -> {
                    val sepiaMatrix = ColorMatrix(
                        floatArrayOf(
                            0.393f, 0.769f, 0.189f, 0f, 0f,
                            0.349f, 0.686f, 0.168f, 0f, 0f,
                            0.272f, 0.534f, 0.131f, 0f, 0f,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                    paint.colorFilter = ColorMatrixColorFilter(sepiaMatrix)
                    canvas.drawBitmap(sourceBitmap, 0f, 0f, paint)
                }
                ImageFilter.VINTAGE -> {
                    val vintageMatrix = ColorMatrix(
                        floatArrayOf(
                            0.6f, 0.3f, 0.1f, 0f, 40f,
                            0.2f, 0.7f, 0.1f, 0f, 40f,
                            0.2f, 0.3f, 0.5f, 0f, 40f,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                    paint.colorFilter = ColorMatrixColorFilter(vintageMatrix)
                    canvas.drawBitmap(sourceBitmap, 0f, 0f, paint)
                }
                ImageFilter.COOL -> {
                    val coolMatrix = ColorMatrix(
                        floatArrayOf(
                            0.9f, 0f, 0f, 0f, 0f,
                            0f, 0.9f, 0f, 0f, 0f,
                            0f, 0f, 1.1f, 0f, 20f,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                    paint.colorFilter = ColorMatrixColorFilter(coolMatrix)
                    canvas.drawBitmap(sourceBitmap, 0f, 0f, paint)
                }
                ImageFilter.WARM -> {
                    val warmMatrix = ColorMatrix(
                        floatArrayOf(
                            1.1f, 0f, 0f, 0f, 20f,
                            0f, 1.05f, 0f, 0f, 10f,
                            0f, 0f, 0.9f, 0f, 0f,
                            0f, 0f, 0f, 1f, 0f
                        )
                    )
                    paint.colorFilter = ColorMatrixColorFilter(warmMatrix)
                    canvas.drawBitmap(sourceBitmap, 0f, 0f, paint)
                }
            }
            
            val bytes = bitmapToBytes(filteredBitmap)
            val tempFile = saveBitmapToTempFile(filteredBitmap)
            
            sourceBitmap.recycle()
            filteredBitmap.recycle()
            
            EditedImage(
                path = tempFile.absolutePath,
                bytes = bytes
            )
        }
    
    /**
     * Saves an edited image to permanent storage with quality control.
     */
    actual suspend fun saveEditedImage(
        sourcePath: String,
        destinationPath: String,
        quality: Int
    ): EditedImage = withContext(Dispatchers.IO) {
        val sourceBitmap = loadBitmap(sourcePath)
        
        // Ensure quality is in valid range
        val validQuality = quality.coerceIn(50, 100)
        
        // Save to destination file
        val destinationFile = File(destinationPath)
        destinationFile.parentFile?.mkdirs() // Create directories if needed
        
        destinationFile.outputStream().use { outputStream ->
            sourceBitmap.compress(Bitmap.CompressFormat.JPEG, validQuality, outputStream)
        }
        
        // Read back the bytes
        val bytes = destinationFile.readBytes()
        
        sourceBitmap.recycle()
        
        EditedImage(
            path = destinationFile.absolutePath,
            bytes = bytes
        )
    }
    
    /**
     * Loads a bitmap from a file path or content URI.
     * Automatically applies EXIF orientation correction.
     */
    private fun loadBitmap(path: String): Bitmap {
        val originalBitmap = when {
            path.startsWith("content://") -> {
                val uri = Uri.parse(path)
                context.contentResolver.openInputStream(uri)?.use { inputStream ->
                    BitmapFactory.decodeStream(inputStream)
                } ?: throw IllegalArgumentException("Could not load bitmap from URI: $path")
            }
            else -> {
                val file = File(path)
                if (!file.exists()) {
                    throw IllegalArgumentException("File not found: $path")
                }
                BitmapFactory.decodeFile(file.absolutePath)
                    ?: throw IllegalArgumentException("Could not decode bitmap from file: $path")
            }
        }
        
        // Read EXIF orientation and apply correction
        val orientation = getExifOrientation(path)
        return applyExifOrientation(originalBitmap, orientation)
    }
    
    /**
     * Reads EXIF orientation from a file.
     */
    private fun getExifOrientation(path: String): Int {
        return try {
            when {
                path.startsWith("content://") -> {
                    val uri = Uri.parse(path)
                    context.contentResolver.openInputStream(uri)?.use { inputStream ->
                        ExifInterface(inputStream).getAttributeInt(
                            ExifInterface.TAG_ORIENTATION,
                            ExifInterface.ORIENTATION_NORMAL
                        )
                    } ?: ExifInterface.ORIENTATION_NORMAL
                }
                else -> {
                    val file = File(path)
                    if (file.exists()) {
                        ExifInterface(file.absolutePath).getAttributeInt(
                            ExifInterface.TAG_ORIENTATION,
                            ExifInterface.ORIENTATION_NORMAL
                        )
                    } else {
                        ExifInterface.ORIENTATION_NORMAL
                    }
                }
            }
        } catch (e: Exception) {
            ExifInterface.ORIENTATION_NORMAL
        }
    }
    
    /**
     * Applies EXIF orientation transformation to a bitmap.
     */
    private fun applyExifOrientation(bitmap: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        
        when (orientation) {
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> {
                matrix.setScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_180 -> {
                matrix.setRotate(180f)
            }
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> {
                matrix.setRotate(180f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.setRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_90 -> {
                matrix.setRotate(90f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.setRotate(-90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_270 -> {
                matrix.setRotate(-90f)
            }
            ExifInterface.ORIENTATION_NORMAL -> {
                return bitmap // No transformation needed
            }
            else -> {
                return bitmap // Unknown orientation, return as-is
            }
        }
        
        val correctedBitmap = Bitmap.createBitmap(
            bitmap,
            0,
            0,
            bitmap.width,
            bitmap.height,
            matrix,
            true
        )
        
        // Recycle the original if it's different from the corrected one
        if (correctedBitmap != bitmap) {
            bitmap.recycle()
        }
        
        return correctedBitmap
    }
    
    /**
     * Converts a bitmap to JPEG bytes.
     */
    private fun bitmapToBytes(bitmap: Bitmap, quality: Int = 90): ByteArray {
        val outputStream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, quality, outputStream)
        return outputStream.toByteArray()
    }
    
    /**
     * Saves a bitmap to a temporary file for preview purposes.
     */
    private fun saveBitmapToTempFile(bitmap: Bitmap): File {
        val tempDir = File(context.cacheDir, "photo_editor_previews")
        tempDir.mkdirs()
        
        val tempFile = File.createTempFile("preview_", ".jpg", tempDir)
        tempFile.outputStream().use { outputStream ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, outputStream)
        }
        
        return tempFile
    }
}
