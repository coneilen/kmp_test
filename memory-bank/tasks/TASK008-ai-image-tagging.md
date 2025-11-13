# [TASK008] - Implement AI-Driven Image Tagging

**Status:** Pending  
**Added:** November 12, 2025  
**Updated:** November 12, 2025

## Original Request
User requested: "I would like you to investigate a way for us to have AI driven tagging of images in the app. I would like us to add helpful tags that describe the image"

## Thought Process

### Problem Analysis
The app currently has a manual tagging system (Phase 4.2 complete) where users create and assign tags. This works but requires significant user effort. AI-driven automatic tagging would:
- Save users time
- Improve photo organization
- Make photos more searchable
- Enhance overall user experience

### Research Phase (Completed)
Investigated 4 major approaches:
1. **On-Device ML** (ML Kit + Vision Framework) ✅ RECOMMENDED
2. Cloud Vision APIs (Google Cloud Vision)
3. TensorFlow Lite + Custom Models
4. CLIP/Multimodal Models

### Decision: On-Device ML (ML Kit + Vision)
**Rationale**:
- Privacy-first: All processing on-device
- Offline: Works without internet
- Free: No API costs
- Fast: <100ms inference time
- KMP-compatible: Both platforms have mature frameworks
- Proven: ML Kit and Vision are production-ready

**Trade-offs**:
- ✓ Privacy and offline capability
- ✓ Zero ongoing costs
- ✓ Fast inference
- ✓ Easy integration
- ✗ Limited to general object categories (no custom training in MVP)
- ✗ Platform-specific implementations required (expect/actual)

### Architecture Design
```
Common Interface (IImageTagger)
        ↓
┌───────────────┬───────────────┐
│   Android     │     iOS       │
│   ML Kit      │   Vision      │
└───────────────┴───────────────┘
        ↓
GenerateAITagsUseCase
        ↓
TagRepository (existing)
        ↓
PhotoTagJunction (existing)
```

## Implementation Plan

### Phase 1: Automatic Background AI Tagging

**Approach**: Auto-tag photos during indexing with background processing and progress tracking.

#### Subtasks
| ID | Description | Status | Updated | Notes |
|----|-------------|--------|---------|-------|
| 8.1 | Create IImageTagger interface (commonMain) | Not Started | - | Expect/actual pattern with TagSuggestion data class |
| 8.2 | Implement ImageTagger.android.kt (ML Kit) | Not Started | - | Use ML Kit Image Labeling API, confidence threshold 0.7 |
| 8.3 | Implement ImageTagger.ios.kt (Vision) | Not Started | - | Use Vision Framework VNClassifyImageRequest |
| 8.4 | Write unit tests for IImageTagger | Not Started | - | Mock implementations for use case testing |
| 8.5 | Add ML Kit dependency (Android) | Not Started | - | com.google.mlkit:image-labeling:17.0.8 |
| 8.6 | Create GenerateAITagsUseCase | Not Started | - | Auto-apply mode with batch processing |
| 8.7 | Write tests for GenerateAITagsUseCase | Not Started | - | 10+ tests covering all scenarios |
| 8.8 | Add database tracking (aiTagsGenerated column) | Not Started | - | Track which photos have AI tags |
| 8.9 | Create AITaggingWorker (background processor) | Not Started | - | Similar to GeolocationWorker pattern |
| 8.10 | Add worker progress tracking | Not Started | - | WorkerProgress state (Started, Processing, Complete) |
| 8.11 | Integrate worker into PhotoGalleryViewModel | Not Started | - | Start after indexing, on new photos |
| 8.12 | Create progress banner UI component | Not Started | - | Show "Analyzing photos X of Y" |
| 8.13 | Add progress banner to HomeScreen | Not Started | - | Display during background processing |
| 8.14 | Register ImageTagger and Worker in DI | Not Started | - | Platform-specific modules |
| 8.15 | Add settings toggle (enable/disable AI tagging) | Not Started | - | In PreferencesRepository, default ON |
| 8.16 | Create settings UI for AI tagging | Not Started | - | Toggle switch in settings screen |
| 8.17 | Write integration tests (Android) | Not Started | - | Test with sample images |
| 8.18 | Manual testing with real photos | Not Started | - | Test accuracy and batch processing |
| 8.19 | Documentation and user guide | Not Started | - | Explain AI tagging feature |

### Success Criteria
- ✅ Photos automatically tagged during background processing
- ✅ Progress banner shows real-time status (processing, count, progress)
- ✅ Worker respects system resources (~1 photo/second, batch processing)
- ✅ Tags automatically created and associated with photos
- ✅ Users can search by AI-generated tags immediately
- ✅ Feature can be disabled in settings (default: enabled)
- ✅ Worker integrates with existing PhotoGalleryViewModel lifecycle
- ✅ All tests passing (estimated 20+ new tests)
- ✅ Works on both Android and iOS
- ✅ Non-blocking: users can browse while tagging happens

### Technical Specifications

**IImageTagger Interface**:
```kotlin
interface IImageTagger {
    suspend fun analyzeImage(path: String): Result<List<TagSuggestion>>
    val confidenceThreshold: Float
}

data class TagSuggestion(
    val label: String,
    val confidence: Float
)

expect class ImageTagger(platformContext: PlatformContext) : IImageTagger
```

**GenerateAITagsUseCase**:
- Input: photoId, photoPath (autoApply always true for background)
- Output: Result<List<String>> (applied tags)
- Logic: Analyze image → Normalize labels → Create tags if needed → Associate with photo → Mark photo as AI-tagged

**AITaggingWorker**:
- Input: None (queries database for untagged photos)
- Processing: Batch of 10 photos at a time, 1 photo per second
- Progress: StateFlow<WorkerProgress> (Started, Processing(current, total), Completed, Error)
- Integration: Similar to GeolocationWorker pattern (proven architecture)
- Lifecycle: Managed by PhotoGalleryViewModel

**Android Dependencies**:
```kotlin
implementation("com.google.mlkit:image-labeling:17.0.8")
```

**iOS**: Uses built-in Vision framework (no additional dependencies)

### User Experience Flow

**Automatic Background Tagging Flow**:
1. User launches app or adds new photos to device
2. App indexes photos (existing PhotoDiscovery flow)
3. AITaggingWorker starts automatically in background
4. Progress banner appears at top of gallery: "Analyzing photos 5 of 50"
5. Worker processes photos at ~1 photo per second (respects device resources)
6. Tags automatically created and associated with photos
7. Progress banner disappears when complete
8. User can immediately search by AI-generated tags
9. No user action required!

**User Control Flow**:
1. User can view AI-generated tags in photo detail
2. User can remove any unwanted tags (same as manual tags)
3. User can go to settings and disable AI auto-tagging
4. When disabled, worker stops and no new tags generated
5. Existing AI tags remain unless manually deleted

**Settings Flow**:
1. User goes to settings
2. Sees "AI Auto-Tagging" toggle (default: ON)
3. Description: "Automatically analyze and tag photos in background"
4. Can enable/disable feature anytime
5. When disabled, background processing stops immediately

### Testing Strategy

**Unit Tests** (20+ tests):
- IImageTagger mock in GenerateAITagsUseCase tests
- Tag normalization (lowercase, trim, deduplication)
- Auto-apply with tag creation logic
- Error handling (file not found, ML failure)
- Tag creation and association logic
- Settings preference storage
- AITaggingWorker state transitions (Started → Processing → Completed)
- Worker progress tracking (current/total counts)
- Worker batch processing logic
- Worker error recovery
- Database tracking (aiTagsGenerated flag)

**Integration Tests** (Android):
- ML Kit with sample images (landscape, person, object, animal)
- Verify tag quality and relevance
- Performance testing (inference time <200ms)
- Batch processing with 10+ photos
- Worker lifecycle (start, pause, stop)

**Manual Testing**:
- Fresh install with 50+ photos (watch auto-tagging)
- Add new photos while app running (verify worker restarts)
- Tag quality assessment across photo types
- Progress banner accuracy (counts match reality)
- Settings toggle (disable/enable during processing)
- Battery and memory usage during long sessions

### Performance Targets
- **Inference Time**: <100ms per image (ML Kit/Vision)
- **Processing Rate**: ~1 photo per second (prevents device overheating)
- **Batch Size**: 10 photos per batch (same as GeolocationWorker)
- **Memory**: <50MB additional during inference
- **Battery**: Controlled (1 photo/sec rate limiting, stops on low battery via WorkManager)
- **UI Responsiveness**: Non-blocking, users can browse during processing
- **Progress Updates**: Every photo (not per batch) for accurate count

### Database Changes
**Required**: Track which photos have AI tags generated to avoid re-processing

```sql
-- In Photo.sq (REQUIRED for auto-tagging)
ALTER TABLE Photo ADD COLUMN aiTagsGenerated INTEGER DEFAULT 0;

getPhotosNeedingAITags:
SELECT * FROM Photo 
WHERE aiTagsGenerated = 0 
ORDER BY dateTaken DESC
LIMIT :limit;

markPhotoAsAITagged:
UPDATE Photo 
SET aiTagsGenerated = 1 
WHERE id = :photoId;

countPhotosNeedingAITags:
SELECT COUNT(*) FROM Photo WHERE aiTagsGenerated = 0;
```

### Privacy & Ethics
- ✅ 100% on-device processing
- ✅ No data sent to cloud
- ✅ Works offline
- ✅ User can disable feature
- ✅ User has full control over tags
- ⚠️ Add disclaimer: "AI suggestions may not always be accurate"
- ⚠️ Consider ML model bias (ImageNet trained primarily on Western objects)

## Progress Log

### November 12, 2025
- Created task documentation
- Completed research phase (AI_IMAGE_TAGGING_RESEARCH.md)
- Analyzed 4 technology options
- Decided on on-device ML (ML Kit + Vision Framework)
- **USER DECISION**: Automatic background tagging with auto-apply from start
- Updated implementation plan to focus on background worker pattern
- Changed from on-demand (16 subtasks) to automatic (19 subtasks)
- Will follow proven GeolocationWorker architecture pattern
- Progress banner UI for user visibility
- Defined architecture and interfaces
- Estimated effort: 4-5 days (20-24 hours) due to background processing complexity
- Ready to begin implementation (user approved approach)

## Next Actions
1. Get user approval for ML Kit + Vision approach
2. Begin TDD: Write failing tests for IImageTagger
3. Implement Android ImageTagger (ML Kit)
4. Implement iOS ImageTagger (Vision)
5. Create GenerateAITagsUseCase
6. Build UI components
7. Test and iterate

## References
- Research Document: `memory-bank/AI_IMAGE_TAGGING_RESEARCH.md`
- ML Kit Docs: https://developers.google.com/ml-kit/vision/image-labeling
- Vision Framework: https://developer.apple.com/documentation/vision
- Existing Tag System: Phase 4.2 (completed - 28 tests passing)

