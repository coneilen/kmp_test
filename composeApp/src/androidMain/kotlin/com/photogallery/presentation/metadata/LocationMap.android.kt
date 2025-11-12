
package com.photogallery.presentation.metadata

import android.view.ViewGroup
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.photogallery.BuildConfig
import org.maplibre.android.MapLibre
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style

/**
 * Android-specific implementation of LocationMap using MapLibre MapView and MapTiler vector style.
 * Displays an interactive map centered on the given coordinates.
 */
@Composable
actual fun LocationMap(
    latitude: Double,
    longitude: Double,
    modifier: Modifier
) {
    val context = LocalContext.current
    val apiKey = BuildConfig.MAPTILER_API_KEY
    val styleUrl = "https://api.maptiler.com/maps/streets-v2/style.json?key=$apiKey"

    // Remember MapView instance for Compose recompositions
    val mapView = remember {
        // Ensure MapLibre is initialized (safe to call multiple times)
        MapLibre.getInstance(context.applicationContext)
        
        MapView(context).apply {
            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }
    }

    // Compose lifecycle: attach/detach MapView to Activity lifecycle
    DisposableEffect(mapView) {
        onDispose {
            // MapView cleanup handled by AndroidView
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(200.dp),
        contentAlignment = Alignment.Center
    ) {
        AndroidView(
            factory = {
                mapView.onCreate(null)
                mapView.getMapAsync { map ->
                    map.setStyle(Style.Builder().fromUri(styleUrl)) {
                        val position = CameraPosition.Builder()
                            .target(LatLng(latitude, longitude))
                            .zoom(14.0)
                            .build()
                        map.cameraPosition = position
                    }
                }
                mapView
            },
            update = { view ->
                view.getMapAsync { map ->
                    val position = CameraPosition.Builder()
                        .target(LatLng(latitude, longitude))
                        .zoom(14.0)
                        .build()
                    map.cameraPosition = position
                }
            },
            modifier = Modifier.fillMaxWidth().height(200.dp)
        )
    }
}
