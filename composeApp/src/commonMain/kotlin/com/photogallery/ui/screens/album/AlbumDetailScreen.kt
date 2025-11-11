package com.photogallery.ui.screens.album

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.photogallery.domain.model.Photo
import com.photogallery.ui.album.AlbumDetailState
import com.photogallery.ui.components.PhotoThumbnail

/**
 * Screen displaying photos within an album with management options.
 * 
 * @param state The current UI state from AlbumDetailViewModel
 * @param onBackClick Callback when back button is clicked
 * @param onPhotoClick Callback when a photo is clicked
 * @param onAddPhotos Callback to show photo selection
 * @param onRemovePhoto Callback when removing a photo from album
 * @param onSetCover Callback to set a photo as album cover
 * @param onClearCover Callback to clear the album cover
 * @param onDeleteAlbum Callback to delete the album
 * @param onClearError Callback to clear error message
 * @param modifier Modifier to be applied to the screen
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AlbumDetailScreen(
    state: AlbumDetailState,
    onBackClick: () -> Unit,
    onPhotoClick: (Photo) -> Unit,
    onAddPhotos: () -> Unit,
    onRemovePhoto: (Long) -> Unit,
    onSetCover: (Long) -> Unit,
    onClearCover: () -> Unit,
    onDeleteAlbum: () -> Unit,
    onShareAlbum: () -> Unit,
    onClearError: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showMenu by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(state.album?.name ?: "Album")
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
                    IconButton(onClick = { showMenu = true }) {
                        Icon(
                            Icons.Default.MoreVert,
                            contentDescription = "More options"
                        )
                    }
                    
                    DropdownMenu(
                        expanded = showMenu,
                        onDismissRequest = { showMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Share Album") },
                            onClick = {
                                showMenu = false
                                onShareAlbum()
                            },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.Share,
                                    contentDescription = null
                                )
                            },
                            enabled = state.photos.isNotEmpty()
                        )
                        DropdownMenuItem(
                            text = { Text("Delete Album") },
                            onClick = {
                                showMenu = false
                                showDeleteDialog = true
                            },
                            leadingIcon = {
                                Icon(
                                    Icons.Default.Delete,
                                    contentDescription = null
                                )
                            }
                        )
                        if (state.album?.coverPhotoId != null) {
                            DropdownMenuItem(
                                text = { Text("Clear Cover Photo") },
                                onClick = {
                                    showMenu = false
                                    onClearCover()
                                }
                            )
                        }
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = onAddPhotos) {
                Icon(Icons.Default.Add, contentDescription = "Add Photos")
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
                state.photos.isEmpty() -> {
                    EmptyContent(onAddPhotos)
                }
                else -> {
                    PhotoGrid(
                        photos = state.photos,
                        coverPhotoId = state.album?.coverPhotoId,
                        onPhotoClick = onPhotoClick,
                        onRemovePhoto = onRemovePhoto,
                        onSetCover = onSetCover
                    )
                }
            }
            
            // Show error snackbar if there's an error
            state.error?.let { error ->
                ErrorSnackbar(
                    message = error,
                    onDismiss = onClearError
                )
            }
        }
    }
    
    // Delete confirmation dialog
    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete Album?") },
            text = { Text("This will delete the album but keep all photos in your gallery.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteDialog = false
                        onDeleteAlbum()
                    }
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancel")
                }
            }
        )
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
                text = "Loading album...",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun EmptyContent(onAddPhotos: () -> Unit) {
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
                text = "📷",
                style = MaterialTheme.typography.displayLarge,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            Text(
                text = "No Photos in Album",
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Add photos to this album to get started",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Button(
                onClick = onAddPhotos,
                modifier = Modifier.padding(top = 8.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Add Photos")
            }
        }
    }
}

@Composable
private fun PhotoGrid(
    photos: List<Photo>,
    coverPhotoId: Long?,
    onPhotoClick: (Photo) -> Unit,
    onRemovePhoto: (Long) -> Unit,
    onSetCover: (Long) -> Unit,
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
            PhotoThumbnailWithMenu(
                photo = photo,
                isCover = photo.id == coverPhotoId,
                onClick = { onPhotoClick(photo) },
                onRemove = { onRemovePhoto(photo.id) },
                onSetCover = { onSetCover(photo.id) }
            )
        }
    }
}

@Composable
private fun PhotoThumbnailWithMenu(
    photo: Photo,
    isCover: Boolean,
    onClick: () -> Unit,
    onRemove: () -> Unit,
    onSetCover: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }
    
    Box {
        PhotoThumbnail(
            photo = photo,
            onClick = onClick,
            onLongClick = { showMenu = true }
        )
        
        // Show badge if this is the cover photo
        if (isCover) {
            Surface(
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
            ) {
                Text(
                    text = "Cover",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }
        
        // Context menu
        DropdownMenu(
            expanded = showMenu,
            onDismissRequest = { showMenu = false }
        ) {
            if (!isCover) {
                DropdownMenuItem(
                    text = { Text("Set as Cover") },
                    onClick = {
                        showMenu = false
                        onSetCover()
                    }
                )
            }
            DropdownMenuItem(
                text = { Text("Remove from Album") },
                onClick = {
                    showMenu = false
                    onRemove()
                }
            )
        }
    }
}

@Composable
private fun ErrorSnackbar(
    message: String,
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Snackbar(
            action = {
                TextButton(onClick = onDismiss) {
                    Text("Dismiss")
                }
            }
        ) {
            Text(message)
        }
    }
}
