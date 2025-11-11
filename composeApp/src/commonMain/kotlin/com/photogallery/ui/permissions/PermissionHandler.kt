package com.photogallery.ui.permissions

import androidx.compose.runtime.Composable

/**
 * Platform-agnostic storage permission requester.
 * Each platform implements this to show native permission dialog.
 */
@Composable
expect fun RequestStoragePermission(
    onPermissionResult: (Boolean) -> Unit
)
