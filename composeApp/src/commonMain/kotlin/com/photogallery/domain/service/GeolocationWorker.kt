package com.photogallery.domain.service

import com.photogallery.domain.repository.PhotoRepository
import com.photogallery.platform.IExifExtractor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Background worker that updates geolocation data for photos that have GPS coordinates
 * but are missing location names.
 * 
 * This worker:
 * - Starts automatically on app startup
 * - Runs when new photos are detected
 * - Processes photos in batches (10 photos per batch)
 * - Processes photos sequentially
 * - Updates location names asynchronously in the background
 * - Respects API rate limits (1 second per request)
 */
open class GeolocationWorker(
    private val photoRepository: PhotoRepository,
    private val exifExtractor: IExifExtractor
) {
    private val _progress = MutableStateFlow<WorkerProgress>(WorkerProgress.Idle)
    val progress: StateFlow<WorkerProgress> = _progress.asStateFlow()
    
    private var currentJob: Job? = null
    
    // Process up to 10 photos per batch
    private val BATCH_SIZE = 10
    
    // Delay between requests to respect API 1 request/second limit
    private val RATE_LIMIT_DELAY_MS = 1000L
    
    /**
     * Start the geolocation worker to update photos in the background.
     * Can be called multiple times - will cancel existing job and start fresh.
     */
    fun start(scope: CoroutineScope) {
        // Cancel any existing job
        currentJob?.cancel()
        
        currentJob = scope.launch(Dispatchers.Default) {
            _progress.value = WorkerProgress.Started
            
            try {
                // First, get the total count of photos needing geolocation
                val totalPhotos = photoRepository.getPhotosNeedingGeolocation(Int.MAX_VALUE).size
                
                if (totalPhotos == 0) {
                    _progress.value = WorkerProgress.Completed(0)
                    return@launch
                }
                
                var totalProcessed = 0
                var hasMore = true
                
                while (hasMore && totalProcessed < totalPhotos) {
                    // Get batch of photos needing geolocation
                    val photosToProcess = photoRepository.getPhotosNeedingGeolocation(BATCH_SIZE)
                    
                    if (photosToProcess.isEmpty()) {
                        hasMore = false
                        _progress.value = WorkerProgress.Completed(totalProcessed)
                        break
                    }
                    
                    // Process photos sequentially with rate limiting
                    photosToProcess.forEachIndexed { index, photo ->
                        try {
                            // Update progress with correct count (totalProcessed already includes previous batches)
                            _progress.value = WorkerProgress.Processing(
                                current = totalProcessed + 1,  // Current photo being processed (1-based)
                                total = totalPhotos
                            )
                            
                            // Get existing metadata
                            val metadata = photoRepository.getPhotoMetadata(photo.id)
                            
                            if (metadata != null && 
                                metadata.latitude != null && 
                                metadata.longitude != null) {
                                
                                // Extract location name
                                val locationName = exifExtractor.extractLocationName(
                                    metadata.latitude,
                                    metadata.longitude
                                )
                                
                                // Update metadata with location name
                                if (locationName != null) {
                                    photoRepository.insertPhotoMetadata(
                                        metadata.copy(locationName = locationName)
                                    )
                                    totalProcessed++
                                }
                                
                                // Rate limiting: 1 second delay after each request
                                delay(RATE_LIMIT_DELAY_MS)
                            }
                            
                        } catch (e: Exception) {
                            // Log error but continue processing other photos
                            println("GeolocationWorker: Error processing photo ${photo.id}: ${e.message}")
                        }
                    }
                }
                
                _progress.value = WorkerProgress.Completed(totalProcessed)
                
            } catch (e: Exception) {
                _progress.value = WorkerProgress.Error(e.message ?: "Unknown error")
            }
        }
    }
    
    /**
     * Stop the geolocation worker.
     */
    fun stop() {
        currentJob?.cancel()
        currentJob = null
        _progress.value = WorkerProgress.Idle
    }
}

/**
 * Progress states for the geolocation worker.
 */
sealed class WorkerProgress {
    object Idle : WorkerProgress()
    object Started : WorkerProgress()
    data class Processing(val current: Int, val total: Int) : WorkerProgress()
    data class Completed(val updated: Int) : WorkerProgress()
    data class Error(val message: String) : WorkerProgress()
}
