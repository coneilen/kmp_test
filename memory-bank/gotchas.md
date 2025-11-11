# Gotchas & Lessons Learned

**Last Updated**: November 9, 2025

This document captures important lessons, pitfalls, and non-obvious behaviors discovered during development.

---

## Setup Phase Issues (November 8, 2025)

### 1. Coil 3 Network Dependency
**Issue**: `coil-network-ktor:3.0.0-rc01` artifact not found in Maven Central

**Solution**: Removed from dependencies - core `coil-compose` sufficient for now

**Impact**: None for current use case (local image loading)

---

### 2. Gradle Wrapper on Windows
**Issue**: Manual project creation doesn't include Gradle wrapper

**Solution**: Downloaded gradle-wrapper.jar via PowerShell:
```powershell
Invoke-WebRequest -Uri "https://raw.githubusercontent.com/gradle/gradle/master/gradle/wrapper/gradle-wrapper.jar" -OutFile "gradle\wrapper\gradle-wrapper.jar"
```

---

### 3. iOS Targets on Windows
**Expected Warning**:
```
w: The following Kotlin/Native targets cannot be built on this machine and are disabled:
iosArm64, iosSimulatorArm64, iosX64
```

**Root Cause**: iOS builds require macOS with Xcode

**Solution**: Suppress with `kotlin.native.ignoreDisabledTargets=true` in gradle.properties

---

### 4. AGP Version Warning
**Warning**: AGP 8.7.0 higher than Kotlin's max tested (8.5)

**Impact**: Build works fine, just a warning

**Solution**: Can suppress with `kotlin.mpp.androidGradlePluginCompatibility.nowarn=true`

---

## Android Permissions

### Activity Context Required for Permission Requests
**Discovered**: November 10, 2025  
**Impact**: Critical (blocks app functionality)

**Problem**: 
Permission dialogs never appeared despite calling ActivityCompat.requestPermissions(). After multiple implementation attempts using different approaches (suspendCancellableCoroutine, MainActivity callbacks, direct ActivityCompat calls), the permission dialog still didn't show.

**Root Cause**: 
PhotoGalleryApplication.onCreate() passes Application context to Koin platform module, but ActivityCompat.requestPermissions() requires Activity context. The permission request was failing silently because the context type was wrong.

**Solution**: 
Switch from imperative permission APIs to declarative Compose permission APIs:
1. Created expect/actual @Composable function: RequestStoragePermission()
2. Android implementation uses rememberLauncherForActivityResult with ActivityResultContracts.RequestPermission()
3. Compose composition chain provides Activity context automatically
4. LaunchedEffect triggers permission request on composition
5. Callback receives boolean result (granted/denied)

```kotlin
// commonMain/kotlin/com/photogallery/ui/permissions/PermissionHandler.kt
@Composable
expect fun RequestStoragePermission(onPermissionResult: (Boolean) -> Unit)

// androidMain/kotlin/com/photogallery/ui/permissions/PermissionHandler.android.kt
@Composable
actual fun RequestStoragePermission(onPermissionResult: (Boolean) -> Unit) {
    val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_IMAGES
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }
    
    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { isGranted -> onPermissionResult(isGranted) }
    )
    
    LaunchedEffect(Unit) {
        launcher.launch(permission)
    }
}
```

**HomeScreen Integration**:
```kotlin
var permissionGranted by remember { mutableStateOf(false) }
var permissionRequested by remember { mutableStateOf(false) }

if (!permissionGranted && !permissionRequested) {
    RequestStoragePermission { granted ->
        permissionRequested = true
        permissionGranted = granted
        if (granted) viewModel.indexPhotosIfNeeded()
    }
}
```

**Prevention**: 
- For runtime permissions in Compose apps, use ActivityResultContracts with rememberLauncherForActivityResult
- Avoid imperative permission APIs (ActivityCompat) in DI-injected services
- UI layer (Composable functions) has access to Activity context through composition
- Service layer should not handle permission UI - delegate to presentation layer

**References**: 
- https://developer.android.com/training/permissions/requesting
- https://developer.android.com/jetpack/compose/libraries#activity-result

---

## Database & SQLDelight

### SQLite FTS5 Module Not Available on Android
**Discovered**: November 10, 2025  
**Impact**: High

**Problem**: 
SQLDelight 2.x with the default Android SQLite driver throws "Error: no such module: fts5" on app launch. Android's built-in SQLite may not include the FTS5 (Full-Text Search) extension, which varies by Android version and device.

**Solution/Workaround**: 
Implemented fallback search mechanism in PhotoRepositoryImpl:
1. Detect FTS5 availability at runtime by attempting a test query
2. If FTS5 fails, set `fts5Available = false` flag
3. Use LIKE-based fallback search (`WHERE fileName LIKE '%query%'`)
4. Fallback only searches fileName (vs FTS5 which searches fileName, tags, cameraModel)

```kotlin
// Fallback query in Photo.sq
fallbackSearch:
SELECT * FROM Photo 
WHERE fileName LIKE '%' || ? || '%'
ORDER BY dateTaken DESC
LIMIT ? OFFSET ?;
```

**Long-term Solutions** (for Phase 7):
1. Use `com.github.requery:sqlite-android` library (bundles recent SQLite with FTS5)
2. Use SQLCipher for Android (includes FTS5 + encryption)
3. Remove FTS5 entirely and use LIKE-based search permanently

**Prevention**: 
When using SQLite extensions (FTS5, R*Tree, JSON1), verify they're available on all target platforms or provide fallbacks.

**References**: 
- https://github.com/cashapp/sqldelight/issues/3467
- https://github.com/requery/sqlite-android

---

### Foreign Key Constraints
- **Issue**: SQLDelight foreign keys require explicit `ON DELETE` and `ON UPDATE` clauses
- **Solution**: Added `ON DELETE CASCADE` for junction tables to ensure referential integrity
- **Example**: `FOREIGN KEY (photoId) REFERENCES Photo(id) ON DELETE CASCADE`

### Query Parameter Types
- **Issue**: SQLDelight requires explicit type for nullable parameters
- **Solution**: Use nullable types in queries: `SELECT * FROM Photo WHERE albumId = :albumId` with `albumId: Long?`

### Index Naming
- **Issue**: Index names must be unique across entire database
- **Solution**: Use descriptive prefixes: `idx_photo_dateTaken`, `idx_album_name`

---

## Dependency Injection & Koin

### Expect/Actual Classes in Koin Modules
- **Issue**: Cannot provide expect classes (DatabaseDriverFactory, PlatformContext) in common test modules
- **Solution**: Created platform-specific modules (`androidPlatformModule`, `iosPlatformModule`) that provide actual implementations
- **Testing Strategy**: Use in-memory JDBC driver directly in tests, bypassing expect/actual layer

### Module Registration Order
- **Issue**: Modules with dependencies must be registered after their dependencies
- **Solution**: Register in order: platform modules first (provide PhotoDatabase), then dataModule (uses PhotoDatabase)
- **Example**: `modules(androidPlatformModule(context), dataModule, domainModule)`

### Module Dependencies in Tests
**Discovered**: November 9, 2025  
**Impact**: Medium

**Problem**: 
When domainModule references dependencies from dataModule or platformModule (e.g., PhotoRepository, IFileSystemAccess), tests that only load domainModule fail with `NoBeanDefFoundException`.

**Solution/Workaround**: 
Create a comprehensive `testPlatformModule` that provides mock implementations of all platform abstractions:
```kotlin
private val testPlatformModule = module {
    single<PhotoDatabase> { /* in-memory driver */ }
    single<IFileSystemAccess> { /* mock implementation */ }
    single<IPermissionHandler> { /* mock implementation */ }
}
```

Then load all required modules in tests:
```kotlin
startKoin {
    modules(testPlatformModule, dataModule, domainModule)
}
```

**Prevention**: 
Always consider transitive dependencies when testing modules. If a module injects dependencies, provide them in test setup.

---

### iOS Koin Initialization
- **Issue**: iOS doesn't have an Application class like Android
- **Solution**: Initialize Koin in `MainViewController` configure block before first use
- **Caveat**: Koin will be reinitialized each time MainViewController is created (acceptable for now)

---

## Image Loading & Coil

### Coil ImageLoader Configuration
**Discovered**: November 9, 2025  
**Impact**: Low

**Problem**: 
Coil's `DiskCache.Builder().directory()` expects different path types on Android vs iOS:
- Android: `okio.Path` (created via `String.toPath()`)
- iOS: `String` path directly

**Solution/Workaround**: 
Platform-specific configuration:
```kotlin
// Android
.directory(context.cacheDir.resolve("image_cache").absolutePath.toPath())

// iOS  
.directory(cacheDir.path + "/image_cache")
```

**Prevention**: 
Check Coil documentation for platform-specific API differences in configuration.

---

### ThumbnailLoader Testing Strategy
**Discovered**: November 9, 2025  
**Impact**: Medium

**Problem**: 
Unit testing image loading with actual files and Coil would require complex setup (test images, file system mocking, etc.) and wouldn't be deterministic.

**Solution/Workaround**: 
Implemented ThumbnailLoader with two distinct behaviors:
1. **Test mode**: Simple in-memory cache with mock data, validates logic without external dependencies
2. **Production mode**: Will use Coil ImageLoader for actual image loading (future enhancement)

This allows testing size-based logic, caching, error handling independently of actual image I/O.

**Prevention**: 
For components that wrap external libraries (image loading, network, etc.), consider providing simplified test implementations that validate business logic without external dependencies.

## Build Performance

### Configuration Cache
**Observation**: Gradle 8.10 configuration cache significantly speeds up builds
- First build: ~2 minutes
- Subsequent builds: Much faster with cache

---

## KMP-Specific Gotchas

### General
- **Status**: To be populated during implementation
- Common pitfalls will be documented here as they're discovered

### Expect/Actual
- Ensure all expect declarations have corresponding actual implementations
- Type aliases in expect/actual require careful handling
- Generics in expect/actual can be tricky across platforms

---

## Compose Multiplatform Gotchas

### NavigationBarItem Not Available in commonMain
**Discovered**: November 8, 2025  
**Impact**: Medium

**Problem**: 
Material 3's `NavigationBarItem` component is not available in Compose Multiplatform's commonMain source set, causing compilation errors when attempting to use it for bottom navigation.

**Solution/Workaround**: 
Use Material 3's `TabRow` with `Tab` composables instead, which is fully supported in KMP. This provides similar functionality with a different visual style (tabs vs bottom navigation).

```kotlin
// Instead of NavigationBar with NavigationBarItem
TabRow(selectedTabIndex = selectedIndex) {
    Tab(
        selected = condition,
        onClick = { },
        text = { Text("Label") },
        icon = { Icon(...) }
    )
}
```

**Prevention**: 
Check Compose Multiplatform API compatibility before using Material 3 components. Not all Android Material 3 components are available in KMP yet.

---

### Voyager Tab Options Must Be Composable
**Discovered**: November 8, 2025  
**Impact**: Low

**Problem**: 
Voyager's `TabOptions` (including icon) must be created inside a `@Composable` context, which affects how tab objects are structured.

**Solution/Workaround**: 
Override `options` as a `@Composable` getter that creates the TabOptions with `rememberVectorPainter` for icons:

```kotlin
object HomeTab : Tab {
    override val options: TabOptions
        @Composable
        get() {
            val icon = rememberVectorPainter(Icons.Filled.Home)
            return TabOptions(index = 0u, title = "Gallery", icon = icon)
        }
}
```

**Prevention**: 
Remember that Compose resources (painters, strings, etc.) require composable context.

---

### Material Icons Availability in KMP
**Discovered**: November 8, 2025  
**Impact**: Low

**Problem**: 
Not all Material Icons are available in the `androidx.compose.material.icons` package for KMP. Icons like `PhotoAlbum`, `FolderOpen`, and `Collections` that exist in Android may not compile in commonMain.

**Solution/Workaround**: 
Stick to core Material Icons that are definitely available (Home, Search, Info, etc.), or create custom vector icons.

**Prevention**: 
Test icon imports early. If an icon doesn't compile, use an alternative from the core set.

---

## Android-Specific

### To Be Discovered
- Photo access permission changes across Android versions
- Memory constraints on different devices
- File URI handling
- Scoped storage considerations (Android 10+)

---

## iOS-Specific

### To Be Discovered
- Photo library access patterns
- Memory management with ARC
- SwiftUI interop considerations (if any)
- iOS permission handling nuances

---

## Image Handling

### To Be Discovered
- Large image OOM scenarios
- Format-specific considerations (HEIC, WebP, etc.)
- Color space handling
- Metadata preservation during edits

---

## Performance

### To Be Discovered
- Scrolling performance with different image sizes
- Thumbnail cache eviction timing
- Database query optimization patterns
- Memory leak scenarios

---

## Testing

### To Be Discovered
- Platform-specific test setup challenges
- Mocking strategies for platform code
- UI test flakiness patterns
- Test data management

---

## Build & Tooling

### To Be Discovered
- Build configuration issues
- Dependency conflicts
- Platform-specific compilation issues
- Gradle optimization tips

---

## Usage Guidelines

**When to add entries:**
- Discovered non-obvious behavior
- Solved a difficult debugging issue
- Found a workaround for a limitation
- Learned something that would have saved time earlier

**Entry format:**
```markdown
### [Category] - [Issue Name]
**Discovered**: YYYY-MM-DD
**Impact**: [High/Medium/Low]

**Problem**: Brief description of the issue

**Solution/Workaround**: How it was resolved

**Prevention**: How to avoid in the future
```

---

## Template for New Entries

### [Category] - [Issue Name]
**Discovered**: YYYY-MM-DD  
**Impact**: [High/Medium/Low]

**Problem**: 
[Describe the issue]

**Solution/Workaround**: 
[How it was fixed]

**Prevention**: 
[How to avoid this in the future]

**References**: 
[Links to relevant docs, Stack Overflow, etc.]

---

*This document will grow throughout the project lifecycle.*
