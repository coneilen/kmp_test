# [TASK007] - Fix EXIF GPS Parsing

**Status:** Pending
**Added:** 2025-11-11
**Updated:** 2025-11-11

## Original Request
The metadata exif reader is failing to find valid exif gps data in our images. I know my images have exif gps data, I can view it in other apps. I have even adb pulled an image back to my windows machine and can see the exif gps data there. Please investigate our implementation of the exif parser and fix.

## Thought Process
The user is reporting that GPS data is not being extracted from images, even though it is present. This suggests a problem in the `ExifExtractor` implementation, specifically how it handles GPS tags. The `ExifInterace` library is being used, but the `latLong` property is returning null. This could be due to a few reasons:
1. The library is not correctly parsing the GPS data from the image.
2. The library requires specific tags to be present that are missing from the images.
3. The library has a bug.

I will investigate the Android implementation of `ExifExtractor` to see how it uses `ExifInterface`. I will focus on how the GPS tags are read and converted. It's possible that the `latLong` property is not reliable and that I need to manually read the individual GPS tags (latitude, longitude, and their references) and perform the conversion to decimal degrees myself.

## Implementation Plan
- [ ] Read the common and Android-specific `ExifExtractor` files to understand the current implementation.
- [ ] Analyze the Android implementation for potential issues, focusing on how GPS tags are read and parsed.
- [ ] Modify `ExifExtractor.android.kt` to correctly read and parse the GPS data. This will likely involve manually reading the latitude, longitude, and reference tags and performing the conversion to decimal degrees.
- [ ] Run tests to ensure that no existing functionality has been broken.
- [ ] Update this task file with the progress and the details of the fix.

## Progress Tracking

**Overall Status:** Not Started - 0%

### Subtasks
| ID | Description | Status | Updated | Notes |
|----|-------------|--------|---------|-------|
| 1.1 | Read ExifExtractor files | Not Started | 2025-11-11 | |
| 1.2 | Analyze Android EXIF Implementation | Not Started | 2025-11-11 | |
| 1.3 | Implement Fix for GPS Parsing | Not Started | 2025-11-11 | |
| 1.4 | Run Tests to Verify Fix | Not Started | 2025-11-11 | |
| 1.5 | Update Task File | Not Started | 2025-11-11 | |

## Progress Log
### 2025-11-11
- Created task file.
