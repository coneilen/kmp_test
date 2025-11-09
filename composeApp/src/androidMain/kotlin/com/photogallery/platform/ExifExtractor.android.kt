package com.photogallery.platform

import android.content.Context
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException

/**
 * Android implementation of ExifExtractor.
 * Uses AndroidX ExifInterface library for EXIF extraction.
 */
actual class ExifExtractor(private val context: Context) {
    
    /**
     * Extracts EXIF metadata from a photo using AndroidX ExifInterface.
     */
    actual suspend fun extractMetadata(path: String): ExifMetadata = withContext(Dispatchers.IO) {
        try {
            val exif = when {
                path.startsWith("content://") -> {
                    val uri = Uri.parse(path)
                    context.contentResolver.openInputStream(uri)?.use { inputStream ->
                        ExifInterface(inputStream)
                    } ?: return@withContext ExifMetadata()
                }
                else -> {
                    val file = File(path)
                    if (!file.exists()) {
                        return@withContext ExifMetadata()
                    }
                    ExifInterface(file.absolutePath)
                }
            }
            
            ExifMetadata(
                cameraModel = exif.getAttribute(ExifInterface.TAG_MODEL),
                cameraMake = exif.getAttribute(ExifInterface.TAG_MAKE),
                lensModel = exif.getAttribute(ExifInterface.TAG_LENS_MODEL),
                focalLength = exif.getAttribute(ExifInterface.TAG_FOCAL_LENGTH)?.let { 
                    "${it}mm" 
                },
                aperture = exif.getAttribute(ExifInterface.TAG_F_NUMBER)?.let { 
                    "f/$it" 
                },
                iso = exif.getAttribute(ExifInterface.TAG_ISO_SPEED_RATINGS)?.toIntOrNull(),
                exposureTime = exif.getAttribute(ExifInterface.TAG_EXPOSURE_TIME),
                flash = exif.getAttribute(ExifInterface.TAG_FLASH)?.let { 
                    it.toIntOrNull()?.let { flashValue -> flashValue != 0 } 
                },
                gpsLatitude = exif.latLong?.get(0),
                gpsLongitude = exif.latLong?.get(1),
                gpsAltitude = exif.getAltitude(0.0).takeIf { it != 0.0 },
                orientation = exif.getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            )
        } catch (e: IOException) {
            // Return empty metadata if extraction fails
            ExifMetadata()
        } catch (e: Exception) {
            // Return empty metadata for any other errors
            ExifMetadata()
        }
    }
}
