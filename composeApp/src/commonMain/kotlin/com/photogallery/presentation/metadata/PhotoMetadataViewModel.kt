package com.photogallery.presentation.metadata

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.photogallery.domain.model.Photo
import com.photogallery.domain.model.PhotoMetadata
import com.photogallery.domain.repository.PhotoRepository
import com.photogallery.platform.IExifExtractor
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

sealed class PhotoMetadataUiState {
    object Loading : PhotoMetadataUiState()
    data class Loaded(
        val photo: Photo,
        val metadata: MetadataInfo,
        val isEditing: Boolean = false
    ) : PhotoMetadataUiState()
    data class Error(val message: String) : PhotoMetadataUiState()
}

data class MetadataInfo(
    // Basic photo info
    val fileName: String,
    val filePath: String,
    val fileSize: Long,
    val width: Int,
    val height: Int,
    val mimeType: String,
    val dateTaken: Long,
    val dateModified: Long,
    
    // EXIF data (from PhotoMetadata table)
    val cameraModel: String?,
    val cameraMake: String?,
    val lens: String?,
    val iso: Int?,
    val aperture: String?,
    val shutterSpeed: String?,
    val focalLength: String?,
    val latitude: Double?,
    val longitude: Double?,
    val altitude: Double?,
    val locationName: String?,
    val flash: Boolean?,
    val orientation: Int?
)

class PhotoMetadataViewModel(
    private val photoRepository: PhotoRepository,
    private val exifExtractor: IExifExtractor
) : ViewModel() {

    private val _state = MutableStateFlow<PhotoMetadataUiState>(PhotoMetadataUiState.Loading)
    val state: StateFlow<PhotoMetadataUiState> = _state.asStateFlow()

    fun loadMetadata(photoId: Long) {
        viewModelScope.launch {
            _state.value = PhotoMetadataUiState.Loading

            try {
                val photo = photoRepository.getPhotoById(photoId)
                if (photo == null) {
                    _state.value = PhotoMetadataUiState.Error("Photo not found")
                    return@launch
                }

                // Fetch EXIF metadata from the database
                val exifData = photoRepository.getPhotoMetadata(photoId)
                
                // Immediately show metadata with GPS coordinates (if available)
                // Don't block on location name fetching
                _state.value = PhotoMetadataUiState.Loaded(
                    photo = photo,
                    metadata = createMetadataInfo(photo, exifData)
                )
                
                // If we have GPS coordinates but no location name, fetch it in background
                if (exifData != null && 
                    exifData.latitude != null && 
                    exifData.longitude != null && 
                    exifData.locationName == null) {
                    
                    // Launch background coroutine to fetch location name
                    viewModelScope.launch {
                        println("PhotoMetadata: GPS found but no location name, fetching in background...")
                        val locationName = try {
                            exifExtractor.extractLocationName(exifData.latitude, exifData.longitude)
                        } catch (e: Exception) {
                            println("PhotoMetadata: Failed to fetch location name: ${e.message}")
                            null
                        }
                        
                        // Update database with the location name
                        if (locationName != null) {
                            println("PhotoMetadata: Updating database with location name: $locationName")
                            val updatedMetadata = exifData.copy(locationName = locationName)
                            photoRepository.insertPhotoMetadata(updatedMetadata)
                            
                            // Update UI state with new location name
                            val currentState = _state.value
                            if (currentState is PhotoMetadataUiState.Loaded) {
                                _state.value = currentState.copy(
                                    metadata = currentState.metadata.copy(locationName = locationName)
                                )
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                _state.value = PhotoMetadataUiState.Error(
                    e.message ?: "Failed to load metadata"
                )
            }
        }
    }
    
    private fun createMetadataInfo(photo: Photo, exifData: PhotoMetadata?): MetadataInfo {
        return MetadataInfo(
            fileName = photo.fileName,
            filePath = photo.path,
            fileSize = photo.fileSize,
            width = photo.width,
            height = photo.height,
            mimeType = photo.mimeType,
            dateTaken = photo.dateTaken,
            dateModified = photo.dateModified,
            cameraModel = exifData?.cameraModel,
            cameraMake = exifData?.cameraMake,
            lens = exifData?.lens,
            iso = exifData?.iso,
            aperture = exifData?.aperture,
            shutterSpeed = exifData?.shutterSpeed,
            focalLength = exifData?.focalLength,
            latitude = exifData?.latitude,
            longitude = exifData?.longitude,
            altitude = exifData?.altitude,
            locationName = exifData?.locationName,
            flash = exifData?.flash,
            orientation = exifData?.orientation
        )
    }
}
