package com.github.typingtanuki.healthdroido

import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application

fun main() =
    application {
        Window(onCloseRequest = ::exitApplication, title = "healthdroido") {
            App(
                widgets = emptyMap(),
                permissionsGranted = emptyMap(),
                sleepDays = emptyList(),
                onRequestPermissions = {},
                healthConnectStatus = HealthConnectStatus.AndroidOnly,
            )
        }
    }
