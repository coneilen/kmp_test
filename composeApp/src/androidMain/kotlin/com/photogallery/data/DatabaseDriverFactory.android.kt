package com.photogallery.data

import android.content.Context
import app.cash.sqldelight.driver.android.AndroidSqliteDriver

/**
 * Android implementation of DatabaseDriverFactory.
 */
actual class DatabaseDriverFactory(private val context: Context) {
    actual fun createDriver(): PhotoDatabase {
        val driver = AndroidSqliteDriver(PhotoDatabase.Schema, context, "photo_gallery.db")
        return PhotoDatabase(driver)
    }
}
