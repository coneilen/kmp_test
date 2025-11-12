package com.photogallery.platform

import android.content.Context
import android.database.ContentObserver
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/**
 * Android implementation of PhotoLibraryObserver using ContentObserver.
 */
class AndroidPhotoLibraryObserver(
    private val context: Context
) : PhotoLibraryObserver {
    
    private var contentObserver: ContentObserver? = null
    
    override val changes: Flow<Boolean> = callbackFlow {
        val handler = Handler(Looper.getMainLooper())
        
        contentObserver = object : ContentObserver(handler) {
            override fun onChange(selfChange: Boolean, uri: Uri?) {
                // Emit change notification
                trySend(true)
            }
        }
        
        // Register the observer
        context.contentResolver.registerContentObserver(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            true,
            contentObserver!!
        )
        
        awaitClose {
            stopObserving()
        }
    }
    
    override fun startObserving() {
        // Observer is registered when the flow is collected
        // This method is here for explicit control if needed
    }
    
    override fun stopObserving() {
        contentObserver?.let { observer ->
            context.contentResolver.unregisterContentObserver(observer)
            contentObserver = null
        }
    }
}

/**
 * Create an Android PhotoLibraryObserver.
 */
actual fun createPhotoLibraryObserver(context: PlatformContext): PhotoLibraryObserver {
    val androidContext = context.getContext() as Context
    return AndroidPhotoLibraryObserver(androidContext)
}
