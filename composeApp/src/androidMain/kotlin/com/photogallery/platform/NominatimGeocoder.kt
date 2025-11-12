package com.photogallery.platform

import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.engine.android.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * OpenStreetMap Nominatim reverse geocoding client.
 * Implements rate limiting of 1 request per second as per Nominatim usage policy.
 */
object NominatimGeocoder {
    private const val BASE_URL = "https://nominatim.openstreetmap.org"
    private const val RATE_LIMIT_MS = 1000L // 1 request per second
    
    private val httpClient = HttpClient(Android) {
        install(ContentNegotiation) {
            json(Json {
                ignoreUnknownKeys = true
                isLenient = true
            })
        }
    }
    
    // Rate limiting
    private val rateLimitMutex = Mutex()
    private var lastRequestTime = 0L
    
    /**
     * Performs reverse geocoding using OpenStreetMap Nominatim API.
     * Rate limited to 1 request per second.
     * 
     * @param latitude The latitude coordinate
     * @param longitude The longitude coordinate
     * @return NominatimResponse or null if request fails
     */
    suspend fun reverseGeocode(latitude: Double, longitude: Double): NominatimResponse? {
        return try {
            // Rate limiting: ensure at least 1 second between requests
            rateLimitMutex.withLock {
                val currentTime = System.currentTimeMillis()
                val timeSinceLastRequest = currentTime - lastRequestTime
                
                if (timeSinceLastRequest < RATE_LIMIT_MS) {
                    val waitTime = RATE_LIMIT_MS - timeSinceLastRequest
                    println("NOMINATIM: Rate limiting - waiting ${waitTime}ms")
                    kotlinx.coroutines.delay(waitTime)
                }
                
                lastRequestTime = System.currentTimeMillis()
            }
            
            // Make the API request
            println("NOMINATIM: Requesting reverse geocode for lat=$latitude, lon=$longitude")
            
            val response = httpClient.get("$BASE_URL/reverse") {
                parameter("format", "json")
                parameter("lat", latitude)
                parameter("lon", longitude)
                parameter("addressdetails", "1")
                parameter("accept-language", "en")
                header("User-Agent", "PhotoGalleryApp/1.0") // Nominatim requires User-Agent
            }
            
            val result: NominatimResponse = response.body()
            println("NOMINATIM: ✓ Response received: ${result.displayName}")
            result
        } catch (e: Exception) {
            println("NOMINATIM: ✗ Request failed: ${e.message}")
            e.printStackTrace()
            null
        }
    }
    
    /**
     * Extracts a formatted location string from Nominatim response.
     * Prioritizes: landmark → city → county → state → country
     * 
     * @return Formatted location string (e.g., "Pier Head, Liverpool, Merseyside, England")
     */
    fun NominatimResponse.toLocationString(): String? {
        val address = this.address ?: return null
        
        val components = mutableListOf<String>()
        
        // Add landmark/point of interest
        address.tourism?.let { components.add(it) }
        address.attraction?.let { if (!components.contains(it)) components.add(it) }
        
        // Add city/town/village (prefer city, fallback to town/village)
        address.city?.let { components.add(it) }
            ?: address.town?.let { components.add(it) }
            ?: address.village?.let { components.add(it) }
        
        // Add county
        address.county?.let { if (!components.contains(it)) components.add(it) }
        
        // Add state/region
        address.state?.let { if (!components.contains(it)) components.add(it) }
        
        // Add country
        address.country?.let { if (!components.contains(it)) components.add(it) }
        
        return if (components.isNotEmpty()) {
            components.joinToString(", ")
        } else {
            null
        }
    }
}

/**
 * Nominatim API response structure
 */
@Serializable
data class NominatimResponse(
    @SerialName("display_name")
    val displayName: String,
    val address: NominatimAddress? = null,
    val lat: String? = null,
    val lon: String? = null
)

/**
 * Address components from Nominatim
 */
@Serializable
data class NominatimAddress(
    val tourism: String? = null,           // Landmarks, monuments
    val attraction: String? = null,        // Tourist attractions
    val amenity: String? = null,           // Public facilities
    val road: String? = null,              // Street name
    val neighbourhood: String? = null,     // Neighborhood
    val suburb: String? = null,            // Suburb
    val village: String? = null,           // Village
    val town: String? = null,              // Town
    val city: String? = null,              // City
    val county: String? = null,            // County
    val state: String? = null,             // State/region
    val country: String? = null,           // Country name
    @SerialName("country_code")
    val countryCode: String? = null        // ISO country code
)
