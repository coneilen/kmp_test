package com.photogallery.ui.screens.gallery

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.photogallery.domain.repository.SortBy

/**
 * A modal bottom sheet for selecting photo sort order.
 *
 * @param currentSort The currently selected sort order
 * @param onSortSelected Callback when a sort order is selected
 * @param onDismiss Callback when the sheet is dismissed
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SortMenuBottomSheet(
    currentSort: SortBy,
    onSortSelected: (SortBy) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState()
    
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 32.dp)
        ) {
            Text(
                text = "Sort By",
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 16.dp)
            )
            
            SortMenuItem(
                sortBy = SortBy.DATE_DESC,
                label = "Date (Newest First)",
                isSelected = currentSort == SortBy.DATE_DESC,
                onClick = { onSortSelected(SortBy.DATE_DESC) }
            )
            
            SortMenuItem(
                sortBy = SortBy.DATE_ASC,
                label = "Date (Oldest First)",
                isSelected = currentSort == SortBy.DATE_ASC,
                onClick = { onSortSelected(SortBy.DATE_ASC) }
            )
            
            SortMenuItem(
                sortBy = SortBy.NAME_ASC,
                label = "Name (A-Z)",
                isSelected = currentSort == SortBy.NAME_ASC,
                onClick = { onSortSelected(SortBy.NAME_ASC) }
            )
            
            SortMenuItem(
                sortBy = SortBy.NAME_DESC,
                label = "Name (Z-A)",
                isSelected = currentSort == SortBy.NAME_DESC,
                onClick = { onSortSelected(SortBy.NAME_DESC) }
            )
            
            SortMenuItem(
                sortBy = SortBy.SIZE_DESC,
                label = "Size (Largest First)",
                isSelected = currentSort == SortBy.SIZE_DESC,
                onClick = { onSortSelected(SortBy.SIZE_DESC) }
            )
            
            SortMenuItem(
                sortBy = SortBy.SIZE_ASC,
                label = "Size (Smallest First)",
                isSelected = currentSort == SortBy.SIZE_ASC,
                onClick = { onSortSelected(SortBy.SIZE_ASC) }
            )
        }
    }
}

@Composable
private fun SortMenuItem(
    sortBy: SortBy,
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        RadioButton(
            selected = isSelected,
            onClick = onClick
        )
        Spacer(modifier = Modifier.width(16.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge
        )
    }
}
