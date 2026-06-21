package com.example.coursework.domain.usecase

import com.example.coursework.data.graphhopper.GraphHopperClient
import com.example.coursework.domain.model.Point
import com.example.coursework.domain.model.Route
import kotlin.math.*
import kotlin.random.Random

class BuildCircularRouteUseCase(
    private val graphHopperClient: GraphHopperClient
) {

    suspend operator fun invoke(
        start: Point,
        maxTimeMinutes: Int
    ): Route {
        val walkingSpeedKmh = 4.0
        val distanceLimitMeters = (maxTimeMinutes / 60.0) * walkingSpeedKmh * 1000.0

        var radius = distanceLimitMeters / 3.0
        val maxIterations = 10
        var iteration = 0

        val baseAngle = Random.nextDouble(0.0, 360.0)

        while (iteration < maxIterations) {
            val p1 = calculateOffset(start, radius, baseAngle)
            val p2 = calculateOffset(start, radius, baseAngle + 120.0)

            val route = graphHopperClient.getRoute(listOf(start, p1, p2, start))

            val routeTimeSeconds = route.time ?: (route.distance / (walkingSpeedKmh * 1000.0 / 3600.0))
            val routeTimeMinutes = routeTimeSeconds / 60.0

            if (routeTimeMinutes <= maxTimeMinutes) {
                return route
            }

            radius *= 0.9
            iteration++
        }

        // Fallback: return last calculated route
        val p1 = calculateOffset(start, radius, baseAngle)
        val p2 = calculateOffset(start, radius, baseAngle + 120.0)
        return graphHopperClient.getRoute(listOf(start, p1, p2, start))
    }

    private fun calculateOffset(origin: Point, radiusMeters: Double, angleDegrees: Double): Point {
        val earthRadiusMeters = 6371000.0
        val angleRadians = angleDegrees * PI / 180.0

        val deltaLat = radiusMeters * cos(angleRadians) / earthRadiusMeters * (180.0 / PI)
        val deltaLon = radiusMeters * sin(angleRadians) /
            (earthRadiusMeters * cos(origin.lat * PI / 180.0)) * (180.0 / PI)

        return Point(
            lat = origin.lat + deltaLat,
            lon = origin.lon + deltaLon
        )
    }
}
