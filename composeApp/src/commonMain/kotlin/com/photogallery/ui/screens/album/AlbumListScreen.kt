package com.photogallery.ui.screens.album

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.photogallery.domain.model.Album
import com.photogallery.ui.album.AlbumListState
import com.photogallery.ui.components.AlbumCard

/**
 * Screen that displays a grid of albums with create functionality.
 * 
 * @param state The current UI state from AlbumListViewModel
 * @param onAlbumClick Callback when an album is clicked
 * @param onCreateAlbum Callback to show create album dialog
 * @param onDismissCreateDialog Callback to dismiss create dialog
 * @param onConfirmCreate Callback when user confirms album creation
 * @param onDeleteAlbum Callback when user deletes an album
 * @param onClearError Callback to clear error message
 * @param modifier Modifier to be applied to the screen
 */
@Composable
fun AlbumListScreen(
    state: AlbumListState,
    onAlbumClick: (Album) -> Unit,
    onCreateAlbum: () -> Unit,
    onDismissCreateDialog: () -> Unit,
    onConfirmCreate: (String) -> Unit,
    onDeleteAlbum: (Long) -> Unit,
    onClearError: () -> Unit,
    modifier: Modifier = Modifier
) {
    Scaffold(
        floatingActionButton = {
            FloatingActionButton(onClick = onCreateAlbum) {
                Icon(Icons.Default.Add, contentDescription = "Create Album")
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
                state.albums.isEmpty() -> {
                    EmptyContent(onCreateAlbum)
                }
                else -> {
                    AlbumGrid(
                        albums = state.albums,
                        onAlbumClick = onAlbumClick,
                        onDeleteAlbum = onDeleteAlbum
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
    
    // Show create album dialog
    if (state.showCreateDialog) {
        CreateAlbumDialog(
            onDismiss = onDismissCreateDialog,
            onConfirm = onConfirmCreate,
            error = state.error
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
                text = "Loading albums...",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun EmptyContent(onCreateAlbum: () -> Unit) {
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
                text = "📁",
                style = MaterialTheme.typography.displayLarge,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            Text(
                text = "No Albums Yet",
                style = MaterialTheme.typography.headlineMedium,
                textAlign = TextAlign.Center
            )
            Text(
                text = "Create your first album to organize your photos",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Button(
                onClick = onCreateAlbum,
                modifier = Modifier.padding(top = 8.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Create Album")
            }
        }
    }
}

@Composable
private fun AlbumGrid(
    albums: List<Album>,
    onAlbumClick: (Album) -> Unit,
    onDeleteAlbum: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        contentPadding = PaddingValues(16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = modifier.fillMaxSize()
    ) {
        items(
            items = albums,
            key = { album -> album.id }
        ) { album ->
            AlbumCard(
                album = album,
                onClick = { onAlbumClick(album) },
                onDelete = { onDeleteAlbum(album.id) }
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
