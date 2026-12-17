package com.github.typingtanuki.healthdroido

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object HealthPalette {
    val sky = Color(0xFF8ECAE6)
    val cyan = Color(0xFF219EBC)
    val navy = Color(0xFF023047)
    val amber = Color(0xFFFFB703)
    val orange = Color(0xFFFB8500)

    val green = Color(0xFF59C98A)
    val purple = Color(0xFFBA9FFB)
    val card = cyan.copy(alpha = 0.12f)
    val widget = card
    val secondaryText = Color(0xFFC7D3DA)

    val colorScheme =
        darkColorScheme(
            primary = amber,
            onPrimary = navy,
            primaryContainer = orange,
            onPrimaryContainer = navy,
            secondary = orange,
            onSecondary = navy,
            secondaryContainer = card,
            onSecondaryContainer = sky,
            tertiary = sky,
            onTertiary = navy,
            tertiaryContainer = card,
            onTertiaryContainer = sky,
            background = navy,
            onBackground = sky,
            surface = navy,
            onSurface = sky,
            surfaceVariant = card,
            onSurfaceVariant = secondaryText,
            inverseSurface = sky,
            inverseOnSurface = navy,
            inversePrimary = amber,
            surfaceBright = card,
            surfaceContainer = card,
            surfaceContainerHigh = card,
            surfaceContainerHighest = card,
            surfaceContainerLow = card,
            surfaceContainerLowest = navy,
            surfaceDim = navy,
            primaryFixed = amber,
            primaryFixedDim = amber,
            onPrimaryFixed = navy,
            onPrimaryFixedVariant = navy,
            secondaryFixed = orange,
            secondaryFixedDim = orange,
            onSecondaryFixed = navy,
            onSecondaryFixedVariant = navy,
            tertiaryFixed = sky,
            tertiaryFixedDim = sky,
            onTertiaryFixed = navy,
            onTertiaryFixedVariant = navy,
            scrim = navy.copy(alpha = 0.32f),
            error = orange,
            onError = navy,
            errorContainer = orange,
            onErrorContainer = navy,
            outline = cyan,
            outlineVariant = cyan.copy(alpha = 0.6f),
            surfaceTint = amber,
        )
}

@Composable
fun HealthTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = HealthPalette.colorScheme,
        content = content,
    )
}
