package com.photogallery.platform

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

/**
 * iOS implementation of PhotoLibraryObserver.
 * TODO: Implement using PHPhotoLibraryChangeObserver when iOS platform is ready.
 */
class IosPhotoLibraryObserver : PhotoLibraryObserver {
    
    override val changes: Flow<Boolean> = flowOf()
    
    override fun startObserving() {
        // TODO: Register PHPhotoLibraryChangeObserver
    }
    
    override fun stopObserving() {
        // TODO: Unregister PHPhotoLibraryChangeObserver
    }
}

/**
 * Create an iOS PhotoLibraryObserver.
 */
actual fun createPhotoLibraryObserver(context: PlatformContext): PhotoLibraryObserver {
    return IosPhotoLibraryObserver()
}
