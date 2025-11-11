package com.photogallery.ui.permissions

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect

/**
 * iOS implementation of storage permission request.
 * For iOS, this is a no-op composable since PHPhotoLibrary handles permissions automatically
 * when first accessing the photo library.
 */
@Composable
actual fun RequestStoragePermission(
    onPermissionResult: (Boolean) -> Unit
) {
    // iOS automatically prompts for photo library access when needed
    // For now, we grant permission immediately
    LaunchedEffect(Unit) {
        onPermissionResult(true)
    }
}
