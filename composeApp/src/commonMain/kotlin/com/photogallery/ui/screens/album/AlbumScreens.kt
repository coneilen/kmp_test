package com.photogallery.ui.screens.album

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import com.photogallery.platform.IShareHandler
import com.photogallery.presentation.detail.PhotoDetailScreen
import com.photogallery.ui.album.AlbumDetailViewModel
import com.photogallery.ui.album.AlbumListViewModel
import com.photogallery.ui.album.PhotoSelectionViewModel
import kotlinx.coroutines.launch
import org.koin.compose.koinInject
import org.koin.core.parameter.parametersOf

/**
 * Voyager screen for the album list.
 */
class AlbumListScreenVoyager : Screen {
    @Composable
    override fun Content() {
        val viewModel: AlbumListViewModel = koinInject()
        val state by viewModel.state.collectAsState()
        val navigator = LocalNavigator.currentOrThrow
        
        AlbumListScreen(
            state = state,
            onAlbumClick = { album ->
                navigator.push(AlbumDetailScreenVoyager(album.id))
            },
            onCreateAlbum = {
                viewModel.showCreateDialog()
            },
            onDismissCreateDialog = {
                viewModel.dismissCreateDialog()
            },
            onConfirmCreate = { name ->
                viewModel.createAlbum(name)
            },
            onDeleteAlbum = { albumId ->
                viewModel.deleteAlbum(albumId)
            },
            onClearError = {
                viewModel.clearError()
            }
        )
    }
}

/**
 * Voyager screen for album detail.
 */
data class AlbumDetailScreenVoyager(val albumId: Long) : Screen {
    @Composable
    override fun Content() {
        val viewModel: AlbumDetailViewModel = koinInject { parametersOf(albumId) }
        val shareHandler: IShareHandler = koinInject()
        val state by viewModel.state.collectAsState()
        val navigator = LocalNavigator.currentOrThrow
        val scope = rememberCoroutineScope()
        
        // Handle album deletion - navigate back
        if (state.albumDeleted) {
            navigator.pop()
            return
        }
        
        // Handle photo selection result
        if (state.showPhotoSelection) {
            PhotoSelectionScreenVoyager(
                albumId = albumId,
                onPhotosSelected = { selectedPhotoIds ->
                    viewModel.addPhotos(selectedPhotoIds)
                    viewModel.dismissPhotoSelection()
                },
                onDismiss = {
                    viewModel.dismissPhotoSelection()
                }
            ).Content()
            return
        }
        
        AlbumDetailScreen(
            state = state,
            onBackClick = {
                navigator.pop()
            },
            onPhotoClick = { photo ->
                navigator.push(PhotoDetailScreen(photo.id))
            },
            onAddPhotos = {
                viewModel.showPhotoSelection()
            },
            onRemovePhoto = { photoId ->
                viewModel.removePhoto(photoId)
            },
            onSetCover = { photoId ->
                viewModel.setCoverPhoto(photoId)
            },
            onClearCover = {
                viewModel.clearCoverPhoto()
            },
            onDeleteAlbum = {
                viewModel.deleteAlbum()
            },
            onShareAlbum = {
                scope.launch {
                    val photoPaths = state.photos.map { it.path }
                    val mimeTypes = state.photos.map { it.mimeType }
                    shareHandler.sharePhotos(photoPaths, mimeTypes)
                }
            },
            onClearError = {
                viewModel.clearError()
            }
        )
    }
}

/**
 * Voyager screen for photo selection.
 */
data class PhotoSelectionScreenVoyager(
    val albumId: Long,
    val onPhotosSelected: (List<Long>) -> Unit,
    val onDismiss: () -> Unit
) : Screen {
    @Composable
    override fun Content() {
        val viewModel: PhotoSelectionViewModel = koinInject { parametersOf(albumId) }
        val state by viewModel.state.collectAsState()
        
        PhotoSelectionScreen(
            state = state,
            onBackClick = onDismiss,
            onPhotoClick = { photoId ->
                viewModel.togglePhotoSelection(photoId)
            },
            onSelectAll = {
                viewModel.selectAll()
            },
            onClearSelection = {
                viewModel.clearSelection()
            },
            onConfirm = { selectedPhotoIds ->
                onPhotosSelected(selectedPhotoIds)
            }
        )
    }
}
