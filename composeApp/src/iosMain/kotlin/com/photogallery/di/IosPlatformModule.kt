package com.photogallery.di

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
 * iOS-specific dependency injection module.
 */
fun iosPlatformModule() = module {
    single { PlatformContext() }
    single { DatabaseDriverFactory() }
    single<PhotoDatabase> { 
        val factory: DatabaseDriverFactory = get()
        factory.createDriver()
    }
    
    // Platform-specific implementations
    single<IFileSystemAccess> { FileSystemAccess(get()) }
    single<IPermissionHandler> { PermissionHandler(get()) }
    single { ExifExtractor() }
    single { ImageEditor() }
}
