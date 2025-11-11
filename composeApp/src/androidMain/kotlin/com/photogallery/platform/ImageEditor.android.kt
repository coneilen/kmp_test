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
     */
    actual suspend fun crop(sourcePath: String, cropParams: CropParams): EditedImage = 
        withContext(Dispatchers.IO) {
            val sourceBitmap = loadBitmap(sourcePath)
            
            val croppedBitmap = Bitmap.createBitmap(
                sourceBitmap,
                cropParams.x.coerceIn(0, sourceBitmap.width),
                cropParams.y.coerceIn(0, sourceBitmap.height),
                cropParams.width.coerceAtMost(sourceBitmap.width - cropParams.x),
                cropParams.height.coerceAtMost(sourceBitmap.height - cropParams.y)
            )
            
            val bytes = bitmapToBytes(croppedBitmap)
            sourceBitmap.recycle()
            croppedBitmap.recycle()
            
            EditedImage(
                path = sourcePath,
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
            sourceBitmap.recycle()
            rotatedBitmap.recycle()
            
            EditedImage(
                path = sourcePath,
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
            sourceBitmap.recycle()
            adjustedBitmap.recycle()
            
            EditedImage(
                path = sourcePath,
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
            sourceBitmap.recycle()
            filteredBitmap.recycle()
            
            EditedImage(
                path = sourcePath,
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
     */
    private fun loadBitmap(path: String): Bitmap {
        return when {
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
    }
    
    /**
     * Converts a bitmap to JPEG bytes.
     */
    private fun bitmapToBytes(bitmap: Bitmap, quality: Int = 90): ByteArray {
        val outputStream = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, quality, outputStream)
        return outputStream.toByteArray()
    }
}
