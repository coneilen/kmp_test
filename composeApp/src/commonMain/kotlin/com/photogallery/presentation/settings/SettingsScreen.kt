package com.photogallery.presentation.settings

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.LocalNavigator
import cafe.adriel.voyager.navigator.currentOrThrow
import com.photogallery.domain.repository.PreferencesRepository
import kotlinx.coroutines.launch
import org.koin.compose.koinInject

/**
 * Settings screen displaying app preferences.
 */
class SettingsScreenVoyager : Screen {
    @Composable
    override fun Content() {
        val navigator = LocalNavigator.currentOrThrow
        val preferencesRepository: PreferencesRepository = koinInject()
        
        SettingsScreen(
            preferencesRepository = preferencesRepository,
            onBackClick = { navigator.pop() }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    preferencesRepository: PreferencesRepository,
    onBackClick: () -> Unit
) {
    // Coroutine scope for launching suspend functions
    val scope = rememberCoroutineScope()
    
    // Observe AI tagging preference
    val aiTaggingEnabled by preferencesRepository.observeAITaggingEnabled()
        .collectAsState(initial = true)
    
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onBackClick) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
        ) {
            // AI Auto-Tagging Section
            Text(
                text = "AI Features",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            
            // AI Auto-Tagging Toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "AI Auto-Tagging",
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        text = "Automatically analyze and tag photos in background",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                
                Switch(
                    checked = aiTaggingEnabled,
                    onCheckedChange = { enabled ->
                        // Update preference in coroutine scope
                        scope.launch {
                            preferencesRepository.setAITaggingEnabled(enabled)
                        }
                    },
                    modifier = Modifier.padding(start = 16.dp)
                )
            }
            
            Divider(modifier = Modifier.padding(vertical = 16.dp))
            
            // About Section
            Text(
                text = "About",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            
            Text(
                text = "Photo Gallery App",
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(vertical = 4.dp)
            )
            
            Text(
                text = "Version 1.0.0",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 4.dp)
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            Text(
                text = "AI tagging uses on-device machine learning to automatically identify and tag photos. All processing happens locally on your device for privacy.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 4.dp)
            )
        }
    }
}
