package com.github.typingtanuki.healthdroido

import androidx.compose.ui.window.ComposeUIViewController

fun MainViewController() = ComposeUIViewController { App(steps = null, sleep = null, onRequestStepAccess = {}, onRequestSleepAccess = {}) }
