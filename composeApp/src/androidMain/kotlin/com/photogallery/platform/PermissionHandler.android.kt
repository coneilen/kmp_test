package com.photogallery.platform

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Android implementation of PermissionHandler.
 * Handles storage/photo library permissions.
 */
actual class PermissionHandler(private val context: Context) {
    
    /**
     * Checks if photo library permission is granted.
     * On Android 13+, checks READ_MEDIA_IMAGES.
     * On older versions, checks READ_EXTERNAL_STORAGE.
     */
    actual suspend fun hasPhotoLibraryPermission(): Boolean = withContext(Dispatchers.Main) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_MEDIA_IMAGES
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
        }
    }
    
    /**
     * Requests photo library permission.
     * Note: This returns the current permission state. Actual permission request
     * must be triggered from an Activity using ActivityResultContracts.
     */
    actual suspend fun requestPhotoLibraryPermission(): Boolean = withContext(Dispatchers.Main) {
        // In a real implementation, this would trigger the permission request dialog
        // For now, we just return the current permission state
        // The actual request should be done in the Activity using:
        // registerForActivityResult(ActivityResultContracts.RequestPermission())
        hasPhotoLibraryPermission()
    }
}
