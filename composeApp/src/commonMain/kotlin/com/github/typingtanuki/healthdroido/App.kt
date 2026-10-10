package com.github.typingtanuki.healthdroido

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

enum class HealthCategory(val title: String) {
    Activity("Activity"),
    Sleep("Sleep"),
    Vitals("Vitals"),
    Body("Body"),
}

data class HealthWidget(val title: String, val value: String?, val recordedAt: String?, val hasPermission: Boolean)
data class SleepDay(val label: String, val hours: Float)

@Composable
fun App(
    widgets: Map<HealthCategory, List<HealthWidget>>,
    permissionsGranted: Map<HealthCategory, Boolean>,
    sleepDays: List<SleepDay>,
    onRequestPermissions: (HealthCategory) -> Unit,
) {
    MaterialTheme {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            Text("healthdroido", style = MaterialTheme.typography.headlineMedium)
            val selectedTab = rememberSaveable { mutableIntStateOf(0) }
            TabRow(selectedTabIndex = selectedTab.intValue) {
                HealthCategory.entries.forEachIndexed { index, category ->
                    Tab(
                        selected = selectedTab.intValue == index,
                        onClick = { selectedTab.intValue = index },
                        text = { Text(category.title) },
                    )
                }
            }
            val category = HealthCategory.entries[selectedTab.intValue]
            if (permissionsGranted[category] != true) {
                Button(
                    onClick = { onRequestPermissions(category) },
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                ) {
                    Text("Allow all ${category.title.lowercase()} permissions")
                }
            }
            LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier.weight(1f).fillMaxWidth().padding(top = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (category == HealthCategory.Sleep) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Card(modifier = Modifier.fillMaxWidth().aspectRatio(2f)) {
                            Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                                Text("Sleep · last 14 nights", style = MaterialTheme.typography.titleMedium)
                                Row(
                                    modifier = Modifier.fillMaxWidth().weight(1f).padding(top = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    sleepDays.forEach { day ->
                                        Column(
                                            modifier = Modifier.weight(1f).fillMaxHeight(),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                        ) {
                                            Box(
                                                modifier = Modifier.weight(1f).fillMaxWidth(),
                                                contentAlignment = Alignment.BottomCenter,
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .width(7.dp)
                                                        .fillMaxHeight((day.hours / 12f).coerceIn(0f, 1f))
                                                        .background(
                                                            MaterialTheme.colorScheme.primary,
                                                            MaterialTheme.shapes.small,
                                                        ),
                                                )
                                            }
                                            Text(day.label, style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                widgets[category].orEmpty().forEach { widget ->
                    item {
                        Card(modifier = Modifier.fillMaxWidth().aspectRatio(1f)) {
                            Column(
                                modifier = Modifier.fillMaxSize().padding(12.dp),
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Text(widget.title, style = MaterialTheme.typography.titleSmall)
                                Text(
                                    widget.value ?: if (widget.hasPermission) "No record" else "Permission needed",
                                    style = MaterialTheme.typography.headlineSmall,
                                    modifier = Modifier.padding(top = 8.dp),
                                )
                                widget.recordedAt?.let {
                                    Text(it, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
