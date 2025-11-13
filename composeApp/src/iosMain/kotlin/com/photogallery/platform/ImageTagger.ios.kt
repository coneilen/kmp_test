package com.photogallery.platform

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import platform.CoreImage.CIImage
import platform.Foundation.NSURL
import platform.Vision.VNClassifyImageRequest
import platform.Vision.VNClassificationObservation
import platform.Vision.VNImageRequestHandler
import kotlin.coroutines.resume

/**
 * iOS implementation of IImageTagger using Vision Framework.
 * Uses on-device ML model for privacy-friendly image analysis.
 */
actual class ImageTagger actual constructor(
    private val platformContext: PlatformContext
) : IImageTagger {
    
    override val confidenceThreshold: Float = 0.7f
    
    override suspend fun analyzeImage(path: String): Result<List<TagSuggestion>> {
        return withContext(Dispatchers.IO) {
            try {
                val url = NSURL.fileURLWithPath(path)
                val image = CIImage(contentsOfURL = url) ?: return@withContext Result.failure(
                    Exception("Failed to load image from path: $path")
                )
                
                suspendCancellableCoroutine { continuation ->
                    val request = VNClassifyImageRequest { request, error ->
                        if (error != null) {
                            continuation.resume(
                                Result.failure(Exception(error.localizedDescription))
                            )
                            return@VNClassifyImageRequest
                        }
                        
                        @Suppress("UNCHECKED_CAST")
                        val observations = request.results as? List<VNClassificationObservation>
                        val suggestions = observations
                            ?.filter { it.confidence >= confidenceThreshold }
                            ?.map { TagSuggestion(it.identifier, it.confidence) }
                            ?.sortedByDescending { it.confidence }
                            ?: emptyList()
                        
                        continuation.resume(Result.success(suggestions))
                    }
                    
                    val handler = VNImageRequestHandler(ciImage = image, options = emptyMap<Any?, Any?>())
                    val performResult = handler.performRequests(listOf(request), error = null)
                    
                    // If perform fails immediately, handle the error
                    if (!performResult) {
                        continuation.resume(Result.failure(Exception("Failed to perform Vision request")))
                    }
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }
}
