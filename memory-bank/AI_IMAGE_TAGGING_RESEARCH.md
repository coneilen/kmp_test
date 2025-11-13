# AI Image Tagging Research & Implementation Plan

**Created**: November 12, 2025  
**Status**: Research Phase

## Executive Summary

This document explores approaches for adding AI-driven automatic image tagging to the KMP Photo Gallery app. The goal is to automatically generate descriptive tags (e.g., "landscape", "sunset", "beach", "person") when photos are indexed or on-demand.

## Requirements

### Functional Requirements
1. **Automatic Tag Generation**: Analyze photo content and generate relevant descriptive tags
2. **Tag Quality**: Generate 3-10 meaningful tags per image
3. **Integration**: Work seamlessly with existing Tag system (Tag table, PhotoTagJunction)
4. **User Control**: Users can review, accept, or remove AI-generated tags
5. **Performance**: Non-blocking, doesn't slow down photo indexing
6. **Privacy**: Ideally on-device processing (no cloud required)

### Technical Requirements
1. **KMP Compatible**: Must work on both Android and iOS
2. **Expect/Actual Pattern**: Platform-specific implementations with common interface
3. **Offline First**: Should work without internet connection
4. **Resource Efficient**: Low memory and battery usage
5. **Accuracy**: Minimum 70% tag relevance for user acceptance

## Technology Options Analysis

### Option 1: On-Device ML (RECOMMENDED ✅)

#### Android: ML Kit Image Labeling
**Library**: Google ML Kit (already used in some Android projects)  
**Model**: On-device image labeling model  
**Pros**:
- ✅ Free, no API costs
- ✅ Works offline
- ✅ Privacy-friendly (no data sent to cloud)
- ✅ Fast inference (< 100ms per image)
- ✅ Pre-trained on ImageNet (1000+ categories)
- ✅ Easy integration with Kotlin

**Cons**:
- ❌ Android only (need separate iOS implementation)
- ❌ ~10MB model size
- ❌ Limited to general object categories

**Implementation**:
```kotlin
// Gradle dependency
implementation("com.google.mlkit:image-labeling:17.0.8")

// Usage
val labeler = ImageLabeling.getClient(ImageLabelerOptions.DEFAULT_OPTIONS)
val image = InputImage.fromFilePath(context, Uri.parse(imagePath))
labeler.process(image)
    .addOnSuccessListener { labels ->
        // labels: List<ImageLabel> with text and confidence
        labels.filter { it.confidence > 0.7 }
    }
```

#### iOS: Vision Framework (Core ML)
**Library**: Apple Vision framework (built-in to iOS)  
**Model**: VNClassifyImageRequest with built-in classifier  
**Pros**:
- ✅ Free, built into iOS
- ✅ Works offline
- ✅ Privacy-friendly
- ✅ Fast inference
- ✅ No additional dependencies

**Cons**:
- ❌ iOS only
- ❌ Different API than Android (expect/actual needed)

**Implementation**:
```kotlin
// iOS Kotlin
val request = VNClassifyImageRequest { request, error ->
    val results = request.results as? List<VNClassificationObservation>
    results?.filter { it.confidence > 0.7 }
        ?.map { it.identifier }
}
```

**Recommendation**: This is the BEST option for MVP
- On-device, privacy-friendly, no API costs
- Both platforms have mature ML frameworks
- Expect/actual pattern fits perfectly
- Can generate tags during photo indexing (background)

---

### Option 2: Cloud Vision APIs

#### Google Cloud Vision API
**Pros**:
- ✅ Highly accurate (state-of-the-art models)
- ✅ Same API for Android and iOS
- ✅ Supports advanced features (OCR, face detection, explicit content)

**Cons**:
- ❌ Requires internet connection
- ❌ API costs ($1.50 per 1000 images for label detection)
- ❌ Privacy concerns (images sent to Google)
- ❌ Latency (~500ms-2s per image)
- ❌ Requires API key management

**Cost Analysis**:
- 1000 photos = $1.50
- 10,000 photos = $15.00
- Monthly free tier: 1000 images

**Use Case**: Could be optional "enhanced tagging" feature for users willing to pay/share data.

---

### Option 3: TensorFlow Lite + MobileNet

#### Custom TensorFlow Lite Model
**Model**: MobileNetV3 or EfficientNet-Lite  
**Pros**:
- ✅ Works on both Android and iOS
- ✅ Offline, privacy-friendly
- ✅ Customizable (can fine-tune on specific datasets)
- ✅ Multiple pre-trained models available

**Cons**:
- ❌ More complex integration
- ❌ Larger app size (5-20MB per model)
- ❌ Requires TFLite runtime (~1MB)
- ❌ Manual model conversion and optimization
- ❌ More maintenance overhead

**Implementation Complexity**: HIGH (compared to ML Kit/Vision)

**Recommendation**: Only if need custom categories not covered by ML Kit/Vision.

---

### Option 4: CLIP or Multimodal Models

#### OpenAI CLIP (or similar)
**Pros**:
- ✅ Text-to-image matching (can search "photos of sunsets")
- ✅ Zero-shot classification (describe categories in text)
- ✅ Very flexible

**Cons**:
- ❌ Large model size (100MB+)
- ❌ Slower inference (200-500ms on mobile)
- ❌ Complex integration
- ❌ Resource intensive

**Recommendation**: Not practical for mobile MVP. Consider for future "smart search" feature.

---

## Recommended Implementation Plan

### Phase 1: MVP with On-Device ML (ML Kit + Vision)

#### Architecture Overview
```
┌─────────────────────────────────────────────┐
│      IImageTagger (Common Interface)        │
│  - analyzeImage(path): List<String>         │
│  - getConfidenceThreshold(): Float          │
└─────────────────────────────────────────────┘
                    │
        ┌───────────┴───────────┐
        │                       │
        ▼                       ▼
┌──────────────┐      ┌──────────────┐
│   Android    │      │     iOS      │
│  ML Kit      │      │   Vision     │
│ ImageLabeler │      │  Framework   │
└──────────────┘      └──────────────┘
        │                       │
        └───────────┬───────────┘
                    ▼
        ┌─────────────────────┐
        │  TagRepository      │
        │  - createTag()      │
        │  - addTagToPhoto()  │
        └─────────────────────┘
```

#### Step-by-Step Implementation

**Step 1: Create IImageTagger Interface (commonMain)**
```kotlin
// commonMain/kotlin/com/photogallery/platform/IImageTagger.kt
interface IImageTagger {
    /**
     * Analyzes an image and returns suggested tags.
     * @param path File path to the image
     * @return List of tag suggestions (filtered by confidence)
     */
    suspend fun analyzeImage(path: String): Result<List<TagSuggestion>>
    
    /**
     * Confidence threshold for tag suggestions (0.0 to 1.0)
     */
    val confidenceThreshold: Float
}

data class TagSuggestion(
    val label: String,
    val confidence: Float
)

// Expect class
expect class ImageTagger(platformContext: PlatformContext) : IImageTagger
```

**Step 2: Android Implementation (ML Kit)**
```kotlin
// androidMain/kotlin/com/photogallery/platform/ImageTagger.android.kt
actual class ImageTagger actual constructor(
    private val platformContext: PlatformContext
) : IImageTagger {
    
    override val confidenceThreshold: Float = 0.7f
    
    private val labeler by lazy {
        ImageLabeling.getClient(ImageLabelerOptions.DEFAULT_OPTIONS)
    }
    
    override suspend fun analyzeImage(path: String): Result<List<TagSuggestion>> {
        return withContext(Dispatchers.IO) {
            try {
                val context = platformContext as Context
                val uri = Uri.parse(path)
                val image = InputImage.fromFilePath(context, uri)
                
                // Suspending wrapper for callback-based API
                suspendCancellableCoroutine { continuation ->
                    labeler.process(image)
                        .addOnSuccessListener { labels ->
                            val suggestions = labels
                                .filter { it.confidence >= confidenceThreshold }
                                .map { TagSuggestion(it.text, it.confidence) }
                                .sortedByDescending { it.confidence }
                            continuation.resume(Result.success(suggestions))
                        }
                        .addOnFailureListener { exception ->
                            continuation.resume(Result.failure(exception))
                        }
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }
}
```

**Step 3: iOS Implementation (Vision Framework)**
```kotlin
// iosMain/kotlin/com/photogallery/platform/ImageTagger.ios.kt
actual class ImageTagger actual constructor(
    private val platformContext: PlatformContext
) : IImageTagger {
    
    override val confidenceThreshold: Float = 0.7f
    
    override suspend fun analyzeImage(path: String): Result<List<TagSuggestion>> {
        return withContext(Dispatchers.IO) {
            try {
                val url = NSURL.fileURLWithPath(path)
                val image = CIImage(contentsOfURL = url) ?: return@withContext Result.failure(
                    Exception("Failed to load image")
                )
                
                suspendCancellableCoroutine { continuation ->
                    val request = VNClassifyImageRequest { request, error ->
                        if (error != null) {
                            continuation.resume(Result.failure(Exception(error.localizedDescription)))
                            return@VNClassifyImageRequest
                        }
                        
                        val observations = request.results as? List<VNClassificationObservation>
                        val suggestions = observations
                            ?.filter { it.confidence >= confidenceThreshold }
                            ?.map { TagSuggestion(it.identifier, it.confidence) }
                            ?.sortedByDescending { it.confidence }
                            ?: emptyList()
                        
                        continuation.resume(Result.success(suggestions))
                    }
                    
                    val handler = VNImageRequestHandler(ciImage = image, options = emptyMap<Any?, Any?>())
                    handler.performRequests(listOf(request), error = null)
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }
}
```

**Step 4: Use Case - GenerateAITagsUseCase**
```kotlin
// commonMain/kotlin/com/photogallery/domain/tag/GenerateAITagsUseCase.kt
class GenerateAITagsUseCase(
    private val imageTagger: IImageTagger,
    private val tagRepository: TagRepository
) {
    /**
     * Generates AI tags for a photo and optionally adds them to the database.
     * @param photoId Photo ID to tag
     * @param photoPath Path to the photo file
     * @param autoApply If true, automatically create and add tags. If false, return suggestions only.
     * @return Result with list of applied/suggested tags
     */
    suspend operator fun invoke(
        photoId: Long,
        photoPath: String,
        autoApply: Boolean = false
    ): Result<List<String>> {
        // Analyze image
        val suggestionsResult = imageTagger.analyzeImage(photoPath)
        if (suggestionsResult.isFailure) {
            return Result.failure(suggestionsResult.exceptionOrNull()!!)
        }
        
        val suggestions = suggestionsResult.getOrNull() ?: return Result.success(emptyList())
        
        // Normalize labels (lowercase, trim)
        val normalizedLabels = suggestions.map { it.label.lowercase().trim() }
        
        if (!autoApply) {
            return Result.success(normalizedLabels)
        }
        
        // Auto-apply: create tags and associate with photo
        val appliedTags = mutableListOf<String>()
        
        for (label in normalizedLabels) {
            try {
                // Get or create tag
                val existingTags = tagRepository.getAllTags().getOrNull() ?: emptyList()
                val existingTag = existingTags.find { it.name.equals(label, ignoreCase = true) }
                
                val tag = existingTag ?: run {
                    // Create new tag with AI-generated color (based on hash of name)
                    val color = generateColorForTag(label)
                    tagRepository.createTag(label, color).getOrNull()
                }
                
                if (tag != null) {
                    // Add tag to photo
                    tagRepository.addTagToPhoto(photoId, tag.id).getOrNull()
                    appliedTags.add(label)
                }
            } catch (e: Exception) {
                // Skip this tag on error, continue with others
                continue
            }
        }
        
        return Result.success(appliedTags)
    }
    
    private fun generateColorForTag(tagName: String): String {
        // Simple hash-based color generation for consistent colors per tag
        val hash = tagName.hashCode()
        val colors = listOf(
            "#FF5252", "#FF4081", "#E040FB", "#7C4DFF",
            "#536DFE", "#448AFF", "#40C4FF", "#18FFFF",
            "#64FFDA", "#69F0AE", "#B2FF59", "#EEFF41",
            "#FFFF00", "#FFD740", "#FFAB40", "#FF6E40"
        )
        return colors[hash.absoluteValue % colors.size]
    }
}
```

**Step 5: Integration Point - PhotoDiscovery or On-Demand**

Option A: **During Photo Indexing (Background)**
```kotlin
// In PhotoDiscoveryUseCase or PhotoIndexer
class PhotoIndexer(
    private val photoDiscoveryUseCase: PhotoDiscoveryUseCase,
    private val generateAITagsUseCase: GenerateAITagsUseCase,
    private val preferencesRepository: PreferencesRepository
) {
    suspend fun indexPhotos() {
        // Check if AI tagging is enabled in settings
        val aiTaggingEnabled = preferencesRepository.getAITaggingEnabled()
        
        val result = photoDiscoveryUseCase()
        if (result.isSuccess) {
            val newPhotoCount = result.getOrNull() ?: 0
            
            if (aiTaggingEnabled && newPhotoCount > 0) {
                // Generate tags for newly indexed photos in background
                generateTagsForNewPhotos()
            }
        }
    }
    
    private suspend fun generateTagsForNewPhotos() {
        // Get photos without AI tags (need to track in database)
        // For each photo, call generateAITagsUseCase with autoApply=true
    }
}
```

Option B: **On-Demand (User Triggered)**
```kotlin
// In PhotoDetailViewModel or PhotoTaggingViewModel
class PhotoTaggingViewModel(...) {
    fun generateAITags() {
        viewModelScope.launch {
            _state.update { it.copy(isGeneratingTags = true) }
            
            val result = generateAITagsUseCase(
                photoId = currentPhoto.id,
                photoPath = currentPhoto.path,
                autoApply = false // Show suggestions first
            )
            
            result.onSuccess { suggestions ->
                _state.update { 
                    it.copy(
                        aiSuggestions = suggestions,
                        isGeneratingTags = false
                    )
                }
            }.onFailure { error ->
                _state.update {
                    it.copy(
                        error = "Failed to generate tags: ${error.message}",
                        isGeneratingTags = false
                    )
                }
            }
        }
    }
    
    fun acceptAISuggestion(tagName: String) {
        // Apply suggested tag to photo
    }
}
```

**Step 6: UI Components**

**TagSuggestionsCard** (for PhotoDetailScreen or PhotoTaggingScreen):
```kotlin
@Composable
fun TagSuggestionsCard(
    suggestions: List<String>,
    onAcceptTag: (String) -> Unit,
    onRejectTag: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(modifier = modifier) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "AI Suggested Tags",
                style = MaterialTheme.typography.titleMedium
            )
            
            Spacer(modifier = Modifier.height(8.dp))
            
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                suggestions.forEach { suggestion ->
                    SuggestionChip(
                        onClick = { onAcceptTag(suggestion) },
                        label = { Text(suggestion) },
                        icon = {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Accept"
                            )
                        }
                    )
                }
            }
        }
    }
}
```

**Settings Toggle** (in Settings/Preferences):
```kotlin
@Composable
fun AITaggingSettings(
    enabled: Boolean,
    onToggle: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "AI Auto-Tagging",
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = "Automatically generate tags for new photos",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(
            checked = enabled,
            onCheckedChange = onToggle
        )
    }
}
```

---

### Dependencies to Add

**Android (build.gradle.kts - androidMain)**:
```kotlin
dependencies {
    implementation("com.google.mlkit:image-labeling:17.0.8")
}
```

**iOS**: No additional dependencies (Vision framework is built-in)

**Gradle properties** (if using ML Kit with Google Play Services):
```properties
# gradle.properties (optional, for cloud version)
# GOOGLE_CLOUD_VISION_API_KEY=your_api_key_here
```

---

### Database Schema Updates

**Add AI tagging tracking to Photo table**:
```sql
-- In Photo.sq
ALTER TABLE Photo ADD COLUMN aiTagsGenerated INTEGER DEFAULT 0;

-- Query to get photos needing AI tags
getPhotosNeedingAITags:
SELECT * FROM Photo
WHERE aiTagsGenerated = 0
ORDER BY dateTaken DESC
LIMIT :limit;

-- Mark photo as AI-tagged
markPhotoAsAITagged:
UPDATE Photo
SET aiTagsGenerated = 1
WHERE id = :photoId;
```

---

### Testing Strategy

**Unit Tests**:
1. Mock IImageTagger for GenerateAITagsUseCase tests
2. Test tag normalization (lowercase, trim)
3. Test auto-apply vs. suggestions-only modes
4. Test error handling (image not found, ML model failure)

**Integration Tests** (androidInstrumentedTest):
1. Test ML Kit integration with sample images
2. Verify tag creation and association
3. Test performance (inference time < 200ms)

**Manual Testing**:
1. Test with variety of images (landscapes, people, objects, animals)
2. Verify tag relevance and quality
3. Test with poor quality images
4. Test with unusual images (abstract art, etc.)

---

### Performance Considerations

**Inference Time**:
- ML Kit: ~50-100ms per image on modern devices
- Vision: ~50-150ms per image
- Target: < 200ms per image for good UX

**Battery Impact**:
- Process in batches during charging (optional setting)
- Use WorkManager for background processing (Android)
- Limit to N photos per session to avoid overheating

**Model Size**:
- ML Kit: ~10MB download on first use
- Vision: Built-in, no download
- App size increase: Minimal (~100KB for wrapper code)

**Memory**:
- Load models lazily (on first use)
- Release models when not needed
- Use Dispatchers.IO for inference

---

### User Experience Flow

**Flow 1: Automatic Background Tagging**
1. User adds new photos to device
2. App detects new photos (PhotoLibraryObserver)
3. Background worker processes photos (if setting enabled)
4. Tags generated and applied automatically
5. User sees tags immediately when viewing photos
6. User can remove unwanted tags

**Flow 2: On-Demand Tagging**
1. User views photo detail
2. Taps "Generate AI Tags" button
3. Loading spinner shows while analyzing
4. Tag suggestions appear as chips
5. User taps chip to accept suggestion
6. Tag added to photo with animation

**Flow 3: Review AI Tags**
1. User goes to tag management screen
2. Sees list of all tags with "AI" badge
3. Can bulk-delete AI tags if desired
4. Can edit tag names/colors

---

### Privacy & Ethics Considerations

**Privacy**:
- ✅ All processing on-device (no data sent to cloud)
- ✅ No user data collection
- ✅ Works offline
- ✅ User can disable feature completely
- ✅ Tags can be deleted by user

**Ethics**:
- ⚠️ Consider bias in ML models (ImageNet bias toward Western objects)
- ⚠️ May misidentify sensitive content
- ⚠️ Add disclaimer: "AI tags are suggestions, not facts"
- ✅ User has final control over all tags

**Future Improvement**: Train custom model on diverse dataset for better representation.

---

### Alternative: Cloud API as Optional Enhancement

For users who want higher accuracy and are willing to share data:

**Implementation**:
```kotlin
class CloudImageTagger(
    private val apiKey: String
) : IImageTagger {
    override suspend fun analyzeImage(path: String): Result<List<TagSuggestion>> {
        // Use Google Cloud Vision API
        // https://cloud.google.com/vision/docs/labels
        
        // Send image to API
        // Parse response
        // Return tags
    }
}
```

**UI**: Add setting toggle:
- "Standard AI Tagging" (on-device, free, private)
- "Enhanced AI Tagging" (cloud, paid/requires account, more accurate)

---

## Recommended MVP Scope

### Phase 1 (MVP - Recommended to Implement):
1. ✅ IImageTagger interface (commonMain)
2. ✅ Android implementation (ML Kit)
3. ✅ iOS implementation (Vision)
4. ✅ GenerateAITagsUseCase
5. ✅ On-demand tagging UI (button in photo detail)
6. ✅ Tag suggestions display
7. ✅ User can accept/reject suggestions
8. ✅ Basic settings toggle (enable/disable)

**Estimated Effort**: 3-4 days (16-20 hours)
- Day 1: Interface + Android implementation + tests
- Day 2: iOS implementation + tests
- Day 3: Use case + integration + UI
- Day 4: Polish, testing, documentation

### Phase 2 (Future Enhancement):
1. Background auto-tagging during photo indexing
2. Batch processing with progress indicator
3. Smart scheduling (process during charging/wifi)
4. Tag confidence display
5. Tag quality feedback (thumbs up/down)
6. Custom tag categories (allow user to define what to detect)

### Phase 3 (Advanced):
1. Cloud API integration (optional enhanced mode)
2. Custom model training
3. CLIP for semantic search ("find photos of sunsets")
4. Face detection + recognition
5. OCR for text in images

---

## Decision: Recommendation

**IMPLEMENT PHASE 1 (MVP) NOW ✅**

**Why**:
1. **Value**: Dramatically improves photo organization with minimal effort
2. **Feasibility**: Well-established libraries (ML Kit, Vision) with good KMP support
3. **Privacy**: On-device processing aligns with app philosophy
4. **Cost**: Free, no ongoing API costs
5. **User Control**: Users can review and manage AI tags
6. **Architecture Fit**: Expect/actual pattern is perfect for this use case

**Implementation Approach**:
- Start with on-demand tagging (button in photo detail)
- Gather user feedback on tag quality
- Add background auto-tagging in Phase 2 if users love it
- Keep auto-apply optional to respect user preferences

---

## Next Steps

1. **Get User Approval** ✅ (you're here!)
2. Create Task in memory-bank/tasks/
3. Write failing tests for IImageTagger (TDD)
4. Implement Android ML Kit integration
5. Implement iOS Vision integration
6. Create GenerateAITagsUseCase with tests
7. Build UI for tag suggestions
8. Add settings toggle
9. Test with real photos
10. Document feature for users

**Estimated Timeline**: 3-4 days for full MVP implementation

---

## References

- [Google ML Kit Image Labeling](https://developers.google.com/ml-kit/vision/image-labeling)
- [Apple Vision Framework](https://developer.apple.com/documentation/vision)
- [TensorFlow Lite for Mobile](https://www.tensorflow.org/lite)
- [Google Cloud Vision API](https://cloud.google.com/vision/docs)

