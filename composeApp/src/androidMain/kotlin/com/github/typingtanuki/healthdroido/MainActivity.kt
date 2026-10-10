package com.github.typingtanuki.healthdroido

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import androidx.lifecycle.lifecycleScope
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val stepPermission = HealthPermission.getReadPermission(StepsRecord::class)
    private val sleepPermission = HealthPermission.getReadPermission(SleepSessionRecord::class)
    private var steps: Long? = null
    private var sleep: List<SleepDay>? = null
    private var healthClient: HealthConnectClient? = null

    private val permissionRequest = registerForActivityResult(
        PermissionController.createRequestPermissionResultContract(),
    ) { granted ->
        when {
            stepPermission in granted -> loadSteps()
            sleepPermission in granted -> loadSleep()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (HealthConnectClient.getSdkStatus(this, "com.google.android.apps.healthdata") == HealthConnectClient.SDK_AVAILABLE) {
            healthClient = HealthConnectClient.getOrCreate(this)
            lifecycleScope.launch {
                val granted = healthClient!!.permissionController.getGrantedPermissions()
                if (stepPermission in granted) loadSteps()
                if (sleepPermission in granted) loadSleep()
                showApp()
            }
        } else {
            showApp()
        }
    }

    private fun showApp() {
        setContent {
            App(
                steps = steps,
                sleep = sleep,
                onRequestStepAccess = { requestPermission(stepPermission) },
                onRequestSleepAccess = { requestPermission(sleepPermission) },
            )
        }
    }

    private fun requestPermission(permission: String) {
        if (healthClient != null) permissionRequest.launch(setOf(permission))
    }

    private fun loadSteps() {
        val client = healthClient ?: return showApp()
        lifecycleScope.launch {
            val today = LocalDate.now()
            val start = today.atStartOfDay(ZoneId.systemDefault()).toInstant()
            steps = client.aggregate(
                AggregateRequest(setOf(StepsRecord.COUNT_TOTAL), TimeRangeFilter.between(start, Instant.now())),
            )[StepsRecord.COUNT_TOTAL] ?: 0L
            showApp()
        }
    }

    private fun loadSleep() {
        val client = healthClient ?: return showApp()
        lifecycleScope.launch {
            val today = LocalDate.now()
            val zone = ZoneId.systemDefault()
            val start = today.minusDays(13).atStartOfDay(zone).toInstant()
            val end = Instant.now()
            val sessions = client.readRecords(
                ReadRecordsRequest(SleepSessionRecord::class, TimeRangeFilter.between(start, end)),
            ).records
            sleep = (0..13).map { offset ->
                val day = today.minusDays((13 - offset).toLong())
                val seconds = sessions.filter { it.startTime.atZone(zone).toLocalDate() == day }
                    .sumOf { java.time.Duration.between(it.startTime, it.endTime).seconds }
                SleepDay(day.dayOfMonth.toString(), seconds / 3600f)
            }
            showApp()
        }
    }
}
