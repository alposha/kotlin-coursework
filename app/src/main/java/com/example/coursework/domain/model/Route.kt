package com.example.coursework.domain.model

data class Route(
    val points: List<Point>,
    val distance: Double,
    val time: Double? = null
)
