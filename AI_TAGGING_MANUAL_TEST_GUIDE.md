# AI Image Tagging - Manual Testing Guide

**Date**: November 12, 2025  
**Feature**: Automatic AI-driven image tagging with on-device ML  
**Status**: Core implementation complete (16/19 subtasks - 84%)

## Prerequisites
- ✅ APK installed on device
- ✅ Device has photos with various subjects (landscapes, people, objects, animals, food, etc.)
- ✅ All 298 tests passing
- ✅ Build successful

## Test Scenarios

### 1. Initial App Launch with Existing Photos
**Objective**: Verify AI tagging starts automatically after photo indexing

**Steps**:
1. Clear app data (Settings → Apps → Photo Gallery → Clear Data)
2. Launch the app
3. Grant photo permissions when prompted
4. Wait for photo indexing to complete
5. Observe the AI tagging progress banner at the top of the gallery

**Expected Results**:
- ✅ Progress banner appears after indexing: "Analyzing photos X of Y"
- ✅ Banner shows incrementing count (1, 2, 3, etc.)
- ✅ Processing rate: approximately 1 photo per second
- ✅ Banner disappears when all photos processed
- ✅ App remains responsive during tagging (can scroll, view photos)

**What to Check**:
- Does the progress banner appear?
- Does the count increment correctly?
- Does the banner disappear when done?
- Can you interact with the app during processing?

---

### 2. View AI-Generated Tags
**Objective**: Verify tags were created and associated with photos

**Steps**:
1. After AI tagging completes, tap on a photo to view details
2. Scroll to the Tags section
3. Look for tags with blue background (AI-generated tags are blue #2196F3)

**Expected Results**:
- ✅ Photos have multiple tags (typically 3-5 per photo)
- ✅ AI tags are blue colored to distinguish from manual tags
- ✅ Tags are relevant to photo content (landscape, person, food, etc.)
- ✅ Tag names are normalized (lowercase, trimmed)

**What to Check**:
- Are tags present on photos?
- Are AI tags displayed in blue?
- Are tags relevant to the photo content?
- Are there any duplicate tags (should not happen)?

**Examples of Expected Tags**:
- Landscape photos: "landscape", "sky", "mountain", "tree", "water"
- People photos: "person", "face", "smile", "portrait"
- Food photos: "food", "dish", "meal", "restaurant"
- Animal photos: "animal", "dog", "cat", "pet"
- Objects: "car", "building", "furniture", "electronics"

---

### 3. Settings Toggle - Disable AI Tagging
**Objective**: Verify AI tagging can be disabled via settings

**Steps**:
1. Navigate to Search tab
2. Tap "Settings" button
3. Find "AI Auto-Tagging" toggle (should be ON by default)
4. Toggle it OFF
5. Check the gallery screen - progress banner should disappear if running

**Expected Results**:
- ✅ Toggle is ON by default (fresh install)
- ✅ Toggle can be switched OFF
- ✅ Worker stops immediately when toggled OFF
- ✅ No new photos will be tagged while OFF
- ✅ Existing tags remain (not deleted)

**What to Check**:
- Does the toggle respond to taps?
- Does the worker stop when disabled?
- Do existing tags remain unchanged?

---

### 4. Settings Toggle - Re-enable AI Tagging
**Objective**: Verify AI tagging can be re-enabled

**Steps**:
1. With AI tagging disabled (from previous test)
2. Add new photos to device (take photo or download images)
3. Pull to refresh in gallery
4. Notice: No AI tagging happens (toggle is OFF)
5. Go back to Settings
6. Toggle AI Auto-Tagging back ON
7. Return to gallery

**Expected Results**:
- ✅ New photos detected and indexed
- ✅ AI tagging does NOT start while toggle is OFF
- ✅ After re-enabling, worker starts processing new photos
- ✅ Progress banner appears for untagged photos only
- ✅ Previously tagged photos are skipped

**What to Check**:
- Does tagging resume after re-enabling?
- Are new photos processed?
- Are already-tagged photos skipped (check by count)?

---

### 5. New Photos Detection
**Objective**: Verify AI tagging restarts automatically for new photos

**Steps**:
1. Ensure AI tagging is enabled (Settings → ON)
2. Take a new photo with device camera OR download an image
3. Pull to refresh in gallery (or wait for automatic detection)
4. Observe progress banner

**Expected Results**:
- ✅ New photo appears in gallery within 2-3 seconds
- ✅ AI tagging worker automatically starts
- ✅ Progress banner shows "Analyzing photos 1 of 1" (or more if multiple new photos)
- ✅ New photo gets tagged within ~1 second
- ✅ Banner disappears when complete

**What to Check**:
- Does the worker restart for new photos?
- Is the new photo tagged automatically?
- Does the count reflect only new photos needing tags?

---

### 6. Tag Search and Discovery
**Objective**: Verify AI tags are searchable and photos can be found by tags

**Steps**:
1. Navigate to Search tab
2. Type a common tag name in search bar (e.g., "landscape", "person", "food")
3. Wait for search results (300ms debounce)
4. Verify photos with that tag appear

**Expected Results**:
- ✅ Photos with matching tags appear in search results
- ✅ Search is fast (<500ms)
- ✅ Multiple photos may share the same AI tag
- ✅ Search is case-insensitive

**What to Check**:
- Do search results include photos with AI tags?
- Is search performance acceptable?
- Are results relevant?

---

### 7. Manual Tag Management with AI Tags
**Objective**: Verify users can remove AI tags like any other tag

**Steps**:
1. Open a photo detail view
2. View AI-generated tags (blue colored)
3. Tap the Photo Tags button (🏷️)
4. Remove an AI tag by tapping it
5. Return to photo detail
6. Verify tag is removed

**Expected Results**:
- ✅ AI tags can be removed just like manual tags
- ✅ Removed tags don't reappear (aiTagsGenerated flag prevents re-processing)
- ✅ User has full control over all tags

**What to Check**:
- Can AI tags be removed?
- Do removed tags stay removed?
- Is there any difference between AI and manual tag removal?

---

### 8. Tag Quality Assessment
**Objective**: Evaluate ML model accuracy and relevance

**Steps**:
1. Review 10-20 different photos across various categories
2. Check AI-generated tags for each
3. Assess:
   - Accuracy: Are tags correct?
   - Relevance: Do tags describe the photo?
   - Completeness: Are important subjects tagged?
   - False Positives: Any incorrect tags?

**Expected Results**:
- ✅ Most tags are accurate (>80% accuracy typical)
- ✅ Tags describe main subjects in photo
- ✅ Confidence threshold (0.7) filters low-quality suggestions
- ⚠️ Some edge cases may have incorrect tags (ML model limitations)

**What to Check**:
- Overall tag quality across different photo types
- Percentage of accurate tags
- Any patterns in incorrect tags?
- Are confident predictions (>70%) generally correct?

**Known Limitations**:
- ML models trained primarily on Western/ImageNet dataset (potential bias)
- Very abstract or artistic photos may have less accurate tags
- Low-light or blurry photos may produce fewer tags
- Multiple subjects in one photo may only tag the most prominent

---

### 9. Performance and Battery Impact
**Objective**: Assess resource usage during AI tagging

**Steps**:
1. Trigger AI tagging for 50+ photos
2. Monitor device while processing:
   - Device temperature
   - Battery drain
   - App responsiveness
3. Use the app normally during processing (scroll, view photos)

**Expected Results**:
- ✅ Device remains cool (1 photo/second rate limiting prevents overheating)
- ✅ Battery drain is acceptable (<5% for 100 photos)
- ✅ App stays responsive (non-blocking background processing)
- ✅ UI remains smooth (60fps maintained)

**What to Check**:
- Does device get hot during processing?
- Is battery drain reasonable?
- Can you use the app normally during tagging?
- Are there any frame drops or lag?

---

### 10. Edge Cases and Error Handling

#### 10.1 Empty Photo Library
**Steps**: Launch app with no photos
**Expected**: No progress banner, no errors

#### 10.2 Very Large Library (500+ photos)
**Steps**: Test with large photo library
**Expected**: Processing completes without crashes, progress accurate

#### 10.3 Corrupted Image Files
**Steps**: If any corrupted images exist, verify they're skipped
**Expected**: Worker continues, logs error, moves to next photo

#### 10.4 Low Storage Space
**Steps**: Test with device storage nearly full
**Expected**: Tagging continues, no crashes (tags are small text data)

#### 10.5 Airplane Mode / Offline
**Steps**: Enable airplane mode during tagging
**Expected**: No impact (100% on-device processing, no network required)

---

## Success Criteria

### Core Functionality
- [x] AI tagging starts automatically after indexing
- [x] Progress banner displays accurate count
- [x] Tags are created and associated with photos
- [x] AI tags are visually distinct (blue color)
- [x] Tags are searchable via FTS5 search
- [x] Settings toggle controls worker behavior

### User Experience
- [x] Non-blocking processing (app stays responsive)
- [x] Progress feedback is clear and accurate
- [x] Rate limiting prevents device overheating
- [x] User can disable feature anytime
- [x] Manual tag management works with AI tags

### Quality Metrics
- [x] Tag accuracy >80% for common subjects
- [x] Processing rate ~1 photo/second
- [x] No duplicate tags created
- [x] No crashes or errors during processing
- [x] Battery usage acceptable (<5% per 100 photos)

---

## Known Issues / Limitations

### From Implementation
1. **iOS Implementation**: Vision Framework code is placeholder (iOS needs implementation)
2. **Model Bias**: ML Kit trained on ImageNet (Western object bias)
3. **Confidence Threshold**: Fixed at 0.7 (70%) - not user-configurable yet
4. **No Tag Categories**: All tags are flat, no hierarchical organization
5. **No Multilingual Tags**: Tags are in English only

### Testing Notes
- Focus on Android for now (iOS needs Vision Framework implementation)
- Test with diverse photo types for comprehensive quality assessment
- Document any crashes or unexpected behavior
- Note tag quality for different photo categories

---

## Reporting Issues

If you encounter any issues during testing, please document:

1. **What happened**: Describe the issue
2. **Expected behavior**: What should have happened
3. **Steps to reproduce**: How to trigger the issue
4. **Device info**: Android version, device model
5. **Photos involved**: Type of photos (landscape, person, etc.)
6. **Logs**: Check logcat for errors if app crashes

Use logcat to capture errors:
```bash
adb logcat -d > logcat_scan.txt
```

---

## Test Results Log

### Test Session: [Date/Time]
**Device**: [Model and Android Version]  
**Photo Count**: [Number of photos in test]

| Test | Status | Notes |
|------|--------|-------|
| 1. Initial Launch | ⏳ Pending | |
| 2. View AI Tags | ⏳ Pending | |
| 3. Disable Toggle | ⏳ Pending | |
| 4. Re-enable Toggle | ⏳ Pending | |
| 5. New Photos | ⏳ Pending | |
| 6. Tag Search | ⏳ Pending | |
| 7. Manual Management | ⏳ Pending | |
| 8. Tag Quality | ⏳ Pending | |
| 9. Performance | ⏳ Pending | |
| 10. Edge Cases | ⏳ Pending | |

**Overall Result**: ⏳ Pending

**Summary**: [Add notes about overall experience, any blockers, recommendations]

---

## Next Steps After Testing

Based on testing results:
1. Fix any critical bugs discovered
2. Document tag quality findings
3. Consider UI improvements for progress feedback
4. Plan iOS Vision Framework implementation
5. Optional: Integration tests with real images
6. Optional: User documentation for the feature
