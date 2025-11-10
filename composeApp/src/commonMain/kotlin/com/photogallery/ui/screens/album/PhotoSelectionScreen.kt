package com.photogallery.ui.screens.album

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.photogallery.ui.album.PhotoSelectionState
import com.photogallery.ui.components.PhotoThumbnail

/**
 * Screen for selecting multiple photos to add to an album.
 * 
 * @param state The current UI state from PhotoSelectionViewModel
 * @param onBackClick Callback when back button is clicked
 * @param onPhotoClick Callback to toggle photo selection
 * @param onSelectAll Callback to select all photos
 * @param onClearSelection Callback to clear all selections
 * @param onConfirm Callback when user confirms selection (returns list of selected photo IDs)
 * @param modifier Modifier to be applied to the screen
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoSelectionScreen(
    state: PhotoSelectionState,
    onBackClick: () -> Unit,
    onPhotoClick: (Long) -> Unit,
    onSelectAll: () -> Unit,
    onClearSelection: () -> Unit,
    onConfirm: (List<Long>) -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    if (state.selectedPhotoIds.isNotEmpty()) {
                        Text("${state.selectedPhotoIds.size} selected")
                    } else {
                        Text("Select Photos")
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                },
                actions = {
                    if (state.availablePhotos.isNotEmpty()) {
                        if (state.selectedPhotoIds.isNotEmpty()) {
                            TextButton(onClick = onClearSelection) {
                                Text("Clear")
                            }
                        } else {
                            TextButton(onClick = onSelectAll) {
                                Text("Select All")
                            }
                        }
                    }
                }
            )
        },
        bottomBar = {
            if (state.selectedPhotoIds.isNotEmpty()) {
                BottomAppBar {
                    Button(
                        onClick = { onConfirm(state.selectedPhotoIds.toList()) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Text("Add ${state.selectedPhotoIds.size} Photo${if (state.selectedPhotoIds.size != 1) "s" else ""}")
                    }
                }
            }
        },
        modifier = modifier
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when {
                state.isLoading -> {
                    LoadingContent()
                }
                state.availablePhotos.isEmpty() -> {
                    EmptyContent()
                }
                else -> {
                    PhotoGrid(
                        photos = state.availablePhotos,
                        selectedIds = state.selectedPhotoIds,
                        onPhotoClick = onPhotoClick
                    )
                }
            }
            
            // Show error snackbar if there's an error
            state.error?.let { error ->
                ErrorSnackbar(message = error)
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
private fun EmptyContent() {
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
                text = "✓",
                style = MaterialTheme.typography.displayLarge,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            Text(
                text = "All Photos Added",
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center
            )
            Text(
                text = "All available photos are already in this album",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun PhotoGrid(
    photos: List<com.photogallery.domain.model.Photo>,
    selectedIds: Set<Long>,
    onPhotoClick: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        contentPadding = PaddingValues(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        modifier = modifier.fillMaxSize()
    ) {
        items(
            items = photos,
            key = { photo -> photo.id }
        ) { photo ->
            SelectablePhotoThumbnail(
                photo = photo,
                isSelected = photo.id in selectedIds,
                onClick = { onPhotoClick(photo.id) }
            )
        }
    }
}

@Composable
private fun SelectablePhotoThumbnail(
    photo: com.photogallery.domain.model.Photo,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Box {
        PhotoThumbnail(
            photo = photo,
            onClick = onClick
        )
        
        // Selection overlay
        if (isSelected) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.3f))
                    .border(
                        width = 3.dp,
                        color = MaterialTheme.colorScheme.primary
                    )
            )
            
            // Checkmark icon
            Icon(
                Icons.Default.CheckCircle,
                contentDescription = "Selected",
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .size(24.dp)
            )
        } else {
            // Unselected circle
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(8.dp)
                    .size(24.dp)
                    .border(
                        width = 2.dp,
                        color = Color.White,
                        shape = MaterialTheme.shapes.small
                    )
                    .background(
                        Color.Black.copy(alpha = 0.3f),
                        shape = MaterialTheme.shapes.small
                    )
            )
        }
    }
}

@Composable
private fun ErrorSnackbar(message: String) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Snackbar {
            Text(message)
        }
    }
}
