package com.example.coursework.ui.screen

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.coursework.ui.components.PoiListSheet
import com.example.coursework.ui.map.MapLibreMapView
import com.example.coursework.ui.viewmodel.MapViewModel

@Composable
fun MapScreen(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val viewModel: MapViewModel = remember { MapViewModel(context) }
    val state by viewModel.state.collectAsStateWithLifecycle()

    var zoomInTrigger by remember { mutableStateOf(0) }
    var zoomOutTrigger by remember { mutableStateOf(0) }

    Scaffold(
        floatingActionButton = {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (state.start != null && state.end != null && state.route == null) {
                    FloatingActionButton(
                        onClick = { viewModel.buildRoute() },
                        containerColor = MaterialTheme.colorScheme.primary
                    ) {
                        Text("Build Route", modifier = Modifier.padding(horizontal = 16.dp))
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
                modifier = Modifier.fillMaxSize(),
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
                    modifier = Modifier.fillMaxSize(),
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
