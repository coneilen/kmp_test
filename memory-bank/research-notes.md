# Research Notes

**Last Updated**: November 8, 2025

This document captures research findings, comparisons, and technical investigations conducted during the project.

---

## Pre-Implementation Research

### Status: ✅ Completed

Required research areas (from Pre-Implementation Protocol):
1. ✅ Kotlin Multiplatform project structure (2025 standards) - COMPLETED
2. ✅ Compose Multiplatform UI patterns for Android/iOS - COMPLETED
3. ✅ Image loading and caching libraries for KMP - COMPLETED
4. ✅ Local database solutions for KMP - COMPLETED
5. ✅ Dependency injection frameworks for KMP - COMPLETED
6. ✅ EXIF metadata extraction in KMP - COMPLETED
7. ✅ Image editing libraries compatible with KMP - COMPLETED
8. ✅ Performance optimization for large image galleries - COMPLETED

---

## 1. KMP Project Structure (2025)

**Research Date**: November 8, 2025

### Official Templates & Tools

#### Kotlin Multiplatform Wizard (Official)
- **URL**: https://kmp.jetbrains.com/
- **Description**: Official JetBrains wizard for creating KMP projects
- **Features**:
  - Choose platforms (Android, iOS, Desktop, Web)
  - Pre-configured build scripts
  - Sample code structure
  - Dependency management setup
- **Recommendation**: ✅ **PRIMARY CHOICE** for project initialization

#### Fleet / IntelliJ IDEA Templates
- Built-in templates in JetBrains IDEs
- Quick start with sensible defaults
- Good for exploratory projects

### 2025 Best Practices for Project Structure

#### Recommended Module Organization

**Single Module Approach** (Recommended for this project):
```
composeApp/
├── src/
│   ├── commonMain/          # Shared code (70-80% of codebase)
│   │   ├── kotlin/
│   │   │   ├── [package]/
│   │   │   │   ├── App.kt   # Main app entry
│   │   │   │   ├── ui/      # Compose UI
│   │   │   │   │   ├── screens/
│   │   │   │   │   ├── components/
│   │   │   │   │   └── theme/
│   │   │   │   ├── domain/  # Business logic
│   │   │   │   │   ├── model/
│   │   │   │   │   ├── usecase/
│   │   │   │   │   └── repository/ (interfaces)
│   │   │   │   ├── data/    # Data layer
│   │   │   │   │   ├── repository/ (implementations)
│   │   │   │   │   ├── source/
│   │   │   │   │   └── mapper/
│   │   │   │   ├── di/      # Dependency injection
│   │   │   │   └── util/    # Utilities
│   │   └── resources/       # Shared resources
│   ├── androidMain/         # Android-specific (10-15%)
│   │   └── kotlin/
│   │       └── [package]/
│   │           ├── MainActivity.kt
│   │           └── platform/
│   ├── iosMain/             # iOS-specific (10-15%)
│   │   └── kotlin/
│   │       └── [package]/
│   │           └── platform/
│   ├── commonTest/          # Shared tests
│   ├── androidUnitTest/     # Android unit tests
│   └── iosTest/             # iOS tests
```

**Multi-Module Approach** (Alternative for larger projects):
```
project/
├── shared/                  # Core business logic
├── feature/
│   ├── gallery/
│   ├── album/
│   └── editor/
├── composeApp/              # UI layer
└── iosApp/                  # iOS wrapper
```

#### Key 2025 Standards

1. **Gradle Version Catalogs** (libs.versions.toml)
   - Centralized dependency management
   - Type-safe accessors
   - Version alignment across modules

2. **Kotlin 2.0+ with K2 Compiler**
   - Improved compilation speed
   - Better IDE performance
   - Enhanced type inference

3. **Compose Multiplatform 1.7+**
   - Stable iOS support
   - Material 3 components
   - Resource management improvements

4. **Expect/Actual Mechanism**
   - Use for platform-specific implementations
   - Keep expect declarations minimal
   - Document platform differences

5. **Gradle Build Configuration**
   - Use Kotlin DSL (build.gradle.kts)
   - Configure source sets properly
   - Optimize build performance

### Build Configuration Best Practices

#### gradle/libs.versions.toml Structure
```toml
[versions]
kotlin = "2.0.20"
compose = "1.7.0"
# ...

[libraries]
kotlin-test = { module = "org.jetbrains.kotlin:kotlin-test", version.ref = "kotlin" }
# ...

[plugins]
kotlinMultiplatform = { id = "org.jetbrains.kotlin.multiplatform", version.ref = "kotlin" }
# ...
```

#### Platform Configuration
- **Android**: minSdk 24, targetSdk 35, compileSdk 35
- **iOS**: Deployment target 15.0+
- **Compose**: Material 3 as default
- **Navigation**: Compose Navigation Multiplatform or alternatives

### Resource Management (2025)

**Compose Resources** (New in Compose MP 1.6+):
```
composeApp/src/commonMain/
└── composeResources/
    ├── drawable/
    ├── font/
    ├── files/
    └── values/
        └── strings.xml
```

Access via generated `Res` object:
```kotlin
Image(painterResource(Res.drawable.icon))
Text(stringResource(Res.string.app_name))
```

### Platform-Specific Code Patterns

**Expect/Actual for File System**:
```kotlin
// commonMain
expect class FileSystemAccess {
    suspend fun getPhotos(): List<Photo>
}

// androidMain
actual class FileSystemAccess {
    actual suspend fun getPhotos(): List<Photo> {
        // Android MediaStore implementation
    }
}

// iosMain
actual class FileSystemAccess {
    actual suspend fun getPhotos(): List<Photo> {
        // iOS PHPhotoLibrary implementation
    }
}
```

### Findings & Recommendations

✅ **Use Kotlin Multiplatform Wizard** for project initialization
✅ **Single module approach** (composeApp) sufficient for this project
✅ **Gradle Version Catalogs** for dependency management
✅ **Compose Resources** for shared assets
✅ **Expect/Actual** for platform-specific features (file access, permissions, EXIF, sharing)
✅ **Clean Architecture** with clear separation: UI → Domain → Data
✅ Target **Android 7.0+ (API 24)** and **iOS 15.0+**

### References
- Kotlin Multiplatform Official Docs: https://kotlinlang.org/docs/multiplatform.html
- Compose Multiplatform: https://www.jetbrains.com/compose-multiplatform/
- KMP Wizard: https://kmp.jetbrains.com/

---

## 2. Compose Multiplatform UI Patterns

**Research Date**: November 8, 2025

### Platform Adaptation Strategies

#### Material 3 for Android
- Use Material 3 components from `compose.material3`
- Dynamic theming support (Material You colors)
- Standard Material components: Scaffold, TopAppBar, NavigationBar, FAB
- Material motion and elevation

#### iOS Human Interface Guidelines
- Adapt to iOS visual language while using Compose
- Use iOS-appropriate navigation patterns (TabView, NavigationStack)
- Match iOS spacing and sizing conventions
- Consider iOS-specific interactions (swipe gestures, long press)

### Recommended Approach: Adaptive UI

**Option 1: Platform-Specific Composables**
```kotlin
@Composable
expect fun PlatformScaffold(content: @Composable () -> Unit)

// androidMain
@Composable
actual fun PlatformScaffold(content: @Composable () -> Unit) {
    MaterialTheme { Scaffold { content() } }
}

// iosMain
@Composable
actual fun PlatformScaffold(content: @Composable () -> Unit) {
    // iOS-styled container
    content()
}
```

**Option 2: Conditional UI (Recommended)**
```kotlin
@Composable
fun AppScaffold(content: @Composable () -> Unit) {
    when (Platform.current) {
        Platform.Android -> MaterialScaffold(content)
        Platform.iOS -> IOSScaffold(content)
    }
}
```

### Navigation Solutions (2025)

#### 1. Compose Navigation Multiplatform
- **Status**: Stable for KMP (as of Compose MP 1.7+)
- **Pros**: 
  - Official Jetpack library, now multiplatform
  - Type-safe navigation with kotlinx.serialization
  - Familiar API for Android developers
  - Deep linking support
- **Cons**:
  - Newer to KMP, less battle-tested than Android-only version
  - Limited iOS-specific navigation patterns
- **Recommendation**: ✅ **GOOD CHOICE** for teams familiar with Android Navigation

#### 2. Voyager
- **Status**: Mature, widely used in KMP projects
- **Pros**:
  - Built specifically for KMP
  - Screen-based navigation model
  - Tab navigation support
  - BottomSheet navigation
  - Transitions and animations
  - Android ViewModel integration
- **Cons**:
  - Third-party library
  - Different mental model from Jetpack Navigation
- **Recommendation**: ✅ **EXCELLENT CHOICE** for KMP-first projects
- **GitHub**: cafe-adriel/voyager

#### 3. Decompose
- **Status**: Very mature, production-ready
- **Pros**:
  - Lifecycle-aware components
  - Predictable state management
  - Navigation independent of Compose
  - Excellent for complex navigation
  - Strong iOS integration
- **Cons**:
  - Steeper learning curve
  - More boilerplate than alternatives
  - Architecture-heavy approach
- **Recommendation**: ⚠️ **OVERKILL** for this project complexity
- **GitHub**: arkivanov/Decompose

#### 4. Appyx
- **Status**: Modern, innovative approach
- **Pros**:
  - Gesture-driven navigation
  - Beautiful transitions
  - Model-driven architecture
- **Cons**:
  - Less mature than alternatives
  - Smaller community
  - Learning curve
- **Recommendation**: ⚠️ **TOO EXPERIMENTAL** for production project

### UI Component Patterns

#### State Hoisting
```kotlin
@Composable
fun PhotoGrid(
    photos: List<Photo>,
    onPhotoClick: (Photo) -> Unit
) {
    // Stateless composable
    LazyVerticalGrid(columns = GridCells.Adaptive(120.dp)) {
        items(photos) { photo ->
            PhotoThumbnail(photo, onPhotoClick)
        }
    }
}
```

#### ViewModel Integration
```kotlin
class PhotoGalleryViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(GalleryUiState())
    val uiState: StateFlow<GalleryUiState> = _uiState.asStateFlow()
    
    fun loadPhotos() {
        viewModelScope.launch {
            // Load photos
        }
    }
}

@Composable
fun PhotoGalleryScreen(viewModel: PhotoGalleryViewModel) {
    val uiState by viewModel.uiState.collectAsState()
    PhotoGrid(photos = uiState.photos)
}
```

### Theme System

#### Shared Theme with Platform Variants
```kotlin
// commonMain
@Composable
fun AppTheme(
    useDarkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (useDarkTheme) darkColors() else lightColors()
    
    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        content = content
    )
}

// androidMain - Material You support
@Composable
fun AppTheme(
    useDarkTheme: Boolean = isSystemInDarkTheme(),
    useDynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        useDynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (useDarkTheme) dynamicDarkColorScheme(context)
            else dynamicLightColorScheme(context)
        }
        else -> if (useDarkTheme) darkColors() else lightColors()
    }
    // ...
}
```

### Key Findings & Recommendations

✅ **Navigation**: Use **Voyager** for KMP-native navigation with good iOS support
✅ **UI Pattern**: Conditional platform-specific UI where needed, shared composables elsewhere
✅ **Theme**: Material 3 base with platform adaptations
✅ **State**: Kotlin StateFlow + Compose collectAsState()
✅ **Resources**: Use Compose Resources for strings, drawables, fonts
✅ **Layout**: LazyColumn/LazyVerticalGrid for lists and grids

### References
- Compose Multiplatform Docs: https://www.jetbrains.com/lp/compose-multiplatform/
- Voyager: https://github.com/adrielcafe/voyager
- Compose Navigation: https://developer.android.com/jetpack/compose/navigation

---

## 3. Image Loading & Caching Libraries

**Research Date**: November 8, 2025

### Libraries Evaluated

#### 1. Coil 3 (Coil Multiplatform)
- **Version**: 3.0.0+ (Stable KMP support since 3.0)
- **KMP Support**: ✅ Full (Android, iOS, Desktop, Web)
- **GitHub**: coil-kt/coil
- **Pros**:
  - Official Compose integration (`AsyncImage` composable)
  - Automatic memory and disk caching
  - Request lifecycle management
  - Image transformations (crop, blur, rounded corners)
  - Placeholder and error state support
  - GIF and SVG support
  - Excellent performance
  - Large community, actively maintained
  - Coroutines-first API
- **Cons**:
  - Slightly larger APK size (comprehensive features)
  - Some advanced features Android-only initially
- **Cache Strategy**:
  - Memory cache (LRU)
  - Disk cache (configurable size and location)
  - Automatic cache eviction
- **API Example**:
```kotlin
AsyncImage(
    model = ImageRequest.Builder(LocalPlatformContext.current)
        .data(photoUri)
        .crossfade(true)
        .build(),
    contentDescription = "Photo",
    modifier = Modifier.size(120.dp),
    placeholder = painterResource(Res.drawable.placeholder),
    error = painterResource(Res.drawable.error)
)
```
- **Performance**: Excellent (battle-tested on Android, optimized for iOS)
- **Recommendation**: ✅ **TOP CHOICE** - Production-ready, official Compose support, great performance

#### 2. Kamel
- **Version**: 0.9.x
- **KMP Support**: ✅ Full (Android, iOS, Desktop, JS)
- **GitHub**: Kamel-Media/Kamel
- **Pros**:
  - Built specifically for Compose Multiplatform
  - Lightweight
  - Coroutines-based
  - Memory and disk caching
  - Support for multiple sources (URL, File, Resource)
  - Transformations support
- **Cons**:
  - Smaller community than Coil
  - Less feature-complete
  - Documentation could be better
  - Less frequent updates
- **API Example**:
```kotlin
KamelImage(
    resource = asyncPainterResource(photoUrl),
    contentDescription = "Photo",
    modifier = Modifier.size(120.dp),
    onLoading = { CircularProgressIndicator() },
    onFailure = { ErrorPlaceholder() }
)
```
- **Performance**: Good, lightweight
- **Recommendation**: ⚠️ **ALTERNATIVE** - Good if minimizing dependencies, but Coil is more mature

#### 3. Compose ImageLoader
- **Version**: 1.7.x
- **KMP Support**: ✅ Full
- **GitHub**: qdsfdhvh/compose-imageloader
- **Pros**:
  - Designed for Compose Multiplatform
  - Modular architecture
  - Disk and memory caching
  - Request management
- **Cons**:
  - Smaller ecosystem
  - Less documentation
  - Community support limited
- **Recommendation**: ❌ **NOT RECOMMENDED** - Less mature than Coil or Kamel

#### 4. Ktor + Custom Caching
- **Approach**: Use Ktor for network requests, implement custom caching
- **Pros**:
  - Full control
  - Minimal dependencies
- **Cons**:
  - Significant development effort
  - Need to handle edge cases
  - Cache invalidation complexity
  - Memory management challenges
- **Recommendation**: ❌ **NOT RECOMMENDED** - Reinventing the wheel

### Caching Strategy Considerations

#### Memory Cache
- LRU (Least Recently Used) eviction
- Size limit: 20-25% of available memory
- WeakReference for bitmaps to allow GC

#### Disk Cache
- Thumbnail cache: Persistent across app launches
- Full image cache: Temporary (cleared on low storage)
- Size limit: 100-200MB for thumbnails

#### Cache Keys
- Use file path + modification timestamp as key
- Invalidate cache entry if file changes

### Performance Optimization Patterns

1. **Progressive Loading**:
   - Load low-res placeholder → medium-res thumbnail → full-res image
   
2. **Viewport-Aware Loading**:
   - Prioritize visible items
   - Pre-load adjacent items
   - Cancel requests for scrolled-away items

3. **Downsampling**:
   - Load images at required resolution only
   - Use subsampling for large images (>4K)

4. **Background Processing**:
   - Decode images off main thread
   - Use worker coroutines for thumbnail generation

### Final Recommendation

**Selected Library: Coil 3 (Coil Multiplatform)**

**Justification**:
1. ✅ **Production-ready**: Proven track record on Android, stable KMP support
2. ✅ **Official Compose integration**: `AsyncImage` composable, seamless API
3. ✅ **Comprehensive caching**: Memory + disk, automatic management
4. ✅ **Performance**: Optimized for both Android and iOS
5. ✅ **Community**: Large, active community and JetBrains backing
6. ✅ **Features**: Transformations, placeholders, lifecycle-aware
7. ✅ **Future-proof**: Actively maintained, regular updates

### Configuration for Photo Gallery

```kotlin
// Configure Coil for the app
val imageLoader = ImageLoader.Builder(context)
    .memoryCache {
        MemoryCache.Builder(context)
            .maxSizePercent(0.20) // 20% of available memory
            .build()
    }
    .diskCache {
        DiskCache.Builder()
            .directory(context.cacheDir.resolve("image_cache"))
            .maxSizeBytes(200 * 1024 * 1024) // 200 MB
            .build()
    }
    .respectCacheHeaders(false) // Local files don't need cache headers
    .build()
```

### References
- Coil: https://coil-kt.github.io/coil/
- Kamel: https://github.com/Kamel-Media/Kamel
- Image Loading Best Practices: https://developer.android.com/topic/performance/graphics

---

## 4. Database Solutions for KMP

**Research Date**: November 8, 2025

### Solutions Evaluated

#### 1. SQLDelight
- **Version**: 2.0+ (Full KMP support)
- **Developer**: Cash App (Block/Square)
- **KMP Support**: ✅ Excellent (Android, iOS, Desktop, JS, Native)
- **GitHub**: cashapp/sqldelight
- **Type Safety**: ✅✅✅ **Excellent** - Generates type-safe Kotlin APIs from SQL
- **Performance**: ✅✅✅ **Excellent** - Direct SQL, minimal overhead

**Pros**:
- Write SQL, get type-safe Kotlin APIs
- Compile-time verification of SQL queries
- No runtime reflection
- Multiplatform from the ground up
- Excellent IDE support (syntax highlighting, autocomplete)
- Supports migrations
- Reactive queries (Flow support)
- Very mature and battle-tested
- Small runtime overhead
- Clear separation: SQL in `.sq` files, Kotlin code generated

**Cons**:
- Need to know SQL
- More setup than annotation-based ORM
- Manual migration scripts

**Architecture**:
```
src/commonMain/
  └── sqldelight/
      └── com/example/app/
          └── data/
              ├── PhotoDatabase.sq    # Schema definition
              └── Photo.sq            # Queries
```

**Example Schema**:
```sql
-- PhotoDatabase.sq
CREATE TABLE Photo (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    path TEXT NOT NULL,
    fileName TEXT NOT NULL,
    dateToken INTEGER NOT NULL,
    fileSize INTEGER NOT NULL,
    width INTEGER,
    height INTEGER,
    isFavorite INTEGER DEFAULT 0
);

CREATE INDEX photo_date_idx ON Photo(dateTaken);

-- Photo.sq
selectAll:
SELECT * FROM Photo ORDER BY dateTaken DESC;

selectById:
SELECT * FROM Photo WHERE id = ?;

insert:
INSERT INTO Photo(path, fileName, dateTaken, fileSize, width, height)
VALUES (?, ?, ?, ?, ?, ?);

toggleFavorite:
UPDATE Photo SET isFavorite = NOT isFavorite WHERE id = ?;
```

**Generated Kotlin API**:
```kotlin
val photos: Flow<List<Photo>> = database.photoQueries.selectAll()
    .asFlow()
    .mapToList()

database.photoQueries.insert(
    path = "/path/to/photo.jpg",
    fileName = "photo.jpg",
    dateTaken = System.currentTimeMillis(),
    fileSize = 1024000,
    width = 1920,
    height = 1080
)
```

**Performance**: Excellent for read-heavy workloads (perfect for photo gallery)
**Recommendation**: ✅✅✅ **TOP CHOICE**

---

#### 2. Room (Kotlin Multiplatform)
- **Version**: 2.7.0-alpha01+ (KMP support experimental)
- **Developer**: Google (Jetpack)
- **KMP Support**: ⚠️ **Alpha** - Official KMP support added recently
- **Type Safety**: ✅✅ **Good** - Annotation-based, compile-time verification
- **Performance**: ✅✅ **Good**

**Pros**:
- Official Google library
- Familiar to Android developers
- Annotation-based (less boilerplate than SQL)
- Compile-time verification
- Migration support
- Flow/LiveData support
- Good documentation

**Cons**:
- **KMP support still in alpha** (as of late 2024/early 2025)
- Less mature on iOS than SQLDelight
- More dependencies
- Annotation processing overhead
- Primarily Android-focused historically

**Example**:
```kotlin
@Entity(tableName = "photos")
data class PhotoEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    @ColumnInfo(name = "path") val path: String,
    @ColumnInfo(name = "file_name") val fileName: String,
    @ColumnInfo(name = "date_taken") val dateTaken: Long,
    // ...
)

@Dao
interface PhotoDao {
    @Query("SELECT * FROM photos ORDER BY date_taken DESC")
    fun getAllPhotos(): Flow<List<PhotoEntity>>
    
    @Insert
    suspend fun insertPhoto(photo: PhotoEntity)
    
    @Query("SELECT * FROM photos WHERE id = :id")
    suspend fun getPhotoById(id: Long): PhotoEntity?
}

@Database(entities = [PhotoEntity::class], version = 1)
abstract class AppDatabase : RoomDatabase() {
    abstract fun photoDao(): PhotoDao
}
```

**Performance**: Good, comparable to SQLDelight
**Recommendation**: ⚠️ **RISKY** - KMP support too new, could have stability issues

---

#### 3. Realm Kotlin
- **Version**: 1.16.0+
- **Developer**: MongoDB
- **KMP Support**: ✅ Full (Android, iOS, macOS)
- **Type Safety**: ✅ **Good** - Kotlin-first API
- **Performance**: ✅✅✅ **Excellent** - Very fast, especially for object queries

**Pros**:
- Excellent KMP support
- Object-oriented database (no SQL)
- Very fast for complex object queries
- Reactive queries (Flow support)
- Lazy loading
- Automatic schema migrations (most cases)
- Built-in encryption
- Sync capabilities (if needed later)

**Cons**:
- Different mental model (object DB vs relational)
- Larger library size
- Objects must extend `RealmObject` or be `EmbeddedRealmObject`
- Steeper learning curve
- Memory mapped files (can use significant disk space)
- Overkill for simple data models

**Example**:
```kotlin
class Photo : RealmObject {
    @PrimaryKey var id: ObjectId = ObjectId()
    var path: String = ""
    var fileName: String = ""
    var dateTaken: RealmInstant = RealmInstant.now()
    var fileSize: Long = 0
    var width: Int = 0
    var height: Int = 0
    var isFavorite: Boolean = false
}

// Usage
val realm = Realm.open(config)
val photos: Flow<ResultsChange<Photo>> = realm.query<Photo>()
    .sort("dateTaken", Sort.DESCENDING)
    .asFlow()
```

**Performance**: Excellent, especially for complex queries and relationships
**Recommendation**: ⚠️ **OVERKILL** - Feature-rich but unnecessary complexity for this use case

---

#### 4. DataStore (Kotlin Multiplatform)
- **Version**: 1.1.0+
- **Developer**: Google (Jetpack)
- **KMP Support**: ✅ Experimental KMP support
- **Use Case**: Key-value storage, preferences, small data

**Pros**:
- Type-safe (with Protocol Buffers)
- Coroutines-based
- Flow support
- Transactions

**Cons**:
- **NOT suitable for relational data**
- **NOT suitable for large datasets**
- Designed for preferences, not structured data

**Recommendation**: ❌ **NOT SUITABLE** - Wrong tool for photo gallery database

---

### Database Schema Requirements

For the photo gallery app, we need:

1. **Photo Table**:
   - id, path, fileName, dateTaken, dateModified, fileSize
   - width, height, orientation
   - isFavorite
   - thumbnailPath (optional, for cached thumbnails)

2. **Album Table**:
   - id, name, coverPhotoId, dateCreated, dateModified

3. **PhotoAlbumJunction** (many-to-many):
   - photoId, albumId

4. **Tag Table**:
   - id, name, color (optional)

5. **PhotoTagJunction** (many-to-many):
   - photoId, tagId

6. **ExifMetadataCache** (optional):
   - photoId, cameraModel, iso, aperture, shutterSpeed, location, etc.

### Performance Considerations

**For a photo gallery with 10,000+ photos**:
- **Indexing is critical**: Index on dateTaken, fileName, isFavorite
- **Pagination**: Query in chunks (e.g., 100 at a time)
- **Background loading**: Load metadata in background threads
- **Lazy loading**: Don't load all photos at startup

**Read vs Write Ratio**: 95% reads, 5% writes → Optimize for read performance

### Final Recommendation

**Selected Database: SQLDelight**

**Justification**:
1. ✅ **Mature KMP support**: Battle-tested across platforms
2. ✅ **Performance**: Excellent for read-heavy workloads
3. ✅ **Type safety**: Compile-time verification of SQL
4. ✅ **Simplicity**: Direct SQL, no magic, easy to debug
5. ✅ **Small footprint**: Minimal runtime overhead
6. ✅ **Flow support**: Reactive queries perfect for Compose
7. ✅ **IDE support**: Great tooling in IntelliJ/Android Studio
8. ✅ **Production-ready**: Used by major apps (Cash App, etc.)
9. ✅ **Perfect fit**: Relational data, structured queries, indexing support

**SQLDelight vs Room**: Room's KMP support is too new (alpha). SQLDelight is production-ready.
**SQLDelight vs Realm**: Realm is overkill for this use case. SQLDelight is simpler and sufficient.

### Sample SQLDelight Setup

```kotlin
// build.gradle.kts
plugins {
    id("app.cash.sqldelight") version "2.0.1"
}

sqldelight {
    databases {
        create("PhotoGalleryDatabase") {
            packageName.set("com.example.photogallery.data.db")
        }
    }
}

// commonMain dependencies
commonMain.dependencies {
    implementation("app.cash.sqldelight:coroutines-extensions:2.0.1")
}

// androidMain dependencies
androidMain.dependencies {
    implementation("app.cash.sqldelight:android-driver:2.0.1")
}

// iosMain dependencies
iosMain.dependencies {
    implementation("app.cash.sqldelight:native-driver:2.0.1")
}
```

### References
- SQLDelight: https://cashapp.github.io/sqldelight/
- Room KMP: https://developer.android.com/kotlin/multiplatform
- Realm Kotlin: https://www.mongodb.com/docs/realm/sdk/kotlin/

---

## 5. Dependency Injection Frameworks

**Research Date**: November 8, 2025

### Frameworks Evaluated

#### 1. Koin (Multiplatform)
- **Version**: 3.5.0+ (Full KMP support)
- **Type**: **Runtime DI** (Service Locator pattern)
- **Developer**: InsertKoinIO
- **KMP Support**: ✅✅✅ **Excellent** (Android, iOS, Desktop, JS)
- **GitHub**: InsertKoinIO/koin

**Pros**:
- **Designed for KMP from the ground up**
- Very simple API, minimal boilerplate
- DSL-based module definition
- No code generation, no reflection (on newer versions)
- Excellent Compose integration (`koinInject()`, `koinViewModel()`)
- Good documentation and community
- Easy to learn and use
- Supports scopes and qualifiers
- Built-in ViewModel support for Compose
- Testing utilities included

**Cons**:
- Runtime DI (errors at runtime, not compile-time)
- Slightly slower than compile-time DI
- Can be misused (service locator anti-pattern)
- No compile-time safety for dependency graph

**API Example**:
```kotlin
// Module definition
val appModule = module {
    single<PhotoRepository> { PhotoRepositoryImpl(get(), get()) }
    single<PhotoDatabase> { createDatabase(get()) }
    factory<GetPhotosUseCase> { GetPhotosUseCase(get()) }
    viewModel { PhotoGalleryViewModel(get(), get()) }
}

// Initialization
fun initKoin(context: Any) {
    startKoin {
        modules(appModule)
    }
}

// Usage in Compose
@Composable
fun PhotoGalleryScreen() {
    val viewModel: PhotoGalleryViewModel = koinViewModel()
    val repository: PhotoRepository = koinInject()
    // ...
}
```

**Performance**: Good (optimized in recent versions, minimal overhead)
**Learning Curve**: Low (very easy to get started)
**Recommendation**: ✅✅✅ **TOP CHOICE** for pragmatic KMP projects

---

#### 2. Kodein-DI
- **Version**: 7.22.0+
- **Type**: **Runtime DI** (Dependency Injection Container)
- **Developer**: Kodein-Framework
- **KMP Support**: ✅ Full (Android, iOS, JVM, JS, Native)
- **GitHub**: kosi-libs/Kodein

**Pros**:
- Pure Kotlin, KMP-first design
- Type-safe by design
- Supports scopes, contexts, and modules
- Testing utilities
- No reflection
- More "proper DI" than Koin (not service locator)

**Cons**:
- More verbose than Koin
- Steeper learning curve
- Smaller community than Koin
- Less Compose integration out of the box
- More boilerplate code

**API Example**:
```kotlin
val di = DI {
    bind<PhotoRepository>() with singleton { PhotoRepositoryImpl(instance(), instance()) }
    bind<PhotoDatabase>() with singleton { createDatabase(instance()) }
    bind<GetPhotosUseCase>() with factory { GetPhotosUseCase(instance()) }
}

// Usage
class PhotoGalleryViewModel(di: DI) {
    private val repository: PhotoRepository by di.instance()
    private val getPhotosUseCase: GetPhotosUseCase by di.instance()
}
```

**Performance**: Good, similar to Koin
**Learning Curve**: Medium (more concepts to learn)
**Recommendation**: ⚠️ **ALTERNATIVE** - Good but more complex than needed

---

#### 3. Kotlin-inject
- **Version**: 0.7.0+
- **Type**: **Compile-time DI** (JSR-330 annotations + KSP)
- **Developer**: evant (Square/Cash App team)
- **KMP Support**: ✅ Full (KSP-based, all KMP targets)
- **GitHub**: evant/kotlin-inject

**Pros**:
- **Compile-time dependency graph validation**
- **Zero runtime overhead** (all DI resolved at compile time)
- **Type-safe** - errors at compile time, not runtime
- KSP-based (faster than KAPT)
- Small generated code
- JSR-330 compatible (similar to Dagger/Hilt)
- No reflection

**Cons**:
- More boilerplate (annotations required)
- Steeper learning curve
- Less flexible than runtime DI
- Longer build times (code generation)
- Smaller community
- Less Compose integration
- More complex setup

**API Example**:
```kotlin
@Component
abstract class AppComponent {
    abstract val photoRepository: PhotoRepository
    abstract val photoDatabase: PhotoDatabase
    
    @Provides
    fun providePhotoRepository(impl: PhotoRepositoryImpl): PhotoRepository = impl
    
    companion object
}

// Usage
val component = AppComponent::class.create()
val repository = component.photoRepository
```

**Performance**: **Excellent** - Zero runtime overhead
**Learning Curve**: High (similar to Dagger)
**Recommendation**: ⚠️ **OVERKILL** - Compile-time safety not critical for this project size

---

#### 4. Manual DI (Dependency Container Pattern)
- **Type**: No framework, hand-written container
- **KMP Support**: ✅ Works everywhere (it's just Kotlin)

**Pros**:
- No dependencies
- Full control
- Easy to understand and debug
- Zero overhead
- Compile-time safe (if using interfaces)
- Simple for small projects

**Cons**:
- Manual wiring of dependencies
- More boilerplate for larger projects
- No scoping built-in
- No lifecycle management
- Need to implement own patterns

**Example**:
```kotlin
interface DependencyContainer {
    val photoRepository: PhotoRepository
    val photoDatabase: PhotoDatabase
    val getPhotosUseCase: GetPhotosUseCase
}

class DefaultDependencyContainer(
    private val context: PlatformContext
) : DependencyContainer {
    override val photoDatabase: PhotoDatabase by lazy {
        createPhotoDatabase(context)
    }
    
    override val photoRepository: PhotoRepository by lazy {
        PhotoRepositoryImpl(photoDatabase, FileSystemAccess(context))
    }
    
    override val getPhotosUseCase: GetPhotosUseCase by lazy {
        GetPhotosUseCase(photoRepository)
    }
}

// Usage
object Dependencies {
    lateinit var container: DependencyContainer
}

@Composable
fun PhotoGalleryScreen() {
    val viewModel = remember {
        PhotoGalleryViewModel(
            Dependencies.container.getPhotosUseCase,
            Dependencies.container.photoRepository
        )
    }
}
```

**Performance**: Excellent (no overhead)
**Learning Curve**: Low (just Kotlin)
**Recommendation**: ✅ **VIABLE** for small projects, but Koin is better for this scope

---

### Comparison Matrix

| Feature | Koin | Kodein | Kotlin-inject | Manual DI |
|---------|------|--------|---------------|-----------|
| KMP Support | ✅✅✅ | ✅✅ | ✅✅ | ✅✅✅ |
| Compile-time Safety | ❌ | ❌ | ✅✅✅ | ✅ |
| Runtime Overhead | Low | Low | None | None |
| Boilerplate | Low | Medium | High | Medium |
| Learning Curve | Easy | Medium | Hard | Easy |
| Compose Integration | ✅✅✅ | ⚠️ | ⚠️ | Manual |
| Community | Large | Medium | Small | N/A |
| ViewModel Support | ✅✅✅ | ⚠️ | ❌ | Manual |
| Testing Utils | ✅ | ✅ | ⚠️ | Manual |

### DI Architecture for Photo Gallery

**Recommended Module Structure**:
```kotlin
// Data Module
val dataModule = module {
    single<PhotoDatabase> { createPhotoDatabase(get()) }
    single<FileSystemAccess> { FileSystemAccess() }
    single<PhotoRepository> { PhotoRepositoryImpl(get(), get()) }
    single<AlbumRepository> { AlbumRepositoryImpl(get()) }
    single<TagRepository> { TagRepositoryImpl(get()) }
}

// Domain Module
val domainModule = module {
    factory { GetPhotosUseCase(get()) }
    factory { GetAlbumsUseCase(get()) }
    factory { AddPhotoToAlbumUseCase(get(), get()) }
    factory { SearchPhotosUseCase(get(), get()) }
}

// Presentation Module
val presentationModule = module {
    viewModel { PhotoGalleryViewModel(get(), get()) }
    viewModel { AlbumViewModel(get(), get(), get()) }
    viewModel { PhotoDetailViewModel(get()) }
    viewModel { SearchViewModel(get()) }
}

// Platform Module (expect/actual)
val platformModule = module {
    single<ImageLoader> { createImageLoader(get()) }
    single<PermissionHandler> { PermissionHandler() }
}
```

### Final Recommendation

**Selected Framework: Koin**

**Justification**:
1. ✅ **KMP-first design**: Built specifically for multiplatform from the start
2. ✅ **Compose integration**: Excellent support with `koinViewModel()` and `koinInject()`
3. ✅ **Simplicity**: Minimal boilerplate, easy to learn and use
4. ✅ **Community**: Large community, active development, good documentation
5. ✅ **Performance**: Sufficient for this project (runtime overhead minimal)
6. ✅ **ViewModel support**: Built-in ViewModel factory and lifecycle management
7. ✅ **Testing**: Good testing utilities for mocking dependencies
8. ✅ **Proven**: Used in many production KMP apps

**Why not Kotlin-inject?**
- Compile-time safety is nice but not critical for this project size
- More complexity and boilerplate
- Longer build times

**Why not Kodein?**
- More verbose than Koin
- Less Compose integration
- No significant advantages over Koin for this use case

**Why not Manual DI?**
- Koin provides ViewModel support and scoping with minimal overhead
- Better for maintainability and testing

### Koin Setup for Project

```kotlin
// commonMain/kotlin/di/KoinModules.kt
fun initKoin(context: Any) = startKoin {
    modules(
        platformModule,
        dataModule,
        domainModule,
        presentationModule
    )
}

// androidMain
class PhotoGalleryApp : Application() {
    override fun onCreate() {
        super.onCreate()
        initKoin(this)
    }
}

// iosMain
fun initKoinIos() = initKoin(null)
```

### References
- Koin: https://insert-koin.io/
- Kodein: https://kosi-libs.org/kodein/
- Kotlin-inject: https://github.com/evant/kotlin-inject

---

## 6. EXIF Metadata Extraction

**Research Date**: November 8, 2025

### Challenge
EXIF metadata extraction is one of the areas where KMP libraries are limited. Most solutions require platform-specific implementations.

### Approaches Evaluated

#### Option 1: Platform-Specific (Expect/Actual) - RECOMMENDED
Use native platform APIs via expect/actual pattern.

**Android: ExifInterface**
```kotlin
// androidMain
actual class ExifExtractor {
    actual suspend fun extractMetadata(filePath: String): PhotoMetadata {
        return withContext(Dispatchers.IO) {
            val exif = ExifInterface(filePath)
            PhotoMetadata(
                dateTaken = exif.getDateTime(),
                cameraModel = exif.getAttribute(ExifInterface.TAG_MODEL),
                cameraMake = exif.getAttribute(ExifInterface.TAG_MAKE),
                iso = exif.getAttribute(ExifInterface.TAG_ISO_SPEED)?.toIntOrNull(),
                aperture = exif.getAttribute(ExifInterface.TAG_APERTURE_VALUE)?.toDoubleOrNull(),
                shutterSpeed = exif.getAttribute(ExifInterface.TAG_SHUTTER_SPEED_VALUE),
                focalLength = exif.getAttribute(ExifInterface.TAG_FOCAL_LENGTH),
                width = exif.getAttributeInt(ExifInterface.TAG_IMAGE_WIDTH, 0),
                height = exif.getAttributeInt(ExifInterface.TAG_IMAGE_HEIGHT, 0),
                orientation = exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, 1),
                latitude = exif.latLong?.get(0),
                longitude = exif.latLong?.get(1)
            )
        }
    }
}
```

**Pros**:
- Native API, well-tested
- Part of AndroidX, no additional dependencies
- Comprehensive metadata support

**Cons**:
- Android-only

**iOS: ImageIO Framework**
```kotlin
// iosMain
import platform.CoreGraphics.*
import platform.ImageIO.*
import platform.Foundation.*

actual class ExifExtractor {
    actual suspend fun extractMetadata(filePath: String): PhotoMetadata {
        val url = NSURL.fileURLWithPath(filePath)
        val source = CGImageSourceCreateWithURL(url, null)
            ?: return PhotoMetadata.empty()
        
        val properties = CGImageSourceCopyPropertiesAtIndex(source, 0u, null)
            as? Map<*, *> ?: return PhotoMetadata.empty()
        
        val exifDict = properties[kCGImagePropertyExifDictionary] as? Map<*, *>
        val tiffDict = properties[kCGImagePropertyTIFFDictionary] as? Map<*, *>
        val gpsDict = properties[kCGImagePropertyGPSDictionary] as? Map<*, *>
        
        return PhotoMetadata(
            dateTaken = exifDict?.get(kCGImagePropertyExifDateTimeOriginal) as? String,
            cameraModel = tiffDict?.get(kCGImagePropertyTIFFModel) as? String,
            cameraMake = tiffDict?.get(kCGImagePropertyTIFFMake) as? String,
            iso = exifDict?.get(kCGImagePropertyExifISOSpeedRatings) as? Int,
            aperture = exifDict?.get(kCGImagePropertyExifApertureValue) as? Double,
            // ... more fields
            latitude = gpsDict?.get(kCGImagePropertyGPSLatitude) as? Double,
            longitude = gpsDict?.get(kCGImagePropertyGPSLongitude) as? Double
        )
    }
}
```

**Pros**:
- Native iOS API
- Very fast
- Comprehensive metadata

**Cons**:
- Requires Objective-C interop knowledge

**Common Interface**:
```kotlin
// commonMain
expect class ExifExtractor {
    suspend fun extractMetadata(filePath: String): PhotoMetadata
}

data class PhotoMetadata(
    val dateTaken: String?,
    val cameraModel: String?,
    val cameraMake: String?,
    val iso: Int?,
    val aperture: Double?,
    val shutterSpeed: String?,
    val focalLength: String?,
    val width: Int,
    val height: Int,
    val orientation: Int,
    val latitude: Double?,
    val longitude: Double?
) {
    companion object {
        fun empty() = PhotoMetadata(
            null, null, null, null, null, null, null,
            0, 0, 1, null, null
        )
    }
}
```

**Recommendation**: ✅✅✅ **USE THIS APPROACH**

---

#### Option 2: Pure Kotlin EXIF Library
**drewnoakes/metadata-extractor** has a Kotlin port but **NOT fully KMP-compatible**.

**Pros**:
- Pure Kotlin (in theory)
- Comprehensive metadata extraction

**Cons**:
- ❌ Not officially KMP-compatible
- ❌ Depends on JVM APIs
- ❌ Large library size

**Recommendation**: ❌ **NOT VIABLE** for KMP

---

#### Option 3: Minimal Metadata (File Properties Only)
If EXIF is too complex, extract basic metadata from file system only.

```kotlin
data class BasicPhotoMetadata(
    val fileName: String,
    val filePath: String,
    val fileSize: Long,
    val dateModified: Long,
    val dateCreated: Long
)
```

**Pros**:
- No EXIF parsing needed
- Works everywhere

**Cons**:
- ❌ Loses valuable metadata (camera info, location, etc.)
- ❌ DateTaken not available (only file timestamps)

**Recommendation**: ❌ **NOT SUFFICIENT** for photo gallery requirements

---

### Metadata Caching Strategy

**Problem**: EXIF extraction is slow for large libraries (10,000+ photos).

**Solution**: Extract and cache metadata in database.

```sql
-- SQLDelight schema
CREATE TABLE PhotoMetadata (
    photoId INTEGER PRIMARY KEY,
    dateTaken TEXT,
    cameraModel TEXT,
    cameraMake TEXT,
    iso INTEGER,
    aperture REAL,
    shutterSpeed TEXT,
    focalLength TEXT,
    latitude REAL,
    longitude REAL,
    FOREIGN KEY (photoId) REFERENCES Photo(id) ON DELETE CASCADE
);

CREATE INDEX metadata_camera_idx ON PhotoMetadata(cameraModel);
CREATE INDEX metadata_date_idx ON PhotoMetadata(dateTaken);
```

**Workflow**:
1. Scan photos from file system
2. Insert photos into database
3. **Background job**: Extract EXIF for each photo
4. Cache EXIF in `PhotoMetadata` table
5. Subsequent queries use cached metadata

**Performance**:
- Initial scan: Fast (just file properties)
- Metadata extraction: Background (non-blocking)
- Subsequent loads: Very fast (from database)

---

### Final Recommendation

**Selected Approach: Platform-Specific (Expect/Actual)**

**Justification**:
1. ✅ **Native APIs**: ExifInterface (Android) and ImageIO (iOS) are battle-tested
2. ✅ **Comprehensive**: Full EXIF metadata support
3. ✅ **Performance**: Fast native implementations
4. ✅ **No dependencies**: Built into platforms
5. ✅ **Database caching**: Amortize extraction cost
6. ✅ **Background processing**: Non-blocking for UI

**Implementation Plan**:
- Create `ExifExtractor` expect class in commonMain
- Implement actual classes for Android and iOS
- Extract metadata in background coroutine
- Cache in SQLDelight database
- Query cached metadata for display

### References
- Android ExifInterface: https://developer.android.com/reference/androidx/exifinterface/media/ExifInterface
- iOS ImageIO: https://developer.apple.com/documentation/imageio

---

## 7. Image Editing Libraries

**Research Date**: November 8, 2025

### Challenge
Image editing is one of the most challenging aspects of KMP. Few libraries support comprehensive editing operations across platforms.

### Approaches Evaluated

#### Option 1: Platform-Specific with Expect/Actual - RECOMMENDED

Implement image editing using native platform APIs and present a common interface.

**Common Interface**:
```kotlin
// commonMain
expect class ImageEditor {
    suspend fun crop(
        imagePath: String,
        rect: CropRect,
        outputPath: String
    ): Result<String>
    
    suspend fun rotate(
        imagePath: String,
        degrees: Float,
        outputPath: String
    ): Result<String>
    
    suspend fun adjustBrightness(
        imagePath: String,
        value: Float, // -1.0 to 1.0
        outputPath: String
    ): Result<String>
    
    suspend fun adjustContrast(
        imagePath: String,
        value: Float, // -1.0 to 1.0
        outputPath: String
    ): Result<String>
    
    suspend fun adjustSaturation(
        imagePath: String,
        value: Float, // -1.0 to 1.0
        outputPath: String
    ): Result<String>
    
    suspend fun applyFilter(
        imagePath: String,
        filter: ImageFilter,
        outputPath: String
    ): Result<String>
}

enum class ImageFilter {
    GRAYSCALE,
    SEPIA,
    VINTAGE,
    VIBRANT,
    COOL,
    WARM
}

data class CropRect(
    val x: Int,
    val y: Int,
    val width: Int,
    val height: Int
)
```

**Android Implementation**:
Use Android's Bitmap and Canvas APIs, or higher-level libraries.

```kotlin
// androidMain
import android.graphics.*
import android.media.ThumbnailUtils

actual class ImageEditor {
    actual suspend fun crop(
        imagePath: String,
        rect: CropRect,
        outputPath: String
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val bitmap = BitmapFactory.decodeFile(imagePath)
            val cropped = Bitmap.createBitmap(
                bitmap,
                rect.x,
                rect.y,
                rect.width,
                rect.height
            )
            saveBitmap(cropped, outputPath)
            bitmap.recycle()
            cropped.recycle()
            Result.success(outputPath)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    actual suspend fun rotate(
        imagePath: String,
        degrees: Float,
        outputPath: String
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val bitmap = BitmapFactory.decodeFile(imagePath)
            val matrix = Matrix().apply { postRotate(degrees) }
            val rotated = Bitmap.createBitmap(
                bitmap,
                0, 0,
                bitmap.width,
                bitmap.height,
                matrix,
                true
            )
            saveBitmap(rotated, outputPath)
            bitmap.recycle()
            rotated.recycle()
            Result.success(outputPath)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    actual suspend fun adjustBrightness(
        imagePath: String,
        value: Float,
        outputPath: String
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val bitmap = BitmapFactory.decodeFile(imagePath)
            val result = Bitmap.createBitmap(bitmap.width, bitmap.height, bitmap.config)
            val canvas = Canvas(result)
            val paint = Paint().apply {
                colorFilter = ColorMatrixColorFilter(ColorMatrix().apply {
                    setScale(1f + value, 1f + value, 1f + value, 1f)
                })
            }
            canvas.drawBitmap(bitmap, 0f, 0f, paint)
            saveBitmap(result, outputPath)
            bitmap.recycle()
            result.recycle()
            Result.success(outputPath)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
    
    private fun saveBitmap(bitmap: Bitmap, path: String) {
        FileOutputStream(path).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 95, out)
        }
    }
}
```

**iOS Implementation**:
Use CoreImage (CIFilter) and CoreGraphics.

```kotlin
// iosMain
import platform.CoreImage.*
import platform.CoreGraphics.*
import platform.UIKit.*

actual class ImageEditor {
    actual suspend fun crop(
        imagePath: String,
        rect: CropRect,
        outputPath: String
    ): Result<String> {
        val image = UIImage.imageWithContentsOfFile(imagePath) ?: return Result.failure(...)
        val cgImage = image.CGImage ?: return Result.failure(...)
        
        val cropRect = CGRectMake(
            rect.x.toDouble(),
            rect.y.toDouble(),
            rect.width.toDouble(),
            rect.height.toDouble()
        )
        
        val cropped = CGImageCreateWithImageInRect(cgImage, cropRect)
            ?: return Result.failure(...)
        
        val result = UIImage.imageWithCGImage(cropped)
        saveImage(result, outputPath)
        return Result.success(outputPath)
    }
    
    actual suspend fun adjustBrightness(
        imagePath: String,
        value: Float,
        outputPath: String
    ): Result<String> {
        val image = CIImage.imageWithContentsOfURL(
            NSURL.fileURLWithPath(imagePath)
        ) ?: return Result.failure(...)
        
        val filter = CIFilter.filterWithName("CIColorControls")!!
        filter.setValue(image, forKey = "inputImage")
        filter.setValue(value, forKey = "inputBrightness")
        
        val output = filter.outputImage ?: return Result.failure(...)
        val context = CIContext.context()
        val cgImage = context.createCGImage(output, fromRect = output.extent)
        
        val result = UIImage.imageWithCGImage(cgImage)
        saveImage(result, outputPath)
        return Result.success(outputPath)
    }
    
    // Similar implementations for other operations...
}
```

**Pros**:
- ✅ Full control over image operations
- ✅ Native performance
- ✅ No third-party dependencies
- ✅ Access to platform-specific optimizations

**Cons**:
- ⚠️ Need to implement twice (Android + iOS)
- ⚠️ More code to maintain
- ⚠️ Platform-specific bugs to handle

**Recommendation**: ✅✅✅ **USE THIS APPROACH**

---

#### Option 2: Skia (Skiko) - Experimental

**Skiko** is a Kotlin Multiplatform wrapper for Skia (Google's 2D graphics library).
Compose Multiplatform uses Skiko internally.

```kotlin
dependencies {
    implementation("org.jetbrains.skiko:skiko:0.7.x")
}
```

**Pros**:
- True multiplatform solution
- High-performance graphics
- Same code for all platforms
- Advanced rendering capabilities

**Cons**:
- ❌ **Not designed for file-based image editing**
- ❌ More suitable for real-time rendering
- ❌ Complex API for simple operations
- ❌ Larger dependency
- ⚠️ Experimental for this use case

**Recommendation**: ⚠️ **NOT IDEAL** - Better for canvas/drawing, not file editing

---

#### Option 3: Third-Party KMP Image Library

Research shows **no mature KMP image editing libraries** as of 2025.

Candidates checked:
- **compose-imageviewer**: Viewing only, no editing
- **korim**: Part of KorGE game engine, overkill
- **kimageformats**: Format support, not editing

**Recommendation**: ❌ **NOT AVAILABLE**

---

### Non-Destructive Editing Strategy

**Requirement**: Preserve original image, allow undo/redo.

**Approach**: Edit Chain Pattern
```kotlin
data class EditOperation(
    val type: EditType,
    val parameters: Map<String, Any>
)

enum class EditType {
    CROP, ROTATE, BRIGHTNESS, CONTRAST, SATURATION, FILTER
}

data class EditSession(
    val originalImagePath: String,
    val operations: List<EditOperation> = emptyList()
) {
    fun addOperation(operation: EditOperation): EditSession {
        return copy(operations = operations + operation)
    }
    
    fun undo(): EditSession {
        return copy(operations = operations.dropLast(1))
    }
}

// Apply all operations when saving
suspend fun ImageEditor.applyEditSession(
    session: EditSession,
    outputPath: String
): Result<String> {
    var currentPath = session.originalImagePath
    var tempPath: String
    
    session.operations.forEach { operation ->
        tempPath = createTempFile()
        when (operation.type) {
            EditType.CROP -> crop(currentPath, operation.params, tempPath)
            EditType.ROTATE -> rotate(currentPath, operation.params, tempPath)
            // ...
        }
        if (currentPath != session.originalImagePath) {
            deleteFile(currentPath) // Clean up intermediate
        }
        currentPath = tempPath
    }
    
    // Move final result to output path
    moveFile(currentPath, outputPath)
    return Result.success(outputPath)
}
```

**Benefits**:
- ✅ Non-destructive (original preserved)
- ✅ Undo/redo support
- ✅ Preview before save
- ✅ Can discard all changes

---

### Filter Implementation

**Approach**: Use ColorMatrix transformations (Android) or CIFilter (iOS).

**Predefined Filters**:
```kotlin
object ImageFilters {
    val GRAYSCALE = ColorMatrix().apply {
        setSaturation(0f)
    }
    
    val SEPIA = ColorMatrix(floatArrayOf(
        0.393f, 0.769f, 0.189f, 0f, 0f,
        0.349f, 0.686f, 0.168f, 0f, 0f,
        0.272f, 0.534f, 0.131f, 0f, 0f,
        0f, 0f, 0f, 1f, 0f
    ))
    
    val VINTAGE = ColorMatrix().apply {
        setSaturation(0.7f)
        // Additional adjustments
    }
    
    // More filters...
}
```

---

### Performance Considerations

**For Large Images (>4K)**:
1. **Downsample for Preview**:
   - Show low-res preview during editing
   - Apply edits to full-res only on save

2. **Async Processing**:
   - Run edits in background coroutines
   - Show progress indicator

3. **Memory Management**:
   - Recycle bitmaps (Android)
   - Release image references (iOS)
   - Process in chunks if very large

**Edit Preview Performance**:
- Cache intermediate results
- Only re-apply changed operations
- Use lower resolution for real-time preview

---

### Final Recommendation

**Selected Approach: Platform-Specific (Expect/Actual)**

**Justification**:
1. ✅ **Native performance**: Best possible performance on each platform
2. ✅ **Full feature support**: Access to all native editing capabilities
3. ✅ **No dependencies**: Use built-in platform APIs
4. ✅ **Battle-tested**: Native APIs are well-tested and reliable
5. ✅ **Memory efficiency**: Direct control over image memory
6. ✅ **Flexibility**: Can add platform-specific optimizations
7. ✅ **Edit chaining**: Support non-destructive editing workflow

**Alternatives considered**:
- Skiko: Not designed for file-based editing
- Third-party KMP libs: None mature enough
- Manual pure-Kotlin: Too much work, performance concerns

**Implementation Plan**:
- Create common `ImageEditor` interface
- Implement Android version with Bitmap/Canvas
- Implement iOS version with CoreImage/CoreGraphics
- Use EditSession pattern for non-destructive edits
- Background processing for large images
- Preview with downsampled images

### References
- Android Bitmap: https://developer.android.com/reference/android/graphics/Bitmap
- Android ColorMatrix: https://developer.android.com/reference/android/graphics/ColorMatrix
- iOS CoreImage: https://developer.apple.com/documentation/coreimage
- iOS CoreGraphics: https://developer.apple.com/documentation/coregraphics

---

## 8. Performance Optimization for Large Image Galleries

**Research Date**: November 8, 2025

### Performance Targets (from Project Brief)
- ✅ App startup: < 2 seconds cold start
- ✅ Scrolling: Maintain 60fps in grid/list views
- ✅ Library size: Handle 10,000+ photos without degradation
- ✅ Search response: < 500ms for complex queries
- ✅ Thumbnail loading: Progressive with placeholders
- ✅ Memory: Aggressive caching with memory-aware eviction

---

### 1. App Startup Optimization

**Problem**: Loading 10,000+ photos at startup is slow.

**Solutions**:

#### A. Lazy Database Initialization
```kotlin
class PhotoRepository(private val database: Lazy<PhotoDatabase>) {
    // Database only created when first accessed
    suspend fun getPhotos() = database.value.photoQueries.selectAll()
}
```

#### B. Background Photo Indexing
```kotlin
// Don't block app launch
viewModelScope.launch(Dispatchers.IO) {
    photoIndexer.indexNewPhotos() // Runs in background
}

// Show UI immediately with cached data
val photos = database.getCachedPhotos()
```

#### C. Incremental Loading
```kotlin
// Load first 100 photos immediately
val initialPhotos = database.getPhotos(limit = 100)
_uiState.value = GalleryUiState.Loaded(initialPhotos)

// Load rest in background
backgroundScope.launch {
    val remainingPhotos = database.getPhotos(offset = 100)
    _uiState.value = _uiState.value.copy(
        photos = initialPhotos + remainingPhotos
    )
}
```

**Target**: < 2 seconds from icon tap to first UI render

---

### 2. Scrolling Performance (60fps)

**Problem**: Loading full-res images during scroll causes jank.

**Solutions**:

#### A. LazyVerticalGrid with Proper Keys
```kotlin
@Composable
fun PhotoGrid(photos: List<Photo>) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 120.dp),
        contentPadding = PaddingValues(4.dp)
    ) {
        items(
            items = photos,
            key = { it.id } // Stable key for recomposition optimization
        ) { photo ->
            PhotoThumbnail(photo)
        }
    }
}
```

#### B. Coil Image Loading with Sizing
```kotlin
@Composable
fun PhotoThumbnail(photo: Photo) {
    AsyncImage(
        model = ImageRequest.Builder(LocalPlatformContext.current)
            .data(photo.path)
            .size(120, 120) // Load thumbnail size, not full res
            .scale(Scale.FILL)
            .crossfade(true)
            .memoryCacheKey(photo.thumbnailCacheKey)
            .diskCacheKey(photo.thumbnailCacheKey)
            .build(),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .size(120.dp)
            .clip(RoundedCornerShape(8.dp))
    )
}
```

#### C. Thumbnail Pre-Generation (Background Task)
```kotlin
class ThumbnailGenerator(
    private val database: PhotoDatabase,
    private val imageLoader: ImageLoader
) {
    suspend fun generateThumbnailsInBackground() {
        database.photoQueries.selectPhotosWithoutThumbnails()
            .asFlow()
            .mapToList()
            .collect { photos ->
                photos.chunked(50).forEach { batch ->
                    batch.forEach { photo ->
                        generateThumbnail(photo)
                    }
                    delay(100) // Don't overwhelm system
                }
            }
    }
    
    private suspend fun generateThumbnail(photo: Photo) {
        val request = ImageRequest.Builder(context)
            .data(photo.path)
            .size(300, 300) // Larger than grid size for quality
            .build()
        
        imageLoader.execute(request) // Preloads into cache
    }
}
```

#### D. Viewport-Aware Loading Priority
Coil handles this automatically, but ensure:
- Visible items load first
- Items scrolling into view have higher priority
- Items scrolling out of view can cancel

**Target**: 60fps scrolling even with 10,000+ photos

---

### 3. Memory Management

**Problem**: Loading many high-res images causes OOM.

**Solutions**:

#### A. Memory Cache Configuration
```kotlin
val imageLoader = ImageLoader.Builder(context)
    .memoryCache {
        MemoryCache.Builder(context)
            .maxSizePercent(0.20) // 20% of available memory
            .weakReferencesEnabled(true) // Allow GC when needed
            .build()
    }
    .build()
```

#### B. Bitmap Sampling (Android)
```kotlin
// androidMain
fun decodeSampledBitmapFromFile(path: String, reqWidth: Int, reqHeight: Int): Bitmap {
    return BitmapFactory.Options().run {
        inJustDecodeBounds = true
        BitmapFactory.decodeFile(path, this)
        
        inSampleSize = calculateInSampleSize(this, reqWidth, reqHeight)
        
        inJustDecodeBounds = false
        BitmapFactory.decodeFile(path, this)
    }
}

fun calculateInSampleSize(options: BitmapFactory.Options, reqWidth: Int, reqHeight: Int): Int {
    val (height: Int, width: Int) = options.run { outHeight to outWidth }
    var inSampleSize = 1
    
    if (height > reqHeight || width > reqWidth) {
        val halfHeight: Int = height / 2
        val halfWidth: Int = width / 2
        
        while (halfHeight / inSampleSize >= reqHeight && halfWidth / inSampleSize >= reqWidth) {
            inSampleSize *= 2
        }
    }
    
    return inSampleSize
}
```

#### C. Memory Monitoring
```kotlin
class MemoryMonitor {
    fun getAvailableMemory(): Long {
        val runtime = Runtime.getRuntime()
        val maxMemory = runtime.maxMemory()
        val usedMemory = runtime.totalMemory() - runtime.freeMemory()
        return maxMemory - usedMemory
    }
    
    fun shouldReduceMemoryUsage(): Boolean {
        val availableMemoryPercent = (getAvailableMemory().toFloat() / 
            Runtime.getRuntime().maxMemory()) * 100
        return availableMemoryPercent < 20f // Less than 20% available
    }
}

// In ViewModel
viewModelScope.launch {
    while (isActive) {
        if (memoryMonitor.shouldReduceMemoryUsage()) {
            imageLoader.memoryCache?.clear() // Clear cache if low memory
        }
        delay(5000) // Check every 5 seconds
    }
}
```

**Target**: No OOM crashes, memory stays reasonable during extended use

---

### 4. Database Query Optimization

**Problem**: Querying 10,000+ photos is slow.

**Solutions**:

#### A. Proper Indexing
```sql
-- SQLDelight schema
CREATE INDEX photo_date_idx ON Photo(dateTaken DESC);
CREATE INDEX photo_favorite_idx ON Photo(isFavorite);
CREATE INDEX photo_name_idx ON Photo(fileName COLLATE NOCASE);
```

#### B. Pagination
```sql
-- Get photos in batches
selectPhotos:
SELECT * FROM Photo 
ORDER BY dateTaken DESC 
LIMIT :limit OFFSET :offset;

-- Count total (for pagination UI)
countPhotos:
SELECT COUNT(*) FROM Photo;
```

```kotlin
class PhotoPaginator(
    private val database: PhotoDatabase
) {
    suspend fun loadPage(page: Int, pageSize: Int = 100): List<Photo> {
        return database.photoQueries.selectPhotos(
            limit = pageSize.toLong(),
            offset = (page * pageSize).toLong()
        ).executeAsList()
    }
}
```

#### C. Database on Background Thread
```kotlin
// Always query database off main thread
suspend fun getPhotos(): List<Photo> = withContext(Dispatchers.IO) {
    database.photoQueries.selectAll().executeAsList()
}
```

#### D. Reactive Queries with Flow
```kotlin
// Update UI automatically when database changes
val photos: Flow<List<Photo>> = database.photoQueries
    .selectAll()
    .asFlow()
    .mapToList()
    .flowOn(Dispatchers.IO)

// In Composable
val photos by viewModel.photos.collectAsState(initial = emptyList())
```

**Target**: < 500ms for complex queries

---

### 5. Search Optimization

**Problem**: Full-text search across 10,000+ photos is slow.

**Solutions**:

#### A. FTS (Full-Text Search) Virtual Table
```sql
-- SQLDelight schema
CREATE VIRTUAL TABLE PhotoSearch USING fts5(
    fileName,
    tags,
    cameraModel,
    location,
    content=Photo,
    content_rowid=id
);

-- Triggers to keep FTS in sync
CREATE TRIGGER photo_fts_insert AFTER INSERT ON Photo BEGIN
    INSERT INTO PhotoSearch(rowid, fileName, tags, cameraModel, location)
    VALUES (new.id, new.fileName, new.tags, new.cameraModel, new.location);
END;

-- Search query
searchPhotos:
SELECT Photo.* FROM Photo
JOIN PhotoSearch ON Photo.id = PhotoSearch.rowid
WHERE PhotoSearch MATCH :query
ORDER BY rank;
```

#### B. Debounced Search
```kotlin
class SearchViewModel : ViewModel() {
    private val searchQuery = MutableStateFlow("")
    
    val searchResults = searchQuery
        .debounce(300) // Wait 300ms after typing stops
        .distinctUntilChanged()
        .flatMapLatest { query ->
            if (query.isBlank()) {
                flowOf(emptyList())
            } else {
                searchPhotos(query)
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
}
```

#### C. Indexed Filters
```sql
-- Fast filtering with indexes
SELECT * FROM Photo 
WHERE dateTaken BETWEEN :startDate AND :endDate
  AND isFavorite = 1
ORDER BY dateTaken DESC;
```

**Target**: < 500ms search results, instant feedback

---

### 6. Background Task Management

**Strategies**:

#### A. WorkManager (Android) / Background Tasks (iOS)
```kotlin
// androidMain
class PhotoIndexWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        photoIndexer.indexNewPhotos()
        thumbnailGenerator.generateMissingThumbnails()
        return Result.success()
    }
}

// Schedule periodic background work
WorkManager.getInstance(context).enqueuePeriodicWork(
    PeriodicWorkRequestBuilder<PhotoIndexWorker>(1, TimeUnit.HOURS)
        .setConstraints(Constraints.Builder()
            .setRequiresBatteryNotLow(true)
            .build())
        .build()
)
```

#### B. Priority Queue for Tasks
```kotlin
enum class TaskPriority {
    IMMEDIATE, // Visible to user now
    HIGH,      // About to be visible
    NORMAL,    // Background optimization
    LOW        // Optional enhancements
}

class TaskScheduler {
    private val taskQueues = TaskPriority.values().associateWith {
        PriorityQueue<Task>()
    }
    
    fun schedule(task: Task, priority: TaskPriority) {
        taskQueues[priority]?.add(task)
        processNextTask()
    }
}
```

---

### 7. UI Performance Patterns

#### A. Recomposition Optimization
```kotlin
@Composable
fun PhotoGrid(photos: List<Photo>, onPhotoClick: (Photo) -> Unit) {
    // Stable keys prevent unnecessary recomposition
    LazyVerticalGrid(columns = GridCells.Adaptive(120.dp)) {
        items(
            items = photos,
            key = { it.id }
        ) { photo ->
            // Each item recomposes independently
            PhotoThumbnail(
                photo = photo,
                onClick = { onPhotoClick(photo) }
            )
        }
    }
}

@Composable
fun PhotoThumbnail(photo: Photo, onClick: () -> Unit) {
    // Stable lambda reference
    val stableOnClick = rememberUpdatedState(onClick)
    
    AsyncImage(
        model = photo.path,
        contentDescription = null,
        modifier = Modifier.clickable { stableOnClick.value() }
    )
}
```

#### B. Remember Expensive Calculations
```kotlin
@Composable
fun PhotoGrid(photos: List<Photo>) {
    // Don't recalculate on every recomposition
    val groupedPhotos = remember(photos) {
        photos.groupBy { it.dateToken.toDateString() }
    }
    
    // ...
}
```

---

### 8. Network Efficiency (Future: Cloud Sync)

**Not needed for Phase 1**, but considerations:
- Compress images before upload
- Use delta sync (only changed photos)
- Batch operations
- Cache aggressively

---

### Performance Monitoring

**Tools & Approaches**:

#### Android
- Android Studio Profiler (CPU, Memory, Network)
- Compose Layout Inspector
- Systrace / Perfetto
- LeakCanary for memory leaks

#### iOS
- Xcode Instruments
- Time Profiler
- Allocations
- Leaks

#### Metrics to Track
```kotlin
object PerformanceMetrics {
    fun measureStartupTime() {
        val startTime = System.currentTimeMillis()
        // ... app initialization ...
        val endTime = System.currentTimeMillis()
        log("Startup time: ${endTime - startTime}ms")
    }
    
    fun measureScrollPerformance() {
        var frameCount = 0
        var droppedFrames = 0
        // Track via Choreographer (Android) or CADisplayLink (iOS)
    }
}
```

---

### Final Performance Checklist

✅ **Startup**:
- Database lazy initialization
- Background photo indexing
- Incremental loading

✅ **Scrolling**:
- LazyVerticalGrid with stable keys
- Thumbnail-sized image loading
- Viewport-aware priority
- Pre-generated thumbnails

✅ **Memory**:
- 20% memory cache limit
- WeakReferences enabled
- Bitmap subsampling
- Memory monitoring

✅ **Database**:
- Proper indexes on date, name, favorite
- Pagination (100 items per page)
- Background thread queries
- Reactive Flow queries

✅ **Search**:
- FTS5 for full-text search
- Debounced search input (300ms)
- Indexed filters

✅ **Background Tasks**:
- WorkManager / Background Tasks
- Priority queue for task scheduling
- Battery/charging constraints

✅ **UI**:
- Recomposition optimization
- Remember expensive calculations
- Stable lambdas

### References
- Android Performance: https://developer.android.com/topic/performance
- Compose Performance: https://developer.android.com/jetpack/compose/performance
- iOS Performance: https://developer.apple.com/library/archive/documentation/Performance/Conceptual/PerformanceOverview/
- SQLite Performance: https://www.sqlite.org/optoverview.html

---

## Additional Research Topics

### Navigation Libraries
**Research Date**: TBD
- Compose Navigation
- Voyager
- Decompose
- Appyx

### Testing Frameworks
**Research Date**: TBD
- KMP testing best practices
- UI testing approaches
- Mocking libraries

### Build Optimization
**Research Date**: TBD
- Gradle optimization
- Build time reduction
- Dependency management

---

## Research Template

```markdown
## [Topic Name]

**Research Date**: YYYY-MM-DD
**Researched By**: [Name/AI]

### Objective
[What question are we trying to answer?]

### Resources Reviewed
- [ ] Resource 1
- [ ] Resource 2

### Options Evaluated
1. **Option A**
   - Pros:
   - Cons:
   - Notes:

2. **Option B**
   - Pros:
   - Cons:
   - Notes:

### Recommendation
[Selected option and justification]

### References
- [Link 1]
- [Link 2]
```

---

*Research findings should be updated as investigations are completed.*
