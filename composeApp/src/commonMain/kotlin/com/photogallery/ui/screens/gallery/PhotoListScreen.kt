package com.photogallery.ui.screens.gallery

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.*
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.photogallery.domain.repository.SortBy
import com.photogallery.ui.components.PhotoListItem
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.map

/**
 * Screen that displays photos in a list view format.
 * Shows larger thumbnails with metadata (date, size, dimensions).
 *
 * @param state UI state containing photos and configuration
 * @param onPhotoClick Callback when a photo is clicked
 * @param onLoadMore Callback to load more photos (pagination)
 * @param onRefresh Callback to refresh the photo list
 * @param onRetry Callback to retry loading after an error
 * @param onSortChange Callback when sort order changes
 * @param onToggleSortMenu Callback to toggle sort menu visibility
 * @param modifier Optional modifier
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoListScreen(
    state: PhotoGalleryUiState,
    onPhotoClick: (Long) -> Unit,
    onLoadMore: () -> Unit,
    onRefresh: () -> Unit,
    onRetry: () -> Unit,
    onSortChange: (SortBy) -> Unit,
    onToggleSortMenu: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        floatingActionButton = {
            // Sort menu FAB
            if (state is PhotoGalleryUiState.Loaded) {
                FloatingActionButton(
                    onClick = onToggleSortMenu
                ) {
                    Text("⇅") // Sort icon
                }
            }
        }
    ) { paddingValues ->
        when (state) {
            is PhotoGalleryUiState.Loading -> {
                // Loading state
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }
            
            is PhotoGalleryUiState.Loaded -> {
                // Pull-to-refresh wrapper
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                ) {
                    PullToRefreshBox(
                        isRefreshing = state.isRefreshing,
                        onRefresh = onRefresh,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        if (state.photos.isEmpty()) {
                            // Empty state
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "No photos found",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        } else {
                            // List of photos
                            val listState = rememberLazyListState()
                            
                            LazyColumn(
                                state = listState,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                items(
                                    items = state.photos,
                                    key = { it.id }
                                ) { photo ->
                                    PhotoListItem(
                                        photo = photo,
                                        onClick = { onPhotoClick(photo.id) }
                                    )
                                }
                                
                                // Loading more indicator
                                if (state.isLoadingMore) {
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
                            
                            // Trigger load more when near bottom
                            LaunchedEffect(listState) {
                                snapshotFlow {
                                    val layoutInfo = listState.layoutInfo
                                    val lastVisibleItem = layoutInfo.visibleItemsInfo.lastOrNull()
                                    val totalItems = layoutInfo.totalItemsCount
                                    lastVisibleItem?.index ?: 0 >= totalItems - 5
                                }.collect { nearBottom ->
                                    if (nearBottom && !state.isLoadingMore) {
                                        onLoadMore()
                                    }
                                }
                            }
                        }
                    }
                }
                
                // Sort menu bottom sheet
                if (state.showSortMenu) {
                    SortMenuBottomSheet(
                        currentSort = state.currentSort,
                        onSortSelected = onSortChange,
                        onDismiss = onToggleSortMenu
                    )
                }
            }
            
            is PhotoGalleryUiState.Error -> {
                // Error state
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Text(
                            text = "Error: ${state.message}",
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.error
                        )
                        Button(onClick = onRetry) {
                            Text("Retry")
                        }
                    }
                }
            }
        }
    }
}
