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
import org.maplibre.android.annotations.IconFactory
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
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

                    val iconFactory = IconFactory.getInstance(context)

                    startPoint?.let {
                        val startIcon = createColoredMarkerIcon(AndroidColor.RED)
                        map.addMarker(
                            MarkerOptions()
                                .position(LatLng(it.lat, it.lon))
                                .title("START")
                                .icon(iconFactory.fromBitmap(startIcon))
                        )
                        Log.d(TAG, "Added START marker")
                    }

                    endPoint?.let {
                        val endIcon = createColoredMarkerIcon(AndroidColor.BLUE)
                        map.addMarker(
                            MarkerOptions()
                                .position(LatLng(it.lat, it.lon))
                                .title("END")
                                .icon(iconFactory.fromBitmap(endIcon))
                        )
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

                        // Determine POI marker color based on category
                        val markerColor = when (poi.category?.name) {
                            "GREEN_ZONES" -> AndroidColor.rgb(34, 139, 34) // Green
                            "ATTRACTIONS" -> AndroidColor.rgb(139, 69, 19) // Brown
                            else -> AndroidColor.GRAY
                        }
                        val poiIcon = createColoredMarkerIcon(markerColor, size = 24)

                        // Always add marker at centroid
                        map.addMarker(
                            MarkerOptions()
                                .position(LatLng(poi.point.lat, poi.point.lon))
                                .title(poi.name)
                                .icon(iconFactory.fromBitmap(poiIcon))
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

private fun createColoredMarkerIcon(color: Int, size: Int = 36): Bitmap {
    val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    paint.color = color
    canvas.drawCircle(size / 2f, size / 2f, size / 2f - 2f, paint)

    paint.color = AndroidColor.WHITE
    paint.strokeWidth = 3f
    canvas.drawCircle(size / 2f, size / 2f, size / 4f, paint)

    return bitmap
}
