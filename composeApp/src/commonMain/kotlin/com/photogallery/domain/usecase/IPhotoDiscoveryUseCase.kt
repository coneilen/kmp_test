package com.photogallery.domain.usecase

/**
 * Interface for photo discovery operations.
 * Allows for easier testing and dependency injection.
 */
interface IPhotoDiscoveryUseCase {
    /**
     * Execute photo discovery.
     * @return Result<Int> containing the number of newly discovered photos
     */
    suspend fun execute(): Result<Int>
}
