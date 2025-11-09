package com.photogallery.di

import com.photogallery.data.DatabaseDriverFactory
import com.photogallery.data.PhotoDatabase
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
}
