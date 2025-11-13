package com.photogallery.platform

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.refTo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import platform.Foundation.NSData
import platform.Foundation.NSFileManager
import platform.Foundation.NSURL
import platform.Foundation.dataWithContentsOfURL
import platform.Photos.PHAsset
import platform.Photos.PHAssetMediaTypeImage
import platform.Photos.PHFetchOptions
import platform.Photos.PHImageManager
import platform.Photos.PHImageRequestOptions
import platform.UIKit.UIImage
import platform.UIKit.UIImageJPEGRepresentation

/**
 * iOS implementation of FileSystemAccess.
 * Uses Photos framework to access device photo library.
 */
@OptIn(ExperimentalForeignApi::class)
actual class FileSystemAccess actual constructor(private val context: PlatformContext) : IFileSystemAccess {
    
    /**
     * Gets all photos from the device using Photos framework.
     * Note: This requires photo library permission to be granted.
     */
    override suspend fun getPhotos(): List<PhotoFile> = withContext(Dispatchers.IO) {
        val photos = mutableListOf<PhotoFile>()
        
        // For iOS, we would use PHAsset to fetch photos
        // This is a placeholder implementation
        // Real implementation would require PHPhotoLibrary authorization
        // and fetching PHAssets with PHImageManager
        
        // Placeholder: return empty list for now
        // TODO: Implement full PHAsset fetching with metadata
        photos
    }
    
    /**
     * Reads photo bytes from the given path or URL.
     */
    /**
     * Stream photos from the photo library as they are discovered.
     * Emits photos one by one to enable incremental loading.
     */
    override fun streamPhotos(): Flow<PhotoFile> = flow {
        val fetchOptions = PHFetchOptions().apply {
            sortDescriptors = listOf(
                NSSortDescriptor(
                    key = "creationDate",
                    ascending = false
                )
            )
        }
        
        val fetchResult = PHAsset.fetchAssetsWithMediaType(
            PHAssetMediaType.PHAssetMediaTypeImage,
            fetchOptions
        )
        
        val count = fetchResult.count().toInt()
        for (i in 0 until count) {
            val asset = fetchResult.objectAtIndex(i.toULong()) as? PHAsset ?: continue
            
            val fileName = PHAssetResource.assetResourcesForAsset(asset)
                .firstOrNull()
                ?.originalFilename
                ?: "IMG_${asset.localIdentifier}.jpg"
            
            // Emit each photo as it's discovered
            emit(
                PhotoFile(
                    path = asset.localIdentifier,
                    fileName = fileName,
                    dateTaken = (asset.creationDate?.timeIntervalSince1970?.times(1000))?.toLong() ?: 0L,
                    fileSize = 0L, // Size not readily available without requesting
                    width = asset.pixelWidth.toInt(),
                    height = asset.pixelHeight.toInt(),
                    mimeType = "image/jpeg" // Simplified
                )
            )
        }
    }.flowOn(Dispatchers.IO)
    
    override suspend fun readPhotoBytes(path: String): ByteArray = withContext(Dispatchers.IO) {
        try {
            val url = NSURL.fileURLWithPath(path)
            val data = NSData.dataWithContentsOfURL(url)
                ?: throw IllegalArgumentException("Could not read data from path: $path")
            
            // Convert NSData to ByteArray
            val bytes = ByteArray(data.length.toInt())
            data.getBytes(bytes.refTo(0))
            bytes
        } catch (e: Exception) {
            throw IllegalArgumentException("Failed to read photo bytes: ${e.message}", e)
        }
    }
}
