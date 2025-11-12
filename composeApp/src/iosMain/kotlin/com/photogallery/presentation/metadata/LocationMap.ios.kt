package com.photogallery.presentation.metadata

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * iOS stub implementation of LocationMap.
 * TODO: Implement using MapKit or similar iOS mapping framework.
 */
@Composable
actual fun LocationMap(
    latitude: Double,
    longitude: Double,
    modifier: Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(200.dp)
            .background(MaterialTheme.colorScheme.surfaceVariant),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "Map view\n$latitude, $longitude\n(iOS implementation pending)",
            style = MaterialTheme.typography.bodyMedium
        )
    }
}
