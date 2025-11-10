# [TASK004] - Implement Album Management System (Phase 3)

**Status:** In Progress  
**Added:** November 9, 2025  
**Updated:** November 9, 2025

## Original Request
User selected "Option 2: Phase 3 - Albums" to continue from the completed Phase 2 (Core Viewing Features). This phase will implement organization features allowing users to create albums, manage them, and organize photos into collections.

## Thought Process

### Context from Implementation Plan
Phase 3 is defined in the implementation plan with these key components:
1. **Album Data Layer**: Repository implementation for CRUD operations
2. **Album Use Cases**: Business logic for album operations
3. **Album UI**: List view, detail view, and photo selection

### Scope Analysis
The database schema for albums already exists (completed in Phase 1):
- ✅ `Album` table (id, name, coverPhotoId, dateCreated)
- ✅ `PhotoAlbumJunction` table (photoId, albumId)

This gives us a solid foundation. We need to:
1. Implement the repository layer (TDD)
2. Create use cases for business logic (TDD)
3. Build ViewModels for UI state management (TDD)
4. Create Compose UI screens (UI testing)

### Technical Decisions

**Album Cover Photo Strategy**:
- Each album has an optional `coverPhotoId`
- Default: Use the most recent photo in the album
- User can manually set any photo in the album as cover
- Handle edge case: Empty albums (no cover)

**Album Sorting**:
- Default: Date created (newest first)
- Options: Name (A-Z), Name (Z-A), Date created, Photo count

**Photo-to-Album Relationship**:
- Many-to-many: Photos can belong to multiple albums
- Use junction table for efficient queries
- Deleting album doesn't delete photos
- Removing photo from album doesn't delete photo

**UI Navigation Flow**:
```
AlbumsTab → Album List Screen
            ↓
            Album Detail Screen ← Click album
            ↓
            Photo Selection Mode ← "Add Photos" button
            ↓
            Photo Gallery (multi-select) → Select photos → Add to album
```

### TDD Approach

Following strict TDD workflow:

**Phase 3.1: Album Repository (TDD)**
1. Write failing tests for AlbumRepository methods
2. Commit: `test: album repository failing tests`
3. Get approval
4. Implement repository
5. Commit: `feat: album repository implementation`

**Phase 3.2: Album Use Cases (TDD)**
1. Write failing tests for use case business logic
2. Commit: `test: album use cases failing tests`
3. Get approval
4. Implement use cases
5. Commit: `feat: album use cases implementation`

**Phase 3.3: Album ViewModels (TDD)**
1. Write failing tests for ViewModel state management
2. Commit: `test: album ViewModels failing tests`
3. Get approval
4. Implement ViewModels
5. Commit: `feat: album ViewModels implementation`

**Phase 3.4: Album UI (UI Testing)**
1. Write UI tests for screens
2. Commit: `test: album UI failing tests`
3. Get approval
4. Implement UI screens
5. Commit: `feat: album UI implementation`

## Implementation Plan

### Overall Status: Phase 3.1 Complete - Starting 3.2

| Phase | Description | Status | Tests | Notes |
|-------|-------------|--------|-------|-------|
| 3.1 | Album Repository | ✅ Complete | 26 passing | CRUD, junction table, cover photos |
| 3.2 | Album Use Cases | In Progress | 0 | Business logic layer - NEXT |
| 3.3 | Album ViewModels | Not Started | 0 | UI state management |
| 3.4 | Album UI | Not Started | 0 | Screens and components |

### Subtasks

| ID | Description | Status | Updated | Notes |
|----|-------------|--------|---------|-------|
| 3.1.1 | Write AlbumRepository interface tests | ✅ Complete | Nov 9 | 26 tests written |
| 3.1.2 | Write Photo-Album junction tests | ✅ Complete | Nov 9 | Included in 26 tests |
| 3.1.3 | Implement AlbumRepositoryImpl | ✅ Complete | Nov 9 | All tests passing |
| 3.1.4 | Test album cover photo logic | ✅ Complete | Nov 9 | Included in tests |
| 3.2.1 | Write GetAlbumsUseCase tests | In Progress | Nov 9 | Starting now |
| 3.2.2 | Write CreateAlbumUseCase tests | Not Started | - | Test validation and creation |
| 3.2.3 | Write AddPhotoToAlbumUseCase tests | Not Started | - | Test business rules |
| 3.2.4 | Write RemovePhotoFromAlbumUseCase tests | Not Started | - | Test removal logic |
| 3.2.5 | Write DeleteAlbumUseCase tests | Not Started | - | Test cascade behavior |
| 3.2.6 | Implement all album use cases | Not Started | - | Make tests pass |
| 3.3.1 | Write AlbumListViewModel tests | Not Started | - | Test loading, creating, deleting |
| 3.3.2 | Write AlbumDetailViewModel tests | Not Started | - | Test photo management |
| 3.3.3 | Write PhotoSelectionViewModel tests | Not Started | - | Test multi-select logic |
| 3.3.4 | Implement all ViewModels | Not Started | - | Make tests pass |
| 3.4.1 | Write AlbumListScreen UI tests | Not Started | - | Test grid display, FAB |
| 3.4.2 | Write AlbumDetailScreen UI tests | Not Started | - | Test photo grid, edit/delete |
| 3.4.3 | Write CreateAlbumDialog UI tests | Not Started | - | Test form validation |
| 3.4.4 | Write PhotoSelectionScreen UI tests | Not Started | - | Test multi-select mode |
| 3.4.5 | Implement all UI screens | Not Started | - | Make tests pass |
| 3.4.6 | Integrate into navigation | Not Started | - | Update AlbumsTab |

## Key Interfaces to Implement

### AlbumRepository Interface
```kotlin
interface AlbumRepository {
    suspend fun getAlbums(sortBy: AlbumSortBy = AlbumSortBy.DATE_CREATED_DESC): List<Album>
    suspend fun getAlbumById(id: Long): Album?
    suspend fun createAlbum(name: String): Result<Album>
    suspend fun updateAlbum(album: Album): Result<Unit>
    suspend fun deleteAlbum(id: Long): Result<Unit>
    
    suspend fun addPhotoToAlbum(photoId: Long, albumId: Long): Result<Unit>
    suspend fun removePhotoFromAlbum(photoId: Long, albumId: Long): Result<Unit>
    suspend fun getPhotosInAlbum(albumId: Long, limit: Int, offset: Int): List<Photo>
    suspend fun getPhotoCountForAlbum(albumId: Long): Int
    suspend fun updateAlbumCover(albumId: Long, photoId: Long): Result<Unit>
}
```

### Use Cases
```kotlin
class GetAlbumsUseCase(private val repository: AlbumRepository)
class CreateAlbumUseCase(private val repository: AlbumRepository)
class AddPhotoToAlbumUseCase(private val repository: AlbumRepository)
class RemovePhotoFromAlbumUseCase(private val repository: AlbumRepository)
class DeleteAlbumUseCase(private val repository: AlbumRepository)
class UpdateAlbumCoverUseCase(private val repository: AlbumRepository)
```

### UI State Classes
```kotlin
sealed class AlbumListUiState {
    object Loading : AlbumListUiState()
    data class Loaded(
        val albums: List<Album>,
        val sortBy: AlbumSortBy
    ) : AlbumListUiState()
    data class Error(val message: String) : AlbumListUiState()
}

sealed class AlbumDetailUiState {
    object Loading : AlbumDetailUiState()
    data class Loaded(
        val album: Album,
        val photos: List<Photo>,
        val hasMore: Boolean,
        val isLoadingMore: Boolean = false
    ) : AlbumDetailUiState()
    data class Error(val message: String) : AlbumDetailUiState()
}
```

## Dependencies

### Existing Dependencies (Already Available)
- SQLDelight database with Album and PhotoAlbumJunction tables
- PhotoRepository for photo operations
- Koin for dependency injection
- Compose for UI
- Voyager for navigation

### New Dependencies Needed
None - all required dependencies are already in place.

## Success Criteria

### Functional Requirements
- ✅ Users can create new albums with custom names
- ✅ Users can view all albums in a grid layout
- ✅ Users can open an album to see its photos
- ✅ Users can add photos to albums from gallery
- ✅ Users can remove photos from albums
- ✅ Users can delete albums (photos remain in gallery)
- ✅ Users can rename albums
- ✅ Users can set custom album cover photos
- ✅ Albums display photo count
- ✅ Empty albums are handled gracefully

### Technical Requirements
- ✅ TDD followed for all business logic (80%+ coverage)
- ✅ All repository tests passing
- ✅ All use case tests passing
- ✅ All ViewModel tests passing
- ✅ UI tests for critical flows
- ✅ No performance degradation with 100+ albums
- ✅ Efficient junction table queries

### UX Requirements
- ✅ Create album dialog with validation
- ✅ Long-press to select multiple photos
- ✅ Visual feedback for selection state
- ✅ Confirmation dialogs for destructive actions
- ✅ Loading states during operations
- ✅ Error messages are user-friendly

## Progress Log

### November 9, 2025 - Evening
**Phase 3.1 COMPLETED!** ✅

- Created 26 comprehensive tests for AlbumRepository (TDD first step)
- Committed failing tests: `test: album repository failing tests`
- Got user approval to proceed with implementation
- Implemented AlbumRepositoryImpl with all methods:
  - Fixed insertAlbum() to generate new IDs using album count
  - Fixed updateAlbum() to handle both setting/clearing cover photos
  - Simplified deleteAlbum() to rely on CASCADE foreign keys
  - Fixed PhotoRepositoryImpl insertPhoto() ID generation issue
- All 26 AlbumRepository tests passing
- All 104 total tests passing (78 previous + 26 new)
- Committed implementation: `feat: album repository implementation`
- **Ready for Phase 3.2: Album Use Cases**

## Next Steps

1. **Start Phase 3.1**: Write failing tests for AlbumRepository
   - Test getAlbums() with different sort orders
   - Test createAlbum() with valid/invalid names
   - Test addPhotoToAlbum() and junction table
   - Test getPhotosInAlbum() with pagination
   - Test deleteAlbum() cleanup

2. **After tests written**: Get user approval and implement

3. **Then move to Phase 3.2**: Album use cases with business logic

## Notes

- This is a large task broken into 4 distinct phases
- Each phase follows strict TDD workflow
- Estimated 120,000 tokens (12% of budget)
- Building on solid foundation from Phase 1 & 2
- Album system is independent of photo viewing (low coupling)
- Can be tested thoroughly in isolation
