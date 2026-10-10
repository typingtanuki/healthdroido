package com.github.typingtanuki.healthdroido

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun App(steps: Long?, onRequestStepAccess: () -> Unit) {
    MaterialTheme {
        Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
            Text("healthdroido", style = MaterialTheme.typography.headlineMedium)
            if (steps == null) {
                Button(onClick = onRequestStepAccess, modifier = Modifier.padding(top = 16.dp)) {
                    Text("Allow step access")
                }
                Text("You can use the app without sharing health data.", modifier = Modifier.padding(top = 8.dp))
            } else {
                Dashboard(steps, Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun Dashboard(steps: Long, modifier: Modifier) {
    BoxWithConstraints(modifier = modifier.fillMaxWidth().padding(top = 16.dp)) {
        val cellSize = (minOf(maxWidth, maxHeight) / 2 - 16.dp).coerceAtLeast(0.dp)
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            items(listOf(steps)) { value ->
                Card(modifier = Modifier.width(cellSize).aspectRatio(1f)) {
                    Column(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.Center) {
                        Text(value.toString(), style = MaterialTheme.typography.headlineLarge)
                        Text("Steps today")
                    }
                }
            }
        }
    }
}
