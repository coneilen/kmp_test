package com.photogallery.domain.model

/**
 * Represents the number of columns to display in the photo grid.
 */
enum class GridColumns(val count: Int) {
    TWO(2),
    THREE(3),
    FOUR(4),
    FIVE(5);
    
    companion object {
        fun fromCount(count: Int): GridColumns = when (count) {
            2 -> TWO
            3 -> THREE
            4 -> FOUR
            5 -> FIVE
            else -> THREE // Default to 3 columns
        }
    }
}
