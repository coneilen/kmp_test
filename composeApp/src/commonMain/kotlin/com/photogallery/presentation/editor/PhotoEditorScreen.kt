package com.photogallery.presentation.editor

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.IntSize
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
                            var imageSize by remember { mutableStateOf<IntSize?>(null) }
                            
                            SubcomposeAsyncImage(
                                model = uiState.previewPath,
                                contentDescription = "Photo preview",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .onSizeChanged { size ->
                                        // This gives us the container size, not image size
                                        // We need to calculate the actual image display bounds
                                    },
                                onSuccess = { state ->
                                    val intrinsicSize = state.painter.intrinsicSize
                                    imageSize = IntSize(
                                        intrinsicSize.width.toInt(),
                                        intrinsicSize.height.toInt()
                                    )
                                },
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
                            
                            // Crop overlay when crop tool is selected
                            if (selectedTool == EditorTool.CROP && imageSize != null) {
                                CropOverlay(
                                    imageSize = imageSize!!,
                                    onCropApplied = onApplyCrop
                                )
                            }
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
                                    // Crop tool doesn't need bottom panel - overlay handles it
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "Drag corners to resize • Drag center to move",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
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
 * Crop tool control panel with aspect ratio presets
 */
@Composable
fun CropToolPanel(
    onApply: (CropParams) -> Unit
) {
    var selectedAspectRatio by remember { mutableStateOf<AspectRatio?>(null) }
    
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        Text(
            text = "Crop Aspect Ratio",
            style = MaterialTheme.typography.titleMedium
        )
        
        Spacer(modifier = Modifier.height(8.dp))
        
        // Aspect ratio presets
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AspectRatioButton(
                    label = "Free",
                    aspectRatio = AspectRatio.Free,
                    selected = selectedAspectRatio == AspectRatio.Free,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        selectedAspectRatio = AspectRatio.Free
                        // Apply free crop with default 10% margins
                        onApply(CropParams(x = 0, y = 0, width = 100, height = 100))
                    }
                )
                AspectRatioButton(
                    label = "Square\n1:1",
                    aspectRatio = AspectRatio.Square,
                    selected = selectedAspectRatio == AspectRatio.Square,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        selectedAspectRatio = AspectRatio.Square
                        // Apply 1:1 crop (will be centered in image)
                        onApply(CropParams(x = 0, y = 0, width = 100, height = 100))
                    }
                )
            }
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AspectRatioButton(
                    label = "Portrait\n3:4",
                    aspectRatio = AspectRatio.Portrait_3_4,
                    selected = selectedAspectRatio == AspectRatio.Portrait_3_4,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        selectedAspectRatio = AspectRatio.Portrait_3_4
                        onApply(CropParams(x = 0, y = 0, width = 75, height = 100))
                    }
                )
                AspectRatioButton(
                    label = "Landscape\n4:3",
                    aspectRatio = AspectRatio.Landscape_4_3,
                    selected = selectedAspectRatio == AspectRatio.Landscape_4_3,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        selectedAspectRatio = AspectRatio.Landscape_4_3
                        onApply(CropParams(x = 0, y = 0, width = 100, height = 75))
                    }
                )
            }
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AspectRatioButton(
                    label = "Portrait\n9:16",
                    aspectRatio = AspectRatio.Portrait_9_16,
                    selected = selectedAspectRatio == AspectRatio.Portrait_9_16,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        selectedAspectRatio = AspectRatio.Portrait_9_16
                        onApply(CropParams(x = 0, y = 0, width = 56, height = 100))
                    }
                )
                AspectRatioButton(
                    label = "Landscape\n16:9",
                    aspectRatio = AspectRatio.Landscape_16_9,
                    selected = selectedAspectRatio == AspectRatio.Landscape_16_9,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        selectedAspectRatio = AspectRatio.Landscape_16_9
                        onApply(CropParams(x = 0, y = 0, width = 100, height = 56))
                    }
                )
            }
        }
        
        if (selectedAspectRatio != null) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Selected: ${selectedAspectRatio?.displayName}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

/**
 * Aspect ratio presets for cropping
 */
private enum class AspectRatio(val displayName: String) {
    Free("Free Form"),
    Square("Square (1:1)"),
    Portrait_3_4("Portrait (3:4)"),
    Landscape_4_3("Landscape (4:3)"),
    Portrait_9_16("Portrait (9:16)"),
    Landscape_16_9("Landscape (16:9)")
}

/**
 * Button for selecting aspect ratio
 */
@Composable
private fun AspectRatioButton(
    label: String,
    aspectRatio: AspectRatio,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Button(
        onClick = onClick,
        modifier = modifier.height(64.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (selected) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.surfaceVariant
            },
            contentColor = if (selected) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            }
        )
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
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

/**
 * Interactive crop overlay with draggable region
 */
@Composable
fun CropOverlay(
    imageSize: IntSize,
    onCropApplied: (CropParams) -> Unit
) {
    var cropRegion by remember { 
        mutableStateOf(CropRegion(
            left = 0.1f,
            top = 0.1f,
            right = 0.9f,
            bottom = 0.9f
        ))
    }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }
    
    // Calculate where the image actually displays within the container (accounting for ContentScale.Fit)
    val imageBounds = remember(containerSize, imageSize) {
        if (containerSize.width == 0 || containerSize.height == 0) return@remember null
        
        val containerAspect = containerSize.width.toFloat() / containerSize.height
        val imageAspect = imageSize.width.toFloat() / imageSize.height
        
        if (imageAspect > containerAspect) {
            // Image is wider - fit to width, letterbox top/bottom
            val displayWidth = containerSize.width.toFloat()
            val displayHeight = containerSize.width / imageAspect
            val offsetY = (containerSize.height - displayHeight) / 2f
            ImageBounds(0f, offsetY, displayWidth, displayHeight)
        } else {
            // Image is taller - fit to height, letterbox left/right
            val displayHeight = containerSize.height.toFloat()
            val displayWidth = containerSize.height * imageAspect
            val offsetX = (containerSize.width - displayWidth) / 2f
            ImageBounds(offsetX, 0f, displayWidth, displayHeight)
        }
    }
    var dragMode by remember { mutableStateOf<DragMode>(DragMode.None) }
    
    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { containerSize = it }
    ) {
        if (imageBounds == null) return@Box // Wait for layout
        
        // Semi-transparent overlay outside crop region
        Canvas(
            modifier = Modifier.fillMaxSize()
        ) {
            // Calculate crop position relative to actual image display bounds
            val cropLeft = imageBounds.left + (cropRegion.left * imageBounds.width)
            val cropTop = imageBounds.top + (cropRegion.top * imageBounds.height)
            val cropRight = imageBounds.left + (cropRegion.right * imageBounds.width)
            val cropBottom = imageBounds.top + (cropRegion.bottom * imageBounds.height)
            
            // Draw dark overlay on non-cropped areas
            drawRect(
                color = Color.Black.copy(alpha = 0.5f),
                topLeft = Offset(0f, 0f),
                size = Size(size.width, cropTop)
            )
            drawRect(
                color = Color.Black.copy(alpha = 0.5f),
                topLeft = Offset(0f, cropBottom),
                size = Size(size.width, size.height - cropBottom)
            )
            drawRect(
                color = Color.Black.copy(alpha = 0.5f),
                topLeft = Offset(0f, cropTop),
                size = Size(cropLeft, cropBottom - cropTop)
            )
            drawRect(
                color = Color.Black.copy(alpha = 0.5f),
                topLeft = Offset(cropRight, cropTop),
                size = Size(size.width - cropRight, cropBottom - cropTop)
            )
            
            // Draw crop rectangle border
            drawRect(
                color = Color.White,
                topLeft = Offset(cropLeft, cropTop),
                size = Size(cropRight - cropLeft, cropBottom - cropTop),
                style = Stroke(width = 3f)
            )
            
            // Draw corner handles (larger for easier dragging)
            val handleSize = 50f
            listOf(
                Offset(cropLeft, cropTop),
                Offset(cropRight, cropTop),
                Offset(cropLeft, cropBottom),
                Offset(cropRight, cropBottom)
            ).forEach { corner ->
                drawCircle(
                    color = Color.White,
                    radius = handleSize / 2,
                    center = corner
                )
                drawCircle(
                    color = Color(0xFF2196F3),
                    radius = handleSize / 3,
                    center = corner
                )
            }
        }
        
        // Gesture detection for dragging crop region
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragStart = { offset ->
                            if (imageBounds == null) return@detectDragGestures
                            
                            val cropLeft = imageBounds.left + (cropRegion.left * imageBounds.width)
                            val cropTop = imageBounds.top + (cropRegion.top * imageBounds.height)
                            val cropRight = imageBounds.left + (cropRegion.right * imageBounds.width)
                            val cropBottom = imageBounds.top + (cropRegion.bottom * imageBounds.height)
                            val handleRadius = 50f
                            
                            // Determine which corner/edge is being dragged
                            dragMode = when {
                                // Top-left corner
                                (offset.x - cropLeft).let { it * it } + (offset.y - cropTop).let { it * it } < handleRadius * handleRadius ->
                                    DragMode.TopLeft
                                // Top-right corner
                                (offset.x - cropRight).let { it * it } + (offset.y - cropTop).let { it * it } < handleRadius * handleRadius ->
                                    DragMode.TopRight
                                // Bottom-left corner
                                (offset.x - cropLeft).let { it * it } + (offset.y - cropBottom).let { it * it } < handleRadius * handleRadius ->
                                    DragMode.BottomLeft
                                // Bottom-right corner
                                (offset.x - cropRight).let { it * it } + (offset.y - cropBottom).let { it * it } < handleRadius * handleRadius ->
                                    DragMode.BottomRight
                                // Inside crop region - move entire box
                                offset.x > cropLeft && offset.x < cropRight && 
                                offset.y > cropTop && offset.y < cropBottom ->
                                    DragMode.Move
                                else -> DragMode.None
                            }
                        },
                        onDrag = { change, dragAmount ->
                            change.consume()
                            if (imageBounds == null) return@detectDragGestures
                            
                            // Convert pixel drag to percentage drag relative to image bounds
                            val dragX = dragAmount.x / imageBounds.width
                            val dragY = dragAmount.y / imageBounds.height
                            
                            cropRegion = when (dragMode) {
                                DragMode.TopLeft -> {
                                    val newLeft = (cropRegion.left + dragX).coerceIn(0f, cropRegion.right - 0.1f)
                                    val newTop = (cropRegion.top + dragY).coerceIn(0f, cropRegion.bottom - 0.1f)
                                    cropRegion.copy(left = newLeft, top = newTop)
                                }
                                DragMode.TopRight -> {
                                    val newRight = (cropRegion.right + dragX).coerceIn(cropRegion.left + 0.1f, 1f)
                                    val newTop = (cropRegion.top + dragY).coerceIn(0f, cropRegion.bottom - 0.1f)
                                    cropRegion.copy(right = newRight, top = newTop)
                                }
                                DragMode.BottomLeft -> {
                                    val newLeft = (cropRegion.left + dragX).coerceIn(0f, cropRegion.right - 0.1f)
                                    val newBottom = (cropRegion.bottom + dragY).coerceIn(cropRegion.top + 0.1f, 1f)
                                    cropRegion.copy(left = newLeft, bottom = newBottom)
                                }
                                DragMode.BottomRight -> {
                                    val newRight = (cropRegion.right + dragX).coerceIn(cropRegion.left + 0.1f, 1f)
                                    val newBottom = (cropRegion.bottom + dragY).coerceIn(cropRegion.top + 0.1f, 1f)
                                    cropRegion.copy(right = newRight, bottom = newBottom)
                                }
                                DragMode.Move -> {
                                    val width = cropRegion.right - cropRegion.left
                                    val height = cropRegion.bottom - cropRegion.top
                                    
                                    var newLeft = (cropRegion.left + dragX).coerceIn(0f, 1f - width)
                                    var newTop = (cropRegion.top + dragY).coerceIn(0f, 1f - height)
                                    var newRight = newLeft + width
                                    var newBottom = newTop + height
                                    
                                    cropRegion.copy(left = newLeft, top = newTop, right = newRight, bottom = newBottom)
                                }
                                DragMode.None -> cropRegion
                            }
                        },
                        onDragEnd = {
                            dragMode = DragMode.None
                        }
                    )
                }
        )
        
        // Apply button floating at the bottom
        // Apply button floating at the bottom
        Button(
            onClick = {
                // Convert crop region (0.0-1.0) to percentages (0-100)
                val xPercent = (cropRegion.left * 100).toInt()
                val yPercent = (cropRegion.top * 100).toInt()
                val widthPercent = ((cropRegion.right - cropRegion.left) * 100).toInt()
                val heightPercent = ((cropRegion.bottom - cropRegion.top) * 100).toInt()
                
                println("CROP DEBUG: Region=$cropRegion")
                println("CROP DEBUG: Applying crop - x=$xPercent%, y=$yPercent%, width=$widthPercent%, height=$heightPercent%")
                
                onCropApplied(CropParams(
                    x = xPercent,
                    y = yPercent,
                    width = widthPercent,
                    height = heightPercent
                ))
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = Color(0xFF2196F3)
            )
        ) {
            Icon(
                imageVector = Icons.Default.Check,
                contentDescription = "Apply crop"
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Apply Crop")
        }
    }
}

/**
 * Drag mode for crop overlay
 */
private enum class DragMode {
    None,
    TopLeft,
    TopRight,
    BottomLeft,
    BottomRight,
    Move
}

/**
 * Data class representing crop region as percentages
 */
private data class CropRegion(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float
)

/**
 * Represents the actual display bounds of an image within its container
 * when using ContentScale.Fit (accounts for letterboxing)
 */
private data class ImageBounds(
    val left: Float,
    val top: Float,
    val width: Float,
    val height: Float
)
