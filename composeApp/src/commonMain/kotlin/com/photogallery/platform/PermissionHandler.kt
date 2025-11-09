package com.photogallery.platform

/**
 * Platform-specific permission handler.
 * Manages photo library access permissions.
 */
expect class PermissionHandler {
    /**
     * Checks if photo library permission is granted.
     */
    suspend fun hasPhotoLibraryPermission(): Boolean
    
    /**
     * Requests photo library permission.
     * @return true if permission was granted, false otherwise
     */
    suspend fun requestPhotoLibraryPermission(): Boolean
}
