# Geolocation Performance Optimization

## Problem
The app was extremely slow during initial media scanning at startup because it performed reverse geocoding (converting GPS coordinates to location names) for EVERY photo with GPS data. This involves network calls to:
1. Android Geocoder API
2. Nominatim API (as fallback)

With 177+ photos, this created a bottleneck due to rate limiting (1 request/second for Nominatim).

## Solution
Implemented **lazy/on-demand geolocation** - defer reverse geocoding until the user views a photo's details.

### Changes Made

#### 1. Modified `ExifExtractor.android.kt`
- Added `includeLocationName` parameter to `extractMetadata()`
- Default behavior: Skip reverse geocoding during bulk operations
- Added new interface method: `extractLocationName(latitude, longitude)` for on-demand geocoding
- Logs now show: `⊘ Skipping reverse geocoding (includeLocationName=false)`

```kotlin
// Fast path (startup scan) - GPS coords only, no geocoding
val exifData = exifExtractor.extractMetadata(photo.path)  // locationName = null

// Slow path (detail view) - fetch location name when needed
val locationName = exifExtractor.extractLocationName(lat, lon)
```

#### 2. Modified `PhotoMetadataViewModel.kt`
- Added `IExifExtractor` dependency
- Lazy loading logic: Check if GPS exists but locationName is missing
- Fetch location name on-demand when viewing photo details
- Update database with the fetched location name (cached for future views)

```kotlin
// If we have GPS coordinates but no location name, fetch it now
if (exifData != null && 
    exifData.latitude != null && 
    exifData.longitude != null && 
    locationName == null) {
    
    locationName = exifExtractor.extractLocationName(lat, lon)
    photoRepository.insertPhotoMetadata(exifData.copy(locationName = locationName))
}
```

#### 3. Updated `IExifExtractor.kt` Interface
- Added `extractLocationName(latitude, longitude)` method
- Implemented in both Android and iOS versions

#### 4. Updated DI (`KoinModules.kt`)
- Added `IExifExtractor` to `PhotoMetadataViewModel` factory

### Files Modified
1. `composeApp/src/androidMain/kotlin/com/photogallery/platform/ExifExtractor.android.kt`
2. `composeApp/src/iosMain/kotlin/com/photogallery/platform/ExifExtractor.ios.kt`
3. `composeApp/src/commonMain/kotlin/com/photogallery/platform/IExifExtractor.kt`
4. `composeApp/src/commonMain/kotlin/com/photogallery/presentation/metadata/PhotoMetadataViewModel.kt`
5. `composeApp/src/commonMain/kotlin/com/photogallery/di/KoinModules.kt`

## Benefits

### Performance
- **Startup scan**: ~10-100x faster (no network calls, just EXIF reading)
- **Photo detail view**: Location name fetches only when user views the photo
- **Database caching**: Location name fetched once and cached forever

### User Experience
- App becomes usable immediately after scan
- Location names appear progressively as users browse photos
- No rate limiting issues during scan

### Resource Usage
- Reduced network traffic during startup
- Respects Nominatim API rate limits (1 req/sec)
- Battery friendly (fewer network operations)

## Testing
1. **Clean install**: Delete app data, reinstall
2. **Scan photos**: App should scan quickly without geocoding delay
3. **View photo details**: First view will fetch location name (slight delay)
4. **View again**: Subsequent views show cached location name instantly

## Logs to Watch
```
EXIF: ⊘ Skipping reverse geocoding (includeLocationName=false)  # Startup
PhotoMetadata: GPS found but no location name, fetching now...   # Detail view
PhotoMetadata: Updating database with location name: Liverpool   # Cache update
```

## Future Enhancements
- Background job to pre-fetch location names after startup
- Batch geocoding with retry logic
- User preference to disable geocoding altogether
- iOS CLGeocoder implementation (currently placeholder)
