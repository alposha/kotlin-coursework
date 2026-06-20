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
import android.graphics.Color as AndroidColor

private const val TAG = "MAPLIBRE"

@Composable
fun MapLibreMapView(
    modifier: Modifier = Modifier,
    startPoint: Point? = null,
    endPoint: Point? = null,
    routePoints: List<Point> = emptyList(),
    pois: List<Poi> = emptyList(),
    onMapClick: (Point) -> Unit = {}
) {
    val context = LocalContext.current
    var mapView by remember { mutableStateOf<MapView?>(null) }

    // Copy MBTiles file on first composition
    LaunchedEffect(Unit) {
        MBTilesHelper.copyMBTilesToStorage(context)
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

                    // Get path to MBTiles file
                    val mbtilesPath = MBTilesHelper.getMBTilesPath(ctx)

                    if (mbtilesPath == null) {
                        Log.e(TAG, "MBTiles file not found!")
                        return@getMapAsync
                    }

                    Log.d(TAG, "Using MBTiles from: $mbtilesPath")

                    val styleJson = """
                        {
                          "version": 8,
                          "sources": {
                            "mbtiles": {
                              "type": "raster",
                              "url": "mbtiles://$mbtilesPath",
                              "tileSize": 256
                            }
                          },
                          "layers": [
                            {
                              "id": "mbtiles",
                              "type": "raster",
                              "source": "mbtiles",
                              "minzoom": 0,
                              "maxzoom": 22
                            }
                          ]
                        }
                    """.trimIndent()

                    Log.d(TAG, "Loading offline style from MBTiles")

                    map.setStyle(Style.Builder().fromJson(styleJson)) { style ->
                        if (style != null) {
                            Log.d(TAG, "Offline style loaded successfully!")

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
                        map.addMarker(
                            MarkerOptions()
                                .position(LatLng(poi.point.lat, poi.point.lon))
                                .title(poi.name)
                        )
                    }
                    if (pois.isNotEmpty()) {
                        Log.d(TAG, "Added ${pois.size} POI markers")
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
