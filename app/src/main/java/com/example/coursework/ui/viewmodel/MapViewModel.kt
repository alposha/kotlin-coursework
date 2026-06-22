package com.example.coursework.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.coursework.data.graphhopper.GraphHopperClient
import com.example.coursework.data.poi.PoiRepository
import com.example.coursework.domain.model.Point
import com.example.coursework.domain.model.Poi
import com.example.coursework.domain.model.PoiCategory
import com.example.coursework.domain.model.Route
import com.example.coursework.domain.usecase.BuildCircularRouteUseCase
import com.example.coursework.domain.usecase.FindNearbyPoisUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class MapState(
    val start: Point? = null,
    val end: Point? = null,
    val route: Route? = null,
    val poisOnRoute: List<Poi> = emptyList(),
    val allPois: List<Poi> = emptyList(),
    val selectedCategories: Set<PoiCategory> = emptySet(),
    val maxWalkTimeMinutes: Int = 60,
    val isLoading: Boolean = false,
    val error: String? = null
) {
    val filteredRoutePois: List<Poi>
        get() = if (selectedCategories.isEmpty()) {
            poisOnRoute
        } else {
            poisOnRoute.filter { it.category in selectedCategories }
        }
}

class MapViewModel(context: Context) : ViewModel() {

    private val graphHopperClient = GraphHopperClient()
    private val poiRepository = PoiRepository(context)
    private val findNearbyPoisUseCase = FindNearbyPoisUseCase()
    private val buildCircularRouteUseCase = BuildCircularRouteUseCase(graphHopperClient)

    private val _state = MutableStateFlow(MapState())
    val state: StateFlow<MapState> = _state.asStateFlow()

    init {
        loadPois()
    }

    private fun loadPois() {
        viewModelScope.launch {
            try {
                val pois = poiRepository.loadPois()
                _state.value = _state.value.copy(allPois = pois)
            } catch (e: Exception) {
                _state.value = _state.value.copy(error = "Failed to load POIs: ${e.message}")
            }
        }
    }

    fun onMapClick(point: Point) {
        val currentState = _state.value

        when {
            currentState.start == null -> {
                _state.value = currentState.copy(start = point)
            }
            currentState.end == null -> {
                _state.value = currentState.copy(end = point)
            }
            else -> {
                // Reset and start new selection
                _state.value = MapState(allPois = currentState.allPois, start = point)
            }
        }
    }

    fun buildRoute() {
        val currentState = _state.value
        val start = currentState.start ?: return

        viewModelScope.launch {
            _state.value = currentState.copy(isLoading = true, error = null)

            try {
                val route = if (currentState.end != null) {
                    // Regular route: start -> end
                    graphHopperClient.getRoute(start, currentState.end)
                } else {
                    // Circular route: start -> p1 -> p2 -> start
                    buildCircularRouteUseCase(start, currentState.maxWalkTimeMinutes)
                }

                val nearbyResult = findNearbyPoisUseCase(currentState.allPois, route, 100.0)

                _state.value = _state.value.copy(
                    route = route,
                    poisOnRoute = nearbyResult.routePois,
                    isLoading = false
                )
            } catch (e: Exception) {
                _state.value = _state.value.copy(
                    isLoading = false,
                    error = "Failed to build route: ${e.message}"
                )
            }
        }
    }

    fun clearRoute() {
        _state.value = MapState(allPois = _state.value.allPois)
    }

    fun rebuildRoute() {
        val currentState = _state.value
        // Clear route but keep start point and settings
        _state.value = currentState.copy(route = null, poisOnRoute = emptyList())
        // Rebuild immediately
        buildRoute()
    }

    fun setMaxWalkTime(minutes: Int) {
        _state.value = _state.value.copy(maxWalkTimeMinutes = minutes)
    }

    fun toggleCategory(category: PoiCategory) {
        val currentCategories = _state.value.selectedCategories
        val newCategories = if (category in currentCategories) {
            currentCategories - category
        } else {
            currentCategories + category
        }
        _state.value = _state.value.copy(selectedCategories = newCategories)
    }
}
