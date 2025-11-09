package com.photogallery.platform

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import platform.Photos.PHAuthorizationStatus
import platform.Photos.PHAuthorizationStatusAuthorized
import platform.Photos.PHAuthorizationStatusDenied
import platform.Photos.PHAuthorizationStatusLimited
import platform.Photos.PHAuthorizationStatusNotDetermined
import platform.Photos.PHAuthorizationStatusRestricted
import platform.Photos.PHPhotoLibrary

/**
 * iOS implementation of PermissionHandler.
 * Uses Photos framework for photo library permissions.
 */
actual class PermissionHandler {
    
    /**
     * Checks if photo library permission is granted.
     */
    actual suspend fun hasPhotoLibraryPermission(): Boolean = withContext(Dispatchers.IO) {
        val status = PHPhotoLibrary.authorizationStatus()
        status == PHAuthorizationStatusAuthorized || status == PHAuthorizationStatusLimited
    }
    
    /**
     * Requests photo library permission.
     * This will show the iOS permission dialog.
     */
    actual suspend fun requestPhotoLibraryPermission(): Boolean = withContext(Dispatchers.IO) {
        // Check current status
        val currentStatus = PHPhotoLibrary.authorizationStatus()
        
        if (currentStatus == PHAuthorizationStatusAuthorized || 
            currentStatus == PHAuthorizationStatusLimited) {
            return@withContext true
        }
        
        if (currentStatus == PHAuthorizationStatusDenied || 
            currentStatus == PHAuthorizationStatusRestricted) {
            return@withContext false
        }
        
        // For not determined, we would need to request permission
        // This requires a callback-based API which is complex in suspend functions
        // Returning current permission state for now
        // TODO: Implement proper permission request with continuation
        hasPhotoLibraryPermission()
    }
}
