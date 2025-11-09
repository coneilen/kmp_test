package com.photogallery.di

import com.photogallery.data.DatabaseDriverFactory
import com.photogallery.data.PhotoDatabase
import com.photogallery.data.repository.AlbumRepositoryImpl
import com.photogallery.data.repository.PhotoRepositoryImpl
import com.photogallery.data.repository.TagRepositoryImpl
import com.photogallery.domain.repository.AlbumRepository
import com.photogallery.domain.repository.PhotoRepository
import com.photogallery.domain.repository.TagRepository
import com.photogallery.platform.PlatformContext
import org.koin.core.module.Module
import org.koin.dsl.module

/**
 * Data layer dependency injection module.
 * Provides database, repositories, and data sources.
 * Note: Requires PhotoDatabase to be provided by platform module
 */
val dataModule: Module = module {
    // Repositories
    single<PhotoRepository> { PhotoRepositoryImpl(get()) }
    single<AlbumRepository> { AlbumRepositoryImpl(get()) }
    single<TagRepository> { TagRepositoryImpl(get()) }
}

/**
 * Domain layer dependency injection module.
 * Provides use cases and business logic.
 */
val domainModule: Module = module {
    // Use cases will be added here in Phase 2
}

/**
 * Platform-specific dependency injection module.
 * Provides platform abstractions.
 */
val platformModule: Module = module {
    // Platform context and database driver factory must be provided by platform-specific modules
}
