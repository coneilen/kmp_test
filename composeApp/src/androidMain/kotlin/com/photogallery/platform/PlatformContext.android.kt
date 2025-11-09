package com.photogallery.platform

import android.content.Context

/**
 * Android implementation of PlatformContext.
 */
actual class PlatformContext(private val context: Context) {
    /**
     * Get the Android application context.
     */
    actual fun getContext(): Any = context
}
