# Manual Testing Guide - KMP Photo Gallery App

**Date**: November 10, 2025  
**Version**: Phase 6 Complete (Sharing Features)  
**Build Command**: `.\gradlew.bat composeApp:assembleDebug`

---

## Prerequisites

### Build the App
```bash
# Clean build (if needed)
.\gradlew.bat clean

# Build debug APK
.\gradlew.bat composeApp:assembleDebug

# APK location
# composeApp\build\outputs\apk\debug\composeApp-debug.apk
```

### Install on Device/Emulator
```bash
# Using ADB
adb install composeApp\build\outputs\apk\debug\composeApp-debug.apk

# Or drag & drop APK to emulator
```

### Test Data Setup
The app will scan device storage on first launch. For best testing:
1. Ensure device has some photos (at least 10-20)
2. Photos should be in different formats (JPG, PNG, HEIC if iOS)
3. Have some edited photos ready for comparison

---

## Phase 1: Foundation & Navigation

### ✅ Test: App Launch
- [ ] App launches without crashes
- [ ] Main screen appears with TabBar at bottom
- [ ] Three tabs visible: Gallery, Albums, Search
- [ ] Gallery tab selected by default

### ✅ Test: Tab Navigation
- [ ] Tap Albums tab → Albums screen appears
- [ ] Tap Search tab → Search screen appears
- [ ] Tap Gallery tab → Returns to gallery
- [ ] Tab indicator shows current tab

---

## Phase 2: Core Viewing Features

### ✅ Test: Photo Discovery & Indexing
**First Launch**
- [ ] Permission dialog appears
- [ ] Grant permission → photos load
- [ ] Deny permission → error message displayed
- [ ] Pull to refresh triggers re-scan

**Performance**
- [ ] Large galleries (1000+ photos) load smoothly
- [ ] No lag during initial index
- [ ] Progress indicator during load

### ✅ Test: Grid View
**Layout**
- [ ] Photos display in grid (default 3 columns)
- [ ] Thumbnails load progressively
- [ ] Smooth scrolling (60fps target)
- [ ] Pull-to-refresh works

**Customization**
- [ ] Tap FAB (⚙️ icon) → Sort menu appears
- [ ] Change columns (2-5) → Grid adjusts immediately
- [ ] Change sort order → Photos reorder
- [ ] Settings persist across app restarts

### ✅ Test: List View
- [ ] Tap view toggle (⋮⋮ icon) → Switch to list
- [ ] Photos show with metadata (date, size)
- [ ] Thumbnails larger than grid
- [ ] Toggle back to grid works

### ✅ Test: Photo Detail View
**Navigation**
- [ ] Tap photo in grid → Detail screen opens
- [ ] Smooth transition animation
- [ ] Back button returns to grid

**Zoom & Pan**
- [ ] Pinch to zoom (1x to 5x)
- [ ] Pan photo when zoomed in
- [ ] Pan bounded (doesn't go off-screen)
- [ ] Zoom out resets pan position

**Toolbar**
- [ ] Back button (←) works
- [ ] Edit button (✏️) present
- [ ] Share button (📤) present
- [ ] Tags button (🏷️) present

---

## Phase 3: Organization Features (Albums)

### ✅ Test: Album List
- [ ] Albums tab shows list of albums
- [ ] Each album shows: name, cover photo, count
- [ ] "Create Album" FAB visible
- [ ] Empty state shown when no albums

### ✅ Test: Create Album
- [ ] Tap FAB → Create dialog appears
- [ ] Enter album name → Create button enabled
- [ ] Empty name → Create button disabled
- [ ] Create → Album appears in list
- [ ] Cancel → Dialog dismisses, no album created

### ✅ Test: Album Detail
- [ ] Tap album → Detail screen opens
- [ ] Photos in album displayed in grid
- [ ] Album name in TopBar
- [ ] Menu button (⋮) in TopBar
- [ ] Add Photos FAB (+) visible

### ✅ Test: Add Photos to Album
- [ ] Tap + FAB → Photo selection screen
- [ ] All photos shown with checkboxes
- [ ] Tap photos → Check/uncheck selection
- [ ] "Select All" button works
- [ ] "Clear Selection" button works
- [ ] Confirm → Photos added to album
- [ ] Back → Selection cancelled

### ✅ Test: Remove Photos from Album
- [ ] Long-press photo → Context menu appears
- [ ] "Remove from Album" option shown
- [ ] Confirm → Photo removed
- [ ] Photo still in gallery (not deleted)

### ✅ Test: Album Cover
- [ ] Long-press photo → "Set as Cover" option
- [ ] Select → Album cover updates in list
- [ ] Menu → "Clear Cover Photo" works
- [ ] Default cover shown when cleared

### ✅ Test: Delete Album
- [ ] Menu → "Delete Album" option
- [ ] Confirmation dialog appears
- [ ] Delete → Album removed from list
- [ ] Photos remain in gallery
- [ ] Cancel → Album not deleted

---

## Phase 4: Search & Metadata

### ✅ Test: Full-Text Search
**Search Bar**
- [ ] Go to **Search tab** at bottom
- [ ] Tap "Search Photos" button
- [ ] Search screen appears with search bar
- [ ] Tap search field → Keyboard appears
- [ ] Type query → Results update (300ms debounce)
- [ ] Clear button (X) clears search
- [ ] Empty query shows idle state

**Search Results**
- [ ] **Filename search** works (e.g., "IMG_", "photo")
- [ ] **Tag search** works (search for tag names you created - e.g., "Vacation", "Family")
- [ ] Results display in 3-column grid
- [ ] Tap photo → Detail view opens
- [ ] No results → Empty state shown

**Search Capabilities**
- [ ] Searches photo filenames (e.g., "IMG_1234.jpg")
- [ ] Searches tag names (e.g., "Vacation", "Family", "Nature")
- [ ] Photos tagged with matching tags appear in results
- [ ] Case-insensitive search (e.g., "vacation" finds "Vacation")
- [ ] Partial match supported (e.g., "vac" finds "Vacation")

**Performance**
- [ ] Rapid typing cancels earlier searches
- [ ] Results appear within 500ms
- [ ] Smooth scrolling in results

### ✅ Test: Tag Management

**UPDATED**: You can now create tags directly while tagging photos! ⭐

**Method 1: Create Tags While Tagging** (NEW & RECOMMENDED!)
- [ ] Navigate to any photo (Gallery → tap photo)
- [ ] Tap 🏷️ button (top-right corner)
- [ ] Photo tagging screen appears
- [ ] Tap **+ FAB** (Floating Action Button at bottom-right)
- [ ] "Create New Tag" dialog appears
- [ ] Enter tag name (e.g., "Vacation", "Family", "Nature")
- [ ] Select color from 16 color options (tap color circle)
- [ ] Tap "Create" → Tag is created AND automatically added to the current photo! ✨
- [ ] New tag appears in "Current Tags" section
- [ ] Create more tags as needed

**Method 2: Bulk Create Tags** (Search tab)
- [ ] Go to **Search tab** at bottom
- [ ] Tap "Manage Tags" button
- [ ] Tap + FAB (Floating Action Button)
- [ ] Create tag dialog appears
- [ ] Enter tag name and select color
- [ ] Tap "Create" → Tag appears in list
- [ ] **Create multiple tags for testing**

**Add/Remove Tags from Photos**
- [ ] Navigate to any photo (Gallery → tap photo)
- [ ] In photo detail view, tap 🏷️ button (top-right corner)
- [ ] Photo tagging screen shows:
  - Photo preview at top
  - **+ FAB** for creating new tags (bottom-right)
  - "Current Tags" section (tags on this photo)
  - "Available Tags" section (other tags you created)
- [ ] Tap a tag in "Available Tags" → moves to "Current Tags"
- [ ] Tap a tag in "Current Tags" → removes from photo
- [ ] Visual checkmark shows selected state
- [ ] Back button → Changes automatically saved

**View Tagged Photos**
- [ ] Photo detail shows applied tags (if you tagged it)
- [ ] Tag colors display correctly
- [ ] Multiple tags can be added to one photo

**Delete Tags** (Search tab → Manage Tags)
- [ ] Search tab → "Manage Tags"
- [ ] Tap trash icon on any tag
- [ ] Tag removed from all photos
- [ ] Tag deleted from list

---

## Phase 5: Editing Features

### ✅ Test: Photo Editor Launch
- [ ] Photo detail → Tap ✏️ Edit button
- [ ] Editor screen opens
- [ ] Photo preview displayed
- [ ] Tool tabs at bottom (4 tools)
- [ ] Action buttons in TopBar (5 buttons)

### ✅ Test: Rotate Tool
- [ ] Select Rotate tab (🔄)
- [ ] Three buttons shown: 90°, 180°, 270°
- [ ] Tap 90° → Photo rotates clockwise
- [ ] Tap 180° → Photo rotates 180°
- [ ] Tap 270° → Photo rotates counter-clockwise
- [ ] Preview updates immediately

### ✅ Test: Adjustment Tool
- [ ] Select Adjust tab (⚙️)
- [ ] Three sliders shown:
  - Brightness (-100 to +100)
  - Contrast (-100 to +100)
  - Saturation (-100 to +100)
- [ ] Move slider → Preview updates in real-time
- [ ] Values display on slider
- [ ] Reset to 0 works

### ✅ Test: Filter Tool
- [ ] Select Filter tab (🎨)
- [ ] Five filter buttons shown:
  - Grayscale
  - Sepia
  - Vintage
  - Cool
  - Warm
- [ ] Tap filter → Preview updates
- [ ] Filters apply correctly
- [ ] Selected filter highlighted

### ✅ Test: Crop Tool (Placeholder)
- [ ] Select Crop tab (✂️)
- [ ] Placeholder message shown
- [ ] (Full crop implementation pending)

### ✅ Test: Undo/Redo
- [ ] Apply operation → Undo enabled
- [ ] Tap ↶ Undo → Last operation reverted
- [ ] Preview updates
- [ ] Tap ↷ Redo → Operation reapplied
- [ ] Multiple undo/redo works
- [ ] Buttons disabled when no history

### ✅ Test: Reset
- [ ] Apply multiple operations
- [ ] Tap ↻ Reset → All operations cleared
- [ ] Preview returns to original
- [ ] Undo/redo history cleared

### ✅ Test: Save Operations
**Save Dialog**
- [ ] Tap ✓ Save → Dialog appears
- [ ] Two options shown:
  - "Save as New" (primary)
  - "Replace Original" (warning color)
- [ ] Quality slider (50-100%)
- [ ] Default quality 90%

**Save as New**
- [ ] Select "Save as New"
- [ ] Image saved with "_edited" suffix
- [ ] New photo appears in gallery
- [ ] Original unchanged
- [ ] Database updated
- [ ] Returns to gallery

**Replace Original**
- [ ] Select "Replace Original"
- [ ] Warning message shown
- [ ] Confirm → Original overwritten
- [ ] File timestamp updated
- [ ] Database updated
- [ ] Returns to gallery

**Error Handling**
- [ ] No changes → Save button does nothing
- [ ] Save fails → Error message shown
- [ ] Cancel → Returns without saving

---

## Phase 6: Sharing Features ⭐ NEW!

### ✅ Test: Single Photo Share
**Share Button**
- [ ] Photo detail → Share button visible (📤)
- [ ] Button positioned between Edit and Tags
- [ ] Button enabled for all photos

**Share Dialog**
- [ ] Tap Share → Native share dialog appears
- [ ] Photo attachment shown
- [ ] App list populated (WhatsApp, Email, etc.)
- [ ] Select app → Photo shares successfully

**Platform Behavior**
- [ ] **Android**: Intent chooser appears
- [ ] **Android**: FileProvider works (no URI errors)
- [ ] **iOS**: UIActivityViewController appears
- [ ] Both platforms: Share completes

### ✅ Test: Album Share
**Share Menu**
- [ ] Album detail → Tap ⋮ menu
- [ ] "Share Album" option at top
- [ ] Option enabled when album has photos
- [ ] Option disabled when album empty

**Bulk Share**
- [ ] Select "Share Album"
- [ ] Native share dialog with multiple photos
- [ ] All photos in album included
- [ ] Select app → All photos share
- [ ] Large albums (50+ photos) handled

**Performance**
- [ ] No lag preparing share
- [ ] Memory usage reasonable
- [ ] No crashes with large batches

---

## Critical Path Testing

### 🎯 Happy Path: View & Share Photo
1. Launch app → Grant permissions
2. Photos load in gallery
3. Tap photo → Detail view
4. Tap Share → Share dialog
5. Select WhatsApp → Photo sent
6. ✅ Success!

### 🎯 Happy Path: Create Album & Share
1. Albums tab → Create album
2. Add photos from selection
3. Album created with photos
4. Menu → Share Album
5. Select Email → Album photos attached
6. ✅ Success!

### 🎯 Happy Path: Edit & Share Photo
1. Photo detail → Edit button
2. Apply filters and adjustments
3. Save as New (90% quality)
4. New photo in gallery
5. Share edited photo
6. ✅ Success!

---

## Performance Testing

### Memory Usage
- [ ] Launch app → Monitor memory
- [ ] Scroll 1000+ photos → No leaks
- [ ] Edit large photo (10MB) → No OOM
- [ ] Share 50 photos → Memory recovers
- [ ] Extended usage (30min) → Stable

### Responsiveness
- [ ] App startup < 2 seconds
- [ ] Gallery scroll 60fps
- [ ] Search results < 500ms
- [ ] Photo detail opens < 200ms
- [ ] Edit preview < 200ms per operation
- [ ] Save completes < 2 seconds

### Battery Usage
- [ ] Background app → No battery drain
- [ ] Normal usage → Reasonable consumption
- [ ] No wake locks or excessive CPU

---

## Edge Cases & Error Handling

### Permission Handling
- [ ] Deny permission → Error message + retry
- [ ] Revoke permission → App handles gracefully
- [ ] Re-grant permission → Photos reload

### Offline/Low Storage
- [ ] No photos → Empty state shown
- [ ] Low storage → Warning on save
- [ ] Full storage → Save fails gracefully

### Corrupted Data
- [ ] Corrupted photo → Skip or show error
- [ ] Invalid EXIF → App doesn't crash
- [ ] Missing file → Remove from gallery

### Large Files
- [ ] 20MB+ photo → Loads without crash
- [ ] 4K+ resolution → Scales correctly
- [ ] RAW files → Handle or show unsupported

---

## Platform-Specific Testing

### Android Only
- [ ] Material You dynamic colors (Android 12+)
- [ ] File provider sharing works
- [ ] Back button navigation correct
- [ ] System share sheet appears
- [ ] Storage permissions (Android 13+)

### iOS Only
- [ ] iOS design language respected
- [ ] UIActivityViewController works
- [ ] Photo library permissions
- [ ] Swipe gestures natural
- [ ] Safe area handling

---

## Regression Testing

After each change, verify:
- [ ] All 290 unit tests passing
- [ ] Build completes without errors
- [ ] No new warnings introduced
- [ ] Previous features still work
- [ ] Performance not degraded

---

## Known Issues / Limitations

### Current Limitations
1. **Crop Tool**: Placeholder only, full implementation pending
2. **iOS**: CoreImage implementation placeholder
3. **Multi-select Share**: Not implemented (skipped for MVP)
4. **Filter Count**: Only 5 filters (more can be added)
5. **EXIF Editing**: Read-only, no editing capability

### Future Enhancements
- Advanced crop with aspect ratios
- More filters and presets
- Batch editing
- Cloud sync
- Print functionality
- Social media direct upload

---

## Bug Reporting Template

When you find issues, report with:

```
**Bug Title**: [Short description]

**Steps to Reproduce**:
1. Step one
2. Step two
3. ...

**Expected Result**:
What should happen

**Actual Result**:
What actually happened

**Environment**:
- Device: [Pixel 6, iPhone 14, etc.]
- OS Version: [Android 14, iOS 17, etc.]
- App Build: Phase 6 Complete

**Screenshots/Logs**:
[Attach if available]

**Severity**:
- [ ] Critical (Crash/Data loss)
- [ ] High (Feature broken)
- [ ] Medium (Degraded UX)
- [ ] Low (Cosmetic)
```

---

## Testing Checklist Summary

**Phase 1** - Foundation: ✅ Navigation working  
**Phase 2** - Viewing: ✅ Grid, List, Detail, Zoom  
**Phase 3** - Albums: ✅ Create, Add, Remove, Delete  
**Phase 4** - Search: ✅ Full-text, Tags  
**Phase 5** - Editing: ✅ Rotate, Adjust, Filter, Save  
**Phase 6** - Sharing: ⭐ Single photo, Album batch  

---

## Next Steps After Testing

1. **Document Issues**: Create list of bugs found
2. **Prioritize Fixes**: Critical → High → Medium → Low
3. **Phase 7 Planning**: Performance optimization, polish
4. **Production Readiness**: Security audit, final testing

---

**Happy Testing! 🧪**

Report any issues you find and we'll address them in Phase 7!
