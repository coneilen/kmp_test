package com.photogallery.domain.usecase

import com.photogallery.domain.model.Photo
import com.photogallery.domain.repository.PhotoRepository
import com.photogallery.platform.ExifExtractor
import com.photogallery.platform.IExifExtractor
import com.photogallery.platform.IFileSystemAccess
import com.photogallery.platform.PhotoFile
import kotlinx.coroutines.flow.buffer
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach

/**
 * Use case for discovering photos from device storage and syncing with the database.
 * 
 * This use case:
 * 1. Streams photos from the device file system as they are found
 * 2. Filters out photos that are already in the database (by path)
 * 3. Inserts new photos into the database in batches for better performance
 * 4. Extracts and stores EXIF metadata for each photo
 * 5. Returns the count of newly discovered photos
 */
class PhotoDiscoveryUseCase(
    private val fileSystemAccess: IFileSystemAccess,
    private val photoRepository: PhotoRepository,
    private val exifExtractor: IExifExtractor
) : IPhotoDiscoveryUseCase {
    
    companion object {
        private const val BATCH_SIZE = 20 // Insert photos in batches to balance UI updates and performance
    }
    
    /**
     * Execute photo discovery using streaming approach.
     * Photos are inserted in batches as they're discovered, allowing the UI to update incrementally.
     * 
     * @return Result<Int> containing the number of newly discovered photos,
     *         or a Failure if an error occurs.
     */
    override suspend fun execute(): Result<Int> {
        return try {
            // Get existing photos from database to filter duplicates
            val existingPaths = photoRepository.getAllPhotos().map { it.path }.toSet()
            
            var discoveredCount = 0
            val batch = mutableListOf<PhotoFile>()
            
            // Stream photos from file system and process in batches
            fileSystemAccess.streamPhotos()
                .filter { photoFile -> photoFile.path !in existingPaths }
                .buffer(capacity = BATCH_SIZE) // Buffer to improve flow efficiency
                .collect { photoFile ->
                    batch.add(photoFile)
                    
                    // Process batch when it reaches the batch size
                    if (batch.size >= BATCH_SIZE) {
                        processBatch(batch)
                        discoveredCount += batch.size
                        batch.clear()
                    }
                }
            
            // Process remaining photos in the last batch
            if (batch.isNotEmpty()) {
                processBatch(batch)
                discoveredCount += batch.size
            }
            
            Result.success(discoveredCount)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    /**
     * Process a batch of photos: insert into database and extract metadata.
     */
    private suspend fun processBatch(batch: List<PhotoFile>) {
        batch.forEach { photoFile ->
            try {
                val photo = photoFile.toDomainModel()
                
                // Insert photo and get the generated ID
                val photoId = photoRepository.insertPhoto(photo)
                
                // Extract and store EXIF metadata
                try {
                    val exifData = exifExtractor.extractMetadata(photo.path)
                    if (hasMetadata(exifData)) {
                        val metadata = com.photogallery.domain.model.PhotoMetadata(
                            photoId = photoId,
                            cameraModel = exifData.cameraModel,
                            cameraMake = exifData.cameraMake,
                            lens = exifData.lensModel,
                            iso = exifData.iso,
                            aperture = exifData.aperture,
                            shutterSpeed = exifData.exposureTime,
                            focalLength = exifData.focalLength,
                            latitude = exifData.gpsLatitude,
                            longitude = exifData.gpsLongitude,
                            altitude = exifData.gpsAltitude,
                            locationName = exifData.locationName,
                            flash = exifData.flash,
                            orientation = exifData.orientation
                        )
                        photoRepository.insertPhotoMetadata(metadata)
                    }
                } catch (e: Exception) {
                    // Continue even if EXIF extraction fails for a photo
                    println("Failed to extract EXIF for ${photo.path}: ${e.message}")
                }
            } catch (e: Exception) {
                println("Failed to process photo ${photoFile.fileName}: ${e.message}")
            }
        }
    }
    
    /**
     * Check if EXIF data has any useful information.
     */
    private fun hasMetadata(exif: com.photogallery.platform.ExifMetadata): Boolean {
        return exif.cameraModel != null ||
               exif.cameraMake != null ||
               exif.lensModel != null ||
               exif.iso != null ||
               exif.aperture != null ||
               exif.exposureTime != null ||
               exif.focalLength != null ||
               exif.gpsLatitude != null ||
               exif.gpsLongitude != null ||
               exif.gpsAltitude != null ||
               exif.flash != null ||
               exif.orientation != null
    }
    
    /**
     * Converts a PhotoFile to a Photo domain model.
     */
    private fun PhotoFile.toDomainModel(): Photo {
        return Photo(
            id = 0L, // Will be auto-generated by database
            path = this.path,
            fileName = this.fileName,
            dateTaken = this.dateTaken,
            dateModified = this.dateTaken, // Use dateTaken as fallback for dateModified
            fileSize = this.fileSize,
            width = this.width,
            height = this.height,
            mimeType = this.mimeType,
            isFavorite = false
        )
    }
}
