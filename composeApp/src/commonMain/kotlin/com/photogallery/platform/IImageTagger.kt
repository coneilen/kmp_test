package com.photogallery.platform

/**
 * Platform-specific image analysis and tagging interface.
 * Uses ML Kit on Android and Vision Framework on iOS for on-device image labeling.
 */
interface IImageTagger {
    /**
     * Analyzes an image and returns suggested tags based on image content.
     * @param path File path to the image
     * @return Result containing list of tag suggestions sorted by confidence, or error
     */
    suspend fun analyzeImage(path: String): Result<List<TagSuggestion>>
    
    /**
     * Confidence threshold for tag suggestions (0.0 to 1.0).
     * Tags with confidence below this threshold are filtered out.
     */
    val confidenceThreshold: Float
}

/**
 * A suggested tag with confidence score.
 * @property label The tag label/name (e.g., "landscape", "sunset", "person")
 * @property confidence Confidence score from 0.0 to 1.0
 */
data class TagSuggestion(
    val label: String,
    val confidence: Float
)

/**
 * Platform-specific implementation of IImageTagger.
 * Android uses ML Kit Image Labeling API.
 * iOS uses Vision Framework.
 */
expect class ImageTagger(platformContext: PlatformContext) : IImageTagger
