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
import com.photogallery.domain.service.WorkerProgress

/**
 * Combined progress banner for both geolocation and AI tagging workers.
 * Displays progress for whichever worker is currently active.
 * 
 * Priority:
 * 1. AI Tagging (if processing)
 * 2. Geolocation (if processing)
 * 3. Nothing (if both idle/completed)
 * 
 * This prevents two separate banners from fighting for space and causing flickering.
 */
@Composable
fun CombinedProgressBanner(
    aiTaggingProgress: AITaggingProgress,
    geolocationProgress: WorkerProgress
) {
    // Determine which worker to show (AI tagging takes priority)
    val showAITagging = aiTaggingProgress is AITaggingProgress.Started || 
                        aiTaggingProgress is AITaggingProgress.Processing
    
    val showGeolocation = !showAITagging && 
                          (geolocationProgress is WorkerProgress.Started || 
                           geolocationProgress is WorkerProgress.Processing)
    
    // Only show banner if at least one worker is active
    if (!showAITagging && !showGeolocation) {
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
                when {
                    showAITagging -> {
                        Text(
                            text = "Analyzing photos",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        
                        if (aiTaggingProgress is AITaggingProgress.Processing) {
                            Text(
                                text = "Tagging photo ${aiTaggingProgress.current} of ${aiTaggingProgress.total}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                            )
                        }
                    }
                    showGeolocation -> {
                        Text(
                            text = "Updating location data",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                        
                        if (geolocationProgress is WorkerProgress.Processing) {
                            Text(
                                text = "Processing photo ${geolocationProgress.current} of ${geolocationProgress.total}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.7f)
                            )
                        }
                    }
                }
            }
        }
    }
}
