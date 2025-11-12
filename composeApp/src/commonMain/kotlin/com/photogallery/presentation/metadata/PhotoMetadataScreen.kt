package com.photogallery.presentation.metadata

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import coil3.compose.SubcomposeAsyncImage
import org.koin.compose.koinInject
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
data class PhotoMetadataScreen(val photoId: Long) : Screen {
    @Composable
    override fun Content() {
        val viewModel: PhotoMetadataViewModel = koinInject()
        val state by viewModel.state.collectAsState()
        val navigator = LocalNavigator.currentOrThrow

        LaunchedEffect(photoId) {
            viewModel.loadMetadata(photoId)
        }

        Scaffold(
            topBar = {
                TopAppBar(
                    title = { Text("Photo Information") },
                    navigationIcon = {
                        IconButton(onClick = { navigator.pop() }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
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
                    is PhotoMetadataUiState.Loading -> {
                        CircularProgressIndicator(
                            modifier = Modifier.align(Alignment.Center)
                        )
                    }
                    is PhotoMetadataUiState.Loaded -> {
                        MetadataContent(
                            metadata = currentState.metadata
                        )
                    }
                    is PhotoMetadataUiState.Error -> {
                        Column(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = currentState.message,
                                style = MaterialTheme.typography.bodyLarge
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(onClick = { viewModel.loadMetadata(photoId) }) {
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
private fun MetadataContent(
    metadata: MetadataInfo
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
                    model = metadata.filePath,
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

        // Basic Information
        item {
            MetadataSection(
                title = "Basic Information",
                items = buildList {
                    add(MetadataItem("File Name", metadata.fileName))
                    add(MetadataItem("File Size", formatFileSize(metadata.fileSize)))
                    add(MetadataItem("Dimensions", "${metadata.width} × ${metadata.height}"))
                    add(MetadataItem("Format", metadata.mimeType))
                    add(MetadataItem("Date Taken", formatDate(metadata.dateTaken)))
                    add(MetadataItem("Date Modified", formatDate(metadata.dateModified)))
                }
            )
        }

        // Camera Information
        if (hasCameraInformation(metadata)) {
            item {
                MetadataSection(
                    title = "Camera Information",
                    items = buildList {
                        metadata.cameraMake?.let { add(MetadataItem("Make", it)) }
                        metadata.cameraModel?.let { add(MetadataItem("Model", it)) }
                        metadata.lens?.let { add(MetadataItem("Lens", it)) }
                    }
                )
            }
        }

        // Capture Settings
        if (hasCaptureSettings(metadata)) {
            item {
                MetadataSection(
                    title = "Capture Settings",
                    items = buildList {
                        metadata.iso?.let { add(MetadataItem("ISO", it.toString())) }
                        metadata.aperture?.let { add(MetadataItem("Aperture", it)) }
                        metadata.shutterSpeed?.let { add(MetadataItem("Shutter Speed", it)) }
                        metadata.focalLength?.let { add(MetadataItem("Focal Length", it)) }
                        metadata.flash?.let { add(MetadataItem("Flash", if (it) "On" else "Off")) }
                        metadata.orientation?.let { add(MetadataItem("Orientation", formatOrientation(it))) }
                    }
                )
            }
        }

        // Location
        if (metadata.latitude != null && metadata.longitude != null) {
            item {
                MetadataSection(
                    title = "Location",
                    items = buildList {
                        metadata.locationName?.let {
                            add(MetadataItem("Location", it))
                        }
                        add(MetadataItem("Latitude", String.format("%.6f", metadata.latitude)))
                        add(MetadataItem("Longitude", String.format("%.6f", metadata.longitude)))
                        metadata.altitude?.let { 
                            add(MetadataItem("Altitude", String.format("%.1f m", it)))
                        }
                    }
                )
            }
            
            // Map view
            item {
                Card(
                    modifier = Modifier.fillMaxWidth()
                ) {
                    LocationMap(
                        latitude = metadata.latitude,
                        longitude = metadata.longitude,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // File Path
        item {
            MetadataSection(
                title = "File Path",
                items = listOf(
                    MetadataItem("Path", metadata.filePath)
                )
            )
        }
    }
}

@Composable
private fun MetadataSection(
    title: String,
    items: List<MetadataItem>
) {
    Card(
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            
            Divider()
            
            items.forEach { item ->
                MetadataRow(item)
            }
        }
    }
}

@Composable
private fun MetadataRow(item: MetadataItem) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = item.label,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(0.4f)
        )
        Text(
            text = item.value,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.weight(0.6f)
        )
    }
}

private data class MetadataItem(
    val label: String,
    val value: String
)

private fun hasCameraInformation(metadata: MetadataInfo): Boolean {
    return metadata.cameraMake != null || 
           metadata.cameraModel != null || 
           metadata.lens != null
}

private fun hasCaptureSettings(metadata: MetadataInfo): Boolean {
    return metadata.iso != null || 
           metadata.aperture != null || 
           metadata.shutterSpeed != null || 
           metadata.focalLength != null ||
           metadata.flash != null ||
           metadata.orientation != null
}

private fun formatOrientation(orientation: Int): String {
    return when (orientation) {
        1 -> "Normal"
        2 -> "Flipped horizontal"
        3 -> "Rotated 180°"
        4 -> "Flipped vertical"
        5 -> "Rotated 90° CCW, flipped vertical"
        6 -> "Rotated 90° CW"
        7 -> "Rotated 90° CW, flipped vertical"
        8 -> "Rotated 90° CCW"
        else -> "Unknown ($orientation)"
    }
}

private fun formatFileSize(bytes: Long): String {
    return when {
        bytes < 1024 -> "$bytes B"
        bytes < 1024 * 1024 -> "${bytes / 1024} KB"
        bytes < 1024 * 1024 * 1024 -> String.format("%.2f MB", bytes / (1024.0 * 1024.0))
        else -> String.format("%.2f GB", bytes / (1024.0 * 1024.0 * 1024.0))
    }
}

private fun formatDate(timestamp: Long): String {
    val sdf = SimpleDateFormat("MMM dd, yyyy HH:mm:ss", Locale.getDefault())
    return sdf.format(Date(timestamp))
}
