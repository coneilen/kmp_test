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
     */
    override suspend fun checkPermission(): PermissionStatus = withContext(Dispatchers.Main) {
        val hasPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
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
        
        if (hasPermission) PermissionStatus.Granted else PermissionStatus.Denied
    }
    
    /**
     * Requests photo library permission.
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
            val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                Manifest.permission.READ_MEDIA_IMAGES
            } else {
                Manifest.permission.READ_EXTERNAL_STORAGE
            }
            
            // Request the permission (this will show the dialog)
            ActivityCompat.requestPermissions(
                activity,
                arrayOf(permission),
                1001
            )
            
            // Return NotDetermined to indicate permission dialog shown
            return@withContext PermissionStatus.NotDetermined
        }
        
        // If not an Activity context, return current status
        currentStatus
    }
}
