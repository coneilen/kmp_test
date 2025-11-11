package com.photogallery.platform

import android.content.Context
import android.content.Intent
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Android implementation of IShareHandler
 * Uses Android's share Intent (ACTION_SEND/ACTION_SEND_MULTIPLE)
 */
actual class ShareHandler(private val context: Context) : IShareHandler {
    
    companion object {
        private const val FILE_PROVIDER_AUTHORITY = "com.photogallery.fileprovider"
    }
    
    override suspend fun sharePhoto(photoPath: String, mimeType: String): Result<Unit> = 
        withContext(Dispatchers.Main) {
            try {
                if (photoPath.isEmpty()) {
                    return@withContext Result.failure(IllegalArgumentException("Photo path cannot be empty"))
                }
                
                val file = File(photoPath)
                if (!file.exists()) {
                    return@withContext Result.failure(IllegalArgumentException("Photo file does not exist: $photoPath"))
                }
                
                // Get content URI using FileProvider
                val contentUri = FileProvider.getUriForFile(
                    context,
                    FILE_PROVIDER_AUTHORITY,
                    file
                )
                
                // Create share intent
                val shareIntent = Intent().apply {
                    action = Intent.ACTION_SEND
                    type = mimeType
                    putExtra(Intent.EXTRA_STREAM, contentUri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                
                // Show chooser
                val chooserIntent = Intent.createChooser(shareIntent, "Share Photo")
                chooserIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(chooserIntent)
                
                Result.success(Unit)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    
    override suspend fun sharePhotos(photoPaths: List<String>, mimeTypes: List<String>): Result<Int> =
        withContext(Dispatchers.Main) {
            try {
                if (photoPaths.isEmpty()) {
                    return@withContext Result.failure(IllegalArgumentException("Photo paths list cannot be empty"))
                }
                
                if (photoPaths.size != mimeTypes.size) {
                    return@withContext Result.failure(
                        IllegalArgumentException("Photo paths and MIME types lists must have the same size")
                    )
                }
                
                // Handle single photo case
                if (photoPaths.size == 1) {
                    return@withContext sharePhoto(photoPaths[0], mimeTypes[0]).map { 1 }
                }
                
                // Get content URIs for all valid files
                val contentUris = photoPaths.mapIndexedNotNull { index, path ->
                    val file = File(path)
                    if (file.exists()) {
                        try {
                            FileProvider.getUriForFile(context, FILE_PROVIDER_AUTHORITY, file)
                        } catch (e: Exception) {
                            null
                        }
                    } else {
                        null
                    }
                }
                
                if (contentUris.isEmpty()) {
                    return@withContext Result.failure(IllegalArgumentException("No valid photo files found"))
                }
                
                // Create share intent for multiple items
                val shareIntent = Intent().apply {
                    action = Intent.ACTION_SEND_MULTIPLE
                    type = "image/*" // Use generic image type for multiple photos
                    putParcelableArrayListExtra(Intent.EXTRA_STREAM, ArrayList(contentUris))
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                
                // Show chooser
                val chooserIntent = Intent.createChooser(shareIntent, "Share Photos")
                chooserIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(chooserIntent)
                
                Result.success(contentUris.size)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
}
