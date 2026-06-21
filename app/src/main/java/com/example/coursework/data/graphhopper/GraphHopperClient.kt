package com.example.coursework.data.graphhopper

import com.example.coursework.domain.model.Point
import com.example.coursework.domain.model.Route
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONObject
import kotlin.math.*

class GraphHopperClient {

    private val client = OkHttpClient()
    private val baseUrl = "http://10.0.2.2:8989" // Android emulator localhost

    suspend fun getRoute(start: Point, end: Point): Route = withContext(Dispatchers.IO) {
        getRoute(listOf(start, end))
    }

    suspend fun getRoute(points: List<Point>): Route = withContext(Dispatchers.IO) {
        require(points.size >= 2) { "Route must have at least 2 points" }

        val url = buildString {
            append("$baseUrl/route?profile=foot")
            points.forEach { point ->
                append("&point=${point.lat},${point.lon}")
            }
        }

        val request = Request.Builder()
            .url(url)
            .build()

        val response = client.newCall(request).execute()
        val responseBody = response.body?.string() ?: throw Exception("Empty response")

        parseRoute(responseBody)
    }

    private fun parseRoute(jsonResponse: String): Route {
        val json = JSONObject(jsonResponse)
        val path = json.getJSONArray("paths").getJSONObject(0)

        val distance = path.getDouble("distance")
        val time = path.optDouble("time", -1.0).let { if (it > 0) it / 1000.0 else null }
        val encodedPolyline = path.getString("points")

        val points = decodePolyline(encodedPolyline)

        return Route(points = points, distance = distance, time = time)
    }

    private fun decodePolyline(encoded: String): List<Point> {
        val poly = mutableListOf<Point>()
        var index = 0
        val len = encoded.length
        var lat = 0
        var lng = 0

        while (index < len) {
            var b: Int
            var shift = 0
            var result = 0
            do {
                b = encoded[index++].code - 63
                result = result or (b and 0x1f shl shift)
                shift += 5
            } while (b >= 0x20)
            val dlat = if (result and 1 != 0) (result shr 1).inv() else result shr 1
            lat += dlat

            shift = 0
            result = 0
            do {
                b = encoded[index++].code - 63
                result = result or (b and 0x1f shl shift)
                shift += 5
            } while (b >= 0x20)
            val dlng = if (result and 1 != 0) (result shr 1).inv() else result shr 1
            lng += dlng

            poly.add(Point(lat = lat / 1e5, lon = lng / 1e5))
        }

        return poly
    }
}
