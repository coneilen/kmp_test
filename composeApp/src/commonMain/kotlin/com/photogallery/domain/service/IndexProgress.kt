package com.photogallery.domain.service

/**
 * Sealed class representing photo indexing progress states.
 */
sealed class IndexProgress {
    /**
     * Initial idle state before indexing starts.
     */
    object Idle : IndexProgress()
    
    /**
     * Indexing has started.
     */
    object Started : IndexProgress()
    
    /**
     * Checking or requesting permissions.
     */
    object CheckingPermissions : IndexProgress()
    
    /**
     * Discovering photos from file system.
     */
    object Discovering : IndexProgress()
    
    /**
     * Indexing completed successfully.
     * @param photosDiscovered Number of new photos discovered and added to database
     */
    data class Completed(val photosDiscovered: Int) : IndexProgress()
    
    /**
     * An error occurred during indexing.
     * @param message Error message describing what went wrong
     */
    data class Error(val message: String) : IndexProgress()
}
