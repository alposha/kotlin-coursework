package com.example.coursework.domain.usecase

import com.example.coursework.domain.model.Point
import com.example.coursework.domain.model.Route

class BuildRouteUseCase(
    private val graphHopperClient: suspend (Point, Point) -> Route
) {
    suspend operator fun invoke(start: Point, end: Point): Route {
        return graphHopperClient(start, end)
    }
}
