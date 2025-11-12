package com.photogallery.platform

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Android implementation of PermissionHandler.
 * Handles storage/photo library permissions.
 */
actual class PermissionHandler actual constructor(context: PlatformContext) : IPermissionHandler {
    
    private val androidContext: Context = context.getContext() as Context
    
    /**
     * Checks current permission status.
     * On Android 13+, checks READ_MEDIA_IMAGES.
     * On older versions, checks READ_EXTERNAL_STORAGE.
     * Note: ACCESS_MEDIA_LOCATION is optional and checked separately for GPS data.
     */
    override suspend fun checkPermission(): PermissionStatus = withContext(Dispatchers.Main) {
        // Only check the essential storage permission - ACCESS_MEDIA_LOCATION is optional
        val hasStoragePermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                androidContext,
                Manifest.permission.READ_MEDIA_IMAGES
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(
                androidContext,
                Manifest.permission.READ_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
        }
        
        if (hasStoragePermission) {
            PermissionStatus.Granted
        } else {
            PermissionStatus.Denied
        }
    }
    
    /**
     * Requests photo library permission.
     * On Android 10+, also requests ACCESS_MEDIA_LOCATION for GPS data in photos.
     * This will show the Android system permission dialog if possible.
     */
    override suspend fun requestPermission(): PermissionStatus = withContext(Dispatchers.Main) {
        // Check if already granted
        val currentStatus = checkPermission()
        if (currentStatus == PermissionStatus.Granted) {
            return@withContext PermissionStatus.Granted
        }
        
        // Try to request permission from Activity
        val activity = androidContext as? Activity
        if (activity != null) {
            // Build the list of permissions to request
            val permissions = mutableListOf<String>()
            
            // Add storage permission
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                permissions.add(Manifest.permission.READ_MEDIA_IMAGES)
            } else {
                permissions.add(Manifest.permission.READ_EXTERNAL_STORAGE)
            }
            
            // Add media location permission for Android 10+
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                permissions.add(Manifest.permission.ACCESS_MEDIA_LOCATION)
            }
            
            // Request the permissions (this will show the dialog)
            ActivityCompat.requestPermissions(
                activity,
                permissions.toTypedArray(),
                1001
            )
            
            // Return NotDetermined to indicate permission dialog shown
            return@withContext PermissionStatus.NotDetermined
        }
        
        // If not an Activity context, return current status
        currentStatus
    }
}
