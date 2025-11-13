# Technical Context

**Last Updated**: November 10, 2025

## Technology Stack

### Core Technologies
- **Language**: Kotlin 2.0.20+ with K2 compiler
- **UI Framework**: Compose Multiplatform 1.7.0+
- **Build System**: Gradle 8.10 with Version Catalogs
- **Platforms**: Android (API 24+), iOS (15.0+)

### Selected Libraries

| Category | Library | Version | Purpose |
|----------|---------|---------|---------|
| **Database** | SQLDelight | 2.0.2 | Type-safe SQL, local storage |
| **DI** | Koin | 3.5.6 | Dependency injection |
| **Image Loading** | Coil 3 | 3.0.0-rc01 | Async image loading & caching |
| **Navigation** | Voyager | 1.0.0 | Screen navigation |
| **Coroutines** | kotlinx.coroutines | 1.8.1 | Async operations |
## Networking
- **HTTP Client**: Ktor 2.3.12
  - ktor-client-core (commonMain)
  - ktor-client-android (androidMain)
  - ktor-client-content-negotiation (androidMain)
  - ktor-serialization-kotlinx-json (androidMain)
  - Used for: OpenStreetMap Nominatim reverse geocoding API
  - Rate limiting: 1 request per second (Mutex-based)
  - No API key required
- **Serialization**: kotlinx-serialization-json 1.6.3
  - Used for JSON parsing (Nominatim responses, DataStore preferences)
| **Testing** | kotlin-test | 2.0.20 | Testing framework |
| **Flow Testing** | Turbine | 1.1.0 | Flow testing utilities |

### Platform-Specific Dependencies

#### Android
- **Minimum SDK**: API 26 (Android 8.0 Oreo)
- **Target SDK**: API 35
- **Compile SDK**: API 35
- **Java Version**: 11
- AndroidX ExifInterface for EXIF metadata
- Android MediaStore for photo access
- Bitmap/Canvas for image editing
- ML Kit Image Labeling for AI tagging
- MapLibre Android SDK for interactive maps
- **Advanced AI Capabilities** (SDK 26+):
  * Neural Networks API (NNAPI) - Hardware-accelerated ML
  * TensorFlow Lite with GPU delegation
  * MediaPipe framework support
  * Enhanced Camera2 API for real-time processing
  * Downloadable ML models

#### iOS
- ImageIO framework for EXIF metadata
- PHPhotoLibrary for photo access
- CoreImage/CoreGraphics for image editing

## Development Setup

### Prerequisites
- **JDK**: Java 17+
- **Android Studio**: Latest stable (for Android development)
- **Xcode**: Latest stable (for iOS development, macOS only)
- **Gradle**: 8.10+ (wrapper included)

### Project Structure

```
kmp_test/
├── composeApp/                 # Main KMP module
│   ├── src/
│   │   ├── commonMain/         # Shared code (70-80%)
│   │   │   ├── kotlin/
│   │   │   │   └── com/photogallery/
│   │   │   │       ├── App.kt
│   │   │   │       ├── ui/          # Compose UI
│   │   │   │       ├── domain/      # Business logic
│   │   │   │       ├── data/        # Data layer
│   │   │   │       └── di/          # Dependency injection
│   │   │   ├── composeResources/    # Shared resources
│   │   │   └── sqldelight/          # Database schemas
│   │   ├── androidMain/        # Android-specific (10-15%)
│   │   │   └── kotlin/
│   │   │       └── com/photogallery/
│   │   │           ├── MainActivity.kt
│   │   │           └── platform/
│   │   ├── iosMain/            # iOS-specific (10-15%)
│   │   │   └── kotlin/
│   │   │       └── com/photogallery/
│   │   │           └── platform/
│   │   ├── commonTest/         # Shared tests
│   │   ├── androidUnitTest/    # Android unit tests
│   │   └── iosTest/            # iOS tests
│   └── build.gradle.kts
├── gradle/
│   ├── libs.versions.toml      # Version catalog
│   └── wrapper/
├── build.gradle.kts
├── settings.gradle.kts
└── gradle.properties
```

### Build Commands

#### Android
```bash
# Assemble debug APK
.\gradlew.bat composeApp:assembleDebug

# Run unit tests
.\gradlew.bat composeApp:testDebugUnitTest

# Install on device
.\gradlew.bat composeApp:installDebug
```

#### iOS (macOS only)
```bash
# Build iOS framework
./gradlew linkDebugFrameworkIosSimulatorArm64

# Open Xcode project
open iosApp/iosApp.xcodeproj
```

#### Testing
```bash
# Run all tests
.\gradlew.bat test

# Run specific test file
.\gradlew.bat composeApp:testDebugUnitTest --tests "PhotoGalleryViewModelTest"
```

## Database Configuration

### SQLDelight Setup

```kotlin
// build.gradle.kts
sqldelight {
    databases {
        create("PhotoDatabase") {
            packageName.set("com.photogallery.data.db")
        }
    }
}
```

### Schema Organization
```
composeApp/src/commonMain/sqldelight/com/photogallery/data/
├── PhotoDatabase.sq          # Database schema
├── Photo.sq                  # Photo queries
├── Album.sq                  # Album queries
├── PhotoAlbumJunction.sq     # Junction table queries
├── Tag.sq                    # Tag queries
└── PhotoTagJunction.sq       # Tag junction queries
```

### Database Driver Initialization

#### Android
```kotlin
class AndroidDatabaseDriverFactory(private val context: Context) {
    fun createDriver(): SqlDriver {
        return AndroidSqliteDriver(
            PhotoDatabase.Schema,
            context,
            "photo_gallery.db"
        )
    }
}
```

#### iOS
```kotlin
class IOSDatabaseDriverFactory {
    fun createDriver(): SqlDriver {
        return NativeSqliteDriver(
            PhotoDatabase.Schema,
            "photo_gallery.db"
        )
    }
}
```

## Dependency Injection Setup

### Koin Configuration

```kotlin
// commonMain - Module definitions
val dataModule = module {
    single<PhotoRepository> { PhotoRepositoryImpl(get(), get()) }
    single<AlbumRepository> { AlbumRepositoryImpl(get()) }
}

val domainModule = module {
    factory { GetPhotosUseCase(get()) }
    factory { CreateAlbumUseCase(get()) }
}

val presentationModule = module {
    viewModel { PhotoGalleryViewModel(get(), get()) }
    viewModel { (albumId: Long) -> AlbumDetailViewModel(get(), get(), albumId) }
}

// androidMain - Platform module
fun androidPlatformModule(context: Context) = module {
    single<Context> { context }
    single<PhotoDatabase> { 
        AndroidDatabaseDriverFactory(get()).createDriver()
            .let { PhotoDatabase(it) }
    }
    single<ImageLoader> { createAndroidImageLoader(get()) }
}

// iosMain - Platform module
fun iosPlatformModule() = module {
    single<PhotoDatabase> {
        IOSDatabaseDriverFactory().createDriver()
            .let { PhotoDatabase(it) }
    }
    single<ImageLoader> { createIOSImageLoader() }
}
```

### Initialization

#### Android
```kotlin
class PhotoGalleryApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        startKoin {
            modules(
                androidPlatformModule(this@PhotoGalleryApplication),
                dataModule,
                domainModule,
                presentationModule
            )
        }
    }
}
```

#### iOS
```kotlin
fun initKoinIos() {
    startKoin {
        modules(
            iosPlatformModule(),
            dataModule,
            domainModule,
            presentationModule
        )
    }
}
```

## Image Loading Configuration

### Coil Setup

```kotlin
// Android
fun createAndroidImageLoader(context: Context): ImageLoader {
    return ImageLoader.Builder(context)
        .memoryCache {
            MemoryCache.Builder(context)
                .maxSizePercent(0.20) // 20% of memory
                .build()
        }
        .diskCache {
            DiskCache.Builder()
                .directory(context.cacheDir.resolve("image_cache").absolutePath.toPath())
                .maxSizeBytes(200 * 1024 * 1024) // 200MB
                .build()
        }
        .crossfade(true)
        .build()
}

// iOS
fun createIOSImageLoader(): ImageLoader {
    val cacheDir = NSFileManager.defaultManager
        .URLsForDirectory(NSCachesDirectory, NSUserDomainMask)
        .first() as NSURL
    
    return ImageLoader.Builder(PlatformContext.INSTANCE)
        .memoryCache {
            MemoryCache.Builder()
                .maxSizePercent(0.20)
                .build()
        }
        .diskCache {
            DiskCache.Builder()
                .directory(cacheDir.path + "/image_cache")
                .maxSizeBytes(200 * 1024 * 1024)
                .build()
        }
        .crossfade(true)
        .build()
}
```

## Testing Setup

### Test Dependencies
```kotlin
commonTest.dependencies {
    implementation(kotlin("test"))
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.8.1")
    implementation("app.cash.turbine:turbine:1.1.0")
}
```

### Test Utilities

#### Mock Repository Pattern
```kotlin
class MockPhotoRepository : PhotoRepository {
    var photos = mutableListOf<Photo>()
    var shouldThrowError = false
    
    override suspend fun getPhotos(limit: Int, offset: Int, sortBy: SortBy): List<Photo> {
        if (shouldThrowError) throw Exception("Test error")
        return photos.sortedByDescending { it.dateTaken }
            .drop(offset)
            .take(limit)
    }
}
```

#### Flow Testing with Turbine
```kotlin
@Test
fun `observePhotos emits updates`() = runTest {
    repository.observePhotos().test {
        // Initial emission
        assertEquals(emptyList(), awaitItem())
        
        // Add photo
        repository.insertPhoto(photo1)
        assertEquals(listOf(photo1), awaitItem())
    }
}
```

## Performance Configuration

### Build Performance
```properties
# gradle.properties
org.gradle.parallel=true
org.gradle.caching=true
org.gradle.jvmargs=-Xmx4096m
kotlin.code.style=official
kotlin.mpp.androidGradlePluginCompatibility.nowarn=true
kotlin.native.ignoreDisabledTargets=true
```

### Runtime Performance
- **Lazy Loading**: PAGE_SIZE = 20
- **Memory Cache**: 20% of available memory
- **Disk Cache**: 200MB
- **Database Indexing**: All frequently queried fields

## Technical Constraints

### Platform Minimums
- **Android**: API 26 (Android 8.0 Oreo)
  * Upgraded from API 24 to enable advanced AI capabilities
  * Enables NNAPI, TensorFlow Lite GPU, MediaPipe
  * Verified in manifest: minSdkVersion="26"
- **iOS**: iOS 15.0

### Memory Targets
- Typical usage: < 200MB
- Max cache: 200MB disk + 20% memory

### Performance Targets
- Cold start: < 2 seconds
- Scrolling: 60fps
- Search: < 500ms

## Known Technical Limitations

### KMP Limitations
1. Some Material 3 components not available in commonMain (e.g., NavigationBarItem)
2. Platform-specific implementations required for:
   - File system access
   - EXIF metadata extraction
   - Image editing
   - Permissions
   - Sharing

### Build Considerations
- iOS builds require macOS with Xcode
- Windows development limited to Android only
- Configuration cache improves build times significantly

## Troubleshooting

### Common Issues

#### Issue: iOS targets disabled on Windows
```
Warning: The following Kotlin/Native targets cannot be built on this machine
```
**Solution**: Add to gradle.properties:
```properties
kotlin.native.ignoreDisabledTargets=true
```

#### Issue: AGP version warning
```
Warning: AGP 8.7.0 is higher than Kotlin's max tested (8.5)
```
**Solution**: Safe to ignore or add:
```properties
kotlin.mpp.androidGradlePluginCompatibility.nowarn=true
```

#### Issue: Configuration cache warnings
**Solution**: Use `--configuration-cache` flag:
```bash
.\gradlew.bat assembleDebug --configuration-cache
```

---

*This document defines the technical setup and configuration. See systemPatterns.md for architecture and design patterns.*
