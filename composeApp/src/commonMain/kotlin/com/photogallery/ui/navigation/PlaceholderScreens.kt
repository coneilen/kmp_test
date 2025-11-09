package com.photogallery.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier

/**
 * Placeholder screen for the Home/Gallery tab.
 * This will be replaced with the actual photo gallery grid in Phase 2.
 */
@Composable
fun HomeScreen() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "Photo Gallery",
            style = MaterialTheme.typography.headlineMedium
        )
    }
}

/**
 * Placeholder screen for the Albums tab.
 * This will be replaced with the actual album list in Phase 3.
 */
@Composable
fun AlbumsScreen() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "Albums",
            style = MaterialTheme.typography.headlineMedium
        )
    }
}

/**
 * Placeholder screen for the Search tab.
 * This will be replaced with the actual search UI in Phase 4.
 */
@Composable
fun SearchScreen() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "Search",
            style = MaterialTheme.typography.headlineMedium
        )
    }
}
