package com.photogallery.presentation.metadata

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier

/**
 * Platform-specific map component that displays a location on a map.
 * 
 * @param latitude The latitude coordinate
 * @param longitude The longitude coordinate
 * @param modifier Modifier for the map container
 */
@Composable
expect fun LocationMap(
    latitude: Double,
    longitude: Double,
    modifier: Modifier = Modifier
)
