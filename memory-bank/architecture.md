# Architecture Documentation

**Last Updated**: November 8, 2025

## Overview
This document describes the architecture and design patterns used in the KMP Photo Gallery application.

---

## Project Structure (As Built)

### Actual Module Layout
```
kmp_test/
├── memory-bank/                    # Project documentation
├── gradle/
│   ├── libs.versions.toml         # Version catalog
│   └── wrapper/
│       ├── gradle-wrapper.jar
│       └── gradle-wrapper.properties
├── composeApp/                     # Main KMP module
│   ├── src/
│   │   ├── commonMain/
│   │   │   └── kotlin/
│   │   │       └── com/photogallery/
│   │   │           ├── App.kt                    # Main Compose entry
│   │   │           ├── di/
│   │   │           │   └── KoinInit.kt          # DI initialization
│   │   │           └── ui/
│   │   │               └── theme/
│   │   │                   ├── Theme.kt          # Material 3 theme
│   │   │                   └── Typography.kt     # Text styles
│   │   ├── androidMain/
│   │   │   ├── AndroidManifest.xml
│   │   │   └── kotlin/
│   │   │       └── com/photogallery/
│   │   │           ├── MainActivity.kt
│   │   │           └── PhotoGalleryApplication.kt
│   │   ├── iosMain/
│   │   │   └── kotlin/
│   │   │       └── com/photogallery/
│   │   │           └── MainViewController.kt
│   │   └── commonTest/
│   │       └── kotlin/
│   └── build.gradle.kts
├── build.gradle.kts                # Root build file
├── settings.gradle.kts
├── gradle.properties
├── gradlew.bat
└── .gitignore
```

---

**Status**: ✅ Planning Complete - Ready for Implementation

---

## High-Level Architecture

### Selected Pattern
**MVVM (Model-View-ViewModel) with Clean Architecture**

### Architecture Diagram

```
┌─────────────────────────────────────────────────────────────────────────────┐
│                         PRESENTATION LAYER (UI)                             │
│  ┌────────────────────────────────────────────────────────────────────┐    │
│  │                        Compose Multiplatform                        │    │
│  │  ┌──────────────┐  ┌──────────────┐  ┌───────────────────────┐   │    │
│  │  │   Screens    │  │  ViewModels  │  │     Components        │   │    │
│  │  │              │  │              │  │                       │   │    │
│  │  │ - Gallery    │  │ - Gallery VM │  │ - PhotoGrid           │   │    │
│  │  │ - Album List │  │ - Album VM   │  │ - PhotoThumbnail      │   │    │
│  │  │ - Detail     │  │ - Detail VM  │  │ - AlbumCard           │   │    │
│  │  │ - Search     │  │ - Search VM  │  │ - FilterChip          │   │    │
│  │  │ - Editor     │  │ - Editor VM  │  │ - ...                 │   │    │
│  │  └──────────────┘  └──────────────┘  └───────────────────────┘   │    │
│  │                                                                     │    │
│  │  ┌──────────────┐  ┌──────────────┐                               │    │
│  │  │  Navigation  │  │    Theme     │                               │    │
│  │  │   (Voyager)  │  │  (Material3/ │                               │    │
│  │  │              │  │   iOS HIG)   │                               │    │
│  │  └──────────────┘  └──────────────┘                               │    │
│  └────────────────────────────────────────────────────────────────────┘    │
└─────────────────────────────────────────────────────────────────────────────┘
                                    │
                                    │ UI Events / State Flow
                                    ▼
┌─────────────────────────────────────────────────────────────────────────────┐
│                         DOMAIN LAYER (Business Logic)                       │
│  ┌────────────────────────────────────────────────────────────────────┐    │
│  │                      Domain Models (Entities)                       │    │
│  │  Photo │ Album │ Tag │ PhotoMetadata │ EditOperation │ ...         │    │
│  └────────────────────────────────────────────────────────────────────┘    │
│                                                                              │
│  ┌────────────────────────────────────────────────────────────────────┐    │
│  │                       Repository Interfaces                         │    │
│  │  PhotoRepository │ AlbumRepository │ TagRepository                  │    │
│  └────────────────────────────────────────────────────────────────────┘    │
│                                                                              │
│  ┌────────────────────────────────────────────────────────────────────┐    │
│  │                          Use Cases                                  │    │
│  │  - GetPhotosUseCase            - SearchPhotosUseCase               │    │
│  │  - GetAlbumsUseCase            - EditPhotoUseCase                  │    │
│  │  - AddPhotoToAlbumUseCase      - ExtractMetadataUseCase            │    │
│  │  - CreateAlbumUseCase          - SharePhotoUseCase                 │    │
│  └────────────────────────────────────────────────────────────────────┘    │
└─────────────────────────────────────────────────────────────────────────────┘
                                    │
                                    │ Repository Interface
                                    ▼
┌─────────────────────────────────────────────────────────────────────────────┐
│                           DATA LAYER (Data Management)                      │
│  ┌────────────────────────────────────────────────────────────────────┐    │
│  │                   Repository Implementations                        │    │
│  │  PhotoRepositoryImpl │ AlbumRepositoryImpl │ TagRepositoryImpl     │    │
│  └────────────────────────────────────────────────────────────────────┘    │
│                                                                              │
│  ┌────────────────────────────────────────────────────────────────────┐    │
│  │                         Data Sources                                │    │
│  │  ┌──────────────────────────┐  ┌───────────────────────────────┐  │    │
│  │  │   Local Data Source      │  │   File System Data Source    │  │    │
│  │  │  (SQLDelight Database)   │  │  (Photos from device)        │  │    │
│  │  │                          │  │                              │  │    │
│  │  │ - Photo table            │  │ - List photos                │  │    │
│  │  │ - Album table            │  │ - Read photo bytes           │  │    │
│  │  │ - PhotoAlbumJunction     │  │ - Save edited photos         │  │    │
│  │  │ - Tag table              │  │                              │  │    │
│  │  │ - PhotoTagJunction       │  │                              │  │    │
│  │  │ - PhotoMetadata table    │  │                              │  │    │
│  │  └──────────────────────────┘  └───────────────────────────────┘  │    │
│  └────────────────────────────────────────────────────────────────────┘    │
│                                                                              │
│  ┌────────────────────────────────────────────────────────────────────┐    │
│  │                Entity <-> Model Mappers                             │    │
│  │  PhotoMapper │ AlbumMapper │ TagMapper │ MetadataMapper            │    │
│  └────────────────────────────────────────────────────────────────────┘    │
└─────────────────────────────────────────────────────────────────────────────┘
                                    │
                                    │ expect/actual interfaces
                                    ▼
┌─────────────────────────────────────────────────────────────────────────────┐
│                    PLATFORM-SPECIFIC LAYER (Native APIs)                    │
│  ┌────────────────────────────────────────────────────────────────────┐    │
│  │                      Common Interfaces (expect)                     │    │
│  │  FileSystemAccess │ ExifExtractor │ ImageEditor │ PermissionHandler│    │
│  │  ShareHandler │ PlatformContext │ ImageLoader (Coil)                │    │
│  └────────────────────────────────────────────────────────────────────┘    │
│                                                                              │
│  ┌──────────────────────────────┐    ┌──────────────────────────────┐     │
│  │  Android Implementations     │    │  iOS Implementations         │     │
│  │  (actual)                    │    │  (actual)                    │     │
│  │                              │    │                              │     │
│  │ - MediaStore (photos)        │    │ - PHPhotoLibrary (photos)    │     │
│  │ - ExifInterface (metadata)   │    │ - ImageIO (metadata)         │     │
│  │ - Bitmap/Canvas (editing)    │    │ - CoreImage (editing)        │     │
│  │ - Intent.ACTION_SEND (share) │    │ - UIActivityViewController   │     │
│  │ - PermissionManager          │    │ - Info.plist permissions     │     │
│  │ - Coil Android               │    │ - Coil iOS                   │     │
│  └──────────────────────────────┘    └──────────────────────────────┘     │
└─────────────────────────────────────────────────────────────────────────────┘
                                    │
                                    │
                                    ▼
┌─────────────────────────────────────────────────────────────────────────────┐
│                      DEPENDENCY INJECTION (Koin)                            │
│  ┌────────────────────────────────────────────────────────────────────┐    │
│  │  DataModule │ DomainModule │ PresentationModule │ PlatformModule   │    │
│  │                                                                     │    │
│  │  Manages lifecycle and dependencies for all layers                 │    │
│  └────────────────────────────────────────────────────────────────────┘    │
└─────────────────────────────────────────────────────────────────────────────┘
```

### Data Flow Diagram

```
┌──────────────────────────────────────────────────────────────────────────┐
│                            USER INTERACTION                              │
└──────────────────────────────────────────────────────────────────────────┘
                                  │
                                  │ Tap / Swipe / Input
                                  ▼
┌──────────────────────────────────────────────────────────────────────────┐
│                               UI EVENT                                   │
│  (e.g., onPhotoClick, onSearchQuery, onFilterApplied)                   │
└──────────────────────────────────────────────────────────────────────────┘
                                  │
                                  ▼
┌──────────────────────────────────────────────────────────────────────────┐
│                              VIEWMODEL                                   │
│  - Receives event                                                        │
│  - Calls appropriate use case(s)                                         │
│  - Updates UI State (MutableStateFlow)                                   │
└──────────────────────────────────────────────────────────────────────────┘
                                  │
                                  │ Invoke use case
                                  ▼
┌──────────────────────────────────────────────────────────────────────────┐
│                              USE CASE                                    │
│  - Executes business logic                                               │
│  - Calls repository method(s)                                            │
│  - Returns Result<Data>                                                  │
└──────────────────────────────────────────────────────────────────────────┘
                                  │
                                  │ Call repository
                                  ▼
┌──────────────────────────────────────────────────────────────────────────┐
│                             REPOSITORY                                   │
│  - Coordinates data sources                                              │
│  - Queries database OR accesses file system                              │
│  - Maps entities to domain models                                        │
│  - Returns domain models                                                 │
└──────────────────────────────────────────────────────────────────────────┘
                    │                              │
       ┌────────────┴────────────┐                │
       │                         │                │
       ▼                         ▼                ▼
┌─────────────┐     ┌────────────────────┐    ┌──────────────────┐
│  SQLDelight │     │ FileSystemAccess   │    │  Platform APIs   │
│  Database   │     │ (expect/actual)    │    │ (EXIF, Editing)  │
│             │     │                    │    │                  │
│ - Photo     │     │ - List photos      │    │ - Extract EXIF   │
│ - Album     │     │ - Read bytes       │    │ - Edit images    │
│ - Tag       │     │ - Save files       │    │ - Share photos   │
│ - Metadata  │     │                    │    │                  │
└─────────────┘     └────────────────────┘    └──────────────────┘
       │                         │                │
       └────────────┬────────────┘                │
                    │                             │
                    │ Return data                 │
                    ▼                             ▼
┌──────────────────────────────────────────────────────────────────────────┐
│                        MAPPER (Entity -> Model)                          │
│  Converts database entities to domain models                             │
└──────────────────────────────────────────────────────────────────────────┘
                                  │
                                  │ Return domain models
                                  ▼
┌──────────────────────────────────────────────────────────────────────────┐
│                              USE CASE                                    │
│  Returns Result<DomainModel> to ViewModel                                │
└──────────────────────────────────────────────────────────────────────────┘
                                  │
                                  ▼
┌──────────────────────────────────────────────────────────────────────────┐
│                              VIEWMODEL                                   │
│  Updates UI State: _uiState.value = UiState.Loaded(data)                │
└──────────────────────────────────────────────────────────────────────────┘
                                  │
                                  │ StateFlow emission
                                  ▼
┌──────────────────────────────────────────────────────────────────────────┐
│                          UI (Compose)                                    │
│  - Observes StateFlow via collectAsState()                               │
│  - UI recomposes with new data                                           │
│  - User sees updated screen                                              │
└──────────────────────────────────────────────────────────────────────────┘
```

---

## Module Structure

```
kmp-photo-gallery/
├── composeApp/                 # Main shared module
│   ├── src/
│   │   ├── commonMain/         # Shared Kotlin code
│   │   │   ├── kotlin/
│   │   │   │   ├── ui/         # Compose screens & components
│   │   │   │   ├── viewmodel/  # Shared ViewModels
│   │   │   │   ├── domain/     # Use cases & domain models
│   │   │   │   ├── data/       # Repositories & data sources
│   │   │   │   ├── di/         # Dependency injection
│   │   │   │   └── utils/      # Utilities
│   │   │   └── resources/      # Shared resources
│   │   ├── androidMain/        # Android-specific
│   │   └── iosMain/            # iOS-specific
│   ├── commonTest/
│   ├── androidUnitTest/
│   └── iosTest/
├── shared/                     # Optional separate module
└── iosApp/                     # iOS wrapper
```

**Note**: Final structure will be determined after project template selection research.

---

## Data Flow

### Standard Flow Pattern
```
User Interaction → UI Event → ViewModel → Use Case → Repository → Data Source
                       ↓
                   UI State Update
                       ↓
                    UI Recomposition
```

### Key Principles
- Unidirectional data flow
- ViewModels don't hold references to UI
- Repository pattern abstracts data sources
- Use cases encapsulate business logic

---

## Platform Abstractions

### Expect/Actual Pattern
Used for platform-specific implementations:
- File system access
- Camera/photo library permissions
- Image loading optimizations
- EXIF metadata extraction
- Native sharing functionality

### Common Interface, Platform Implementation
```kotlin
// Common
expect class FileSystemAccess {
    suspend fun getPhotos(): List<Photo>
    suspend fun getPhotoBytes(path: String): ByteArray
}

// Android implementation in androidMain
// iOS implementation in iosMain
```

---

## State Management

### ViewModel State Pattern
**Status**: 🔍 To Be Defined

Considerations:
- Immutable UI state classes
- State hoisting in Compose
- Loading/Error/Success states
- Pagination state management

---

## Navigation Architecture

**Status**: 🔍 Research Required

Options to evaluate:
- Compose Navigation Multiplatform
- Voyager
- Decompose
- Appyx

Decision criteria:
- KMP support maturity
- Type safety
- Deep linking support
- Back stack management

---

## Dependency Injection

**Status**: 🔍 Research Required (see decisions.md)

### Module Organization (Conceptual)
- App Module: Application-level dependencies
- Data Module: Repositories, data sources, database
- Domain Module: Use cases
- Platform Module: Platform-specific implementations

---

## Threading & Concurrency

### Coroutines Strategy
- Use Kotlin Coroutines for async operations
- Dispatchers.Main for UI updates
- Dispatchers.IO for file/database operations
- Dispatchers.Default for CPU-intensive work

**Note**: KMP coroutines dispatcher setup to be researched.

---

## Caching Strategy

### Multi-Level Cache
1. **Memory Cache**: Recently viewed images (LRU)
2. **Disk Cache**: Thumbnails (persistent)
3. **Database Cache**: Metadata and relationships

**Details**: To be defined after technology selection.

---

## Error Handling

**Status**: 🔍 To Be Defined

Considerations:
- Sealed class result types
- Error propagation through layers
- User-facing error messages
- Logging strategy

---

## Testing Strategy

### Test Pyramid
- **Unit Tests**: ViewModels, use cases, repositories
- **Integration Tests**: Repository + data source interactions
- **UI Tests**: Critical user flows

### TDD Workflow
1. Write failing test
2. Commit: `test: [feature] failing tests`
3. Get approval
4. Implement to pass tests
5. Commit: `feat: [feature] implementation`

---

## Performance Considerations

### Image Loading
- Progressive loading with placeholders
- Thumbnail generation in background
- Priority queue for visible images
- Aggressive memory management

### Database Queries
- Indexed columns for fast lookups
- Pagination for large result sets
- Background indexing

### UI Rendering
- LazyColumn/LazyGrid for lists
- State hoisting to minimize recomposition
- Remember calculations appropriately

---

## Security Considerations

- Respect platform permission models
- No network calls (offline-first)
- Secure file access patterns
- User data privacy (no analytics/tracking without consent)

---

## Accessibility

**Status**: Future phase
- Screen reader support
- High contrast mode
- Scalable text
- Keyboard navigation (where applicable)

---

## Notes
- This document will be expanded as architecture decisions are finalized
- Architecture reviews should happen at phase boundaries
- Document rationale for significant architectural changes
