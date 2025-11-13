package com.photogallery.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.List
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import com.photogallery.domain.model.ViewMode
import com.photogallery.domain.repository.PreferencesRepository
import com.photogallery.ui.permissions.RequestStoragePermission
import com.photogallery.presentation.detail.PhotoDetailScreen
import com.photogallery.presentation.tags.TagManagementScreen
import com.photogallery.ui.screens.gallery.CombinedProgressBanner
import com.photogallery.ui.screens.gallery.PhotoGalleryUiState
import com.photogallery.ui.screens.gallery.PhotoGalleryViewModel
import com.photogallery.ui.screens.gallery.PhotoGridScreen
import com.photogallery.ui.screens.gallery.PhotoListScreen
import org.koin.compose.koinInject
import kotlinx.coroutines.launch

/**
 * Home/Gallery tab screen.
 * Displays the photo gallery in either grid or list view based on user preference.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen() {
    val viewModel: PhotoGalleryViewModel = koinInject()
    val uiState by viewModel.uiState.collectAsState()
    val aiTaggingProgress by viewModel.aiTaggingProgress.collectAsState()
    val geolocationProgress by viewModel.geolocationProgress.collectAsState()
    val navigator = LocalNavigator.currentOrThrow
    
    // Force recomposition when progress updates, even if tab is not active
    LaunchedEffect(aiTaggingProgress, geolocationProgress) {
        // This effect will run whenever progress changes,
        // ensuring the banner appears immediately
    }
    
    // Track permission state
    var permissionGranted by remember { mutableStateOf(false) }
    var permissionRequested by remember { mutableStateOf(false) }
    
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
        // Show permission request if not granted
        if (!permissionGranted && !permissionRequested) {
            RequestStoragePermission { granted ->
                permissionRequested = true
                permissionGranted = granted
                if (granted) {
                    viewModel.indexPhotosIfNeeded()
                }
            }
        }
        
        // Show permission denied message if permission was denied
        if (permissionRequested && !permissionGranted) {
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
                        text = "Storage permission is required to access photos",
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(16.dp)
                    )
                    Button(
                        onClick = {
                            permissionRequested = false
                        }
                    ) {
                        Text("Request Permission Again")
                    }
                }
            }
        } else if (permissionGranted) {
            // Column to stack progress banner and content
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                // Combined progress banner for both workers (only visible when processing)
                CombinedProgressBanner(
                    aiTaggingProgress = aiTaggingProgress,
                    geolocationProgress = geolocationProgress
                )
                
                // Main content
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
                                modifier = Modifier.fillMaxSize()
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
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }
                is PhotoGalleryUiState.Loading -> {
                    // Show loading state
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
                is PhotoGalleryUiState.Error -> {
                    // Show error state
                    Box(
                        modifier = Modifier.fillMaxSize(),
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
            } // Close Column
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
 * Search tab screen.
 * Displays search functionality with filters.
 */
@Composable
fun SearchScreen() {
    // Directly show the search screen content
    val viewModel: com.photogallery.presentation.search.SearchViewModel = koinInject()
    val navigator = LocalNavigator.currentOrThrow
    
    com.photogallery.presentation.search.SearchScreen(
        viewModel = viewModel,
        onPhotoClick = { photo ->
            navigator.push(PhotoDetailScreen(photo.id))
        }
    )
}

/**
 * Settings tab screen.
 * Displays app settings and tag management.
 */
@Composable
fun SettingsScreen() {
    val navigator = LocalNavigator.currentOrThrow
    val preferencesRepository: PreferencesRepository = koinInject()
    val scope = rememberCoroutineScope()
    
    // Observe AI tagging preference
    val aiTaggingEnabled by preferencesRepository.observeAITaggingEnabled()
        .collectAsState(initial = true)
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "Settings",
            style = MaterialTheme.typography.headlineMedium
        )
        
        // AI Features Section
        Card(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                Text(
                    text = "AI Features",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                
                // AI Auto-Tagging Toggle
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "AI Auto-Tagging",
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Text(
                            text = "Automatically analyze and tag photos in background",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                    
                    Switch(
                        checked = aiTaggingEnabled,
                        onCheckedChange = { enabled ->
                            scope.launch {
                                preferencesRepository.setAITaggingEnabled(enabled)
                            }
                        },
                        modifier = Modifier.padding(start = 16.dp)
                    )
                }
            }
        }
        
        // Tag Management Section
        Card(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                Text(
                    text = "Organization",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                
                Button(
                    onClick = { navigator.push(TagManagementScreen()) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Manage Tags")
                }
            }
        }
        
        // About Section
        Card(
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp)
            ) {
                Text(
                    text = "About",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
                
                Text(
                    text = "Photo Gallery App",
                    style = MaterialTheme.typography.bodyLarge,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
                
                Text(
                    text = "Version 1.0.0",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
                
                Spacer(modifier = Modifier.height(8.dp))
                
                Text(
                    text = "AI tagging uses on-device machine learning to automatically identify and tag photos. All processing happens locally on your device for privacy.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
