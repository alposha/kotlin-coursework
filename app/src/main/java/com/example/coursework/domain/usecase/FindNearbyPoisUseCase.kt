package com.example.coursework.domain.usecase

import com.example.coursework.domain.model.Point
import com.example.coursework.domain.model.Poi
import com.example.coursework.domain.model.Route
import kotlin.math.*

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
        return pois.filter { poi ->
            routePoints.any { routePoint ->
                distance(poi.point, routePoint) <= threshold
            }
        }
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
