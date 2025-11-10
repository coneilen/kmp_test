package com.photogallery.ui.screens.gallery

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.photogallery.domain.model.Photo
import com.photogallery.domain.repository.SortBy
import com.photogallery.ui.components.PhotoThumbnail

/**
 * A composable that displays a grid of photo thumbnails.
 * Supports lazy loading with pagination, pull-to-refresh, and sort menu.
 *
 * @param uiState The current UI state (Loading, Loaded, Error)
 * @param onPhotoClick Callback when a photo is clicked
 * @param onLoadMore Callback when more photos should be loaded (pagination)
 * @param onRefresh Callback when pull-to-refresh is triggered
 * @param onRetry Callback when retry button is clicked (after error)
 * @param onSortSelected Callback when a sort order is selected
 * @param onToggleSortMenu Callback when the sort menu should be toggled
 * @param modifier Modifier to be applied to the grid
 * @param columns Number of columns in the grid (default: 3)
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoGridScreen(
    uiState: PhotoGalleryUiState,
    onPhotoClick: (Photo) -> Unit,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
    onSortSelected: (SortBy) -> Unit,
    onToggleSortMenu: () -> Unit,
    modifier: Modifier = Modifier,
    columns: Int = 3
) {
    Scaffold(
        floatingActionButton = {
            // Show sort FAB only when photos are loaded
            if (uiState is PhotoGalleryUiState.Loaded) {
                FloatingActionButton(onClick = onToggleSortMenu) {
                    Text("⇅", style = MaterialTheme.typography.titleLarge)
                }
            }
        },
        modifier = modifier
    ) { paddingValues ->
        Box(modifier = Modifier.fillMaxSize().padding(paddingValues)) {
            when (uiState) {
                is PhotoGalleryUiState.Loading -> {
                    // Show loading indicator
                    LoadingContent()
                }
                is PhotoGalleryUiState.Loaded -> {
                    // Show photo grid with pull-to-refresh
                    PullToRefreshBox(
                        isRefreshing = uiState.isRefreshing,
                        onRefresh = onRetry,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        PhotoGrid(
                            photos = uiState.photos,
                            isLoadingMore = uiState.isLoadingMore,
                            onPhotoClick = onPhotoClick,
                            onLoadMore = onLoadMore,
                            columns = columns,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    
                    // Show sort menu if visible
                    if (uiState.showSortMenu) {
                        SortMenuBottomSheet(
                            currentSort = uiState.currentSort,
                            onSortSelected = onSortSelected,
                            onDismiss = onToggleSortMenu
                        )
                    }
                }
                is PhotoGalleryUiState.Error -> {
                    // Show error message
                    ErrorContent(
                        message = uiState.message,
                        onRetry = onRetry
                    )
                }
            }
        }
    }
}

@Composable
private fun LoadingContent() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            CircularProgressIndicator()
            Text(
                text = "Loading photos...",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ErrorContent(
    message: String,
    onRetry: () -> Unit
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.padding(32.dp)
        ) {
            Text(
                text = "⚠",
                style = MaterialTheme.typography.displayLarge,
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.error,
                textAlign = TextAlign.Center
            )
            Button(onClick = onRetry) {
                Text("Retry")
            }
        }
    }
}

@Composable
private fun PhotoGrid(
    photos: List<Photo>,
    isLoadingMore: Boolean,
    onPhotoClick: (Photo) -> Unit,
    onLoadMore: () -> Unit,
    columns: Int,
    modifier: Modifier = Modifier
) {
    val gridState = rememberLazyGridState()
    
    // Trigger load more when near the end of the list
    val shouldLoadMore by remember {
        derivedStateOf {
            val lastVisibleItem = gridState.layoutInfo.visibleItemsInfo.lastOrNull()
            val totalItems = gridState.layoutInfo.totalItemsCount
            
            // Load more when we're within 5 items of the end
            lastVisibleItem != null && 
                lastVisibleItem.index >= totalItems - 5 && 
                !isLoadingMore &&
                totalItems > 0
        }
    }
    
    LaunchedEffect(shouldLoadMore) {
        if (shouldLoadMore) {
            onLoadMore()
        }
    }
    
    if (photos.isEmpty() && !isLoadingMore) {
        // Empty state
        EmptyContent()
    } else {
        LazyVerticalGrid(
            columns = GridCells.Fixed(columns),
            state = gridState,
            contentPadding = PaddingValues(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
            modifier = modifier
        ) {
            items(
                items = photos,
                key = { photo -> photo.id }
            ) { photo ->
                PhotoThumbnail(
                    photo = photo,
                    onClick = { onPhotoClick(photo) }
                )
            }
            
            // Show loading indicator at the bottom when loading more
            if (isLoadingMore) {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyContent() {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(32.dp)
        ) {
            Text(
                text = "No photos found",
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = "Start by indexing your photo library",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}
