# Implementation Plan: KMP Photo Gallery App

**Date Created**: November 8, 2025  
**Status**: Draft - Awaiting Approval  
**Project**: Kotlin Multiplatform Photo Gallery for Android & iOS

---

## Table of Contents
1. [Technology Stack](#technology-stack)
2. [Project Structure](#project-structure)
3. [Architecture Overview](#architecture-overview)
4. [Implementation Phases](#implementation-phases)
5. [Testing Strategy](#testing-strategy)
6. [Risk Assessment](#risk-assessment)
7. [Estimates](#estimates)

---

## Technology Stack

### Core Technologies
- **Kotlin**: 2.0.20+ (K2 compiler)
- **Compose Multiplatform**: 1.7.0+
- **Gradle**: 8.5+ with Version Catalogs

### Selected Libraries
| Category | Library | Version | Purpose |
|----------|---------|---------|---------|
| Database | SQLDelight | 2.0.1+ | Local storage, type-safe SQL |
| DI | Koin | 3.5.0+ | Dependency injection |
| Image Loading | Coil 3 | 3.0.0+ | Async image loading & caching |
| Navigation | Voyager | 1.0.0+ | Screen navigation |
| Coroutines | kotlinx.coroutines | 1.8.0+ | Async operations |
| Serialization | kotlinx.serialization | 1.6.0+ | Data serialization |

### Platform-Specific
- **EXIF Extraction**: Native APIs (ExifInterface on Android, ImageIO on iOS)
- **Image Editing**: Native APIs (Bitmap/Canvas on Android, CoreImage on iOS)
- **File Access**: Platform-specific implementations
- **Permissions**: Platform-specific implementations

---

## Project Structure

### Module Organization
```
kmp-photo-gallery/
├── composeApp/                         # Main shared module
│   ├── src/
│   │   ├── commonMain/
│   │   │   ├── kotlin/
│   │   │   │   └── com/photogallery/
│   │   │   │       ├── App.kt          # Main app entry point
│   │   │   │       ├── ui/             # Presentation layer
│   │   │   │       │   ├── screens/    # Screen composables
│   │   │   │       │   │   ├── gallery/
│   │   │   │       │   │   │   ├── PhotoGalleryScreen.kt
│   │   │   │       │   │   │   └── PhotoGalleryViewModel.kt
│   │   │   │       │   │   ├── album/
│   │   │   │       │   │   │   ├── AlbumListScreen.kt
│   │   │   │       │   │   │   ├── AlbumDetailScreen.kt
│   │   │   │       │   │   │   └── AlbumViewModel.kt
│   │   │   │       │   │   ├── detail/
│   │   │   │       │   │   │   ├── PhotoDetailScreen.kt
│   │   │   │       │   │   │   └── PhotoDetailViewModel.kt
│   │   │   │       │   │   ├── search/
│   │   │   │       │   │   │   ├── SearchScreen.kt
│   │   │   │       │   │   │   └── SearchViewModel.kt
│   │   │   │       │   │   └── editor/
│   │   │   │       │   │       ├── PhotoEditorScreen.kt
│   │   │   │       │   │       └── PhotoEditorViewModel.kt
│   │   │   │       │   ├── components/  # Reusable UI components
│   │   │   │       │   │   ├── PhotoThumbnail.kt
│   │   │   │       │   │   ├── PhotoGrid.kt
│   │   │   │       │   │   ├── AlbumCard.kt
│   │   │   │       │   │   └── FilterChip.kt
│   │   │   │       │   ├── theme/       # Theme and styling
│   │   │   │       │   │   ├── Theme.kt
│   │   │   │       │   │   ├── Color.kt
│   │   │   │       │   │   └── Typography.kt
│   │   │   │       │   └── navigation/  # Navigation setup
│   │   │   │       │       └── Navigation.kt
│   │   │   │       ├── domain/          # Business logic layer
│   │   │   │       │   ├── model/       # Domain models
│   │   │   │       │   │   ├── Photo.kt
│   │   │   │       │   │   ├── Album.kt
│   │   │   │       │   │   ├── Tag.kt
│   │   │   │       │   │   ├── PhotoMetadata.kt
│   │   │   │       │   │   └── EditOperation.kt
│   │   │   │       │   ├── repository/  # Repository interfaces
│   │   │   │       │   │   ├── PhotoRepository.kt
│   │   │   │       │   │   ├── AlbumRepository.kt
│   │   │   │       │   │   └── TagRepository.kt
│   │   │   │       │   └── usecase/     # Use cases
│   │   │   │       │       ├── GetPhotosUseCase.kt
│   │   │   │       │       ├── GetAlbumsUseCase.kt
│   │   │   │       │       ├── AddPhotoToAlbumUseCase.kt
│   │   │   │       │       ├── SearchPhotosUseCase.kt
│   │   │   │       │       ├── EditPhotoUseCase.kt
│   │   │   │       │       └── ExtractMetadataUseCase.kt
│   │   │   │       ├── data/            # Data layer
│   │   │   │       │   ├── repository/  # Repository implementations
│   │   │   │       │   │   ├── PhotoRepositoryImpl.kt
│   │   │   │       │   │   ├── AlbumRepositoryImpl.kt
│   │   │   │       │   │   └── TagRepositoryImpl.kt
│   │   │   │       │   ├── source/      # Data sources
│   │   │   │       │   │   ├── local/
│   │   │   │       │   │   │   └── PhotoDatabase.kt
│   │   │   │       │   │   └── file/
│   │   │   │       │   │       └── FileSystemAccess.kt
│   │   │   │       │   └── mapper/      # Entity <-> Model mappers
│   │   │   │       │       ├── PhotoMapper.kt
│   │   │   │       │       └── AlbumMapper.kt
│   │   │   │       ├── di/              # Dependency injection
│   │   │   │       │   ├── DataModule.kt
│   │   │   │       │   ├── DomainModule.kt
│   │   │   │       │   ├── PresentationModule.kt
│   │   │   │       │   └── PlatformModule.kt
│   │   │   │       └── util/            # Utilities
│   │   │   │           ├── Result.kt
│   │   │   │           ├── DateUtils.kt
│   │   │   │           └── FileUtils.kt
│   │   │   ├── composeResources/        # Shared resources
│   │   │   │   ├── drawable/
│   │   │   │   ├── font/
│   │   │   │   └── values/
│   │   │   │       └── strings.xml
│   │   │   └── sqldelight/              # Database schemas
│   │   │       └── com/photogallery/data/
│   │   │           ├── PhotoDatabase.sq
│   │   │           ├── Photo.sq
│   │   │           ├── Album.sq
│   │   │           └── Tag.sq
│   │   ├── androidMain/
│   │   │   └── kotlin/
│   │   │       └── com/photogallery/
│   │   │           ├── MainActivity.kt
│   │   │           └── platform/
│   │   │               ├── FileSystemAccess.android.kt
│   │   │               ├── ExifExtractor.android.kt
│   │   │               ├── ImageEditor.android.kt
│   │   │               ├── PermissionHandler.android.kt
│   │   │               └── PlatformContext.android.kt
│   │   ├── iosMain/
│   │   │   └── kotlin/
│   │   │       └── com/photogallery/
│   │   │           └── platform/
│   │   │               ├── FileSystemAccess.ios.kt
│   │   │               ├── ExifExtractor.ios.kt
│   │   │               ├── ImageEditor.ios.kt
│   │   │               ├── PermissionHandler.ios.kt
│   │   │               └── PlatformContext.ios.kt
│   │   ├── commonTest/
│   │   │   └── kotlin/
│   │   │       └── com/photogallery/
│   │   │           ├── domain/
│   │   │           │   └── usecase/
│   │   │           ├── data/
│   │   │           │   └── repository/
│   │   │           └── util/
│   │   ├── androidUnitTest/
│   │   │   └── kotlin/
│   │   └── iosTest/
│   │       └── kotlin/
│   └── build.gradle.kts
├── iosApp/                              # iOS application wrapper
│   ├── iosApp/
│   │   ├── ContentView.swift
│   │   ├── Info.plist
│   │   └── Assets.xcassets/
│   └── iosApp.xcodeproj/
├── gradle/
│   └── libs.versions.toml               # Version catalog
├── build.gradle.kts
├── settings.gradle.kts
└── gradle.properties
```

---

## Architecture Overview

### Clean Architecture Layers

```
┌─────────────────────────────────────────────────────────┐
│                   Presentation Layer                     │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐  │
│  │   Screens    │  │  ViewModels  │  │  Components  │  │
│  │  (Compose)   │  │  (UI State)  │  │    (UI)      │  │
│  └──────────────┘  └──────────────┘  └──────────────┘  │
└─────────────────────────────────────────────────────────┘
                         │
                         ▼
┌─────────────────────────────────────────────────────────┐
│                    Domain Layer                          │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐  │
│  │   Models     │  │  Use Cases   │  │ Repositories │  │
│  │  (Entities)  │  │  (Business)  │  │ (Interfaces) │  │
│  └──────────────┘  └──────────────┘  └──────────────┘  │
└─────────────────────────────────────────────────────────┘
                         │
                         ▼
┌─────────────────────────────────────────────────────────┐
│                     Data Layer                           │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐  │
│  │ Repositories │  │ Data Sources │  │    Mappers   │  │
│  │    (Impl)    │  │ (DB, Files)  │  │ (DTO->Model) │  │
│  └──────────────┘  └──────────────┘  └──────────────┘  │
└─────────────────────────────────────────────────────────┘
                         │
                         ▼
┌─────────────────────────────────────────────────────────┐
│                Platform-Specific Layer                   │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐  │
│  │  File Access │  │     EXIF     │  │    Editing   │  │
│  │ (expect/act) │  │ (expect/act) │  │ (expect/act) │  │
│  └──────────────┘  └──────────────┘  └──────────────┘  │
│         Android Implementation  │  iOS Implementation   │
└─────────────────────────────────────────────────────────┘
```

### Data Flow

```
User Action → UI Event → ViewModel → Use Case → Repository → Data Source
                            ↓
                       UI State Update
                            ↓
                      UI Recomposition
```

### Key Architectural Decisions

1. **MVVM Pattern**: ViewModels manage UI state, Compose observes via StateFlow
2. **Clean Architecture**: Clear separation of concerns across layers
3. **Repository Pattern**: Abstract data sources behind interfaces
4. **Use Cases**: Encapsulate business logic, single responsibility
5. **Expect/Actual**: Platform-specific implementations with common interfaces
6. **Unidirectional Data Flow**: Events up, state down
7. **Immutable UI State**: State classes are immutable data classes
8. **Dependency Injection**: Koin for managing dependencies

---

## Implementation Phases

### Phase 1: Foundation & Setup (Week 1)
**Goal**: Set up project structure, core infrastructure, and basic navigation.

#### Tasks:
1. **Project Initialization** (TDD: Skip - scaffolding)
   - Use Kotlin Multiplatform Wizard to create project
   - Configure Gradle with version catalogs
   - Set up Android (minSdk 24, targetSdk 35) and iOS (15.0+) targets
   - Configure Compose Multiplatform 1.7+

2. **Dependency Setup** (TDD: Skip - configuration)
   - Add SQLDelight 2.0.1+ with Android/iOS drivers
   - Add Koin 3.5.0+ with Compose support
   - Add Coil 3.0.0+ for image loading
   - Add Voyager 1.0.0+ for navigation
   - Add kotlinx.coroutines and kotlinx.serialization

3. **Database Schema** (TDD: Yes - test queries)
   - **Write failing tests**: Test database queries return expected results
   - Design SQLDelight schema:
     - `Photo` table (id, path, fileName, dateTaken, fileSize, width, height, isFavorite)
     - `Album` table (id, name, coverPhotoId, dateCreated)
     - `PhotoAlbumJunction` table (photoId, albumId)
     - `Tag` table (id, name, color)
     - `PhotoTagJunction` table (photoId, tagId)
     - `PhotoMetadata` table (photoId, cameraModel, iso, etc.)
   - Create indexes for performance
   - **Commit**: `test: database schema failing tests`
   - **Wait for approval**
   - Implement queries
   - **Commit**: `feat: database schema implementation`

4. **Dependency Injection Setup** (TDD: Yes - test module creation)
   - **Write failing tests**: Test that dependencies can be resolved
   - Create Koin modules:
     - `dataModule` (database, repositories)
     - `domainModule` (use cases)
     - `presentationModule` (ViewModels)
     - `platformModule` (platform-specific)
   - **Commit**: `test: DI modules failing tests`
   - **Wait for approval**
   - Implement module definitions
   - Initialize Koin in Android (`Application.onCreate()`) and iOS
   - **Commit**: `feat: DI setup implementation`

5. **Platform Abstractions** (TDD: Yes - test interfaces)
   - **Write failing tests**: Test platform abstractions return expected types
   - Define expect classes:
     - `FileSystemAccess` (list photos, read bytes)
     - `ExifExtractor` (extract metadata)
     - `ImageEditor` (crop, rotate, adjust, filter)
     - `PermissionHandler` (request/check permissions)
     - `PlatformContext` (context abstraction)
   - **Commit**: `test: platform abstractions failing tests`
   - **Wait for approval**
   - Implement actual classes for Android
   - Implement actual classes for iOS
   - **Commit**: `feat: platform abstractions implementation`

6. **Basic Navigation** (TDD: Yes - test navigation state)
   - **Write failing tests**: Test navigation to screens works
   - Set up Voyager navigation
   - Create main navigation structure (Home, Albums, Search tabs)
   - Create placeholder screens
   - **Commit**: `test: navigation structure failing tests`
   - **Wait for approval**
   - Implement navigation logic
   - **Commit**: `feat: basic navigation implementation`

**Deliverables**:
- ✅ Project compiles on Android and iOS
- ✅ Database schema defined and tested
- ✅ DI framework configured
- ✅ Platform abstractions defined
- ✅ Basic navigation works

---

### Phase 2: Core Viewing Features (Week 2-3)
**Goal**: Implement photo discovery, thumbnail generation, grid/list views, and detail view.

#### 2.1: Photo Discovery & Indexing

**Tasks**:
1. **File System Photo Discovery** (TDD: Yes)
   - **Write failing tests**: Test file system returns list of photo paths
   - Implement `FileSystemAccess.getPhotos()` for Android (MediaStore)
   - Implement `FileSystemAccess.getPhotos()` for iOS (PHPhotoLibrary)
   - **Commit**: `test: photo discovery failing tests`
   - **Wait for approval**
   - Implement photo discovery logic
   - **Commit**: `feat: photo discovery implementation`

2. **Photo Indexing** (TDD: Yes)
   - **Write failing tests**: Test photos are inserted into database
   - Create `PhotoIndexer` to scan and insert photos
   - Handle permission requests
   - Run indexing in background coroutine
   - **Commit**: `test: photo indexing failing tests`
   - **Wait for approval**
   - Implement indexing logic
   - **Commit**: `feat: photo indexing implementation`

3. **Metadata Extraction** (TDD: Yes)
   - **Write failing tests**: Test EXIF data extraction
   - Implement `ExifExtractor.extractMetadata()` for Android
   - Implement `ExifExtractor.extractMetadata()` for iOS
   - Extract in background, cache in database
   - **Commit**: `test: metadata extraction failing tests`
   - **Wait for approval**
   - Implement extraction logic
   - **Commit**: `feat: metadata extraction implementation`

#### 2.2: Thumbnail Generation & Caching

**Tasks**:
1. **Coil Configuration** (TDD: Partial - test cache setup)
   - Configure Coil with memory and disk cache
   - Set cache sizes (20% memory, 200MB disk)
   - Configure image decoders
   - **Commit**: `feat: Coil image loader configuration`

2. **Thumbnail Loading** (TDD: Yes - test thumbnail requests)
   - **Write failing tests**: Test thumbnail loading from path
   - Implement thumbnail-sized image requests (120x120)
   - Use subsampling for large images
   - **Commit**: `test: thumbnail loading failing tests`
   - **Wait for approval**
   - Implement thumbnail loading
   - **Commit**: `feat: thumbnail loading implementation`

#### 2.3: Grid View

**Tasks**:
1. **Photo Repository** (TDD: Yes)
   - **Write failing tests**: Test repository methods return photos
   - Implement `PhotoRepository.getPhotos()`
   - Implement pagination support
   - Implement sorting (by date, name, size)
   - **Commit**: `test: photo repository failing tests`
   - **Wait for approval**
   - Implement repository
   - **Commit**: `feat: photo repository implementation`

2. **Gallery ViewModel** (TDD: Yes)
   - **Write failing tests**: Test ViewModel loads photos into state
   - Create `PhotoGalleryViewModel`
   - Implement UI state (Loading, Loaded, Error)
   - Load photos with pagination
   - **Commit**: `test: gallery ViewModel failing tests`
   - **Wait for approval**
   - Implement ViewModel
   - **Commit**: `feat: gallery ViewModel implementation`

3. **Grid UI** (TDD: Yes - UI tests)
   - **Write failing tests**: Test grid displays photos
   - Create `PhotoGrid` composable with `LazyVerticalGrid`
   - Create `PhotoThumbnail` composable
   - Implement configurable columns (2-5)
   - Add pull-to-refresh
   - **Commit**: `test: photo grid UI failing tests`
   - **Wait for approval**
   - Implement grid UI
   - **Commit**: `feat: photo grid UI implementation`

#### 2.4: List View

**Tasks**:
1. **List UI** (TDD: Yes)
   - **Write failing tests**: Test list displays photos with metadata
   - Create `PhotoListView` composable
   - Display larger thumbnails with metadata preview
   - Group by date
   - **Commit**: `test: photo list view failing tests`
   - **Wait for approval**
   - Implement list view
   - **Commit**: `feat: photo list view implementation`

2. **View Toggle** (TDD: Yes)
   - **Write failing tests**: Test toggling between grid and list
   - Add view mode state to ViewModel
   - Add toggle button in UI
   - Persist view preference
   - **Commit**: `test: view toggle failing tests`
   - **Wait for approval**
   - Implement view toggle
   - **Commit**: `feat: view toggle implementation`

#### 2.5: Detail View

**Tasks**:
1. **Photo Detail ViewModel** (TDD: Yes)
   - **Write failing tests**: Test ViewModel loads single photo
   - Create `PhotoDetailViewModel`
   - Load full-resolution image
   - Load metadata
   - Handle navigation to adjacent photos
   - **Commit**: `test: photo detail ViewModel failing tests`
   - **Wait for approval**
   - Implement ViewModel
   - **Commit**: `feat: photo detail ViewModel implementation`

2. **Detail UI** (TDD: Yes - UI tests)
   - **Write failing tests**: Test detail screen displays photo
   - Create `PhotoDetailScreen` with pinch-to-zoom
   - Implement swipe navigation (previous/next photo)
   - Display metadata overlay
   - Add favorite toggle button
   - **Commit**: `test: photo detail UI failing tests`
   - **Wait for approval**
   - Implement detail UI
   - **Commit**: `feat: photo detail UI implementation`

3. **Shared Element Transitions** (TDD: No - visual feature)
   - Implement smooth transitions from grid/list to detail
   - Use Voyager transitions
   - **Commit**: `feat: shared element transitions`

**Deliverables**:
- ✅ Photos load from device storage
- ✅ Grid view with thumbnails
- ✅ List view with metadata
- ✅ Detail view with zoom and swipe
- ✅ View transitions

---

### Phase 3: Organization Features (Week 4)
**Goal**: Implement albums, photo organization, and management UI.

#### 3.1: Album Data Layer

**Tasks**:
1. **Album Repository** (TDD: Yes)
   - **Write failing tests**: Test album CRUD operations
   - Implement `AlbumRepository.createAlbum()`
   - Implement `AlbumRepository.getAlbums()`
   - Implement `AlbumRepository.addPhotoToAlbum()`
   - Implement `AlbumRepository.removePhotoFromAlbum()`
   - **Commit**: `test: album repository failing tests`
   - **Wait for approval**
   - Implement repository
   - **Commit**: `feat: album repository implementation`

2. **Album Use Cases** (TDD: Yes)
   - **Write failing tests**: Test use case business logic
   - Create `GetAlbumsUseCase`
   - Create `CreateAlbumUseCase`
   - Create `AddPhotoToAlbumUseCase`
   - Create `RemovePhotoFromAlbumUseCase`
   - **Commit**: `test: album use cases failing tests`
   - **Wait for approval**
   - Implement use cases
   - **Commit**: `feat: album use cases implementation`

#### 3.2: Album UI

**Tasks**:
1. **Album List Screen** (TDD: Yes)
   - **Write failing tests**: Test album list displays albums
   - Create `AlbumListScreen`
   - Create `AlbumViewModel`
   - Display albums in grid
   - Show album cover, name, photo count
   - Add "Create Album" FAB
   - **Commit**: `test: album list screen failing tests`
   - **Wait for approval**
   - Implement album list
   - **Commit**: `feat: album list screen implementation`

2. **Album Detail Screen** (TDD: Yes)
   - **Write failing tests**: Test album detail displays photos
   - Create `AlbumDetailScreen`
   - Display photos in album
   - Add/remove photos UI
   - Edit album name
   - Delete album
   - **Commit**: `test: album detail screen failing tests`
   - **Wait for approval**
   - Implement album detail
   - **Commit**: `feat: album detail screen implementation`

3. **Photo Selection** (TDD: Yes)
   - **Write failing tests**: Test multi-select photos
   - Implement multi-select mode in grid
   - Add photos to album from selection
   - **Commit**: `test: photo selection failing tests`
   - **Wait for approval**
   - Implement selection
   - **Commit**: `feat: photo selection implementation`

**Deliverables**:
- ✅ Create and manage albums
- ✅ Add/remove photos from albums
- ✅ View album contents
- ✅ Edit album details

---

### Phase 4: Search & Metadata (Week 5)
**Goal**: Implement search, filtering, tagging, and sorting.

#### 4.1: Search Infrastructure

**Tasks**:
1. **Full-Text Search** (TDD: Yes)
   - **Write failing tests**: Test FTS5 queries return results
   - Create FTS5 virtual table for photo search
   - Index fileName, tags, cameraModel, location
   - Create triggers to keep FTS in sync
   - **Commit**: `test: full-text search failing tests`
   - **Wait for approval**
   - Implement FTS setup
   - **Commit**: `feat: full-text search implementation`

2. **Search Repository** (TDD: Yes)
   - **Write failing tests**: Test search methods return filtered photos
   - Implement `PhotoRepository.searchPhotos(query)`
   - Implement `PhotoRepository.filterByDate(startDate, endDate)`
   - Implement `PhotoRepository.filterByCamera(model)`
   - Implement `PhotoRepository.filterByTags(tags)`
   - **Commit**: `test: search repository failing tests`
   - **Wait for approval**
   - Implement search repository
   - **Commit**: `feat: search repository implementation`

#### 4.2: Tagging System

**Tasks**:
1. **Tag Repository** (TDD: Yes)
   - **Write failing tests**: Test tag CRUD operations
   - Implement `TagRepository.createTag()`
   - Implement `TagRepository.getTags()`
   - Implement `TagRepository.addTagToPhoto()`
   - Implement `TagRepository.removeTagFromPhoto()`
   - **Commit**: `test: tag repository failing tests`
   - **Wait for approval**
   - Implement tag repository
   - **Commit**: `feat: tag repository implementation`

2. **Tagging UI** (TDD: Yes)
   - **Write failing tests**: Test tag UI displays and adds tags
   - Add tag management in photo detail
   - Create tag input/selection UI
   - Display tags on thumbnails (optional)
   - **Commit**: `test: tagging UI failing tests`
   - **Wait for approval**
   - Implement tagging UI
   - **Commit**: `feat: tagging UI implementation`

#### 4.3: Search UI

**Tasks**:
1. **Search Screen** (TDD: Yes)
   - **Write failing tests**: Test search screen displays results
   - Create `SearchScreen`
   - Create `SearchViewModel`
   - Implement search bar with debouncing (300ms)
   - Display search results in grid
   - **Commit**: `test: search screen failing tests`
   - **Wait for approval**
   - Implement search screen
   - **Commit**: `feat: search screen implementation`

2. **Filter UI** (TDD: Yes)
   - **Write failing tests**: Test filters apply correctly
   - Add filter bottom sheet
   - Date range picker
   - Camera model filter
   - Tag filter (multi-select)
   - Sort options (date, name, size)
   - **Commit**: `test: filter UI failing tests`
   - **Wait for approval**
   - Implement filters
   - **Commit**: `feat: filter UI implementation`

**Deliverables**:
- ✅ Search photos by text, metadata
- ✅ Filter by date, camera, tags
- ✅ Sort photos by various criteria
- ✅ Tag photos with custom tags

---

### Phase 5: Editing Features (Week 6-7)
**Goal**: Implement photo editing with crop, rotate, adjustments, and filters.

#### 5.1: Image Editing Infrastructure

**Tasks**:
1. **Image Editor Implementation** (TDD: Yes)
   - **Write failing tests**: Test image operations produce expected output
   - Implement `ImageEditor.crop()` for Android
   - Implement `ImageEditor.crop()` for iOS
   - Implement `ImageEditor.rotate()` for both platforms
   - Implement brightness, contrast, saturation for both
   - **Commit**: `test: image editor operations failing tests`
   - **Wait for approval**
   - Implement image editing operations
   - **Commit**: `feat: image editor operations implementation`

2. **Filter Implementation** (TDD: Yes)
   - **Write failing tests**: Test filters apply correctly
   - Implement filter presets (Grayscale, Sepia, Vintage, etc.)
   - Create `ImageFilter` enum and implementations
   - **Commit**: `test: image filters failing tests`
   - **Wait for approval**
   - Implement filters
   - **Commit**: `feat: image filters implementation`

3. **Edit Session Management** (TDD: Yes)
   - **Write failing tests**: Test non-destructive edit workflow
   - Create `EditSession` data class
   - Implement edit operation chaining
   - Implement undo/redo
   - Implement save/discard logic
   - **Commit**: `test: edit session management failing tests`
   - **Wait for approval**
   - Implement edit session
   - **Commit**: `feat: edit session management implementation`

#### 5.2: Editor UI

**Tasks**:
1. **Editor Screen Layout** (TDD: Yes - UI tests)
   - **Write failing tests**: Test editor screen displays image
   - Create `PhotoEditorScreen`
   - Create `PhotoEditorViewModel`
   - Display image with applied edits
   - Add toolbar with editing tools
   - **Commit**: `test: editor screen failing tests`
   - **Wait for approval**
   - Implement editor screen
   - **Commit**: `feat: editor screen implementation`

2. **Crop Tool** (TDD: Yes - UI tests)
   - **Write failing tests**: Test crop tool interaction
   - Implement crop UI with handles
   - Aspect ratio presets (1:1, 4:3, 16:9, Free)
   - Real-time preview
   - **Commit**: `test: crop tool failing tests`
   - **Wait for approval**
   - Implement crop tool
   - **Commit**: `feat: crop tool implementation`

3. **Adjustment Tools** (TDD: Yes - UI tests)
   - **Write failing tests**: Test adjustment sliders work
   - Brightness slider (-100 to +100)
   - Contrast slider (-100 to +100)
   - Saturation slider (-100 to +100)
   - Real-time preview
   - **Commit**: `test: adjustment tools failing tests`
   - **Wait for approval**
   - Implement adjustment tools
   - **Commit**: `feat: adjustment tools implementation`

4. **Filter Gallery** (TDD: Yes - UI tests)
   - **Write failing tests**: Test filter selection applies filter
   - Display filter presets as thumbnails
   - Apply filter on tap
   - Preview before applying
   - **Commit**: `test: filter gallery failing tests`
   - **Wait for approval**
   - Implement filter gallery
   - **Commit**: `feat: filter gallery implementation`

5. **Save/Export** (TDD: Yes)
   - **Write failing tests**: Test save creates new file
   - Implement "Save as New" option
   - Implement "Replace Original" option (with confirmation)
   - Implement quality/compression settings
   - **Commit**: `test: save/export failing tests`
   - **Wait for approval**
   - Implement save/export
   - **Commit**: `feat: save/export implementation`

**Deliverables**:
- ✅ Crop images with aspect ratios
- ✅ Rotate images (90° and free)
- ✅ Adjust brightness, contrast, saturation
- ✅ Apply filter presets
- ✅ Non-destructive editing with undo/redo
- ✅ Save edited images

---

### Phase 6: Sharing (Week 8)
**Goal**: Implement native sharing for photos and albums.

#### Tasks:

1. **Share Implementation** (TDD: Yes)
   - **Write failing tests**: Test share invokes platform share
   - Implement `ShareHandler` expect class
   - Android: System share dialog (Intent.ACTION_SEND)
   - iOS: UIActivityViewController
   - **Commit**: `test: share handler failing tests`
   - **Wait for approval**
   - Implement share handler
   - **Commit**: `feat: share handler implementation`

2. **Single Photo Share** (TDD: Yes)
   - **Write failing tests**: Test share single photo works
   - Add share button in photo detail
   - Share original or edited version
   - **Commit**: `test: single photo share failing tests`
   - **Wait for approval**
   - Implement single photo share
   - **Commit**: `feat: single photo share implementation`

3. **Album Share** (TDD: Yes)
   - **Write failing tests**: Test share album works
   - Add share button in album detail
   - Share all photos in album
   - Handle large albums (batching if needed)
   - **Commit**: `test: album share failing tests`
   - **Wait for approval**
   - Implement album share
   - **Commit**: `feat: album share implementation`

4. **Multi-Select Share** (TDD: Yes)
   - **Write failing tests**: Test multi-select share works
   - Share multiple selected photos
   - Add to share menu in grid view
   - **Commit**: `test: multi-select share failing tests`
   - **Wait for approval**
   - Implement multi-select share
   - **Commit**: `feat: multi-select share implementation`

**Deliverables**:
- ✅ Share individual photos
- ✅ Share entire albums
- ✅ Share multiple selected photos
- ✅ Native platform share dialogs

---

### Phase 7: Polish & Optimization (Week 9-10)
**Goal**: Optimize performance, fix bugs, improve UX, and finalize app.

#### 7.1: Performance Optimization

**Tasks**:
1. **Profiling** (TDD: No - analysis)
   - Profile app startup time
   - Profile scrolling performance
   - Profile memory usage
   - Identify bottlenecks
   - **Commit**: `docs: performance profiling results`

2. **Startup Optimization** (TDD: Partial)
   - Optimize database initialization
   - Defer non-critical tasks
   - Measure and target < 2s startup
   - **Commit**: `perf: optimize app startup`

3. **Scrolling Optimization** (TDD: Partial)
   - Optimize thumbnail loading
   - Ensure 60fps scrolling
   - Test with 10,000+ photos
   - **Commit**: `perf: optimize scrolling performance`

4. **Memory Optimization** (TDD: No)
   - Fix memory leaks (if any)
   - Optimize image caching
   - Test extended app usage
   - **Commit**: `perf: optimize memory usage`

#### 7.2: UI/UX Polish

**Tasks**:
1. **Animations & Transitions** (TDD: No)
   - Smooth screen transitions
   - Loading animations
   - Micro-interactions
   - **Commit**: `feat: add animations and transitions`

2. **Error Handling** (TDD: Yes)
   - **Write failing tests**: Test error states display correctly
   - Display user-friendly error messages
   - Retry mechanisms
   - Empty states
   - **Commit**: `test: error handling failing tests`
   - **Wait for approval**
   - Implement error handling
   - **Commit**: `feat: comprehensive error handling`

3. **Loading States** (TDD: Yes - UI tests)
   - **Write failing tests**: Test loading states display
   - Skeleton loaders for thumbnails
   - Progress indicators
   - Pull-to-refresh feedback
   - **Commit**: `test: loading states failing tests`
   - **Wait for approval**
   - Implement loading states
   - **Commit**: `feat: loading states implementation`

4. **Accessibility** (TDD: Partial)
   - Content descriptions for images
   - Screen reader support (basic)
   - Keyboard navigation (where applicable)
   - **Commit**: `feat: accessibility improvements`

5. **Platform-Specific Polish** (TDD: No)
   - Material You dynamic colors (Android 12+)
   - iOS-appropriate navigation feel
   - Platform-specific animations
   - **Commit**: `feat: platform-specific polish`

#### 7.3: Testing & QA

**Tasks**:
1. **UI Test Coverage** (TDD: Follow TDD throughout)
   - Critical user flows tested
   - Navigation tests
   - Form validation tests

2. **Edge Case Testing**
   - Test with 0 photos
   - Test with 10,000+ photos
   - Test with very large images (>10MB)
   - Test with corrupted images
   - Test with no permissions
   - **Commit**: `test: edge case tests`

3. **Performance Testing**
   - Benchmark startup time
   - Benchmark scrolling fps
   - Benchmark search response time
   - **Commit**: `test: performance benchmarks`

#### 7.4: Documentation

**Tasks**:
1. **Code Documentation**
   - Add KDoc comments to public APIs
   - Document complex logic
   - **Commit**: `docs: add code documentation`

2. **Architecture Documentation**
   - Update architecture.md with final design
   - Document key decisions in decisions.md
   - **Commit**: `docs: update architecture documentation`

3. **README**
   - Setup instructions
   - Build instructions
   - Architecture overview
   - **Commit**: `docs: comprehensive README`

**Deliverables**:
- ✅ App performs well (< 2s startup, 60fps scrolling, < 500ms search)
- ✅ No crashes or memory leaks
- ✅ Polished UI/UX
- ✅ Comprehensive test coverage
- ✅ Complete documentation

---

## Testing Strategy

### Test-Driven Development (TDD) Workflow

**MANDATORY for all business logic and UI features**:

1. **Write Test First**: Based on requirements, write a failing test
2. **Run Test**: Execute test, confirm it **FAILS** (do NOT mock implementations)
3. **Commit Failing Test**: `test: [feature] failing tests`
4. **STOP**: Wait for user approval before proceeding
5. **Implement**: Write code to make the test pass
6. **Run Test Again**: Confirm test now **PASSES**
7. **Commit Implementation**: `feat: [feature] implementation`

### Test Types & Coverage

#### Unit Tests (commonTest)
**Target Coverage**: 80%+ for business logic

- **Domain Layer**:
  - Use cases: Test business logic, input validation
  - Models: Test data transformations, validation
  - Repository interfaces (mocked implementations)

- **Data Layer**:
  - Repository implementations: Test CRUD operations
  - Mappers: Test Entity <-> Model conversions

- **ViewModels**:
  - Test state updates
  - Test user actions
  - Test error handling
  - Mock dependencies (repositories, use cases)

**Example**:
```kotlin
class GetPhotosUseCaseTest {
    @Test
    fun `getPhotos returns sorted photos by date`() = runTest {
        // Given
        val mockRepo = MockPhotoRepository()
        val useCase = GetPhotosUseCase(mockRepo)
        
        // When
        val result = useCase(sortBy = SortBy.DATE_DESC)
        
        // Then
        assertTrue(result.isSuccess)
        val photos = result.getOrNull()!!
        assertTrue(photos[0].dateTaken > photos[1].dateTaken)
    }
}
```

#### Integration Tests
**Target**: Key data flows

- Database queries with actual SQLDelight driver (in-memory)
- Repository + data source interactions
- Use case + repository interactions

**Example**:
```kotlin
class PhotoRepositoryIntegrationTest {
    private lateinit var database: PhotoDatabase
    private lateinit var repository: PhotoRepositoryImpl
    
    @BeforeTest
    fun setup() {
        database = createInMemoryDatabase()
        repository = PhotoRepositoryImpl(database)
    }
    
    @Test
    fun `insertPhoto and getPhoto returns same photo`() = runTest {
        // Given
        val photo = Photo(...)
        
        // When
        repository.insertPhoto(photo)
        val retrieved = repository.getPhotoById(photo.id)
        
        // Then
        assertEquals(photo, retrieved)
    }
}
```

#### UI Tests (androidInstrumentedTest / iosTest)
**Target**: Critical user flows

- Photo grid displays photos
- Navigation between screens
- Photo detail zoom and swipe
- Search displays results
- Editing tools apply changes
- Share opens native dialog

**Example** (Compose UI test):
```kotlin
@Test
fun photoGridDisplaysPhotos() {
    composeTestRule.setContent {
        PhotoGrid(photos = testPhotos, onPhotoClick = {})
    }
    
    composeTestRule.onNodeWithTag("photo_grid").assertIsDisplayed()
    composeTestRule.onAllNodesWithTag("photo_thumbnail").assertCountEquals(testPhotos.size)
}
```

### Test Utilities

#### Mock Repositories
```kotlin
class MockPhotoRepository : PhotoRepository {
    var photos = mutableListOf<Photo>()
    
    override suspend fun getPhotos(): List<Photo> = photos
    override suspend fun insertPhoto(photo: Photo) {
        photos.add(photo)
    }
    // ...
}
```

#### Test Data Builders
```kotlin
fun testPhoto(
    id: Long = 1,
    path: String = "/test/photo.jpg",
    fileName: String = "photo.jpg",
    dateTaken: Long = System.currentTimeMillis()
): Photo = Photo(id, path, fileName, dateTaken, ...)
```

### Testing Tools

- **kotlin-test**: Core testing framework
- **kotlinx-coroutines-test**: Test coroutines
- **Turbine**: Test Flows
- **MockK** (optional): Mocking library
- **Compose Test**: UI testing for Compose

---

## Risk Assessment

### Technical Risks

| Risk | Likelihood | Impact | Mitigation |
|------|------------|--------|------------|
| **Performance with 10,000+ photos** | Medium | High | - Pagination (100 items/page)<br>- Background indexing<br>- Thumbnail pre-generation<br>- Database indexing<br>- Memory monitoring |
| **Memory leaks / OOM crashes** | Medium | High | - Aggressive cache limits (20% memory)<br>- Image subsampling<br>- WeakReferences<br>- Coil memory management<br>- Profiling and testing |
| **Platform-specific bugs (EXIF, editing)** | Medium | Medium | - Expect/actual abstraction<br>- Platform-specific tests<br>- Fallback mechanisms<br>- Error handling |
| **iOS permission handling** | Low | Medium | - Clear permission prompts<br>- Graceful degradation<br>- User guidance |
| **Large image editing (>10MB)** | Low | Medium | - Downsample for preview<br>- Background processing<br>- Progress indicators<br>- Memory warnings |
| **Database migration issues** | Low | Medium | - SQLDelight migration support<br>- Test migrations<br>- Backup data strategy |
| **Build time issues** | Low | Low | - Gradle caching<br>- Optimize dependencies<br>- Parallel builds |

### Project Risks

| Risk | Likelihood | Impact | Mitigation |
|------|------------|--------|------------|
| **Scope creep** | Medium | Medium | - Strict phase boundaries<br>- User approval required<br>- Document "future features" separately |
| **Context token limit exceeded** | Low | High | - Monitor usage (currently ~6%)<br>- Switch to new conversation at 60%<br>- Update memory bank frequently |
| **TDD not followed** | Low | High | - Strict commit message format<br>- User approval gates<br>- Code review checklist |
| **Incomplete testing** | Medium | Medium | - Define test coverage targets<br>- Test checklist per feature<br>- Automated coverage reports |

### Dependency Risks

| Dependency | Risk | Mitigation |
|------------|------|------------|
| **Coil 3 (new KMP version)** | Low | - Stable release, proven on Android<br>- Active maintenance<br>- Fallback: Use Kamel |
| **Voyager** | Low | - Mature library<br>- Widely used<br>- Fallback: Compose Navigation |
| **SQLDelight** | Very Low | - Production-ready<br>- Used by major apps<br>- Excellent KMP support |
| **Koin** | Very Low | - Mature, stable<br>- Large community<br>- Fallback: Manual DI |

---

## Estimates

### Token Budget

#### By Phase

| Phase | Estimated Tokens | % of Total |
|-------|------------------|------------|
| Phase 1: Foundation | 80,000 | 8% |
| Phase 2: Core Viewing | 250,000 | 25% |
| Phase 3: Organization | 120,000 | 12% |
| Phase 4: Search & Metadata | 150,000 | 15% |
| Phase 5: Editing | 220,000 | 22% |
| Phase 6: Sharing | 80,000 | 8% |
| Phase 7: Polish | 100,000 | 10% |
| **Total** | **1,000,000** | **100%** |

**Current Usage**: ~65,000 tokens (~6.5%)
**Budget Remaining**: ~935,000 tokens (93.5%)

**Note**: These are estimates. Actual usage will vary based on:
- Code complexity
- Bug fixes required
- Test coverage depth
- Documentation detail

### Timeline

**Assuming ~20-30 hours per week of development**:

| Phase | Duration | Cumulative |
|-------|----------|------------|
| Phase 1: Foundation | 1 week | Week 1 |
| Phase 2: Core Viewing | 2 weeks | Week 3 |
| Phase 3: Organization | 1 week | Week 4 |
| Phase 4: Search | 1 week | Week 5 |
| Phase 5: Editing | 2 weeks | Week 7 |
| Phase 6: Sharing | 1 week | Week 8 |
| Phase 7: Polish | 2 weeks | Week 10 |
| **Total** | **10 weeks** | **2.5 months** |

**Note**: This is a rough estimate. Actual timeline depends on:
- Developer experience with KMP
- Complexity of bugs encountered
- Thoroughness of testing
- Scope changes

### Complexity Assessment

#### High Complexity Features:
- ✅ Image editing (platform-specific, memory management)
- ✅ EXIF extraction (platform-specific, various formats)
- ⚠️ Performance optimization (10,000+ photos)
- ⚠️ Non-destructive editing workflow

#### Medium Complexity Features:
- ✅ Photo grid with lazy loading
- ✅ Database schema with relationships
- ✅ Full-text search
- ✅ Album management

#### Low Complexity Features:
- ✅ Navigation setup
- ✅ Detail view
- ✅ Tagging system
- ✅ Sharing

### Lines of Code Estimate

| Layer | Estimated LOC |
|-------|---------------|
| Presentation (UI) | ~4,000 |
| Domain (Use Cases, Models) | ~2,000 |
| Data (Repositories, DB) | ~3,000 |
| Platform (Android) | ~2,500 |
| Platform (iOS) | ~2,500 |
| Tests | ~5,000 |
| **Total** | **~19,000** |

**Note**: This is a rough estimate. Actual LOC can vary significantly.

---

## Success Criteria

### Functional Requirements:
- ✅ All Phase 1-6 features implemented and working on Android and iOS
- ✅ TDD followed with comprehensive test coverage (80%+ for business logic)
- ✅ Platform-native UI/UX on both platforms
- ✅ Smooth performance with large photo libraries

### Performance Requirements:
- ✅ App launches in < 2 seconds (cold start)
- ✅ 60fps scrolling in grid view with 10,000+ photos
- ✅ Search results in < 500ms for complex queries
- ✅ No memory leaks or crashes during extended use
- ✅ Memory usage stays reasonable (< 200MB typical)

### Code Quality Requirements:
- ✅ Clean Architecture principles followed
- ✅ MVVM pattern implemented correctly
- ✅ Maximum code sharing (70-80% common code)
- ✅ Well-documented architecture decisions
- ✅ Comprehensive test coverage:
  - Unit tests for all use cases, repositories, ViewModels
  - Integration tests for key data flows
  - UI tests for critical user journeys
- ✅ No major code smells or technical debt

### User Experience:
- ✅ Intuitive navigation
- ✅ Responsive UI with appropriate feedback
- ✅ Error messages are user-friendly
- ✅ Loading states are clear
- ✅ Platform conventions respected (Material 3 on Android, iOS HIG on iOS)

---

## Next Steps

1. **Review this plan** with user for approval
2. **Answer any questions** about technology choices, architecture, or approach
3. **Get explicit approval** before proceeding to implementation
4. **Begin Phase 1** once approved

---

## Appendices

### A. Key Commit Message Formats

Following TDD workflow:

- `test: [feature] failing tests` - Failing tests for a feature
- `feat: [feature] implementation` - Implementation that makes tests pass
- `fix: [bug description]` - Bug fix
- `refactor: [description]` - Code refactoring
- `perf: [description]` - Performance improvement
- `docs: [description]` - Documentation update
- `style: [description]` - Code style/formatting
- `chore: [description]` - Build, dependencies, etc.

### B. Code Review Checklist

Before committing:
- [ ] Tests written first and failed
- [ ] Implementation makes tests pass
- [ ] No test mocking of implementations (only interfaces)
- [ ] Code follows project conventions
- [ ] No hardcoded strings (use resources)
- [ ] Error handling in place
- [ ] Logging for debugging (remove in production)
- [ ] Comments for complex logic
- [ ] No memory leaks (images released, coroutines canceled)

### C. Performance Benchmarks

Target benchmarks to achieve:

| Metric | Target | How to Measure |
|--------|--------|----------------|
| Cold Start Time | < 2s | Time from app icon tap to first UI render |
| Scrolling FPS | 60fps | Android Studio Profiler / Xcode Instruments |
| Search Response | < 500ms | Time from query entry to results display |
| Thumbnail Load | < 100ms | Time to display thumbnail in viewport |
| Memory Usage | < 200MB | Typical usage, excluding image cache |
| Database Query | < 50ms | SQLDelight query execution time |

---

**End of Implementation Plan**
