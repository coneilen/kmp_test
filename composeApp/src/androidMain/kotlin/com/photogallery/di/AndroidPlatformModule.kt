package com.photogallery.di

import android.content.Context
import com.photogallery.data.DatabaseDriverFactory
import com.photogallery.data.PhotoDatabase
import com.photogallery.platform.ExifExtractor
import com.photogallery.platform.FileSystemAccess
import com.photogallery.platform.IFileSystemAccess
import com.photogallery.platform.IPermissionHandler
import com.photogallery.platform.ImageEditor
import com.photogallery.platform.PermissionHandler
import com.photogallery.platform.PlatformContext
import org.koin.dsl.module

/**
 * Android-specific dependency injection module.
 */
fun androidPlatformModule(context: Context) = module {
    single { PlatformContext(context) }
    single { DatabaseDriverFactory(context) }
    single<PhotoDatabase> { 
        val factory: DatabaseDriverFactory = get()
        factory.createDriver()
    }
    
    // Platform-specific implementations
    single<IFileSystemAccess> { FileSystemAccess(get()) }
    single<IPermissionHandler> { PermissionHandler(get()) }
    single { ExifExtractor(context) }
    single { ImageEditor(context) }
}
