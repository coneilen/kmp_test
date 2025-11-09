package com.photogallery.platform

/**
 * Permission status enum.
 */
enum class PermissionStatus {
    Granted,
    Denied,
    NotDetermined
}

/**
 * Platform-specific permission handler interface.
 * Manages photo library access permissions.
 */
interface IPermissionHandler {
    /**
     * Checks current permission status.
     */
    suspend fun checkPermission(): PermissionStatus
    
    /**
     * Requests photo library permission.
     * @return The resulting permission status
     */
    suspend fun requestPermission(): PermissionStatus
}

/**
 * Platform-specific permission handler implementation.
 */
expect class PermissionHandler(context: PlatformContext) : IPermissionHandler
