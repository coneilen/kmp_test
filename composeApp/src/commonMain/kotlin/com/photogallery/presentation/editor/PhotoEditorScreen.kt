package com.photogallery.presentation.editor

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import coil3.compose.SubcomposeAsyncImage
import com.photogallery.domain.edit.EditOperation
import com.photogallery.platform.CropParams
import com.photogallery.platform.AdjustmentParams
import com.photogallery.platform.ImageFilter
import org.koin.compose.koinInject
import org.koin.core.parameter.parametersOf

/**
 * Voyager Screen wrapper for PhotoEditorScreen
 */
data class PhotoEditorScreen(val photoId: Long) : Screen {
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val viewModel: PhotoEditorViewModel = koinInject(parameters = { parametersOf(photoId) })

        LaunchedEffect(Unit) {
            viewModel.loadPhoto()
        }

        PhotoEditorScreenContent(
            uiState = viewModel.uiState.collectAsState().value,
            onBackClick = { navigator.pop() },
            onUndoClick = { viewModel.undo() },
            onRedoClick = { viewModel.redo() },
            onSaveClick = { viewModel.showSaveDialog() },
            onDismissSaveDialog = { viewModel.dismissSaveDialog() },
            onSaveAsNew = { quality -> viewModel.saveAsNew(quality) },
            onReplaceOriginal = { quality -> viewModel.replaceOriginal(quality) },
            onApplyCrop = { params ->
                viewModel.applyOperation(EditOperation.Crop(params))
            },
            onApplyRotate = { degrees ->
                viewModel.applyOperation(EditOperation.Rotate(degrees))
            },
            onApplyAdjustment = { params ->
                viewModel.applyOperation(EditOperation.Adjust(params))
            },
            onApplyFilter = { filter ->
                viewModel.applyOperation(EditOperation.ApplyFilter(filter))
            },
            onReset = { viewModel.reset() }
        )
    }
}

/**
 * Main editor screen composable
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PhotoEditorScreenContent(
    uiState: PhotoEditorUiState,
    onBackClick: () -> Unit,
    onUndoClick: () -> Unit,
    onRedoClick: () -> Unit,
    onSaveClick: () -> Unit,
    onDismissSaveDialog: () -> Unit,
    onSaveAsNew: (quality: Int) -> Unit,
    onReplaceOriginal: (quality: Int) -> Unit,
    onApplyCrop: (CropParams) -> Unit,
    onApplyRotate: (Int) -> Unit,
    onApplyAdjustment: (AdjustmentParams) -> Unit,
    onApplyFilter: (ImageFilter) -> Unit,
    onReset: () -> Unit
) {
    var selectedTool by remember { mutableStateOf(EditorTool.ADJUST) }

    Scaffold(
        topBar = {
            EditorTopBar(
                canUndo = (uiState as? PhotoEditorUiState.Editing)?.session?.canUndo ?: false,
                canRedo = (uiState as? PhotoEditorUiState.Editing)?.session?.canRedo ?: false,
                hasChanges = (uiState as? PhotoEditorUiState.Editing)?.session?.hasChanges ?: false,
                onBackClick = onBackClick,
                onUndoClick = onUndoClick,
                onRedoClick = onRedoClick,
                onSaveClick = onSaveClick,
                onResetClick = onReset
            )
        },
        bottomBar = {
            EditorBottomBar(
                selectedTool = selectedTool,
                onToolSelected = { selectedTool = it }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            when (uiState) {
                is PhotoEditorUiState.Loading -> {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center)
                    )
                }

                is PhotoEditorUiState.Editing -> {
                    Column(
                        modifier = Modifier.fillMaxSize()
                    ) {
                        // Photo preview - takes up most of the screen
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.Center
                        ) {
                            SubcomposeAsyncImage(
                                model = uiState.previewPath,
                                contentDescription = "Photo preview",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize(),
                                loading = {
                                    CircularProgressIndicator(
                                        modifier = Modifier.align(Alignment.Center)
                                    )
                                },
                                error = {
                                    Text(
                                        text = "Failed to load preview",
                                        color = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.align(Alignment.Center)
                                    )
                                }
                            )
                        }

                        // Tool panel - shows controls based on selected tool
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            when (selectedTool) {
                                EditorTool.CROP -> {
                                    CropToolPanel(
                                        onApply = onApplyCrop
                                    )
                                }

                                EditorTool.ROTATE -> {
                                    RotateToolPanel(
                                        onApply = onApplyRotate
                                    )
                                }

                                EditorTool.ADJUST -> {
                                    AdjustmentToolPanel(
                                        onApply = onApplyAdjustment
                                    )
                                }

                                EditorTool.FILTER -> {
                                    FilterToolPanel(
                                        onApply = onApplyFilter
                                    )
                                }
                            }
                        }
                    }
                }

                is PhotoEditorUiState.Saving -> {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        CircularProgressIndicator()
                        Spacer(modifier = Modifier.height(16.dp))
                        Text("Saving...")
                    }
                }

                is PhotoEditorUiState.Saved -> {
                    // This state should trigger navigation back
                    LaunchedEffect(Unit) {
                        onBackClick()
                    }
                }

                is PhotoEditorUiState.Error -> {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = uiState.message,
                            color = MaterialTheme.colorScheme.error,
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(onClick = onBackClick) {
                            Text("Go Back")
                        }
                    }
                }
            }
            
            // Show save dialog when in Editing state with showSaveDialog = true
            if (uiState is PhotoEditorUiState.Editing && uiState.showSaveDialog) {
                SaveOptionsDialog(
                    onDismiss = onDismissSaveDialog,
                    onSaveAsNew = onSaveAsNew,
                    onReplaceOriginal = onReplaceOriginal
                )
            }
        }
    }
}

/**
 * Top app bar with editing controls
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EditorTopBar(
    canUndo: Boolean,
    canRedo: Boolean,
    hasChanges: Boolean,
    onBackClick: () -> Unit,
    onUndoClick: () -> Unit,
    onRedoClick: () -> Unit,
    onSaveClick: () -> Unit,
    onResetClick: () -> Unit
) {
    TopAppBar(
        title = { Text("Edit Photo") },
        navigationIcon = {
            IconButton(onClick = onBackClick) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back"
                )
            }
        },
        actions = {
            // Reset button
            IconButton(
                onClick = onResetClick,
                enabled = hasChanges
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "Reset"
                )
            }

            // Undo button  
            IconButton(
                onClick = onUndoClick,
                enabled = canUndo
            ) {
                Text("↶") // Unicode undo arrow
            }

            // Redo button
            IconButton(
                onClick = onRedoClick,
                enabled = canRedo
            ) {
                Text("↷") // Unicode redo arrow
            }

            // Save button
            IconButton(
                onClick = onSaveClick,
                enabled = hasChanges
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = "Save"
                )
            }
        }
    )
}

/**
 * Bottom navigation bar with tool selection
 */
@Composable
fun EditorBottomBar(
    selectedTool: EditorTool,
    onToolSelected: (EditorTool) -> Unit
) {
    NavigationBar {
        EditorTool.entries.forEach { tool ->
            NavigationBarItem(
                icon = {
                    when (tool) {
                        EditorTool.CROP -> Text("✂️")
                        EditorTool.ROTATE -> Text("🔄")
                        EditorTool.ADJUST -> Text("⚙️")
                        EditorTool.FILTER -> Text("🎨")
                    }
                },
                label = { Text(tool.name) },
                selected = selectedTool == tool,
                onClick = { onToolSelected(tool) }
            )
        }
    }
}

/**
 * Editor tool types
 */
enum class EditorTool {
    CROP,
    ROTATE,
    ADJUST,
    FILTER
}

/**
 * Crop tool control panel
 */
@Composable
fun CropToolPanel(
    onApply: (CropParams) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Crop Tool",
            style = MaterialTheme.typography.titleMedium
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Crop functionality coming soon",
            style = MaterialTheme.typography.bodyMedium
        )
    }
}

/**
 * Rotate tool control panel
 */
@Composable
fun RotateToolPanel(
    onApply: (Int) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = "Rotate",
            style = MaterialTheme.typography.titleMedium
        )
        Spacer(modifier = Modifier.height(16.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Button(onClick = { onApply(90) }) {
                Text("90°")
            }
            Button(onClick = { onApply(180) }) {
                Text("180°")
            }
            Button(onClick = { onApply(270) }) {
                Text("270°")
            }
        }
    }
}

/**
 * Adjustment tool control panel with sliders
 */
@Composable
fun AdjustmentToolPanel(
    onApply: (AdjustmentParams) -> Unit
) {
    var brightness by remember { mutableFloatStateOf(0f) }
    var contrast by remember { mutableFloatStateOf(0f) }
    var saturation by remember { mutableFloatStateOf(0f) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        // Brightness slider
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Brightness")
                Text("${brightness.toInt()}")
            }
            Slider(
                value = brightness,
                onValueChange = { brightness = it },
                valueRange = -100f..100f,
                onValueChangeFinished = {
                    onApply(
                        AdjustmentParams(
                            brightness = brightness,
                            contrast = contrast,
                            saturation = saturation
                        )
                    )
                }
            )
        }

        // Contrast slider
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Contrast")
                Text("${contrast.toInt()}")
            }
            Slider(
                value = contrast,
                onValueChange = { contrast = it },
                valueRange = -100f..100f,
                onValueChangeFinished = {
                    onApply(
                        AdjustmentParams(
                            brightness = brightness,
                            contrast = contrast,
                            saturation = saturation
                        )
                    )
                }
            )
        }

        // Saturation slider
        Column {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Saturation")
                Text("${saturation.toInt()}")
            }
            Slider(
                value = saturation,
                onValueChange = { saturation = it },
                valueRange = -100f..100f,
                onValueChangeFinished = {
                    onApply(
                        AdjustmentParams(
                            brightness = brightness,
                            contrast = contrast,
                            saturation = saturation
                        )
                    )
                }
            )
        }
    }
}

/**
 * Filter tool control panel with filter gallery
 */
@Composable
fun FilterToolPanel(
    onApply: (ImageFilter) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        Text(
            text = "Filters",
            style = MaterialTheme.typography.titleMedium
        )
        Spacer(modifier = Modifier.height(16.dp))

        // Simple grid of filter buttons
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterButton(
                    name = "Grayscale",
                    filter = ImageFilter.GRAYSCALE,
                    onApply = onApply,
                    modifier = Modifier.weight(1f)
                )
                FilterButton(
                    name = "Sepia",
                    filter = ImageFilter.SEPIA,
                    onApply = onApply,
                    modifier = Modifier.weight(1f)
                )
                FilterButton(
                    name = "Vintage",
                    filter = ImageFilter.VINTAGE,
                    onApply = onApply,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterButton(
                    name = "Cool",
                    filter = ImageFilter.COOL,
                    onApply = onApply,
                    modifier = Modifier.weight(1f)
                )
                FilterButton(
                    name = "Warm",
                    filter = ImageFilter.WARM,
                    onApply = onApply,
                    modifier = Modifier.weight(1f)
                )
                // Empty space for visual balance
                Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
fun FilterButton(
    name: String,
    filter: ImageFilter,
    onApply: (ImageFilter) -> Unit,
    modifier: Modifier = Modifier
) {
    Button(
        onClick = { onApply(filter) },
        modifier = modifier
    ) {
        Text(name)
    }
}
