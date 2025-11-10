# [TASK005] - Implement Search & Metadata (Phase 4)

**Status:** In Progress  
**Added:** November 10, 2025  
**Updated:** November 10, 2025

## Original Request
User requested to "Continue with Phase 4" after completing Phase 3 (Album Management System). Phase 4 focuses on implementing search functionality, metadata extraction, and a tagging system to help users find and organize their photos.

## Thought Process

### Context from Implementation Plan
Phase 4 is defined in the implementation plan with these key components:
1. **Search Infrastructure**: Full-text search (FTS5), search repository
2. **Tagging System**: Tag CRUD operations, photo-tag relationships
3. **Search UI**: Search screen, filter UI with bottom sheet

### Scope Analysis
The database schema for search and tags already exists (completed in Phase 1):
- ✅ `Tag` table (id, name, color)
- ✅ `PhotoTagJunction` table (photoId, tagId)
- ✅ `PhotoMetadata` table (photoId, cameraModel, iso, etc.)

Additional infrastructure needed:
- FTS5 virtual table for full-text search
- Triggers to keep FTS in sync with photos
- Enhanced PhotoRepository with search/filter methods
- TagRepository for tag CRUD operations

### Technical Decisions

**Full-Text Search Strategy**:
- Use SQLDelight FTS5 virtual table
- Index: fileName, tags, cameraModel, location (if available)
- Create triggers to keep FTS table in sync with Photo table
- Search queries support multiple terms with AND/OR logic

**Tagging System**:
- Many-to-many: Photos can have multiple tags, tags can apply to multiple photos
- User-defined tags with custom colors
- Pre-defined tag suggestions (e.g., "Vacation", "Family", "Work")
- Tag autocomplete for quick selection

**Filter Options**:
- **Date Range**: Start date to end date picker
- **Camera Model**: Multi-select dropdown from available cameras
- **Tags**: Multi-select chips from user's tags
- **Sort Options**: Date, Name, Size (already implemented), plus relevance for search

**UI Navigation Flow**:
```
Search Tab → Search Screen
            ↓
            Search bar (with debounce 300ms)
            ↓
            Results grid (same as gallery)
            ↓
            Filter bottom sheet → Apply filters → Update results
```

### TDD Approach

Following strict TDD workflow:

**Phase 4.1: Search Infrastructure (TDD)**
1. Write failing tests for FTS5 setup
2. Commit: `test: full-text search failing tests`
3. Get approval
4. Implement FTS5 table and triggers
5. Commit: `feat: full-text search implementation`

6. Write failing tests for search repository methods
7. Commit: `test: search repository failing tests`
8. Get approval
9. Implement search methods in PhotoRepository
10. Commit: `feat: search repository implementation`

**Phase 4.2: Tagging System (TDD)**
1. Write failing tests for TagRepository
2. Commit: `test: tag repository failing tests`
3. Get approval
4. Implement TagRepositoryImpl
5. Commit: `feat: tag repository implementation`

6. Write failing tests for tag use cases
7. Commit: `test: tag use cases failing tests`
8. Get approval
9. Implement tag use cases
10. Commit: `feat: tag use cases implementation`

11. Write failing tests for tagging UI
12. Commit: `test: tagging UI failing tests`
13. Get approval
14. Implement tagging UI components
15. Commit: `feat: tagging UI implementation`

**Phase 4.3: Search UI (TDD)**
1. Write failing tests for SearchViewModel
2. Commit: `test: search screen failing tests`
3. Get approval
4. Implement SearchScreen and SearchViewModel
5. Commit: `feat: search screen implementation`

6. Write failing tests for filter UI
7. Commit: `test: filter UI failing tests`
8. Get approval
9. Implement filter bottom sheet
10. Commit: `feat: filter UI implementation`

## Implementation Plan

### Overall Status: Phase 4 Starting

| Phase | Description | Status | Tests | Notes |
|-------|-------------|--------|-------|-------|
| 4.1 | Search Infrastructure | Not Started | 0 | FTS5, search repository |
| 4.2 | Tagging System | Not Started | 0 | Tag repository, use cases, UI |
| 4.3 | Search UI | Not Started | 0 | Search screen, filter UI |

### Subtasks

| ID | Description | Status | Updated | Notes |
|----|-------------|--------|---------|-------|
| 4.1.1 | Design FTS5 schema | Not Started | - | Virtual table + triggers |
| 4.1.2 | Write FTS5 setup tests | Not Started | - | Test FTS queries |
| 4.1.3 | Implement FTS5 table | Not Started | - | SQLDelight FTS5 |
| 4.1.4 | Write search repository tests | Not Started | - | searchPhotos, filterByDate, etc. |
| 4.1.5 | Implement search methods | Not Started | - | PhotoRepository extensions |
| 4.2.1 | Write TagRepository tests | Not Started | - | CRUD operations |
| 4.2.2 | Implement TagRepositoryImpl | Not Started | - | SQLDelight queries |
| 4.2.3 | Write tag use case tests | Not Started | - | Business logic |
| 4.2.4 | Implement tag use cases | Not Started | - | CreateTag, AddTagToPhoto, etc. |
| 4.2.5 | Write tagging UI tests | Not Started | - | Tag input/selection |
| 4.2.6 | Implement tagging UI | Not Started | - | Tag chips, dialog |
| 4.3.1 | Write SearchViewModel tests | Not Started | - | Search state management |
| 4.3.2 | Implement SearchViewModel | Not Started | - | Debouncing, filters |
| 4.3.3 | Implement SearchScreen | Not Started | - | Search bar, results grid |
| 4.3.4 | Write filter UI tests | Not Started | - | Bottom sheet, pickers |
| 4.3.5 | Implement filter UI | Not Started | - | Date, camera, tag filters |

## Key Interfaces to Implement

### FTS5 Schema (SQLDelight)
```sql
-- PhotoFts.sq
CREATE VIRTUAL TABLE IF NOT EXISTS PhotoFts USING fts5(
    photoId UNINDEXED,
    fileName,
    tags,
    cameraModel,
    content='Photo',
    content_rowid='id'
);

-- Triggers to keep FTS in sync
CREATE TRIGGER IF NOT EXISTS photo_ai AFTER INSERT ON Photo BEGIN
    INSERT INTO PhotoFts(rowid, photoId, fileName, tags, cameraModel)
    SELECT new.id, new.id, new.fileName, '', '' FROM Photo WHERE id = new.id;
END;

CREATE TRIGGER IF NOT EXISTS photo_ad AFTER DELETE ON Photo BEGIN
    DELETE FROM PhotoFts WHERE photoId = old.id;
END;

CREATE TRIGGER IF NOT EXISTS photo_au AFTER UPDATE ON Photo BEGIN
    UPDATE PhotoFts SET fileName = new.fileName WHERE photoId = new.id;
END;
```

### Search Repository Extensions
```kotlin
interface PhotoRepository {
    // Existing methods...
    
    // New search methods
    suspend fun searchPhotos(
        query: String,
        limit: Int = 50,
        offset: Int = 0
    ): List<Photo>
    
    suspend fun filterByDate(
        startDate: Long?,
        endDate: Long?,
        limit: Int = 50,
        offset: Int = 0
    ): List<Photo>
    
    suspend fun filterByCamera(
        cameraModel: String,
        limit: Int = 50,
        offset: Int = 0
    ): List<Photo>
    
    suspend fun filterByTags(
        tagIds: List<Long>,
        limit: Int = 50,
        offset: Int = 0
    ): List<Photo>
    
    suspend fun getCameraModels(): List<String>
}
```

### TagRepository Interface
```kotlin
interface TagRepository {
    suspend fun getAllTags(): List<Tag>
    suspend fun getTagById(id: Long): Tag?
    suspend fun createTag(name: String, color: String): Result<Tag>
    suspend fun updateTag(tag: Tag): Result<Unit>
    suspend fun deleteTag(id: Long): Result<Unit>
    
    suspend fun addTagToPhoto(photoId: Long, tagId: Long): Result<Unit>
    suspend fun removeTagFromPhoto(photoId: Long, tagId: Long): Result<Unit>
    suspend fun getTagsForPhoto(photoId: Long): List<Tag>
    suspend fun getPhotosForTag(tagId: Long, limit: Int, offset: Int): List<Photo>
}
```

### Tag Use Cases
```kotlin
class GetTagsUseCase(private val repository: TagRepository)
class CreateTagUseCase(private val repository: TagRepository)
class AddTagToPhotoUseCase(private val repository: TagRepository)
class RemoveTagFromPhotoUseCase(private val repository: TagRepository)
class DeleteTagUseCase(private val repository: TagRepository)
class SearchPhotosUseCase(private val repository: PhotoRepository)
```

### Search UI State
```kotlin
sealed class SearchUiState {
    object Idle : SearchUiState()
    object Searching : SearchUiState()
    data class Results(
        val photos: List<Photo>,
        val query: String,
        val filters: SearchFilters,
        val hasMore: Boolean
    ) : SearchUiState()
    data class Error(val message: String) : SearchUiState()
}

data class SearchFilters(
    val dateRange: Pair<Long?, Long?>? = null,
    val cameraModels: List<String> = emptyList(),
    val tags: List<Long> = emptyList(),
    val sortBy: SortBy = SortBy.DATE_DESC
)
```

## Dependencies

### Existing Dependencies (Already Available)
- SQLDelight database with Tag and PhotoTagJunction tables
- PhotoRepository for photo operations
- Koin for dependency injection
- Compose for UI
- Voyager for navigation
- Material3 for UI components

### New Dependencies Needed
None - FTS5 is built into SQLite/SQLDelight.

## Success Criteria

### Functional Requirements
- ✅ Users can search photos by filename
- ✅ Users can search photos by tags
- ✅ Users can search photos by camera model
- ✅ Search results update in real-time (300ms debounce)
- ✅ Users can filter by date range
- ✅ Users can filter by camera model
- ✅ Users can filter by tags (multi-select)
- ✅ Users can create custom tags with colors
- ✅ Users can add/remove tags from photos
- ✅ Users can view all tags
- ✅ Users can delete tags
- ✅ Search is fast (< 500ms for 10,000+ photos)

### Technical Requirements
- ✅ TDD followed for all business logic (80%+ coverage)
- ✅ FTS5 properly configured and in sync
- ✅ All repository tests passing
- ✅ All use case tests passing
- ✅ All ViewModel tests passing
- ✅ UI tests for critical flows
- ✅ Search query optimization
- ✅ No performance degradation with large datasets

### UX Requirements
- ✅ Search bar with clear button
- ✅ Search suggestions (optional)
- ✅ Real-time results as user types
- ✅ Loading state during search
- ✅ Empty state for no results
- ✅ Filter button opens bottom sheet
- ✅ Filter bottom sheet with all options
- ✅ Tag creation dialog with color picker
- ✅ Tag chips display on thumbnails (optional)
- ✅ Tag management screen

## Progress Log

### November 10, 2025 - Morning
**Phase 4: Task Created** 📋

Created comprehensive task plan for Phase 4 implementation:
- Defined 3 sub-phases (4.1, 4.2, 4.3)
- Created 15 subtasks with clear descriptions
- Established TDD workflow for each component
- Documented all required interfaces and schemas
- Set success criteria and UX requirements

**Next Steps**:
1. Begin Phase 4.1.1: Design FTS5 schema
2. Phase 4.1.2: Write FTS5 setup tests (TDD)
3. Get approval before implementation

## Next Steps

### Immediate
1. **Phase 4.1.1: Design FTS5 Schema**
   - Plan PhotoFts virtual table structure
   - Design triggers for sync
   - Consider indexing strategy
   
2. **Phase 4.1.2: Write FTS5 Tests**
   - Test FTS5 table creation
   - Test FTS5 queries return correct results
   - Test triggers keep data in sync
   - Commit: `test: full-text search failing tests`
   - **Wait for approval**

### Short-term
3. **Phase 4.1.3-4.1.5: Implement Search Infrastructure**
   - Create FTS5 table and triggers
   - Implement search repository methods
   - All tests passing
   
4. **Phase 4.2: Implement Tagging System**
   - Tag repository (TDD)
   - Tag use cases (TDD)
   - Tagging UI (UI tests)

### Medium-term
5. **Phase 4.3: Implement Search UI**
   - SearchViewModel (TDD)
   - SearchScreen implementation
   - Filter UI with bottom sheet

## Notes

- Phase 4 estimated at 150,000 tokens (15% of budget)
- FTS5 is powerful but requires careful schema design
- Search performance is critical (< 500ms target)
- Tagging system enhances organization beyond albums
- This phase builds on existing photo viewing and album management
- Search results will reuse PhotoGrid component from Phase 2
