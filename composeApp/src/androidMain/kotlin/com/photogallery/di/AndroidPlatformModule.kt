package com.photogallery.di

import android.content.Context
import com.photogallery.data.DatabaseDriverFactory
import com.photogallery.data.PhotoDatabase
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
}
