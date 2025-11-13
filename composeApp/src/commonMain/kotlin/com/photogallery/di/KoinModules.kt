package com.photogallery.di

import com.photogallery.data.DatabaseDriverFactory
import com.photogallery.data.PhotoDatabase
import com.photogallery.data.repository.AlbumRepositoryImpl
import com.photogallery.data.repository.InMemoryPreferencesRepository
import com.photogallery.data.repository.PhotoRepositoryImpl
import com.photogallery.domain.repository.AlbumRepository
import com.photogallery.domain.repository.PhotoRepository
import com.photogallery.domain.repository.PreferencesRepository
import com.photogallery.domain.repository.TagRepository
import com.photogallery.data.repository.TagRepositoryImpl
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
    single<PreferencesRepository> { InMemoryPreferencesRepository() }
}

/**
 * Domain layer dependency injection module.
 * Provides use cases and business logic.
 * Note: Requires IExifExtractor to be provided by platform module
 */
val domainModule: Module = module {
    // Image processing
    single { com.photogallery.domain.image.ThumbnailLoader() }
    
    // Photo use cases
    single<com.photogallery.domain.usecase.IPhotoDiscoveryUseCase> { 
        com.photogallery.domain.usecase.PhotoDiscoveryUseCase(
            fileSystemAccess = get(),
            photoRepository = get(),
            exifExtractor = get()
        ) 
    }
    single { com.photogallery.domain.usecase.photo.GetAllPhotosUseCase(get()) }
    
    // Album use cases
    single { com.photogallery.domain.usecase.album.GetAlbumsUseCase(get()) }
    single { com.photogallery.domain.usecase.album.CreateAlbumUseCase(get()) }
    single { com.photogallery.domain.usecase.album.DeleteAlbumUseCase(get()) }
    single { com.photogallery.domain.usecase.album.AddPhotoToAlbumUseCase(get(), get()) }
    single { com.photogallery.domain.usecase.album.RemovePhotoFromAlbumUseCase(get()) }
    single { com.photogallery.domain.usecase.album.UpdateAlbumCoverUseCase(get(), get()) }
    
    // Tag use cases
    single { com.photogallery.domain.tag.GetTagsUseCase(get()) }
    single { com.photogallery.domain.tag.CreateTagUseCase(get()) }
    single { com.photogallery.domain.tag.AddTagToPhotoUseCase(get()) }
    single { com.photogallery.domain.tag.RemoveTagFromPhotoUseCase(get()) }
    single { com.photogallery.domain.tag.DeleteTagUseCase(get()) }
    
    // AI tagging use cases
    single { com.photogallery.domain.usecase.GenerateAITagsUseCase(get(), get(), get()) }
    
    // Services
    single { com.photogallery.domain.service.PhotoIndexer(get(), get()) }
    single { com.photogallery.domain.service.GeolocationWorker(get(), get()) }
    single { com.photogallery.domain.service.AITaggingWorker(get(), get()) }
    single { com.photogallery.domain.service.WorkerManager(get(), get(), get()) }
    
    // Photo ViewModels
    factory { com.photogallery.ui.screens.gallery.PhotoGalleryViewModel(get(), get(), get(), get(), get(), get(), get()) }
    factory { com.photogallery.presentation.detail.PhotoDetailViewModel(get()) }
    
    // Album ViewModels
    factory { com.photogallery.ui.album.AlbumListViewModel(get(), get(), get()) }
    factory { (albumId: Long) -> 
        com.photogallery.ui.album.AlbumDetailViewModel(
            albumId = albumId,
            albumRepository = get(),
            getAlbumsUseCase = get(),
            addPhotoToAlbumUseCase = get(),
            removePhotoFromAlbumUseCase = get(),
            updateAlbumCoverUseCase = get(),
            deleteAlbumUseCase = get()
        )
    }
    factory { (albumId: Long) ->
        com.photogallery.ui.album.PhotoSelectionViewModel(
            albumId = albumId,
            getAllPhotosUseCase = get(),
            albumRepository = get()
        )
    }
    
    // Tag ViewModels
    factory { com.photogallery.presentation.tags.TagManagementViewModel(get(), get(), get()) }
    factory { com.photogallery.presentation.tags.PhotoTaggingViewModel(get(), get(), get(), get(), get(), get()) }
    
    // Search ViewModels
    factory { com.photogallery.presentation.search.SearchViewModel(get(), get(), get()) }
    
    // Editor ViewModels
    factory { (photoId: Long) ->
        com.photogallery.presentation.editor.PhotoEditorViewModel(
            photoId = photoId,
            photoRepository = get(),
            imageEditor = get()
        )
    }
    
    // Metadata ViewModels
    factory { com.photogallery.presentation.metadata.PhotoMetadataViewModel(get(), get()) }
}

/**
 * Platform-specific dependency injection module.
 * Provides platform abstractions.
 */
val platformModule: Module = module {
    // Platform context and database driver factory must be provided by platform-specific modules
}
