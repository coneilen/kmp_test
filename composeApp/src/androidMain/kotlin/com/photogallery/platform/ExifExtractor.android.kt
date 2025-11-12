package com.photogallery.platform

import android.content.Context
import android.location.Address
import android.location.Geocoder
import android.net.Uri
import androidx.exifinterface.media.ExifInterface as AndroidExifInterface
import com.drew.imaging.ImageMetadataReader
import com.drew.metadata.exif.ExifSubIFDDirectory
import com.drew.metadata.exif.GpsDirectory
import com.drew.metadata.jpeg.JpegDirectory
import com.photogallery.platform.ExifMetadata
import com.photogallery.platform.IExifExtractor
import com.photogallery.platform.NominatimGeocoder.toLocationString
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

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
    /**
     * Extracts EXIF metadata from a photo without performing reverse geocoding.
     * Use this for bulk operations (like startup scan) to avoid slow geocoding.
     * Call extractLocationName() separately when location name is needed.
     */
    actual override suspend fun extractMetadata(path: String): ExifMetadata {
        return extractMetadata(path, includeLocationName = false)
    }
    
    /**
     * Extracts EXIF metadata with optional reverse geocoding.
     * @param path The file path of the photo
     * @param includeLocationName Whether to perform reverse geocoding (slow)
     */
    suspend fun extractMetadata(path: String, includeLocationName: Boolean): ExifMetadata {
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
                
                // Perform reverse geocoding only if requested (slow operation)
                var locationName: String? = null
                if (includeLocationName && gpsLat != null && gpsLong != null) {
                    locationName = getLocationName(gpsLat, gpsLong)
                    if (locationName != null) {
                        println("EXIF: ✓ Reverse geocoded location: $locationName")
                    } else {
                        println("EXIF: ✗ Reverse geocoding failed or unavailable")
                    }
                } else if (!includeLocationName && gpsLat != null && gpsLong != null) {
                    println("EXIF: ⊘ Skipping reverse geocoding (includeLocationName=false)")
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
                    locationName = locationName,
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
    
    /**
     * Extracts only the location name from GPS coordinates.
     * This is a separate method to allow lazy loading of location names.
     * @param latitude GPS latitude
     * @param longitude GPS longitude
     * @return Location name or null if geocoding fails
     */
    override suspend fun extractLocationName(latitude: Double, longitude: Double): String? {
        return getLocationName(latitude, longitude)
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
    
    /**
     * Performs reverse geocoding to convert GPS coordinates to a human-readable location name.
     * First tries Android Geocoder, then falls back to Nominatim if locality (city) is missing.
     * @param latitude The latitude coordinate
     * @param longitude The longitude coordinate
     * @return A formatted location string (e.g., "City, State, Country") or null if geocoding fails
     */
    private suspend fun getLocationName(latitude: Double, longitude: Double): String? {
        return try {
            val context = platformContext.getContext() as Context
            
            // Check if Geocoder is available on this device
            if (!Geocoder.isPresent()) {
                println("EXIF: Geocoder not available on this device")
                return tryNominatimFallback(latitude, longitude)
            }
            
            val geocoder = Geocoder(context, Locale.getDefault())
            
            // Use the modern async API if available (Android API 33+), otherwise use legacy
            val addresses: List<Address>? = try {
                // Try modern API first (Android 33+)
                withContext(Dispatchers.IO) {
                    try {
                        geocoder.getFromLocation(latitude, longitude, 1)
                    } catch (e: Exception) {
                        println("EXIF: Geocoder API error: ${e.message}")
                        null
                    }
                }
            } catch (e: Exception) {
                println("EXIF: Geocoder failed: ${e.message}")
                null
            }
            
            if (addresses.isNullOrEmpty()) {
                println("EXIF: No addresses found for coordinates")
                return tryNominatimFallback(latitude, longitude)
            }
            
            val address = addresses[0]
            
            // Debug: Log all available address components
            println("EXIF: Address components available:")
            println("  featureName: ${address.featureName}")
            println("  locality: ${address.locality}")
            println("  subLocality: ${address.subLocality}")
            println("  subAdminArea: ${address.subAdminArea}")
            println("  adminArea: ${address.adminArea}")
            println("  countryName: ${address.countryName}")
            println("  thoroughfare: ${address.thoroughfare}")
            println("  subThoroughfare: ${address.subThoroughfare}")
            println("  postalCode: ${address.postalCode}")
            
            // Build a location string from available components
            val components = mutableListOf<String>()
            
            // Add landmark or point of interest if available (but not if it's just a number)
            address.featureName?.let { 
                if (it.isNotBlank() && !it.matches(Regex("\\d+"))) {
                    components.add(it)
                }
            }
            
            // Check if we have a city/locality
            var cityAdded = false
            address.locality?.let { 
                if (it.isNotBlank()) {
                    components.add(it)
                    cityAdded = true
                }
            }
            
            if (!cityAdded) {
                address.subLocality?.let { 
                    if (it.isNotBlank()) {
                        components.add(it)
                        cityAdded = true
                    }
                }
            }
            
            // If no city found from Android Geocoder, try Nominatim as fallback
            if (!cityAdded) {
                println("EXIF: No locality found in Android Geocoder, trying Nominatim fallback...")
                return tryNominatimFallback(latitude, longitude)
            }
            
            // Add state/province/county (adminArea or subAdminArea)
            address.subAdminArea?.let { 
                if (it.isNotBlank() && !components.contains(it)) {
                    components.add(it)
                }
            }
            
            address.adminArea?.let { 
                if (it.isNotBlank() && !components.contains(it)) {
                    components.add(it)
                }
            }
            
            // Add country
            address.countryName?.let { 
                if (it.isNotBlank() && !components.contains(it)) {
                    components.add(it)
                }
            }
            
            // Return formatted string
            if (components.isNotEmpty()) {
                components.joinToString(", ")
            } else {
                null
            }
        } catch (e: Exception) {
            println("EXIF: Error during reverse geocoding: ${e.message}")
            e.printStackTrace()
            tryNominatimFallback(latitude, longitude)
        }
    }
    
    /**
     * Fallback to Nominatim API when Android Geocoder doesn't provide adequate location data.
     * Rate limited to 1 request per second.
     */
    private suspend fun tryNominatimFallback(latitude: Double, longitude: Double): String? {
        return try {
            println("EXIF: Attempting Nominatim fallback...")
            val response = NominatimGeocoder.reverseGeocode(latitude, longitude)
            val locationString = response?.toLocationString()
            
            if (locationString != null) {
                println("EXIF: ✓ Nominatim fallback succeeded: $locationString")
            } else {
                println("EXIF: ✗ Nominatim fallback failed")
            }
            
            locationString
        } catch (e: Exception) {
            println("EXIF: Nominatim fallback error: ${e.message}")
            null
        }
    }
}
