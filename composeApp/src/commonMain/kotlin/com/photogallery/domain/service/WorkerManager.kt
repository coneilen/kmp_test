package com.photogallery.domain.service

import com.photogallery.domain.repository.PreferencesRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

/**
 * Application-level manager for background workers.
 * Provides a persistent coroutine scope that survives ViewModel lifecycle.
 * This ensures workers continue running even when navigating between screens.
 */
class WorkerManager(
    private val preferencesRepository: PreferencesRepository,
    private val aiTaggingWorker: AITaggingWorker,
    private val geolocationWorker: GeolocationWorker
) {
    // Application-level coroutine scope that persists across navigation
    private val workerScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    
    private var isIndexed = false
    private var isInitialized = false
    private var aiTaggingStarted = false
    
    /**
     * Initialize worker management.
     * Should be called once at application startup.
     * Multiple calls are safe - only the first call has effect.
     */
    fun initialize() {
        if (isInitialized) return
        isInitialized = true
        
        println("WorkerManager.initialize: Starting to observe AI tagging preference")
        
        // Observe AI tagging preference and control worker accordingly
        observeAITaggingPreference()
    }
    
    /**
     * Notify the manager that photo indexing has completed.
     * This allows workers to start if they're enabled.
     */
    fun onPhotosIndexed() {
        isIndexed = true
        // Start workers if they're enabled
        workerScope.launch {
            // Always start geolocation worker after indexing
            geolocationWorker.start(workerScope)
            
            // Start AI tagging if enabled (check preference synchronously)
            val aiTaggingEnabled = preferencesRepository.getAITaggingEnabled()
            println("WorkerManager.onPhotosIndexed: AI tagging enabled = $aiTaggingEnabled, already started = $aiTaggingStarted")
            if (aiTaggingEnabled && !aiTaggingStarted) {
                println("WorkerManager.onPhotosIndexed: Starting AI tagging worker")
                aiTaggingStarted = true
                aiTaggingWorker.start(workerScope)
            }
        }
    }
    
    /**
     * Observe AI tagging preference and start/stop worker accordingly.
     * Uses distinctUntilChanged to only react when the preference actually changes.
     */
    private fun observeAITaggingPreference() {
        workerScope.launch {
            preferencesRepository.observeAITaggingEnabled()
                .distinctUntilChanged()
                .collect { enabled ->
                    println("WorkerManager.observeAITaggingPreference: enabled=$enabled, isIndexed=$isIndexed, aiTaggingStarted=$aiTaggingStarted")
                    if (enabled && isIndexed && !aiTaggingStarted) {
                        println("WorkerManager.observeAITaggingPreference: Starting AI tagging worker")
                        aiTaggingStarted = true
                        aiTaggingWorker.start(workerScope)
                    } else if (!enabled && aiTaggingStarted) {
                        println("WorkerManager.observeAITaggingPreference: Stopping AI tagging worker")
                        aiTaggingStarted = false
                        aiTaggingWorker.stop()
                    }
                }
        }
    }
    
    /**
     * Trigger workers to process newly indexed photos.
     * Should be called after new photos are added to the database.
     */
    fun onNewPhotosDetected() {
        if (!isIndexed) return
        
        workerScope.launch {
            // Restart geolocation worker for new photos
            geolocationWorker.start(workerScope)
            
            // Only start AI tagging if enabled and not already running
            if (!aiTaggingStarted) {
                val aiTaggingEnabled = preferencesRepository.getAITaggingEnabled()
                if (aiTaggingEnabled) {
                    aiTaggingStarted = true
                    aiTaggingWorker.start(workerScope)
                }
            }
            // If already running, worker will automatically pick up new photos
        }
    }
}
