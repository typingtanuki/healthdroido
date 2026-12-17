package com.github.typingtanuki.healthdroido

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.HealthConnectFeatures
import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.aggregate.AggregateMetric
import androidx.health.connect.client.feature.ExperimentalPersonalHealthRecordApi
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.ActivityIntensityRecord
import androidx.health.connect.client.records.BasalMetabolicRateRecord
import androidx.health.connect.client.records.BloodGlucoseRecord
import androidx.health.connect.client.records.BloodPressureRecord
import androidx.health.connect.client.records.BodyFatRecord
import androidx.health.connect.client.records.BodyTemperatureMeasurementLocation
import androidx.health.connect.client.records.BodyTemperatureRecord
import androidx.health.connect.client.records.BodyWaterMassRecord
import androidx.health.connect.client.records.BoneMassRecord
import androidx.health.connect.client.records.CyclingPedalingCadenceRecord
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ElevationGainedRecord
import androidx.health.connect.client.records.ExerciseSegment
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.FloorsClimbedRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.HeartRateVariabilityRmssdRecord
import androidx.health.connect.client.records.HeightRecord
import androidx.health.connect.client.records.HydrationRecord
import androidx.health.connect.client.records.LeanBodyMassRecord
import androidx.health.connect.client.records.MindfulnessSessionRecord
import androidx.health.connect.client.records.NutritionRecord
import androidx.health.connect.client.records.OxygenSaturationRecord
import androidx.health.connect.client.records.PlannedExerciseSessionRecord
import androidx.health.connect.client.records.PowerRecord
import androidx.health.connect.client.records.Record
import androidx.health.connect.client.records.RespiratoryRateRecord
import androidx.health.connect.client.records.RestingHeartRateRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.SpeedRecord
import androidx.health.connect.client.records.StepsCadenceRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.TotalCaloriesBurnedRecord
import androidx.health.connect.client.records.Vo2MaxRecord
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.records.WheelchairPushesRecord
import androidx.health.connect.client.request.AggregateGroupByDurationRequest
import androidx.health.connect.client.request.AggregateGroupByPeriodRequest
import androidx.health.connect.client.request.ReadRecordsRequest
import androidx.health.connect.client.time.TimeRangeFilter
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.DayOfWeek
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.Period
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.ResolverStyle
import java.time.temporal.TemporalAdjusters
import java.util.UUID
import kotlin.math.roundToInt
import kotlin.reflect.KClass

@OptIn(ExperimentalPersonalHealthRecordApi::class)
class MainActivity : ComponentActivity() {
    companion object {
        const val EXTRA_OPEN_DETECTED_TAB = "open_detected_tab"
        const val EXTRA_OPEN_MEDICATION_TAB = "open_medication_tab"
        private const val PENDING_POST_NOTIFICATION_FLOW = "pending_post_notification_flow"
        private const val PENDING_TRACKING_WORKOUT = "pending_tracking_workout"
        private const val SLEEP_OPPORTUNITY_GOAL_HOURS = "sleep_opportunity_goal_hours"
        private const val PRE_SLEEP_APP_USE_ENABLED = "pre_sleep_app_use_enabled"
        private const val HEART_RATE_WARNING_SETTING_KEY = "heart_rate_warning_threshold_bpm"
    }

    private enum class PostNotificationPermissionFlow {
        TRACKING,
        STEP_TARGET,
        SETTINGS,
        HEALTH_INSIGHTS,
        HIGH_HEART_RATE,
    }

    private val permissionsByCategory by lazy {
        mapOf(
            HealthCategory.Activity to
                setOf(
                    HealthPermission.getReadPermission(StepsRecord::class),
                    HealthPermission.getReadPermission(DistanceRecord::class),
                    HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class),
                    HealthPermission.getReadPermission(TotalCaloriesBurnedRecord::class),
                    HealthPermission.getReadPermission(FloorsClimbedRecord::class),
                    HealthPermission.getReadPermission(ElevationGainedRecord::class),
                    HealthPermission.getReadPermission(ExerciseSessionRecord::class),
                ),
            HealthCategory.Sleep to setOf(HealthPermission.getReadPermission(SleepSessionRecord::class)),
            HealthCategory.Vitals to
                setOf(
                    HealthPermission.getReadPermission(SleepSessionRecord::class),
                    HealthPermission.getReadPermission(HeartRateRecord::class),
                    HealthPermission.getReadPermission(HeartRateVariabilityRmssdRecord::class),
                    HealthPermission.getReadPermission(RestingHeartRateRecord::class),
                    HealthPermission.getReadPermission(BloodPressureRecord::class),
                    HealthPermission.getReadPermission(BloodGlucoseRecord::class),
                    HealthPermission.getReadPermission(OxygenSaturationRecord::class),
                    HealthPermission.getReadPermission(RespiratoryRateRecord::class),
                    HealthPermission.getReadPermission(BodyTemperatureRecord::class),
                    HealthPermission.getReadPermission(Vo2MaxRecord::class),
                ),
            HealthCategory.Body to
                setOf(
                    HealthPermission.getReadPermission(WeightRecord::class),
                    HealthPermission.getReadPermission(HeightRecord::class),
                    HealthPermission.getReadPermission(BodyFatRecord::class),
                    HealthPermission.getReadPermission(LeanBodyMassRecord::class),
                    HealthPermission.getReadPermission(BoneMassRecord::class),
                    HealthPermission.getReadPermission(BodyWaterMassRecord::class),
                    HealthPermission.getReadPermission(BasalMetabolicRateRecord::class),
                ),
            HealthCategory.Wellness to emptySet(),
        )
    }
    private var widgets = emptyMap<HealthCategory, List<HealthWidget>>()
    private var wellnessWidgets = emptyList<HealthWidget>()
    private var healthConnectWellnessWidgets = emptyList<HealthWidget>()
    private var screenTimeSleepWidget by mutableStateOf(
        HealthWidget(
            "Screen time + sleep · exploratory",
            null,
            "Requires Usage access and Health Connect sleep access.",
            false,
        ),
    )
    private var sleepAppUse24HourWidget by mutableStateOf(
        HealthWidget(
            "Sleep + app use · 24h",
            null,
            "Requires Usage access for foreground-app time and Health Connect Sleep read access for sleep duration.",
            false,
        ),
    )
    private var healthConnectWorkouts by mutableStateOf(emptyList<HealthConnectWorkoutSummary>())
    private var healthConnectPlannedWorkouts by mutableStateOf(emptyList<HealthConnectPlannedWorkoutSummary>())
    private var weatherSleepWidget =
        HealthWidget(
            "Weather + sleep · exploratory",
            null,
            "Enable hourly weather context to compare local temperature samples with recorded sleep.",
            true,
            hasData = false,
            comparisonCoverage = "Checking weather collection status",
        )
    private var sleepDays = emptyList<SleepDay>()
    private var permissionsGranted = emptyMap<HealthCategory, Boolean>()
    private var historyDays = 14
    private var selectedJournalWeekStart by mutableStateOf(journalWeekStart(LocalDate.now()))
    private var journalDays by mutableStateOf(emptyList<JournalDay>())
    private var dailyContextEntries by mutableStateOf(emptyMap<LocalDate, DailyContextEntry>())
    private var dailyOverviewDays by mutableStateOf(emptyList<JournalDay>())
    private var dailyOverviewLoading by mutableStateOf(false)
    private var dailyOverviewDate: LocalDate? = null
    private var nextAlarmStatus by mutableStateOf<NextAlarmStatus>(NextAlarmStatus.Loading)
    private var nextAlarmReceiverRegistered = false
    private var dailyOverviewLoadGeneration = 0
    private var dailyOverviewJob: Job? = null
    private var loadedJournalWeek: LocalDate? = null
    private var journalPageRequested = false
    private var journalLoading by mutableStateOf(false)
    private var journalLoadGeneration = 0
    private var medicationScanMessage by mutableStateOf<String?>(null)
    private var healthConnectMedicationLoading by mutableStateOf(false)
    private var healthConnectMedicationMessage by mutableStateOf<String?>(null)
    private var healthConnectMedicationRecords by mutableStateOf(emptyList<HealthConnectMedicationSummary>())
    private var healthConnectMedicationPermissionGranted by mutableStateOf(false)
    private var healthConnectMedicationFeatureAvailable by mutableStateOf<Boolean?>(null)
    private val pendingMedicationQrPayloads = mutableListOf<String>()
    private var healthConnectStatus = HealthConnectStatus.Unavailable
    private var healthClient: HealthConnectClient? = null
    private var historyAccessAvailable = false
    private var historyAccessGranted = false
    private var activityIntensityFeatureAvailable = false
    private var activityIntensityPermissionGranted = false
    private var workoutPowerPermissionGranted = false
    private var workoutSpeedPermissionGranted = false
    private var runningCadencePermissionGranted = false
    private var hydrationPermissionGranted = false
    private var nutritionPermissionGranted = false
    private var mindfulnessPermissionGranted = false
    private var mindfulnessFeatureAvailable = false
    private var plannedExerciseFeatureAvailable: Boolean? = null
    private var plannedExercisePermissionGranted = false
    private var plannedExerciseReadFailed = false
    private var wheelchairPushesPermissionGranted = false
    private var stepTargetBackgroundReadAvailable by mutableStateOf(false)
    private var stepTargetStepPermissionGranted by mutableStateOf(false)
    private var stepTargetBackgroundPermissionGranted by mutableStateOf(false)
    private var stepTargetNotificationsEnabled by mutableStateOf(false)
    private val workoutPowerReadPermission by lazy { HealthPermission.getReadPermission(PowerRecord::class) }
    private val workoutSpeedReadPermission by lazy { HealthPermission.getReadPermission(SpeedRecord::class) }
    private val runningCadenceReadPermission by lazy { HealthPermission.getReadPermission(StepsCadenceRecord::class) }
    private val hydrationReadPermission by lazy { HealthPermission.getReadPermission(HydrationRecord::class) }
    private val nutritionReadPermission by lazy { HealthPermission.getReadPermission(NutritionRecord::class) }
    private val mindfulnessReadPermission by lazy {
        HealthPermission.getReadPermission(
            MindfulnessSessionRecord::class,
        )
    }
    private val activityIntensityReadPermission by lazy {
        HealthPermission.getReadPermission(ActivityIntensityRecord::class)
    }
    private val plannedExerciseReadPermission by lazy {
        HealthPermission.getReadPermission(PlannedExerciseSessionRecord::class)
    }
    private val wheelchairPushesReadPermission by lazy {
        HealthPermission.getReadPermission(WheelchairPushesRecord::class)
    }
    private var pendingWorkoutStart = false
    private var pendingWeatherStart = false
    private var stepTarget: Long? = null
    private var sleepOpportunityGoalHours by mutableStateOf<Int?>(null)
    private var preSleepAppUseEnabled by mutableStateOf(false)
    private var hiddenWidgetIds by mutableStateOf(emptySet<String>())
    private var healthInsightsEnabled by mutableStateOf(false)
    private var healthInsightNotificationsEnabled by mutableStateOf(false)
    private var heartRateWarningThresholdBpm by mutableStateOf<Int?>(null)
    private var latestHeartRateReading by mutableStateOf<HeartRateReading?>(null)
    private var metricsLoading = false
    private var metricsLoadError: String? = null
    private var refreshJob: Job? = null
    private var journalRefreshJob: Job? = null
    private val weatherSamplesListener =
        SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
            if (key == "weather_samples") {
                runOnUiThread {
                    if (!isFinishing && !isDestroyed) showApp()
                }
            }
        }
    private val nextAlarmClockReceiver =
        object : BroadcastReceiver() {
            override fun onReceive(
                context: Context,
                intent: Intent,
            ) {
                if (intent.action == AlarmManager.ACTION_NEXT_ALARM_CLOCK_CHANGED) refreshNextAlarmClock()
            }
        }
    private var wellnessRefreshJob: Job? = null
    private var refreshAgain = false
    private var detectedTabRequest = 0
    private var medicationTabRequest = 0
    private var medicationNotificationPermissionDenied = false

    private val postNotificationPermissionRequest =
        registerForActivityResult(
            ActivityResultContracts.RequestPermission(),
        ) { granted ->
            val preferences = getSharedPreferences("healthdroido_settings", MODE_PRIVATE)
            val flow = preferences.getString(PENDING_POST_NOTIFICATION_FLOW, null)
            val workout = preferences.getBoolean(PENDING_TRACKING_WORKOUT, false)
            preferences.edit().remove(PENDING_POST_NOTIFICATION_FLOW).apply()
            when (flow) {
                PostNotificationPermissionFlow.TRACKING.name -> {
                    pendingWorkoutStart = workout
                    requestLocationPermission()
                }
                PostNotificationPermissionFlow.STEP_TARGET.name -> {
                    if (granted) requestStepTargetHealthPermissions() else showApp()
                }
                PostNotificationPermissionFlow.SETTINGS.name -> {
                    medicationNotificationPermissionDenied = !granted
                    showApp()
                }
                PostNotificationPermissionFlow.HEALTH_INSIGHTS.name -> {
                    healthInsightNotificationsEnabled = granted
                    preferences.edit().putBoolean("health_insight_notifications_enabled", granted).apply()
                    if (granted) requestRefreshData(force = true) else HealthInsightNotifier.clearLastFinding(this)
                    showApp()
                }
                PostNotificationPermissionFlow.HIGH_HEART_RATE.name -> {
                    if (granted) requestRefreshData(force = true)
                    showApp()
                }
                else -> showApp()
            }
        }
    private val healthConnectMedicationPermissionRequest =
        registerForActivityResult(
            PermissionController.createRequestPermissionResultContract(),
        ) { granted ->
            healthConnectMedicationPermissionGranted =
                HealthPermission.PERMISSION_READ_MEDICAL_DATA_MEDICATIONS in granted
            if (healthConnectMedicationPermissionGranted) {
                loadHealthConnectMedicationRecords()
            } else {
                healthConnectMedicationMessage = "Health Connect medication permission was not granted."
                showApp()
            }
        }
    private val healthConnectMedicationSettingsPermissionRequest =
        registerForActivityResult(
            PermissionController.createRequestPermissionResultContract(),
        ) { granted ->
            healthConnectMedicationPermissionGranted =
                HealthPermission.PERMISSION_READ_MEDICAL_DATA_MEDICATIONS in granted
            showApp()
        }
    private val medicationQrScannerRequest =
        registerForActivityResult(
            ActivityResultContracts.StartActivityForResult(),
        ) { result ->
            if (result.resultCode == RESULT_OK) {
                val payloads =
                    result.data
                        ?.getStringArrayListExtra(
                            MedicationQrScannerActivity.EXTRA_PAYLOADS,
                        ).orEmpty()
                handleMedicationQrPayloads(payloads)
            }
        }

    private val locationPermissionRequest =
        registerForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions(),
        ) { grants ->
            val locationGranted =
                grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                    grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
            val weatherStart = pendingWeatherStart
            pendingWeatherStart = false
            if (!locationGranted) {
                getSharedPreferences("healthdroido_settings", MODE_PRIVATE)
                    .edit()
                    .remove(PENDING_TRACKING_WORKOUT)
                    .apply()
                showApp()
            } else if (weatherStart) {
                updateWeatherTracking(true)
            } else {
                pendingWorkoutStart =
                    getSharedPreferences("healthdroido_settings", MODE_PRIVATE)
                        .getBoolean(PENDING_TRACKING_WORKOUT, pendingWorkoutStart)
                startLocationTracking()
            }
        }
    private val settingsLocationPermissionRequest =
        registerForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions(),
        ) { showApp() }
    private val cameraPermissionRequest =
        registerForActivityResult(
            ActivityResultContracts.RequestPermission(),
        ) { showApp() }
    private val activityRecognitionPermissionRequest =
        registerForActivityResult(
            ActivityResultContracts.RequestPermission(),
        ) { granted ->
            val preferences = getSharedPreferences("healthdroido_settings", MODE_PRIVATE)
            val workout = preferences.getBoolean(PENDING_TRACKING_WORKOUT, false)
            preferences
                .edit()
                .putBoolean("activity_recognition_permission_prompted", true)
                .apply()
            pendingWorkoutStart = workout
            if (granted) startLocationTracking() else startLocationTracking(requireMotionRecognition = false)
        }

    private fun requestTrackingPermission(workout: Boolean) {
        getSharedPreferences("healthdroido_settings", MODE_PRIVATE)
            .edit()
            .putBoolean(PENDING_TRACKING_WORKOUT, workout)
            .apply()
        if (hasPostNotificationPermission()) {
            requestLocationPermission()
        } else {
            requestPostNotificationPermission(PostNotificationPermissionFlow.TRACKING)
        }
    }

    private fun requestStepTargetNotificationPermissions() {
        if (hasPostNotificationPermission()) {
            requestStepTargetHealthPermissions()
        } else {
            requestPostNotificationPermission(PostNotificationPermissionFlow.STEP_TARGET)
        }
    }

    private fun hasPostNotificationPermission(): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    private fun requestPostNotificationPermission(flow: PostNotificationPermissionFlow) {
        getSharedPreferences("healthdroido_settings", MODE_PRIVATE)
            .edit()
            .putString(PENDING_POST_NOTIFICATION_FLOW, flow.name)
            .apply()
        postNotificationPermissionRequest.launch(Manifest.permission.POST_NOTIFICATIONS)
    }

    private fun requestStepTargetHealthPermissions() {
        val client = healthClient ?: return showApp()
        if (!stepTargetBackgroundReadAvailable) return showApp()
        lifecycleScope.launch {
            val stepPermission = HealthPermission.getReadPermission(StepsRecord::class)
            val required = setOf(stepPermission, HealthPermission.PERMISSION_READ_HEALTH_DATA_IN_BACKGROUND)
            val missing = required - client.permissionController.getGrantedPermissions()
            if (missing.isNotEmpty()) permissionRequest.launch(missing) else requestRefreshData(force = true)
        }
    }

    private fun requestMedicationNotifications() {
        if (!hasPostNotificationPermission() && !medicationNotificationPermissionDenied) {
            requestPostNotificationPermission(PostNotificationPermissionFlow.SETTINGS)
        } else {
            startActivity(
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, packageName),
            )
        }
    }

    private fun requestLocationPermission() {
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED ||
            checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        ) {
            pendingWorkoutStart =
                getSharedPreferences("healthdroido_settings", MODE_PRIVATE)
                    .getBoolean(PENDING_TRACKING_WORKOUT, pendingWorkoutStart)
            startLocationTracking()
        } else {
            locationPermissionRequest.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                ),
            )
        }
    }

    private fun updateWeatherTracking(enabled: Boolean) {
        WeatherContextStore.setEnabled(this, enabled)
        weatherSleepWidget =
            if (enabled) {
                HealthWidget(
                    "Weather + sleep · exploratory",
                    null,
                    "Collect matched temperature samples before sleep; at least 14 paired nights are required.",
                    true,
                    hasData = false,
                    comparisonCoverage = "Collecting baseline · need 14 paired nights",
                )
            } else {
                HealthWidget(
                    "Weather + sleep · exploratory",
                    null,
                    "Enable hourly weather context to compare local temperature samples with recorded sleep.",
                    true,
                    hasData = false,
                    comparisonCoverage = "Enable hourly weather context",
                )
            }
        if (healthClient == null) showApp() else requestRefreshData(force = true)
    }

    private fun startLocationTracking(requireMotionRecognition: Boolean = true) {
        val workout = pendingWorkoutStart
        if (requireMotionRecognition &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
            checkSelfPermission(Manifest.permission.ACTIVITY_RECOGNITION) != PackageManager.PERMISSION_GRANTED
        ) {
            getSharedPreferences("healthdroido_settings", MODE_PRIVATE)
                .edit()
                .putBoolean("activity_recognition_permission_prompted", true)
                .putBoolean(PENDING_TRACKING_WORKOUT, workout)
                .apply()
            activityRecognitionPermissionRequest.launch(Manifest.permission.ACTIVITY_RECOGNITION)
            return
        }
        pendingWorkoutStart = false
        getSharedPreferences("healthdroido_settings", MODE_PRIVATE)
            .edit()
            .remove(PENDING_TRACKING_WORKOUT)
            .apply()
        val locationManager = getSystemService(LocationManager::class.java)
        val locationEnabled =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                locationManager.isLocationEnabled
            } else {
                locationManager.getProviders(true).isNotEmpty()
            }
        if (locationEnabled) {
            LocationTrackingStore.start(this, workout)
        } else {
            startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
        }
        showApp()
    }

    private val permissionRequest =
        registerForActivityResult(
            PermissionController.createRequestPermissionResultContract(),
        ) {
            requestRefreshData(force = true)
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        dailyContextEntries = DailyContextStore.entries(this)
        LocationTrackingStore.prefs(this).registerOnSharedPreferenceChangeListener(weatherSamplesListener)
        if (intent.getBooleanExtra(EXTRA_OPEN_DETECTED_TAB, false)) detectedTabRequest = 1
        if (intent.getBooleanExtra(EXTRA_OPEN_MEDICATION_TAB, false)) medicationTabRequest = 1
        val settings = getSharedPreferences("healthdroido_settings", MODE_PRIVATE)
        val cachedDashboard = DashboardWidgetCache.read(this)
        widgets = cachedDashboard.widgets
        sleepDays = cachedDashboard.sleepDays
        historyDays = cachedDashboard.historyDays
        stepTarget = settings.getLong("daily_steps_target", 0L).takeIf { validateStepTarget(it) == null }
        sleepOpportunityGoalHours = settings.getInt(SLEEP_OPPORTUNITY_GOAL_HOURS, 0).takeIf { it in 1..24 }
        preSleepAppUseEnabled = settings.getBoolean(PRE_SLEEP_APP_USE_ENABLED, false)
        stepTargetNotificationsEnabled = settings.getBoolean(StepTargetNotificationWorker.KEY_ENABLED, false)
        hiddenWidgetIds = settings.getStringSet("hidden_widgets", emptySet()).orEmpty().toSet()
        healthInsightsEnabled = settings.getBoolean("health_insights_enabled", false)
        healthInsightNotificationsEnabled = settings.getBoolean("health_insight_notifications_enabled", false)
        heartRateWarningThresholdBpm =
            settings
                .getInt(HEART_RATE_WARNING_SETTING_KEY, 0)
                .takeIf { it in MIN_HEART_RATE_WARNING_THRESHOLD_BPM..MAX_HEART_RATE_WARNING_THRESHOLD_BPM }
        healthConnectStatus =
            when (HealthConnectClient.getSdkStatus(this, "com.google.android.apps.healthdata")) {
                HealthConnectClient.SDK_AVAILABLE -> HealthConnectStatus.Available
                HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> HealthConnectStatus.UpdateRequired
                else -> HealthConnectStatus.Unavailable
            }
        if (healthConnectStatus == HealthConnectStatus.Available) {
            healthClient = HealthConnectClient.getOrCreate(this)
            requestRefreshData()
        } else {
            StepTargetNotificationScheduler.sync(this, shouldRun = false)
            showApp()
        }
    }

    override fun onDestroy() {
        LocationTrackingStore.prefs(this).unregisterOnSharedPreferenceChangeListener(weatherSamplesListener)
        super.onDestroy()
    }

    private fun refreshHealthConnectAvailability() {
        healthConnectStatus =
            when (HealthConnectClient.getSdkStatus(this, "com.google.android.apps.healthdata")) {
                HealthConnectClient.SDK_AVAILABLE -> HealthConnectStatus.Available
                HealthConnectClient.SDK_UNAVAILABLE_PROVIDER_UPDATE_REQUIRED -> HealthConnectStatus.UpdateRequired
                else -> HealthConnectStatus.Unavailable
            }
        healthClient =
            if (healthConnectStatus == HealthConnectStatus.Available) {
                HealthConnectClient.getOrCreate(this)
            } else {
                null
            }
        if (healthClient == null) StepTargetNotificationScheduler.sync(this, shouldRun = false)
    }

    override fun onStart() {
        super.onStart()
        val filter = IntentFilter(AlarmManager.ACTION_NEXT_ALARM_CLOCK_CHANGED)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(nextAlarmClockReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            registerReceiver(nextAlarmClockReceiver, filter)
        }
        nextAlarmReceiverRegistered = true
    }

    override fun onStop() {
        if (nextAlarmReceiverRegistered) {
            unregisterReceiver(nextAlarmClockReceiver)
            nextAlarmReceiverRegistered = false
        }
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        refreshNextAlarmClock()
        refreshHealthConnectAvailability()
        if (LocationTrackingStore.enabled(this)) {
            val settings = getSharedPreferences("healthdroido_settings", MODE_PRIVATE)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q &&
                !ActivityTransitionTracking.permissionGranted(this) &&
                !settings.getBoolean("activity_recognition_permission_prompted", false)
            ) {
                settings.edit().putBoolean("activity_recognition_permission_prompted", true).apply()
                pendingWorkoutStart = LocationTrackingStore.workoutActive(this)
                settings
                    .edit()
                    .putBoolean(PENDING_TRACKING_WORKOUT, pendingWorkoutStart)
                    .apply()
                activityRecognitionPermissionRequest.launch(Manifest.permission.ACTIVITY_RECOGNITION)
            }
            ActivityTransitionTracking.enable(this)
        }
        if (LocationTrackingStore.enabled(this) || WeatherContextStore.enabled(this)) {
            LocationTrackingStore.syncService(this)
        }
        MedicationReminderScheduler.rescheduleAll(this)
        if (healthClient != null) {
            requestRefreshData()
        } else {
            showApp()
            lifecycleScope.launch {
                sleepAppUse24HourWidget = buildSleepAppUse24HourWidget(emptySet(), ZoneId.systemDefault())
            }
        }
        refreshWellnessData()
    }

    private fun refreshWellnessData() {
        wellnessRefreshJob?.cancel()
        wellnessRefreshJob =
            lifecycleScope.launch {
                val updatedWidgets = withContext(Dispatchers.IO) { WellnessData.widgets(this@MainActivity) }
                if (!isFinishing && !isDestroyed) {
                    wellnessWidgets = updatedWidgets
                    showApp()
                }
            }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.getBooleanExtra(EXTRA_OPEN_DETECTED_TAB, false)) {
            detectedTabRequest++
            showApp()
        }
        if (intent.getBooleanExtra(EXTRA_OPEN_MEDICATION_TAB, false)) {
            medicationTabRequest++
            showApp()
        }
    }

    private fun requestRefreshData(force: Boolean = false) {
        if (healthClient == null) {
            metricsLoading = false
            showApp()
            return
        }
        if (refreshJob?.isActive == true) {
            if (force) refreshAgain = true
            return
        }
        metricsLoading = true
        metricsLoadError = null
        showApp()
        refreshJob =
            lifecycleScope.launch {
                try {
                    do {
                        refreshAgain = false
                        try {
                            refreshData()
                            metricsLoadError = null
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (error: Exception) {
                            Log.e("HealthDashboard", "Failed to refresh Health Connect widgets", error)
                            metricsLoadError = "Couldn't load health data. Check Health Connect permissions and retry."
                        }
                    } while (refreshAgain)
                } finally {
                    if (!isFinishing && !isDestroyed) {
                        metricsLoading = false
                        if (metricsLoadError == null) {
                            HealthInsightNotifier.notifyFindings(
                                this@MainActivity,
                                collectReviewWidgets(
                                    widgets,
                                    hiddenWidgetIds,
                                    dataReady = true,
                                    optedIn = healthInsightsEnabled,
                                ),
                            )
                        }
                        showApp()
                    }
                }
            }
    }

    private fun showApp() {
        setContent {
            App(
                widgets =
                    widgets +
                        (
                            HealthCategory.Wellness to
                                (
                                    wellnessWidgets + healthConnectWellnessWidgets + screenTimeSleepWidget +
                                        sleepAppUse24HourWidget
                                )
                        ) +
                        (HealthCategory.Weather to (WeatherContextStore.widgets(this) + weatherSleepWidget)),
                permissionsGranted = permissionsGranted,
                metricsLoading = metricsLoading,
                metricsLoadError = metricsLoadError,
                onRetryMetrics = { requestRefreshData(force = true) },
                sleepDays = sleepDays,
                dailyOverviewsAvailable = true,
                detectedTabRequest = detectedTabRequest,
                medicationTabRequest = medicationTabRequest,
                medicationNotebookAvailable = true,
                medicationEntries = MedicationNotebookStore.entries(this),
                medicationScanMessage = medicationScanMessage,
                medicationQrPartsPending = pendingMedicationQrPayloads.size,
                healthConnectMedicationRecords = healthConnectMedicationRecords,
                healthConnectMedicationFeatureAvailable = healthConnectMedicationFeatureAvailable,
                healthConnectMedicationPermissionGranted = healthConnectMedicationPermissionGranted,
                healthConnectMedicationMessage = healthConnectMedicationMessage,
                healthConnectMedicationLoading = healthConnectMedicationLoading,
                onLoadHealthConnectMedicationRecords = ::loadHealthConnectMedicationRecords,
                onScanMedicationNotebook = ::scanMedicationNotebook,
                onDeleteMedicationEntry = { id ->
                    val entry = MedicationNotebookStore.entries(this).firstOrNull { it.id == id }
                    if (entry != null && MedicationNotebookStore.delete(this, id)) {
                        MedicationReminderScheduler.cancel(this, entry)
                        medicationScanMessage = null
                    } else {
                        medicationScanMessage = "Saved medication data could not be read; nothing was deleted."
                    }
                    dailyOverviewDate = null
                    refreshJournalData()
                },
                onUpdateMedicationEntry = { updated ->
                    val old = MedicationNotebookStore.entries(this).firstOrNull { it.id == updated.id }
                    if (old != null && MedicationNotebookStore.update(this, updated)) {
                        MedicationReminderScheduler.sync(this, old, updated)
                        medicationScanMessage = null
                    } else {
                        medicationScanMessage = "Saved medication data could not be updated."
                    }
                    dailyOverviewDate = null
                    refreshJournalData()
                },
                onRecordMedicationDoseStatus = { occurrence, status ->
                    val entry = MedicationNotebookStore.entries(this).firstOrNull { it.id == occurrence.medicationId }
                    val updated =
                        entry?.let {
                            recordMedicationDoseStatus(it, occurrence.date, occurrence.time, status)
                        }
                    if (!occurrence.date.isAfter(LocalDate.now()) &&
                        updated != null &&
                        MedicationNotebookStore.update(this, updated)
                    ) {
                        dailyOverviewDate = null
                        refreshJournalData()
                        true
                    } else {
                        false
                    }
                },
                onSaveMedicationReminder = { id, plan ->
                    val old =
                        MedicationNotebookStore.entries(this).firstOrNull { it.id == id }
                            ?: return@App "Medication record could not be found."
                    if (!MedicationReminderScheduler.notificationsEnabled(this)) {
                        return@App "Enable medication reminder notifications, then save the schedule again."
                    }
                    val updated = old.copy(reminderPlan = plan, remindersPaused = false)
                    if (!MedicationNotebookStore.update(this, updated)) {
                        return@App "The reminder schedule could not be saved."
                    }
                    MedicationReminderScheduler.sync(this, old, updated)
                    dailyOverviewDate = null
                    refreshJournalData()
                    null
                },
                medicationReminderNotificationsEnabled = MedicationReminderScheduler.notificationsEnabled(this),
                onRequestMedicationNotifications = ::requestMedicationNotifications,
                healthConnectWorkouts = healthConnectWorkouts,
                healthConnectPlannedWorkouts = healthConnectPlannedWorkouts,
                autoActivities =
                    LocationTrackingStore.activities(this).map { activity ->
                        activity.copy(
                            startLabel =
                                Instant
                                    .ofEpochMilli(activity.startMillis)
                                    .atZone(ZoneId.systemDefault())
                                    .format(DateTimeFormatter.ofPattern("MMM d, HH:mm")),
                            endLabel =
                                Instant
                                    .ofEpochMilli(activity.endMillis)
                                    .atZone(ZoneId.systemDefault())
                                    .format(DateTimeFormatter.ofPattern("MMM d, HH:mm")),
                            startEditText =
                                Instant
                                    .ofEpochMilli(activity.startMillis)
                                    .atZone(ZoneId.systemDefault())
                                    .format(activityEditTimeFormat),
                            endEditText =
                                Instant
                                    .ofEpochMilli(activity.endMillis)
                                    .atZone(ZoneId.systemDefault())
                                    .format(activityEditTimeFormat),
                        )
                    },
                locationTrackingEnabled = LocationTrackingStore.enabled(this),
                workoutActive = LocationTrackingStore.workoutActive(this),
                onStartWorkout = { requestTrackingPermission(workout = true) },
                onEndWorkout = {
                    LocationTrackingStore.endWorkout(this)
                    showApp()
                },
                locationTrackingRunning = LocationTrackingStore.running(this),
                lastLocationFixLabel =
                    LocationTrackingStore.lastFix(this)?.let { (time, accuracy) ->
                        "Last fix: ${Instant.ofEpochMilli(time).atZone(ZoneId.systemDefault())
                            .format(DateTimeFormatter.ofPattern("MMM d, HH:mm"))} · ±${accuracy.roundToInt()} m"
                    },
                weatherContextEnabled = WeatherContextStore.enabled(this),
                onWeatherContextChanged = { enabled ->
                    if (!enabled) {
                        updateWeatherTracking(false)
                    } else if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) ==
                        PackageManager.PERMISSION_GRANTED ||
                        checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) ==
                        PackageManager.PERMISSION_GRANTED
                    ) {
                        updateWeatherTracking(true)
                    } else {
                        pendingWeatherStart = true
                        locationPermissionRequest.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION,
                            ),
                        )
                    }
                },
                weatherSummaries =
                    LocationTrackingStore
                        .activities(this)
                        .filterNot { it.isManual }
                        .mapNotNull { activity ->
                            WeatherContextStore
                                .summary(
                                    this,
                                    activity.startMillis,
                                    activity.endMillis,
                                )?.let { activity.id to it }
                        }.toMap(),
                onClearTrackingData = {
                    LocationTrackingStore.clearData(this)
                    weatherSleepWidget =
                        HealthWidget(
                            "Weather + sleep · exploratory",
                            null,
                            "Enable hourly weather context to compare local temperature samples with recorded sleep.",
                            true,
                            hasData = false,
                            comparisonCoverage = "Enable hourly weather context",
                        )
                    showApp()
                },
                healthConnectStatus = healthConnectStatus,
                historyDays = historyDays,
                journalDays = journalDays,
                dailyContextEntries = dailyContextEntries,
                onSaveDailyContext = { entry ->
                    DailyContextStore.save(this, entry).also { saved ->
                        if (saved) {
                            dailyContextEntries = DailyContextStore.entries(this)
                            requestRefreshData(force = true)
                        }
                    }
                },
                onDeleteDailyContext = { date ->
                    DailyContextStore.delete(this, date).also { deleted ->
                        if (deleted) {
                            dailyContextEntries = DailyContextStore.entries(this)
                            requestRefreshData(force = true)
                        }
                    }
                },
                onClearDailyContext = {
                    DailyContextStore.clear(this).also { cleared ->
                        if (cleared) {
                            dailyContextEntries = emptyMap()
                            requestRefreshData(force = true)
                        }
                    }
                },
                journalWeekStart = selectedJournalWeekStart,
                journalLoading = journalLoading,
                dailyOverviewDays = dailyOverviewDays,
                dailyOverviewLoading = dailyOverviewLoading,
                nextAlarmStatus = nextAlarmStatus,
                onJournalWeekChanged = { weekStart ->
                    if (weekStart <= journalWeekStart(LocalDate.now()) && weekStart != selectedJournalWeekStart) {
                        selectedJournalWeekStart = weekStart
                        loadedJournalWeek = null
                        journalDays = emptyList()
                        refreshJournalData()
                    }
                },
                onJournalTabOpened = {
                    journalPageRequested = true
                    if (loadedJournalWeek != selectedJournalWeekStart) refreshJournalData()
                },
                onDailyOverviewOpened = { refreshDailyOverviewData() },
                onNightOverviewOpened = ::refreshNextAlarmClock,
                historyAccessAvailable = historyAccessAvailable,
                historyAccessGranted = historyAccessGranted,
                activityIntensityFeatureAvailable = activityIntensityFeatureAvailable,
                activityIntensityPermissionGranted = activityIntensityPermissionGranted,
                onRequestActivityIntensityPermission = {
                    permissionRequest.launch(setOf(activityIntensityReadPermission))
                },
                wheelchairPushesPermissionGranted = wheelchairPushesPermissionGranted,
                onRequestWheelchairPushesPermission = {
                    permissionRequest.launch(setOf(wheelchairPushesReadPermission))
                },
                workoutPowerPermissionGranted = workoutPowerPermissionGranted,
                onRequestWorkoutPowerPermission = {
                    permissionRequest.launch(setOf(workoutPowerReadPermission))
                },
                workoutSpeedPermissionGranted = workoutSpeedPermissionGranted,
                runningCadencePermissionGranted = runningCadencePermissionGranted,
                onRequestWorkoutSeriesPermissions = {
                    permissionRequest.launch(
                        buildSet {
                            if (!workoutSpeedPermissionGranted) add(workoutSpeedReadPermission)
                            if (!runningCadencePermissionGranted) add(runningCadenceReadPermission)
                        },
                    )
                },
                hydrationPermissionGranted = hydrationPermissionGranted,
                nutritionPermissionGranted = nutritionPermissionGranted,
                mindfulnessPermissionGranted = mindfulnessPermissionGranted,
                mindfulnessFeatureAvailable = mindfulnessFeatureAvailable,
                plannedExerciseFeatureAvailable = plannedExerciseFeatureAvailable,
                plannedExercisePermissionGranted = plannedExercisePermissionGranted,
                plannedExerciseReadFailed = plannedExerciseReadFailed,
                onRequestPlannedExercisePermission = {
                    permissionRequest.launch(setOf(plannedExerciseReadPermission))
                },
                onRequestHydrationPermission = { permissionRequest.launch(setOf(hydrationReadPermission)) },
                onRequestNutritionPermission = { permissionRequest.launch(setOf(nutritionReadPermission)) },
                onRequestMindfulnessPermission = { permissionRequest.launch(setOf(mindfulnessReadPermission)) },
                stepTargetSettingsAvailable = true,
                healthInsightsSettingsAvailable = true,
                healthInsightsEnabled = healthInsightsEnabled,
                onHealthInsightsEnabledChanged = { enabled ->
                    healthInsightsEnabled = enabled
                    getSharedPreferences("healthdroido_settings", MODE_PRIVATE)
                        .edit()
                        .putBoolean("health_insights_enabled", enabled)
                        .apply()
                    if (enabled) requestRefreshData(force = true) else HealthInsightNotifier.clearLastFinding(this)
                },
                healthInsightNotificationsEnabled = healthInsightNotificationsEnabled,
                onHealthInsightNotificationsEnabledChanged = { enabled ->
                    if (!enabled) {
                        healthInsightNotificationsEnabled = false
                        getSharedPreferences("healthdroido_settings", MODE_PRIVATE)
                            .edit()
                            .putBoolean("health_insight_notifications_enabled", false)
                            .apply()
                        HealthInsightNotifier.clearLastFinding(this)
                    } else if (hasPostNotificationPermission()) {
                        healthInsightNotificationsEnabled = true
                        getSharedPreferences("healthdroido_settings", MODE_PRIVATE)
                            .edit()
                            .putBoolean("health_insight_notifications_enabled", true)
                            .apply()
                        requestRefreshData(force = true)
                    } else {
                        requestPostNotificationPermission(PostNotificationPermissionFlow.HEALTH_INSIGHTS)
                    }
                },
                heartRateWarningThresholdBpm = heartRateWarningThresholdBpm,
                heartRateWarningReading = latestHeartRateReading,
                onHeartRateWarningThresholdChanged = { threshold ->
                    heartRateWarningThresholdBpm = threshold
                    getSharedPreferences("healthdroido_settings", MODE_PRIVATE)
                        .edit()
                        .apply {
                            if (threshold == null) {
                                remove(HEART_RATE_WARNING_SETTING_KEY)
                            } else {
                                putInt(HEART_RATE_WARNING_SETTING_KEY, threshold)
                            }
                        }.apply()
                    if (threshold == null) {
                        HealthInsightNotifier.clearHighHeartRateWarning(this)
                    } else if (!hasPostNotificationPermission()) {
                        requestPostNotificationPermission(PostNotificationPermissionFlow.HIGH_HEART_RATE)
                    }
                    requestRefreshData(force = true)
                },
                widgetVisibilitySettingsAvailable = true,
                permissionSettingsAvailable = true,
                trackingSettingsAvailable = true,
                locationPermissionGranted =
                    checkSelfPermission(
                        Manifest.permission.ACCESS_FINE_LOCATION,
                    ) == PackageManager.PERMISSION_GRANTED ||
                        checkSelfPermission(
                            Manifest.permission.ACCESS_COARSE_LOCATION,
                        ) == PackageManager.PERMISSION_GRANTED,
                activityRecognitionPermissionGranted =
                    Build.VERSION.SDK_INT < Build.VERSION_CODES.Q ||
                        checkSelfPermission(Manifest.permission.ACTIVITY_RECOGNITION) ==
                        PackageManager.PERMISSION_GRANTED,
                cameraPermissionGranted =
                    checkSelfPermission(Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED,
                onRequestLocationPermission = {
                    if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) !=
                        PackageManager.PERMISSION_GRANTED &&
                        checkSelfPermission(Manifest.permission.ACCESS_COARSE_LOCATION) !=
                        PackageManager.PERMISSION_GRANTED
                    ) {
                        settingsLocationPermissionRequest.launch(
                            arrayOf(
                                Manifest.permission.ACCESS_FINE_LOCATION,
                                Manifest.permission.ACCESS_COARSE_LOCATION,
                            ),
                        )
                    }
                },
                onRequestCameraPermission = {
                    if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
                        cameraPermissionRequest.launch(Manifest.permission.CAMERA)
                    }
                },
                onRequestActivityRecognitionPermission = {
                    requestActivityRecognitionPermissionFromSettings()
                },
                hiddenWidgetIds = hiddenWidgetIds,
                onWidgetVisibilityChanged = { hidden ->
                    hiddenWidgetIds = hidden
                    getSharedPreferences("healthdroido_settings", MODE_PRIVATE)
                        .edit()
                        .putStringSet("hidden_widgets", hidden.toSet())
                        .apply()
                },
                wellnessAvailable = true,
                wellnessUsageAccessGranted = WellnessData.hasUsageAccess(this),
                wellnessNotificationAccessGranted = WellnessData.hasNotificationAccess(this),
                musicListeningEnabled = MusicListeningStore.isEnabled(this),
                onMusicListeningEnabledChanged = {
                    MusicListeningStore.setEnabled(this, it)
                    refreshWellnessData()
                    showApp()
                },
                onClearMusicListeningData = {
                    WellnessNotificationListener.clearMusicHistory(this)
                    refreshWellnessData()
                },
                onRequestUsageAccess = { startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)) },
                onRequestNotificationAccess = { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) },
                onRequestHistoryAccess = {
                    if (historyAccessAvailable) {
                        permissionRequest.launch(setOf(HealthPermission.PERMISSION_READ_HEALTH_DATA_HISTORY))
                    }
                },
                onHistoryDaysChanged = { days ->
                    historyDays = days
                    requestRefreshData(force = true)
                },
                stepTarget = stepTarget,
                stepTargetNotificationsEnabled = stepTargetNotificationsEnabled,
                stepTargetNotificationBackgroundReadAvailable =
                    healthClient != null && stepTargetBackgroundReadAvailable,
                stepTargetStepPermissionGranted = stepTargetStepPermissionGranted,
                stepTargetBackgroundPermissionGranted = stepTargetBackgroundPermissionGranted,
                stepTargetNotificationNotificationsAllowed = StepTargetNotificationWorker.notificationsAllowed(this),
                onStepTargetNotificationsChanged = { enabled ->
                    stepTargetNotificationsEnabled = enabled
                    getSharedPreferences("healthdroido_settings", MODE_PRIVATE)
                        .edit()
                        .putBoolean(StepTargetNotificationWorker.KEY_ENABLED, enabled)
                        .apply()
                    if (enabled) {
                        requestStepTargetNotificationPermissions()
                    } else {
                        StepTargetNotificationScheduler.sync(this, shouldRun = false)
                        showApp()
                    }
                },
                onRequestStepTargetPermissions = ::requestStepTargetNotificationPermissions,
                onOpenStepTargetNotificationSettings = {
                    startActivity(
                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(Settings.EXTRA_APP_PACKAGE, packageName),
                    )
                },
                onStepTargetChanged = { target ->
                    if (target == null || validateStepTarget(target) == null) {
                        stepTarget = target
                        getSharedPreferences("healthdroido_settings", MODE_PRIVATE)
                            .edit()
                            .apply {
                                if (target ==
                                    null
                                ) {
                                    remove("daily_steps_target")
                                } else {
                                    putLong("daily_steps_target", target)
                                }
                            }.apply()
                        if (target == null ||
                            healthClient == null
                        ) {
                            StepTargetNotificationScheduler.sync(this, shouldRun = false)
                        }
                        if (healthClient == null) showApp() else requestRefreshData(force = true)
                    }
                },
                sleepOpportunityGoalHours = sleepOpportunityGoalHours,
                onSleepOpportunityGoalHoursChanged = { hours ->
                    if (hours == null || hours in 1..24) {
                        sleepOpportunityGoalHours = hours
                        getSharedPreferences("healthdroido_settings", MODE_PRIVATE)
                            .edit()
                            .apply {
                                if (hours == null) {
                                    remove(SLEEP_OPPORTUNITY_GOAL_HOURS)
                                } else {
                                    putInt(SLEEP_OPPORTUNITY_GOAL_HOURS, hours)
                                }
                            }.apply()
                        requestRefreshData(force = true)
                    }
                },
                preSleepAppUseEnabled = preSleepAppUseEnabled,
                onPreSleepAppUseEnabledChanged = { enabled ->
                    preSleepAppUseEnabled = enabled
                    getSharedPreferences("healthdroido_settings", MODE_PRIVATE)
                        .edit()
                        .putBoolean(PRE_SLEEP_APP_USE_ENABLED, enabled)
                        .apply()
                    requestRefreshData(force = true)
                },
                onToggleLocationTracking = { enabled ->
                    if (!enabled) {
                        LocationTrackingStore.stop(this)
                        showApp()
                    } else {
                        requestTrackingPermission(workout = false)
                    }
                },
                onOpenHealthConnectSettings = { updateRequired ->
                    if (updateRequired) {
                        startActivity(
                            Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse(
                                    "https://play.google.com/store/apps/details?id=com.google.android.apps.healthdata",
                                ),
                            ),
                        )
                    } else {
                        try {
                            startActivity(Intent(HealthConnectClient.ACTION_HEALTH_CONNECT_SETTINGS))
                        } catch (_: android.content.ActivityNotFoundException) {
                            startActivity(
                                Intent(
                                    Intent.ACTION_VIEW,
                                    Uri.parse(
                                        "https://play.google.com/store/apps/details?id=com.google.android.apps.healthdata",
                                    ),
                                ),
                            )
                        }
                    }
                },
                onOpenBatterySettings = {
                    startActivity(
                        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName")),
                    )
                },
                notificationsEnabled = getSystemService(NotificationManager::class.java).areNotificationsEnabled(),
                onUpdateAutoActivity = { activity ->
                    LocationTrackingStore.updateActivity(this, activity)
                    refreshJournalData()
                },
                onDeleteAutoActivity = { id ->
                    LocationTrackingStore.deleteActivity(this, id)
                    refreshJournalData()
                },
                onSaveAutoActivity = ::saveAutoActivity,
                onRequestPermissions = { category ->
                    lifecycleScope.launch {
                        val missing =
                            permissionsByCategory.getValue(category) -
                                healthClient?.permissionController?.getGrantedPermissions().orEmpty()
                        if (missing.isNotEmpty()) permissionRequest.launch(missing)
                    }
                },
                onRequestHealthWidgetPermissions = { category, widget ->
                    lifecycleScope.launch {
                        val required =
                            when {
                                category == HealthCategory.Activity &&
                                    widget.title == "Workout HR, pace, power + cadence" ->
                                    permissionsByCategory.getValue(HealthCategory.Activity) +
                                        setOf(
                                            HealthPermission.getReadPermission(HeartRateRecord::class),
                                            workoutSpeedReadPermission,
                                            runningCadenceReadPermission,
                                            workoutPowerReadPermission,
                                        )
                                category == HealthCategory.Activity && widget.title.startsWith("Wheelchair pushes") ->
                                    setOf(wheelchairPushesReadPermission)
                                category == HealthCategory.Activity && widget.title == "Activity intensity" ->
                                    setOf(activityIntensityReadPermission)
                                category == HealthCategory.Activity && widget.title == "Planned exercise sessions" ->
                                    setOf(plannedExerciseReadPermission)
                                category == HealthCategory.Activity && widget.title == "Workout power" ->
                                    setOf(workoutPowerReadPermission)
                                category == HealthCategory.Activity &&
                                    (
                                        widget.title.startsWith("Workout speed") ||
                                            widget.title.contains("cadence", ignoreCase = true)
                                    ) ->
                                    setOf(workoutSpeedReadPermission, runningCadenceReadPermission)
                                category == HealthCategory.Sleep &&
                                    widget.title in
                                    setOf("Exercise + next sleep", "Workout days + next-night sleep · exploratory") ->
                                    permissionsByCategory.getValue(HealthCategory.Sleep) +
                                        permissionsByCategory.getValue(HealthCategory.Activity)
                                category == HealthCategory.Sleep &&
                                    widget.title in
                                    setOf(
                                        "Sleep + next-morning vitals · exploratory",
                                        "Daily context + sleep + vitals · exploratory",
                                    ) ->
                                    permissionsByCategory.getValue(HealthCategory.Sleep) +
                                        permissionsByCategory.getValue(HealthCategory.Vitals)
                                category == HealthCategory.Wellness &&
                                    widget.title.startsWith("Caffeine timing + sleep") ->
                                    permissionsByCategory.getValue(HealthCategory.Sleep) +
                                        setOf(nutritionReadPermission)
                                category == HealthCategory.Wellness && widget.title.startsWith("Hydration logged") ->
                                    setOf(hydrationReadPermission)
                                category == HealthCategory.Wellness && widget.title.startsWith("Nutrition logged") ->
                                    setOf(nutritionReadPermission)
                                category == HealthCategory.Wellness &&
                                    widget.title.startsWith(
                                        "Mindfulness sessions",
                                    ) ->
                                    setOf(mindfulnessReadPermission)
                                else -> permissionsByCategory.getValue(category)
                            }
                        val client = healthClient ?: return@launch
                        val missing = required - client.permissionController.getGrantedPermissions()
                        if (missing.isNotEmpty()) permissionRequest.launch(missing)
                    }
                },
                onRequestHealthConnectMedicationPermission = {
                    healthConnectMedicationSettingsPermissionRequest.launch(
                        setOf(HealthPermission.PERMISSION_READ_MEDICAL_DATA_MEDICATIONS),
                    )
                },
            )
        }
    }

    private val activityRecognitionSettingsPermissionRequest =
        registerForActivityResult(
            ActivityResultContracts.RequestPermission(),
        ) { showApp() }

    private fun requestActivityRecognitionPermissionFromSettings() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q ||
            checkSelfPermission(Manifest.permission.ACTIVITY_RECOGNITION) == PackageManager.PERMISSION_GRANTED
        ) {
            showApp()
            return
        }
        getSharedPreferences("healthdroido_settings", MODE_PRIVATE)
            .edit()
            .putBoolean("activity_recognition_permission_prompted", true)
            .apply()
        activityRecognitionSettingsPermissionRequest.launch(Manifest.permission.ACTIVITY_RECOGNITION)
    }

    private fun loadHealthConnectMedicationRecords() {
        val client = healthClient
        if (client == null) {
            healthConnectMedicationMessage = "Health Connect is unavailable."
            showApp()
            return
        }
        if (healthConnectMedicationLoading) return
        healthConnectMedicationLoading = true
        healthConnectMedicationMessage = null
        healthConnectMedicationRecords = emptyList()
        showApp()
        lifecycleScope.launch {
            try {
                if (client.features.getFeatureStatus(HealthConnectFeatures.FEATURE_PERSONAL_HEALTH_RECORD) !=
                    HealthConnectFeatures.FEATURE_STATUS_AVAILABLE
                ) {
                    healthConnectMedicationMessage = "Medical Records are not supported by this Health Connect version."
                    return@launch
                }
                val permission = HealthPermission.PERMISSION_READ_MEDICAL_DATA_MEDICATIONS
                if (permission !in client.permissionController.getGrantedPermissions()) {
                    healthConnectMedicationPermissionRequest.launch(setOf(permission))
                    return@launch
                }
                healthConnectMedicationRecords = client.readMedicationSummaries()
                healthConnectMedicationMessage =
                    if (healthConnectMedicationRecords.isEmpty()) {
                        "No medication requests or statements were found in Health Connect."
                    } else {
                        "Loaded ${healthConnectMedicationRecords.size} Health Connect medication record(s)."
                    }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                Log.e("HealthConnectMedication", "Failed to read medical medication records", error)
                healthConnectMedicationMessage =
                    "Couldn't load Health Connect medication records. Check permission and retry."
            } finally {
                if (!isFinishing && !isDestroyed) {
                    healthConnectMedicationLoading = false
                    showApp()
                }
            }
        }
    }

    private fun scanMedicationNotebook() {
        if (checkSelfPermission(Manifest.permission.CAMERA) != PackageManager.PERMISSION_GRANTED) {
            medicationScanMessage = "Camera access is required. Grant it in Settings → Permissions, then scan again."
            showApp()
            return
        }
        medicationQrScannerRequest.launch(
            Intent(this, MedicationQrScannerActivity::class.java)
                .putExtra(
                    MedicationQrScannerActivity.EXTRA_ALLOW_CONTINUATION,
                    pendingMedicationQrPayloads.isNotEmpty(),
                ),
        )
    }

    private fun handleMedicationQrPayloads(scanned: List<String>) {
        val combined = (pendingMedicationQrPayloads + scanned).distinct()
        when (val result = parseMedicationQrPayloads(combined)) {
            is MedicationQrParseResult.Complete -> {
                val added = MedicationNotebookStore.import(this, result.entries)
                pendingMedicationQrPayloads.clear()
                medicationScanMessage =
                    when (added) {
                        null -> "Saved medication data could not be read; the scan was not imported."
                        0 -> "These medication records were already imported."
                        else -> "Imported $added medication record${if (added == 1) "" else "s"}."
                    }
            }
            is MedicationQrParseResult.NeedsMoreParts -> {
                pendingMedicationQrPayloads.clear()
                pendingMedicationQrPayloads.addAll(combined)
                medicationScanMessage = result.expected?.let {
                    "Captured ${result.received} of $it QR parts. Scan the remaining part(s) to import."
                } ?: "Captured ${result.received} QR fragment(s); scan the remaining symbols in printed order."
            }
            is MedicationQrParseResult.Invalid -> {
                pendingMedicationQrPayloads.clear()
                medicationScanMessage = result.message
            }
        }
        showApp()
    }

    private val activityEditTimeFormat =
        DateTimeFormatter
            .ofPattern("uuuu-MM-dd HH:mm")
            .withResolverStyle(ResolverStyle.STRICT)

    private fun saveAutoActivity(draft: AutoActivityDraft): String? {
        if (draft.type !in setOf("Walk", "Run", "Cycle")) return "Choose Walk, Run, or Cycle."
        val zone = ZoneId.systemDefault()
        val start =
            runCatching {
                LocalDateTime
                    .parse(draft.startLocalTime, activityEditTimeFormat)
                    .atZone(zone)
                    .toInstant()
                    .toEpochMilli()
            }.getOrNull()
        val end =
            runCatching {
                LocalDateTime
                    .parse(draft.endLocalTime, activityEditTimeFormat)
                    .atZone(zone)
                    .toInstant()
                    .toEpochMilli()
            }.getOrNull()
        if (start == null || end == null) return "Enter valid local times as YYYY-MM-DD HH:mm."
        val distanceMeters = draft.distanceKm.toDoubleOrNull()?.times(1000.0)
        validateAutoActivity(start, end, distanceMeters)?.let { return it }

        val existing = draft.id?.let { id -> LocationTrackingStore.activities(this).firstOrNull { it.id == id } }
        if (draft.id != null && existing == null) return "This activity is no longer available."
        val activity =
            AutoActivity(
                id = existing?.id ?: "manual-${UUID.randomUUID()}",
                type = draft.type,
                startMillis = start,
                endMillis = end,
                distanceMeters = distanceMeters!!,
                elevationGainMeters =
                    existing
                        ?.takeIf {
                            it.startMillis == start && it.endMillis == end && it.distanceMeters == distanceMeters
                        }?.elevationGainMeters,
                status = existing?.status ?: AutoActivityStatus.Confirmed,
                isManual = existing?.isManual ?: true,
                contextNote = draft.contextNote,
            )
        if (existing == null) {
            LocationTrackingStore.addActivity(this, activity)
        } else {
            LocationTrackingStore.updateActivity(this, activity)
        }
        refreshJournalData()
        return null
    }

    private suspend fun refreshData() {
        val client = healthClient ?: return
        healthConnectWorkouts = emptyList()
        healthConnectPlannedWorkouts = emptyList()
        plannedExerciseReadFailed = false
        val granted = client.permissionController.getGrantedPermissions()
        permissionsGranted = permissionsByCategory.mapValues { (_, permissions) -> permissions.all { it in granted } }
        healthConnectMedicationPermissionGranted =
            HealthPermission.PERMISSION_READ_MEDICAL_DATA_MEDICATIONS in granted
        healthConnectMedicationFeatureAvailable =
            client.features.getFeatureStatus(HealthConnectFeatures.FEATURE_PERSONAL_HEALTH_RECORD) ==
            HealthConnectFeatures.FEATURE_STATUS_AVAILABLE
        historyAccessAvailable = client.features.getFeatureStatus(
            HealthConnectFeatures.FEATURE_READ_HEALTH_DATA_HISTORY,
        ) == HealthConnectFeatures.FEATURE_STATUS_AVAILABLE
        historyAccessGranted = HealthPermission.PERMISSION_READ_HEALTH_DATA_HISTORY in granted
        activityIntensityFeatureAvailable = client.features.getFeatureStatus(
            HealthConnectFeatures.FEATURE_ACTIVITY_INTENSITY,
        ) == HealthConnectFeatures.FEATURE_STATUS_AVAILABLE
        activityIntensityPermissionGranted = activityIntensityReadPermission in granted
        workoutPowerPermissionGranted = workoutPowerReadPermission in granted
        workoutSpeedPermissionGranted = workoutSpeedReadPermission in granted
        runningCadencePermissionGranted = runningCadenceReadPermission in granted
        plannedExerciseFeatureAvailable =
            client.features.getFeatureStatus(HealthConnectFeatures.FEATURE_PLANNED_EXERCISE) ==
            HealthConnectFeatures.FEATURE_STATUS_AVAILABLE
        plannedExercisePermissionGranted = plannedExerciseReadPermission in granted
        wheelchairPushesPermissionGranted = wheelchairPushesReadPermission in granted
        hydrationPermissionGranted = hydrationReadPermission in granted
        nutritionPermissionGranted = nutritionReadPermission in granted
        mindfulnessPermissionGranted = mindfulnessReadPermission in granted
        mindfulnessFeatureAvailable =
            client.features.getFeatureStatus(HealthConnectFeatures.FEATURE_MINDFULNESS_SESSION) ==
            HealthConnectFeatures.FEATURE_STATUS_AVAILABLE
        stepTargetBackgroundReadAvailable = client.features.getFeatureStatus(
            HealthConnectFeatures.FEATURE_READ_HEALTH_DATA_IN_BACKGROUND,
        ) == HealthConnectFeatures.FEATURE_STATUS_AVAILABLE
        stepTargetStepPermissionGranted = HealthPermission.getReadPermission(StepsRecord::class) in granted
        stepTargetBackgroundPermissionGranted = HealthPermission.PERMISSION_READ_HEALTH_DATA_IN_BACKGROUND in granted
        StepTargetNotificationScheduler.sync(
            this,
            shouldRun =
                stepTargetNotificationsEnabled &&
                    stepTarget != null &&
                    stepTargetBackgroundReadAvailable &&
                    stepTargetStepPermissionGranted &&
                    stepTargetBackgroundPermissionGranted &&
                    StepTargetNotificationWorker.notificationsAllowed(this),
        )
        val zone = ZoneId.systemDefault()
        syncHealthHistory(granted, zone)
        val healthHistory =
            withContext(Dispatchers.IO) {
                runCatching {
                    HealthHistoryCache(
                        this@MainActivity,
                    ).use { it.read(LocalDate.now(zone).minusDays(364), LocalDate.now(zone)) }
                }.onFailure {
                    Log.w(
                        "HealthHistoryCache",
                        "Couldn't read cached health history",
                        it,
                    )
                }.getOrDefault(emptyList())
            }
        val timeFormat = DateTimeFormatter.ofPattern("M/d HH:mm")
        healthConnectWellnessWidgets = loggedHealthConnectWidgets(granted, zone)
        var refreshedHeartRateReading: HeartRateReading? = null
        val bmrPermission = HealthPermission.getReadPermission(BasalMetabolicRateRecord::class)
        val bmrTarget =
            if (bmrPermission in granted) {
                latest(BasalMetabolicRateRecord::class) { it.time }
                    ?.basalMetabolicRate
                    ?.inKilocaloriesPerDay
                    ?.toInt()
            } else {
                null
            }

        suspend fun <T : Record> widget(
            title: String,
            permission: String,
            type: KClass<T>,
            timestamp: (T) -> Instant,
            history: (suspend () -> List<HistoryBar>)? = null,
            measurementHistory: (suspend () -> List<VitalMeasurementDay>?)? = null,
            historyLabel: String? = null,
            historySourcesAvailable: Boolean = false,
            conversionNote: String? = null,
            noRecordRange: String? = null,
            compareSources: Boolean = true,
            meter: ((T) -> HealthWidgetMeter?)? = null,
            onRecordLoaded: ((T?) -> Unit)? = null,
            value: (T) -> String,
        ): HealthWidget {
            val hasPermission = permission in granted
            val record = if (hasPermission) latest(type, timestamp) else null
            onRecordLoaded?.invoke(record)
            val vitalHistory = if (hasPermission) measurementHistory?.invoke() else null
            val latestHistoryMeasurement =
                vitalHistory
                    ?.asReversed()
                    ?.firstNotNullOfOrNull { it.measurements.lastOrNull() }
            return HealthWidget(
                title = title,
                value = record?.let(value) ?: latestHistoryMeasurement?.value,
                supportingText =
                    record?.let { timestamp(it).atZone(zone).format(timeFormat) }
                        ?: latestHistoryMeasurement?.measuredAt?.atZone(zone)?.format(timeFormat)
                        ?: if (hasPermission) noRecordRange?.let(::noRecordHint) ?: noRecordHint() else null,
                hasPermission = hasPermission,
                hasData = record != null || latestHistoryMeasurement != null,
                history = if (hasPermission) history?.invoke().orEmpty() else emptyList(),
                vitalHistory = vitalHistory,
                historyLabel = historyLabel,
                historySourcesAvailable = historySourcesAvailable,
                historySourceAttributionRelevant = history != null,
                source =
                    record
                        ?.metadata
                        ?.dataOrigin
                        ?.packageName
                        ?.let(::sourceLabel)
                        ?: latestHistoryMeasurement?.source,
                updatedAt =
                    record
                        ?.metadata
                        ?.lastModifiedTime
                        ?.atZone(zone)
                        ?.format(timeFormat),
                sourceComparisons =
                    if (compareSources && record != null) {
                        sourceComparisonReadings(type, timestamp, record, value, conversionNote, zone)
                    } else {
                        emptyList()
                    },
                meter = record?.let { meter?.invoke(it) },
            )
        }
        val oxygenWidget =
            widget(
                "Oxygen saturation",
                HealthPermission.getReadPermission(OxygenSaturationRecord::class),
                OxygenSaturationRecord::class,
                { it.time },
                history = { dailyOxygenHistory() },
                measurementHistory = {
                    vitalHistory(
                        OxygenSaturationRecord::class,
                        { it.time },
                        { "${"%.0f".format(it.percentage.value)}%" },
                        zone,
                    )
                },
                historyLabel = "Daily min–max saturation · descriptive only",
                historySourcesAvailable = true,
                meter = { oxygenSaturationMeter(it.percentage.value) },
            ) { "${"%.0f".format(it.percentage.value)}%" }
        val sleepWidgetEntries = sleepWidgets(granted, zone, timeFormat, historyDays)

        val recentWorkouts = recentWorkoutsWidget(granted, zone, timeFormat)
        val plannedWorkouts = readPlannedWorkoutSummaries(granted, zone, timeFormat)
        plannedExerciseReadFailed = plannedWorkouts == null
        healthConnectPlannedWorkouts = plannedWorkouts.orEmpty()
        val loadedWidgets =
            mapOf(
                HealthCategory.Activity to (
                    listOf(
                        stepsWidget(granted),
                        weeklyStepsWidget(granted),
                        weeklyActivityWidget(granted),
                        widget(
                            "Distance",
                            HealthPermission.getReadPermission(
                                DistanceRecord::class,
                            ),
                            DistanceRecord::class,
                            {
                                it.endTime
                            },
                            history = {
                                daily(DistanceRecord.DISTANCE_TOTAL) { it?.inKilometers?.toFloat() ?: 0f }
                            },
                            historyLabel = "Kilometres per day",
                            conversionNote = "converted to km; rounded to one decimal",
                        ) {
                            "${"%.1f".format(it.distance.inKilometers)} km"
                        },
                        widget(
                            "Active calories",
                            HealthPermission.getReadPermission(
                                ActiveCaloriesBurnedRecord::class,
                            ),
                            ActiveCaloriesBurnedRecord::class,
                            {
                                it.endTime
                            },
                            history = {
                                daily(ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL) {
                                    it?.inKilocalories?.toFloat()
                                        ?: 0f
                                }
                            },
                            historyLabel = "Calories per day",
                            conversionNote = "converted to kcal; truncated to an integer",
                        ) {
                            "${it.energy.inKilocalories.toInt()} kcal"
                        },
                        widget(
                            "Total calories",
                            HealthPermission.getReadPermission(
                                TotalCaloriesBurnedRecord::class,
                            ),
                            TotalCaloriesBurnedRecord::class,
                            {
                                it.endTime
                            },
                            history = {
                                daily(TotalCaloriesBurnedRecord.ENERGY_TOTAL) { it?.inKilocalories?.toFloat() ?: 0f }
                            },
                            historyLabel = "Calories per day",
                            conversionNote = "converted to kcal; truncated to an integer",
                        ) {
                            "${it.energy.inKilocalories.toInt()} kcal"
                        }.copy(goalText = bmrTarget?.let { "BMR reference: $it kcal/day" }),
                        widget(
                            "Floors climbed",
                            HealthPermission.getReadPermission(
                                FloorsClimbedRecord::class,
                            ),
                            FloorsClimbedRecord::class,
                            {
                                it.endTime
                            },
                            history = {
                                daily(FloorsClimbedRecord.FLOORS_CLIMBED_TOTAL) { it?.toFloat() ?: 0f }
                            },
                            historyLabel = "Floors per day",
                        ) {
                            "${it.floors} floors"
                        },
                        widget(
                            "Elevation gained",
                            HealthPermission.getReadPermission(
                                ElevationGainedRecord::class,
                            ),
                            ElevationGainedRecord::class,
                            {
                                it.endTime
                            },
                            history = {
                                daily(ElevationGainedRecord.ELEVATION_GAINED_TOTAL) { it?.inMeters?.toFloat() ?: 0f }
                            },
                            historyLabel = "Metres per day",
                            conversionNote = "converted to meters; rounded to one decimal",
                        ) {
                            "${"%.1f".format(it.elevation.inMeters)} m"
                        },
                        widget(
                            "Exercise",
                            HealthPermission.getReadPermission(
                                ExerciseSessionRecord::class,
                            ),
                            ExerciseSessionRecord::class,
                            {
                                it.endTime
                            },
                            history = {
                                daily(
                                    ExerciseSessionRecord.EXERCISE_DURATION_TOTAL,
                                ) { it?.toMinutes()?.toFloat() ?: 0f }
                            },
                            historyLabel = "Minutes per day",
                            compareSources = false,
                        ) {
                            it.title?.takeIf(String::isNotBlank) ?: "Workout"
                        },
                        recentWorkouts,
                        weeklyWorkoutsWidget(granted, zone),
                        activityIntensityWidget(granted),
                        workoutPerformanceWidget(
                            healthHistory,
                            workoutPowerPermissionGranted,
                            workoutSpeedPermissionGranted,
                            runningCadencePermissionGranted,
                            HealthPermission.getReadPermission(HeartRateRecord::class) in granted,
                            HealthPermission.getReadPermission(DistanceRecord::class) in granted,
                            HealthPermission.getReadPermission(ExerciseSessionRecord::class) in granted,
                        ),
                    ) + wheelchairPushWidgets(granted, zone)
                ),
                HealthCategory.Sleep to
                    listOf(
                        sleepWidgetEntries[0],
                        sleepWidgetEntries[1],
                        averageSleepWidget(granted, historyDays),
                        sleepBaselineWidget(granted, zone),
                        sleepTimingWidget(granted, zone),
                        activitySleepContextWidget(granted, zone),
                        sleepVitalAssociationWidget(granted, zone),
                        workoutSleepAssociationWidget(granted, zone),
                    ),
                HealthCategory.Vitals to (
                    listOf(
                        widget(
                            "Heart rate",
                            HealthPermission.getReadPermission(HeartRateRecord::class),
                            HeartRateRecord::class,
                            { it.samples.maxByOrNull { sample -> sample.time }?.time ?: it.endTime },
                            history = { hourlyHeartRate() },
                            historyLabel = "Average bpm per hour",
                            onRecordLoaded = { record ->
                                refreshedHeartRateReading =
                                    record
                                        ?.samples
                                        ?.maxByOrNull { it.time }
                                        ?.let { HeartRateReading(it.beatsPerMinute, it.time) }
                            },
                        ) {
                            it.samples
                                .maxByOrNull { sample ->
                                    sample.time
                                }?.let { sample -> "${sample.beatsPerMinute} bpm" }
                                ?: "No samples"
                        },
                        widget(
                            "Heart-rate variability",
                            HealthPermission.getReadPermission(HeartRateVariabilityRmssdRecord::class),
                            HeartRateVariabilityRmssdRecord::class,
                            { it.time },
                            history = { dailyHrvHistory() },
                            historyLabel = "Daily RMSSD min/avg/max · milliseconds",
                            historySourcesAvailable = true,
                            conversionNote = "milliseconds; rounded to a whole number",
                        ) { "${"%.0f".format(it.heartRateVariabilityMillis)} ms" },
                        lastNightHrvWidget(granted, zone),
                        overnightVitalTrendsWidget(granted, zone),
                        widget(
                            "Resting heart rate",
                            HealthPermission.getReadPermission(
                                RestingHeartRateRecord::class,
                            ),
                            RestingHeartRateRecord::class,
                            {
                                it.time
                            },
                        ) {
                            "${it.beatsPerMinute} bpm"
                        },
                        widget(
                            "VO₂ max",
                            HealthPermission.getReadPermission(Vo2MaxRecord::class),
                            Vo2MaxRecord::class,
                            { it.time },
                            history = { vo2MaxHistory(zone) },
                            historyLabel = "Daily VO₂ max range · latest recorded method only",
                            historySourcesAvailable = true,
                            compareSources = false,
                        ) {
                            "${"%.1f".format(
                                it.vo2MillilitersPerMinuteKilogram,
                            )} mL/kg/min · ${vo2MaxMeasurementMethod(it.measurementMethod) ?: "method not recorded"}"
                        }.let { widget ->
                            if (HealthPermission.getReadPermission(Vo2MaxRecord::class) in granted &&
                                !historyAccessGranted
                            ) {
                                widget.copy(
                                    supportingText =
                                        "${widget.supportingText.orEmpty()} · Older history access may be needed for the full 90-day chart.",
                                )
                            } else {
                                widget
                            }
                        },
                        personalBaselineWidget("HRV baseline", HeartRateVariabilityRmssdRecord::class, granted, zone) {
                            it.time to it.heartRateVariabilityMillis
                        },
                        personalBaselineWidget(
                            "Resting heart-rate baseline",
                            RestingHeartRateRecord::class,
                            granted,
                            zone,
                        ) {
                            it.time to it.beatsPerMinute.toDouble()
                        },
                        widget(
                            "Blood pressure",
                            HealthPermission.getReadPermission(BloodPressureRecord::class),
                            BloodPressureRecord::class,
                            { it.time },
                            measurementHistory = {
                                vitalHistory(
                                    BloodPressureRecord::class,
                                    { it.time },
                                    {
                                        "${it.systolic.inMillimetersOfMercury.toInt()}/" +
                                            "${it.diastolic.inMillimetersOfMercury.toInt()} mmHg · " +
                                            bloodPressureContext(it)
                                    },
                                    zone,
                                )
                            },
                            conversionNote = "systolic and diastolic converted to mmHg; truncated to integers",
                            noRecordRange = "the selected $historyDays-day range",
                        ) {
                            "${it.systolic.inMillimetersOfMercury.toInt()}/" +
                                "${it.diastolic.inMillimetersOfMercury.toInt()} mmHg · " +
                                bloodPressureContext(it)
                        },
                        widget(
                            "Pulse pressure",
                            HealthPermission.getReadPermission(
                                BloodPressureRecord::class,
                            ),
                            BloodPressureRecord::class,
                            {
                                it.time
                            },
                            conversionNote = "derived as systolic minus diastolic in mmHg; truncated to an integer",
                        ) {
                            "${calculatePulsePressure(
                                it.systolic.inMillimetersOfMercury,
                                it.diastolic.inMillimetersOfMercury,
                            ).toInt()} mmHg · ${bloodPressureContext(it)}"
                        },
                        widget(
                            "Blood glucose",
                            HealthPermission.getReadPermission(BloodGlucoseRecord::class),
                            BloodGlucoseRecord::class,
                            { it.time },
                            measurementHistory = {
                                vitalHistory(
                                    BloodGlucoseRecord::class,
                                    { it.time },
                                    {
                                        "${"%.1f".format(
                                            it.level.inMillimolesPerLiter,
                                        )} mmol/L · ${bloodGlucoseContext(it)}"
                                    },
                                    zone,
                                )
                            },
                            conversionNote = "converted to mmol/L; rounded to one decimal",
                            noRecordRange = "the selected $historyDays-day range",
                        ) {
                            "${"%.1f".format(it.level.inMillimolesPerLiter)} mmol/L · ${bloodGlucoseContext(it)}"
                        },
                        oxygenWidget.copy(meter = null),
                        oxygenWidget.copy(
                            title = "Oxygen saturation meter",
                            history = emptyList(),
                            historyLabel = null,
                        ),
                        widget(
                            "Respiratory rate",
                            HealthPermission.getReadPermission(
                                RespiratoryRateRecord::class,
                            ),
                            RespiratoryRateRecord::class,
                            {
                                it.time
                            },
                            history = {
                                hourlyRespiratoryHistory()
                            },
                            historyLabel = "Hourly min–max breaths/min",
                            historySourcesAvailable = true,
                        ) {
                            "${"%.1f".format(it.rate)} breaths/min"
                        },
                        widget(
                            "Body temperature",
                            HealthPermission.getReadPermission(BodyTemperatureRecord::class),
                            BodyTemperatureRecord::class,
                            { it.time },
                            noRecordRange = "the selected $historyDays-day range",
                            measurementHistory = {
                                vitalHistory(
                                    BodyTemperatureRecord::class,
                                    { it.time },
                                    {
                                        val location = bodyTemperatureLocation(it.measurementLocation)
                                        "${"%.1f".format(
                                            it.temperature.inCelsius,
                                        )} °C · ${location ?: "measurement location not recorded"}"
                                    },
                                    zone,
                                )
                            },
                            conversionNote = "converted to °C; rounded to one decimal",
                        ) {
                            val location = bodyTemperatureLocation(it.measurementLocation)
                            "${"%.1f".format(
                                it.temperature.inCelsius,
                            )} °C · ${location ?: "measurement location not recorded"}"
                        },
                    )
                ),
                HealthCategory.Body to listOf(
                    widget("Weight", HealthPermission.getReadPermission(WeightRecord::class), WeightRecord::class, {
                        it.time
                    }, conversionNote = "converted to kg; rounded to one decimal") {
                        "${"%.1f".format(it.weight.inKilograms)} kg"
                    },
                    widget("Height", HealthPermission.getReadPermission(HeightRecord::class), HeightRecord::class, {
                        it.time
                    }, conversionNote = "meters multiplied by 100 to display cm; rounded to an integer") {
                        "${"%.0f".format(it.height.inMeters * 100)} cm"
                    },
                    widget(
                        "Body fat",
                        HealthPermission.getReadPermission(BodyFatRecord::class),
                        BodyFatRecord::class,
                        { it.time },
                    ) {
                        "${"%.1f".format(it.percentage.value)}%"
                    },
                    widget(
                        "Lean body mass",
                        HealthPermission.getReadPermission(
                            LeanBodyMassRecord::class,
                        ),
                        LeanBodyMassRecord::class,
                        {
                            it.time
                        },
                        conversionNote = "converted to kg; rounded to one decimal",
                    ) {
                        "${"%.1f".format(it.mass.inKilograms)} kg"
                    },
                    widget(
                        "Bone mass",
                        HealthPermission.getReadPermission(
                            BoneMassRecord::class,
                        ),
                        BoneMassRecord::class,
                        {
                            it.time
                        },
                        conversionNote = "converted to kg; rounded to one decimal",
                    ) {
                        "${"%.1f".format(it.mass.inKilograms)} kg"
                    },
                    widget(
                        "Body water mass",
                        HealthPermission.getReadPermission(
                            BodyWaterMassRecord::class,
                        ),
                        BodyWaterMassRecord::class,
                        {
                            it.time
                        },
                        conversionNote = "converted to kg; rounded to one decimal",
                    ) {
                        "${"%.1f".format(it.mass.inKilograms)} kg"
                    },
                    widget(
                        "Basal metabolic rate",
                        HealthPermission.getReadPermission(
                            BasalMetabolicRateRecord::class,
                        ),
                        BasalMetabolicRateRecord::class,
                        {
                            it.time
                        },
                        conversionNote = "converted to kcal/day; truncated to an integer",
                    ) {
                        "${it.basalMetabolicRate.inKilocaloriesPerDay.toInt()} kcal/day"
                    },
                ) + bodyDerivedWidgets(granted) +
                    listOf(
                        bodyMetricTrendWidget(
                            healthHistory,
                            "Body fat",
                            "Body fat · 90d",
                            "%",
                            1,
                            HealthPermission.getReadPermission(BodyFatRecord::class) in granted,
                        ),
                        bodyMetricTrendWidget(
                            healthHistory,
                            "Lean body mass",
                            "Lean mass · 90d",
                            "kg",
                            1,
                            HealthPermission.getReadPermission(LeanBodyMassRecord::class) in granted,
                        ),
                    ),
            ) + (HealthCategory.Wellness to wellnessWidgets)
        val contextSleep = contextSleepWidget(healthHistory, dailyContextEntries)
        weatherSleepWidget = weatherSleepAssociationWidget(granted, zone)
        screenTimeSleepWidget = screenTimeSleepComparisonWidget(granted, zone)
        sleepAppUse24HourWidget = buildSleepAppUse24HourWidget(granted, zone)
        widgets = loadedWidgets + (
            HealthCategory.Sleep to loadedWidgets[HealthCategory.Sleep].orEmpty() + contextSleep
        ) + (
            HealthCategory.Vitals to
                listOf(personalTrendSummaryWidget(loadedWidgets)) + loadedWidgets[HealthCategory.Vitals].orEmpty()
        )
        withContext(Dispatchers.IO) { DashboardWidgetCache.write(this@MainActivity, widgets, sleepDays, historyDays) }
        latestHeartRateReading = refreshedHeartRateReading
        HealthInsightNotifier.notifyHighHeartRateWarning(
            this,
            refreshedHeartRateReading,
            heartRateWarningThresholdBpm,
            Instant.now(),
        )
        if (journalPageRequested) {
            journalRefreshJob?.cancel()
            val generation = ++journalLoadGeneration
            journalLoading = true
            val weekStart = selectedJournalWeekStart
            try {
                val days = loadJournalWeek(granted, weekStart)
                if (generation == journalLoadGeneration && weekStart == selectedJournalWeekStart) {
                    journalDays = days
                    loadedJournalWeek = weekStart
                }
            } finally {
                if (generation == journalLoadGeneration) journalLoading = false
            }
        }
    }

    private suspend fun syncHealthHistory(
        granted: Set<String>,
        zone: ZoneId,
    ) {
        val today = LocalDate.now(zone)
        val titlesByPermission =
            listOf(
                HealthPermission.getReadPermission(StepsRecord::class) to setOf("Steps today"),
                HealthPermission.getReadPermission(DistanceRecord::class) to setOf("Distance", "Workout elapsed pace"),
                HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class) to setOf("Active calories"),
                HealthPermission.getReadPermission(TotalCaloriesBurnedRecord::class) to setOf("Total calories"),
                HealthPermission.getReadPermission(ElevationGainedRecord::class) to setOf("Elevation gained"),
                HealthPermission.getReadPermission(
                    ExerciseSessionRecord::class,
                ) to setOf("Exercise", "Cycling cadence"),
                HealthPermission.getReadPermission(PowerRecord::class) to setOf("Workout power"),
                HealthPermission.getReadPermission(SpeedRecord::class) to setOf("Workout speed"),
                HealthPermission.getReadPermission(StepsCadenceRecord::class) to setOf("Running cadence"),
                HealthPermission.getReadPermission(FloorsClimbedRecord::class) to setOf("Floors climbed"),
                HealthPermission.getReadPermission(ActivityIntensityRecord::class) to setOf("Activity intensity"),
                HealthPermission.getReadPermission(SleepSessionRecord::class) to setOf("Last sleep"),
                HealthPermission.getReadPermission(HeartRateRecord::class) to setOf("Heart rate", "Workout heart rate"),
                HealthPermission.getReadPermission(HeartRateVariabilityRmssdRecord::class) to
                    setOf("Heart-rate variability"),
                HealthPermission.getReadPermission(RestingHeartRateRecord::class) to setOf("Resting heart rate"),
                HealthPermission.getReadPermission(BloodPressureRecord::class) to
                    setOf("Blood pressure", "Pulse pressure"),
                HealthPermission.getReadPermission(BloodGlucoseRecord::class) to setOf("Blood glucose"),
                HealthPermission.getReadPermission(OxygenSaturationRecord::class) to setOf("Oxygen saturation"),
                HealthPermission.getReadPermission(RespiratoryRateRecord::class) to setOf("Respiratory rate"),
                HealthPermission.getReadPermission(BodyTemperatureRecord::class) to setOf("Body temperature"),
                HealthPermission.getReadPermission(WeightRecord::class) to setOf("Weight"),
                HealthPermission.getReadPermission(HeightRecord::class) to setOf("Height"),
                HealthPermission.getReadPermission(BodyFatRecord::class) to setOf("Body fat"),
                HealthPermission.getReadPermission(LeanBodyMassRecord::class) to setOf("Lean body mass"),
                HealthPermission.getReadPermission(BoneMassRecord::class) to setOf("Bone mass"),
                HealthPermission.getReadPermission(BodyWaterMassRecord::class) to setOf("Body water mass"),
                HealthPermission.getReadPermission(BasalMetabolicRateRecord::class) to setOf("Basal metabolic rate"),
            )
        val settings = getSharedPreferences("health_history_sync", MODE_PRIVATE)
        val regularTitles =
            titlesByPermission
                .filter { (permission, metricTitles) ->
                    permission in granted &&
                        ("Activity intensity" !in metricTitles || activityIntensityFeatureAvailable) &&
                        metricTitles.any { settings.getString(it, null) != today.toString() }
                }.flatMap { it.second }
                .toSet()
        val contextVitalTitles = setOf("Heart rate", "Heart-rate variability", "Respiratory rate")
        val pendingVitalBackfillTitles =
            titlesByPermission
                .filter { it.first in granted }
                .flatMap { it.second }
                .filter {
                    it in contextVitalTitles && !settings.getBoolean("daily_vital_summary_backfilled_$it", false)
                }.toSet()
        val exercisePermission = HealthPermission.getReadPermission(ExerciseSessionRecord::class)
        val workoutMetricPermissions =
            mapOf(
                "Workout heart rate" to HealthPermission.getReadPermission(HeartRateRecord::class),
                "Workout elapsed pace" to HealthPermission.getReadPermission(DistanceRecord::class),
                "Workout power" to HealthPermission.getReadPermission(PowerRecord::class),
                "Workout speed" to HealthPermission.getReadPermission(SpeedRecord::class),
                "Running cadence" to HealthPermission.getReadPermission(StepsCadenceRecord::class),
                "Cycling cadence" to HealthPermission.getReadPermission(CyclingPedalingCadenceRecord::class),
            )
        val historyPermission = HealthPermission.PERMISSION_READ_HEALTH_DATA_HISTORY
        val workoutBackfillKey = if (historyPermission in granted) "90d" else "30d"
        val pendingWorkoutBackfillTitles =
            workoutMetricPermissions
                .filter { (title, permission) ->
                    exercisePermission in granted &&
                        permission in granted &&
                        !settings.getBoolean("workout_metric_backfilled_${workoutBackfillKey}_$title", false)
                }.keys
        val titles = regularTitles + pendingVitalBackfillTitles + pendingWorkoutBackfillTitles
        val backfillDays =
            when {
                pendingWorkoutBackfillTitles.isNotEmpty() -> if (historyPermission in granted) 89L else 29L
                pendingVitalBackfillTitles.isNotEmpty() -> 30L
                else -> 1L
            }
        val requestedDates = (backfillDays downTo 0L).map { today.minusDays(it) }
        try {
            withContext(Dispatchers.IO) { HealthHistoryCache(this@MainActivity).use { it.prune(today) } }
            if (titles.isEmpty()) return
            val days =
                loadJournalWeek(
                    granted,
                    journalWeekStart(today),
                    strictReads = true,
                    requestedDates = requestedDates,
                )
            withContext(Dispatchers.IO) {
                HealthHistoryCache(this@MainActivity).use { it.replace(days, today, titles) }
            }
            settings
                .edit()
                .apply {
                    titles.forEach { putString(it, today.toString()) }
                    pendingVitalBackfillTitles.forEach { putBoolean("daily_vital_summary_backfilled_$it", true) }
                    pendingWorkoutBackfillTitles.forEach {
                        putBoolean("workout_metric_backfilled_${workoutBackfillKey}_$it", true)
                    }
                }.apply()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            Log.w("HealthHistoryCache", "Daily health-history sync failed; cached data was kept", error)
        }
    }

    private fun contextSleepWidget(
        history: List<JournalDay>,
        contexts: Map<LocalDate, DailyContextEntry>,
    ): HealthWidget {
        val sleep = history.mapNotNull { day -> day.sleepMinutes?.let { day.date to it / 60.0 } }.toMap()
        val vitalsByDate = history.associate { it.date to it.vitalMetrics }
        val factors =
            listOf(
                "Illness" to { entry: DailyContextEntry -> entry.illness },
                "Stress" to { entry: DailyContextEntry -> entry.stress },
                "Caffeine" to { entry: DailyContextEntry -> entry.caffeine },
                "Alcohol" to { entry: DailyContextEntry -> entry.alcohol },
                "Unusual routine" to { entry: DailyContextEntry -> entry.unusualRoutine },
            )
        val comparedVitalTitles = listOf("Heart rate", "Heart-rate variability", "Respiratory rate")
        val sleepSummaries = mutableListOf<String>()
        val sleepComparisons =
            factors.mapNotNull { (name, answer) ->
                compareContextAndSleep(contexts, sleep, answer)?.let { result ->
                    sleepSummaries +=
                        "$name sleep: Yes ${formatDurationHours(
                            result.yes.meanSleepHours,
                        )} (n=${result.yes.nights}) vs No ${formatDurationHours(
                            result.no.meanSleepHours,
                        )} (n=${result.no.nights})"

                    fun dates(group: ContextSleepGroup) =
                        group.dates
                            .take(5)
                            .joinToString(", ") { it.format(DateTimeFormatter.ofPattern("MMM d")) } +
                            if (group.nights > 5) ", …" else ""
                    WellnessBarItem(
                        "$name · sleep",
                        "Yes ${formatDurationHours(
                            result.yes.meanSleepHours,
                        )} (n=${result.yes.nights}; ${dates(
                            result.yes,
                        )}) · No ${formatDurationHours(
                            result.no.meanSleepHours,
                        )} (n=${result.no.nights}; ${dates(result.no)})",
                        0f,
                    )
                }
            }
        val vitalResults =
            buildList {
                for (metric in comparedVitalTitles) {
                    factors.forEach { (name, answer) ->
                        addAll(compareContextAndVital(contexts, vitalsByDate, metric, name, "Yes", "No", answer))
                    }
                    addAll(
                        compareContextAndVital(
                            contexts,
                            vitalsByDate,
                            metric,
                            "Energy",
                            "Lower (1–2/5)",
                            "Higher (4–5/5)",
                            ::contextEnergyComparisonAnswer,
                        ),
                    )
                }
            }
        val vitalSummaries =
            vitalResults.take(2).map { comparison ->
                "${comparison.contextLabel} · ${comparison.metricTitle}: ${comparison.yesLabel} ${"%.1f".format(
                    comparison.yes.mean,
                )} ${comparison.unit} (n=${comparison.yes.days}) vs ${comparison.noLabel} ${"%.1f".format(
                    comparison.no.mean,
                )} ${comparison.unit} (n=${comparison.no.days})"
            }
        val vitalComparisons =
            vitalResults.map { comparison ->
                fun dates(group: ContextVitalGroup) =
                    group.dates
                        .take(5)
                        .joinToString(", ") { it.format(DateTimeFormatter.ofPattern("MMM d")) } +
                        if (group.days > 5) ", …" else ""
                val sourceLabel =
                    listOfNotNull(
                        comparison.source.packageName,
                        comparison.source.deviceManufacturer,
                        comparison.source.deviceModel,
                        comparison.source.deviceType?.let { "device type $it" },
                        comparison.source.recordingMethod?.let { "method $it" },
                        comparison.source.measurementSite?.let { "site $it" },
                    ).joinToString(" · ")

                fun group(
                    label: String,
                    values: ContextVitalGroup,
                ) = "$label ${"%.1f".format(
                    values.mean,
                )} ${comparison.unit} (n=${values.days} dates, ${values.sampleCount} readings; ${dates(values)})"
                WellnessBarItem(
                    "${comparison.contextLabel} · ${comparison.metricTitle}",
                    "$sourceLabel · ${group(
                        comparison.yesLabel,
                        comparison.yes,
                    )} · ${group(comparison.noLabel, comparison.no)}",
                    0f,
                )
            }
        val comparisons = sleepComparisons + vitalComparisons

        fun hasAnsweredContext(entry: DailyContextEntry) =
            factors.any { (_, answer) -> answer(entry) != null } || contextEnergyComparisonAnswer(entry) != null
        val pairedDates =
            contexts.count { (date, entry) ->
                sleep[date]?.let { it.isFinite() && it > 0.0 } == true && hasAnsweredContext(entry)
            }
        val pairedVitalDates =
            vitalsByDate.count { (date, summaries) ->
                val context = contexts[date] ?: return@count false
                hasAnsweredContext(context) &&
                    summaries.any {
                        it.title in comparedVitalTitles &&
                            it.source.packageName?.isNotBlank() == true &&
                            it.sampleCount > 0 &&
                            it.summary.average.isFinite() &&
                            it.summary.average > 0.0
                    }
            }
        val dateRange =
            history.map { it.date }.let { dates ->
                if (dates.isEmpty()) "no cached dates" else "${dates.minOrNull()}–${dates.maxOrNull()}"
            }
        return HealthWidget(
            "Daily context + sleep + vitals · exploratory",
            if (comparisons.isEmpty()) "Not enough paired data" else "${comparisons.size} comparisons",
            "$pairedDates context/sleep dates · $pairedVitalDates context/vital dates · $dateRange. Groups need at least 5 dates per answer and keep each exact source separate. Daily readings and sleep are paired by the same local Journal date; check-ins have no time, so temporal order is unknown. Energy compares self-reported 1–2/5 with 4–5/5; neutral 3 and unrecorded are excluded. Means are descriptive associations, not causes, illness/stress predictions, or independent confirmation across co-moving signals.",
            hasPermission = true,
            source = "On-device Health Connect cache + journal context",
            barItems = comparisons,
            hasData = comparisons.isNotEmpty(),
            comparisonSummary =
                (sleepSummaries + vitalSummaries)
                    .take(2)
                    .let { summaries ->
                        if (comparisons.size >
                            summaries.size
                        ) {
                            summaries + "${comparisons.size - summaries.size} more group comparisons"
                        } else {
                            summaries
                        }
                    }.joinToString(" · ")
                    .ifEmpty { null },
            comparisonCoverage =
                if (comparisons.isEmpty()) {
                    "Collecting baseline · $pairedDates answered context/sleep dates; 5 dates per answer group"
                } else {
                    "$pairedDates context/sleep dates · $pairedVitalDates context/vital dates"
                },
        )
    }

    private fun refreshNextAlarmClock() {
        nextAlarmStatus =
            try {
                val alarm = getSystemService(AlarmManager::class.java).nextAlarmClock
                alarm?.let { NextAlarmStatus.Reported(it.triggerTime) } ?: NextAlarmStatus.NoneReported
            } catch (_: RuntimeException) {
                NextAlarmStatus.Unavailable
            }
    }

    private fun refreshDailyOverviewData() {
        val today = LocalDate.now()
        if (dailyOverviewDate == today || dailyOverviewLoading) return
        dailyOverviewJob?.cancel()
        val generation = ++dailyOverviewLoadGeneration
        dailyOverviewLoading = true
        dailyOverviewJob =
            lifecycleScope.launch {
                try {
                    val client = healthClient
                    val granted =
                        if (client == null) {
                            emptySet()
                        } else {
                            runCatching {
                                client.permissionController.getGrantedPermissions()
                            }.getOrElse { return@launch }
                        }
                    val days = loadJournalWeek(granted, journalWeekStart(today), includePreviousDate = true)
                    if (generation == dailyOverviewLoadGeneration && today == LocalDate.now()) {
                        dailyOverviewDays = days
                        dailyOverviewDate = today
                    }
                } finally {
                    if (generation == dailyOverviewLoadGeneration) dailyOverviewLoading = false
                }
            }
    }

    private fun refreshJournalData() {
        if (!journalPageRequested) {
            showApp()
            return
        }
        journalRefreshJob?.cancel()
        val generation = ++journalLoadGeneration
        journalLoading = true
        journalRefreshJob =
            lifecycleScope.launch {
                try {
                    val client = healthClient
                    val granted =
                        if (client == null) {
                            emptySet()
                        } else {
                            runCatching {
                                client.permissionController.getGrantedPermissions()
                            }.getOrElse { return@launch }
                        }
                    val weekStart = selectedJournalWeekStart
                    val days = loadJournalWeek(granted, weekStart)
                    if (generation == journalLoadGeneration && weekStart == selectedJournalWeekStart) {
                        journalDays = days
                        loadedJournalWeek = weekStart
                    }
                } finally {
                    if (generation == journalLoadGeneration) journalLoading = false
                }
            }
    }

    private suspend fun loadJournalWeek(
        granted: Set<String>,
        weekStart: LocalDate,
        includePreviousDate: Boolean = false,
        strictReads: Boolean = false,
        requestedDates: List<LocalDate>? = null,
    ): List<JournalDay> {
        val client = healthClient
        val reader =
            object : JournalRecordReader {
                override suspend fun <T : Record> read(
                    type: KClass<T>,
                    range: TimeRangeFilter,
                ): List<T> = client?.let { readAllRecords(it, type, range) }.orEmpty()
            }
        return loadHealthJournalWeek(
            client,
            granted,
            weekStart,
            ZoneId.systemDefault(),
            LocationTrackingStore.activities(this),
            WeatherContextStore.read(this),
            MedicationNotebookStore.entries(this),
            activityIntensityFeatureAvailable,
            reader,
            includePreviousDate,
            strictReads,
            requestedDates,
        )
    }

    private suspend fun loggedHealthConnectWidgets(
        granted: Set<String>,
        zone: ZoneId,
    ): List<HealthWidget> {
        val today = LocalDate.now(zone)
        val firstDate = today.minusDays(7)
        val range =
            TimeRangeFilter.between(
                firstDate.atStartOfDay(zone).toInstant(),
                today.atStartOfDay(zone).toInstant(),
            )
        val client = healthClient ?: return emptyList()
        val hydrationPermission = HealthPermission.getReadPermission(HydrationRecord::class)
        val nutritionPermission = HealthPermission.getReadPermission(NutritionRecord::class)
        val mindfulnessPermission = HealthPermission.getReadPermission(MindfulnessSessionRecord::class)

        val hydrationTitle = "Hydration logged · 7d"
        val hydration =
            if (hydrationPermission !in granted) {
                HealthWidget(
                    hydrationTitle,
                    null,
                    "Optional read access is not allowed. Enable it in Settings → Permissions.",
                    false,
                )
            } else {
                val records = readOptionalHealthRecords(client, HydrationRecord::class, range, "hydration")
                if (records == null) {
                    HealthWidget(
                        hydrationTitle,
                        null,
                        "Couldn't read hydration records. Try again later; provider support may vary.",
                        true,
                        hasData = false,
                        unavailableReason = HealthWidgetUnavailableReason.ReadFailed,
                    )
                } else {
                    val uniqueRecords = records.distinctBy { it.metadata.id }
                    val loggedRecords =
                        uniqueRecords.filter {
                            val date = it.endTime.atZone(zone).toLocalDate()
                            date >= firstDate &&
                                date < today &&
                                it.volume.inLiters.isFinite() &&
                                it.volume.inLiters >= 0.0
                        }
                    val totals =
                        loggedRecords
                            .groupBy {
                                it.endTime.atZone(zone).toLocalDate() to
                                    it.metadata.dataOrigin.packageName
                            }.mapValues { (_, sourceRecords) -> sourceRecords.sumOf { it.volume.inLiters } }
                    val dates = totals.keys.map { it.first }.distinct()

                    fun binLabel(bin: Int) = "%02d–%02d".format(bin * 6, bin * 6 + 6)
                    val timeTotals = mutableMapOf<Triple<LocalDate, String, Int>, Double>()
                    var excludedIntervals = 0
                    loggedRecords.forEach { record ->
                        val bin = loggedTimeBin(record.startTime, record.endTime, zone)
                        if (bin == null) {
                            excludedIntervals++
                        } else {
                            val key =
                                Triple(
                                    record.endTime.atZone(zone).toLocalDate(),
                                    record.metadata.dataOrigin.packageName,
                                    bin,
                                )
                            timeTotals[key] = timeTotals.getOrDefault(key, 0.0) + record.volume.inLiters
                        }
                    }
                    val dailyItems =
                        totals.entries.sortedWith(compareBy({ it.key.first }, { it.key.second })).map { (key, liters) ->
                            WellnessBarItem(
                                "${key.first.format(DateTimeFormatter.ofPattern("M/d"))} · daily",
                                "${"%.2f".format(liters)} L logged · ${sourceLabel(key.second)}",
                                0f,
                            )
                        }
                    val timeItems =
                        timeTotals.entries
                            .sortedWith(
                                compareBy({ it.key.first }, { it.key.second }, { it.key.third }),
                            ).map { (key, liters) ->
                                WellnessBarItem(
                                    "${key.first.format(DateTimeFormatter.ofPattern("M/d"))} · ${binLabel(key.third)}",
                                    "${"%.2f".format(liters)} L logged · ${sourceLabel(key.second)}",
                                    0f,
                                )
                            }
                    HealthWidget(
                        hydrationTitle,
                        if (dates.isEmpty()) null else "${dates.size}/7 dates logged",
                        if (dates.isEmpty()) {
                            "No hydration records with a valid amount in the last 7 complete local dates. Missing logs are unknown, not zero."
                        } else {
                            "Logged amounts only · ${dates.size}/7 dates · rows stay separate by source. Time bins require the whole record interval within one 6-hour bin; $excludedIntervals spanning intervals are omitted from timing rows, not daily totals."
                        },
                        true,
                        source = "Health Connect hydration records; sources kept separate",
                        barItems = timeItems + dailyItems,
                        hasData = dates.isNotEmpty(),
                    )
                }
            }

        val nutritionTitle = "Nutrition logged · 7d"
        val nutrition =
            if (nutritionPermission !in granted) {
                HealthWidget(
                    nutritionTitle,
                    null,
                    "Optional read access is not allowed. Enable it in Settings → Permissions.",
                    false,
                )
            } else {
                val nutritionRecords = readOptionalHealthRecords(client, NutritionRecord::class, range, "nutrition")
                if (nutritionRecords == null) {
                    HealthWidget(
                        nutritionTitle,
                        null,
                        "Couldn't read nutrition records. Try again later; provider support may vary.",
                        true,
                        hasData = false,
                        unavailableReason = HealthWidgetUnavailableReason.ReadFailed,
                    )
                } else {
                    val records = nutritionRecords.distinctBy { it.metadata.id }
                    val groups = records.groupBy { it.metadata.dataOrigin.packageName }
                    val rows = mutableListOf<Triple<LocalDate, String, WellnessBarItem>>()
                    val loggedDates = mutableSetOf<LocalDate>()
                    val energyDates = mutableSetOf<LocalDate>()
                    val proteinDates = mutableSetOf<LocalDate>()
                    val caffeineDates = mutableSetOf<LocalDate>()
                    val fiberDates = mutableSetOf<LocalDate>()
                    val sodiumDates = mutableSetOf<LocalDate>()
                    val spanningRecords = mutableSetOf<Pair<String, String>>()

                    fun binLabel(bin: Int) = "%02d–%02d".format(bin * 6, bin * 6 + 6)
                    groups.forEach { (source, sourceRecords) ->
                        fun totals(value: (NutritionRecord) -> Double?) =
                            sumLoggedDailyAmounts(
                                firstDate,
                                7,
                                sourceRecords.mapNotNull { record ->
                                    value(
                                        record,
                                    )?.let { LoggedDailyAmount(record.endTime.atZone(zone).toLocalDate(), it) }
                                },
                            )

                        fun timeTotals(value: (NutritionRecord) -> Double?): Map<Pair<LocalDate, Int>, Double> {
                            val values = mutableMapOf<Pair<LocalDate, Int>, Double>()
                            sourceRecords.forEach records@{ record ->
                                val date = record.endTime.atZone(zone).toLocalDate()
                                if (date < firstDate || date >= today) return@records
                                val amount = value(record)?.takeIf { it.isFinite() && it >= 0.0 } ?: return@records
                                val bin = loggedTimeBin(record.startTime, record.endTime, zone)
                                if (bin == null) {
                                    spanningRecords += source to record.metadata.id
                                } else {
                                    val key = date to bin
                                    values[key] = values.getOrDefault(key, 0.0) + amount
                                }
                            }
                            return values
                        }
                        val energy = totals { it.energy?.inKilocalories }
                        val protein = totals { it.protein?.inGrams }
                        val caffeine = totals { it.caffeine?.inGrams?.times(1000.0) }
                        val fiber = totals { it.dietaryFiber?.inGrams }
                        val sodium = totals { it.sodium?.inGrams?.times(1000.0) }
                        energyDates += energy.keys
                        proteinDates += protein.keys
                        caffeineDates += caffeine.keys
                        fiberDates += fiber.keys
                        sodiumDates += sodium.keys
                        val dailyKeys =
                            (energy.keys + protein.keys + caffeine.keys + fiber.keys + sodium.keys)
                                .distinct()
                                .sorted()
                        dailyKeys.forEach { date ->
                            val amounts =
                                listOfNotNull(
                                    energy[date]?.let { "${it.roundToInt()} kcal logged" },
                                    protein[date]?.let { "${"%.1f".format(it)} g protein" },
                                    caffeine[date]?.let { "${it.roundToInt()} mg caffeine logged" },
                                    fiber[date]?.let { "${"%.1f".format(it)} g fiber" },
                                    sodium[date]?.let { "${it.roundToInt()} mg sodium" },
                                )
                            if (amounts.isNotEmpty()) {
                                loggedDates += date
                                rows +=
                                    Triple(
                                        date,
                                        source,
                                        WellnessBarItem(
                                            "${date.format(DateTimeFormatter.ofPattern("M/d"))} · daily",
                                            "${amounts.joinToString(" · ")} · ${sourceLabel(source)}",
                                            0f,
                                        ),
                                    )
                            }
                        }
                        val energyTime = timeTotals { it.energy?.inKilocalories }
                        val proteinTime = timeTotals { it.protein?.inGrams }
                        val caffeineTime = timeTotals { it.caffeine?.inGrams?.times(1000.0) }
                        val fiberTime = timeTotals { it.dietaryFiber?.inGrams }
                        val sodiumTime = timeTotals { it.sodium?.inGrams?.times(1000.0) }
                        val timeKeys =
                            (
                                energyTime.keys + proteinTime.keys + caffeineTime.keys + fiberTime.keys +
                                    sodiumTime.keys
                            ).distinct()
                                .sortedWith(compareBy({ it.first }, { it.second }))
                        timeKeys.forEach { key ->
                            val amounts =
                                listOfNotNull(
                                    energyTime[key]?.let { "${it.roundToInt()} kcal" },
                                    proteinTime[key]?.let { "${"%.1f".format(it)} g protein" },
                                    caffeineTime[key]?.let { "${it.roundToInt()} mg caffeine" },
                                    fiberTime[key]?.let { "${"%.1f".format(it)} g fiber" },
                                    sodiumTime[key]?.let { "${it.roundToInt()} mg sodium" },
                                )
                            if (amounts.isNotEmpty()) {
                                rows +=
                                    Triple(
                                        key.first,
                                        source,
                                        WellnessBarItem(
                                            "${key.first.format(
                                                DateTimeFormatter.ofPattern("M/d"),
                                            )} · ${binLabel(key.second)}",
                                            "${amounts.joinToString(" · ")} · ${sourceLabel(source)}",
                                            0f,
                                        ),
                                    )
                            }
                        }
                    }
                    HealthWidget(
                        nutritionTitle,
                        if (loggedDates.isEmpty()) null else "${loggedDates.size}/7 dates with values",
                        if (loggedDates.isEmpty()) {
                            "No valid energy, protein, caffeine, fiber, or sodium values returned in the last 7 complete local dates. Missing fields are unknown, not zero."
                        } else {
                            "Logged-value days · energy ${energyDates.size}/7 · protein ${proteinDates.size}/7 · caffeine ${caffeineDates.size}/7 · fiber ${fiberDates.size}/7 · sodium ${sodiumDates.size}/7. Explicit zero values remain visible; source rows stay separate and are not intake targets. ${spanningRecords.size} records crossing a 6-hour/local-day boundary are excluded from time bins but retained in daily totals."
                        },
                        true,
                        source = "Health Connect nutrition records; sources kept separate",
                        barItems =
                            rows
                                .sortedWith(
                                    compareBy({ it.first }, { it.second }, { it.third.label }),
                                ).map { it.third },
                        hasData = loggedDates.isNotEmpty(),
                    )
                }
            }

        val mindfulnessTitle = "Mindfulness sessions · 7d"
        val mindfulness =
            when {
                !mindfulnessFeatureAvailable ->
                    HealthWidget(
                        mindfulnessTitle,
                        null,
                        "Mindfulness sessions are not supported by this Health Connect provider.",
                        true,
                        hasData = false,
                        unavailableReason = HealthWidgetUnavailableReason.Unsupported,
                    )
                mindfulnessPermission !in granted ->
                    HealthWidget(
                        mindfulnessTitle,
                        null,
                        "Optional read access is not allowed. Enable it in Settings → Permissions.",
                        false,
                    )
                else -> {
                    val records =
                        readOptionalHealthRecords(client, MindfulnessSessionRecord::class, range, "mindfulness")
                    if (records == null) {
                        HealthWidget(
                            mindfulnessTitle,
                            null,
                            "Couldn't read mindfulness sessions. Try again later.",
                            true,
                            hasData = false,
                            unavailableReason = HealthWidgetUnavailableReason.ReadFailed,
                        )
                    } else {
                        val totals =
                            records
                                .distinctBy { it.metadata.id }
                                .filter {
                                    it.startTime.atZone(zone).toLocalDate() >= firstDate &&
                                        it.startTime.atZone(zone).toLocalDate() < today
                                }.groupBy {
                                    it.startTime.atZone(zone).toLocalDate() to it.metadata.dataOrigin.packageName
                                }.mapValues { (_, sourceRecords) ->
                                    sumNonOverlappingDurations(
                                        sourceRecords.map { it.startTime to it.endTime },
                                    ).toMinutes()
                                }.filterValues { it > 0 }
                        val dates = totals.keys.map { it.first }.distinct()
                        val items =
                            totals.entries
                                .sortedWith(compareBy({ it.key.first }, { it.key.second }))
                                .map { (key, minutes) ->
                                    WellnessBarItem(
                                        key.first.format(DateTimeFormatter.ofPattern("M/d")),
                                        "${formatDurationMinutes(minutes)} · ${sourceLabel(key.second)}",
                                        0f,
                                    )
                                }
                        HealthWidget(
                            mindfulnessTitle,
                            if (dates.isEmpty()) null else "${dates.size}/7 dates logged",
                            if (dates.isEmpty()) {
                                "No mindfulness sessions returned in the last 7 complete local dates. Missing logs are unknown, not zero."
                            } else {
                                "Recorded session duration only · ${dates.size}/7 dates · overlaps are counted once per source; sources stay separate."
                            },
                            true,
                            source = "Health Connect mindfulness sessions; sources kept separate",
                            barItems = items,
                            hasData = dates.isNotEmpty(),
                        )
                    }
                }
            }
        val caffeineSleep = caffeineSleepTimingWidget(granted, zone)
        return listOf(hydration, nutrition, caffeineSleep, mindfulness)
    }

    private suspend fun caffeineSleepTimingWidget(
        granted: Set<String>,
        zone: ZoneId,
    ): HealthWidget {
        val title = "Caffeine timing + sleep · exploratory"
        val nutritionPermission = HealthPermission.getReadPermission(NutritionRecord::class)
        val sleepPermission = HealthPermission.getReadPermission(SleepSessionRecord::class)
        if (nutritionPermission !in granted) {
            return HealthWidget(
                title,
                null,
                "Optional Nutrition access is required. Enable it in Settings → Permissions.",
                false,
            )
        }
        if (sleepPermission !in granted) {
            return HealthWidget(
                title,
                null,
                "Health Connect sleep access is required for this descriptive comparison.",
                false,
            )
        }
        val client =
            healthClient ?: return HealthWidget(
                title,
                null,
                "Health Connect is unavailable.",
                true,
                hasData = false,
                comparisonCoverage = "Health Connect unavailable",
            )
        val today = LocalDate.now(zone)
        val historyPermission = HealthPermission.PERMISSION_READ_HEALTH_DATA_HISTORY
        val days = if (historyPermission in granted) 30 else 29
        val firstDate = today.minusDays(days.toLong())
        val range =
            TimeRangeFilter.between(
                firstDate.atStartOfDay(zone).toInstant().minus(Duration.ofHours(8)),
                today.atStartOfDay(zone).toInstant(),
            )
        val nutritionRecords = readOptionalHealthRecords(client, NutritionRecord::class, range, "caffeine timing")
        if (nutritionRecords == null) {
            return HealthWidget(
                title,
                null,
                "Couldn't read nutrition records. Try again later; provider history support may vary.",
                true,
                hasData = false,
                comparisonCoverage = "Nutrition records unavailable",
                unavailableReason = HealthWidgetUnavailableReason.ReadFailed,
            )
        }
        val sleepRecords = readOptionalHealthRecords(client, SleepSessionRecord::class, range, "caffeine timing sleep")
        if (sleepRecords == null) {
            return HealthWidget(
                title,
                null,
                "Couldn't read sleep records. Try again later; provider history support may vary.",
                true,
                hasData = false,
                comparisonCoverage = "Sleep records unavailable",
                unavailableReason = HealthWidgetUnavailableReason.ReadFailed,
            )
        }
        val caffeine =
            nutritionRecords.distinctBy { it.metadata.id }.mapNotNull { record ->
                val milligrams = record.caffeine?.inGrams?.times(1000.0) ?: return@mapNotNull null
                LoggedCaffeineInterval(
                    record.metadata.dataOrigin.packageName,
                    record.startTime,
                    record.endTime,
                    milligrams,
                )
            }
        val sleep =
            sleepRecords.distinctBy { it.metadata.id }.map {
                LoggedSleepInterval(it.metadata.dataOrigin.packageName, it.startTime, it.endTime)
            }
        val caffeineSummary = summarizeLoggedCaffeineTimingWithSleep(caffeine, sleep, firstDate, days, zone)
        val comparisons = caffeineSummary.comparisons
        val rows =
            comparisons.flatMap { comparison ->
                val sourcePair = "${sourceLabel(comparison.caffeineSource)} → ${sourceLabel(comparison.sleepSource)}"
                listOf(
                    WellnessBarItem(
                        "Last caffeine log 4–8h before sleep",
                        "${comparison.earlierNights} nights · ${formatDurationMinutes(
                            comparison.earlierMeanSleepMinutes.roundToInt().toLong(),
                        )} mean recorded sleep · $sourcePair",
                        0f,
                    ),
                    WellnessBarItem(
                        "Last caffeine log <4h before sleep",
                        "${comparison.laterNights} nights · ${formatDurationMinutes(
                            comparison.laterMeanSleepMinutes.roundToInt().toLong(),
                        )} mean recorded sleep · $sourcePair",
                        0f,
                    ),
                )
            }
        return HealthWidget(
            title,
            if (rows.isEmpty()) "Not enough paired logs" else "${comparisons.size} source-pair comparisons",
            if (rows.isEmpty()) {
                "Up to $days complete local sleep-start dates; uses the longest recorded 2–16h session per source/date as a main-sleep heuristic; need at least 5 nights in both timing groups for one nutrition/sleep source pair. Nights with no caffeine log are excluded, not assumed caffeine-free."
            } else {
                "Last $days complete local sleep-start dates · longest 2–16h session per source/date is used as a main-sleep heuristic · each source pair stays separate · timing uses whole caffeine-record intervals within one 4-hour half of the 8-hour window before sleep start · ambiguous boundary records are not categorized; no-log nights are excluded, not treated as caffeine-free. Descriptive association only; food logs may be incomplete, and session duration is not sleep quality."
            },
            true,
            source = "Health Connect nutrition and sleep records; sources kept separate",
            barItems = rows,
            hasData = rows.isNotEmpty(),
            comparisonSummary =
                comparisons.firstOrNull()?.let { comparison ->
                    "4–8h before sleep: ${formatDurationMinutes(
                        comparison.earlierMeanSleepMinutes.roundToInt().toLong(),
                    )} mean sleep (n=${comparison.earlierNights}) vs <4h: ${formatDurationMinutes(
                        comparison.laterMeanSleepMinutes.roundToInt().toLong(),
                    )} (n=${comparison.laterNights})"
                },
            comparisonCoverage =
                if (comparisons.isEmpty()) {
                    val bestCoverage =
                        caffeineSummary.sourcePairCoverage.maxByOrNull {
                            minOf(it.earlierNights, it.laterNights)
                        }
                    bestCoverage?.let {
                        "Collecting baseline · ${it.earlierNights}/5 earlier, ${it.laterNights}/5 later nights"
                    } ?: "Collecting baseline · need 5 nights in both timing groups"
                } else {
                    "${comparisons.size} source pairs meet 5+ nights per timing group"
                },
        )
    }

    private suspend fun screenTimeSleepComparisonWidget(
        granted: Set<String>,
        zone: ZoneId,
    ): HealthWidget {
        val title = "Screen time + sleep · exploratory"
        if (!WellnessData.hasUsageAccess(this)) {
            return HealthWidget(
                title,
                null,
                "Enable Usage access in Settings → Permissions to compare screen time with sleep.",
                false,
            )
        }
        val sleepPermission = HealthPermission.getReadPermission(SleepSessionRecord::class)
        if (sleepPermission !in granted) {
            return HealthWidget(
                title,
                null,
                "Allow Health Connect sleep access to compare screen time with sleep.",
                false,
            )
        }
        val client =
            healthClient ?: return HealthWidget(
                title,
                null,
                "Health Connect is unavailable.",
                true,
                hasData = false,
                comparisonCoverage = "Health Connect unavailable",
            )
        val today = LocalDate.now(zone)
        val firstDate = today.minusDays(30)
        val screenTimeByDate =
            withContext(Dispatchers.IO) {
                WellnessData.screenTimeByDate(this@MainActivity, firstDate, today)
            }
        val sessions =
            readAllRecords(
                client,
                SleepSessionRecord::class,
                TimeRangeFilter.between(
                    firstDate.atStartOfDay(zone).toInstant(),
                    today.atTime(6, 0).atZone(zone).toInstant(),
                ),
            ).distinctBy { it.startTime to it.endTime }
        val sleepMinutesByNight =
            sessions
                .groupBy { session ->
                    val start = session.startTime.atZone(zone)
                    journalBucketDate(start.toLocalDate(), start.toLocalTime())
                }.filterKeys { it >= firstDate && it < today }
                .mapValues { (_, nights) -> sleepDuration(nights).toMinutes() }
                .filterValues { it > 0L }
        val comparison = compareScreenTimeAndSleep(screenTimeByDate, sleepMinutesByNight)
        val range =
            comparison.firstDate?.let { "$it–${comparison.lastDate}" }
                ?: "$firstDate–${today.minusDays(1)}"
        val coverage =
            "$range · ${comparison.pairedDays} paired days · ${comparison.screenTimeDays}/30 screen-time days · " +
                "${comparison.recordedSleepNights}/30 recorded sleep nights. Missing days aren't zero; " +
                "Usage access can't confirm complete-day coverage."
        val lower = comparison.lowerScreenTime
        val higher = comparison.higherScreenTime
        val supportingText =
            if (lower == null || higher == null) {
                "No comparison shown: need at least 14 paired days, 50% coverage of the larger set, and 5 days in each screen-time group. $coverage."
            } else {
                "Lower screen-time days: ${formatUsageDuration(
                    lower.meanScreenTimeMillis.toLong(),
                )} screen time, ${formatDurationHours(
                    lower.meanSleepHours,
                )} sleep (n=${lower.days}); higher: ${formatUsageDuration(
                    higher.meanScreenTimeMillis.toLong(),
                )} screen time, ${formatDurationHours(
                    higher.meanSleepHours,
                )} sleep (n=${higher.days}). $coverage. Descriptive only; no cause inferred."
            }
        return HealthWidget(
            title,
            if (lower == null || higher == null) "Insufficient paired data" else "Exploratory comparison",
            supportingText,
            true,
            source = "Android Usage Stats + Health Connect sleep",
            hasData = lower != null && higher != null,
            comparisonSummary =
                if (lower != null && higher != null) {
                    "Lower screen time: ${formatDurationHours(
                        lower.meanSleepHours,
                    )} sleep (n=${lower.days}) vs higher: ${formatDurationHours(
                        higher.meanSleepHours,
                    )} (n=${higher.days})"
                } else {
                    null
                },
            comparisonCoverage =
                pairedCoverageLabel(
                    comparison.pairedDays,
                    windowCount = 30,
                    minimumPairedCount = 14,
                    period = "days",
                    eligible = lower != null && higher != null,
                ),
        )
    }

    private suspend fun buildSleepAppUse24HourWidget(
        granted: Set<String>,
        zone: ZoneId,
    ): HealthWidget {
        val title = "Sleep + app use · 24h"
        val endMillis = System.currentTimeMillis()
        val startMillis = endMillis - Duration.ofHours(24).toMillis()
        val start = Instant.ofEpochMilli(startMillis)
        val end = Instant.ofEpochMilli(endMillis)
        val usageAccess = WellnessData.hasUsageAccess(this)
        val appUseMillis =
            if (usageAccess) {
                withContext(Dispatchers.IO) {
                    WellnessData.foregroundAppUsageMillis(this@MainActivity, startMillis, endMillis)
                }
            } else {
                null
            }
        val sleepPermission = HealthPermission.getReadPermission(SleepSessionRecord::class) in granted
        val client = healthClient
        val sessions =
            if (sleepPermission && client != null) {
                readAllRecords(
                    client,
                    SleepSessionRecord::class,
                    TimeRangeFilter.between(start, end),
                ).distinctBy { it.startTime to it.endTime }
            } else {
                emptyList()
            }
        val sleepMillis =
            if (sleepPermission && client != null && sessions.isNotEmpty()) {
                val clippedIntervals =
                    sessions.mapNotNull { session ->
                        val clippedStart = maxOf(session.startTime, start)
                        val clippedEnd = minOf(session.endTime, end)
                        (clippedStart to clippedEnd).takeIf { clippedStart.isBefore(clippedEnd) }
                    }
                sumNonOverlappingDurations(clippedIntervals).toMillis()
            } else {
                null
            }
        val meter = durationDayMeter(sleepMillis, appUseMillis)
        val value =
            meter?.let {
                "${sleepMillis?.let(::formatUsageDuration) ?: "—"} / ${appUseMillis?.let(::formatUsageDuration) ?: "—"}"
            }
        val window = "${start.atZone(
            zone,
        ).format(
            DateTimeFormatter.ofPattern("M/d HH:mm"),
        )}–${end.atZone(zone).format(DateTimeFormatter.ofPattern("M/d HH:mm"))} (${zone.id})"
        val sleepDetails =
            when {
                client == null -> "Sleep: Health Connect is unavailable."
                !sleepPermission -> "Sleep: grant Health Connect Sleep read access in Settings → Permissions."
                sleepMillis == null ->
                    "Sleep: no session was returned in this window; missing records are " +
                        "unknown, not zero."
                else -> "Sleep: ${formatUsageDuration(
                    sleepMillis,
                )} from ${sessions.size} returned session(s), clipped to this window; overlaps count once."
            }
        val appUseDetails =
            when {
                !usageAccess -> "App use: grant Android Usage access in Settings → Permissions."
                appUseMillis == null -> "App use: Android Usage Events could not be read."
                else ->
                    "App use: ${formatUsageDuration(appUseMillis)} of foreground activity time while the screen is " +
                        "interactive and the keyguard is hidden, excluding this app; background media services are " +
                        "not counted."
            }
        val supportingText =
            "Trailing 24-hour window: $window. $sleepDetails $appUseDetails " +
                "The durations are independent and may overlap; arcs are drawn " +
                "consecutively for comparison, not as a partition of the day. " +
                "When their combined duration exceeds 24 hours, the ring fills " +
                "to 24 hours; the exact durations remain shown above. Usage Events " +
                "screen and keyguard markers suppress locked or non-interactive " +
                "periods where Android supplies them. App foreground time is not " +
                "device screen-on time, and Android does not guarantee complete " +
                "Usage Events coverage; all events still retained by Android are " +
                "used to infer foreground state at the window start, but detailed " +
                "events are retained only for a few days."
        return HealthWidget(
            title = title,
            value = value,
            supportingText = supportingText,
            hasPermission = sleepPermission || usageAccess,
            source = "Health Connect sleep sessions and Android Usage Events",
            meter = meter,
            hasData = meter != null,
        )
    }

    private suspend fun weatherSleepAssociationWidget(
        granted: Set<String>,
        zone: ZoneId,
    ): HealthWidget {
        val title = "Weather + sleep · exploratory"
        if (!WeatherContextStore.enabled(this)) {
            return HealthWidget(
                title,
                null,
                "Enable hourly weather context to compare local temperature samples with recorded sleep.",
                true,
                hasData = false,
                comparisonCoverage = "Enable hourly weather context",
            )
        }
        val sleepPermission = HealthPermission.getReadPermission(SleepSessionRecord::class)
        if (sleepPermission !in granted) {
            return HealthWidget(title, null, "Requires Health Connect Sleep read access.", false)
        }
        val client =
            healthClient ?: return HealthWidget(
                title,
                null,
                "Health Connect is unavailable.",
                true,
                hasData = false,
                comparisonCoverage = "Health Connect unavailable",
            )
        val today = LocalDate.now(zone)
        val firstDay = today.minusDays(30)
        val records =
            readAllRecords(
                client,
                SleepSessionRecord::class,
                TimeRangeFilter.between(
                    firstDay.atTime(20, 0).atZone(zone).toInstant(),
                    today.atTime(6, 0).atZone(zone).toInstant(),
                ),
            ).distinctBy { it.startTime to it.endTime }
        val recordedNights =
            records
                .groupBy {
                    val start = it.startTime.atZone(zone)
                    journalBucketDate(start.toLocalDate(), start.toLocalTime())
                }.filterKeys { it >= firstDay && it < today }
                .mapNotNull { (date, nights) ->
                    val minutes = sleepDuration(nights).toMinutes()
                    val mainSleep = nights.maxByOrNull { Duration.between(it.startTime, it.endTime) }
                    if (minutes <= 0 ||
                        mainSleep == null
                    ) {
                        null
                    } else {
                        Triple(date, minutes / 60.0, mainSleep.startTime.toEpochMilli())
                    }
                }
        val weatherSamples =
            WeatherContextStore.read(this).mapNotNull { sample ->
                if (!sample.weatherAvailable) {
                    null
                } else {
                    sample.temperatureC?.let { TimedTemperatureSample(sample.timeMillis, it) }
                }
            }
        val observations =
            recordedNights.mapNotNull { (date, hours, sleepStart) ->
                meanTemperatureBeforeSleep(sleepStart, weatherSamples)?.let { temperature ->
                    WeatherSleepObservation(date, temperature, hours)
                }
            }
        val association = summarizeWeatherSleepAssociation(observations, recordedNights.size)
        val supportingText =
            if (association == null) {
                "No comparison shown: ${observations.size}/${recordedNights.size} recorded nights had at least 3 modeled temperature samples in the 24 h before sleep. Need 14 paired nights, at least 50% coverage, and 5 nights in each temperature group; last 30 complete local nights."
            } else {
                "Lower-temp mean ${"%.1f".format(
                    association.cooler.meanTemperatureC,
                )} °C (n=${association.cooler.nights}): ${formatDurationHours(
                    association.cooler.meanSleepHours,
                )} per night; higher-temp mean ${"%.1f".format(
                    association.warmer.meanTemperatureC,
                )} °C (n=${association.warmer.nights}): ${formatDurationHours(
                    association.warmer.meanSleepHours,
                )} per night. ${association.pairedNights}/${association.recordedNights} recorded nights matched; 3+ modeled temperature samples in the 24 h before the longest session, last 30 complete local nights. Exploratory association only; no cause inferred."
            }
        return HealthWidget(
            title,
            if (association == null) "Insufficient matched data" else "Exploratory association",
            supportingText,
            true,
            source = "Open-Meteo modeled temperature + Health Connect sleep",
            hasData = association != null,
            comparisonSummary =
                association?.let {
                    "Cooler nights: ${formatDurationHours(
                        it.cooler.meanSleepHours,
                    )} sleep (n=${it.cooler.nights}) vs warmer: ${formatDurationHours(
                        it.warmer.meanSleepHours,
                    )} (n=${it.warmer.nights})"
                },
            comparisonCoverage =
                pairedCoverageLabel(
                    association?.pairedNights ?: observations.size,
                    windowCount = 30,
                    minimumPairedCount = 14,
                    period = "nights",
                    eligible = association != null,
                ),
        )
    }

    private fun personalTrendSummaryWidget(allWidgets: Map<HealthCategory, List<HealthWidget>>): HealthWidget {
        val summaries =
            listOf(
                "HRV · 30d" to allWidgets[HealthCategory.Vitals].orEmpty().firstOrNull { it.title == "HRV baseline" },
                "Resting HR · 30d" to
                    allWidgets[HealthCategory.Vitals].orEmpty().firstOrNull {
                        it.title == "Resting heart-rate baseline"
                    },
                "Sleep · 7d" to allWidgets[HealthCategory.Sleep].orEmpty().firstOrNull { it.title == "Sleep baseline" },
                "Workouts · week" to
                    allWidgets[HealthCategory.Activity].orEmpty().firstOrNull { it.title == "Workouts this week" },
            )
        val rows =
            summaries.map { (label, widget) ->
                val detail =
                    widget?.atAGlanceText ?: "Unavailable · ${widget?.supportingText ?: "permission or records needed"}"
                WellnessBarItem(label, detail, 0f)
            }
        return HealthWidget(
            "Personal trends",
            "Four separate comparisons",
            "Health Connect (sources may combine). HRV/RHR: today vs previous 30 complete days; sleep: latest vs previous 7 nights; workouts: current local week. Coverage per row; no combined score.",
            true,
            source = "Existing Health Connect summaries",
            barItems = rows,
            hasData = true,
        )
    }

    private fun workoutPerformanceWidget(
        history: List<JournalDay>,
        powerEnabled: Boolean,
        speedEnabled: Boolean,
        runningCadenceEnabled: Boolean,
        heartRateEnabled: Boolean,
        distanceEnabled: Boolean,
        exerciseEnabled: Boolean,
    ): HealthWidget {
        val title = "Workout HR, pace, power + cadence"
        val firstDate = LocalDate.now().minusDays(89)
        val observations =
            history
                .flatMap { it.workoutMetrics }
                .filter { it.date >= firstDate }
                .filter {
                    exerciseEnabled &&
                        when {
                            it.metric.startsWith("Average heart rate") -> heartRateEnabled
                            it.metric.startsWith("Elapsed pace") -> distanceEnabled
                            it.metric.startsWith("Power") -> powerEnabled
                            it.metric.startsWith("Speed") -> speedEnabled
                            it.metric.startsWith("Running cadence") -> runningCadenceEnabled
                            else -> true
                        }
                }
        val comparisons = compareWorkoutMetrics(observations)
        val items =
            comparisons.map { comparison ->
                val unit =
                    when {
                        comparison.metric.startsWith("Average heart rate") -> "bpm"
                        comparison.metric.startsWith("Elapsed pace") -> "min/km"
                        comparison.metric.startsWith("Power") -> "W"
                        comparison.metric.startsWith("Speed") -> "m/s"
                        comparison.metric.startsWith("Running cadence") -> "steps/min"
                        else -> "rpm"
                    }
                val precision =
                    when {
                        comparison.metric.startsWith("Elapsed pace") || comparison.metric.startsWith("Speed") -> 2
                        else -> 0
                    }
                val duration =
                    comparison.sessionDurationMinutes?.let {
                        "current elapsed session ${formatDurationMinutes(
                            it,
                        )}"
                    }
                val baselineDuration =
                    comparison.baselineMeanDurationMinutes?.let {
                        "prior mean elapsed session ${formatDurationMinutes(it.toLong())}"
                    }
                val sampleCoverage =
                    when {
                        comparison.currentSampleCount != null && comparison.baselineSampleCount != null ->
                            "${comparison.currentSampleCount} current / ${comparison.baselineSampleCount} baseline samples"
                        comparison.currentSampleCount != null ->
                            "${comparison.currentSampleCount} current samples; prior count unavailable"
                        else -> "sample counts unavailable"
                    }
                WellnessBarItem(
                    "${comparison.activity} · ${comparison.metric.substringBefore(" (")}",
                    "${"%.${precision}f".format(
                        comparison.value,
                    )} $unit vs ${"%.${precision}f".format(
                        comparison.baseline,
                    )} $unit baseline · ${comparison.baselineSessions} prior same-type sessions · $sampleCoverage" +
                        listOfNotNull(duration, baselineDuration)
                            .joinToString(prefix = " · ", separator = " · ")
                            .takeIf {
                                duration !=
                                    null ||
                                    baselineDuration != null
                            }.orEmpty() +
                        " · ${sourceLabel(comparison.source)} · ${comparison.date}",
                    0f,
                )
            }
        return HealthWidget(
            title,
            if (items.isEmpty()) "No comparable sessions" else "${items.size} comparisons",
            "Last 90 days. Each result compares the latest session with the previous 3 same-type sessions from the same source. Permissions · exercise: ${if (exerciseEnabled) "allowed" else "not allowed"}; heart rate: ${if (heartRateEnabled) "allowed" else "not allowed"}; distance: ${if (distanceEnabled) "allowed" else "not allowed"}; power: ${if (powerEnabled) "allowed" else "not allowed"}; speed: ${if (speedEnabled) "allowed" else "not allowed"}; running cadence: ${if (runningCadenceEnabled) "allowed" else "not allowed"}; cycling cadence uses workout access. Samples fit one same-source session; pace is elapsed time divided by matched distance and may include pauses. Descriptive, not a performance or medical target.",
            exerciseEnabled,
            source = "Health Connect workout sessions and series",
            barItems = items,
            hasData = items.isNotEmpty(),
        )
    }

    private suspend fun weeklyWorkoutsWidget(
        granted: Set<String>,
        zone: ZoneId,
    ): HealthWidget {
        val title = "Workouts this week"
        val permission = HealthPermission.getReadPermission(ExerciseSessionRecord::class)
        if (permission !in granted) return HealthWidget(title, null, null, false)
        val client = healthClient ?: return HealthWidget(title, null, null, true)
        val today = LocalDate.now(zone)
        val weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
        val weekEnd = weekStart.plusDays(7)
        val start = weekStart.atStartOfDay(zone).toInstant()
        val end = weekEnd.atStartOfDay(zone).toInstant()
        val sessions =
            readAllRecords(
                client,
                ExerciseSessionRecord::class,
                TimeRangeFilter.between(start, end),
            ).map { it.startTime to it.endTime }
        val summary = summarizeWeeklyWorkouts(sessions, start, end, zone)
        val weekLabel = "${weekStart.format(
            DateTimeFormatter.ofPattern("M/d"),
        )}–${weekEnd.minusDays(1).format(DateTimeFormatter.ofPattern("M/d"))}"
        return HealthWidget(
            title,
            if (summary.sessionCount == 0) "No workouts" else "${summary.sessionCount} workouts",
            if (summary.sessionCount == 0) {
                "$weekLabel · no Health Connect workout sessions recorded"
            } else {
                "$weekLabel · ${summary.activeDays} active days · ${formatDurationMinutes(
                    summary.durationMinutes,
                )} total · Health Connect sessions only"
            },
            true,
            source = "Health Connect sessions",
            hasData = summary.sessionCount > 0,
            atAGlanceText =
                if (summary.sessionCount == 0) {
                    "No Health Connect workouts recorded this week"
                } else {
                    "${summary.sessionCount} sessions · ${summary.activeDays} active days · ${formatDurationMinutes(
                        summary.durationMinutes,
                    )}"
                },
        )
    }

    private suspend fun recentWorkoutsWidget(
        granted: Set<String>,
        zone: ZoneId,
        timeFormat: DateTimeFormatter,
    ): HealthWidget {
        val title = "Recent workouts"
        val sessionPermission = HealthPermission.getReadPermission(ExerciseSessionRecord::class)
        if (sessionPermission !in granted) return HealthWidget(title, null, null, false)
        val client = healthClient ?: return HealthWidget(title, null, null, false)
        val now = Instant.now()
        val firstDay = LocalDate.now().minusDays((historyDays - 1).toLong())
        val range = TimeRangeFilter.between(firstDay.atStartOfDay(zone).toInstant(), now)
        val sessions =
            readAllRecords(client, ExerciseSessionRecord::class, range)
                .distinctBy { Triple(it.startTime, it.endTime, it.metadata.dataOrigin.packageName) }
                .sortedByDescending { it.endTime }
        if (sessions.isEmpty()) {
            return HealthWidget(title, null, noRecordHint("the selected $historyDays-day range"), true)
        }
        val distancePermission = HealthPermission.getReadPermission(DistanceRecord::class)
        val caloriePermission = HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class)
        val distances =
            if (distancePermission in
                granted
            ) {
                readAllRecords(client, DistanceRecord::class, range)
            } else {
                emptyList()
            }
        val calories =
            if (caloriePermission in granted) {
                readAllRecords(client, ActiveCaloriesBurnedRecord::class, range)
            } else {
                emptyList()
            }
        val distanceMetrics =
            distances.map { record ->
                TimedWorkoutMetric(
                    record.startTime,
                    record.endTime,
                    record.metadata.dataOrigin.packageName,
                    record.distance.inMeters,
                )
            }
        val calorieMetrics =
            calories.map { record ->
                TimedWorkoutMetric(
                    record.startTime,
                    record.endTime,
                    record.metadata.dataOrigin.packageName,
                    record.energy.inKilocalories,
                )
            }
        healthConnectWorkouts =
            sessions.map { session ->
                val source = session.metadata.dataOrigin.packageName
                val type =
                    ExerciseSessionRecord.EXERCISE_TYPE_INT_TO_STRING_MAP[session.exerciseType]
                        ?.replace('_', ' ')
                        ?.lowercase()
                        ?.replaceFirstChar(Char::uppercase) ?: "Workout"
                HealthConnectWorkoutSummary(
                    id = session.metadata.id,
                    type = type,
                    title = session.title?.takeIf(String::isNotBlank),
                    startLabel = session.startTime.atZone(zone).format(timeFormat),
                    endLabel = session.endTime.atZone(zone).format(timeFormat),
                    durationMinutes = Duration.between(session.startTime, session.endTime).toMinutes(),
                    distanceKilometers =
                        if (distancePermission in granted) {
                            sessionMetricValue(session, sessions, distanceMetrics)?.div(1000)
                        } else {
                            null
                        },
                    energyKilocalories =
                        if (caloriePermission in granted) {
                            sessionMetricValue(session, sessions, calorieMetrics)
                        } else {
                            null
                        },
                    source = sourceLabel(source),
                    startTimeMillis = session.startTime.toEpochMilli(),
                    plannedExerciseSessionId = session.plannedExerciseSessionId,
                    laps =
                        session.laps.sortedBy { it.startTime }.mapIndexed { index, lap ->
                            HealthConnectWorkoutLap(
                                number = index + 1,
                                startLabel = lap.startTime.atZone(zone).format(timeFormat),
                                endLabel = lap.endTime.atZone(zone).format(timeFormat),
                                durationSeconds = Duration.between(lap.startTime, lap.endTime).seconds,
                                lengthMeters = lap.length?.inMeters,
                            )
                        },
                    segments =
                        session.segments.sortedBy { it.startTime }.map { segment ->
                            HealthConnectWorkoutSegment(
                                type = exerciseSegmentLabel(segment.segmentType),
                                startLabel = segment.startTime.atZone(zone).format(timeFormat),
                                endLabel = segment.endTime.atZone(zone).format(timeFormat),
                                durationSeconds = Duration.between(segment.startTime, segment.endTime).seconds,
                                repetitions = segment.repetitions,
                                weightKilograms = segment.weight?.inKilograms,
                                setIndex = segment.setIndex,
                                rateOfPerceivedExertion = segment.rateOfPerceivedExertion,
                            )
                        },
                )
            }
        val shown = sessions.take(3)
        val details =
            shown.map { session ->
                val source = session.metadata.dataOrigin.packageName
                val type =
                    ExerciseSessionRecord.EXERCISE_TYPE_INT_TO_STRING_MAP[session.exerciseType]
                        ?.replace('_', ' ')
                        ?.lowercase()
                        ?.replaceFirstChar(Char::uppercase) ?: "Workout"
                val label = session.title?.takeIf(String::isNotBlank)?.let { "$type · $it" } ?: type
                val duration = Duration.between(session.startTime, session.endTime)
                val distance =
                    if (distancePermission in granted) {
                        sessionMetricValue(session, sessions, distanceMetrics)
                            ?.let { " · ${"%.1f".format(it / 1000)} km" }
                    } else {
                        null
                    }
                val energy =
                    if (caloriePermission in granted) {
                        sessionMetricValue(session, sessions, calorieMetrics)
                            ?.let { " · ${it.roundToInt()} kcal" }
                    } else {
                        null
                    }
                val weather =
                    WeatherContextStore
                        .summary(
                            this,
                            session.startTime.toEpochMilli(),
                            session.endTime.toEpochMilli(),
                        )?.let { " · $it" }
                        .orEmpty()
                "${session.endTime.atZone(
                    zone,
                ).format(timeFormat)} · $label · ${formatDurationSeconds(duration.seconds)}" +
                    "${distance.orEmpty()}${energy.orEmpty()} · ${sourceLabel(source)}$weather"
            }
        return HealthWidget(
            title,
            "${shown.size} of ${sessions.size} sessions",
            details.joinToString("\n"),
            true,
            source = "Health Connect sessions",
        )
    }

    private suspend fun readPlannedWorkoutSummaries(
        granted: Set<String>,
        zone: ZoneId,
        timeFormat: DateTimeFormatter,
    ): List<HealthConnectPlannedWorkoutSummary>? {
        if (plannedExerciseFeatureAvailable != true || plannedExerciseReadPermission !in granted) return emptyList()
        val client = healthClient ?: return null
        val today = LocalDate.now(zone)
        val firstDay = today.minusDays(if (historyAccessGranted) 89 else 29)
        val endDay = today.plusDays(31)
        val records =
            readOptionalHealthRecords(
                client,
                PlannedExerciseSessionRecord::class,
                TimeRangeFilter.between(firstDay.atStartOfDay(zone).toInstant(), endDay.atStartOfDay(zone).toInstant()),
                "planned exercise",
            ) ?: return null
        return records
            .distinctBy { it.metadata.id }
            .sortedBy { it.startTime }
            .map { record ->
                val type =
                    ExerciseSessionRecord.EXERCISE_TYPE_INT_TO_STRING_MAP[record.exerciseType]
                        ?.replace('_', ' ')
                        ?.lowercase()
                        ?.replaceFirstChar(Char::uppercase) ?: "Workout"
                HealthConnectPlannedWorkoutSummary(
                    id = record.metadata.id,
                    type = type,
                    title = record.title?.takeIf(String::isNotBlank),
                    startLabel =
                        if (record.hasExplicitTime) {
                            record.startTime.atZone(zone).format(timeFormat)
                        } else {
                            record.startTime.atZone(zone).format(DateTimeFormatter.ofPattern("MMM d"))
                        },
                    hasExplicitTime = record.hasExplicitTime,
                    durationMinutes = Duration.between(record.startTime, record.endTime).toMinutes(),
                    source = sourceLabel(record.metadata.dataOrigin.packageName),
                    blockCount = record.blocks.size,
                    stepCount = record.blocks.sumOf { it.steps.size },
                    completedExerciseSessionId = record.completedExerciseSessionId,
                )
            }
    }

    private fun exerciseSegmentLabel(segmentType: Int): String =
        when (segmentType) {
            ExerciseSegment.EXERCISE_SEGMENT_TYPE_RUNNING -> "Running"
            ExerciseSegment.EXERCISE_SEGMENT_TYPE_RUNNING_TREADMILL -> "Treadmill running"
            ExerciseSegment.EXERCISE_SEGMENT_TYPE_WALKING -> "Walking"
            ExerciseSegment.EXERCISE_SEGMENT_TYPE_BIKING -> "Biking"
            ExerciseSegment.EXERCISE_SEGMENT_TYPE_BIKING_STATIONARY -> "Stationary biking"
            ExerciseSegment.EXERCISE_SEGMENT_TYPE_SWIMMING_POOL -> "Pool swimming"
            ExerciseSegment.EXERCISE_SEGMENT_TYPE_SWIMMING_OPEN_WATER -> "Open-water swimming"
            ExerciseSegment.EXERCISE_SEGMENT_TYPE_WEIGHTLIFTING -> "Weightlifting"
            ExerciseSegment.EXERCISE_SEGMENT_TYPE_SQUAT -> "Squat"
            ExerciseSegment.EXERCISE_SEGMENT_TYPE_BENCH_PRESS -> "Bench press"
            ExerciseSegment.EXERCISE_SEGMENT_TYPE_DEADLIFT -> "Deadlift"
            ExerciseSegment.EXERCISE_SEGMENT_TYPE_PLANK -> "Plank"
            ExerciseSegment.EXERCISE_SEGMENT_TYPE_ARM_CURL -> "Arm curl"
            ExerciseSegment.EXERCISE_SEGMENT_TYPE_PULL_UP -> "Pull-up"
            ExerciseSegment.EXERCISE_SEGMENT_TYPE_LUNGE -> "Lunge"
            ExerciseSegment.EXERCISE_SEGMENT_TYPE_JUMP_ROPE -> "Jump rope"
            ExerciseSegment.EXERCISE_SEGMENT_TYPE_ELLIPTICAL -> "Elliptical"
            ExerciseSegment.EXERCISE_SEGMENT_TYPE_ROWING_MACHINE -> "Rowing machine"
            ExerciseSegment.EXERCISE_SEGMENT_TYPE_STRETCHING -> "Stretching"
            ExerciseSegment.EXERCISE_SEGMENT_TYPE_YOGA -> "Yoga"
            ExerciseSegment.EXERCISE_SEGMENT_TYPE_PILATES -> "Pilates"
            ExerciseSegment.EXERCISE_SEGMENT_TYPE_REST -> "Rest"
            ExerciseSegment.EXERCISE_SEGMENT_TYPE_PAUSE -> "Pause"
            ExerciseSegment.EXERCISE_SEGMENT_TYPE_OTHER_WORKOUT -> "Other workout"
            else -> "Segment type $segmentType"
        }

    private fun sessionMetricValue(
        session: ExerciseSessionRecord,
        sessions: List<ExerciseSessionRecord>,
        records: List<TimedWorkoutMetric>,
    ): Double? {
        val sessionWindows =
            sessions.map {
                WorkoutSessionWindow(it.startTime, it.endTime, it.metadata.dataOrigin.packageName)
            }
        val source = session.metadata.dataOrigin.packageName
        return sumUnambiguousSessionMetric(
            WorkoutSessionWindow(session.startTime, session.endTime, source),
            sessionWindows,
            records,
        )
    }

    private suspend fun weeklyActivityWidget(granted: Set<String>): HealthWidget {
        val title = "Activity · 7 days"
        val stepPermission = HealthPermission.getReadPermission(StepsRecord::class)
        val hasStepsAccess = stepPermission in granted
        val hasIntensityAccess = activityIntensityFeatureAvailable && activityIntensityReadPermission in granted
        if (!hasStepsAccess &&
            !hasIntensityAccess
        ) {
            return HealthWidget(title, null, "Activity data permissions are needed.", false)
        }
        val client = healthClient ?: return HealthWidget(title, null, null, false)
        val zone = ZoneId.systemDefault()
        val firstDay = LocalDate.now(zone).minusDays(7)
        val endDay = firstDay.plusDays(7)
        val stepMetric = StepsRecord.COUNT_TOTAL
        val intensityMetric = ActivityIntensityRecord.INTENSITY_MINUTES_TOTAL
        val metrics =
            buildSet {
                if (hasStepsAccess) add(stepMetric)
                if (hasIntensityAccess) add(intensityMetric)
            }
        val groups =
            client.aggregateGroupByPeriod(
                AggregateGroupByPeriodRequest(
                    metrics,
                    TimeRangeFilter.between(firstDay.atStartOfDay(), endDay.atStartOfDay()),
                    Period.ofDays(1),
                ),
            )
        val stepsByDay =
            groups
                .mapNotNull { group ->
                    group.result[stepMetric]?.let {
                        group.startTime.toLocalDate() to
                            it
                    }
                }.toMap()
        val intensityByDay =
            groups
                .mapNotNull { group ->
                    group.result[intensityMetric]?.let {
                        group.startTime.toLocalDate() to
                            it
                    }
                }.toMap()
        val days = weeklyActivityDays(firstDay, stepsByDay, intensityByDay)
        val target = stepTarget?.toFloat()
        val fallbackScale = days.mapNotNull { it.steps?.toFloat() }.maxOrNull()?.coerceAtLeast(1f) ?: 1f
        val items =
            days.map { day ->
                WellnessBarItem(
                    day.date.format(DateTimeFormatter.ofPattern("EEE M/d")),
                    "${day.steps?.toString() ?: "—"} steps · ${day.intensityMinutes?.toString() ?: "—"} intensity min",
                    ((day.steps?.toFloat() ?: 0f) / (target ?: fallbackScale)).coerceIn(0f, 1f),
                )
            }
        val stepsCoverage = days.count { it.steps != null }
        val intensityCoverage = days.count { it.intensityMinutes != null }
        val intensityStatus =
            when {
                !activityIntensityFeatureAvailable -> "unsupported"
                !hasIntensityAccess -> "permission needed"
                else -> "$intensityCoverage/7 days recorded"
            }
        return HealthWidget(
            title,
            "Steps + intensity",
            "Last 7 complete local days · steps $stepsCoverage/7 days · intensity $intensityStatus",
            hasStepsAccess || hasIntensityAccess,
            source = "Health Connect aggregate",
            goalText =
                target?.let {
                    "Bars show steps against your $stepTarget-step daily target; intensity minutes are separate."
                }
                    ?: "Bars compare steps across days; intensity minutes are separate.",
            barItems = items,
            hasData = stepsCoverage > 0 || intensityCoverage > 0,
        )
    }

    private suspend fun wheelchairPushWidgets(
        granted: Set<String>,
        zone: ZoneId,
    ): List<HealthWidget> {
        val title = "Wheelchair pushes · 7 days"
        if (wheelchairPushesReadPermission !in granted) {
            return listOf(
                HealthWidget(
                    title,
                    "Permission needed",
                    "This optional Health Connect record needs separate READ_WHEELCHAIR_PUSHES access. Grant it under More → Settings → Permissions.",
                    false,
                    source = "Health Connect · WheelchairPushesRecord",
                    hasData = false,
                ),
            )
        }
        val client =
            healthClient ?: return listOf(
                HealthWidget(
                    title,
                    "Health Connect unavailable",
                    "Wheelchair-push records require a connected Health Connect provider.",
                    false,
                    source = "Health Connect",
                    hasData = false,
                ),
            )
        val today = LocalDate.now(zone)
        val firstDay = today.minusDays(7)
        val records =
            readOptionalHealthRecords(
                client,
                WheelchairPushesRecord::class,
                TimeRangeFilter.between(firstDay.atStartOfDay(zone).toInstant(), today.atStartOfDay(zone).toInstant()),
                "wheelchair-push",
            ) ?: return listOf(
                HealthWidget(
                    title,
                    "Read unavailable",
                    "Health Connect did not return wheelchair-push records. Check the optional permission and source-app sync.",
                    true,
                    source = "Health Connect",
                    hasData = false,
                ),
            )
        val dates = (0L until 7L).map { firstDay.plusDays(it) }
        val trends =
            wheelchairPushSourceTrends(
                dates.map { it.toString() },
                records.map { record ->
                    WheelchairPushReading(
                        localDate =
                            record.startTime
                                .atZone(zone)
                                .toLocalDate()
                                .toString(),
                        count = record.count,
                        sourceId = record.metadata.dataOrigin.packageName,
                    )
                },
            )
        if (trends.isEmpty()) {
            return listOf(
                HealthWidget(
                    title,
                    "No records returned",
                    "No wheelchair-push records were returned for the last 7 complete local dates. This is not a zero count and does not establish whether a compatible source app is available.",
                    true,
                    source = "Health Connect",
                    hasData = false,
                ),
            )
        }

        val sourceLabels = trends.associate { it.sourceId to sourceLabel(it.sourceId) }
        val duplicateLabels = sourceLabels.values.groupingBy { it }.eachCount()
        return trends.map { trend ->
            val sourceName = sourceLabels.getValue(trend.sourceId)
            val displaySource =
                if ((duplicateLabels[sourceName] ?: 0) >
                    1
                ) {
                    "$sourceName (${trend.sourceId})"
                } else {
                    sourceName
                }
            val maxCount =
                trend.days
                    .mapNotNull { it.count }
                    .maxOrNull()
                    ?.toFloat()
                    ?.coerceAtLeast(1f) ?: 1f
            val bars =
                trend.days.map { day ->
                    WellnessBarItem(
                        label = LocalDate.parse(day.localDate).format(DateTimeFormatter.ofPattern("EEE M/d")),
                        detail = day.count?.let { "$it pushes" } ?: "No record",
                        fraction = (day.count?.toFloat() ?: 0f) / maxCount,
                    )
                }
            HealthWidget(
                title = "Wheelchair pushes · $displaySource",
                value = "${trend.recordedPushes} recorded pushes",
                supportingText =
                    "Last 7 complete local dates · records on ${trend.recordedDays}/7 dates · source $sourceName. " +
                        "Missing dates are unknown, not zero or proof of inactivity. " +
                        "Counts are assigned to the local date of each record's start; " +
                        "intervals crossing midnight cannot be split.",
                hasPermission = true,
                source = sourceName,
                goalText =
                    "Bars scale to this source's highest returned daily count. " +
                        "Sources remain separate; no steps-equivalent, calorie estimate, " +
                        "sedentary time, or activity target is inferred.",
                barItems = bars,
                hasData = trend.recordedDays > 0,
            )
        }
    }

    private suspend fun activityIntensityWidget(granted: Set<String>): HealthWidget {
        val title = "Activity intensity"
        if (!activityIntensityFeatureAvailable) {
            return HealthWidget(
                title,
                "Unsupported",
                "This Health Connect version does not support intensity records.",
                false,
            )
        }
        if (activityIntensityReadPermission !in granted) {
            return HealthWidget(title, null, "Optional Health Connect access is required.", false)
        }
        val client = healthClient ?: return HealthWidget(title, null, null, false)
        val weightedMetric = ActivityIntensityRecord.INTENSITY_MINUTES_TOTAL
        val today = LocalDate.now()
        val zone = ZoneId.systemDefault()
        val now = Instant.now()
        val current =
            client.aggregate(
                androidx.health.connect.client.request.AggregateRequest(
                    setOf(weightedMetric),
                    TimeRangeFilter.between(today.atStartOfDay(zone).toInstant(), now),
                ),
            )[weightedMetric]
        val firstHistoryDay = today.minusDays((historyDays - 1).toLong())
        val historyGroups =
            client.aggregateGroupByPeriod(
                AggregateGroupByPeriodRequest(
                    setOf(weightedMetric),
                    TimeRangeFilter.between(firstHistoryDay.atStartOfDay(), today.plusDays(1).atStartOfDay()),
                    Period.ofDays(1),
                ),
            )
        val weightedByDay =
            historyGroups
                .mapNotNull { group ->
                    group.result[weightedMetric]?.let { group.startTime.toLocalDate() to it }
                }.toMap()
        val history =
            activityIntensityHistory(firstHistoryDay, historyDays, weightedByDay).mapIndexed { index, bar ->
                bar.copy(label = firstHistoryDay.plusDays(index.toLong()).format(DateTimeFormatter.ofPattern("M/d")))
            }
        val recordedWeek = history.takeLast(7).filter { it.hasValue }
        val weeklySummary =
            recordedWeek.takeIf { it.isNotEmpty() }?.let { bars ->
                "Recorded 7-day total: ${bars.sumOf {
                    it.max.toLong()
                }} intensity min across ${bars.size} days with data"
            } ?: "No intensity records in the last 7 days"

        val moderateMetric = ActivityIntensityRecord.MODERATE_DURATION_TOTAL
        val vigorousMetric = ActivityIntensityRecord.VIGOROUS_DURATION_TOTAL
        val completeFirstDay = today.minusDays(14)
        val intensityGroups =
            client.aggregateGroupByPeriod(
                AggregateGroupByPeriodRequest(
                    setOf(moderateMetric, vigorousMetric),
                    TimeRangeFilter.between(
                        completeFirstDay.atStartOfDay(),
                        today.atStartOfDay(),
                    ),
                    Period.ofDays(1),
                ),
            )
        val minutesByDate =
            intensityGroups.associate { group ->
                group.startTime.toLocalDate() to (
                    (
                        group.result[moderateMetric]
                            ?.toMillis()
                            ?.toDouble()
                            ?.div(60_000.0)
                    ) to
                        (
                            group.result[vigorousMetric]
                                ?.toMillis()
                                ?.toDouble()
                                ?.div(60_000.0)
                        )
                )
            }
        val intensityDays =
            (0L until 14L).map { offset ->
                val date = completeFirstDay.plusDays(offset)
                val minutes = minutesByDate[date]
                ActivityIntensityDay(date, minutes?.first, minutes?.second)
            }

        fun totalText(
            minutes: Double?,
            days: Int,
        ) = minutes?.let { "${"%.0f".format(it)} min across $days/7 recorded days" } ?: "unavailable (0/7 days)"
        val previousWeek = summarizeActivityIntensityWeek(intensityDays, completeFirstDay)
        val recentWeekStart = completeFirstDay.plusDays(7)
        val recentWeek = summarizeActivityIntensityWeek(intensityDays, recentWeekStart)
        val whoProgress = whoAdultAerobicProgress(intensityDays, recentWeekStart)
        val whoProgressText =
            when (whoProgress.pairedDays) {
                7 -> {
                    val outcome = if (whoProgress.minimumMet == true) "met" else "did not meet"
                    "WHO adult aerobic reference: ${"%.0f".format(whoProgress.equivalentMinutes)} " +
                        "moderate-equivalent minutes (moderate + 2×vigorous), $outcome the 150-minute minimum; " +
                        "300 minutes is the upper range for additional benefits."
                }
                else ->
                    "WHO adult aerobic reference: ${"%.0f".format(whoProgress.equivalentMinutes)} recorded " +
                        "moderate-equivalent minutes from paired intensity values " +
                        "on ${whoProgress.pairedDays}/7 days; weekly status " +
                        "unavailable because missing days are unknown."
            }
        val exercisePermission = HealthPermission.getReadPermission(ExerciseSessionRecord::class)
        val strengthTrainingText =
            if (exercisePermission !in granted) {
                "Strength-training days unavailable; Exercise sessions permission not granted."
            } else {
                val strengthSessions =
                    readAllRecords(
                        client,
                        ExerciseSessionRecord::class,
                        TimeRangeFilter.between(
                            recentWeekStart.atStartOfDay(zone).toInstant(),
                            today.atStartOfDay(zone).toInstant(),
                        ),
                    ).filter { it.exerciseType == ExerciseSessionRecord.EXERCISE_TYPE_STRENGTH_TRAINING }
                val strengthDays = strengthSessions.map { it.startTime.atZone(zone).toLocalDate() }.distinct().size
                if (strengthDays == 0) {
                    "No sessions explicitly labeled strength training were returned; this does not prove no strengthening activity occurred."
                } else {
                    "Health Connect sessions explicitly labeled strength training on $strengthDays/7 days; WHO adult guidance recommends 2+ days. Session records do not verify muscle-group coverage."
                }
            }
        val weekComparison =
            "Complete weeks · moderate ${totalText(
                recentWeek.moderateMinutes,
                recentWeek.moderateDays,
            )} vs ${totalText(previousWeek.moderateMinutes, previousWeek.moderateDays)} prior; " +
                "vigorous ${totalText(
                    recentWeek.vigorousMinutes,
                    recentWeek.vigorousDays,
                )} vs ${totalText(previousWeek.vigorousMinutes, previousWeek.vigorousDays)} prior"
        val weekdayCoverage =
            activityIntensityWeekdayCoverage(intensityDays).joinToString(" · ") { coverage ->
                "${coverage.dayOfWeek.name.take(
                    3,
                )} M ${coverage.moderateDays}/${coverage.expectedDays} · V ${coverage.vigorousDays}/${coverage.expectedDays}"
            }
        return HealthWidget(
            title = title,
            value = current?.let { "$it intensity min" },
            supportingText =
                listOfNotNull(
                    current?.let { "Today · Health Connect aggregate" } ?: "No intensity record returned today",
                    weeklySummary,
                    weekComparison,
                    whoProgressText,
                    strengthTrainingText,
                    "Weekday coverage (14 complete days): $weekdayCoverage",
                    "Moderate/vigorous totals are recorded only; missing data is not inactivity.",
                ).joinToString(" · "),
            hasPermission = true,
            history = history,
            historyLabel = "Intensity minutes per day",
            source = "Health Connect aggregate",
            goalText =
                "WHO does not define Google Fit Heart Points. This adult guideline comparison uses recorded moderate " +
                    "minutes + 2×vigorous minutes; 150–300 equivalent minutes/week is a reference, not a personal " +
                    "medical target.",
            hasData =
                current != null ||
                    history.any { it.hasValue } ||
                    intensityDays.any {
                        it.moderateMinutes != null || it.vigorousMinutes != null
                    },
            historySourceAttributionRelevant = true,
        )
    }

    private suspend fun stepsWidget(granted: Set<String>): HealthWidget {
        val permission = HealthPermission.getReadPermission(StepsRecord::class)
        if (permission !in granted) {
            return HealthWidget(
                "Steps today",
                null,
                null,
                false,
                goalText = stepTarget?.let { "Daily target: $it steps" },
            )
        }
        val client = healthClient ?: return HealthWidget("Steps today", null, null, false)
        val now = Instant.now()
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val start = today.atStartOfDay(zone).toInstant()
        val count =
            client.aggregate(
                androidx.health.connect.client.request.AggregateRequest(
                    setOf(StepsRecord.COUNT_TOTAL),
                    TimeRangeFilter.between(start, now),
                ),
            )[StepsRecord.COUNT_TOTAL]
        if (LocalDate.now(zone) == today) {
            StepTargetNotificationWorker.notifyIfTargetReached(this, count, stepTarget, today)
        }
        return HealthWidget(
            "Steps today",
            count?.let { "$it steps" },
            count?.let { now.atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("M/d HH:mm")) }
                ?: noRecordHint(),
            true,
            daily(StepsRecord.COUNT_TOTAL) { it?.toFloat() ?: 0f },
            "Steps per day",
            source = "Health Connect aggregate",
            goalText =
                stepTarget?.let { target ->
                    count?.let { "$it / $target steps · ${(it.toDouble() / target * 100).roundToInt()}%" }
                        ?: "Daily target: $target steps"
                },
            historyTarget = stepTarget?.toFloat(),
            meter = stepTargetMeter(count, stepTarget),
            historySourceAttributionRelevant = true,
        )
    }

    private suspend fun weeklyStepsWidget(granted: Set<String>): HealthWidget {
        val hasPermission = HealthPermission.getReadPermission(StepsRecord::class) in granted
        if (!hasPermission) {
            return HealthWidget(
                "7-day steps average",
                null,
                null,
                false,
                goalText = stepTarget?.let { "Daily target: $it steps" },
            )
        }
        val dailySteps =
            daily(
                StepsRecord.COUNT_TOTAL,
                days = 14,
                lastDay = LocalDate.now().minusDays(1),
            ) { it?.toFloat() ?: 0f }
        if (dailySteps.none { it.hasValue }) {
            return HealthWidget(
                "7-day steps average",
                null,
                noRecordHint("the displayed 14-day range"),
                true,
                goalText = stepTarget?.let { "Daily target: $it steps" },
            )
        }
        val values = dailySteps.map { it.max.toDouble() }
        val previousWeek = values.take(7).average()
        val latestWeek = values.takeLast(7).average()
        return HealthWidget(
            "7-day steps average",
            "${"%.0f".format(latestWeek)} steps/day",
            "Prior 7 days: ${"%.0f".format(previousWeek)}/day",
            true,
            source = "Health Connect aggregate",
            goalText =
                stepTarget?.let { target ->
                    "7-day average: ${(latestWeek / target * 100).roundToInt()}% of $target steps/day"
                },
        )
    }

    private suspend fun <T : Record> personalBaselineWidget(
        title: String,
        type: KClass<T>,
        granted: Set<String>,
        zone: ZoneId,
        measurement: (T) -> Pair<Instant, Double>,
    ): HealthWidget {
        val permission = HealthPermission.getReadPermission(type)
        if (permission !in granted) return HealthWidget(title, null, null, false)
        val client = healthClient ?: return HealthWidget(title, null, null, true)
        val today = LocalDate.now(zone)
        val firstDay = today.minusDays(30)
        val records =
            readAllRecords(
                client,
                type,
                TimeRangeFilter.between(
                    firstDay.atStartOfDay(zone).toInstant(),
                    today.plusDays(1).atStartOfDay(zone).toInstant(),
                ),
            )
        val observations =
            records.mapNotNull { record ->
                val (time, value) = measurement(record)
                value.takeIf { it.isFinite() && it > 0.0 }?.let {
                    HealthInsightObservation(
                        measuredAt = time,
                        value = it,
                        source =
                            HealthMeasurementSource(
                                packageName = record.metadata.dataOrigin.packageName,
                                deviceType = record.metadata.device?.type,
                                deviceManufacturer = record.metadata.device?.manufacturer,
                                deviceModel = record.metadata.device?.model,
                                recordingMethod = record.metadata.recordingMethod,
                            ),
                        recordModifiedAt = record.metadata.lastModifiedTime,
                    )
                }
            }
        val result = compareHealthInsightBaseline(observations, today, 30, 7, zone)
        val comparison =
            result
                .takeIf { it.availability == HealthInsightAvailability.Available }
                ?.let { PersonalBaselineComparison(it.current!!, it.baselineMedian!!, it.baselineDays) }
        val currentReadings = result.currentSampleCount
        val unit = if (title.startsWith("HRV")) "ms" else "bpm"
        return HealthWidget(
            title,
            result.current?.let { "${"%.1f".format(it)} $unit" },
            when {
                result.availability == HealthInsightAvailability.MixedSources ->
                    "More than one source or device contributed today; their readings were not averaged. Choose a single source before comparing · previous 30 complete local days."
                comparison != null ->
                    "Today’s single-source daily mean vs previous 30 complete local days: median ${"%.1f".format(
                        comparison.median,
                    )} $unit · ${comparison.baselineDays}/30 measured days · same source and matching device/method metadata"
                result.current != null ->
                    "Today’s single-source daily mean ${"%.1f".format(
                        result.current,
                    )} $unit · need 7 baseline days; found ${result.baselineDays}/30 · source/device/method must match"
                currentReadings > 0 ->
                    "Today’s measurement has no comparable source metadata; it cannot be added to a personal baseline."
                else -> "No valid measurement today · previous 30 complete local days · source/device/method must match"
            },
            true,
            source = "Health Connect",
            hasData = result.current != null || currentReadings > 0,
            atAGlanceText =
                result.current?.let {
                    "Today ${"%.1f".format(it)} $unit · ${result.baselineDays}/30 matching-source baseline days"
                } ?: "No single-source reading today · ${result.baselineDays}/30 baseline days",
        )
    }

    private suspend fun workoutSleepAssociationWidget(
        granted: Set<String>,
        zone: ZoneId,
    ): HealthWidget {
        val title = "Workout days + next-night sleep · exploratory"
        val sleepPermission = HealthPermission.getReadPermission(SleepSessionRecord::class)
        val exercisePermission = HealthPermission.getReadPermission(ExerciseSessionRecord::class)
        if (sleepPermission !in granted || exercisePermission !in granted) {
            return HealthWidget(title, null, "Requires Health Connect sleep and exercise access.", false)
        }
        val client =
            healthClient ?: return HealthWidget(
                title,
                null,
                "Health Connect is unavailable.",
                true,
                hasData = false,
                comparisonCoverage = "Health Connect unavailable",
            )
        val today = LocalDate.now(zone)
        val days = if (historyAccessGranted) 30 else 29
        val firstDate = today.minusDays(days.toLong())
        val queryStart = firstDate.minusDays(1).atStartOfDay(zone).toInstant()
        val sessionRange =
            TimeRangeFilter.between(
                firstDate.atStartOfDay(zone).toInstant(),
                today.atStartOfDay(zone).toInstant(),
            )
        val sleepSessions =
            readAllRecords(
                client,
                SleepSessionRecord::class,
                TimeRangeFilter.between(queryStart, today.atTime(6, 0).atZone(zone).toInstant()),
            ).distinctBy { it.startTime to it.endTime }
                .filter { isOvernightSleepStart(it.startTime.atZone(zone).toLocalTime()) }
        val nights =
            sleepSessions
                .groupBy { session ->
                    val start = session.startTime.atZone(zone)
                    journalBucketDate(start.toLocalDate(), start.toLocalTime())
                }.filterKeys { it >= firstDate && it < today }
        val workouts = readAllRecords(client, ExerciseSessionRecord::class, sessionRange)
        val observations =
            nights.mapNotNull { (date, nightSessions) ->
                val sleepMinutes = sleepDuration(nightSessions).toMinutes()
                if (sleepMinutes <= 0) return@mapNotNull null
                val nightStart = nightSessions.minOf { it.startTime }
                val hasRecordedWorkout =
                    workouts.any { workout ->
                        workout.startTime.atZone(zone).toLocalDate() == date && workout.endTime <= nightStart
                    }
                WorkoutSleepObservation(date, sleepMinutes, hasRecordedWorkout)
            }
        val comparison = compareWorkoutDaysAndSleep(observations, nights.size)
        val range =
            if (observations.isEmpty()) {
                "$firstDate–${today.minusDays(
                    1,
                )}"
            } else {
                "${observations.minOf { it.date }}–${observations.maxOf { it.date }}"
            }
        val details =
            if (comparison == null) {
                "No comparison shown: need at least 14 paired sleep nights, 50% coverage, and 5 nights in each " +
                    "group. ${observations.size}/${nights.size} recorded nights paired."
            } else {
                "Workout recorded before sleep: ${formatDurationHours(comparison.workoutDays.meanSleepHours)} " +
                    "next-night sleep (n=${comparison.workoutDays.nights}); no Health Connect workout session " +
                    "returned: ${formatDurationHours(comparison.noSessionDays.meanSleepHours)} " +
                    "(n=${comparison.noSessionDays.nights}). " +
                    "${comparison.pairedNights}/${comparison.recordedSleepNights} paired nights."
            }
        return HealthWidget(
            title,
            if (comparison == null) "Insufficient paired data" else "Exploratory comparison",
            "$range · last $days completed local nights. $details A missing session does not confirm a rest day; Health Connect session coverage may be incomplete. Sleep sources may combine. Descriptive only; no cause or recovery score inferred.",
            true,
            source = "Health Connect exercise sessions and sleep",
            hasData = comparison != null,
            comparisonSummary =
                comparison?.let {
                    "Workout before sleep: ${formatDurationHours(
                        it.workoutDays.meanSleepHours,
                    )} (n=${it.workoutDays.nights}) vs no session returned: ${formatDurationHours(
                        it.noSessionDays.meanSleepHours,
                    )} (n=${it.noSessionDays.nights})"
                },
            comparisonCoverage =
                pairedCoverageLabel(
                    comparison?.pairedNights ?: observations.size,
                    windowCount = days,
                    minimumPairedCount = 14,
                    period = "nights",
                    eligible = comparison != null,
                ),
        )
    }

    private suspend fun sleepVitalAssociationWidget(
        granted: Set<String>,
        zone: ZoneId,
    ): HealthWidget {
        val title = "Sleep + next-morning vitals · exploratory"
        val sleepPermission = HealthPermission.getReadPermission(SleepSessionRecord::class)
        if (sleepPermission !in
            granted
        ) {
            return HealthWidget(title, null, "Requires Health Connect sleep access.", false)
        }
        val hrvPermission = HealthPermission.getReadPermission(HeartRateVariabilityRmssdRecord::class)
        val restingPermission = HealthPermission.getReadPermission(RestingHeartRateRecord::class)
        if (hrvPermission !in granted && restingPermission !in granted) {
            return HealthWidget(
                title,
                null,
                "Allow HRV or resting-heart-rate access in Vitals to compare with sleep.",
                true,
                hasData = false,
                comparisonCoverage = "HRV or resting-heart-rate permission needed",
            )
        }
        val client =
            healthClient ?: return HealthWidget(
                title,
                null,
                "Health Connect is unavailable.",
                true,
                hasData = false,
                comparisonCoverage = "Health Connect unavailable",
            )
        val today = LocalDate.now(zone)
        val firstDate = today.minusDays(30)
        val queryStart = firstDate.minusDays(1).atStartOfDay(zone).toInstant()
        val queryEnd = today.atTime(12, 0).atZone(zone).toInstant()
        val range = TimeRangeFilter.between(queryStart, queryEnd)
        val sessions =
            readAllRecords(client, SleepSessionRecord::class, range)
                .distinctBy { it.startTime to it.endTime }
        val nights =
            sessions
                .filter { session ->
                    isOvernightSleepStart(session.startTime.atZone(zone).toLocalTime())
                }.groupBy { session ->
                    val start = session.startTime.atZone(zone)
                    journalBucketDate(start.toLocalDate(), start.toLocalTime())
                }.filterKeys { it >= firstDate && it < today }
        val sleepByNight =
            nights
                .mapValues { (_, records) -> sleepDuration(records).toMinutes() }
                .filterValues { it > 0 }
        val hrvRecords =
            if (hrvPermission in
                granted
            ) {
                readAllRecords(client, HeartRateVariabilityRmssdRecord::class, range)
            } else {
                emptyList()
            }
        val restingRecords =
            if (restingPermission in
                granted
            ) {
                readAllRecords(client, RestingHeartRateRecord::class, range)
            } else {
                emptyList()
            }

        fun observations(values: List<Pair<Instant, Pair<Double, String?>>>) =
            sleepByNight.mapNotNull { (nightDate, minutes) ->
                val morningStart =
                    nightDate
                        .plusDays(1)
                        .atTime(6, 0)
                        .atZone(zone)
                        .toInstant()
                val morningEnd =
                    nightDate
                        .plusDays(1)
                        .atTime(12, 0)
                        .atZone(zone)
                        .toInstant()
                val sleepEnd = nights[nightDate]?.maxOfOrNull { it.endTime } ?: return@mapNotNull null
                val reading =
                    values
                        .asSequence()
                        .filter { (time, _) -> time >= morningStart && time < morningEnd && time > sleepEnd }
                        .minByOrNull { it.first } ?: return@mapNotNull null
                SleepVitalObservation(nightDate, minutes, reading.second.first, reading.second.second)
            }
        val hrvObservations =
            observations(
                hrvRecords.map {
                    it.time to
                        (it.heartRateVariabilityMillis to sourceLabelOrNull(it.metadata.dataOrigin.packageName))
                },
            )
        val restingObservations =
            observations(
                restingRecords.map {
                    it.time to
                        (it.beatsPerMinute.toDouble() to sourceLabelOrNull(it.metadata.dataOrigin.packageName))
                },
            )
        val hrv = compareSleepAndMorningVital(hrvObservations, sleepByNight.size)
        val resting = compareSleepAndMorningVital(restingObservations, sleepByNight.size)

        fun line(
            label: String,
            unit: String,
            comparison: SleepVitalComparison?,
            hasPermission: Boolean,
        ): String {
            if (!hasPermission) return "$label: permission not granted"
            if (comparison ==
                null
            ) {
                return "$label: insufficient paired data (recorded sleep nights: ${sleepByNight.size}; " +
                    "need 14 paired nights, 50% coverage, and 5 per group)."
            }

            fun group(
                name: String,
                value: SleepVitalGroup,
            ) = "$name median sleep: ${"%.1f".format(
                value.meanVitalValue,
            )} $unit after ${formatDurationHours(
                value.meanSleepHours,
            )} sleep (n=${value.nights}${value.sources?.let { ", $it" } ?: ", source unavailable"})"
            return "$label · ${group(
                "Below",
                comparison.shorterSleep,
            )}; ${group(
                "At/above",
                comparison.longerSleep,
            )} (${comparison.pairedNights}/${comparison.recordedSleepNights} paired nights)."
        }
        val details =
            listOf(
                line("HRV", "ms", hrv, hrvPermission in granted),
                line("Resting heart rate", "bpm", resting, restingPermission in granted),
            )
        val compared = hrv != null || resting != null
        val hrvPairedCount =
            hrv?.pairedNights ?: hrvObservations.count {
                it.sleepMinutes > 0 && it.vitalValue.isFinite() && it.vitalValue > 0
            }
        val restingPairedCount =
            resting?.pairedNights ?: restingObservations.count {
                it.sleepMinutes > 0 && it.vitalValue.isFinite() && it.vitalValue > 0
            }
        val vitalCoverage =
            buildList {
                if (hrvPermission in granted) {
                    add("HRV · " + pairedCoverageLabel(hrvPairedCount, 30, 14, "nights", hrv != null))
                }
                if (restingPermission in granted) {
                    add(
                        "Resting heart rate · " +
                            pairedCoverageLabel(restingPairedCount, 30, 14, "nights", resting != null),
                    )
                }
            }.joinToString(" · ")
        return HealthWidget(
            title,
            if (compared) "Exploratory comparison" else "Insufficient paired data",
            "Next-morning reading means the first value from 06:00–12:00 local time after sleep ends. " +
                "Below-/at-or-above-median sleep groups, last 30 completed nights. " +
                "${details.joinToString(" ")} Descriptive only; no cause inferred.",
            true,
            source = "Health Connect sleep, HRV, and resting heart rate",
            hasData = compared,
            comparisonSummary =
                listOfNotNull(
                    hrv?.let {
                        "HRV: shorter sleep ${"%.1f".format(
                            it.shorterSleep.meanVitalValue,
                        )} ms (n=${it.shorterSleep.nights}) vs longer ${"%.1f".format(
                            it.longerSleep.meanVitalValue,
                        )} ms (n=${it.longerSleep.nights})"
                    },
                    resting?.let {
                        "Resting heart rate: shorter sleep ${"%.1f".format(
                            it.shorterSleep.meanVitalValue,
                        )} bpm (n=${it.shorterSleep.nights}) vs longer ${"%.1f".format(
                            it.longerSleep.meanVitalValue,
                        )} bpm (n=${it.longerSleep.nights})"
                    },
                ).joinToString(" · ").ifEmpty { null },
            comparisonCoverage = vitalCoverage,
        )
    }

    private suspend fun activitySleepContextWidget(
        granted: Set<String>,
        zone: ZoneId,
    ): HealthWidget {
        val title = "Exercise + next sleep"
        val sleepPermission = HealthPermission.getReadPermission(SleepSessionRecord::class)
        val exercisePermission = HealthPermission.getReadPermission(ExerciseSessionRecord::class)
        if (sleepPermission !in granted || exercisePermission !in granted) {
            return HealthWidget(title, null, "Requires Sleep and Exercise session access.", false)
        }
        val client =
            healthClient ?: return HealthWidget(
                title,
                null,
                "Health Connect is unavailable.",
                true,
                hasData = false,
                comparisonCoverage = "Health Connect unavailable",
            )
        val today = LocalDate.now(zone)
        val firstNight = today.minusDays(7)
        val workoutStart = firstNight.minusDays(1).atStartOfDay(zone).toInstant()
        val periodEnd = today.atStartOfDay(zone).toInstant()
        val sleepSessions =
            readAllRecords(
                client,
                SleepSessionRecord::class,
                TimeRangeFilter.between(
                    firstNight.atTime(20, 0).atZone(zone).toInstant(),
                    today.atTime(6, 0).atZone(zone).toInstant(),
                ),
            ).map { it.startTime to it.endTime }
        val workouts =
            readAllRecords(
                client,
                ExerciseSessionRecord::class,
                TimeRangeFilter.between(workoutStart, periodEnd),
            ).map { it.startTime to it.endTime }
        val days = activitySleepContext(firstNight, 7, sleepSessions, workouts, zone)
        val rows =
            days.map { day ->
                val sleep = day.sleepMinutes?.let(::formatDurationMinutes) ?: "no sleep record"
                val workout = day.priorWorkoutMinutes?.let(::formatDurationMinutes) ?: "no exercise record"
                WellnessBarItem(
                    day.sleepDate.format(DateTimeFormatter.ofPattern("M/d")),
                    "$sleep sleep · $workout exercise previous day",
                    0f,
                )
            }
        return HealthWidget(
            title,
            "Recorded sessions",
            "Sleep is assigned to the local night when the session starts (night ends at 06:00); exercise is from the prior date. Descriptive context only, not cause and effect.",
            true,
            source = "Health Connect records (sources may combine)",
            barItems = rows,
            hasData = days.any { it.sleepMinutes != null || it.priorWorkoutMinutes != null },
            comparisonSummary = "${days.count {
                it.priorWorkoutMinutes != null
            }} nights with prior-day exercise · ${days.count { it.sleepMinutes != null }} with recorded sleep",
            comparisonCoverage = "${days.count {
                it.sleepMinutes != null && it.priorWorkoutMinutes != null
            }}/7 paired nights",
        )
    }

    private suspend fun sleepTimingWidget(
        granted: Set<String>,
        zone: ZoneId,
    ): HealthWidget {
        val title = "Sleep timing consistency"
        val permission = HealthPermission.getReadPermission(SleepSessionRecord::class)
        if (permission !in granted) return HealthWidget(title, null, null, false)
        val client = healthClient ?: return HealthWidget(title, null, null, true)
        val today = LocalDate.now(zone)
        val firstDay = today.minusDays(30)
        val sessions =
            readAllRecords(
                client,
                SleepSessionRecord::class,
                TimeRangeFilter.between(
                    firstDay.atTime(20, 0).atZone(zone).toInstant(),
                    today.atTime(6, 0).atZone(zone).toInstant(),
                ),
            ).distinctBy { it.startTime to it.endTime }
        val timingSessions =
            sessions.map {
                SleepTimingSession(
                    it.startTime.atZone(zone).toLocalDateTime(),
                    it.endTime.atZone(zone).toLocalDateTime(),
                    Duration.between(it.startTime, it.endTime).toMinutes(),
                )
            }
        val week = sleepTimingVariability(timingSessions, today.minusDays(7), 7)
        val month = sleepTimingVariability(timingSessions, firstDay, 30)
        val timeFormat = DateTimeFormatter.ofPattern("h:mm a")

        fun timingRow(
            label: String,
            days: Int,
            result: SleepTimingVariability,
        ) = WellnessBarItem(
            label,
            if (result.typicalBedtime != null && result.typicalWakeTime != null) {
                "Typical recorded start ${result.typicalBedtime.format(
                    timeFormat,
                )} ${formatVariation(result.bedtimeMadMinutes!!)} · end " +
                    "${result.typicalWakeTime.format(
                        timeFormat,
                    )} ${formatVariation(result.wakeMadMinutes!!)} · ${result.recordedNights}/$days nights"
            } else {
                "Need 3 qualifying nights · ${result.recordedNights}/$days recorded"
            },
            0f,
        )
        val rows =
            mutableListOf(
                timingRow("Last 7 complete local nights", 7, week),
                timingRow("Last 30 complete local nights", 30, month),
            )
        val preSleepDescription =
            when {
                !preSleepAppUseEnabled ->
                    "Pre-sleep app use is off; optionally enable it in Settings → Targets and alerts and grant Usage access in Permissions."
                !WellnessData.hasUsageAccess(this) ->
                    "Pre-sleep app use is enabled, but Usage access is unavailable; no app-use values are shown."
                else -> {
                    val recentFirstNight = today.minusDays(7)
                    val sessionsByNight =
                        sessions
                            .filter { session ->
                                val start = session.startTime.atZone(zone)
                                val night = journalBucketDate(start.toLocalDate(), start.toLocalTime())
                                Duration.between(session.startTime, session.endTime).toMinutes() >= 120 &&
                                    !night.isBefore(recentFirstNight) &&
                                    night.isBefore(today)
                            }.groupBy { session ->
                                val start = session.startTime.atZone(zone)
                                journalBucketDate(start.toLocalDate(), start.toLocalTime())
                            }
                    val mainSessions =
                        sessionsByNight
                            .mapNotNull { (date, nightSessions) ->
                                nightSessions.minByOrNull { it.startTime }?.let { date to it }
                            }.sortedByDescending { it.first }
                            .take(7)
                    if (mainSessions.isEmpty()) {
                        rows +=
                            WellnessBarItem(
                                "Pre-sleep foreground app use",
                                "No qualifying recorded sleep sessions in the last 7 complete local nights.",
                                0f,
                            )
                        "Pre-sleep app use is enabled. Sessions shorter than 2 hours are omitted as main-sleep candidates; this is a duration heuristic, not nap detection."
                    } else {
                        val windows =
                            mainSessions.map { (_, session) ->
                                val end = session.startTime.toEpochMilli()
                                end - Duration.ofHours(2).toMillis() to end
                            }
                        val usage =
                            withContext(Dispatchers.IO) {
                                WellnessData.foregroundAppUsageWindows(this@MainActivity, windows)
                            }
                        mainSessions.forEachIndexed { index, (date, session) ->
                            val result = usage[index]
                            rows +=
                                WellnessBarItem(
                                    date.format(DateTimeFormatter.ofPattern("MMM d")),
                                    if (result == null) {
                                        "No foreground transition events in the 2h before recorded session start · unavailable, not zero"
                                    } else {
                                        "${formatUsageDuration(
                                            result.foregroundMillis,
                                        )} foreground in prior 2h · ${result.eventCount} transitions · " +
                                            "session start ${session.startTime.atZone(zone).format(timeFormat)}"
                                    },
                                    0f,
                                )
                        }
                        "Optional 2-hour window before each recorded session start; only windows with foreground transition events are shown. Android event retention and gaps do not prove complete coverage."
                    }
                }
            }
        val bedtime = week.bedtimeMadMinutes
        val wake = week.wakeMadMinutes
        return HealthWidget(
            title,
            if (bedtime != null && wake != null) {
                "Bed ${week.typicalBedtime!!.format(timeFormat)} · wake ${week.typicalWakeTime!!.format(timeFormat)}"
            } else {
                "Need 3 nights for a 7-night summary"
            },
            "Recorded session boundaries, not measured time in bed. Sessions shorter than 2 hours are omitted as " +
                "main-sleep candidates; local wall-clock times are compared across midnight and DST. Missing nights " +
                "are excluded. $preSleepDescription",
            true,
            source =
                "Health Connect sleep${if (preSleepAppUseEnabled) " + optional Android Usage Events" else ""}; " +
                    "sleep sources may combine",
            barItems = rows,
            hasData = week.recordedNights > 0 || month.recordedNights > 0,
        )
    }

    private fun formatVariation(minutes: Double): String {
        val roundedMinutes = minutes.roundToInt()
        return if (roundedMinutes < 60) "±${roundedMinutes}m" else "±${roundedMinutes / 60}h ${roundedMinutes % 60}m"
    }

    private suspend fun sleepBaselineWidget(
        granted: Set<String>,
        zone: ZoneId,
    ): HealthWidget {
        val title = "Sleep baseline"
        val permission = HealthPermission.getReadPermission(SleepSessionRecord::class)
        if (permission !in granted) return HealthWidget(title, null, null, false)
        val client = healthClient ?: return HealthWidget(title, null, null, true)
        val today = LocalDate.now(zone)
        val firstDay = today.minusDays(30)
        val sessions =
            readAllRecords(
                client,
                SleepSessionRecord::class,
                TimeRangeFilter.between(
                    firstDay.atTime(20, 0).atZone(zone).toInstant(),
                    today.atTime(6, 0).atZone(zone).toInstant(),
                ),
            ).distinctBy { it.startTime to it.endTime }
                .filter { Duration.between(it.startTime, it.endTime).toMinutes() >= 120 }
        val hoursByDay =
            sessions
                .groupBy {
                    val start = it.startTime.atZone(zone)
                    journalBucketDate(start.toLocalDate(), start.toLocalTime())
                }.mapValues { (_, nights) ->
                    sleepDuration(nights).seconds / 3600.0
                }

        fun window(startOffset: Long) =
            (startOffset until startOffset + 7).map { offset ->
                hoursByDay[today.minusDays(offset)]
            }
        val result = compareSleepWindows(true, window(1), window(8))
        val recent = result.recent
        val previous = result.previous
        val monthValues = (1L..30L).mapNotNull { offset -> hoursByDay[today.minusDays(offset)] }
        val monthMean = monthValues.takeIf { it.size >= 5 }?.average()
        val goalHours =
            getSharedPreferences("healthdroido_settings", MODE_PRIVATE)
                .getInt(SLEEP_OPPORTUNITY_GOAL_HOURS, 0)
                .takeIf { it in 1..24 }
        val recentGoalMean = recent?.takeIf { it.recordedNights >= 5 }?.averageHours

        fun goalComparison(
            label: String,
            mean: Double?,
            days: Int,
            recorded: Int,
        ) = WellnessBarItem(
            label,
            when {
                goalHours == null -> "Set a personal sleep goal in Settings → Targets and alerts."
                mean == null -> "Need at least 5 recorded nights · $recorded/$days"
                else -> {
                    val difference = mean - goalHours
                    val relation = if (difference < 0) "below" else "at or above"
                    val distance = kotlin.math.abs(difference)
                    "Recorded mean ${formatDurationHours(mean)} · your goal $goalHours h · " +
                        "${formatDurationHours(distance)} $relation goal · $recorded/$days nights"
                }
            },
            0f,
        )
        val detailRows =
            listOf(
                goalComparison(
                    "Last 7 complete nights vs personal goal",
                    recentGoalMean,
                    7,
                    recent?.recordedNights ?: 0,
                ),
                goalComparison("Last 30 complete nights vs personal goal", monthMean, 30, monthValues.size),
            )
        return HealthWidget(
            title,
            recent?.let { "${formatDurationHours(it.averageHours)} per night" },
            buildString {
                append("Latest 7 complete nights: ${recent?.recordedNights ?: 0}/7 recorded")
                if (result.unavailableReason == null) {
                    append(
                        " · previous 7: ${formatDurationHours(
                            previous!!.averageHours,
                        )} per night (${previous.recordedNights}/7)",
                    )
                } else {
                    append(" · previous 7: ${previous?.recordedNights ?: 0}/7 recorded")
                    append(" · comparison needs recorded sleep in both windows")
                }
                append(" · last 30: ${monthValues.size}/30 recorded")
                append(" · recorded session duration, not time in bed; missing nights excluded.")
                if (goalHours != null) append(" Personal goal is user-selected; not medical advice or sleep debt.")
                append(" · Health Connect records (sources may combine)")
            },
            true,
            source = "Health Connect",
            reviewNote =
                if (sleepNeedsReview(recent, previous)) {
                    "Sleep averaged at least 2 h/night below the preceding week (${recent!!.recordedNights}/7 and ${previous!!.recordedNights}/7 nights recorded). Informational only."
                } else {
                    null
                },
            atAGlanceText =
                if (recent != null && previous != null) {
                    "${formatDurationHours(
                        recent.averageHours,
                    )} vs ${formatDurationHours(
                        previous.averageHours,
                    )} per night · ${recent.recordedNights}/7 + ${previous.recordedNights}/7 nights"
                } else {
                    "Insufficient records · ${recent?.recordedNights ?: 0}/7 recent, ${previous?.recordedNights ?: 0}/7 previous nights"
                },
            barItems = detailRows,
        )
    }

    private suspend fun sleepWidgets(
        granted: Set<String>,
        zone: ZoneId,
        timeFormat: DateTimeFormatter,
        days: Int,
    ): List<HealthWidget> {
        val permission = HealthPermission.getReadPermission(SleepSessionRecord::class)
        val hasPermission = permission in granted
        if (!hasPermission) {
            sleepDays = emptyList()
            return listOf(
                HealthWidget("Sleep session", null, null, false),
                HealthWidget("Sleep duration", null, null, false),
            )
        }

        val client =
            healthClient ?: return listOf(
                HealthWidget("Sleep session", null, null, false),
                HealthWidget("Sleep duration", null, null, false),
            )
        val today = LocalDate.now(zone)
        val now = Instant.now()
        val firstDay = today.minusDays((days - 1).toLong())
        val sessions =
            readAllRecords(
                client,
                SleepSessionRecord::class,
                TimeRangeFilter.between(firstDay.atTime(20, 0).atZone(zone).toInstant(), now),
            )
        sleepDays =
            (0 until days).map { offset ->
                val day = firstDay.plusDays(offset.toLong())
                val nights =
                    sessions.filter {
                        val start = it.startTime.atZone(zone)
                        journalBucketDate(start.toLocalDate(), start.toLocalTime()) == day
                    }
                val hours = sleepDuration(nights).seconds / 3600f
                SleepDay(day.dayOfMonth.toString(), hours, nights.isNotEmpty())
            }
        val latest = sessions.maxByOrNull { it.endTime }
        val duration = latest?.let { Duration.between(it.startTime, it.endTime) }
        val stageItems = latest?.let(::sleepStageItems).orEmpty()
        val lastSleepWidget =
            HealthWidget(
                "Last sleep",
                duration?.let { formatDurationSeconds(it.seconds) },
                latest?.let {
                    listOf(
                        it.startTime.atZone(zone).format(timeFormat),
                        "Tap for sleep-stage breakdown",
                    ).joinToString(" · ")
                } ?: if (hasPermission) noRecordHint("the selected sleep range") else null,
                true,
                sleepDays.map { HistoryBar(0f, it.hours, hasValue = it.hasRecord) },
                "Hours per night",
                source =
                    latest
                        ?.metadata
                        ?.dataOrigin
                        ?.packageName
                        ?.let(::sourceLabel),
                updatedAt =
                    latest
                        ?.metadata
                        ?.lastModifiedTime
                        ?.atZone(zone)
                        ?.format(timeFormat),
                sourceComparisons = latest?.let { sleepSourceComparisons(sessions, it, zone) }.orEmpty(),
                barItems = stageItems,
                historySourceAttributionRelevant = true,
            )
        return listOf(
            lastSleepWidget,
            lastSleepWidget.copy(
                title = "Sleep duration",
                history = emptyList(),
                historyLabel = null,
                sourceComparisons = emptyList(),
                barItems = emptyList(),
                meter = duration?.toMinutes()?.let(::sleepDurationMeter),
            ),
        )
    }

    private fun sleepDuration(sessions: List<SleepSessionRecord>): Duration =
        sumNonOverlappingDurations(sessions.map { it.startTime to it.endTime })

    private fun sleepStageItems(session: SleepSessionRecord): List<WellnessBarItem> {
        val summary =
            summarizeSleepStagesWithCoverage(
                session.startTime,
                session.endTime,
                session.stages.map { stage ->
                    val label =
                        when (stage.stage) {
                            SleepSessionRecord.STAGE_TYPE_AWAKE, SleepSessionRecord.STAGE_TYPE_AWAKE_IN_BED -> "Awake"
                            SleepSessionRecord.STAGE_TYPE_LIGHT -> "Light"
                            SleepSessionRecord.STAGE_TYPE_DEEP -> "Deep"
                            SleepSessionRecord.STAGE_TYPE_REM -> "REM"
                            SleepSessionRecord.STAGE_TYPE_SLEEPING -> "Unclassified sleep"
                            SleepSessionRecord.STAGE_TYPE_OUT_OF_BED -> "Out of bed"
                            else -> "Unclassified"
                        }
                    SleepStageInterval(label, stage.startTime, stage.endTime)
                },
            )
        if (summary.totals.isEmpty()) return listOf(WellnessBarItem("Stages", "Not provided", 0f))
        val totalSeconds = summary.sessionDuration.seconds.coerceAtLeast(1)
        val coveragePercent = (summary.coverageFraction * 100).roundToInt()
        val items =
            summary.totals
                .filterNot { it.stage == "Awake" }
                .map { total ->
                    WellnessBarItem(
                        total.stage,
                        formatDurationSeconds(total.duration.seconds),
                        (total.duration.seconds.toFloat() / totalSeconds).coerceIn(0f, 1f),
                    )
                }.toMutableList()
        val awake = summary.recordedAwakeDuration()
        items +=
            WellnessBarItem(
                "Recorded awake time",
                when {
                    awake != null -> formatDurationSeconds(awake.seconds)
                    summary.coverageFraction < 0.8 -> "Not shown; stage coverage is $coveragePercent% (80% required)"
                    else -> "No awake interval reported"
                },
                awake
                    ?.seconds
                    ?.toFloat()
                    ?.div(totalSeconds)
                    ?.coerceIn(0f, 1f) ?: 0f,
            )
        items.add(
            0,
            WellnessBarItem(
                "Stage interval coverage",
                "$coveragePercent% of recorded session · awake shown only at 80%+",
                summary.coverageFraction.toFloat(),
            ),
        )
        return items
    }

    private fun averageSleepWidget(
        granted: Set<String>,
        days: Int,
    ): HealthWidget {
        val hasPermission = HealthPermission.getReadPermission(SleepSessionRecord::class) in granted
        if (!hasPermission) return HealthWidget("$days-night sleep average", null, null, false)
        val recordedNights = sleepDays.map { it.hours }.filter { it > 0f }
        if (recordedNights.isEmpty()) {
            return HealthWidget("$days-night sleep average", null, noRecordHint("the selected $days-night range"), true)
        }
        val averageMinutes = (recordedNights.average() * 60).roundToInt()
        return HealthWidget(
            "$days-night sleep average",
            "${averageMinutes / 60}h ${averageMinutes % 60}m",
            "Across ${recordedNights.size} recorded nights",
            true,
        )
    }

    private suspend fun <T : Any> daily(
        metric: AggregateMetric<T>,
        days: Int = historyDays,
        lastDay: LocalDate = LocalDate.now(),
        value: (T?) -> Float,
    ): List<HistoryBar> {
        val client = healthClient ?: return emptyList()
        val firstDay = lastDay.minusDays((days - 1).toLong())
        val groups =
            client.aggregateGroupByPeriod(
                AggregateGroupByPeriodRequest(
                    setOf(metric),
                    TimeRangeFilter.between(firstDay.atStartOfDay(), lastDay.plusDays(1).atStartOfDay()),
                    Period.ofDays(1),
                ),
            )
        val values =
            groups.associate { group ->
                group.startTime.toLocalDate() to group.result[metric]?.let(value)
            }
        return (0 until days).map { offset ->
            val day = firstDay.plusDays(offset.toLong())
            values[day]?.let { HistoryBar(0f, it, label = day.format(DateTimeFormatter.ofPattern("M/d"))) }
                ?: HistoryBar(0f, 0f, hasValue = false, label = day.format(DateTimeFormatter.ofPattern("M/d")))
        }
    }

    private suspend fun hourlyHeartRate(): List<HistoryBar> {
        val client = healthClient ?: return emptyList()
        val end = Instant.now()
        val start = end.minus(Duration.ofHours(24))
        val metric = HeartRateRecord.BPM_AVG
        val groups =
            client.aggregateGroupByDuration(
                AggregateGroupByDurationRequest(
                    setOf(metric),
                    TimeRangeFilter.between(start, end),
                    Duration.ofHours(1),
                ),
            )
        val values =
            groups.associate {
                Duration.between(start, it.startTime).toHours().toInt() to it.result[metric]?.toFloat()
            }
        return (0..23).map { hour ->
            val label =
                start
                    .plus(
                        Duration.ofHours(hour.toLong()),
                    ).atZone(ZoneId.systemDefault())
                    .format(DateTimeFormatter.ofPattern("HH:mm"))
            values[hour]?.let { HistoryBar(0f, it, label = label) } ?: HistoryBar(0f, 0f, false, label = label)
        }
    }

    private suspend fun vo2MaxHistory(zone: ZoneId): List<HistoryBar> {
        val today = LocalDate.now(zone)
        val days = if (historyAccessGranted) 90 else 30
        val firstDay = today.minusDays((days - 1).toLong())
        val records =
            readAllRecords(
                healthClient ?: return emptyList(),
                Vo2MaxRecord::class,
                TimeRangeFilter.between(
                    firstDay.atStartOfDay(zone).toInstant(),
                    today.plusDays(1).atStartOfDay(zone).toInstant(),
                ),
            )
        val latestMethod = records.maxByOrNull { it.time }?.measurementMethod
        return vo2MaxHistoryBars(
            firstDay,
            days,
            records
                .asSequence()
                .filter { it.measurementMethod == latestMethod }
                .mapNotNull { record ->
                    record.vo2MillilitersPerMinuteKilogram.takeIf(Double::isFinite)?.let {
                        Vo2MaxMeasurement(
                            record.time.atZone(zone).toLocalDate(),
                            it,
                            sourceLabelOrNull(record.metadata.dataOrigin.packageName),
                        )
                    }
                }.toList(),
        )
    }

    private suspend fun dailyHrvHistory(): List<HistoryBar> {
        val client = healthClient ?: return emptyList()
        val today = LocalDate.now()
        val lastDay = today.minusDays(1)
        val firstDay = lastDay.minusDays((historyDays - 1).toLong())
        val zone = ZoneId.systemDefault()
        val records =
            readAllRecords(
                client,
                HeartRateVariabilityRmssdRecord::class,
                TimeRangeFilter.between(firstDay.atStartOfDay(zone).toInstant(), today.atStartOfDay(zone).toInstant()),
            ).groupBy { it.time.atZone(zone).toLocalDate() }
        return dailyRangeBars(
            firstDay,
            historyDays,
            records.mapValues { (_, measurements) -> measurements.map { it.heartRateVariabilityMillis.toFloat() } },
        ).mapIndexed { index, bar ->
            val day = firstDay.plusDays(index.toLong())
            bar.copy(
                label = day.format(DateTimeFormatter.ofPattern("M/d")),
                sourceSummary =
                    summarizeHistorySources(
                        records[day].orEmpty().map {
                            sourceLabelOrNull(it.metadata.dataOrigin.packageName)
                        },
                    ),
            )
        }
    }

    private suspend fun lastNightHrvWidget(
        granted: Set<String>,
        zone: ZoneId,
    ): HealthWidget {
        val title = "Last night's HRV"
        val sleepPermission = HealthPermission.getReadPermission(SleepSessionRecord::class) in granted
        val hrvPermission = HealthPermission.getReadPermission(HeartRateVariabilityRmssdRecord::class) in granted
        if (!sleepPermission || !hrvPermission) {
            val missing =
                buildList {
                    if (!sleepPermission) add("Health Connect Sleep read access")
                    if (!hrvPermission) add("Health Connect HRV read access")
                }
            return HealthWidget(
                title,
                null,
                "Requires ${missing.joinToString(" and ")} to match HRV samples to recorded sleep intervals.",
                false,
                source = "Health Connect sleep sessions and RMSSD samples",
                hasData = false,
            )
        }
        val client =
            healthClient ?: return HealthWidget(
                title,
                null,
                "Health Connect is unavailable.",
                true,
                source = "Health Connect",
                hasData = false,
            )
        val now = Instant.now()
        val today = now.atZone(zone).toLocalDate()
        val lookbackDates = if (historyAccessGranted) 365 else 30
        val firstNight = today.minusDays((lookbackDates - 1).toLong())
        val queryStart = firstNight.atStartOfDay(zone).toInstant()
        val range = TimeRangeFilter.between(queryStart, now)
        val sleepSessions =
            readAllRecords(client, SleepSessionRecord::class, range)
                .distinctBy { it.startTime to it.endTime }
                .filter { session ->
                    session.endTime.isAfter(session.startTime) &&
                        !session.endTime.isAfter(now) &&
                        isOvernightSleepStart(session.startTime.atZone(zone).toLocalTime()) &&
                        !journalBucketDate(
                            session.startTime.atZone(zone).toLocalDate(),
                            session.startTime.atZone(zone).toLocalTime(),
                        ).isBefore(firstNight)
                }
        val sessionsByNight =
            sleepSessions.groupBy { session ->
                val start = session.startTime.atZone(zone)
                journalBucketDate(start.toLocalDate(), start.toLocalTime())
            }
        val hrvRecords =
            readAllRecords(client, HeartRateVariabilityRmssdRecord::class, range)
                .distinctBy { it.metadata.id }
        val nights =
            sessionsByNight.map { (night, sessions) ->
                SleepNightHrvSamples(
                    night,
                    hrvRecords
                        .asSequence()
                        .filter { record ->
                            sessions.any { session ->
                                !record.time.isBefore(session.startTime) && record.time.isBefore(session.endTime)
                            }
                        }.map { it.heartRateVariabilityMillis }
                        .toList(),
                )
            }
        val summary = summarizeOvernightHrv(nights)
        val value = formatHrvMillis(summary.currentMeanMillis)
        val meter = overnightHrvMeter(summary.currentMeanMillis, summary.previousMeanMillis)
        val currentNight = summary.currentNight?.format(DateTimeFormatter.ofPattern("EEE, MMM d"))
        val currentCoverage =
            when {
                currentNight == null ->
                    "No completed overnight sleep session was returned in the searchable window; no HRV arc is shown."
                summary.currentMeanMillis == null ->
                    "Latest recorded overnight sleep: $currentNight, but no valid HRV samples fell inside its " +
                        "recorded sleep intervals; no arc is shown."
                else ->
                    "Latest recorded overnight sleep: $currentNight. The current value is the mean of " +
                        "${summary.currentSampleCount} valid RMSSD sample(s) whose timestamps fall inside its " +
                        "recorded sleep intervals."
            }
        val previousCoverage =
            if (summary.previousMeanMillis != null) {
                "Average tick: ${formatHrvMillis(summary.previousMeanMillis)} from the mean of the 14 preceding " +
                    "recorded sleep nights, excluding the current night; " +
                    "${summary.previousSampleCount} HRV sample(s) contributed."
            } else {
                "Average tick unavailable: ${summary.previousNightsWithHrv}/14 " +
                    "preceding recorded sleep nights had valid HRV samples " +
                    "(${summary.previousSleepNights}/14 prior sleep records returned; " +
                    "${summary.previousSampleCount} sample(s)). Missing sample nights " +
                    "are not treated as zero, and the tick requires complete 14-night coverage."
            }
        val supportingText =
            "$currentCoverage $previousCoverage Search scope: $lookbackDates local dates" +
                "${if (historyAccessGranted) {
                    " with older-history access"
                } else {
                    " under the default " +
                        "Health Connect history limit"
                }}; " +
                "provider access may return less. The arc and tick use a descriptive " +
                "0–100 ms visual scale; positions are clamped, while displayed means " +
                "are rounded to the nearest whole millisecond and are not capped. " +
                "This is descriptive, not a clinical range or assessment."
        return HealthWidget(
            title = title,
            value = value,
            supportingText = supportingText,
            hasPermission = true,
            source = "Health Connect sleep intervals with RMSSD samples during sleep",
            meter = meter,
            hasData = summary.currentMeanMillis != null,
        )
    }

    private suspend fun overnightVitalTrendsWidget(
        granted: Set<String>,
        zone: ZoneId,
    ): HealthWidget {
        val title = "Overnight vital trends"
        val sleepPermission = HealthPermission.getReadPermission(SleepSessionRecord::class) in granted
        if (!sleepPermission) {
            return HealthWidget(
                title,
                null,
                "Requires Health Connect Sleep read access to restrict vital samples to recorded sleep intervals.",
                false,
                source = "Health Connect sleep sessions and overnight vital samples",
                hasData = false,
            )
        }
        val client =
            healthClient ?: return HealthWidget(
                title,
                null,
                "Health Connect is unavailable.",
                true,
                source = "Health Connect",
                hasData = false,
            )
        val now = Instant.now()
        val today = now.atZone(zone).toLocalDate()
        val firstNight = today.minusDays(if (historyAccessGranted) 31 else 30)
        val range = TimeRangeFilter.between(firstNight.atStartOfDay(zone).toInstant(), now)
        val returnedSleepIntervals =
            readAllRecords(client, SleepSessionRecord::class, range)
                .asSequence()
                .filter {
                    it.endTime.isAfter(it.startTime) &&
                        !it.endTime.isAfter(now) &&
                        isOvernightSleepStart(it.startTime.atZone(zone).toLocalTime())
                }.map {
                    val start = it.startTime.atZone(zone)
                    OvernightVitalSleepInterval(
                        night = journalBucketDate(start.toLocalDate(), start.toLocalTime()),
                        start = it.startTime,
                        end = it.endTime,
                    )
                }.filter { !it.night.isBefore(firstNight) }
                .distinctBy { Triple(it.night, it.start, it.end) }
                .toList()
        val currentNight = returnedSleepIntervals.maxOfOrNull { it.night }
        if (currentNight == null) {
            return HealthWidget(
                title,
                null,
                "No completed overnight sleep interval was returned in the recent 30-night window. Nightly trends require measured sleep intervals; missing nights are not inferred.",
                true,
                source = "Health Connect sleep sessions",
                hasData = false,
            )
        }
        val firstComparableNight = currentNight.minusDays(30)
        val sleepIntervals = returnedSleepIntervals.filter { !it.night.isBefore(firstComparableNight) }

        val heartRatePermission = HealthPermission.getReadPermission(HeartRateRecord::class) in granted
        val hrvPermission = HealthPermission.getReadPermission(HeartRateVariabilityRmssdRecord::class) in granted
        val respiratoryPermission = HealthPermission.getReadPermission(RespiratoryRateRecord::class) in granted
        val heartRateObservations =
            if (heartRatePermission) {
                readAllRecords(client, HeartRateRecord::class, range).flatMap { record ->
                    val source =
                        HealthMeasurementSource(
                            packageName = record.metadata.dataOrigin.packageName,
                            deviceType = record.metadata.device?.type,
                            deviceManufacturer = record.metadata.device?.manufacturer,
                            deviceModel = record.metadata.device?.model,
                            recordingMethod = record.metadata.recordingMethod,
                        )
                    record.samples.map { sample ->
                        HealthInsightObservation(
                            measuredAt = sample.time,
                            value = sample.beatsPerMinute.toDouble(),
                            source = source,
                            recordModifiedAt = record.metadata.lastModifiedTime,
                        )
                    }
                }
            } else {
                emptyList()
            }
        val hrvObservations =
            if (hrvPermission) {
                readAllRecords(client, HeartRateVariabilityRmssdRecord::class, range).map { record ->
                    HealthInsightObservation(
                        measuredAt = record.time,
                        value = record.heartRateVariabilityMillis,
                        source =
                            HealthMeasurementSource(
                                packageName = record.metadata.dataOrigin.packageName,
                                deviceType = record.metadata.device?.type,
                                deviceManufacturer = record.metadata.device?.manufacturer,
                                deviceModel = record.metadata.device?.model,
                                recordingMethod = record.metadata.recordingMethod,
                            ),
                        recordModifiedAt = record.metadata.lastModifiedTime,
                    )
                }
            } else {
                emptyList()
            }
        val respiratoryObservations =
            if (respiratoryPermission) {
                readAllRecords(client, RespiratoryRateRecord::class, range).map { record ->
                    HealthInsightObservation(
                        measuredAt = record.time,
                        value = record.rate,
                        source =
                            HealthMeasurementSource(
                                packageName = record.metadata.dataOrigin.packageName,
                                deviceType = record.metadata.device?.type,
                                deviceManufacturer = record.metadata.device?.manufacturer,
                                deviceModel = record.metadata.device?.model,
                                recordingMethod = record.metadata.recordingMethod,
                            ),
                        recordModifiedAt = record.metadata.lastModifiedTime,
                    )
                }
            } else {
                emptyList()
            }
        val heartRateNights = overnightVitalNightMeans(sleepIntervals, heartRateObservations)
        val hrvNights = overnightVitalNightMeans(sleepIntervals, hrvObservations)
        val respiratoryNights = overnightVitalNightMeans(sleepIntervals, respiratoryObservations)
        val metrics =
            listOf(
                overnightVitalRow("Sleep HR", "bpm", heartRatePermission, heartRateNights, currentNight, now, zone),
                overnightVitalRow("RMSSD", "ms", hrvPermission, hrvNights, currentNight, now, zone),
                overnightVitalRow(
                    "Breathing",
                    "br/min",
                    respiratoryPermission,
                    respiratoryNights,
                    currentNight,
                    now,
                    zone,
                ),
            )
        val reviewChanges =
            if (overnightReviewWindowIsRecent(currentNight, now.atZone(zone).toLocalDate())) {
                sustainedOvernightVitalChanges(
                    listOf(
                        OvernightVitalReviewMetric("Sleeping HR", "bpm", heartRateNights),
                        OvernightVitalReviewMetric("RMSSD", "ms", hrvNights),
                        OvernightVitalReviewMetric("Respiratory rate", "breaths/min", respiratoryNights),
                    ),
                    currentNight,
                )
            } else {
                emptyList()
            }
        val reviewNote = overnightVitalReviewNote(reviewChanges)
        val dataAvailable = metrics.any { it.detail != "Permission needed" }
        return HealthWidget(
            title = title,
            value = "Latest completed sleep: ${currentNight.format(DateTimeFormatter.ofPattern("M/d"))}",
            supportingText =
                "Each nightly value is the mean of valid sensor samples strictly " +
                    "inside the recorded sleep intervals. The comparison is against " +
                    "the median of up to 30 prior sleep-night means from the same " +
                    "data source, device, recording method and measurement site; " +
                    "at least 7 comparable nights are required. The optional For review " +
                    "pattern uses 14 or more prior nights and a per-person 1.5×IQR " +
                    "fence; it is an exploratory data-quality gate, not a medical cutoff. " +
                    "Gaps are not filled. Multiple sources on one night suppress that " +
                    "comparison. Daily resting heart rate remains separate in the " +
                    "Resting heart rate card; it is not inferred from sleep HR. SpO₂ " +
                    "and body temperature remain descriptive history only, without " +
                    "thresholds or cross-vital substitution.",
            hasPermission = true,
            source = "Health Connect sleep intervals matched to heart-rate, RMSSD and respiratory-rate samples",
            barItems = metrics,
            reviewNote = reviewNote,
            hasData = dataAvailable,
        )
    }

    private fun overnightVitalReviewNote(changes: List<SustainedOvernightVitalChange>): String? {
        if (changes.isEmpty()) return null
        val dateFormat = DateTimeFormatter.ofPattern("M/d")
        val evidence =
            changes.joinToString("; ") { change ->
                val direction = if (change.direction == OvernightVitalChangeDirection.Higher) "higher" else "lower"
                val nights =
                    change.evidence.joinToString { night ->
                        "${night.night.format(
                            dateFormat,
                        )}: ${"%.1f".format(
                            night.value,
                        )} vs ${"%.1f".format(
                            night.baselineMedian,
                        )} ${change.unit} median, ${night.baselineNights}/30 prior nights"
                    }
                "${change.metric} $direction than its prior personal range on ${change.evidence.size}/3 nights [$nights]"
            }
        return "Repeated variation in recorded sleep-time readings: $evidence. " +
            "This exploratory pattern is not a sickness or stress prediction and " +
            "cannot identify a cause. Device fit/sync, recent hard exercise, sleep, " +
            "travel, alcohol, medication changes and illness can all affect readings; " +
            "co-moving signals are not independent confirmation. Check the source " +
            "and how you feel, or add an optional Journal check-in. If you feel " +
            "unwell or concerned, seek qualified advice; normal or missing readings " +
            "are not an all-clear."
    }

    private fun overnightVitalRow(
        label: String,
        unit: String,
        hasPermission: Boolean,
        nights: List<OvernightVitalNightMean>,
        currentNight: LocalDate,
        now: Instant,
        zone: ZoneId,
    ): WellnessBarItem {
        if (!hasPermission) return WellnessBarItem(label, "Permission needed", 0f)
        val observations = nights.map { it.asInsightObservation() }
        val coverage =
            healthInsightCoverage(
                available = true,
                hasPermission = true,
                observations = observations,
                now = now,
                maxAge = Duration.ofHours(48),
                zone = zone,
            )
        val baseline = compareHealthInsightBaseline(observations, currentNight, 30, 7, zone)
        val freshness =
            coverage.lastMeasuredAt
                ?.atZone(zone)
                ?.format(DateTimeFormatter.ofPattern("M/d HH:mm"))
                ?.let { timestamp ->
                    if (coverage.availability == HealthInsightAvailability.Stale) {
                        "stale · last $timestamp"
                    } else {
                        "last $timestamp"
                    }
                } ?: "no samples"
        val coverageSummary = "${coverage.measuredDates}/31 night dates · ${(31 - coverage.measuredDates).coerceAtLeast(
            0,
        )} gaps"
        val currentSampleCount = nights.filter { it.night == currentNight }.sumOf { it.sampleCount }
        val detail =
            when {
                baseline.availability == HealthInsightAvailability.MixedSources ->
                    "Multiple sources · comparison withheld · $coverageSummary · $freshness"
                baseline.current == null ->
                    "No sample in latest sleep · $coverageSummary · $freshness"
                baseline.baselineMedian == null ->
                    "${"%.1f".format(
                        baseline.current,
                    )} $unit · n=$currentSampleCount · ${baseline.baselineDays}/30 comparable baseline nights; need 7 · $coverageSummary · $freshness"
                else ->
                    "${"%.1f".format(
                        baseline.current,
                    )} vs ${"%.1f".format(
                        baseline.baselineMedian,
                    )} $unit median · n=$currentSampleCount · ${baseline.baselineDays}/30 comparable baseline nights · $coverageSummary · $freshness"
            }
        return WellnessBarItem(label, detail, 0f)
    }

    private fun bodyTemperatureLocation(location: Int): String? =
        when (location) {
            BodyTemperatureMeasurementLocation.MEASUREMENT_LOCATION_UNKNOWN -> null
            BodyTemperatureMeasurementLocation.MEASUREMENT_LOCATION_ARMPIT -> "armpit"
            BodyTemperatureMeasurementLocation.MEASUREMENT_LOCATION_FINGER -> "finger"
            BodyTemperatureMeasurementLocation.MEASUREMENT_LOCATION_FOREHEAD -> "forehead"
            BodyTemperatureMeasurementLocation.MEASUREMENT_LOCATION_MOUTH -> "mouth"
            BodyTemperatureMeasurementLocation.MEASUREMENT_LOCATION_RECTUM -> "rectum"
            BodyTemperatureMeasurementLocation.MEASUREMENT_LOCATION_TEMPORAL_ARTERY -> "temporal artery"
            BodyTemperatureMeasurementLocation.MEASUREMENT_LOCATION_TOE -> "toe"
            BodyTemperatureMeasurementLocation.MEASUREMENT_LOCATION_EAR -> "ear"
            BodyTemperatureMeasurementLocation.MEASUREMENT_LOCATION_WRIST -> "wrist"
            BodyTemperatureMeasurementLocation.MEASUREMENT_LOCATION_VAGINA -> "vagina"
            else -> "location code $location"
        }

    private fun bloodPressureContext(record: BloodPressureRecord): String =
        listOfNotNull(
            when (record.bodyPosition) {
                BloodPressureRecord.BODY_POSITION_STANDING_UP -> "standing"
                BloodPressureRecord.BODY_POSITION_SITTING_DOWN -> "sitting"
                BloodPressureRecord.BODY_POSITION_LYING_DOWN -> "lying down"
                BloodPressureRecord.BODY_POSITION_RECLINING -> "reclining"
                else -> null
            },
            when (record.measurementLocation) {
                BloodPressureRecord.MEASUREMENT_LOCATION_LEFT_WRIST -> "left wrist"
                BloodPressureRecord.MEASUREMENT_LOCATION_RIGHT_WRIST -> "right wrist"
                BloodPressureRecord.MEASUREMENT_LOCATION_LEFT_UPPER_ARM -> "left upper arm"
                BloodPressureRecord.MEASUREMENT_LOCATION_RIGHT_UPPER_ARM -> "right upper arm"
                else -> null
            },
        ).joinToString(" · ").ifEmpty { "posture/site not recorded" }

    private fun bloodGlucoseContext(record: BloodGlucoseRecord): String =
        listOfNotNull(
            when (record.specimenSource) {
                BloodGlucoseRecord.SPECIMEN_SOURCE_INTERSTITIAL_FLUID -> "interstitial fluid"
                BloodGlucoseRecord.SPECIMEN_SOURCE_CAPILLARY_BLOOD -> "capillary blood"
                BloodGlucoseRecord.SPECIMEN_SOURCE_PLASMA -> "plasma"
                BloodGlucoseRecord.SPECIMEN_SOURCE_SERUM -> "serum"
                BloodGlucoseRecord.SPECIMEN_SOURCE_TEARS -> "tears"
                BloodGlucoseRecord.SPECIMEN_SOURCE_WHOLE_BLOOD -> "whole blood"
                else -> null
            },
            when (record.relationToMeal) {
                BloodGlucoseRecord.RELATION_TO_MEAL_GENERAL -> "general meal relation"
                BloodGlucoseRecord.RELATION_TO_MEAL_FASTING -> "fasting"
                BloodGlucoseRecord.RELATION_TO_MEAL_BEFORE_MEAL -> "before meal"
                BloodGlucoseRecord.RELATION_TO_MEAL_AFTER_MEAL -> "after meal"
                else -> null
            },
        ).joinToString(" · ").ifEmpty { "specimen/meal relation not recorded" }

    private fun vo2MaxMeasurementMethod(method: Int): String? =
        when (method) {
            Vo2MaxRecord.MEASUREMENT_METHOD_METABOLIC_CART -> "metabolic cart"
            Vo2MaxRecord.MEASUREMENT_METHOD_HEART_RATE_RATIO -> "heart-rate ratio"
            Vo2MaxRecord.MEASUREMENT_METHOD_COOPER_TEST -> "Cooper test"
            Vo2MaxRecord.MEASUREMENT_METHOD_MULTISTAGE_FITNESS_TEST -> "multistage fitness test"
            Vo2MaxRecord.MEASUREMENT_METHOD_ROCKPORT_FITNESS_TEST -> "Rockport fitness test"
            Vo2MaxRecord.MEASUREMENT_METHOD_OTHER -> "other method"
            else -> null
        }

    private suspend fun dailyOxygenHistory(): List<HistoryBar> {
        val client = healthClient ?: return emptyList()
        val days = historyDays
        val today = LocalDate.now()
        val firstDay = today.minusDays((days - 1).toLong())
        val zone = ZoneId.systemDefault()
        val records =
            readAllRecords(
                client,
                OxygenSaturationRecord::class,
                TimeRangeFilter.between(firstDay.atStartOfDay(zone).toInstant(), Instant.now()),
            ).groupBy { it.time.atZone(zone).toLocalDate() }
        return (0 until days).map { offset ->
            val day = firstDay.plusDays(offset.toLong())
            val dayRecords = records[day].orEmpty()
            val label = day.format(DateTimeFormatter.ofPattern("M/d"))
            val provenance = dayRecords.map(::healthRecordSourceLabel).distinct()
            val measurements = dayRecords.map { it.percentage.value.toFloat() }
            when {
                measurements.isEmpty() -> HistoryBar(0f, 0f, false, label = label)
                provenance.size > 1 ->
                    HistoryBar(
                        0f,
                        0f,
                        false,
                        label = label,
                        sourceSummary = "Mixed source, device or method; inspect individual readings",
                    )
                else ->
                    HistoryBar(
                        measurements.min(),
                        measurements.max(),
                        average = measurements.average().toFloat(),
                        label = label,
                        sourceSummary = provenance.singleOrNull(),
                    )
            }
        }
    }

    private fun healthRecordSourceLabel(record: Record): String =
        buildList {
            add(sourceLabel(record.metadata.dataOrigin.packageName))
            record.metadata.device?.let { device ->
                listOfNotNull(device.manufacturer, device.model)
                    .takeIf { it.isNotEmpty() }
                    ?.joinToString(" ")
                    ?.let(::add)
                add("device type ${device.type}")
            }
            add(
                when (record.metadata.recordingMethod) {
                    androidx.health.connect.client.records.metadata.Metadata.RECORDING_METHOD_ACTIVELY_RECORDED ->
                        "actively recorded"
                    androidx.health.connect.client.records.metadata.Metadata.RECORDING_METHOD_AUTOMATICALLY_RECORDED ->
                        "automatically recorded"
                    androidx.health.connect.client.records.metadata.Metadata.RECORDING_METHOD_MANUAL_ENTRY ->
                        "manual entry"
                    else -> "recording method unknown"
                },
            )
        }.joinToString(" · ")

    private suspend fun hourlyRespiratoryHistory(): List<HistoryBar> {
        val client = healthClient ?: return emptyList()
        val end = Instant.now()
        val start = end.minus(Duration.ofHours(24))
        val records =
            readAllRecords(
                client,
                RespiratoryRateRecord::class,
                TimeRangeFilter.between(start, end),
            ).groupBy { Duration.between(start, it.time).toHours().toInt() }
        return (0..23).map { hour ->
            val label =
                start
                    .plus(
                        Duration.ofHours(hour.toLong()),
                    ).atZone(ZoneId.systemDefault())
                    .format(DateTimeFormatter.ofPattern("HH:mm"))
            val hourRecords = records[hour].orEmpty()
            val measurements = hourRecords.map { it.rate.toFloat() }
            if (measurements.isEmpty()) {
                HistoryBar(0f, 0f, false, label = label)
            } else {
                HistoryBar(
                    measurements.min(),
                    measurements.max(),
                    average = measurements.average().toFloat(),
                    label = label,
                    sourceSummary =
                        summarizeHistorySources(
                            hourRecords.map { sourceLabelOrNull(it.metadata.dataOrigin.packageName) },
                        ),
                )
            }
        }
    }

    private fun bodyMetricTrendWidget(
        history: List<JournalDay>,
        metricTitle: String,
        title: String,
        unit: String,
        precision: Int,
        hasPermission: Boolean,
    ): HealthWidget {
        val zone = ZoneId.systemDefault()
        val today = LocalDate.now(zone)
        val startDay = today.minusDays(89)
        val observations =
            history
                .flatMap { it.bodyMetrics }
                .filter { it.title == metricTitle }
                .filter {
                    val date = Instant.ofEpochMilli(it.timeMillis).atZone(zone).toLocalDate()
                    !date.isBefore(startDay) && !date.isAfter(today)
                }
        val bars =
            bodyMetricHistoryBars(observations, startDay, 90, zone) { sourceLabelOrNull(it) ?: it }
                .mapIndexed {
                    index,
                    bar,
                    ->
                    bar.copy(label = startDay.plusDays(index.toLong()).format(DateTimeFormatter.ofPattern("M/d")))
                }
        val latest = observations.maxByOrNull { it.timeMillis }
        val measuredDates = bars.count { it.hasValue }
        return HealthWidget(
            title,
            latest?.let { "${"%.${precision}f".format(it.value)} $unit" },
            "$measuredDates comparable measured dates · $startDay–$today; blank dates are not interpolated. Mixed-source dates are omitted.",
            hasPermission,
            history = bars,
            historyLabel = "$title · $unit",
            source = latest?.source?.let(::sourceLabel),
            updatedAt =
                latest?.let {
                    Instant
                        .ofEpochMilli(
                            it.timeMillis,
                        ).atZone(ZoneId.systemDefault())
                        .format(DateTimeFormatter.ofPattern("M/d HH:mm"))
                },
            hasData = latest != null,
            scaleHistoryToDataRange = true,
            historySourceAttributionRelevant = true,
        )
    }

    private suspend fun bodyDerivedWidgets(granted: Set<String>): List<HealthWidget> {
        val weightPermission = HealthPermission.getReadPermission(WeightRecord::class)
        val heightPermission = HealthPermission.getReadPermission(HeightRecord::class)
        // ponytail: keep BMI within the 29-day lookup; older heights need broader Health Connect history access.
        val weight = if (weightPermission in granted) latest(WeightRecord::class) { it.time } else null
        val height = if (heightPermission in granted) latest(HeightRecord::class) { it.time } else null
        val weightKg = weight?.weight?.inKilograms
        val heightMeters = height?.height?.inMeters
        val weightSource =
            weight
                ?.metadata
                ?.dataOrigin
                ?.packageName
                ?.let(::sourceLabelOrNull)
        val heightSource =
            height
                ?.metadata
                ?.dataOrigin
                ?.packageName
                ?.let(::sourceLabelOrNull)
        val bmiSources =
            listOfNotNull(
                weightSource?.let { "Weight · $it" },
                heightSource?.let { "Height · $it" },
            ).joinToString(" · ").ifEmpty { null }
        val bmi = if (weightKg != null && heightMeters != null) calculateBmi(weightKg, heightMeters) else null
        val healthyRange = heightMeters?.let(::calculateHealthyWeightRange)
        val hasBmiPermissions = weightPermission in granted && heightPermission in granted
        return listOf(
            HealthWidget(
                "Adult BMI",
                bmi?.let { "%.1f".format(it) },
                bmi?.let { "${adultBmiReferenceLabel(it)} · adult population reference only; not a diagnosis" }
                    ?: if (hasBmiPermissions) "Requires weight and height records" else null,
                hasBmiPermissions,
                source = bmiSources,
            ),
            HealthWidget(
                "Adult BMI reference weight range",
                healthyRange?.let { "%.1f–%.1f kg".format(it.minimumKg, it.maximumKg) },
                if (height !=
                    null
                ) {
                    "BMI 18.5–24.9 population reference · not an individualized target"
                } else if (heightPermission in
                    granted
                ) {
                    "Requires a height record"
                } else {
                    null
                },
                heightPermission in granted,
                source = heightSource?.let { "Height · $it" },
            ),
            weightChangeWidget(granted),
        )
    }

    private suspend fun weightChangeWidget(granted: Set<String>): HealthWidget {
        val title = "Weight change · 90d"
        val hasPermission = HealthPermission.getReadPermission(WeightRecord::class) in granted
        if (!hasPermission) return HealthWidget(title, null, null, false)
        val client = healthClient ?: return HealthWidget(title, null, null, true)
        val now = Instant.now()
        val start = now.minus(Duration.ofDays(90))
        val records =
            readAllRecords(
                client,
                WeightRecord::class,
                TimeRangeFilter.between(start, now),
            ).sortedBy { it.time }
        val points =
            records.map { record ->
                val packageName = record.metadata.dataOrigin.packageName
                WeightTrendPoint(
                    record.time.toEpochMilli(),
                    record.weight.inKilograms,
                    sourceLabelOrNull(packageName),
                    packageName.takeIf(String::isNotBlank),
                )
            }
        val validPoints = points.filter { it.kilograms.isFinite() && it.kilograms > 0.0 }
        val change = weightTrendChange(points)
        val latestSourceIdentity = validPoints.lastOrNull()?.sourceIdentity
        val latestSourceCount =
            validPoints.count {
                it.sourceIdentity == latestSourceIdentity &&
                    latestSourceIdentity != null
            }
        val source =
            change?.last?.source?.let { "Health Connect weight source: $it" }
                ?: points.lastOrNull()?.source?.let { "Latest Health Connect weight source: $it" }
                ?: "Health Connect weight source unavailable"
        val sign = change?.kilograms?.let { if (it > 0.0) "+" else "" }.orEmpty()
        val supportingText =
            change?.let {
                val days = Duration.ofMillis(it.last.timeMillis - it.first.timeMillis).toDays()
                val interval = if (days == 0L) "under 1 day" else "$days days"
                "$interval between readings · ${it.measurementCount} readings from the latest source · " +
                    "7-day same-source medians need at least 3 readings"
            } ?: when {
                validPoints.isEmpty() && records.isEmpty() ->
                    "No records in the last 90 days. ${noRecordHint("the last 90 days")}"
                validPoints.isEmpty() -> "No valid weight readings in the last 90 days."
                latestSourceCount < 2 ->
                    "Need at least two valid readings from the latest source; found $latestSourceCount. " +
                        "Other sources are shown separately."
                else -> "Latest-source readings do not have distinct timestamps; no change comparison shown."
            }
        return HealthWidget(
            title,
            change?.let { "$sign${"%.1f".format(it.kilograms)} kg" },
            supportingText,
            true,
            source = source,
            hasData = points.isNotEmpty(),
            weightTrend =
                points.takeIf { it.isNotEmpty() }?.let {
                    WeightTrend(
                        start.toEpochMilli(),
                        now.toEpochMilli(),
                        it,
                        rollingWeightMedians(it, ZoneId.systemDefault()),
                    )
                },
        )
    }

    private suspend fun <T : Record> readOptionalHealthRecords(
        client: HealthConnectClient,
        type: KClass<T>,
        range: TimeRangeFilter,
        label: String,
    ): List<T>? =
        try {
            readAllRecords(client, type, range)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            Log.w("HealthConnectOptional", "Couldn't read optional $label records", error)
            null
        }

    private suspend fun <T : Record> readAllRecords(
        client: HealthConnectClient,
        type: KClass<T>,
        timeRange: TimeRangeFilter,
    ): List<T> =
        readAllHealthRecords { pageToken ->
            val response =
                client.readRecords(
                    ReadRecordsRequest(
                        type,
                        timeRange,
                        pageSize = 1000,
                        pageToken = pageToken,
                    ),
                )
            HealthRecordsPage(response.records, response.pageToken)
        }

    private suspend fun <T : Record> vitalHistory(
        type: KClass<T>,
        timestamp: (T) -> Instant,
        value: (T) -> String,
        zone: ZoneId,
    ): List<VitalMeasurementDay>? {
        val client = healthClient ?: return null
        val days = historyDays
        val today = LocalDate.now(zone)
        val start = today.minusDays((days - 1).toLong()).atStartOfDay(zone).toInstant()
        val measurements =
            readAllRecords(client, type, TimeRangeFilter.between(start, Instant.now())).map { record ->
                VitalMeasurement(
                    measuredAt = timestamp(record),
                    value = value(record),
                    source = healthRecordSourceLabel(record),
                )
            }
        return vitalMeasurementHistory(measurements, today, days, zone)
    }

    private fun noRecordHint(range: String = "the recent 29-day window") =
        if (historyAccessGranted) {
            "No records were returned for $range; check whether the source app has synced."
        } else {
            "No records found in $range; older history may need permission. Check source-app sync too."
        }

    private suspend fun <T : Record> sourceComparisonReadings(
        type: KClass<T>,
        timestamp: (T) -> Instant,
        latest: T,
        value: (T) -> String,
        conversionNote: String?,
        zone: ZoneId,
    ): List<HealthSourceReading> {
        val client = healthClient ?: return emptyList()
        val center = timestamp(latest)
        val timestampFormat = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss z")

        fun reading(record: T): HealthSourceReading {
            val packageName = record.metadata.dataOrigin.packageName
            val measuredAt = timestamp(record)
            return HealthSourceReading(
                sourceId = packageName,
                sourceLabel = sourceLabel(packageName),
                measuredAt = measuredAt,
                value = value(record),
                conversionNote = conversionNote,
                timestampLabel = measuredAt.atZone(zone).format(timestampFormat),
            )
        }
        val nearbyRecords =
            try {
                readAllRecords(
                    client,
                    type,
                    TimeRangeFilter.between(center.minus(Duration.ofMinutes(5)), center.plus(Duration.ofMinutes(5))),
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                emptyList()
            }
        val nearby = nearbyRecords.map(::reading)
        return nearbyHealthSourceReadings(reading(latest), nearby)
    }

    private fun sleepSourceComparisons(
        sessions: List<SleepSessionRecord>,
        latest: SleepSessionRecord,
        zone: ZoneId,
    ): List<HealthSourceReading> {
        val timestampFormat = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss z")

        fun reading(session: SleepSessionRecord) =
            HealthSourceReading(
                sourceId = session.metadata.dataOrigin.packageName,
                sourceLabel = sourceLabel(session.metadata.dataOrigin.packageName),
                measuredAt = session.startTime,
                value = Duration.between(session.startTime, session.endTime).let { formatDurationSeconds(it.seconds) },
                timestampLabel = "${session.startTime.atZone(
                    zone,
                ).format(timestampFormat)} – ${session.endTime.atZone(zone).format(timestampFormat)}",
            )
        val nearby =
            sessions
                .filter {
                    Duration.between(it.startTime, latest.startTime).abs() <= Duration.ofMinutes(5) &&
                        Duration.between(it.endTime, latest.endTime).abs() <= Duration.ofMinutes(5)
                }.map(::reading)
        return nearbyHealthSourceReadings(reading(latest), nearby)
    }

    private fun sourceLabelOrNull(packageName: String) = packageName.takeIf(String::isNotBlank)?.let(::sourceLabel)

    private fun sourceLabel(packageName: String): String {
        val installedLabel =
            runCatching {
                packageManager.getApplicationLabel(packageManager.getApplicationInfo(packageName, 0)).toString()
            }.getOrNull()
        return healthSourceLabel(packageName, installedLabel)
    }

    private suspend fun <T : Record> latest(
        type: KClass<T>,
        timestamp: (T) -> Instant,
    ): T? {
        val client = healthClient ?: return null
        val now = Instant.now()
        return client
            .readRecords(
                ReadRecordsRequest(
                    type,
                    if (historyAccessGranted) {
                        TimeRangeFilter.before(now)
                    } else {
                        TimeRangeFilter.between(now.minus(Duration.ofDays(29)), now)
                    },
                    ascendingOrder = false,
                    pageSize = 1,
                ),
            ).records
            .maxByOrNull(timestamp)
    }
}
