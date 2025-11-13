# Background Geolocation Worker

## Overview
Automatic background worker that updates geolocation data (location names) for photos that have GPS coordinates but missing location names.

## Problem
Previously, location names were only fetched when:
1. User views photo details screen (lazy loading)
2. User manually triggers the action

This meant photos could sit in the database with GPS coordinates but no human-readable location name until the user happened to view that specific photo.

## Solution
Implemented a background worker that automatically:
1. Starts on app startup (if photos are already indexed)
2. Starts after initial photo indexing
3. Starts when new photos are detected by PhotoLibraryObserver
4. Processes photos in batches to respect API rate limits
5. Updates location names asynchronously without blocking the UI

## Implementation Details

### Key Components

#### 1. GeolocationWorker Service
```kotlin
class GeolocationWorker(
    private val photoRepository: PhotoRepository,
    private val exifExtractor: IExifExtractor
)
```

**Features**:
- Batch processing (10 photos per batch)
- Rate limiting (1.1 second delay between requests to respect Nominatim API limits)
- Progress tracking via StateFlow
- Can be started/stopped as needed
- Cancellable (stops cleanly when ViewModel is cleared)

**Progress States**:
- `Idle`: No work in progress
- `Started`: Worker has begun
- `Processing(current, total)`: Currently processing photo N of M
- `Completed(updated)`: Finished processing, X photos updated
- `Error(message)`: Error occurred during processing

#### 2. Database Query
Added new SQL query in `PhotoMetadata.sq`:
```sql
getPhotosNeedingGeolocation:
SELECT Photo.* FROM Photo
INNER JOIN PhotoMetadata ON Photo.id = PhotoMetadata.photoId
WHERE PhotoMetadata.latitude IS NOT NULL 
  AND PhotoMetadata.longitude IS NOT NULL
  AND PhotoMetadata.locationName IS NULL
ORDER BY Photo.dateTaken DESC
LIMIT :limit;
```

#### 3. Repository Method
Extended `PhotoRepository` interface:
```kotlin
suspend fun getPhotosNeedingGeolocation(limit: Int = 50): List<Photo>
```

#### 4. Integration with PhotoGalleryViewModel
Worker is started in three scenarios:

```kotlin
// Scenario 1: On app startup (if photos already indexed)
if (photoCount > 0) {
    isIndexed = true
    loadPhotos()
    geolocationWorker.start(viewModelScope)
}

// Scenario 2: After initial indexing
if (result.isSuccess) {
    isIndexed = true
    loadPhotos()
    geolocationWorker.start(viewModelScope)
}

// Scenario 3: When new photos detected
private suspend fun reindexAndRefresh() {
    // ... after successful re-indexing ...
    geolocationWorker.start(viewModelScope)
}
```

Worker is stopped when ViewModel is cleared:
```kotlin
override fun onCleared() {
    super.onCleared()
    photoLibraryObserver.stopObserving()
    geolocationWorker.stop()
}
```

### Workflow

```
[App Starts]
    ↓
[Check if photos indexed]
    ↓
[Load photos] → [Start GeolocationWorker]
    ↓
[Worker queries photos with GPS but no locationName]
    ↓
[Process in batches of 10]
    ↓
[For each photo]
    ├─ Get metadata from database
    ├─ Extract location name (Nominatim API)
    ├─ Update metadata in database
    └─ Wait 1.1 seconds (rate limiting)
    ↓
[Continue until no more photos need processing]
    ↓
[Worker completes]

[New photos added to device]
    ↓
[PhotoLibraryObserver detects change]
    ↓
[After 2-second debounce]
    ↓
[Re-index photos]
    ↓
[Restart GeolocationWorker]
```

## Rate Limiting

Worker respects Nominatim API rate limits:
- **Delay**: 1.1 seconds between requests
- **Batch size**: 10 photos per batch
- **Continuous**: Processes all photos in queue

## Performance Characteristics

- **Non-blocking**: Runs in background coroutine scope
- **Memory efficient**: Processes in small batches
- **Network efficient**: Only fetches when needed (no duplicates)
- **Battery friendly**: Pauses between requests
- **Cancellable**: Can be stopped at any time

## User Experience

- **Invisible to user**: Works silently in the background
- **Progressive enhancement**: Location names appear gradually
- **No UI disruption**: Doesn't block navigation or interactions
- **Automatic**: No manual action required
- **Smart timing**: Runs after indexing, not during

## Testing

Updated `PhotoGalleryViewModelTest.kt` with:
- Mock `GeolocationWorker` for testing
- Mock `IExifExtractor` that returns null location names
- Verification that worker is started in correct scenarios

All 278 tests passing (no regressions).

## Dependencies

- **PhotoRepository**: For database queries
- **IExifExtractor**: For extracting location names
- **Coroutines**: For background execution
- **StateFlow**: For progress tracking

## Files Added/Modified

### Added:
- `GeolocationWorker.kt` - Background worker service
- `BACKGROUND_GEOLOCATION_WORKER.md` - This documentation

### Modified:
- `PhotoMetadata.sq` - Added `getPhotosNeedingGeolocation` query
- `PhotoRepository.kt` - Added interface method
- `PhotoRepositoryImpl.kt` - Implemented query method
- `PhotoGalleryViewModel.kt` - Integrated worker lifecycle
- `KoinModules.kt` - Registered worker in DI
- `PhotoGalleryViewModelTest.kt` - Added worker mocks

## Future Enhancements

Possible improvements:
1. **User preference**: Allow users to disable background updates
2. **Wi-Fi only**: Option to only fetch when on Wi-Fi
3. **Progress indicator**: Optional UI to show background progress
4. **Retry logic**: Retry failed requests after delay
5. **Prioritization**: Process recently taken photos first
6. **Throttling**: Adaptive rate limiting based on API response

---

**Date**: November 12, 2025
**Status**: Implemented and tested
**Related**: See `ASYNC_GEOLOCATION.md` and `GEOLOCATION_OPTIMIZATION.md` for the lazy loading implementation
