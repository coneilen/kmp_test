package com.photogallery.data

import com.photogallery.data.PhotoDatabase

/**
 * Factory for creating PhotoDatabase instances.
 * Platform-specific implementations will provide the appropriate SQL driver.
 */
expect class DatabaseDriverFactory {
    fun createDriver(): PhotoDatabase
}
