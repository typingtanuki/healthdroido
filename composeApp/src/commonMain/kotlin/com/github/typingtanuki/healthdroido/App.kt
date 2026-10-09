package com.github.typingtanuki.healthdroido

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@Composable
fun App() {
    MaterialTheme {
        Column(modifier = Modifier.fillMaxSize().padding(24.dp)) {
            Text("healthdroido", style = MaterialTheme.typography.headlineMedium)
            Text("Your health data, in one place.")
            Text("Android Health and connected providers will appear here.")
        }
    }
}
