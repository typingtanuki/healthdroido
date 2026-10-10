package com.github.typingtanuki.healthdroido

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.time.TimeRangeFilter
import androidx.lifecycle.lifecycleScope
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val stepPermission = HealthPermission.getReadPermission(StepsRecord::class)
    private var steps: Long? = null
    private var healthClient: HealthConnectClient? = null

    private val permissionRequest = registerForActivityResult(
        PermissionController.createRequestPermissionResultContract(),
    ) { granted ->
        if (stepPermission in granted) loadSteps()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (HealthConnectClient.getSdkStatus(this, "com.google.android.apps.healthdata") == HealthConnectClient.SDK_AVAILABLE) {
            healthClient = HealthConnectClient.getOrCreate(this)
            lifecycleScope.launch {
                if (stepPermission in healthClient!!.permissionController.getGrantedPermissions()) loadSteps()
                else showApp()
            }
        } else {
            showApp()
        }
    }

    private fun showApp() {
        setContent {
            App(steps = steps) {
                healthClient?.let { permissionRequest.launch(setOf(stepPermission)) }
            }
        }
    }

    private fun loadSteps() {
        val client = healthClient ?: return showApp()
        lifecycleScope.launch {
            val today = LocalDate.now()
            val start = today.atStartOfDay(ZoneId.systemDefault()).toInstant()
            val end = Instant.now()
            steps = client.aggregate(
                AggregateRequest(setOf(StepsRecord.COUNT_TOTAL), TimeRangeFilter.between(start, end)),
            )[StepsRecord.COUNT_TOTAL] ?: 0L
            showApp()
        }
    }
}
