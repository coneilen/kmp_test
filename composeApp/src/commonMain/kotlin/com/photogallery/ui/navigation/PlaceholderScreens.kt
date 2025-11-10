package com.photogallery.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.List
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import com.photogallery.domain.model.ViewMode
import com.photogallery.presentation.detail.PhotoDetailScreen
import com.photogallery.presentation.tags.TagManagementScreen
import com.photogallery.ui.screens.gallery.PhotoGalleryUiState
import com.photogallery.ui.screens.gallery.PhotoGalleryViewModel
import com.photogallery.ui.screens.gallery.PhotoGridScreen
import com.photogallery.ui.screens.gallery.PhotoListScreen
import org.koin.compose.koinInject

/**
 * Home/Gallery tab screen.
 * Displays the photo gallery in either grid or list view based on user preference.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen() {
    val viewModel: PhotoGalleryViewModel = koinInject()
    val uiState by viewModel.uiState.collectAsState()
    val navigator = LocalNavigator.currentOrThrow
    
    Scaffold(
        topBar = {
            // Top bar with view mode toggle
            if (uiState is PhotoGalleryUiState.Loaded) {
                val loadedState = uiState as PhotoGalleryUiState.Loaded
                TopAppBar(
                    title = { Text("Photos") },
                    actions = {
                        // View mode toggle button
                        IconButton(
                            onClick = {
                                val newMode = when (loadedState.viewMode) {
                                    ViewMode.GRID -> ViewMode.LIST
                                    ViewMode.LIST -> ViewMode.GRID
                                }
                                viewModel.changeViewMode(newMode)
                            }
                        ) {
                            // Show appropriate icon based on current mode
                            when (loadedState.viewMode) {
                                ViewMode.GRID -> {
                                    // Show list icon (will switch to list view)
                                    Icon(
                                        imageVector = Icons.Default.List,
                                        contentDescription = "Switch to list view"
                                    )
                                }
                                ViewMode.LIST -> {
                                    // Show grid icon (will switch to grid view)
                                    Text("⊞", style = MaterialTheme.typography.headlineMedium)
                                }
                            }
                        }
                    }
                )
            }
        }
    ) { paddingValues ->
        // Render appropriate screen based on view mode
        when (val state = uiState) {
            is PhotoGalleryUiState.Loaded -> {
                when (state.viewMode) {
                    ViewMode.GRID -> {
                        PhotoGridScreen(
                            uiState = state,
                            onPhotoClick = { photo ->
                                // Navigate to detail view
                                navigator.push(PhotoDetailScreen(photo.id))
                            },
                            onLoadMore = {
                                viewModel.loadMore()
                            },
                            onRetry = {
                                viewModel.refresh()
                            },
                            onSortSelected = { sortBy ->
                                viewModel.changeSortOrder(sortBy)
                            },
                            onToggleSortMenu = {
                                viewModel.toggleSortMenu()
                            },
                            columns = state.columns.count,
                            modifier = Modifier.padding(paddingValues)
                        )
                    }
                    ViewMode.LIST -> {
                        PhotoListScreen(
                            state = state,
                            onPhotoClick = { photoId ->
                                // Navigate to detail view
                                navigator.push(PhotoDetailScreen(photoId))
                            },
                            onLoadMore = {
                                viewModel.loadMore()
                            },
                            onRefresh = {
                                viewModel.refresh()
                            },
                            onRetry = {
                                viewModel.refresh()
                            },
                            onSortChange = { sortBy ->
                                viewModel.changeSortOrder(sortBy)
                            },
                            onToggleSortMenu = {
                                viewModel.toggleSortMenu()
                            },
                            modifier = Modifier.padding(paddingValues)
                        )
                    }
                }
            }
            is PhotoGalleryUiState.Loading -> {
                // Show loading state
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
            is PhotoGalleryUiState.Error -> {
                // Show error state
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Error: ${state.message}",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.error
                        )
                        Button(
                            onClick = { viewModel.refresh() },
                            modifier = Modifier.padding(top = 16.dp)
                        ) {
                            Text("Retry")
                        }
                    }
                }
            }
        }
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
    val navigator = LocalNavigator.currentOrThrow
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Search & Organization",
            style = MaterialTheme.typography.headlineMedium
        )
        
        Button(onClick = { navigator.push(TagManagementScreen()) }) {
            Text("Manage Tags")
        }
        
        Text(
            text = "Search functionality coming soon...",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
