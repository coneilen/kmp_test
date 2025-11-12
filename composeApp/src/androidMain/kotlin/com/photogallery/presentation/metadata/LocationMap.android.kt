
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
import org.maplibre.android.annotations.IconFactory
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Color

/**
 * Android-specific implementation of LocationMap using MapLibre MapView and MapTiler vector style.
 * Displays an interactive map centered on the given coordinates with a marker.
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

    // Create a simple marker bitmap
    val markerBitmap = remember {
        Bitmap.createBitmap(40, 40, Bitmap.Config.ARGB_8888).apply {
            val canvas = Canvas(this)
            val paint = Paint().apply {
                isAntiAlias = true
            }
            // Draw red circle
            paint.color = Color.RED
            canvas.drawCircle(20f, 20f, 15f, paint)
            // Draw white border
            paint.style = Paint.Style.STROKE
            paint.color = Color.WHITE
            paint.strokeWidth = 3f
            canvas.drawCircle(20f, 20f, 15f, paint)
        }
    }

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
                    // Disable all user interactions to make map static
                    map.uiSettings.apply {
                        isScrollGesturesEnabled = false
                        isZoomGesturesEnabled = false
                        isRotateGesturesEnabled = false
                        isTiltGesturesEnabled = false
                        isDoubleTapGesturesEnabled = false
                        isQuickZoomGesturesEnabled = false
                    }
                    
                    map.setStyle(Style.Builder().fromUri(styleUrl)) { style ->
                        // Set camera position
                        val position = CameraPosition.Builder()
                            .target(LatLng(latitude, longitude))
                            .zoom(14.0)
                            .build()
                        map.cameraPosition = position
                        
                        // Add marker using built-in marker support
                        map.addMarker(
                            org.maplibre.android.annotations.MarkerOptions()
                                .position(LatLng(latitude, longitude))
                                .icon(IconFactory.getInstance(context).fromBitmap(markerBitmap))
                        )
                    }
                }
                mapView
            },
            update = { view ->
                view.getMapAsync { map ->
                    // Update camera position when coordinates change
                    val position = CameraPosition.Builder()
                        .target(LatLng(latitude, longitude))
                        .zoom(14.0)
                        .build()
                    map.cameraPosition = position
                    
                    // Update marker position
                    val markers = map.markers
                    markers.forEach { it.remove() }
                    map.addMarker(
                        org.maplibre.android.annotations.MarkerOptions()
                            .position(LatLng(latitude, longitude))
                            .icon(IconFactory.getInstance(context).fromBitmap(markerBitmap))
                    )
                }
            },
            modifier = Modifier.fillMaxWidth().height(200.dp)
        )
    }
}
