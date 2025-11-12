package com.photogallery.ui.permissions

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.*

/**
 * Android-specific permission handler composable.
 * Requests storage permissions and ACCESS_MEDIA_LOCATION for GPS data.
 */
@Composable
actual fun RequestStoragePermission(
    onPermissionResult: (Boolean) -> Unit
) {
    // Build list of permissions to request
    val permissions = buildList {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            add(Manifest.permission.READ_MEDIA_IMAGES)
        } else {
            add(Manifest.permission.READ_EXTERNAL_STORAGE)
        }
        // Request ACCESS_MEDIA_LOCATION for GPS data (Android 10+)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            add(Manifest.permission.ACCESS_MEDIA_LOCATION)
        }
    }
    
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
        onResult = { permissions ->
            // Consider granted if the main storage permission is granted
            // ACCESS_MEDIA_LOCATION is optional for GPS data
            val mainPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                Manifest.permission.READ_MEDIA_IMAGES
            } else {
                Manifest.permission.READ_EXTERNAL_STORAGE
            }
            val isGranted = permissions[mainPermission] == true
            onPermissionResult(isGranted)
        }
    )
    
    // Launch permission request on first composition
    LaunchedEffect(Unit) {
        launcher.launch(permissions.toTypedArray())
    }
}
