package com.photogallery.domain.repository

/**
 * Sorting options for photo lists.
 */
enum class SortBy {
    /**
     * Sort by date taken, newest first (descending).
     */
    DATE_DESC,
    
    /**
     * Sort by date taken, oldest first (ascending).
     */
    DATE_ASC,
    
    /**
     * Sort by file name, alphabetically (ascending).
     */
    NAME_ASC,
    
    /**
     * Sort by file name, reverse alphabetically (descending).
     */
    NAME_DESC,
    
    /**
     * Sort by file size, largest first (descending).
     */
    SIZE_DESC,
    
    /**
     * Sort by file size, smallest first (ascending).
     */
    SIZE_ASC
}
