package com.photogallery.ui.screens.album

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Dialog for creating a new album with name input and validation.
 * 
 * @param onDismiss Callback when dialog is dismissed
 * @param onConfirm Callback when user confirms with album name
 * @param error Optional error message to display
 * @param modifier Modifier to be applied to the dialog
 */
@Composable
fun CreateAlbumDialog(
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
    error: String? = null,
    modifier: Modifier = Modifier
) {
    var albumName by remember { mutableStateOf("") }
    val maxLength = 100
    
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text("Create New Album")
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = albumName,
                    onValueChange = { 
                        if (it.length <= maxLength) {
                            albumName = it
                        }
                    },
                    label = { Text("Album Name") },
                    singleLine = true,
                    isError = error != null,
                    supportingText = {
                        if (error != null) {
                            Text(
                                text = error,
                                color = MaterialTheme.colorScheme.error
                            )
                        } else {
                            Text("${albumName.length}/$maxLength")
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(albumName) },
                enabled = albumName.isNotBlank()
            ) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
        modifier = modifier
    )
}
