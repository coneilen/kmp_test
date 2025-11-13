# System Patterns & Architecture

**Last Updated**: November 12, 2025 (Automatic Photo Refresh Pattern)

## Overview
This document describes the key architectural patterns, design decisions, and system structure of the KMP Photo Gallery application.

## Architecture Pattern

### MVVM with Clean Architecture

```
┌─────────────────────────────────────────────┐
│         Presentation Layer (UI)             │
│  ┌──────────────────────────────────────┐  │
│  │  Screens (Compose) + ViewModels      │  │
│  │  - State management with StateFlow   │  │
│  │  - UI events → ViewModel actions     │  │
│  └──────────────────────────────────────┘  │
└─────────────────────────────────────────────┘
                    │
                    ▼ Use Cases
┌─────────────────────────────────────────────┐
│          Domain Layer (Business Logic)      │
│  ┌──────────────────────────────────────┐  │
│  │  Use Cases + Domain Models           │  │
│  │  - Pure business logic               │  │
│  │  - No platform dependencies          │  │
│  └──────────────────────────────────────┘  │
└─────────────────────────────────────────────┘
                    │
                    ▼ Repository Interfaces
┌─────────────────────────────────────────────┐
│          Data Layer (Data Management)       │
│  ┌──────────────────────────────────────┐  │
│  │  Repositories + Data Sources          │  │
│  │  - SQLDelight database               │  │
│  │  - File system access                │  │
│  └──────────────────────────────────────┘  │
└─────────────────────────────────────────────┘
                    │
                    ▼ Expect/Actual
┌─────────────────────────────────────────────┐
│       Platform Layer (Native APIs)          │
│  ┌─────────────┐      ┌─────────────────┐  │
│  │   Android   │      │      iOS        │  │
│  │  - MediaStore     │  - PHPhotoLibrary│  │
│  │  - ExifInterface  │  - ImageIO       │  │
│  │  - Bitmap/Canvas  │  - CoreImage     │  │
│  └─────────────┘      └─────────────────┘  │
└─────────────────────────────────────────────┘
```

### Key Architectural Principles

1. **Unidirectional Data Flow**: Events up, state down
2. **Separation of Concerns**: Each layer has a single responsibility
3. **Dependency Inversion**: Layers depend on abstractions, not implementations
4. **Platform Abstraction**: Common interfaces, platform-specific implementations
5. **Testability**: All business logic is testable without UI

## Component Relationships

### ViewModel → Use Case → Repository Pattern

```kotlin
// Example: Photo Gallery Flow
PhotoGalleryScreen
    ↓ observes
PhotoGalleryViewModel (StateFlow<UiState>)
    ↓ calls
GetPhotosUseCase
    ↓ calls
PhotoRepository (interface)
    ↓ implements
PhotoRepositoryImpl
    ↓ uses
SQLDelight Database + FileSystemAccess
```

### Reactive Architecture with Flows

```kotlin
// Repository provides Flow
interface PhotoRepository {
    fun observePhotos(): Flow<List<Photo>>
}

// Use Case wraps in Result
class GetPhotosUseCase {
    operator fun invoke(): Result<Flow<List<Photo>>> {
        return repository.observePhotos()
    }
}

// ViewModel collects and updates state
class PhotoGalleryViewModel {
    init {
        viewModelScope.launch {
            useCase().getOrNull()?.collect { photos ->
                _state.update { it.copy(photos = photos) }
            }
        }
    }
}

// UI observes state
@Composable
fun PhotoGalleryScreen(viewModel: PhotoGalleryViewModel) {
    val state by viewModel.state.collectAsState()
    PhotoGrid(photos = state.photos)
}
```

## Key Design Patterns

### 1. Streaming Pattern (Incremental Photo Loading)
Progressive data emission using Kotlin Flow for responsive UI during bulk operations.

```kotlin
// Common interface for streaming photo discovery
interface IFileSystemAccess {
    suspend fun streamPhotos(): Flow<PhotoFile>
}

// Android implementation with MediaStore cursor
class FileSystemAccess : IFileSystemAccess {
    override suspend fun streamPhotos(): Flow<PhotoFile> = flow {
        val cursor = contentResolver.query(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            projection,
            null, null, sortOrder
        )
        
        cursor?.use {
            while (it.moveToNext()) {
                val photoFile = PhotoFile(/* extract from cursor */)
                emit(photoFile) // Yield each photo as discovered
            }
        }
    }.flowOn(Dispatchers.IO)
}

// Use case with batch processing
class PhotoDiscoveryUseCase(
    private val fileSystemAccess: IFileSystemAccess,
    private val photoRepository: PhotoRepository
) {
    companion object {
        private const val BATCH_SIZE = 20
    }
    
    suspend operator fun invoke(): Result<Int> = try {
        val existingPaths = photoRepository.getAllPhotoPaths().toSet()
        var count = 0
        
        fileSystemAccess.streamPhotos()
            .filter { !existingPaths.contains(it.path) }
            .buffer(capacity = BATCH_SIZE)
            .collect { photoFile ->
                // Insert in batches, triggers observer every 20 photos
                processBatch(listOf(photoFile))
                count++
            }
        
        Result.success(count)
    } catch (e: Exception) {
        Result.failure(e)
    }
}

// ViewModel observes repository DURING indexing
class PhotoGalleryViewModel(
    private val photoRepository: PhotoRepository,
    private val photoIndexer: PhotoIndexer
) : ViewModel() {
    private var observeJob: Job? = null
    
    fun indexPhotosIfNeeded() {
        if (isIndexed) return
        
        viewModelScope.launch {
            // Start observing repository for real-time updates
            observeJob = launch {
                photoRepository.observePhotos().collect { photos ->
                    _state.update { 
                        LoadedState(photos = photos, /* ... */) 
                    }
                }
            }
            
            // Start indexing (photos will stream in)
            photoIndexer.indexPhotos()
            
            // Cancel observation when indexing completes
            observeJob?.cancel()
        }
    }
}
```

**Benefits**:
- Photos appear in ~1 second (vs ~10+ seconds)
- UI updates every 20 photos
- Non-blocking: users can browse during indexing
- Efficient: Flow.buffer() for batch processing
- Reactive: Database observer triggered frequently

### 2. Observer Pattern (Photo Library Monitoring)
Real-time detection of photo library changes using platform-specific observers.

```kotlin
// Common interface for observing photo library changes
interface PhotoLibraryObserver {
    val changes: Flow<Boolean>
    fun startObserving()
    fun stopObserving()
}

// Android implementation with ContentObserver
class AndroidPhotoLibraryObserver(
    private val context: Context
) : PhotoLibraryObserver {
    override val changes: Flow<Boolean> = callbackFlow {
        val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
            override fun onChange(selfChange: Boolean, uri: Uri?) {
                trySend(true) // Emit change notification
            }
        }
        
        // Register observer on MediaStore
        context.contentResolver.registerContentObserver(
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            true,
            observer
        )
        
        awaitClose { 
            context.contentResolver.unregisterContentObserver(observer)
        }
    }
}

// ViewModel integration with debouncing
class PhotoGalleryViewModel(
    private val photoLibraryObserver: PhotoLibraryObserver
) : ViewModel() {
    private var debounceJob: Job? = null
    
    init {
        observePhotoLibraryChanges()
    }
    
    private fun observePhotoLibraryChanges() {
        viewModelScope.launch {
            photoLibraryObserver.changes.collect { hasChanges ->
                if (hasChanges && isIndexed) {
                    // Cancel previous debounce
                    debounceJob?.cancel()
                    
                    // Start new 2-second debounce
                    debounceJob = viewModelScope.launch {
                        delay(2000L)
                        reindexAndRefresh()
                    }
                }
            }
        }
    }
    
    override fun onCleared() {
        super.onCleared()
        photoLibraryObserver.stopObserving()
    }
}
```

**Benefits**:
- Automatic photo detection without manual refresh
- Platform-agnostic interface
- Efficient debouncing prevents excessive operations
- Proper lifecycle management

### 2. Repository Pattern
Abstracts data sources behind interfaces.

```kotlin
// Domain layer defines interface
interface PhotoRepository {
    suspend fun getPhotos(limit: Int, offset: Int, sortBy: SortBy): List<Photo>
    fun observePhotos(): Flow<List<Photo>>
}

// Data layer implements
class PhotoRepositoryImpl(
    private val database: PhotoDatabase,
    private val fileSystem: IFileSystemAccess
) : PhotoRepository {
    // Implementation details
}
```

### 2. Use Case Pattern
Encapsulates single business operation.

```kotlin
class CreateAlbumUseCase(
    private val repository: AlbumRepository
) {
    operator fun invoke(name: String): Result<Album> {
        // Validation
        if (name.isBlank()) {
            return Result.failure(Exception("Album name cannot be empty"))
        }
        if (name.length > 100) {
            return Result.failure(Exception("Album name too long"))
        }
        
        // Business logic
        val trimmedName = name.trim()
        return repository.createAlbum(trimmedName)
    }
}
```

### 3. State Pattern (for UI)
Immutable state classes represent UI state.

```kotlin
sealed class PhotoGalleryUiState {
    object Loading : PhotoGalleryUiState()
    
    data class Loaded(
        val photos: List<Photo>,
        val columns: GridColumns,
        val viewMode: ViewMode,
        val currentSort: SortBy,
        val isRefreshing: Boolean,
        val showSortMenu: Boolean,
        val hasMore: Boolean,
        val isLoadingMore: Boolean
    ) : PhotoGalleryUiState()
    
    data class Error(val message: String) : PhotoGalleryUiState()
}
```

### 4. Expect/Actual Pattern (for Platform Abstraction)
Common interfaces with platform-specific implementations.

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

### 5. Mapper Pattern
Converts between data layer and domain layer models.

```kotlin
// Database entity (SQLDelight generated)
data class PhotoEntity(
    val id: Long,
    val path: String,
    val fileName: String,
    // ... database fields
)

// Domain model
data class Photo(
    val id: Long,
    val path: String,
    val fileName: String,
    // ... domain fields
)

// Mapper
fun PhotoEntity.toDomain(): Photo {
    return Photo(
        id = id,
        path = path,
        fileName = fileName,
        // ... field mapping
    )
}
```

## Navigation Architecture

### Voyager Tab + Stack Navigation

```kotlin
// Main navigation with tabs
TabNavigator(HomeTab) { tabNavigator ->
    Scaffold(
        bottomBar = {
            TabRow {
                TabNavigatorContent(tabNavigator)
            }
        }
    ) {
        CurrentTab()
    }
}

// Each tab has its own stack
object HomeTab : VoyagerTab {
    @Composable
    override fun Content() {
        Navigator(HomeTabScreen) { navigator ->
            SlideTransition(navigator)
        }
    }
}

// Screens push/pop within tab
navigator.push(PhotoDetailScreen(photoId))
navigator.pop()
```

## Data Flow Patterns

### 1. Lazy Loading with Pagination

```kotlin
// ViewModel manages pagination state
data class LoadedState(
    val photos: List<Photo>,
    val hasMore: Boolean,
    val isLoadingMore: Boolean
)

fun loadMore() {
    if (state.value.isLoadingMore || !state.value.hasMore) return
    
    viewModelScope.launch {
        _state.update { it.copy(isLoadingMore = true) }
        
        val result = useCase(
            limit = PAGE_SIZE,
            offset = currentPhotos.size
        )
        
        result.onSuccess { newPhotos ->
            _state.update {
                it.copy(
                    photos = currentPhotos + newPhotos,
                    hasMore = newPhotos.size == PAGE_SIZE,
                    isLoadingMore = false
                )
            }
        }
    }
}
```

### 2. Pull-to-Refresh Pattern

```kotlin
fun refresh() {
    viewModelScope.launch {
        _state.update { it.copy(isRefreshing = true) }
        
        val result = useCase(limit = PAGE_SIZE, offset = 0)
        
        result.onSuccess { photos ->
            _state.update {
                LoadedState(
                    photos = photos,
                    hasMore = photos.size == PAGE_SIZE,
                    isRefreshing = false
                )
            }
        }
    }
}
```

### 3. Reactive Updates with Flow

```kotlin
// Repository emits updates
class AlbumRepositoryImpl {
    private val _albumsFlow = MutableStateFlow<List<Album>>(emptyList())
    
    fun observeAlbums(): Flow<List<Album>> = _albumsFlow
    
    suspend fun createAlbum(name: String): Result<Album> {
        // Create in database
        val album = database.createAlbum(name)
        // Emit update
        updateAlbumsFlow()
        return Result.success(album)
    }
    
    private fun updateAlbumsFlow() {
        _albumsFlow.value = database.getAllAlbums()
    }
}
```

## Error Handling Pattern

### Result-Based Error Handling

```kotlin
// Use cases return Result<T>
class CreateAlbumUseCase {
    operator fun invoke(name: String): Result<Album> {
        return try {
            // Validation
            if (name.isBlank()) {
                return Result.failure(ValidationException("Name required"))
            }
            
            // Business logic
            repository.createAlbum(name)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

// ViewModels handle success/failure
viewModelScope.launch {
    createAlbumUseCase(name)
        .onSuccess { album ->
            _state.update { it.copy(albums = albums + album) }
        }
        .onFailure { error ->
            _state.update { it.copy(error = error.message) }
        }
}
```

## Dependency Injection Structure

### Koin Module Organization

```kotlin
// Data Module
val dataModule = module {
    single<PhotoDatabase> { createDatabase(get()) }
    single<PhotoRepository> { PhotoRepositoryImpl(get(), get()) }
    single<AlbumRepository> { AlbumRepositoryImpl(get()) }
}

// Domain Module
val domainModule = module {
    factory { GetPhotosUseCase(get()) }
    factory { CreateAlbumUseCase(get()) }
    // ... more use cases
}

// Presentation Module
val presentationModule = module {
    viewModel { PhotoGalleryViewModel(get(), get()) }
    viewModel { (albumId: Long) -> 
        AlbumDetailViewModel(get(), get(), albumId) 
    }
}

// Platform Module (expect/actual)
val platformModule = module {
    single<IFileSystemAccess> { FileSystemAccess() }
    single<ImageLoader> { createImageLoader(get()) }
}
```

## Testing Patterns

### Unit Test Structure

```kotlin
class GetPhotosUseCaseTest {
    private lateinit var mockRepository: MockPhotoRepository
    private lateinit var useCase: GetPhotosUseCase
    
    @BeforeTest
    fun setup() {
        mockRepository = MockPhotoRepository()
        useCase = GetPhotosUseCase(mockRepository)
    }
    
    @Test
    fun `invoke returns photos sorted by date`() = runTest {
        // Given
        val photos = listOf(photo1, photo2, photo3)
        mockRepository.photos = photos
        
        // When
        val result = useCase(SortBy.DATE_DESC)
        
        // Then
        assertTrue(result.isSuccess)
        assertEquals(photos, result.getOrNull())
    }
}
```

## Performance Patterns

### 1. Image Loading Strategy
- Grid: 120x120 thumbnails
- List: 240x240 thumbnails
- Detail: Full resolution with subsampling

### 2. Database Indexing
```sql
CREATE INDEX photo_date_idx ON Photo(dateTaken);
CREATE INDEX photo_path_idx ON Photo(path);
CREATE INDEX album_date_idx ON Album(dateCreated);
```

### 3. Memory Management
- Coil automatic cache management (20% memory, 200MB disk)
- LRU eviction strategy
- Weak references for large images

### 4. Lazy Loading Pattern (Geolocation)
**Problem**: Expensive operations during startup (reverse geocoding)
**Solution**: Defer to on-demand when needed

```kotlin
// ExifExtractor - Skip expensive operations during bulk scan
fun extractMetadata(
    path: String, 
    includeLocationName: Boolean = false  // Default: false for performance
): PhotoMetadata {
    val gpsData = extractGPS(path)
    val locationName = if (includeLocationName && gpsData != null) {
        extractLocationName(gpsData.latitude, gpsData.longitude)
    } else null
    // ...
}

// PhotoMetadataViewModel - Fetch on-demand when viewing details
if (metadata.latitude != null && metadata.locationName == null) {
    val locationName = exifExtractor.extractLocationName(
        metadata.latitude, 
        metadata.longitude
    )
    // Cache in database for future views
    photoRepository.updateMetadata(photoId, locationName)
}
```

**Benefits**:
- 10-100x faster startup (no network calls)
- Progressive enhancement (data appears when needed)
- Battery friendly (fewer API calls)
- Respects API rate limits naturally

---

*This document defines the "how" of the system architecture. See productContext.md for "what" and "why".*
