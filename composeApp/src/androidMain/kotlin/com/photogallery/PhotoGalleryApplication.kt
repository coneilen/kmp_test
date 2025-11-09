package com.photogallery

import android.app.Application
import com.photogallery.di.androidPlatformModule
import com.photogallery.di.initKoin
import org.koin.android.ext.koin.androidContext

class PhotoGalleryApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        initKoin {
            androidContext(this@PhotoGalleryApplication)
            modules(androidPlatformModule(this@PhotoGalleryApplication))
        }
    }
}
