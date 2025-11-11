package com.photogallery.domain.service

import com.photogallery.domain.usecase.IPhotoDiscoveryUseCase
import com.photogallery.platform.IPermissionHandler
import com.photogallery.platform.PermissionStatus
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Service that orchestrates the photo indexing workflow.
 * 
 * This service:
 * 1. Checks and requests photo library permissions
 * 2. Executes photo discovery when permissions are granted
 * 3. Emits progress updates throughout the process
 * 4. Handles errors gracefully
 */
class PhotoIndexer(
    private val photoDiscoveryUseCase: IPhotoDiscoveryUseCase,
    private val permissionHandler: IPermissionHandler
) {
    private val _progress = MutableStateFlow<IndexProgress>(IndexProgress.Idle)
    
    /**
     * Observes the current indexing progress.
     * @return Flow of IndexProgress states
     */
    fun observeProgress(): Flow<IndexProgress> = _progress.asStateFlow()
    
    /**
     * Indexes photos from the device storage.
     * 
     * This will:
     * 1. Check photo library permission
     * 2. Request permission if not yet determined
     * 3. Discover and index photos if permission granted
     * 4. Emit progress updates throughout
     * 
     * @return Result<Int> containing the number of newly discovered photos,
     *         or a Failure if an error occurs (including permission denial)
     */
    suspend fun indexPhotos(): Result<Int> {
        return try {
            // Start indexing
            _progress.value = IndexProgress.Started
            
            // Check permissions
            _progress.value = IndexProgress.CheckingPermissions
            val permissionStatus = permissionHandler.checkPermission()
            
            // Request permission if not determined or denied
            val finalPermissionStatus = if (permissionStatus != PermissionStatus.Granted) {
                val requestResult = permissionHandler.requestPermission()
                
                // If permission dialog was shown (NotDetermined), wait and check again
                if (requestResult == PermissionStatus.NotDetermined) {
                    // Give user time to respond to dialog, then check again
                    kotlinx.coroutines.delay(500)
                    permissionHandler.checkPermission()
                } else {
                    requestResult
                }
            } else {
                permissionStatus
            }
            
            // Check if permission granted
            if (finalPermissionStatus != PermissionStatus.Granted) {
                val error = "Photo library permission denied"
                _progress.value = IndexProgress.Error(error)
                return Result.failure(SecurityException(error))
            }
            
            // Discover photos
            _progress.value = IndexProgress.Discovering
            val discoveryResult = photoDiscoveryUseCase.execute()
            
            if (discoveryResult.isFailure) {
                val error = discoveryResult.exceptionOrNull()?.message ?: "Photo discovery failed"
                _progress.value = IndexProgress.Error(error)
                return Result.failure(discoveryResult.exceptionOrNull() ?: Exception(error))
            }
            
            // Success
            val photosDiscovered = discoveryResult.getOrNull() ?: 0
            _progress.value = IndexProgress.Completed(photosDiscovered)
            Result.success(photosDiscovered)
            
        } catch (e: Exception) {
            val error = e.message ?: "Unknown error during indexing"
            _progress.value = IndexProgress.Error(error)
            Result.failure(e)
        }
    }
}
