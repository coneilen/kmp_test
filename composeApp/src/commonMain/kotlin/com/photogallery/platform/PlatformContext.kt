package com.photogallery.platform

/**
 * Platform-specific context abstraction.
 * This provides a common interface for platform-specific context/application objects.
 */
expect class PlatformContext {
    /**
     * Get the application context (Android) or equivalent platform context (iOS).
     */
    fun getContext(): Any
}
