package com.example.coursework.data.poi

import android.content.Context
import android.util.Log
import com.example.coursework.domain.model.Poi
import com.example.coursework.domain.model.PoiCategory
import com.example.coursework.domain.model.Point
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

private const val TAG = "PoiRepository"

class PoiRepository(private val context: Context) {

    suspend fun loadPois(): List<Poi> = withContext(Dispatchers.IO) {
        val json = context.assets.open("poi.geojson").bufferedReader().use { it.readText() }
        parsePois(json)
    }

    private fun parsePois(jsonString: String): List<Poi> {
        val json = JSONObject(jsonString)
        val features = json.getJSONArray("features")

        val result = mutableListOf<Poi>()

        for (i in 0 until features.length()) {
            val feature = features.getJSONObject(i)
            val geometry = feature.getJSONObject("geometry")
            val properties = feature.getJSONObject("properties")

            val geometryType = geometry.getString("type")

            // Parse Point POIs
            if (geometryType == "Point" && properties.has("name")) {
                val coords = geometry.getJSONArray("coordinates")
                val lon = coords.getDouble(0)
                val lat = coords.getDouble(1)

                val type = if (properties.has("tourism")) {
                    properties.getString("tourism")
                } else if (properties.has("historic")) {
                    properties.getString("historic")
                } else {
                    "unknown"
                }

                val category = determineCategory(properties)

                // Only add POI if it has a category
                if (category != null) {
                    result.add(
                        Poi(
                            name = properties.getString("name"),
                            point = Point(lat = lat, lon = lon),
                            type = type,
                            category = category
                        )
                    )
                }
            }

            // Parse LineString POIs (parks)
            if (geometryType == "LineString" &&
                properties.optString("leisure") == "park" &&
                properties.has("name")) {

                val coords = geometry.getJSONArray("coordinates")
                val polygon = mutableListOf<Point>()

                for (j in 0 until coords.length()) {
                    val coord = coords.getJSONArray(j)
                    polygon.add(Point(lat = coord.getDouble(1), lon = coord.getDouble(0)))
                }

                // Calculate centroid for the point field
                val centroid = calculateCentroid(polygon)

                val park = Poi(
                    name = properties.getString("name"),
                    point = centroid,
                    type = "park",
                    polygon = polygon,
                    category = PoiCategory.PARKS
                )
                result.add(park)
                Log.d(TAG, "Parsed park (LineString): ${park.name}, polygon size: ${polygon.size}")
            }

            // Parse MultiPolygon POIs (parks)
            if (geometryType == "MultiPolygon" &&
                properties.optString("leisure") == "park" &&
                properties.has("name")) {

                val multiPolygonCoords = geometry.getJSONArray("coordinates")

                // MultiPolygon: array of polygons, each polygon is array of rings, first ring is outer boundary
                // Take the first polygon's outer ring
                if (multiPolygonCoords.length() > 0) {
                    val firstPolygon = multiPolygonCoords.getJSONArray(0)
                    if (firstPolygon.length() > 0) {
                        val outerRing = firstPolygon.getJSONArray(0)
                        val polygon = mutableListOf<Point>()

                        for (j in 0 until outerRing.length()) {
                            val coord = outerRing.getJSONArray(j)
                            polygon.add(Point(lat = coord.getDouble(1), lon = coord.getDouble(0)))
                        }

                        val centroid = calculateCentroid(polygon)

                        val park = Poi(
                            name = properties.getString("name"),
                            point = centroid,
                            type = "park",
                            polygon = polygon,
                            category = PoiCategory.PARKS
                        )
                        result.add(park)
                        Log.d(TAG, "Parsed park (MultiPolygon): ${park.name}, polygon size: ${polygon.size}")
                    }
                }
            }
        }

        Log.d(TAG, "Total POIs parsed: ${result.size}, Parks: ${result.count { it.type == "park" }}")
        return result
    }

    private fun calculateCentroid(points: List<Point>): Point {
        val avgLat = points.map { it.lat }.average()
        val avgLon = points.map { it.lon }.average()
        return Point(lat = avgLat, lon = avgLon)
    }

    private fun determineCategory(properties: JSONObject): PoiCategory? {
        val tourism = properties.optString("tourism", "")
        val historic = properties.optString("historic", "")
        val leisure = properties.optString("leisure", "")
        val amenity = properties.optString("amenity", "")
        val memorial = properties.optString("memorial", "")

        return when {
            // ATTRACTIONS
            tourism == "attraction" -> PoiCategory.ATTRACTIONS

            // MUSEUMS
            tourism == "museum" -> PoiCategory.MUSEUMS

            // MEMORIALS
            historic == "memorial" || historic == "monument" -> PoiCategory.MEMORIALS

            // PARKS
            leisure == "park" -> PoiCategory.PARKS

            // HISTORIC
            historic in listOf("building", "manor", "castle", "monastery") -> PoiCategory.HISTORIC

            // MILITARY
            historic in listOf("aircraft", "cannon", "locomotive") || memorial == "war_memorial" -> PoiCategory.MILITARY

            // RELIGIOUS
            amenity in listOf("place_of_worship", "monastery") -> PoiCategory.RELIGIOUS

            else -> null
        }
    }
}
