# Gotchas & Lessons Learned

**Last Updated**: November 8, 2025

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

## Database & SQLDelight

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

### iOS Koin Initialization
- **Issue**: iOS doesn't have an Application class like Android
- **Solution**: Initialize Koin in `MainViewController` configure block before first use
- **Caveat**: Koin will be reinitialized each time MainViewController is created (acceptable for now)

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

### To Be Discovered
- Platform-specific rendering differences
- Navigation edge cases
- State management pitfalls
- Performance characteristics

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
