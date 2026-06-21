package com.example.coursework.domain.model

data class Poi(
    val name: String,
    val point: Point,
    val type: String = "",
    val polygon: List<Point>? = null,
    val category: PoiCategory? = null
)
