package com.photogallery.di

import android.content.Context
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.disk.DiskCache
import coil3.memory.MemoryCache
import coil3.request.crossfade
import coil3.util.DebugLogger
import com.photogallery.data.DatabaseDriverFactory
import com.photogallery.data.PhotoDatabase
import com.photogallery.domain.edit.IImageEditor
import com.photogallery.domain.edit.ImageEditorWrapper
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
import org.koin.dsl.module
import okio.Path.Companion.toPath

/**
 * Android-specific dependency injection module.
 */
fun androidPlatformModule(context: Context) = module {
    single { com.photogallery.platform.PlatformContext(context) }
    single { DatabaseDriverFactory(context) }
    single<PhotoDatabase> { 
        val factory: DatabaseDriverFactory = get()
        factory.createDriver()
    }
    
    // Coil ImageLoader with memory and disk caching
    single<ImageLoader> {
        ImageLoader.Builder(context as PlatformContext)
            .memoryCache {
                MemoryCache.Builder()
                    // Use 20% of available memory for image cache
                    .maxSizePercent(context, 0.20)
                    .build()
            }
            .diskCache {
                DiskCache.Builder()
                    // 200MB disk cache
                    .maxSizeBytes(200 * 1024 * 1024)
                    .directory(context.cacheDir.resolve("image_cache").absolutePath.toPath())
                    .build()
            }
            .crossfade(true)
            .logger(DebugLogger())
            .build()
    }
    
    // Platform-specific implementations
    single<IFileSystemAccess> { FileSystemAccess(get()) }
    single<IPermissionHandler> { PermissionHandler(get()) }
    single<IShareHandler> { ShareHandler(context) }
    single<IExifExtractor> { ExifExtractor(get()) }
    single<IImageTagger> { ImageTagger(get()) }
    single { ImageEditor(context) }
    single<IImageEditor> { ImageEditorWrapper(get()) }
    single<PhotoLibraryObserver> { createPhotoLibraryObserver(get()) }
}
