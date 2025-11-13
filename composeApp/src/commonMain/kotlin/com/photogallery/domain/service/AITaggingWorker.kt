package com.photogallery.domain.service

import com.photogallery.domain.usecase.GenerateAITagsUseCase
import com.photogallery.domain.repository.PhotoRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * Background worker that automatically tags photos using on-device AI (ML Kit on Android, Vision on iOS).
 * 
 * This worker:
 * - Starts automatically after photo indexing
 * - Runs when new photos are detected
 * - Processes photos in batches (10 photos per batch)
 * - Processes 1 photo per second to respect device resources
 * - Tags photos with descriptive labels (e.g., "landscape", "person", "food")
 * - Marks photos as AI-tagged to prevent re-processing
 * 
 * Features:
 * - Non-blocking: Users can browse gallery while tagging happens
 * - Automatic: No user action required
 * - Efficient: Only processes photos that haven't been AI-tagged
 * - Resource-aware: Rate limiting prevents excessive CPU/battery usage
 */
open class AITaggingWorker(
    private val photoRepository: PhotoRepository,
    private val generateAITagsUseCase: GenerateAITagsUseCase
) {
    private val _progress = MutableStateFlow<AITaggingProgress>(AITaggingProgress.Idle)
    val progress: StateFlow<AITaggingProgress> = _progress.asStateFlow()
    
    private var currentJob: Job? = null
    
    // Process up to 10 photos per batch
    private val BATCH_SIZE = 10
    
    // Delay between requests to respect device resources (1 photo per second)
    private val RATE_LIMIT_DELAY_MS = 1000L
    
    /**
     * Start the AI tagging worker to process photos in the background.
     * Can be called multiple times - will cancel existing job and start fresh.
     */
    fun start(scope: CoroutineScope) {
        // Cancel any existing job
        currentJob?.cancel()
        
        currentJob = scope.launch(Dispatchers.Default) {
            _progress.value = AITaggingProgress.Started
            
            try {
                var totalProcessed = 0
                var hasMore = true
                
                while (hasMore) {
                    // Re-query total count each batch to account for newly indexed photos
                    val totalPhotos = photoRepository.getPhotosNeedingAITags(Int.MAX_VALUE).size
                    
                    if (totalPhotos == 0 || totalProcessed >= totalPhotos) {
                        hasMore = false
                        _progress.value = AITaggingProgress.Completed(totalProcessed)
                        break
                    }
                    
                    // Get batch of photos needing AI tagging
                    val photosToProcess = photoRepository.getPhotosNeedingAITags(BATCH_SIZE)
                    
                    if (photosToProcess.isEmpty()) {
                        hasMore = false
                        _progress.value = AITaggingProgress.Completed(totalProcessed)
                        break
                    }
                    
                    // Process photos sequentially with rate limiting
                    photosToProcess.forEachIndexed { index, photo ->
                        try {
                            // Re-query total for each photo to get most up-to-date count
                            val currentTotal = photoRepository.getPhotosNeedingAITags(Int.MAX_VALUE).size
                            
                            // Update progress with correct count (totalProcessed already includes previous batches)
                            _progress.value = AITaggingProgress.Processing(
                                current = totalProcessed + 1,  // Current photo being processed (1-based)
                                total = currentTotal
                            )
                            
                            // Generate and apply AI tags
                            val result = generateAITagsUseCase(photo)
                            
                            if (result.isSuccess) {
                                totalProcessed++
                            } else {
                                // Log error but continue processing other photos
                                println("AITaggingWorker: Error processing photo ${photo.id}: ${result.exceptionOrNull()?.message}")
                            }
                            
                            // Rate limiting: 1 second delay after each photo
                            delay(RATE_LIMIT_DELAY_MS)
                            
                        } catch (e: Exception) {
                            // Log error but continue processing other photos
                            println("AITaggingWorker: Error processing photo ${photo.id}: ${e.message}")
                        }
                    }
                }
                
                _progress.value = AITaggingProgress.Completed(totalProcessed)
                
            } catch (e: Exception) {
                _progress.value = AITaggingProgress.Error(e.message ?: "Unknown error")
            }
        }
    }
    
    /**
     * Stop the AI tagging worker.
     */
    fun stop() {
        currentJob?.cancel()
        currentJob = null
        _progress.value = AITaggingProgress.Idle
    }
}

/**
 * Progress states for the AI tagging worker.
 */
sealed class AITaggingProgress {
    object Idle : AITaggingProgress()
    object Started : AITaggingProgress()
    data class Processing(val current: Int, val total: Int) : AITaggingProgress()
    data class Completed(val tagged: Int) : AITaggingProgress()
    data class Error(val message: String) : AITaggingProgress()
}
