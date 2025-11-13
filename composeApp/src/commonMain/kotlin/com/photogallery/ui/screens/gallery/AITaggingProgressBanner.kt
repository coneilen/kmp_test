package com.photogallery.ui.screens.gallery

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.photogallery.domain.service.AITaggingProgress

/**
 * AI tagging worker progress banner.
 * Displays progress while photos are being analyzed and tagged in the background.
 * 
 * Shows:
 * - "Analyzing photos" title
 * - "Tagging photo X of Y" progress text (when processing)
 * - Circular progress indicator
 * 
 * Only visible when worker is Started or Processing.
 */
@Composable
fun AITaggingProgressBanner(progress: AITaggingProgress) {
    // Only show banner when worker is active (Started or Processing)
    if (progress !is AITaggingProgress.Started && progress !is AITaggingProgress.Processing) {
        return
    }
    
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.primaryContainer,
        tonalElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                strokeWidth = 2.dp
            )
            
            Column(
                modifier = Modifier.weight(1f)
            ) {
                Text(
                    text = "Analyzing photos",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                
                if (progress is AITaggingProgress.Processing) {
                    Text(
                        text = "Tagging photo ${progress.current} of ${progress.total}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                    )
                }
            }
        }
    }
}
