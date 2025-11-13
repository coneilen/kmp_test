package com.photogallery.platform

import android.content.Context
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.label.ImageLabeling
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlin.coroutines.resume

/**
 * Android implementation of IImageTagger using ML Kit Image Labeling API.
 * Uses on-device ML model for privacy-friendly image analysis.
 */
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
                val context = platformContext.getContext() as Context
                val uri = Uri.parse(path)
                val image = InputImage.fromFilePath(context, uri)
                
                // Suspending wrapper for callback-based ML Kit API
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
