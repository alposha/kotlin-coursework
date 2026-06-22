package com.example.coursework.ui.screen

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.coursework.ui.components.PoiListSheet
import com.example.coursework.ui.components.TimeSelectionDropdown
import com.example.coursework.ui.map.MapLibreMapView
import com.example.coursework.ui.viewmodel.MapViewModel
import com.example.coursework.ui.viewmodel.MapViewModelFactory

@Composable
fun MapScreen(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val viewModel: MapViewModel = viewModel(
        factory = MapViewModelFactory(context)
    )
    val state by viewModel.state.collectAsStateWithLifecycle()

    var zoomInTrigger by remember { mutableStateOf(0) }
    var zoomOutTrigger by remember { mutableStateOf(0) }

    Scaffold(
        floatingActionButton = {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (state.start != null && state.route == null) {
                    FloatingActionButton(
                        onClick = { viewModel.buildRoute() },
                        containerColor = MaterialTheme.colorScheme.primary
                    ) {
                        Text("Build Route", modifier = Modifier.padding(horizontal = 16.dp))
                    }
                }

                // Rebuild button for circular routes (when only start point exists with a route)
                if (state.start != null && state.end == null && state.route != null) {
                    FloatingActionButton(
                        onClick = { viewModel.rebuildRoute() },
                        containerColor = MaterialTheme.colorScheme.primary
                    ) {
                        Text("Rebuild", modifier = Modifier.padding(horizontal = 16.dp))
                    }
                }

                if (state.start != null || state.end != null || state.route != null) {
                    FloatingActionButton(
                        onClick = { viewModel.clearRoute() },
                        containerColor = MaterialTheme.colorScheme.secondary
                    ) {
                        Text("Clear", modifier = Modifier.padding(horizontal = 16.dp))
                    }
                }
            }
        }
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            MapLibreMapView(
                modifier = Modifier.fillMaxSize().testTag("map"),
                startPoint = state.start,
                endPoint = state.end,
                routePoints = state.route?.points ?: emptyList(),
                pois = state.filteredRoutePois,
                zoomInTrigger = zoomInTrigger,
                zoomOutTrigger = zoomOutTrigger,
                onMapClick = { point ->
                    viewModel.onMapClick(point)
                }
            )

            // Time selection dropdown (only visible when start is selected but no end point)
            if (state.start != null && state.end == null && state.route == null) {
                TimeSelectionDropdown(
                    selectedTimeMinutes = state.maxWalkTimeMinutes,
                    onTimeSelected = { viewModel.setMaxWalkTime(it) },
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(16.dp)
                )
            }

            // Route info card
            state.route?.let { route ->
                route.time?.let { timeSeconds ->
                    Card(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(16.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer
                        ),
                        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Text(
                                text = "Время: ${formatTime(timeSeconds)}",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "Расстояние: ${formatDistance(route.distance)}",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        }
                    }
                }
            }

            // Zoom controls
            Column(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FloatingActionButton(
                    onClick = { zoomInTrigger++ },
                    modifier = Modifier.size(48.dp),
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    Text("+", style = MaterialTheme.typography.headlineMedium)
                }
                FloatingActionButton(
                    onClick = { zoomOutTrigger++ },
                    modifier = Modifier.size(48.dp),
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    Text("-", style = MaterialTheme.typography.headlineMedium)
                }
            }

            // Loading indicator
            if (state.isLoading) {
                Box(
                    modifier = Modifier.fillMaxSize().testTag("loading"),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator()
                }
            }

            // Error message
            state.error?.let { error ->
                Snackbar(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(16.dp)
                ) {
                    Text(error)
                }
            }

            // POI List at bottom
            if (state.route != null && state.poisOnRoute.isNotEmpty()) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .heightIn(max = 300.dp)
                        .testTag("poi_sheet")
                ) {
                    PoiListSheet(
                        pois = state.filteredRoutePois,
                        totalPois = state.poisOnRoute.size,
                        selectedCategories = state.selectedCategories,
                        onCategoryToggle = { category -> viewModel.toggleCategory(category) }
                    )
                }
            }
        }
    }
}

private fun formatTime(seconds: Double): String {
    val totalMinutes = (seconds / 60).toInt()
    val hours = totalMinutes / 60
    val minutes = totalMinutes % 60

    return if (hours > 0) {
        "${hours}ч ${minutes}мин"
    } else {
        "${minutes}мин"
    }
}

private fun formatDistance(meters: Double): String {
    val km = meters / 1000.0
    return if (km >= 1.0) {
        "%.1f км".format(km)
    } else {
        "${meters.toInt()} м"
    }
}
