package com.example.coursework.ui.map

import android.os.Bundle
import android.util.Log
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import com.example.coursework.domain.model.Point
import com.example.coursework.domain.model.Poi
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

    AndroidView(
        modifier = modifier,
        factory = { ctx ->
            Log.d(TAG, "Creating MapView")
            MapView(ctx).apply {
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
                              "tiles": ["https://tile.openstreetmap.org/{z}/{x}/{y}.png"],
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

                    Log.d(TAG, "Loading style: OpenStreetMap")

                    map.setStyle(Style.Builder().fromJson(styleJson)) { style ->
                        Log.d(TAG, "Style loaded!")

                        map.cameraPosition = CameraPosition.Builder()
                            .target(LatLng(55.7558, 37.6173))
                            .zoom(12.0)
                            .build()

                        Log.d(TAG, "Camera positioned")
                    }

                    map.addOnMapClickListener { latLng ->
                        Log.d(TAG, "Map clicked")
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
                    map.clear()

                    startPoint?.let {
                        map.addMarker(MarkerOptions().position(LatLng(it.lat, it.lon)).title("START"))
                    }

                    endPoint?.let {
                        map.addMarker(MarkerOptions().position(LatLng(it.lat, it.lon)).title("END"))
                    }

                    if (routePoints.isNotEmpty()) {
                        map.addPolyline(
                            PolylineOptions()
                                .addAll(routePoints.map { LatLng(it.lat, it.lon) })
                                .color(AndroidColor.BLUE)
                                .width(5f)
                        )
                    }

                    pois.forEach { poi ->
                        map.addMarker(
                            MarkerOptions()
                                .position(LatLng(poi.point.lat, poi.point.lon))
                                .title(poi.name)
                        )
                    }
                }
            }
        }
    )

    DisposableEffect(Unit) {
        onDispose {
            Log.d(TAG, "Disposing MapView")
        }
    }
}
