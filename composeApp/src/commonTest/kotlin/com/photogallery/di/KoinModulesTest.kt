package com.photogallery.di

import app.cash.sqldelight.driver.jdbc.sqlite.JdbcSqliteDriver
import com.photogallery.data.DatabaseDriverFactory
import com.photogallery.data.PhotoDatabase
import com.photogallery.domain.repository.PhotoRepository
import com.photogallery.domain.repository.AlbumRepository
import com.photogallery.domain.repository.TagRepository
import com.photogallery.platform.PlatformContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import org.koin.dsl.module
import org.koin.test.KoinTest
import org.koin.test.check.checkModules
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test

/**
 * Tests for Koin dependency injection modules.
 * These tests verify that all dependencies can be resolved correctly.
 */
class KoinModulesTest : KoinTest {

    // Test module that provides platform-specific dependencies for testing
    // We can't provide DatabaseDriverFactory and PlatformContext here because they are expect classes
    // So we test the modules separately and test database separately with a test driver
    private val testPlatformModule = module {
        // Provide a test PhotoDatabase directly
        single<PhotoDatabase> {
            val driver = JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)
            PhotoDatabase.Schema.create(driver)
            PhotoDatabase(driver)
        }
        
        // Provide mock platform abstractions for testing
        single<com.photogallery.platform.IFileSystemAccess> {
            object : com.photogallery.platform.IFileSystemAccess {
                override suspend fun getPhotos(): List<com.photogallery.platform.PhotoFile> = emptyList()
                override fun streamPhotos(): kotlinx.coroutines.flow.Flow<com.photogallery.platform.PhotoFile> = 
                    kotlinx.coroutines.flow.emptyFlow()
                override suspend fun readPhotoBytes(path: String): ByteArray = ByteArray(0)
            }
        }
        
        single<com.photogallery.platform.IPermissionHandler> {
            object : com.photogallery.platform.IPermissionHandler {
                override suspend fun checkPermission(): com.photogallery.platform.PermissionStatus = 
                    com.photogallery.platform.PermissionStatus.Granted
                override suspend fun requestPermission(): com.photogallery.platform.PermissionStatus = 
                    com.photogallery.platform.PermissionStatus.Granted
            }
        }
        
        single<com.photogallery.platform.IExifExtractor> {
            object : com.photogallery.platform.IExifExtractor {
                override suspend fun extractMetadata(path: String): com.photogallery.platform.ExifMetadata = 
                    com.photogallery.platform.ExifMetadata()
                override suspend fun extractLocationName(latitude: Double, longitude: Double): String? = null
            }
        }
    }

    @BeforeTest
    fun setup() {
        // Clean up Koin before each test
        try {
            stopKoin()
        } catch (e: Exception) {
            // Ignore if Koin is not started
        }
    }

    @AfterTest
    fun tearDown() {
        stopKoin()
    }

    @Test
    fun `verify dataModule with PhotoDatabase can be instantiated`() {
        // This test verifies that dataModule can be instantiated when PhotoDatabase is provided
        startKoin {
            modules(testPlatformModule, dataModule)
        }

        // Verify the module is valid
        getKoin().checkModules()
    }

    @Test
    fun `verify domainModule can be instantiated`() {
        // This test verifies that domainModule can be instantiated with required dependencies
        // Note: ViewModels are skipped in tests as they require Android Looper
        startKoin {
            modules(testPlatformModule, dataModule, domainModule)
        }

        // Verify the module is valid (skip ViewModel verification)
        val koin = getKoin()
        koin.get<com.photogallery.domain.image.ThumbnailLoader>()
        koin.get<com.photogallery.domain.usecase.IPhotoDiscoveryUseCase>()
        koin.get<com.photogallery.domain.service.PhotoIndexer>()
        // Note: PhotoGalleryViewModel intentionally not verified as it requires Android Looper
    }

    @Test
    fun `verify platformModule can be instantiated`() {
        // This test verifies that platformModule can be instantiated
        startKoin {
            modules(platformModule)
        }

        // Verify the module is valid
        getKoin().checkModules()
    }

    @Test
    fun `verify all modules together can be instantiated`() {
        // This test verifies all modules work together when PhotoDatabase is provided
        // Note: ViewModels and PlatformContext are skipped in tests
        startKoin {
            modules(
                testPlatformModule,
                dataModule,
                domainModule,
                platformModule
            )
        }

        // Verify all modules are valid together (manually check non-ViewModel dependencies)
        val koin = getKoin()
        koin.get<PhotoRepository>()
        koin.get<AlbumRepository>()
        koin.get<TagRepository>()
        koin.get<com.photogallery.domain.image.ThumbnailLoader>()
        koin.get<com.photogallery.domain.usecase.IPhotoDiscoveryUseCase>()
        koin.get<com.photogallery.domain.service.PhotoIndexer>()
        // Note: PlatformContext is an expect class and can't be verified in common tests
        // Note: PhotoGalleryViewModel intentionally not verified as it requires Android Looper
    }

    @Test
    fun `verify PhotoDatabase can be resolved from testModule`() {
        // This test verifies PhotoDatabase can be resolved
        startKoin {
            modules(testPlatformModule)
        }

        val database: com.photogallery.data.PhotoDatabase = getKoin().get()
        kotlin.test.assertNotNull(database, "PhotoDatabase should be resolvable")
    }

    @Test
    fun `verify PhotoRepository can be resolved from dataModule`() {
        // This test verifies PhotoRepository can be resolved from dataModule
        startKoin {
            modules(testPlatformModule, dataModule)
        }

        val repository: com.photogallery.domain.repository.PhotoRepository = getKoin().get()
        kotlin.test.assertNotNull(repository, "PhotoRepository should be resolvable")
    }

    @Test
    fun `verify AlbumRepository can be resolved from dataModule`() {
        // This test verifies AlbumRepository can be resolved from dataModule
        startKoin {
            modules(testPlatformModule, dataModule)
        }

        val repository: com.photogallery.domain.repository.AlbumRepository = getKoin().get()
        kotlin.test.assertNotNull(repository, "AlbumRepository should be resolvable")
    }

    @Test
    fun `verify TagRepository can be resolved from dataModule`() {
        // This test verifies TagRepository can be resolved from dataModule
        startKoin {
            modules(testPlatformModule, dataModule)
        }

        val repository: com.photogallery.domain.repository.TagRepository = getKoin().get()
        kotlin.test.assertNotNull(repository, "TagRepository should be resolvable")
    }
}
