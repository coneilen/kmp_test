package com.photogallery.platform

interface IExifExtractor {
    suspend fun extractMetadata(path: String): ExifMetadata
    
    /**
     * Extracts location name from GPS coordinates using reverse geocoding.
     * This is a separate method to allow lazy loading when viewing photo details.
     * @param latitude GPS latitude
     * @param longitude GPS longitude
     * @return Location name or null if geocoding fails
     */
    suspend fun extractLocationName(latitude: Double, longitude: Double): String?
}
