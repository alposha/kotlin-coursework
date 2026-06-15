package com.example.coursework.data.geo

import com.example.coursework.domain.model.Point
import com.example.coursework.domain.model.Poi
import kotlin.math.*

class SpatialIndex(private val allPois: List<Poi>) {

    fun query(point: Point, radiusMeters: Double): List<Poi> {
        return allPois.filter { poi ->
            distance(poi.point, point) <= radiusMeters
        }
    }

    fun queryRoute(routePoints: List<Point>, radiusMeters: Double): List<Poi> {
        return allPois.filter { poi ->
            routePoints.any { routePoint ->
                distance(poi.point, routePoint) <= radiusMeters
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
