package com.photogallery.ui.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import cafe.adriel.voyager.core.screen.Screen
import cafe.adriel.voyager.navigator.Navigator
import cafe.adriel.voyager.navigator.tab.CurrentTab
import cafe.adriel.voyager.navigator.tab.LocalTabNavigator
import cafe.adriel.voyager.navigator.tab.Tab as VoyagerTab
import cafe.adriel.voyager.navigator.tab.TabNavigator
import cafe.adriel.voyager.navigator.tab.TabOptions
import cafe.adriel.voyager.transitions.SlideTransition

/**
 * Main navigation screen that sets up the tab-based navigation.
 */
class MainNavigationScreen : Screen {
    @Composable
    override fun Content() {
        TabNavigator(HomeTab) {
            Scaffold { paddingValues ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        CurrentTab()
                    }
                    
                    val tabNavigator = LocalTabNavigator.current
                    var selectedIndex by remember { mutableStateOf(0) }
                    
                    TabRow(
                        selectedTabIndex = selectedIndex,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Tab(
                            selected = tabNavigator.current == HomeTab,
                            onClick = {
                                selectedIndex = 0
                                tabNavigator.current = HomeTab
                            },
                            text = { Text("Gallery") },
                            icon = { Icon(rememberVectorPainter(Icons.Filled.Home), "Gallery") }
                        )
                        Tab(
                            selected = tabNavigator.current == AlbumsTab,
                            onClick = {
                                selectedIndex = 1
                                tabNavigator.current = AlbumsTab
                            },
                            text = { Text("Albums") },
                            icon = { Icon(rememberVectorPainter(Icons.Filled.Info), "Albums") }
                        )
                        Tab(
                            selected = tabNavigator.current == SearchTab,
                            onClick = {
                                selectedIndex = 2
                                tabNavigator.current = SearchTab
                            },
                            text = { Text("Search") },
                            icon = { Icon(rememberVectorPainter(Icons.Filled.Search), "Search") }
                        )
                        Tab(
                            selected = tabNavigator.current == SettingsTab,
                            onClick = {
                                selectedIndex = 3
                                tabNavigator.current = SettingsTab
                            },
                            text = { Text("Settings") },
                            icon = { Icon(rememberVectorPainter(Icons.Filled.Settings), "Settings") }
                        )
                    }
                }
            }
        }
    }
}

/**
 * Home tab - displays the photo gallery grid.
 * Wraps content in a Navigator with slide transitions to support navigation to detail view.
 */
object HomeTab : VoyagerTab {
    override val options: TabOptions
        @Composable
        get() {
            val icon = rememberVectorPainter(Icons.Filled.Home)
            return TabOptions(
                index = 0u,
                title = "Gallery",
                icon = icon
            )
        }

    @Composable
    override fun Content() {
        // Wrap in Navigator with SlideTransition for smooth screen transitions
        Navigator(HomeTabScreen) { navigator ->
            SlideTransition(navigator)
        }
    }
}

/**
 * Screen for the home tab content.
 * Allows navigation to photo detail view.
 */
object HomeTabScreen : Screen {
    @Composable
    override fun Content() {
        HomeScreen()
    }
}

/**
 * Albums tab - displays user's photo albums.
 * Wraps content in a Navigator with slide transitions to support navigation between album screens.
 */
object AlbumsTab : VoyagerTab {
    override val options: TabOptions
        @Composable
        get() {
            val icon = rememberVectorPainter(Icons.Filled.Info)
            return TabOptions(
                index = 1u,
                title = "Albums",
                icon = icon
            )
        }

    @Composable
    override fun Content() {
        // Wrap in Navigator with SlideTransition for smooth screen transitions
        Navigator(AlbumsTabScreen) { navigator ->
            SlideTransition(navigator)
        }
    }
}

/**
 * Screen for the albums tab content.
 * Allows navigation to album detail and photo selection views.
 */
object AlbumsTabScreen : Screen {
    @Composable
    override fun Content() {
        com.photogallery.ui.screens.album.AlbumListScreenVoyager().Content()
    }
}

/**
 * Search tab - allows searching and filtering photos.
 * Wraps content in a Navigator with slide transitions to support navigation to search and tag screens.
 */
object SearchTab : VoyagerTab {
    override val options: TabOptions
        @Composable
        get() {
            val icon = rememberVectorPainter(Icons.Filled.Search)
            return TabOptions(
                index = 2u,
                title = "Search",
                icon = icon
            )
        }

    @Composable
    override fun Content() {
        // Wrap in Navigator with SlideTransition for smooth screen transitions
        Navigator(SearchTabScreen) { navigator ->
            SlideTransition(navigator)
        }
    }
}

/**
 * Screen for the search tab content.
 * Allows navigation to search results and tag management screens.
 */
object SearchTabScreen : Screen {
    @Composable
    override fun Content() {
        SearchScreen()
    }
}

/**
 * Settings tab - displays app settings and tag management.
 * Wraps content in a Navigator with slide transitions to support navigation to various settings screens.
 */
object SettingsTab : VoyagerTab {
    override val options: TabOptions
        @Composable
        get() {
            val icon = rememberVectorPainter(Icons.Filled.Settings)
            return TabOptions(
                index = 3u,
                title = "Settings",
                icon = icon
            )
        }

    @Composable
    override fun Content() {
        // Wrap in Navigator with SlideTransition for smooth screen transitions
        Navigator(SettingsTabScreen) { navigator ->
            SlideTransition(navigator)
        }
    }
}

/**
 * Screen for the settings tab content.
 * Allows navigation to settings and tag management screens.
 */
object SettingsTabScreen : Screen {
    @Composable
    override fun Content() {
        SettingsScreen()
    }
}
