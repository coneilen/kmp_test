package com.photogallery.platform

import kotlinx.coroutines.flow.Flow

/**
 * Platform-specific observer for photo library changes.
 * Monitors the device's photo library and notifies when photos are added, removed, or modified.
 */
interface PhotoLibraryObserver {
    /**
     * Flow that emits when the photo library has changed.
     * Emits a boolean value: true indicates changes were detected.
     */
    val changes: Flow<Boolean>
    
    /**
     * Start observing photo library changes.
     */
    fun startObserving()
    
    /**
     * Stop observing photo library changes.
     * Should be called when the observer is no longer needed.
     */
    fun stopObserving()
}

/**
 * Factory function to create a platform-specific PhotoLibraryObserver.
 */
expect fun createPhotoLibraryObserver(context: PlatformContext): PhotoLibraryObserver
