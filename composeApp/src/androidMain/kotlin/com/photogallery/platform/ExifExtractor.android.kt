package com.photogallery.platform

import android.content.Context
import android.net.Uri
import androidx.exifinterface.media.ExifInterface as AndroidExifInterface
import com.drew.imaging.ImageMetadataReader
import com.drew.metadata.exif.ExifSubIFDDirectory
import com.drew.metadata.exif.GpsDirectory
import com.drew.metadata.jpeg.JpegDirectory
import com.photogallery.platform.ExifMetadata
import com.photogallery.platform.IExifExtractor
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Android-specific implementation of the EXIF metadata extractor.
 */
actual class ExifExtractor actual constructor(private val platformContext: PlatformContext) : IExifExtractor {
    /**
     * Extracts EXIF metadata from a photo on Android.
     * @param path The file path of the photo
     * @return ExifMetadata with extracted information
     * @throws IOException if the file cannot be read
     */
    actual override suspend fun extractMetadata(path: String): ExifMetadata {
        return withContext(Dispatchers.IO) {
            try {
                // Determine if this is a content URI or file path
                val isContentUri = path.startsWith("content://")
                
                if (isContentUri) {
                    println("EXIF: Reading from content URI: $path")
                } else {
                    println("EXIF: Reading from file path: $path")
                }
                
                val file = if (!isContentUri) File(path) else null
                if (file != null && !file.exists()) {
                    println("EXIF: File does not exist: $path")
                    return@withContext ExifMetadata()
                }
                
                // Try Android's ExifInterface first for GPS data
                var gpsLat: Double? = null
                var gpsLong: Double? = null
                var gpsAlt: Double? = null
                
                try {
                    // ExifInterface can handle both file paths and content URIs (via InputStream)
                    val androidExif = if (isContentUri) {
                        // For content URI, request ORIGINAL file access (Android 11+)
                        val context = platformContext.getContext() as android.content.Context
                        val originalUri = try {
                            // MediaStore.setRequireOriginal() modifies URI to access original unmodified file
                            android.provider.MediaStore.setRequireOriginal(Uri.parse(path))
                        } catch (e: Exception) {
                            // Fallback to regular URI if setRequireOriginal not available
                            Uri.parse(path)
                        }
                        val inputStream = context.contentResolver.openInputStream(originalUri)
                        if (inputStream != null) {
                            AndroidExifInterface(inputStream)
                        } else {
                            println("EXIF: Could not open InputStream for URI")
                            null
                        }
                    } else {
                        // For file path, use direct file access
                        AndroidExifInterface(path)
                    }
                    
                    if (androidExif != null) {
                        // Debug: Check what attributes are available
                        println("EXIF: Checking GPS attributes...")
                        val latRef = androidExif.getAttribute(AndroidExifInterface.TAG_GPS_LATITUDE_REF)
                        val lat = androidExif.getAttribute(AndroidExifInterface.TAG_GPS_LATITUDE)
                        val lonRef = androidExif.getAttribute(AndroidExifInterface.TAG_GPS_LONGITUDE_REF)
                        val lon = androidExif.getAttribute(AndroidExifInterface.TAG_GPS_LONGITUDE)
                        
                        println("EXIF: GPS_LATITUDE_REF = '$latRef'")
                        println("EXIF: GPS_LATITUDE = '$lat'")
                        println("EXIF: GPS_LONGITUDE_REF = '$lonRef'")
                        println("EXIF: GPS_LONGITUDE = '$lon'")
                        
                        val latLong = FloatArray(2)
                        if (androidExif.getLatLong(latLong)) {
                            gpsLat = latLong[0].toDouble()
                            gpsLong = latLong[1].toDouble()
                            println("EXIF: ✓ Android ExifInterface GPS: lat=$gpsLat, lng=$gpsLong")
                        } else {
                            println("EXIF: Android ExifInterface.getLatLong() returned false")
                        }
                        
                        androidExif.getAltitude(0.0).let { alt ->
                            if (alt != 0.0) {
                                gpsAlt = alt
                                println("EXIF: Android ExifInterface altitude: $gpsAlt m")
                            }
                        }
                    }
                } catch (e: Exception) {
                    println("EXIF: Android ExifInterface failed: ${e.message}")
                    e.printStackTrace()
                }
                
                // Read metadata using metadata-extractor for other EXIF data
                val metadata = if (isContentUri) {
                    val context = platformContext.getContext() as android.content.Context
                    val originalUri = try {
                        // MediaStore.setRequireOriginal() to access original unmodified file
                        android.provider.MediaStore.setRequireOriginal(Uri.parse(path))
                    } catch (e: Exception) {
                        Uri.parse(path)
                    }
                    val inputStream = context.contentResolver.openInputStream(originalUri)
                    if (inputStream != null) {
                        ImageMetadataReader.readMetadata(inputStream)
                    } else {
                        null
                    }
                } else {
                    ImageMetadataReader.readMetadata(file!!)
                }
                
                // Extract EXIF data
                val exifDir = metadata?.getFirstDirectoryOfType(ExifSubIFDDirectory::class.java)
                val gpsDir = metadata?.getFirstDirectoryOfType(GpsDirectory::class.java)
                
                // If Android ExifInterface didn't get GPS, try metadata-extractor as fallback
                if (gpsLat == null && gpsLong == null && gpsDir != null) {
                    try {
                        println("EXIF: Trying metadata-extractor for GPS (fallback)")
                        val geoLocation = gpsDir.geoLocation
                        if (geoLocation != null && !geoLocation.isZero) {
                            gpsLat = geoLocation.latitude
                            gpsLong = geoLocation.longitude
                            println("EXIF: metadata-extractor GPS: lat=$gpsLat, lng=$gpsLong")
                        }
                        
                        // Get altitude if not already set
                        if (gpsAlt == null) {
                            val altitude = gpsDir.getDoubleObject(GpsDirectory.TAG_ALTITUDE)
                            if (altitude != null && altitude != 0.0) {
                                val altitudeRef = gpsDir.getInteger(GpsDirectory.TAG_ALTITUDE_REF) ?: 0
                                gpsAlt = if (altitudeRef == 1) -altitude else altitude
                            }
                        }
                    } catch (e: Exception) {
                        println("EXIF: metadata-extractor GPS extraction failed: ${e.message}")
                    }
                }
                
                // Log final GPS data
                if (gpsLat != null || gpsLong != null || gpsAlt != null) {
                    println("EXIF: ✓ Final GPS coordinates: lat=$gpsLat, lng=$gpsLong, alt=$gpsAlt")
                } else {
                    println("EXIF: ✗ No GPS data found in file")
                }
                
                // Get camera/lens info - try multiple EXIF directories
                var cameraModel: String? = null
                var cameraMake: String? = null
                var lensModel: String? = null
                
                for (directory in metadata?.directories ?: emptyList()) {
                    if (cameraModel == null) {
                        cameraModel = directory.getString(0x0110) // TAG_MODEL
                    }
                    if (cameraMake == null) {
                        cameraMake = directory.getString(0x010F) // TAG_MAKE
                    }
                    if (lensModel == null) {
                        lensModel = directory.getString(0xA434) // TAG_LENS_MODEL
                    }
                }
                
                ExifMetadata(
                    cameraModel = cameraModel,
                    cameraMake = cameraMake,
                    lensModel = lensModel,
                    focalLength = exifDir?.getString(ExifSubIFDDirectory.TAG_FOCAL_LENGTH)?.let { 
                        it.trim().removeSuffix(" mm") + "mm"
                    },
                    aperture = exifDir?.getString(ExifSubIFDDirectory.TAG_FNUMBER)?.let {
                        "f/$it"
                    },
                    iso = exifDir?.getInteger(ExifSubIFDDirectory.TAG_ISO_EQUIVALENT),
                    exposureTime = exifDir?.getString(ExifSubIFDDirectory.TAG_EXPOSURE_TIME),
                    flash = exifDir?.getInteger(ExifSubIFDDirectory.TAG_FLASH)?.let { it != 0 },
                    gpsLatitude = gpsLat,
                    gpsLongitude = gpsLong,
                    gpsAltitude = gpsAlt,
                    orientation = exifDir?.getInteger(ExifSubIFDDirectory.TAG_ORIENTATION) ?: 1
                )
            } catch (e: IOException) {
                println("EXIF: IOException: ${e.message}")
                ExifMetadata()
            } catch (e: Exception) {
                println("EXIF: Error: ${e.message}")
                ExifMetadata()
            }
        }
    }
    
    private fun convertDmsToDecimal(dms: Array<com.drew.lang.Rational>, ref: String): Double? {
        if (dms.size != 3) return null
        val degrees = dms[0].toDouble()
        val minutes = dms[1].toDouble()
        val seconds = dms[2].toDouble()
        var decimal = degrees + minutes / 60.0 + seconds / 3600.0
        if (ref == "S" || ref == "W") {
            decimal = -decimal
        }
        return decimal
    }
}
