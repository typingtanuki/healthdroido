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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

data class SleepDay(val label: String, val hours: Float)

@Composable
fun App(
    steps: Long?,
    sleep: List<SleepDay>?,
    onRequestStepAccess: () -> Unit,
    onRequestSleepAccess: () -> Unit,
) {
    MaterialTheme {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            Text("healthdroido", style = MaterialTheme.typography.headlineMedium)
            Dashboard(steps, sleep, onRequestStepAccess, onRequestSleepAccess, Modifier.weight(1f))
        }
    }
}

@Composable
private fun Dashboard(
    steps: Long?,
    sleep: List<SleepDay>?,
    onRequestStepAccess: () -> Unit,
    onRequestSleepAccess: () -> Unit,
    modifier: Modifier,
) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = modifier.fillMaxWidth().padding(top = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item {
            Card(modifier = Modifier.fillMaxWidth().aspectRatio(1f)) {
                if (steps == null) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(16.dp),
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text("Steps")
                        Button(onClick = onRequestStepAccess, modifier = Modifier.padding(top = 8.dp)) {
                            Text("Allow access")
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(16.dp),
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(steps.toString(), style = MaterialTheme.typography.headlineLarge)
                        Text("Steps today")
                    }
                }
            }
        }
        item(span = { GridItemSpan(maxLineSpan) }) {
            Card(modifier = Modifier.fillMaxWidth().aspectRatio(2f)) {
                Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                    Text("Sleep · last 14 nights", style = MaterialTheme.typography.titleMedium)
                    if (sleep == null) {
                        Button(onClick = onRequestSleepAccess, modifier = Modifier.padding(top = 8.dp)) {
                            Text("Allow access")
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth().weight(1f).padding(top = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            sleep.forEach { day ->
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
                                                .background(MaterialTheme.colorScheme.primary, MaterialTheme.shapes.small),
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
    }
}
