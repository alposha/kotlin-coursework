package com.example.coursework.domain.usecase

import android.util.Log
import com.example.coursework.domain.model.Point
import com.example.coursework.domain.model.Poi
import com.example.coursework.domain.model.Route
import kotlin.math.*

private const val TAG = "FindNearbyPoisUseCase"

class FindNearbyPoisUseCase {

    operator fun invoke(
        allPois: List<Poi>,
        route: Route,
        radiusMeters: Double = 100.0
    ): NearbyPoisResult {
        val start = route.points.firstOrNull() ?: return NearbyPoisResult.empty()
        val end = route.points.lastOrNull() ?: return NearbyPoisResult.empty()

        val startPois = findNearbyPois(allPois, start, radiusMeters)
        val endPois = findNearbyPois(allPois, end, radiusMeters)
        val routePois = findPoisOnRoute(allPois, route.points, radiusMeters)

        return NearbyPoisResult(
            startPois = startPois,
            endPois = endPois,
            routePois = routePois
        )
    }

    private fun findNearbyPois(pois: List<Poi>, point: Point, threshold: Double): List<Poi> {
        return pois.filter { distance(it.point, point) <= threshold }
    }

    private fun findPoisOnRoute(pois: List<Poi>, routePoints: List<Point>, threshold: Double): List<Poi> {
        val parks = pois.filter { it.polygon != null }
        Log.d(TAG, "Checking ${parks.size} parks against route with ${routePoints.size} points")

        return pois.filter { poi ->
            // For parks with polygons, check if route intersects the polygon
            if (poi.polygon != null && poi.polygon.isNotEmpty()) {
                val intersects = routeIntersectsPolygon(routePoints, poi.polygon)
                Log.d(TAG, "Park '${poi.name}': intersects=$intersects")
                intersects
            } else {
                // For point POIs, use distance check
                routePoints.any { routePoint ->
                    distance(poi.point, routePoint) <= threshold
                }
            }
        }
    }

    private fun routeIntersectsPolygon(routePoints: List<Point>, polygon: List<Point>): Boolean {
        // Check if any route segment intersects with polygon edges
        for (i in 0 until routePoints.size - 1) {
            val routeStart = routePoints[i]
            val routeEnd = routePoints[i + 1]

            for (j in 0 until polygon.size) {
                val polyStart = polygon[j]
                val polyEnd = polygon[(j + 1) % polygon.size]

                if (lineSegmentsIntersect(routeStart, routeEnd, polyStart, polyEnd)) {
                    return true
                }
            }
        }

        // Also check if any route point is inside the polygon
        return routePoints.any { pointInPolygon(it, polygon) }
    }

    private fun lineSegmentsIntersect(
        a1: Point, a2: Point,
        b1: Point, b2: Point
    ): Boolean {
        val d = (a2.lon - a1.lon) * (b2.lat - b1.lat) - (a2.lat - a1.lat) * (b2.lon - b1.lon)
        if (abs(d) < 1e-10) return false

        val t = ((b1.lon - a1.lon) * (b2.lat - b1.lat) - (b1.lat - a1.lat) * (b2.lon - b1.lon)) / d
        val u = ((b1.lon - a1.lon) * (a2.lat - a1.lat) - (b1.lat - a1.lat) * (a2.lon - a1.lon)) / d

        return t in 0.0..1.0 && u in 0.0..1.0
    }

    private fun pointInPolygon(point: Point, polygon: List<Point>): Boolean {
        var inside = false
        var j = polygon.size - 1

        for (i in polygon.indices) {
            val xi = polygon[i].lon
            val yi = polygon[i].lat
            val xj = polygon[j].lon
            val yj = polygon[j].lat

            val intersect = ((yi > point.lat) != (yj > point.lat)) &&
                    (point.lon < (xj - xi) * (point.lat - yi) / (yj - yi) + xi)

            if (intersect) inside = !inside
            j = i
        }

        return inside
    }

    private fun distance(a: Point, b: Point): Double {
        val R = 6371000.0 // Earth radius in meters

        val lat1 = a.lat * PI / 180
        val lat2 = b.lat * PI / 180
        val dLat = (b.lat - a.lat) * PI / 180
        val dLon = (b.lon - a.lon) * PI / 180

        val aVal = sin(dLat / 2) * sin(dLat / 2) +
                cos(lat1) * cos(lat2) *
                sin(dLon / 2) * sin(dLon / 2)

        val c = 2 * atan2(sqrt(aVal), sqrt(1 - aVal))

        return R * c
    }
}

data class NearbyPoisResult(
    val startPois: List<Poi>,
    val endPois: List<Poi>,
    val routePois: List<Poi>
) {
    companion object {
        fun empty() = NearbyPoisResult(emptyList(), emptyList(), emptyList())
    }
}
