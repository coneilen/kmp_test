package com.photogallery.platform

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext
import java.io.File

/**
 * Android implementation of FileSystemAccess.
 * Uses MediaStore to access device photos.
 */
actual class FileSystemAccess actual constructor(context: PlatformContext) : IFileSystemAccess {
    
    private val androidContext: Context = context.getContext() as Context
    
    /**
     * Gets all photos from the device using MediaStore.
     */
    override suspend fun getPhotos(): List<PhotoFile> = withContext(Dispatchers.IO) {
        val photos = mutableListOf<PhotoFile>()
        
        val projection = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DISPLAY_NAME,
            MediaStore.Images.Media.DATE_TAKEN,
            MediaStore.Images.Media.SIZE,
            MediaStore.Images.Media.WIDTH,
            MediaStore.Images.Media.HEIGHT,
            MediaStore.Images.Media.MIME_TYPE,
            MediaStore.Images.Media.DATA
        )
        
        val sortOrder = "${MediaStore.Images.Media.DATE_TAKEN} DESC"
        
        androidContext.contentResolver.query(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            projection,
            null,
            null,
            sortOrder
        )?.use { cursor ->
            val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
            val nameColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
            val dateTakenColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_TAKEN)
            val sizeColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.SIZE)
            val widthColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.WIDTH)
            val heightColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.HEIGHT)
            val mimeTypeColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.MIME_TYPE)
            val dataColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATA)
            
            while (cursor.moveToNext()) {
                val id = cursor.getLong(idColumn)
                val name = cursor.getString(nameColumn)
                val dateTaken = cursor.getLong(dateTakenColumn)
                val size = cursor.getLong(sizeColumn)
                val width = cursor.getInt(widthColumn)
                val height = cursor.getInt(heightColumn)
                val mimeType = cursor.getString(mimeTypeColumn)
                val data = cursor.getString(dataColumn)
                
                val contentUri = ContentUris.withAppendedId(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    id
                )
                
                photos.add(
                    PhotoFile(
                        path = contentUri.toString(), // Use content URI instead of file path for better EXIF access
                        fileName = name,
                        dateTaken = dateTaken,
                        fileSize = size,
                        width = width,
                        height = height,
                        mimeType = mimeType
                    )
                )
            }
        }
        
        photos
    }
    
    /**
     * Stream photos from MediaStore as they are discovered.
     * Emits photos one by one to enable incremental loading.
     */
    override fun streamPhotos(): Flow<PhotoFile> = flow {
        val projection = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DISPLAY_NAME,
            MediaStore.Images.Media.DATE_TAKEN,
            MediaStore.Images.Media.SIZE,
            MediaStore.Images.Media.WIDTH,
            MediaStore.Images.Media.HEIGHT,
            MediaStore.Images.Media.MIME_TYPE,
            MediaStore.Images.Media.DATA
        )
        
        val sortOrder = "${MediaStore.Images.Media.DATE_TAKEN} DESC"
        
        androidContext.contentResolver.query(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            projection,
            null,
            null,
            sortOrder
        )?.use { cursor ->
            val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
            val nameColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
            val dateTakenColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_TAKEN)
            val sizeColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.SIZE)
            val widthColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.WIDTH)
            val heightColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.HEIGHT)
            val mimeTypeColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.MIME_TYPE)
            val dataColumn = cursor.getColumnIndexOrThrow(MediaStore.Images.Media.DATA)
            
            while (cursor.moveToNext()) {
                val id = cursor.getLong(idColumn)
                val name = cursor.getString(nameColumn)
                val dateTaken = cursor.getLong(dateTakenColumn)
                val size = cursor.getLong(sizeColumn)
                val width = cursor.getInt(widthColumn)
                val height = cursor.getInt(heightColumn)
                val mimeType = cursor.getString(mimeTypeColumn)
                val data = cursor.getString(dataColumn)
                
                val contentUri = ContentUris.withAppendedId(
                    MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    id
                )
                
                // Emit each photo as it's discovered
                emit(
                    PhotoFile(
                        path = contentUri.toString(),
                        fileName = name,
                        dateTaken = dateTaken,
                        fileSize = size,
                        width = width,
                        height = height,
                        mimeType = mimeType
                    )
                )
            }
        }
    }.flowOn(Dispatchers.IO)
    
    /**
     * Reads photo bytes from the given path.
     * Supports both file paths and content URIs.
     */
    override suspend fun readPhotoBytes(path: String): ByteArray = withContext(Dispatchers.IO) {
        try {
            // Try as URI first
            if (path.startsWith("content://")) {
                val uri = Uri.parse(path)
                androidContext.contentResolver.openInputStream(uri)?.use { inputStream ->
                    return@withContext inputStream.readBytes()
                } ?: throw IllegalArgumentException("Could not open input stream for URI: $path")
            }
            
            // Try as file path
            val file = File(path)
            if (file.exists()) {
                return@withContext file.readBytes()
            }
            
            throw IllegalArgumentException("File not found: $path")
        } catch (e: Exception) {
            throw IllegalArgumentException("Failed to read photo bytes: ${e.message}", e)
        }
    }
}
