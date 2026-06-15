package com.example.coursework.data.poi

import android.content.Context
import com.example.coursework.domain.model.Poi
import com.example.coursework.domain.model.Point
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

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

            if (geometry.getString("type") == "Point" && properties.has("name")) {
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

                result.add(
                    Poi(
                        name = properties.getString("name"),
                        point = Point(lat = lat, lon = lon),
                        type = type
                    )
                )
            }
        }

        return result
    }
}
