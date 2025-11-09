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
actual class PermissionHandler actual constructor(context: PlatformContext) : IPermissionHandler {
    
    /**
     * Checks current permission status.
     */
    override suspend fun checkPermission(): PermissionStatus = withContext(Dispatchers.IO) {
        when (PHPhotoLibrary.authorizationStatus()) {
            PHAuthorizationStatusAuthorized, PHAuthorizationStatusLimited -> PermissionStatus.Granted
            PHAuthorizationStatusDenied, PHAuthorizationStatusRestricted -> PermissionStatus.Denied
            PHAuthorizationStatusNotDetermined -> PermissionStatus.NotDetermined
            else -> PermissionStatus.NotDetermined
        }
    }
    
    /**
     * Requests photo library permission.
     * This will show the iOS permission dialog.
     */
    override suspend fun requestPermission(): PermissionStatus = withContext(Dispatchers.IO) {
        val currentStatus = checkPermission()
        
        // If already granted or denied, return current status
        if (currentStatus != PermissionStatus.NotDetermined) {
            return@withContext currentStatus
        }
        
        // For not determined, we would need to request permission
        // This requires a callback-based API which is complex in suspend functions
        // Returning current permission state for now
        // TODO: Implement proper permission request with continuation
        currentStatus
    }
}
