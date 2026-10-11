package com.github.typingtanuki.healthdroido

import androidx.compose.ui.window.ComposeUIViewController

fun MainViewController() = ComposeUIViewController {
    App(
        widgets = emptyMap(),
        permissionsGranted = emptyMap(),
        sleepDays = emptyList(),
        onRequestPermissions = {},
        healthConnectStatus = HealthConnectStatus.AndroidOnly,
    )
}
