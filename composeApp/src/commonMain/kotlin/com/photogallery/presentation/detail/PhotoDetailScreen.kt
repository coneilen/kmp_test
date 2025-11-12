package com.photogallery.presentation.detail

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.rememberTransformableState
import androidx.compose.foundation.gestures.transformable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import coil3.compose.SubcomposeAsyncImage
import com.photogallery.domain.model.Photo
import com.photogallery.platform.IShareHandler
import com.photogallery.presentation.editor.PhotoEditorScreen
import com.photogallery.presentation.metadata.PhotoMetadataScreen
import com.photogallery.presentation.tags.PhotoTaggingScreen
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

/**
 * Full-screen photo detail view with zoom and pan capabilities.
 * 
 * @param photoId The ID of the photo to display
 */
data class PhotoDetailScreen(
    val photoId: Long
) : Screen {
    
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val viewModel: PhotoDetailViewModel = koinInject()
        val shareHandler: IShareHandler = koinInject()
        val scope = rememberCoroutineScope()
        
        LaunchedEffect(photoId) {
            viewModel.loadPhoto(photoId)
        }
        
        val state by viewModel.state.collectAsState()
        
        when (val currentState = state) {
            is PhotoDetailUiState.Loading -> {
                LoadingScreen(onBack = { navigator.pop() })
            }
            is PhotoDetailUiState.Loaded -> {
                PhotoDetailContent(
                    photo = currentState.photo,
                    onBack = { navigator.pop() },
                    onManageTags = { navigator.push(PhotoTaggingScreen(photoId)) },
                    onEdit = { navigator.push(PhotoEditorScreen(photoId)) },
                    onShare = {
                        scope.launch {
                            shareHandler.sharePhoto(
                                photoPath = currentState.photo.path,
                                mimeType = currentState.photo.mimeType
                            )
                        }
                    },
                    onViewMetadata = { navigator.push(PhotoMetadataScreen(photoId)) }
                )
            }
            is PhotoDetailUiState.Error -> {
                ErrorScreen(
                    message = currentState.message,
                    onBack = { navigator.pop() }
                )
            }
        }
    }
}

@Composable
private fun PhotoDetailContent(
    photo: Photo,
    onBack: () -> Unit,
    onManageTags: () -> Unit,
    onEdit: () -> Unit,
    onShare: () -> Unit,
    onViewMetadata: () -> Unit
) {
    // State for zoom and pan transformations
    var scale by remember { mutableStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    
    // Create transformable state for handling gestures
    val transformableState = rememberTransformableState { zoomChange, panChange, _ ->
        // Update scale with zoom gesture
        scale = (scale * zoomChange).coerceIn(1f, 5f)
        
        // Update offset with pan gesture
        // Only allow panning when zoomed in
        if (scale > 1f) {
            val maxOffsetX = (scale - 1f) * 500f
            val maxOffsetY = (scale - 1f) * 500f
            
            offset = Offset(
                x = (offset.x + panChange.x).coerceIn(-maxOffsetX, maxOffsetX),
                y = (offset.y + panChange.y).coerceIn(-maxOffsetY, maxOffsetY)
            )
        } else {
            // Reset offset when zoomed out
            offset = Offset.Zero
        }
    }
    
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        // Full-screen zoomable image
        SubcomposeAsyncImage(
            model = photo.path,
            contentDescription = photo.fileName,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer(
                    scaleX = scale,
                    scaleY = scale,
                    translationX = offset.x,
                    translationY = offset.y
                )
                .transformable(transformableState),
            loading = {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    androidx.compose.material3.CircularProgressIndicator()
                }
            }
        )
        
        // Back button overlay
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .align(Alignment.TopStart)
                .systemBarsPadding()
                .padding(8.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = Color.White
            )
        }
        
        // Edit button overlay
        IconButton(
            onClick = onEdit,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .systemBarsPadding()
                .padding(8.dp)
                .padding(end = 144.dp) // Space for info, share and tags buttons
        ) {
            Icon(
                imageVector = Icons.Default.Edit,
                contentDescription = "Edit",
                tint = Color.White
            )
        }
        
        // Info button overlay
        IconButton(
            onClick = onViewMetadata,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .systemBarsPadding()
                .padding(8.dp)
                .padding(end = 96.dp) // Space for share and tags buttons
        ) {
            Icon(
                imageVector = Icons.Default.Info,
                contentDescription = "View Metadata",
                tint = Color.White
            )
        }
        
        // Share button overlay
        IconButton(
            onClick = onShare,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .systemBarsPadding()
                .padding(8.dp)
                .padding(end = 48.dp) // Space for tags button
        ) {
            Icon(
                imageVector = Icons.Default.Share,
                contentDescription = "Share",
                tint = Color.White
            )
        }
        
        // Tags button overlay
        IconButton(
            onClick = onManageTags,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .systemBarsPadding()
                .padding(8.dp)
        ) {
            Text(
                text = "🏷️",
                style = MaterialTheme.typography.headlineSmall
            )
        }
    }
}

@Composable
private fun LoadingScreen(onBack: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        androidx.compose.material3.CircularProgressIndicator(
            modifier = Modifier.align(Alignment.Center),
            color = Color.White
        )
        
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .align(Alignment.TopStart)
                .systemBarsPadding()
                .padding(8.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = Color.White
            )
        }
    }
}

@Composable
private fun ErrorScreen(
    message: String,
    onBack: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
        androidx.compose.material3.Text(
            text = message,
            color = Color.White,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.align(Alignment.Center)
        )
        
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .align(Alignment.TopStart)
                .systemBarsPadding()
                .padding(8.dp)
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = Color.White
            )
        }
    }
}
