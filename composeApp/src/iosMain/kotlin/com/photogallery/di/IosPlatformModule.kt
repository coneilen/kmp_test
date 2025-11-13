package com.photogallery.di

import coil3.ImageLoader
import coil3.PlatformContext
import coil3.disk.DiskCache
import coil3.memory.MemoryCache
import coil3.request.crossfade
import coil3.util.DebugLogger
import com.photogallery.data.DatabaseDriverFactory
import com.photogallery.data.PhotoDatabase
import com.photogallery.platform.ExifExtractor
import com.photogallery.platform.FileSystemAccess
import com.photogallery.platform.IExifExtractor
import com.photogallery.platform.IFileSystemAccess
import com.photogallery.platform.IImageTagger
import com.photogallery.platform.IPermissionHandler
import com.photogallery.platform.IShareHandler
import com.photogallery.platform.ImageEditor
import com.photogallery.platform.ImageTagger
import com.photogallery.platform.PermissionHandler
import com.photogallery.platform.PhotoLibraryObserver
import com.photogallery.platform.ShareHandler
import com.photogallery.platform.createPhotoLibraryObserver
import kotlinx.cinterop.ExperimentalForeignApi
import org.koin.dsl.module
import platform.Foundation.NSCachesDirectory
import platform.Foundation.NSFileManager
import platform.Foundation.NSUserDomainMask

/**
 * iOS-specific dependency injection module.
 */
@OptIn(ExperimentalForeignApi::class)
fun iosPlatformModule() = module {
    single { com.photogallery.platform.PlatformContext() }
    single { DatabaseDriverFactory() }
    single<PhotoDatabase> { 
        val factory: DatabaseDriverFactory = get()
        factory.createDriver()
    }
    
    // Coil ImageLoader with memory and disk caching
    single<ImageLoader> {
        val cacheDir = NSFileManager.defaultManager.URLsForDirectory(
            NSCachesDirectory,
            NSUserDomainMask
        ).first() as platform.Foundation.NSURL
        
        ImageLoader.Builder(PlatformContext.INSTANCE)
            .memoryCache {
                MemoryCache.Builder()
                    // Use 20% of available memory for image cache
                    .maxSizePercent(0.20)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    // 200MB disk cache
                    .maxSizeBytes(200 * 1024 * 1024)
                    .directory(cacheDir.path + "/image_cache")
                    .build()
            }
            .crossfade(true)
            .logger(DebugLogger())
            .build()
    }
    
    // Platform-specific implementations
    single<IFileSystemAccess> { FileSystemAccess(get()) }
    single<IPermissionHandler> { PermissionHandler(get()) }
    single<IShareHandler> { ShareHandler() }
    single<IExifExtractor> { ExifExtractor(get()) }
    single<IImageTagger> { ImageTagger() }
    single { ImageEditor() }
    single<PhotoLibraryObserver> { createPhotoLibraryObserver(get()) }
}
