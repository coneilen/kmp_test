package com.photogallery.platform

interface IExifExtractor {
    suspend fun extractMetadata(path: String): ExifMetadata
}
