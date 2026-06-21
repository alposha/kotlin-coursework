package com.example.coursework.ui.map

import android.os.Bundle
import android.util.Log
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.example.coursework.domain.model.Point
import com.example.coursework.domain.model.Poi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.maplibre.android.camera.CameraPosition
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.Style
import org.maplibre.android.annotations.MarkerOptions
import org.maplibre.android.annotations.PolylineOptions
import org.maplibre.android.annotations.PolygonOptions
import android.graphics.Color as AndroidColor

private const val TAG = "MAPLIBRE"

@Composable
fun MapLibreMapView(
    modifier: Modifier = Modifier,
    startPoint: Point? = null,
    endPoint: Point? = null,
    routePoints: List<Point> = emptyList(),
    pois: List<Poi> = emptyList(),
    zoomInTrigger: Int = 0,
    zoomOutTrigger: Int = 0,
    onMapClick: (Point) -> Unit = {}
) {
    val context = LocalContext.current
    var mapView by remember { mutableStateOf<MapView?>(null) }

    // Handle zoom in
    LaunchedEffect(zoomInTrigger) {
        if (zoomInTrigger > 0) {
            mapView?.getMapAsync { map ->
                val currentZoom = map.cameraPosition.zoom
                map.animateCamera(
                    org.maplibre.android.camera.CameraUpdateFactory.zoomTo(currentZoom + 1.0)
                )
                Log.d(TAG, "Zoom in to ${currentZoom + 1.0}")
            }
        }
    }

    // Handle zoom out
    LaunchedEffect(zoomOutTrigger) {
        if (zoomOutTrigger > 0) {
            mapView?.getMapAsync { map ->
                val currentZoom = map.cameraPosition.zoom
                map.animateCamera(
                    org.maplibre.android.camera.CameraUpdateFactory.zoomTo(currentZoom - 1.0)
                )
                Log.d(TAG, "Zoom out to ${currentZoom - 1.0}")
            }
        }
    }

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            Log.d(TAG, "Creating MapView")
            MapView(ctx).apply {
                mapView = this
                onCreate(Bundle())
                Log.d(TAG, "onCreate called")

                getMapAsync { map ->
                    Log.d(TAG, "getMapAsync callback")

                    val styleJson = """
                        {
                          "version": 8,
                          "sources": {
                            "osm": {
                              "type": "raster",
                              "tiles": [
                                "https://a.tile.openstreetmap.org/{z}/{x}/{y}.png",
                                "https://b.tile.openstreetmap.org/{z}/{x}/{y}.png",
                                "https://c.tile.openstreetmap.org/{z}/{x}/{y}.png"
                              ],
                              "tileSize": 256,
                              "attribution": "© OpenStreetMap contributors"
                            }
                          },
                          "layers": [
                            {
                              "id": "osm",
                              "type": "raster",
                              "source": "osm",
                              "minzoom": 0,
                              "maxzoom": 19
                            }
                          ]
                        }
                    """.trimIndent()

                    Log.d(TAG, "Loading online OpenStreetMap style")

                    map.setStyle(Style.Builder().fromJson(styleJson)) { style ->
                        if (style != null) {
                            Log.d(TAG, "Online style loaded successfully!")

                            map.cameraPosition = CameraPosition.Builder()
                                .target(LatLng(55.7558, 37.6173))
                                .zoom(12.0)
                                .build()

                            Log.d(TAG, "Camera positioned to Moscow")
                        } else {
                            Log.e(TAG, "Style failed to load!")
                        }
                    }

                    map.addOnMapClickListener { latLng ->
                        Log.d(TAG, "Map clicked at: ${latLng.latitude}, ${latLng.longitude}")
                        onMapClick(Point(lat = latLng.latitude, lon = latLng.longitude))
                        true
                    }
                }

                onStart()
                onResume()
            }
        },
        update = { view ->
            view.getMapAsync { map ->
                map.getStyle { style ->
                    if (style == null) {
                        Log.e(TAG, "Cannot update map - style is null")
                        return@getStyle
                    }

                    map.clear()

                    startPoint?.let {
                        map.addMarker(MarkerOptions().position(LatLng(it.lat, it.lon)).title("START"))
                        Log.d(TAG, "Added START marker")
                    }

                    endPoint?.let {
                        map.addMarker(MarkerOptions().position(LatLng(it.lat, it.lon)).title("END"))
                        Log.d(TAG, "Added END marker")
                    }

                    if (routePoints.isNotEmpty()) {
                        map.addPolyline(
                            PolylineOptions()
                                .addAll(routePoints.map { LatLng(it.lat, it.lon) })
                                .color(AndroidColor.BLUE)
                                .width(5f)
                        )
                        Log.d(TAG, "Added route with ${routePoints.size} points")
                    }

                    pois.forEach { poi ->
                        // Draw polygon if available (parks)
                        if (poi.polygon != null && poi.polygon.isNotEmpty()) {
                            Log.d(TAG, "Drawing polygon for park: ${poi.name}, points: ${poi.polygon.size}")
                            map.addPolygon(
                                PolygonOptions()
                                    .addAll(poi.polygon.map { LatLng(it.lat, it.lon) })
                                    .fillColor(AndroidColor.argb(50, 34, 139, 34)) // Semi-transparent green
                                    .strokeColor(AndroidColor.rgb(34, 139, 34)) // Forest green
                            )
                        }

                        // Always add marker at centroid
                        map.addMarker(
                            MarkerOptions()
                                .position(LatLng(poi.point.lat, poi.point.lon))
                                .title(poi.name)
                        )
                    }
                    if (pois.isNotEmpty()) {
                        Log.d(TAG, "Added ${pois.size} POI markers (${pois.count { it.polygon != null }} with polygons)")
                    }
                }
            }
        }
    )

    DisposableEffect(Unit) {
        onDispose {
            Log.d(TAG, "Disposing MapView - calling lifecycle methods")
            mapView?.let {
                it.onPause()
                it.onStop()
                it.onDestroy()
            }
        }
    }
}
