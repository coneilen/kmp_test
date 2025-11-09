package com.photogallery.data

import app.cash.sqldelight.db.SqlDriver
import app.cash.sqldelight.driver.native.NativeSqliteDriver

/**
 * iOS implementation of DatabaseDriverFactory.
 * Uses NativeSqliteDriver for SQLite on iOS.
 */
actual class DatabaseDriverFactory {
    actual fun createDriver(): PhotoDatabase {
        val driver: SqlDriver = NativeSqliteDriver(PhotoDatabase.Schema, "photogallery.db")
        return PhotoDatabase(driver)
    }
}
