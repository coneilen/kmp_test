package com.photogallery.presentation.tags

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import coil3.compose.SubcomposeAsyncImage
import com.photogallery.domain.model.Tag
import org.koin.compose.koinInject

@OptIn(ExperimentalMaterial3Api::class)
data class PhotoTaggingScreen(val photoId: Long) : Screen {
    @Composable
    override fun Content() {
        val viewModel: PhotoTaggingViewModel = koinInject()
        val state by viewModel.state.collectAsState()
        val navigator = LocalNavigator.currentOrThrow

        LaunchedEffect(photoId) {
            viewModel.loadPhotoAndTags(photoId)
        }

        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Manage Tags") },
                    navigationIcon = {
                        IconButton(onClick = { navigator.pop() }) {
                            Icon(
                                imageVector = Icons.Default.ArrowBack,
                                contentDescription = "Back"
                            )
                        }
                    }
                )
            }
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                when (val currentState = state) {
                    is PhotoTaggingUiState.Loading -> {
                        CircularProgressIndicator(
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                    is PhotoTaggingUiState.Loaded -> {
                        PhotoTaggingContent(
                            state = currentState,
                            onAddTag = { tagId -> viewModel.addTag(photoId, tagId) },
                            onRemoveTag = { tagId -> viewModel.removeTag(photoId, tagId) }
                        )

                        // Show error snackbar if present
                        currentState.error?.let { error ->
                            LaunchedEffect(error) {
                                viewModel.clearError()
                            }
                        }
                    }
                    is PhotoTaggingUiState.Error -> {
                        Column(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = currentState.message,
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(onClick = { viewModel.loadPhotoAndTags(photoId) }) {
                                Text("Retry")
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PhotoTaggingContent(
    state: PhotoTaggingUiState.Loaded,
    onAddTag: (Long) -> Unit,
    onRemoveTag: (Long) -> Unit
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Photo preview
        item {
            Card {
                SubcomposeAsyncImage(
                    model = state.photo.path,
                    contentDescription = "Photo",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp),
                    loading = {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator()
                        }
                    }
                )
            }
        }

        // Current tags section
        item {
            Text(
                text = "Current Tags",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        if (state.photoTags.isEmpty()) {
            item {
                Text(
                    text = "No tags yet",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(state.photoTags, key = { it.id }) { tag ->
                TagSelectionItem(
                    tag = tag,
                    isSelected = true,
                    onClick = { onRemoveTag(tag.id) }
                )
            }
        }

        // Available tags section
        item {
            Text(
                text = "Available Tags",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 8.dp)
            )
        }

        val availableTags = state.allTags.filter { tag ->
            !state.photoTags.any { it.id == tag.id }
        }

        if (availableTags.isEmpty()) {
            item {
                Text(
                    text = "All tags are already added",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            items(availableTags, key = { it.id }) { tag ->
                TagSelectionItem(
                    tag = tag,
                    isSelected = false,
                    onClick = { onAddTag(tag.id) }
                )
            }
        }
    }
}

@Composable
private fun TagSelectionItem(
    tag: Tag,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Color indicator
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .background(
                            color = parseColor(tag.color),
                            shape = CircleShape
                        )
                )
                
                Text(
                    text = tag.name,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                )
            }
            
            if (isSelected) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "Selected",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
fun TagChip(
    tag: Tag,
    modifier: Modifier = Modifier,
    onRemove: (() -> Unit)? = null
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = parseColor(tag.color).copy(alpha = 0.2f)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .background(
                        color = parseColor(tag.color),
                        shape = CircleShape
                    )
            )
            
            Text(
                text = tag.name,
                style = MaterialTheme.typography.bodySmall,
                color = parseColor(tag.color)
            )

            if (onRemove != null) {
                IconButton(
                    onClick = onRemove,
                    modifier = Modifier.size(16.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ArrowBack, // Use a close icon
                        contentDescription = "Remove",
                        tint = parseColor(tag.color),
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }
    }
}

private fun parseColor(hexColor: String): Color {
    return try {
        val cleanHex = hexColor.removePrefix("#")
        val colorInt = cleanHex.toLong(16)
        Color(
            red = ((colorInt shr 16) and 0xFF) / 255f,
            green = ((colorInt shr 8) and 0xFF) / 255f,
            blue = (colorInt and 0xFF) / 255f,
            alpha = 1f
        )
    } catch (e: Exception) {
        Color.Gray
    }
}
