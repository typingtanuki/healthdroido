package com.github.typingtanuki.healthdroido

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.BasalMetabolicRateRecord
import androidx.health.connect.client.records.BloodGlucoseRecord
import androidx.health.connect.client.records.BloodPressureRecord
import androidx.health.connect.client.records.BodyFatRecord
import androidx.health.connect.client.records.BodyTemperatureRecord
import androidx.health.connect.client.records.BodyWaterMassRecord
import androidx.health.connect.client.records.BoneMassRecord
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ElevationGainedRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.FloorsClimbedRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.HeightRecord
import androidx.health.connect.client.records.LeanBodyMassRecord
import androidx.health.connect.client.records.OxygenSaturationRecord
import androidx.health.connect.client.records.Record
import androidx.health.connect.client.records.RespiratoryRateRecord
import androidx.health.connect.client.records.RestingHeartRateRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.TotalCaloriesBurnedRecord
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import androidx.lifecycle.lifecycleScope
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.reflect.KClass
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val permissionsByCategory by lazy {
        mapOf(
            HealthCategory.Activity to setOf(
                HealthPermission.getReadPermission(StepsRecord::class),
                HealthPermission.getReadPermission(DistanceRecord::class),
                HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class),
                HealthPermission.getReadPermission(TotalCaloriesBurnedRecord::class),
                HealthPermission.getReadPermission(FloorsClimbedRecord::class),
                HealthPermission.getReadPermission(ElevationGainedRecord::class),
                HealthPermission.getReadPermission(ExerciseSessionRecord::class),
            ),
            HealthCategory.Sleep to setOf(HealthPermission.getReadPermission(SleepSessionRecord::class)),
            HealthCategory.Vitals to setOf(
                HealthPermission.getReadPermission(HeartRateRecord::class),
                HealthPermission.getReadPermission(RestingHeartRateRecord::class),
                HealthPermission.getReadPermission(BloodPressureRecord::class),
                HealthPermission.getReadPermission(BloodGlucoseRecord::class),
                HealthPermission.getReadPermission(OxygenSaturationRecord::class),
                HealthPermission.getReadPermission(RespiratoryRateRecord::class),
                HealthPermission.getReadPermission(BodyTemperatureRecord::class),
            ),
            HealthCategory.Body to setOf(
                HealthPermission.getReadPermission(WeightRecord::class),
                HealthPermission.getReadPermission(HeightRecord::class),
                HealthPermission.getReadPermission(BodyFatRecord::class),
                HealthPermission.getReadPermission(LeanBodyMassRecord::class),
                HealthPermission.getReadPermission(BoneMassRecord::class),
                HealthPermission.getReadPermission(BodyWaterMassRecord::class),
                HealthPermission.getReadPermission(BasalMetabolicRateRecord::class),
            ),
        )
    }
    private var widgets = emptyMap<HealthCategory, List<HealthWidget>>()
    private var sleepDays = emptyList<SleepDay>()
    private var permissionsGranted = emptyMap<HealthCategory, Boolean>()
    private var healthClient: HealthConnectClient? = null

    private val permissionRequest = registerForActivityResult(
        PermissionController.createRequestPermissionResultContract(),
    ) {
        lifecycleScope.launch { refreshData() }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (HealthConnectClient.getSdkStatus(this, "com.google.android.apps.healthdata") == HealthConnectClient.SDK_AVAILABLE) {
            healthClient = HealthConnectClient.getOrCreate(this)
            lifecycleScope.launch { refreshData() }
        } else {
            showApp()
        }
    }

    private fun showApp() {
        setContent {
            App(
                widgets = widgets,
                permissionsGranted = permissionsGranted,
                sleepDays = sleepDays,
                onRequestPermissions = { category ->
                    lifecycleScope.launch {
                        val missing = permissionsByCategory.getValue(category) -
                            healthClient?.permissionController?.getGrantedPermissions().orEmpty()
                        if (missing.isNotEmpty()) permissionRequest.launch(missing)
                    }
                },
            )
        }
    }

    private suspend fun refreshData() {
        val client = healthClient ?: return showApp()
        val granted = client.permissionController.getGrantedPermissions()
        permissionsGranted = permissionsByCategory.mapValues { (_, permissions) -> permissions.all { it in granted } }
        val zone = ZoneId.systemDefault()
        val timeFormat = DateTimeFormatter.ofPattern("M/d HH:mm")

        suspend fun <T : Record> widget(
            title: String,
            permission: String,
            type: KClass<T>,
            timestamp: (T) -> Instant,
            value: (T) -> String,
        ): HealthWidget {
            val hasPermission = permission in granted
            val record = if (hasPermission) latest(type, timestamp) else null
            return HealthWidget(
                title = title,
                value = record?.let(value),
                recordedAt = record?.let { timestamp(it).atZone(zone).format(timeFormat) },
                hasPermission = hasPermission,
            )
        }

        widgets = mapOf(
            HealthCategory.Activity to listOf(
                stepsWidget(granted),
                widget("Distance", HealthPermission.getReadPermission(DistanceRecord::class), DistanceRecord::class, { it.endTime }) {
                    "${"%.1f".format(it.distance.inKilometers)} km"
                },
                widget("Active calories", HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class), ActiveCaloriesBurnedRecord::class, { it.endTime }) {
                    "${it.energy.inKilocalories.toInt()} kcal"
                },
                widget("Total calories", HealthPermission.getReadPermission(TotalCaloriesBurnedRecord::class), TotalCaloriesBurnedRecord::class, { it.endTime }) {
                    "${it.energy.inKilocalories.toInt()} kcal"
                },
                widget("Floors climbed", HealthPermission.getReadPermission(FloorsClimbedRecord::class), FloorsClimbedRecord::class, { it.endTime }) {
                    "${it.floors} floors"
                },
                widget("Elevation gained", HealthPermission.getReadPermission(ElevationGainedRecord::class), ElevationGainedRecord::class, { it.endTime }) {
                    "${"%.1f".format(it.elevation.inMeters)} m"
                },
                widget("Exercise", HealthPermission.getReadPermission(ExerciseSessionRecord::class), ExerciseSessionRecord::class, { it.endTime }) {
                    it.title?.takeIf(String::isNotBlank) ?: "Workout"
                },
            ),
            HealthCategory.Sleep to listOf(sleepWidget(granted, zone, timeFormat)),
            HealthCategory.Vitals to listOf(
                widget("Heart rate", HealthPermission.getReadPermission(HeartRateRecord::class), HeartRateRecord::class, { it.endTime }) {
                    it.samples.maxByOrNull { sample -> sample.time }?.let { sample -> "${sample.beatsPerMinute} bpm" } ?: "No samples"
                },
                widget("Resting heart rate", HealthPermission.getReadPermission(RestingHeartRateRecord::class), RestingHeartRateRecord::class, { it.time }) {
                    "${it.beatsPerMinute} bpm"
                },
                widget("Blood pressure", HealthPermission.getReadPermission(BloodPressureRecord::class), BloodPressureRecord::class, { it.time }) {
                    "${it.systolic.inMillimetersOfMercury.toInt()}/${it.diastolic.inMillimetersOfMercury.toInt()} mmHg"
                },
                widget("Blood glucose", HealthPermission.getReadPermission(BloodGlucoseRecord::class), BloodGlucoseRecord::class, { it.time }) {
                    "${"%.1f".format(it.level.inMillimolesPerLiter)} mmol/L"
                },
                widget("Oxygen saturation", HealthPermission.getReadPermission(OxygenSaturationRecord::class), OxygenSaturationRecord::class, { it.time }) {
                    "${"%.0f".format(it.percentage.value)}%"
                },
                widget("Respiratory rate", HealthPermission.getReadPermission(RespiratoryRateRecord::class), RespiratoryRateRecord::class, { it.time }) {
                    "${"%.1f".format(it.rate)} breaths/min"
                },
                widget("Body temperature", HealthPermission.getReadPermission(BodyTemperatureRecord::class), BodyTemperatureRecord::class, { it.time }) {
                    "${"%.1f".format(it.temperature.inCelsius)} °C"
                },
            ),
            HealthCategory.Body to listOf(
                widget("Weight", HealthPermission.getReadPermission(WeightRecord::class), WeightRecord::class, { it.time }) {
                    "${"%.1f".format(it.weight.inKilograms)} kg"
                },
                widget("Height", HealthPermission.getReadPermission(HeightRecord::class), HeightRecord::class, { it.time }) {
                    "${"%.0f".format(it.height.inMeters * 100)} cm"
                },
                widget("Body fat", HealthPermission.getReadPermission(BodyFatRecord::class), BodyFatRecord::class, { it.time }) {
                    "${"%.1f".format(it.percentage.value)}%"
                },
                widget("Lean body mass", HealthPermission.getReadPermission(LeanBodyMassRecord::class), LeanBodyMassRecord::class, { it.time }) {
                    "${"%.1f".format(it.mass.inKilograms)} kg"
                },
                widget("Bone mass", HealthPermission.getReadPermission(BoneMassRecord::class), BoneMassRecord::class, { it.time }) {
                    "${"%.1f".format(it.mass.inKilograms)} kg"
                },
                widget("Body water mass", HealthPermission.getReadPermission(BodyWaterMassRecord::class), BodyWaterMassRecord::class, { it.time }) {
                    "${"%.1f".format(it.mass.inKilograms)} kg"
                },
                widget("Basal metabolic rate", HealthPermission.getReadPermission(BasalMetabolicRateRecord::class), BasalMetabolicRateRecord::class, { it.time }) {
                    "${it.basalMetabolicRate.inKilocaloriesPerDay.toInt()} kcal/day"
                },
            ),
        )
        showApp()
    }

    private suspend fun stepsWidget(granted: Set<String>): HealthWidget {
        val permission = HealthPermission.getReadPermission(StepsRecord::class)
        if (permission !in granted) return HealthWidget("Steps", null, null, false)
        val client = healthClient ?: return HealthWidget("Steps", null, null, false)
        val now = Instant.now()
        val start = LocalDate.now().atStartOfDay(ZoneId.systemDefault()).toInstant()
        val count = client.aggregate(
            androidx.health.connect.client.request.AggregateRequest(
                setOf(StepsRecord.COUNT_TOTAL),
                TimeRangeFilter.between(start, now),
            ),
        )[StepsRecord.COUNT_TOTAL] ?: 0L
        return HealthWidget("Steps today", "$count steps", now.atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("M/d HH:mm")), true)
    }

    private suspend fun sleepWidget(
        granted: Set<String>,
        zone: ZoneId,
        timeFormat: DateTimeFormatter,
    ): HealthWidget {
        val permission = HealthPermission.getReadPermission(SleepSessionRecord::class)
        val hasPermission = permission in granted
        if (!hasPermission) {
            sleepDays = emptyList()
            return HealthWidget("Sleep session", null, null, false)
        }

        val client = healthClient ?: return HealthWidget("Sleep session", null, null, false)
        val today = LocalDate.now()
        val now = Instant.now()
        val firstDay = today.minusDays(13)
        val sessions = client.readRecords(
            ReadRecordsRequest(
                SleepSessionRecord::class,
                TimeRangeFilter.between(firstDay.atStartOfDay(zone).toInstant(), now),
            ),
        ).records.distinctBy { it.startTime to it.endTime }
        sleepDays = (0..13).map { offset ->
            val day = firstDay.plusDays(offset.toLong())
            val hours = sessions.filter { it.startTime.atZone(zone).toLocalDate() == day }
                .sumOf { Duration.between(it.startTime, it.endTime).seconds } / 3600f
            SleepDay(day.dayOfMonth.toString(), hours)
        }
        val latest = sessions.maxByOrNull { it.endTime }
        val duration = latest?.let { Duration.between(it.startTime, it.endTime) }
        return HealthWidget(
            "Last sleep",
            duration?.let { "${it.toHours()}h ${it.toMinutes() % 60}m" },
            latest?.startTime?.atZone(zone)?.format(timeFormat),
            true,
        )
    }

    private suspend fun <T : Record> latest(type: KClass<T>, timestamp: (T) -> Instant): T? {
        val client = healthClient ?: return null
        val now = Instant.now()
        return client.readRecords(
            ReadRecordsRequest(
                type,
                TimeRangeFilter.between(now.minus(Duration.ofDays(29)), now),
                ascendingOrder = false,
                pageSize = 1,
            ),
        ).records.maxByOrNull(timestamp)
    }
}
