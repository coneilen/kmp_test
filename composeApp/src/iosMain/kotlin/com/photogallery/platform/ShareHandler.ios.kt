package com.photogallery.platform

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import platform.Foundation.NSURL
import platform.UIKit.UIActivityViewController
import platform.UIKit.UIApplication
import platform.Foundation.NSFileManager

/**
 * iOS implementation of IShareHandler
 * Uses UIActivityViewController for native sharing
 */
actual class ShareHandler : IShareHandler {
    
    override suspend fun sharePhoto(photoPath: String, mimeType: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                if (photoPath.isEmpty()) {
                    return@withContext Result.failure(IllegalArgumentException("Photo path cannot be empty"))
                }
                
                // Check if file exists
                val fileExists = NSFileManager.defaultManager.fileExistsAtPath(photoPath)
                if (!fileExists) {
                    return@withContext Result.failure(IllegalArgumentException("Photo file does not exist: $photoPath"))
                }
                
                // Create NSURL from path
                val fileUrl = NSURL.fileURLWithPath(photoPath)
                
                withContext(Dispatchers.Main) {
                    // Create activity view controller with the photo
                    val activityVC = UIActivityViewController(
                        activityItems = listOf(fileUrl),
                        applicationActivities = null
                    )
                    
                    // Present from root view controller
                    val rootViewController = UIApplication.sharedApplication.keyWindow?.rootViewController
                    rootViewController?.presentViewController(
                        activityVC,
                        animated = true,
                        completion = null
                    )
                }
                
                Result.success(Unit)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    
    override suspend fun sharePhotos(photoPaths: List<String>, mimeTypes: List<String>): Result<Int> =
        withContext(Dispatchers.IO) {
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
                
                // Get file URLs for all valid files
                val fileUrls = photoPaths.mapNotNull { path ->
                    val fileExists = NSFileManager.defaultManager.fileExistsAtPath(path)
                    if (fileExists) {
                        NSURL.fileURLWithPath(path)
                    } else {
                        null
                    }
                }
                
                if (fileUrls.isEmpty()) {
                    return@withContext Result.failure(IllegalArgumentException("No valid photo files found"))
                }
                
                withContext(Dispatchers.Main) {
                    // Create activity view controller with all photos
                    val activityVC = UIActivityViewController(
                        activityItems = fileUrls,
                        applicationActivities = null
                    )
                    
                    // Present from root view controller
                    val rootViewController = UIApplication.sharedApplication.keyWindow?.rootViewController
                    rootViewController?.presentViewController(
                        activityVC,
                        animated = true,
                        completion = null
                    )
                }
                
                Result.success(fileUrls.size)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
}
