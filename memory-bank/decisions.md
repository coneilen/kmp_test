# Architecture & Design Decisions

**Last Updated**: November 12, 2025 (AI Image Tagging Technology Decision)

---

## Recent Decisions

### AI Image Tagging Technology Choice (November 12, 2025)
**Decision**: Use on-device ML with ML Kit (Android) + Vision Framework (iOS)

**Context**:
- User requested AI-driven automatic tagging to describe image content
- Need to add descriptive tags like "landscape", "sunset", "person", "food"
- Must work on both Android and iOS (KMP app)

**Options Considered**:
1. **On-device ML** (ML Kit + Vision) - SELECTED ✅
2. Cloud Vision APIs (Google Cloud Vision)
3. TensorFlow Lite + Custom Models
4. CLIP or Multimodal Models

**Why On-Device ML**:
- ✅ Privacy-first: 100% on-device processing, no data sent to cloud
- ✅ Offline: Works without internet connection
- ✅ Free: No ongoing API costs
- ✅ Fast: <100ms inference time per image
- ✅ Proven: ML Kit and Vision are production-ready, mature frameworks
- ✅ KMP-compatible: Fits perfectly with expect/actual pattern
- ✅ Easy integration: Well-documented APIs

**Trade-offs Accepted**:
- Limited to general object categories (1000+ from ImageNet)
- Platform-specific implementations required (expect/actual)
- Cannot customize categories in MVP (vs custom TFLite models)
- ~10MB model download on first use (Android)

**Implementation**: 
- Android: `com.google.mlkit:image-labeling:17.0.8`
- iOS: Built-in Vision framework (no dependencies)
- Confidence threshold: 0.7 (70%)

**References**:
- Research: `memory-bank/AI_IMAGE_TAGGING_RESEARCH.md` (40 pages)
- Task: `memory-bank/tasks/TASK008-ai-image-tagging.md`

---

### Automatic Background Tagging Mode (November 12, 2025)
**Decision**: Implement automatic background tagging (not on-demand)

**Context**:
- User chose automatic background tagging over manual on-demand approach
- User wants auto-apply from the start (not suggestions-only)

**Why Automatic**:
- ✅ Zero user effort - tags appear automatically
- ✅ Immediate searchability - can search by AI tags right away
- ✅ Better UX - photos are organized without user action
- ✅ Proven pattern - GeolocationWorker architecture already exists

**Implementation Approach**:
- **AITaggingWorker**: Background processor (similar to GeolocationWorker)
- **Progress Banner**: Shows "Analyzing photos X of Y" in HomeScreen
- **Rate Limiting**: 1 photo per second to prevent device overheating
- **Batch Processing**: 10 photos per batch
- **Auto-trigger**: Starts after photo indexing, on new photos detected
- **Database Tracking**: `aiTagsGenerated` column prevents re-processing
- **Settings**: Toggle to enable/disable (default: ON)

**Complexity Increase**:
- Original on-demand plan: 16 subtasks, 3-4 days
- Automatic background: 19 subtasks, 4-5 days
- Worth it for superior UX

---

## Implementation Decisions (Phase 2.5)

### Zoom and Pan Implementation
**Decision Date**: November 9, 2025  
**Decision**: Use built-in Compose `Modifier.transformable` with `rememberTransformableState`

**Alternatives Considered**:
- Accompanist Pager (deprecated for HorizontalPager)
- Custom gesture detection with `Modifier.pointerInput`
- Third-party zoom libraries

**Rationale**:
- KMP-compatible (works on both Android and iOS)
- No external dependencies required
- Built into Compose Foundation
- Simple and performant
- Supports both zoom and pan naturally
- Properly handles gesture conflicts

**Implementation Details**:
- Scale range: 1x (no zoom out) to 5x (max zoom in)
- Pan bounds calculated dynamically based on current scale
- Offset resets to (0, 0) when scale returns to 1x
- Applied via `graphicsLayer` for smooth, hardware-accelerated transforms

**Code Pattern**:
```kotlin
val transformableState = rememberTransformableState { zoomChange, panChange, _ ->
    scale = (scale * zoomChange).coerceIn(1f, 5f)
    if (scale > 1f) {
        offset = Offset(
            x = (offset.x + panChange.x).coerceIn(-maxOffsetX, maxOffsetX),
            y = (offset.y + panChange.y).coerceIn(-maxOffsetY, maxOffsetY)
        )
    }
}
```

---

### Navigation Architecture for Detail View
**Decision Date**: November 9, 2025  
**Decision**: Nest regular Navigator inside TabNavigator for detail screen navigation

**Rationale**:
- TabNavigator manages tabs (Gallery, Albums, Search)
- Regular Navigator manages screen stack within each tab
- Allows pushing detail screen while maintaining tab structure
- Back button properly pops from stack
- Clean separation of concerns

**Implementation**:
```kotlin
object HomeTab : VoyagerTab {
    @Composable
    override fun Content() {
        Navigator(HomeTabScreen)  // Wraps content in Navigator
    }
}
```

**Benefits**:
- Maintains tab selection when returning from detail
- Supports deep navigation within each tab
- Standard Voyager pattern for nested navigation

---

## Implementation Decisions (Phase 2.4)

### View Mode Architecture
**Decision Date**: November 9, 2025  
**Decision**: ViewMode enum with preference persistence via PreferencesRepository

**Implementation**:
```kotlin
enum class ViewMode {
    GRID, LIST;
    companion object {
        val DEFAULT = GRID
    }
}
```

**Rationale**:
- Simple two-state enum (GRID/LIST)
- Explicit default value (GRID)
- Stored in PreferencesRepository for persistence
- Loaded on ViewModel init
- Included in PhotoGalleryUiState for UI rendering

**Alternative Considered**: Boolean flag (isListView)
**Why Rejected**: Less readable, harder to extend if more view modes added

---

### List View Layout Design
**Decision Date**: November 9, 2025  
**Decision**: Row layout with 80dp thumbnail and metadata column

**Design Choices**:
- **Thumbnail Size**: 80dp (larger than grid's default for better visibility)
- **Metadata Display**: Filename, date, file size, dimensions
- **Date Format**: "MMM d, yyyy" (e.g., "Nov 9, 2025")
- **File Size Format**: Adaptive (B/KB/MB/GB) based on actual size
- **Row Padding**: 16dp horizontal, 8dp vertical
- **Layout**: LazyColumn for efficient scrolling

**Rationale**:
- Larger thumbnails provide better preview than grid
- Metadata visible at a glance without opening detail
- Same pagination as grid (20 items per page)
- Consistent performance characteristics

---

## Implementation Decisions (Phase 2.3)

### Preference Storage Architecture
**Decision Date**: November 9, 2025  
**Decision**: Interface-based PreferencesRepository with in-memory implementation

**Rationale**:
- Interface allows easy swap to DataStore or other implementations
- In-memory implementation simple for MVP
- Sufficient for column count and sort preferences
- Can be enhanced later without changing ViewModels

**Future Migration Path**:
- DataStore dependency already added
- Can implement `DataStorePreferencesRepository` and swap in DI
- No ViewModel changes needed

---

### Column Configuration
**Decision Date**: November 9, 2025  
**Decision**: GridColumns enum with 2-5 columns, default THREE

**Implementation**:
```kotlin
enum class GridColumns(val count: Int) {
    TWO(2), THREE(3), FOUR(4), FIVE(5);
    companion object {
        fun fromCount(count: Int) = entries.find { it.count == count } ?: THREE
    }
}
```

**Rationale**:
- Type-safe column count
- Default to 3 (balanced visibility and detail)
- Easy to validate range
- Descriptive enum names

---

### Pull-to-Refresh Implementation
**Decision Date**: November 9, 2025  
**Decision**: Material3 `PullToRefreshBox` (ExperimentalMaterial3Api)

**Rationale**:
- Official Material3 component
- Standard Android pattern
- Works well on iOS too (standard gesture)
- Simple to integrate

**Implementation Notes**:
- Shows `isRefreshing` indicator during reload
- Resets to first page (20 photos)
- Maintains column and sort preferences
- Does NOT show Loading state (uses isRefreshing flag instead)

---

### Sort Menu UI
**Decision Date**: November 9, 2025  
**Decision**: Modal bottom sheet with radio button selection

**Alternatives Considered**:
- Dropdown menu (too small for 6 options)
- Top bar buttons (too cluttered)
- Separate sort screen (overkill)

**Rationale**:
- Bottom sheet is mobile-friendly
- Radio buttons clearly show current selection
- Material3 ModalBottomSheet is standard
- Easy to dismiss (tap outside or swipe down)
- Floating Action Button (FAB) with sort icon (⇅) for access

**Behavior**:
- Opens on FAB click
- Closes automatically after selection
- Closes on outside tap or back button
- Updates sort order and refreshes grid

---

## Implementation Decisions (Phase 2.1-2.2)

### Project Setup Approach
**Decision Date**: November 8, 2025  
**Decision**: Manual KMP project creation following official template

**Rationale**:
- Full control over configuration
- Uses Gradle 8.10 with version catalogs
- Type-safe project accessors enabled
- Follows latest KMP best practices

**Key Configurations**:
- Kotlin 2.0.20 with K2 compiler
- Compose Multiplatform 1.7.0
- Android: minSdk 24, targetSdk 35, Java 11
- iOS: Framework targets for X64, Arm64, SimulatorArm64

---

### Dependency Versions
**Decision Date**: November 8, 2025  
**Versions Selected**:
- SQLDelight: 2.0.2 (was 2.0.1+ in plan)
- Koin: 3.5.6
- Coil: 3.0.0-rc01
- Voyager: 1.0.0
- Coroutines: 1.8.1
- Serialization: 1.6.3

**Change from Plan**: Coil network extensions omitted (not needed yet)

---

## Implementation Decisions (Phase 2.1-2.2)

### Platform Abstraction Interfaces
**Decision Date**: November 9, 2025  
**Decision**: Use interface-based abstractions for all platform-specific code

**Rationale**:
- Improved testability (can mock implementations)
- Clearer separation of concerns
- Better dependency injection support
- More flexible for future platform additions

**Implemented Interfaces**:
- `IFileSystemAccess` - Photo discovery and file reading
- `IPermissionHandler` - Permission checking and requesting
- `IPhotoDiscoveryUseCase` - Photo discovery business logic

**Impact**: All existing tests updated to use interfaces, improving test isolation

---

### ThumbnailLoader Architecture
**Decision Date**: November 9, 2025  
**Decision**: Simple implementation with mock data for tests, Coil for production

**Rationale**:
- Tests don't require actual file system or image loading
- Coil handles actual loading/caching in production
- Clean separation between test and production concerns
- Simpler to test size-based logic independently

**Implementation Details**:
- Supports 3 size presets: GRID (120x120), LIST (240x240), DETAIL_PREVIEW (480x480)
- In-memory cache with key format: `"{path}-{width}x{height}"`
- Validates image formats: jpg, jpeg, png, heic, heif, webp
- Returns `Result<Thumbnail>` for proper error handling

---

### Coil ImageLoader Configuration
**Decision Date**: November 9, 2025  
**Decision**: Platform-specific ImageLoader configuration in DI modules

**Configuration**:
- **Memory Cache**: 20% of available memory (as per requirements)
- **Disk Cache**: 200MB in app cache directory (as per requirements)
- **Features**: Crossfade transitions, debug logging
- **Platform Integration**: Uses platform context (Android Context, iOS PlatformContext)

**Android-Specific**:
```kotlin
.directory(context.cacheDir.resolve("image_cache").absolutePath.toPath())
```

**iOS-Specific**:
```kotlin
.directory(cacheDir.path + "/image_cache")
```

**Rationale**:
- Meets performance requirements
- Platform-appropriate cache locations
- Configurable for future optimization
- Debug logging aids development

---

## Technology Stack Decisions

### ✅ Finalized Decisions

#### 1. Database Solution
**Status**: ✅ **DECIDED**  
**Selected**: **SQLDelight 2.0+**

**Alternatives Considered**:
- Room (KMP) - Too new/alpha, stability concerns
- Realm Kotlin - Overkill, unnecessary complexity
- DataStore - Not suitable for relational data

**Rationale**:
- Mature KMP support (production-ready)
- Excellent performance for read-heavy workloads (perfect for photo gallery)
- Type-safe, compile-time SQL verification
- Minimal runtime overhead
- Flow support for reactive queries
- Great IDE tooling
- Used by major apps (Cash App, etc.)
- Perfect fit for structured, relational data with indexes

**Dependencies**:
```kotlin
commonMain {
    implementation("app.cash.sqldelight:coroutines-extensions:2.0.1")
}
androidMain {
    implementation("app.cash.sqldelight:android-driver:2.0.1")
}
iosMain {
    implementation("app.cash.sqldelight:native-driver:2.0.1")
}
```

---

#### 2. Dependency Injection Framework
**Status**: ✅ **DECIDED**  
**Selected**: **Koin 3.5.0+**

**Alternatives Considered**:
- Kodein - More verbose, smaller community
- Kotlin-inject - Compile-time safety nice but overkill for this project
- Manual DI - Viable but Koin provides more value

**Rationale**:
- Designed for KMP from the ground up
- Excellent Compose integration (`koinViewModel()`, `koinInject()`)
- Simple DSL-based API, minimal boilerplate
- Built-in ViewModel support and lifecycle management
- Large community and active development
- Good testing utilities
- Sufficient performance (runtime overhead minimal)

**Implementation Details** (Updated 2025-11-09):
- ✅ `dataModule`: Provides repository implementations (PhotoRepository, AlbumRepository, TagRepository)
- ✅ `domainModule`: Use cases (PhotoDiscoveryUseCase), Services (PhotoIndexer), Image processing (ThumbnailLoader)
- ✅ `platformModule`: Common interface for platform abstractions
- ✅ `androidPlatformModule`: Android-specific dependencies (Context, DatabaseDriverFactory, PhotoDatabase, ImageLoader, platform implementations)
- ✅ `iosPlatformModule`: iOS-specific dependencies (DatabaseDriverFactory, PhotoDatabase, ImageLoader, platform implementations)
- ✅ `iosPlatformModule`: iOS-specific dependencies (DatabaseDriverFactory, PhotoDatabase)
- ✅ Initialization in Android via `PhotoGalleryApplication.onCreate()`
- ✅ Initialization in iOS via `MainViewController` configure block
- ✅ 8 tests verify module instantiation and dependency resolution
- Easy to learn and maintain

**Dependencies**:
```kotlin
commonMain {
    implementation("io.insert-koin:koin-core:3.5.0")
    implementation("io.insert-koin:koin-compose:3.5.0")
}
androidMain {
    implementation("io.insert-koin:koin-android:3.5.0")
}
```

---

#### 3. Image Loading Library
**Status**: ✅ **DECIDED**  
**Selected**: **Coil 3 (Coil Multiplatform)**

**Alternatives Considered**:
- Kamel - Good but less mature than Coil
- Compose ImageLoader - Smaller ecosystem, less documentation
- Custom solution - Reinventing the wheel

**Rationale**:
- Production-ready with proven Android track record
- Official Compose integration (`AsyncImage`)
- Comprehensive memory + disk caching (automatic)
- Excellent performance on Android and iOS
- Large, active community and JetBrains support
- Built-in transformations, placeholders, lifecycle awareness
- Actively maintained with regular updates
- Perfect for KMP photo gallery needs

**Configuration**:
```kotlin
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
    .build()
```

**Dependencies**:
```kotlin
commonMain {
    implementation("io.coil-kt.coil3:coil-compose:3.0.0")
    implementation("io.coil-kt.coil3:coil-network-ktor:3.0.0")
}
```

---

#### 4. Image Editing Strategy
**Status**: ✅ **DECIDED**  
**Selected**: **Platform-Specific (Expect/Actual)**

**Approach**: Use native APIs via expect/actual pattern
- Android: Bitmap, Canvas, ColorMatrix APIs
- iOS: CoreImage (CIFilter), CoreGraphics

**Alternatives Considered**:
- Skiko - Not designed for file-based editing, overkill
- KMP image libraries - None mature enough
- Pure Kotlin implementation - Too much work, performance concerns

**Rationale**:
- Native performance (best possible on each platform)
- Full feature support (all editing capabilities available)
- No third-party dependencies
- Battle-tested platform APIs
- Direct memory control for efficiency
- Flexibility for platform-specific optimizations
- Supports non-destructive edit workflow

**Features Supported**:
- Crop (with aspect ratios + freeform)
- Rotate (90° increments + free rotation)
- Brightness, Contrast, Saturation adjustments
- Filters (Grayscale, Sepia, Vintage, etc.)
- Non-destructive editing with undo/redo

---

#### 5. EXIF Metadata Extraction
**Status**: ✅ **DECIDED**  
**Selected**: **Platform-Specific (Expect/Actual)**

**Approach**: Use native platform APIs via expect/actual pattern
- Android: AndroidX ExifInterface
- iOS: ImageIO Framework (CGImageSourceCopyPropertiesAtIndex)

**Alternatives Considered**:
- Pure Kotlin EXIF library - Not KMP-compatible
- Minimal metadata - Insufficient for requirements

**Rationale**:
- Native APIs are comprehensive and battle-tested
- Fast performance
- No additional dependencies
- Full EXIF metadata support (date, camera, GPS, etc.)
- Database caching amortizes extraction cost
- Background processing keeps UI responsive

**Metadata Extracted**:
- Date taken, camera model/make
- ISO, aperture, shutter speed, focal length
- Image dimensions, orientation
- GPS location (if available)

**Strategy**: Extract once, cache in SQLDelight database

---

#### 6. Navigation Library
**Status**: ✅ **DECIDED**  
**Selected**: **Voyager**

**Alternatives Considered**:
- Compose Navigation - Good, but less KMP-mature
- Decompose - Overkill, too architecture-heavy
- Appyx - Too experimental

**Rationale**:
- Built specifically for KMP
- Screen-based navigation model (intuitive)
- Tab navigation support (needed for bottom nav)
- BottomSheet navigation
- Transitions and animations
- Android ViewModel integration
- Mature and widely used in KMP projects

**Dependencies**:
```kotlin
commonMain {
    implementation("cafe.adriel.voyager:voyager-navigator:1.0.0")
    implementation("cafe.adriel.voyager:voyager-tab-navigator:1.0.0")
    implementation("cafe.adriel.voyager:voyager-transitions:1.0.0")
}
```

---

### Summary of Technology Stack

| Category | Selection | Version | Rationale |
|----------|-----------|---------|-----------|
| **Database** | SQLDelight | 2.0+ | Type-safe SQL, excellent KMP support, performance |
| **DI Framework** | Koin | 3.5+ | KMP-first, Compose integration, simple API |
| **Image Loading** | Coil 3 | 3.0+ | Production-ready, official Compose support, caching |
| **Navigation** | Voyager | 1.0+ | KMP-native, intuitive, tab support |
| **Image Editing** | Platform-specific | N/A | Native performance, full features |
| **EXIF Extraction** | Platform-specific | N/A | Comprehensive, fast, no dependencies |
| **UI Framework** | Compose Multiplatform | 1.7+ | Official KMP UI, maximum code sharing |
| **Language** | Kotlin | 2.0+ | K2 compiler, better performance |

---

## Architecture Decisions

### Selected Patterns
- **Architecture**: MVVM with Clean Architecture
- **Layering**: Presentation → Domain → Data
- **Platform Strategy**: Maximum code sharing with platform-specific implementations via expect/actual

### Pending Decisions
- Navigation library selection (Compose Navigation, Voyager, Decompose, etc.)
- State management approach
- Error handling strategy
- Testing framework choices

---

## Design Decisions

### UI Framework
**Decision**: Compose Multiplatform  
**Rationale**: Enables maximum code sharing while maintaining platform-native feel

### Platform Adaptation Strategy
**Decision**: Platform-adaptive UI (Material 3 on Android, iOS HIG on iOS)  
**Rationale**: Respect platform conventions for better UX

---

## Performance Decisions

### Pending Decisions
- Thumbnail cache strategy (size limits, eviction policy)
- Image loading priority queue implementation
- Background task scheduling approach
- Memory management strategy for large images

---

## Notes
- All decisions marked as "Research Required" must be completed before coding begins
- Each decision should document alternatives considered and rationale
- Update this file as decisions are made during implementation
