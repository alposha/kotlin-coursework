package com.example.coursework.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.coursework.domain.model.Poi
import com.example.coursework.domain.model.PoiCategory

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PoiListSheet(
    pois: List<Poi>,
    totalPois: Int,
    selectedCategories: Set<PoiCategory>,
    onCategoryToggle: (PoiCategory) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 8.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // Header with count
            Text(
                text = if (selectedCategories.isEmpty()) {
                    "Найдено объектов: $totalPois"
                } else {
                    "Показано: ${pois.size} из $totalPois"
                },
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(bottom = 8.dp)
            )

            // Filter chips
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(bottom = 16.dp)
            ) {
                items(PoiCategory.entries) { category ->
                    FilterChip(
                        selected = category in selectedCategories,
                        onClick = { onCategoryToggle(category) },
                        label = { Text("${category.icon} ${category.displayName}") }
                    )
                }
            }

            // POI list
            if (pois.isEmpty()) {
                Text(
                    text = "Нет объектов в выбранных категориях",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(pois) { poi ->
                        PoiItem(poi = poi)
                    }
                }
            }
        }
    }
}

@Composable
private fun PoiItem(poi: Poi) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp)
        ) {
            Text(
                text = poi.name,
                style = MaterialTheme.typography.bodyLarge
            )
            if (poi.type.isNotEmpty()) {
                Text(
                    text = poi.type,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
