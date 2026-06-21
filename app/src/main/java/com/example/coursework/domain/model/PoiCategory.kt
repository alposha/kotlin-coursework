package com.example.coursework.domain.model

enum class PoiCategory(val displayName: String, val icon: String) {
    ATTRACTIONS("Достопримечательности", "🏛"),
    MUSEUMS("Музеи", "🏺"),
    MEMORIALS("Памятники", "🗿"),
    PARKS("Парки", "🌳"),
    HISTORIC("История", "🏰"),
    MILITARY("Военная история", "✈️"),
    RELIGIOUS("Религия", "⛪")
}
