package com.photogallery.presentation.editor

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * Dialog for selecting save options when saving an edited photo.
 * Offers two choices: "Save as New" or "Replace Original".
 * Includes a quality slider for JPEG compression.
 */
@Composable
fun SaveOptionsDialog(
    onDismiss: () -> Unit,
    onSaveAsNew: (quality: Int) -> Unit,
    onReplaceOriginal: (quality: Int) -> Unit
) {
    var quality by remember { mutableStateOf(90) }
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Save Edited Photo",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Quality slider
                Text(
                    text = "Quality: $quality%",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                
                Slider(
                    value = quality.toFloat(),
                    onValueChange = { quality = it.toInt() },
                    valueRange = 50f..100f,
                    steps = 49, // 50-100 = 50 values
                    modifier = Modifier.fillMaxWidth()
                )
                
                Text(
                    text = "Higher quality = larger file size",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Save as New button
                Button(
                    onClick = { onSaveAsNew(quality) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Save as New Photo")
                }
                
                // Replace Original button
                OutlinedButton(
                    onClick = { onReplaceOriginal(quality) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.outlinedButtonColors(
                        contentColor = MaterialTheme.colorScheme.error
                    )
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("Replace Original")
                        Text(
                            text = "⚠️ This cannot be undone",
                            style = MaterialTheme.typography.labelSmall
                        )
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
