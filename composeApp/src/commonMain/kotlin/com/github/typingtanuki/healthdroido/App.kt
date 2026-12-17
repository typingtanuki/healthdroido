package com.github.typingtanuki.healthdroido

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val Gold = HealthPalette.amber
private val MutedGold = HealthPalette.cyan
private val BrightGold = HealthPalette.sky
private val BlackGold = HealthPalette.navy
private val CardGold = HealthPalette.card
private val ButtonGold = HealthPalette.orange
private val WidgetGold = HealthPalette.widget
private val PrimaryText = HealthPalette.sky
private val SecondaryText = HealthPalette.secondaryText

enum class HealthConnectStatus { Available, Unavailable, UpdateRequired, AndroidOnly }

enum class HealthCategory(
    val title: String,
) {
    Activity("Activity"),
    Sleep("Sleep"),
    Vitals("Vitals"),
    Body("Body"),
    Wellness("Wellness"),
    Weather("Weather"),
}

data class HistoryBar(
    val min: Float,
    val max: Float,
    val hasValue: Boolean = true,
    val average: Float = max,
    val label: String? = null,
    val sourceSummary: String? = null,
)

data class WellnessBarItem(
    val label: String,
    val detail: String,
    val fraction: Float,
)

enum class HealthWidgetUnavailableReason { Unsupported, ReadFailed }

data class HealthWidget(
    val title: String,
    val value: String?,
    val supportingText: String?,
    val hasPermission: Boolean,
    val history: List<HistoryBar> = emptyList(),
    val historyLabel: String? = null,
    val source: String? = null,
    val updatedAt: String? = null,
    val sourceComparisons: List<HealthSourceReading> = emptyList(),
    val goalText: String? = null,
    val isLoading: Boolean = false,
    val barItems: List<WellnessBarItem> = emptyList(),
    val hasData: Boolean = value != null,
    val historyTarget: Float? = null,
    val scaleHistoryToDataRange: Boolean = false,
    val atAGlanceText: String? = null,
    val weightTrend: WeightTrend? = null,
    val historySourcesAvailable: Boolean = false,
    val historySourceAttributionRelevant: Boolean = false,
    val reviewNote: String? = null,
    val vitalHistory: List<VitalMeasurementDay>? = null,
    val meter: HealthWidgetMeter? = null,
    val comparisonSummary: String? = null,
    val comparisonCoverage: String? = null,
    val unavailableReason: HealthWidgetUnavailableReason? = null,
)

data class ReviewWidget(
    val category: HealthCategory,
    val widget: HealthWidget,
    val reason: String,
)

fun collectReviewWidgets(
    widgets: Map<HealthCategory, List<HealthWidget>>,
    hiddenWidgetIds: Set<String>,
    dataReady: Boolean,
    optedIn: Boolean = false,
): List<ReviewWidget> =
    if (!dataReady || !optedIn) {
        emptyList()
    } else {
        widgets.flatMap { (category, entries) ->
            entries.mapNotNull { widget ->
                val reason = widget.reviewNote?.takeIf { it.isNotBlank() }
                if (widget.hasPermission &&
                    widget.hasData &&
                    widgetVisibilityKey(category, widget) !in hiddenWidgetIds &&
                    reason != null
                ) {
                    ReviewWidget(category, widget, reason)
                } else {
                    null
                }
            }
        }
    }

fun widgetVisibilityKey(
    category: HealthCategory,
    widget: HealthWidget,
): String = "${category.name}:${widget.title}"

private fun HealthWidget.hasDisplayableContent(): Boolean =
    value != null ||
        supportingText != null ||
        history.isNotEmpty() ||
        barItems.isNotEmpty() ||
        weightTrend != null ||
        !vitalHistory.isNullOrEmpty() ||
        meter != null

private fun HealthWidget.hasRecordedMetricHistory(): Boolean =
    history.any { it.hasValue } || barItems.isNotEmpty() || weightTrend != null || !vitalHistory.isNullOrEmpty()

@Composable
private fun WidgetCardHeader(
    title: String,
    onInformationClick: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().height(32.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            title,
            color = PrimaryText,
            style = MaterialTheme.typography.titleSmall,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Box(
            Modifier
                .size(32.dp)
                .clickable(onClick = onInformationClick, role = Role.Button)
                .semantics { contentDescription = "Information about $title" },
            contentAlignment = Alignment.Center,
        ) {
            Text("ⓘ", color = SecondaryText, style = MaterialTheme.typography.titleSmall)
        }
    }
}

@Composable
private fun WidgetMeterDisplay(
    meter: HealthWidgetMeter,
    description: String,
    value: String? = null,
    modifier: Modifier = Modifier,
) {
    val arc = meter.style == HealthWidgetMeterStyle.Arc
    val accessibleDescription = meter.averageMarkerLabel?.let { "$description; $it" } ?: description
    Box(
        modifier
            .fillMaxSize()
            .semantics { contentDescription = accessibleDescription },
        contentAlignment = if (arc) Alignment.BottomCenter else Alignment.Center,
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val strokeWidth = 10.dp.toPx()
            val colors =
                meter.segments.map { segment ->
                    when (segment.color) {
                        HealthWidgetMeterColor.Gold -> Gold
                        HealthWidgetMeterColor.Blue -> HealthPalette.sky
                        HealthWidgetMeterColor.Green -> HealthPalette.green
                        HealthWidgetMeterColor.Orange -> ButtonGold
                        HealthWidgetMeterColor.Purple -> HealthPalette.purple
                    }
                }
            if (arc) {
                val diameter = minOf(size.width, size.height * 2)
                val left = (size.width - diameter) / 2
                val arcSize = Size(diameter, diameter)
                val arcTop = size.height - diameter / 2
                drawArc(
                    MutedGold.copy(alpha = 0.3f),
                    180f,
                    180f,
                    false,
                    topLeft = Offset(left, arcTop),
                    size = arcSize,
                    style = Stroke(strokeWidth, cap = StrokeCap.Round),
                )
                val fraction =
                    meter.segments
                        .sumOf {
                            it.fraction
                                .coerceIn(
                                    0f,
                                    1f,
                                ).toDouble()
                        }.coerceIn(0.0, 1.0)
                        .toFloat()
                drawArc(
                    colors.firstOrNull() ?: Gold,
                    180f,
                    180f * fraction,
                    false,
                    topLeft = Offset(left, arcTop),
                    size = arcSize,
                    style = Stroke(strokeWidth, cap = StrokeCap.Round),
                )
                meter.averageMarkerFraction?.let { markerFraction ->
                    val angle = (180.0 + 180.0 * markerFraction.coerceIn(0f, 1f)) * PI / 180.0
                    val centerX = left + diameter / 2
                    val centerY = arcTop + diameter / 2
                    val radius = diameter / 2
                    val innerRadius = radius - strokeWidth
                    val outerRadius = radius + strokeWidth
                    val directionX = cos(angle).toFloat()
                    val directionY = sin(angle).toFloat()
                    drawLine(
                        Gold,
                        Offset(centerX + directionX * innerRadius, centerY + directionY * innerRadius),
                        Offset(centerX + directionX * outerRadius, centerY + directionY * outerRadius),
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }
            } else {
                val center = Offset(size.width / 2, size.height / 2)
                val maxRadius = minOf(size.width, size.height) / 2 - strokeWidth / 2
                val baseSize = Size(maxRadius * 2, maxRadius * 2)
                val baseTopLeft = Offset(center.x - maxRadius, center.y - maxRadius)
                drawArc(
                    MutedGold.copy(alpha = 0.3f),
                    -90f,
                    360f,
                    false,
                    topLeft = baseTopLeft,
                    size = baseSize,
                    style = Stroke(strokeWidth),
                )
                var startAngle = -90f
                meter.segments.forEachIndexed { index, segment ->
                    val sweep = 360f * segment.fraction.coerceIn(0f, 1f)
                    if (sweep > 0f) {
                        drawArc(
                            colors[index],
                            startAngle,
                            sweep,
                            false,
                            topLeft = baseTopLeft,
                            size = baseSize,
                            style = Stroke(strokeWidth),
                        )
                        startAngle += sweep
                    }
                }
            }
        }
        if (value != null || (!arc && meter.centerText != null) || (arc && meter.averageMarkerLabel != null)) {
            Column(
                modifier = if (arc) Modifier.padding(bottom = 8.dp) else Modifier,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                value?.let {
                    Text(
                        it,
                        color = Gold,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                if (arc) {
                    meter.averageMarkerLabel?.let {
                        Text(it, color = PrimaryText, style = MaterialTheme.typography.labelSmall)
                    }
                } else {
                    meter.centerText?.let {
                        Text(it, color = PrimaryText, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}

fun availableSettingsPages(
    permissions: Boolean,
    targets: Boolean,
    widgets: Boolean,
    tracking: Boolean,
    historyAccessAvailable: Boolean,
    historyAccessGranted: Boolean,
    healthInsights: Boolean = false,
): List<String> =
    buildList {
        if (permissions || historyAccessAvailable || historyAccessGranted) add("Permissions")
        if (targets) add("Targets and alerts")
        if (widgets) add("Widgets")
        if (healthInsights) add("Health insights")
        if (tracking) add("Tracking")
        add("Navigation")
    }

fun widgetKeysWithoutData(
    widgets: Map<HealthCategory, List<HealthWidget>>,
    wellnessAvailable: Boolean,
    metricsLoading: Boolean,
    metricsLoadError: String?,
): Set<String> {
    if (metricsLoading || metricsLoadError != null) return emptySet()
    return widgets
        .flatMap { (category, entries) ->
            entries
                .filter { widget ->
                    (category != HealthCategory.Wellness || wellnessAvailable) &&
                        widget.hasPermission &&
                        !widget.hasData &&
                        !widget.isLoading
                }.map { widgetVisibilityKey(category, it) }
        }.toSet()
}

data class SleepDay(
    val label: String,
    val hours: Float,
    val hasRecord: Boolean = hours > 0f,
)

@Composable
fun App(
    widgets: Map<HealthCategory, List<HealthWidget>>,
    permissionsGranted: Map<HealthCategory, Boolean>,
    sleepDays: List<SleepDay>,
    metricsLoading: Boolean = false,
    metricsLoadError: String? = null,
    onRetryMetrics: () -> Unit = {},
    onRequestPermissions: (HealthCategory) -> Unit,
    dailyOverviewsAvailable: Boolean = false,
    autoActivities: List<AutoActivity> = emptyList(),
    healthConnectWorkouts: List<HealthConnectWorkoutSummary> = emptyList(),
    healthConnectPlannedWorkouts: List<HealthConnectPlannedWorkoutSummary> = emptyList(),
    detectedTabRequest: Int = 0,
    medicationTabRequest: Int = 0,
    locationTrackingEnabled: Boolean = false,
    onToggleLocationTracking: (Boolean) -> Unit = {},
    workoutActive: Boolean = false,
    onStartWorkout: () -> Unit = {},
    onEndWorkout: () -> Unit = {},
    onOpenBatterySettings: () -> Unit = {},
    notificationsEnabled: Boolean = true,
    onUpdateAutoActivity: (AutoActivity) -> Unit = {},
    onDeleteAutoActivity: (String) -> Unit = {},
    onSaveAutoActivity: (AutoActivityDraft) -> String? = { null },
    medicationNotebookAvailable: Boolean = false,
    medicationEntries: List<MedicationEntry> = emptyList(),
    medicationScanMessage: String? = null,
    medicationQrPartsPending: Int = 0,
    healthConnectMedicationRecords: List<HealthConnectMedicationSummary> = emptyList(),
    healthConnectMedicationFeatureAvailable: Boolean? = null,
    healthConnectMedicationPermissionGranted: Boolean = false,
    healthConnectMedicationMessage: String? = null,
    healthConnectMedicationLoading: Boolean = false,
    onLoadHealthConnectMedicationRecords: () -> Unit = {},
    onRequestHealthConnectMedicationPermission: () -> Unit = {},
    onScanMedicationNotebook: () -> Unit = {},
    onDeleteMedicationEntry: (String) -> Unit = {},
    onUpdateMedicationEntry: (MedicationEntry) -> Unit = {},
    onRecordMedicationDoseStatus: (MedicationDoseOccurrence, MedicationDoseStatus) -> Boolean = { _, _ -> false },
    onSaveMedicationReminder: (String, MedicationReminderPlan) -> String? = { _, _ -> null },
    medicationReminderNotificationsEnabled: Boolean = false,
    onRequestMedicationNotifications: () -> Unit = {},
    locationTrackingRunning: Boolean = false,
    lastLocationFixLabel: String? = null,
    weatherContextEnabled: Boolean = false,
    onWeatherContextChanged: (Boolean) -> Unit = {},
    weatherSummaries: Map<String, String> = emptyMap(),
    onClearTrackingData: () -> Unit = {},
    healthConnectStatus: HealthConnectStatus = HealthConnectStatus.Available,
    historyAccessAvailable: Boolean = false,
    historyAccessGranted: Boolean = false,
    activityIntensityFeatureAvailable: Boolean = false,
    activityIntensityPermissionGranted: Boolean = false,
    onRequestActivityIntensityPermission: () -> Unit = {},
    wheelchairPushesPermissionGranted: Boolean = false,
    onRequestWheelchairPushesPermission: () -> Unit = {},
    plannedExerciseFeatureAvailable: Boolean? = null,
    plannedExercisePermissionGranted: Boolean = false,
    plannedExerciseReadFailed: Boolean = false,
    onRequestPlannedExercisePermission: () -> Unit = {},
    workoutPowerPermissionGranted: Boolean = false,
    onRequestWorkoutPowerPermission: () -> Unit = {},
    workoutSpeedPermissionGranted: Boolean = false,
    runningCadencePermissionGranted: Boolean = false,
    onRequestWorkoutSeriesPermissions: () -> Unit = {},
    hydrationPermissionGranted: Boolean = false,
    nutritionPermissionGranted: Boolean = false,
    mindfulnessPermissionGranted: Boolean = false,
    mindfulnessFeatureAvailable: Boolean = false,
    onRequestHydrationPermission: () -> Unit = {},
    onRequestNutritionPermission: () -> Unit = {},
    onRequestMindfulnessPermission: () -> Unit = {},
    onRequestHistoryAccess: () -> Unit = {},
    onOpenHealthConnectSettings: (Boolean) -> Unit = {},
    onRequestHealthWidgetPermissions: (HealthCategory, HealthWidget) -> Unit = { _, _ -> },
    historyDays: Int = 14,
    onHistoryDaysChanged: (Int) -> Unit = {},
    journalDays: List<JournalDay> = emptyList(),
    dailyContextEntries: Map<LocalDate, DailyContextEntry> = emptyMap(),
    onSaveDailyContext: (DailyContextEntry) -> Boolean = { false },
    onDeleteDailyContext: (LocalDate) -> Boolean = { false },
    onClearDailyContext: () -> Boolean = { false },
    journalWeekStart: LocalDate = journalWeekStart(LocalDate.now()),
    journalLoading: Boolean = false,
    dailyOverviewDays: List<JournalDay> = emptyList(),
    dailyOverviewLoading: Boolean = false,
    nextAlarmStatus: NextAlarmStatus = NextAlarmStatus.Unavailable,
    onJournalWeekChanged: (LocalDate) -> Unit = {},
    onJournalTabOpened: () -> Unit = {},
    onDailyOverviewOpened: () -> Unit = {},
    onNightOverviewOpened: () -> Unit = {},
    stepTargetSettingsAvailable: Boolean = false,
    widgetVisibilitySettingsAvailable: Boolean = false,
    healthInsightsSettingsAvailable: Boolean = false,
    healthInsightsEnabled: Boolean = false,
    healthInsightNotificationsEnabled: Boolean = false,
    onHealthInsightNotificationsEnabledChanged: (Boolean) -> Unit = {},
    onHealthInsightsEnabledChanged: (Boolean) -> Unit = {},
    heartRateWarningThresholdBpm: Int? = null,
    onHeartRateWarningThresholdChanged: (Int?) -> Unit = {},
    heartRateWarningReading: HeartRateReading? = null,
    permissionSettingsAvailable: Boolean = false,
    trackingSettingsAvailable: Boolean = false,
    locationPermissionGranted: Boolean = false,
    activityRecognitionPermissionGranted: Boolean = false,
    cameraPermissionGranted: Boolean = false,
    onRequestLocationPermission: () -> Unit = {},
    onRequestActivityRecognitionPermission: () -> Unit = {},
    onRequestCameraPermission: () -> Unit = {},
    hiddenWidgetIds: Set<String> = emptySet(),
    onWidgetVisibilityChanged: (Set<String>) -> Unit = {},
    stepTarget: Long? = null,
    stepTargetNotificationsEnabled: Boolean = false,
    stepTargetNotificationBackgroundReadAvailable: Boolean = false,
    stepTargetStepPermissionGranted: Boolean = false,
    stepTargetBackgroundPermissionGranted: Boolean = false,
    stepTargetNotificationNotificationsAllowed: Boolean = true,
    onStepTargetNotificationsChanged: (Boolean) -> Unit = {},
    onRequestStepTargetPermissions: () -> Unit = {},
    onOpenStepTargetNotificationSettings: () -> Unit = {},
    onStepTargetChanged: (Long?) -> Unit = {},
    sleepOpportunityGoalHours: Int? = null,
    onSleepOpportunityGoalHoursChanged: (Int?) -> Unit = {},
    preSleepAppUseEnabled: Boolean = false,
    onPreSleepAppUseEnabledChanged: (Boolean) -> Unit = {},
    wellnessAvailable: Boolean = false,
    wellnessUsageAccessGranted: Boolean = false,
    wellnessNotificationAccessGranted: Boolean = false,
    musicListeningEnabled: Boolean = false,
    onMusicListeningEnabledChanged: (Boolean) -> Unit = {},
    onClearMusicListeningData: () -> Unit = {},
    onRequestUsageAccess: () -> Unit = {},
    onRequestNotificationAccess: () -> Unit = {},
) {
    HealthTheme {
        val selectedChipColors =
            FilterChipDefaults.filterChipColors(
                selectedContainerColor = Gold,
                selectedLabelColor = BlackGold,
                selectedLeadingIconColor = BlackGold,
                selectedTrailingIconColor = BlackGold,
            )
        Column(modifier = Modifier.fillMaxSize().background(BlackGold).padding(16.dp)) {
            Text("healthdroido", color = PrimaryText, style = MaterialTheme.typography.titleLarge)
            when (healthConnectStatus) {
                HealthConnectStatus.Available -> Unit
                HealthConnectStatus.Unavailable ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Health Connect is unavailable. Install or enable it to read health records.",
                            color = PrimaryText,
                            modifier = Modifier.weight(1f),
                        )
                        WhiteTextButton(onClick = { onOpenHealthConnectSettings(false) }) { Text("Install or enable") }
                    }
                HealthConnectStatus.UpdateRequired ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "Update Health Connect to read health records.",
                            color = PrimaryText,
                            modifier = Modifier.weight(1f),
                        )
                        WhiteTextButton(onClick = { onOpenHealthConnectSettings(true) }) { Text("Update") }
                    }
                HealthConnectStatus.AndroidOnly ->
                    Text(
                        "Health Connect is available only on Android.",
                        color = PrimaryText,
                    )
            }
            if (metricsLoading && widgets.values.any { entries -> entries.any { it.hasDisplayableContent() } }) {
                Text(
                    "Showing saved dashboard data while refreshing.",
                    color = SecondaryText,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            metricsLoadError?.let { message ->
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(message, color = PrimaryText, modifier = Modifier.weight(1f))
                    WhiteTextButton(onClick = onRetryMetrics) { Text("Retry") }
                }
            }
            val tabCategories = HealthCategory.entries.filter { wellnessAvailable || it != HealthCategory.Wellness }
            val reviewWidgets =
                collectReviewWidgets(
                    widgets,
                    hiddenWidgetIds,
                    !metricsLoading && metricsLoadError == null,
                    healthInsightsEnabled,
                )
            val reviewTabVisible = healthInsightsEnabled
            val reviewOffset = 1
            val overviewTabCount = if (dailyOverviewsAvailable) 2 else 0
            val categoryOffset = reviewOffset + overviewTabCount
            val morningOverviewTab = reviewOffset
            val nightOverviewTab = morningOverviewTab + 1
            val selectedTab =
                rememberSaveable(detectedTabRequest, medicationTabRequest, wellnessAvailable, overviewTabCount) {
                    mutableIntStateOf(
                        when {
                            medicationTabRequest > 0 -> tabCategories.size + categoryOffset + 2
                            detectedTabRequest > 0 -> tabCategories.size + categoryOffset + 1
                            dailyOverviewsAvailable -> morningOverviewTab
                            else -> categoryOffset
                        },
                    )
                }
            LaunchedEffect(selectedTab.intValue) {
                if (dailyOverviewsAvailable &&
                    selectedTab.intValue in morningOverviewTab..nightOverviewTab
                ) {
                    onDailyOverviewOpened()
                }
                if (dailyOverviewsAvailable && selectedTab.intValue == nightOverviewTab) onNightOverviewOpened()
            }
            val editingActivityId = rememberSaveable { mutableStateOf<String?>(null) }
            val editorType = rememberSaveable { mutableStateOf("Walk") }
            val editorStart = rememberSaveable { mutableStateOf("") }
            val editorEnd = rememberSaveable { mutableStateOf("") }
            val editorDistance = rememberSaveable { mutableStateOf("") }
            val editorContextNote = rememberSaveable { mutableStateOf("") }
            val editorError = rememberSaveable { mutableStateOf<String?>(null) }
            val deletingActivityId = rememberSaveable { mutableStateOf<String?>(null) }
            val activityDetailId = rememberSaveable { mutableStateOf<String?>(null) }
            val workoutDetailId = rememberSaveable { mutableStateOf<String?>(null) }
            val deletingMedicationId = rememberSaveable { mutableStateOf<String?>(null) }
            val editingReminderId = rememberSaveable { mutableStateOf<String?>(null) }
            val reminderStartDate = rememberSaveable { mutableStateOf("") }
            val reminderEndDate = rememberSaveable { mutableStateOf("") }
            val reminderTimes = rememberSaveable { mutableStateOf("") }
            val reminderError = rememberSaveable { mutableStateOf<String?>(null) }
            val clearTrackingDataRequested = rememberSaveable { mutableStateOf(false) }
            val clearMusicListeningDataRequested = rememberSaveable { mutableStateOf(false) }
            val editingDailyContextDate = remember { mutableStateOf<LocalDate?>(null) }
            val deletingDailyContextDate = remember { mutableStateOf<LocalDate?>(null) }
            val dailyContextDeleteError = remember { mutableStateOf<String?>(null) }
            val medicationDoseError = remember { mutableStateOf<String?>(null) }
            val clearDailyContextRequested = rememberSaveable { mutableStateOf(false) }
            val clearDailyContextError = remember { mutableStateOf<String?>(null) }
            val expandedWidgetId = rememberSaveable { mutableStateOf<String?>(null) }
            val showUnrecordedVitals = rememberSaveable { mutableStateOf(false) }
            val showAvailableVitals = rememberSaveable { mutableStateOf(false) }
            val bodySnapshotInfoVisible = rememberSaveable { mutableStateOf(false) }
            val stepTargetInput = rememberSaveable { mutableStateOf(stepTarget?.toString().orEmpty()) }
            val sleepGoalInput = rememberSaveable { mutableStateOf(sleepOpportunityGoalHours?.toString().orEmpty()) }
            val sleepGoalError = rememberSaveable { mutableStateOf<String?>(null) }
            val stepTargetError = rememberSaveable { mutableStateOf<String?>(null) }
            val heartRateWarningThresholdInput =
                rememberSaveable(heartRateWarningThresholdBpm) {
                    mutableStateOf(heartRateWarningThresholdBpm?.toString().orEmpty())
                }
            val heartRateWarningThresholdError = rememberSaveable { mutableStateOf<String?>(null) }
            val heartRateWarningVisible = remember { mutableStateOf(false) }
            LaunchedEffect(heartRateWarningReading, heartRateWarningThresholdBpm) {
                while (heartRateWarningReading != null && heartRateWarningThresholdBpm != null) {
                    heartRateWarningVisible.value =
                        isCurrentHeartRateAboveThreshold(
                            heartRateWarningReading,
                            heartRateWarningThresholdBpm,
                            Instant.now(),
                        )
                    delay(15_000)
                }
                heartRateWarningVisible.value = false
            }
            val manualActivityId = "__manual_activity__"

            fun openActivityEditor(activity: AutoActivity?) {
                editingActivityId.value = activity?.id ?: manualActivityId
                editorType.value = activity?.type ?: "Walk"
                editorStart.value = activity?.startEditText.orEmpty()
                editorEnd.value = activity?.endEditText.orEmpty()
                editorDistance.value = activity?.distanceMeters?.let { "${it / 1000.0}" }.orEmpty()
                editorContextNote.value = activity?.contextNote.orEmpty()
                editorError.value = null
            }

            fun openReminderEditor(entry: MedicationEntry) {
                val plan = entry.reminderPlan
                val today = LocalDate.now().toString()
                editingReminderId.value = entry.id
                reminderStartDate.value = plan?.startDate ?: today
                reminderEndDate.value = plan?.endDate ?: today
                reminderTimes.value = plan?.times?.joinToString(", ").orEmpty()
                reminderError.value = null
            }
            val journalTab = tabCategories.size + categoryOffset
            val activityTab = journalTab + 1
            val medicationTab = activityTab + 1
            val settingsPages =
                availableSettingsPages(
                    permissions = permissionSettingsAvailable,
                    targets = stepTargetSettingsAvailable,
                    widgets = widgetVisibilitySettingsAvailable,
                    tracking = trackingSettingsAvailable,
                    historyAccessAvailable = historyAccessAvailable,
                    historyAccessGranted = historyAccessGranted,
                    healthInsights = healthInsightsSettingsAvailable,
                )
            val settingsPage = rememberSaveable(settingsPages) { mutableStateOf(settingsPages.firstOrNull().orEmpty()) }
            val activeSettingsPage =
                settingsPage.value.takeIf { it in settingsPages } ?: settingsPages.firstOrNull().orEmpty()
            val settingsAvailable = settingsPages.isNotEmpty()
            val settingsTab = medicationTab + if (medicationNotebookAvailable) 1 else 0

            fun openPermissionsPage() {
                if ("Permissions" in settingsPages) {
                    expandedWidgetId.value = null
                    settingsPage.value = "Permissions"
                    selectedTab.intValue = settingsTab
                }
            }
            val moreLandingTab = settingsTab + 1
            val exploratoryComparisonsTab = moreLandingTab + 1
            val categoryTab = { value: HealthCategory ->
                tabCategories.indexOf(value).takeIf { it >= 0 }?.let { categoryOffset + it }
            }
            val activityCategoryTab = categoryTab(HealthCategory.Activity) ?: categoryOffset
            val sleepCategoryTab = categoryTab(HealthCategory.Sleep) ?: categoryOffset
            val vitalsCategoryTab = categoryTab(HealthCategory.Vitals) ?: categoryOffset
            val overviewTabs = if (dailyOverviewsAvailable) morningOverviewTab..nightOverviewTab else IntRange.EMPTY
            val selectedDestination =
                dashboardDestinationForTab(
                    selectedTab.intValue,
                    overviewTabs,
                    activityCategoryTab,
                    sleepCategoryTab,
                    vitalsCategoryTab,
                    activityAliasTab = activityTab,
                )
            val allWidgets = widgets.flatMap { (widgetCategory, entries) -> entries.map { widgetCategory to it } }
            val exploratoryComparisonWidgets =
                allWidgets.filter { (_, widget) ->
                    isExploratoryComparisonWidget(widget.title)
                }
            val moreSections: List<Pair<String, List<Pair<String, Int>>>> =
                buildList {
                    add(
                        "Log & Records" to
                            buildList {
                                add("Journal" to journalTab)
                                if (medicationNotebookAvailable) add("お薬手帳 · Medication" to medicationTab)
                            },
                    )
                    add(
                        "Body & Context" to
                            buildList {
                                categoryTab(HealthCategory.Body)?.let { add("Body" to it) }
                                categoryTab(HealthCategory.Wellness)?.let { add("Wellness" to it) }
                                categoryTab(HealthCategory.Weather)?.let { add("Weather" to it) }
                            },
                    )
                    add(
                        "Insights & System" to
                            buildList {
                                if (exploratoryComparisonWidgets.isNotEmpty()) {
                                    add(
                                        "Exploratory Comparisons" to exploratoryComparisonsTab,
                                    )
                                }
                                if (reviewTabVisible) add("For review" to 0)
                                if (settingsAvailable) add("Settings" to settingsTab)
                            },
                    )
                }
            val moreDestinations = moreSections.flatMap { it.second }
            val dashboardDestinations =
                buildList {
                    if (dailyOverviewsAvailable) add("Overview" to morningOverviewTab)
                    add("Activity" to activityCategoryTab)
                    add("Sleep" to sleepCategoryTab)
                    add("Vitals" to vitalsCategoryTab)
                }
            val allDestinations = dashboardDestinations + moreDestinations
            val footerSelection = rememberSaveable { mutableStateOf("") }
            val defaultFooterIds = listOf("Overview", "Activity", "Sleep", "Vitals")
            val selectedFooterNames =
                (footerSelection.value.takeIf { it.isNotEmpty() }?.split("|") ?: defaultFooterIds)
                    .filter { name -> allDestinations.any { it.first == name } }
                    .distinct()
            val selectedDestinationIsPinned =
                when (selectedDestination) {
                    DashboardDestination.Overview -> "Overview" in selectedFooterNames
                    DashboardDestination.Activity -> "Activity" in selectedFooterNames
                    DashboardDestination.Sleep -> "Sleep" in selectedFooterNames
                    DashboardDestination.Vitals -> "Vitals" in selectedFooterNames
                    DashboardDestination.More -> true
                }
            val moreNavigationSelected =
                moreNavigationShouldBeSelected(
                    selectedDestination,
                    selectedDestinationIsPinned,
                )
            val footerDestinations =
                selectedFooterNames.mapNotNull { name ->
                    allDestinations.firstOrNull {
                        it.first ==
                            name
                    }
                }
            val unpinnedDashboardDestinations = dashboardDestinations.filterNot { it.first in selectedFooterNames }
            val displayedMoreSections =
                if (unpinnedDashboardDestinations.isEmpty()) {
                    moreSections
                } else {
                    moreSections + ("Dashboard pages" to unpinnedDashboardDestinations)
                }
            val category = tabCategories.getOrNull(selectedTab.intValue - categoryOffset)
            val currentWidgets = category?.let { widgets[it] }.orEmpty()
            val categoryWidgets =
                when {
                    category == HealthCategory.Wellness || category == HealthCategory.Weather -> currentWidgets
                    metricsLoading && currentWidgets.isEmpty() ->
                        category?.loadingWidgetTitles().orEmpty().map {
                            HealthWidget(it, null, null, true, isLoading = true)
                        }
                    metricsLoading -> currentWidgets
                    else -> currentWidgets
                }
            val displayedWidgets =
                categoryWidgets.filterNot { widget ->
                    category?.let { widgetVisibilityKey(it, widget) in hiddenWidgetIds } == true
                }
            val isWidgetLoading: (HealthWidget) -> Boolean = { widget ->
                widget.isLoading ||
                    (metricsLoading && category != HealthCategory.Weather && !widget.hasDisplayableContent())
            }
            val unrecordedVitals =
                displayedWidgets.filter {
                    !isEpisodicVitalTitle(it.title) && it.hasPermission && !it.hasData && !isWidgetLoading(it)
                }
            val availableVitals =
                displayedWidgets.filter {
                    isEpisodicVitalTitle(it.title) &&
                        shouldCollapseEpisodicVital(it.hasPermission, it.hasData, isWidgetLoading(it))
                }
            val visibleWidgets =
                displayedWidgets.filterNot { widget ->
                    if (category != HealthCategory.Vitals) {
                        false
                    } else if (isEpisodicVitalTitle(widget.title)) {
                        shouldCollapseEpisodicVital(widget.hasPermission, widget.hasData, isWidgetLoading(widget)) &&
                            !showAvailableVitals.value
                    } else {
                        widget.hasPermission &&
                            !widget.hasData &&
                            !isWidgetLoading(widget) &&
                            !showUnrecordedVitals.value
                    }
                }
            val primaryWidgets = visibleWidgets.filterNot { isExploratoryComparisonWidget(it.title) }
            val bodySnapshotWidgets =
                if (category == HealthCategory.Body) {
                    displayedWidgets.filter {
                        isBodySnapshotMetricTitle(it.title)
                    }
                } else {
                    emptyList()
                }
            val bodyGridWidgets = primaryWidgets.filterNot { isBodySnapshotMetricTitle(it.title) }
            val primaryWidgetGroups: List<Pair<String?, List<HealthWidget>>> =
                when (category) {
                    HealthCategory.Vitals ->
                        listOf(
                            "Overnight & Autonomic" to
                                primaryWidgets
                                    .filter {
                                        vitalBandForTitle(it.title) == VitalBand.OVERNIGHT_AUTONOMIC
                                    }.sortedBy { vitalWidgetOrder(it.title) },
                            "Cardiorespiratory" to
                                primaryWidgets
                                    .filter {
                                        vitalBandForTitle(it.title) == VitalBand.CARDIORESPIRATORY
                                    }.sortedBy { vitalWidgetOrder(it.title) },
                            "Episodic & Targeted Measurements" to
                                primaryWidgets
                                    .filter {
                                        vitalBandForTitle(it.title) == VitalBand.EPISODIC_TARGETED
                                    }.sortedBy { vitalWidgetOrder(it.title) },
                        )
                    HealthCategory.Body ->
                        listOf(
                            "Active trends" to bodyGridWidgets.sortedBy { bodyTrendWidgetOrder(it.title) },
                        )
                    else -> listOf(null to primaryWidgets)
                }
            val hasDisplayedPrimaryWidgets = displayedWidgets.any { !isExploratoryComparisonWidget(it.title) }
            val visibleExploratoryComparisons =
                exploratoryComparisonWidgets.filterNot { (widgetCategory, widget) ->
                    widgetVisibilityKey(widgetCategory, widget) in hiddenWidgetIds
                }
            if (healthConnectStatus == HealthConnectStatus.Available &&
                category != null &&
                category != HealthCategory.Body &&
                category != HealthCategory.Wellness &&
                category != HealthCategory.Weather
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(7, 14, 30).forEach { days ->
                        FilterChip(
                            selected = historyDays == days,
                            onClick = { onHistoryDaysChanged(days) },
                            label = { Text("${days}d") },
                            colors = selectedChipColors,
                        )
                    }
                }
                Text(
                    "History range: $historyDays days. Hourly charts always show 24 hours.",
                    color = SecondaryText,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            if (!metricsLoading &&
                healthConnectStatus == HealthConnectStatus.Available &&
                category != null &&
                category != HealthCategory.Body &&
                category != HealthCategory.Wellness &&
                category != HealthCategory.Weather &&
                permissionsGranted[category] != true
            ) {
                HealthCategoryPermissionControl(
                    category = category,
                    allowed = permissionsGranted[category] == true,
                    onRequest = { onRequestPermissions(category) },
                    presentation = HealthCategoryPermissionPresentation.DashboardButton,
                )
            }
            if (category == HealthCategory.Wellness) {
                Text("Manage media tracking in Settings → Permissions.", color = SecondaryText)
                WhiteTextButton(
                    onClick = { clearMusicListeningDataRequested.value = true },
                ) { Text("Clear listening history") }
                if (!wellnessUsageAccessGranted || !wellnessNotificationAccessGranted) {
                    Text("Manage optional Wellness access in Settings → Permissions.", color = SecondaryText)
                }
            }
            if (heartRateWarningVisible.value &&
                heartRateWarningReading != null &&
                heartRateWarningThresholdBpm != null
            ) {
                Card(
                    Modifier.fillMaxWidth().padding(top = 8.dp).clickable { selectedTab.intValue = vitalsCategoryTab },
                    colors = CardDefaults.cardColors(containerColor = CardGold),
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            "Heart rate above your threshold",
                            color = Gold,
                            style = MaterialTheme.typography.titleSmall,
                        )
                        Text(
                            "Recent Health Connect reading: ${heartRateWarningReading.beatsPerMinute} bpm; " +
                                "your set threshold is $heartRateWarningThresholdBpm bpm. This is a reading alert, not a diagnosis.",
                            color = SecondaryText,
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Text("Open Vitals", color = PrimaryText, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
            if (reviewWidgets.isNotEmpty() && selectedTab.intValue != 0) {
                Card(
                    Modifier.fillMaxWidth().padding(top = 8.dp).clickable { selectedTab.intValue = 0 },
                    colors = CardDefaults.cardColors(containerColor = CardGold),
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            "Unusual changes in your health trends",
                            color = Gold,
                            style = MaterialTheme.typography.titleSmall,
                        )
                        val findingLabel =
                            if (reviewWidgets.size == 1) {
                                "personal-pattern finding"
                            } else {
                                "personal-pattern findings"
                            }
                        Text(
                            "${reviewWidgets.size} $findingLabel " +
                                "in recent recorded health data; not a diagnosis.",
                            color = SecondaryText,
                            style = MaterialTheme.typography.bodySmall,
                        )
                        Text("Open For review", color = PrimaryText, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
            if (selectedDestination == DashboardDestination.More && selectedTab.intValue != moreLandingTab) {
                WhiteTextButton(onClick = { selectedTab.intValue = moreLandingTab }) { Text("← More") }
            } else if (selectedTab.intValue == activityTab) {
                WhiteTextButton(onClick = { selectedTab.intValue = activityCategoryTab }) { Text("← Activity metrics") }
            }
            SwipeableTabPage(
                selectedTabIndex = selectedTab.intValue,
                lastTabIndex = moreLandingTab,
                swipeEnabled = false,
                onSelectedTabChange = {
                    selectedTab.intValue = it
                    if (it == journalTab) onJournalTabOpened()
                },
                modifier = Modifier.weight(1f).fillMaxWidth(),
            ) {
                if (reviewTabVisible && selectedTab.intValue == 0) {
                    Column(Modifier.fillMaxSize().padding(top = 12.dp)) {
                        Text("For review", color = PrimaryText, style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Informational patterns in recent recorded data, not diagnoses or medical advice. " +
                                "Missing or incomplete data is not flagged.",
                            color = SecondaryText,
                            style = MaterialTheme.typography.bodySmall,
                        )
                        LazyColumn(Modifier.weight(1f)) {
                            if (reviewWidgets.isEmpty()) {
                                item(key = "review-empty") {
                                    Text(
                                        "No eligible personal-pattern findings are available right now.",
                                        color = SecondaryText,
                                        modifier = Modifier.padding(12.dp),
                                    )
                                }
                            }
                            items(reviewWidgets, key = { widgetVisibilityKey(it.category, it.widget) }) { finding ->
                                val widgetId = widgetVisibilityKey(finding.category, finding.widget)
                                Card(
                                    Modifier.fillMaxWidth().padding(vertical = 4.dp).clickable {
                                        expandedWidgetId.value =
                                            widgetId
                                    },
                                    colors = CardDefaults.cardColors(containerColor = CardGold),
                                ) {
                                    Column(Modifier.padding(12.dp)) {
                                        WidgetCardHeader("${finding.category.title} · ${finding.widget.title}") {
                                            expandedWidgetId.value = widgetId
                                        }
                                        Box(
                                            Modifier.fillMaxWidth().height(64.dp),
                                            contentAlignment = Alignment.Center,
                                        ) {
                                            Text(
                                                finding.widget.value ?: "No data",
                                                color = Gold,
                                                style = MaterialTheme.typography.headlineSmall,
                                            )
                                        }
                                        Text(
                                            finding.reason,
                                            color = SecondaryText,
                                            style = MaterialTheme.typography.bodySmall,
                                        )
                                        Row {
                                            WhiteTextButton(onClick = {
                                                selectedTab.intValue =
                                                    tabCategories.indexOf(finding.category) + categoryOffset
                                            }) { Text("Open ${finding.category.title}") }
                                            WhiteTextButton(
                                                onClick = { expandedWidgetId.value = widgetId },
                                            ) { Text("Details") }
                                        }
                                        if (finding.widget.title == "Overnight vital trends") {
                                            WhiteTextButton(onClick = {
                                                selectedTab.intValue = journalTab
                                                onJournalTabOpened()
                                            }) { Text("Journal check-in") }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else if (dailyOverviewsAvailable && selectedTab.intValue in morningOverviewTab..nightOverviewTab) {
                    val period =
                        if (selectedTab.intValue ==
                            morningOverviewTab
                        ) {
                            DailyOverviewPeriod.Morning
                        } else {
                            DailyOverviewPeriod.Tonight
                        }
                    val today = LocalDate.now()
                    val zone = ZoneId.systemDefault()
                    val sections = dailyOverviewSections(widgets, period, hiddenWidgetIds)
                    val isMorning = period == DailyOverviewPeriod.Morning
                    val nowMillis = remember { mutableLongStateOf(System.currentTimeMillis()) }
                    LaunchedEffect(period) {
                        if (period == DailyOverviewPeriod.Tonight) {
                            while (true) {
                                nowMillis.longValue = System.currentTimeMillis()
                                delay(60_000)
                            }
                        }
                    }
                    val reportLines =
                        (
                            if (isMorning) {
                                journalOvernightLines(dailyOverviewDays, today.minusDays(1), zone)
                            } else {
                                journalVitalLines(dailyOverviewDays, today)
                            }
                        ).filter { line ->
                            journalDetailWidget(allWidgets, line)?.let {
                                widgetVisibilityKey(it.first, it.second) !in
                                    hiddenWidgetIds
                            } ==
                                true
                        }
                    val todayDoseLines =
                        dailyOverviewDays
                            .firstOrNull { it.date == today }
                            ?.lines
                            .orEmpty()
                            .filter { it.medicationDose != null }
                    val todayActivities =
                        autoActivities.filter {
                            timestampFallsOnLocalDate(
                                it.startMillis,
                                today,
                                zone,
                            )
                        }
                    val todayWorkouts =
                        healthConnectWorkouts.filter {
                            timestampFallsOnLocalDate(
                                it.startTimeMillis,
                                today,
                                zone,
                            )
                        }
                    val workoutWidget =
                        widgets[HealthCategory.Activity].orEmpty().firstOrNull {
                            it.title ==
                                "Recent workouts"
                        }
                    Column(Modifier.fillMaxSize().padding(top = 12.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = period == DailyOverviewPeriod.Morning,
                                onClick = { selectedTab.intValue = morningOverviewTab },
                                label = { Text("Morning") },
                                colors = selectedChipColors,
                            )
                            FilterChip(
                                selected = period == DailyOverviewPeriod.Tonight,
                                onClick = { selectedTab.intValue = nightOverviewTab },
                                label = { Text("Tonight") },
                                colors = selectedChipColors,
                            )
                        }
                        Text(
                            "${if (period == DailyOverviewPeriod.Morning) "Morning" else "Tonight"} overview · " +
                                today.format(DateTimeFormatter.ofPattern("EEE, MMM d")),
                            color = PrimaryText,
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            if (period ==
                                DailyOverviewPeriod.Morning
                            ) {
                                "Last night's sleep and overnight readings, plus weather sampled " +
                                    "in the last 24 hours. This is context, not a medical assessment."
                            } else {
                                "Today's snapshot; readings and totals depend on source sync and permissions. " +
                                    "Activity sources stay separate. " +
                                    "Reminder schedules do not confirm alert delivery or dose-taking. " +
                                    "This is not a medical assessment."
                            },
                            color = SecondaryText,
                            style = MaterialTheme.typography.bodySmall,
                        )
                        if (isMorning) {
                            WhiteTextButton(onClick = {
                                val today = LocalDate.now()
                                onJournalWeekChanged(journalWeekStart(today))
                                selectedTab.intValue = journalTab
                                onJournalTabOpened()
                                editingDailyContextDate.value = today
                            }) { Text("Journal check-in") }
                        }
                        LazyColumn(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (period == DailyOverviewPeriod.Tonight) {
                                if (workoutActive) {
                                    item(key = "tonight-active-workout") {
                                        Card(
                                            Modifier.fillMaxWidth(),
                                            colors = CardDefaults.cardColors(containerColor = CardGold),
                                        ) {
                                            Row(
                                                Modifier.fillMaxWidth().padding(12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                            ) {
                                                Text(
                                                    "Workout recording is active",
                                                    color = PrimaryText,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    maxLines = 2,
                                                    modifier = Modifier.weight(1f),
                                                )
                                                WhiteTextButton(onClick = onEndWorkout) { Text("End") }
                                            }
                                        }
                                    }
                                }
                                item(key = "tonight-next-alarm") {
                                    Card(
                                        Modifier.fillMaxWidth(),
                                        colors = CardDefaults.cardColors(containerColor = CardGold),
                                    ) {
                                        Column(
                                            Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Text(
                                                "Time until next reported alarm",
                                                color = PrimaryText,
                                                style = MaterialTheme.typography.titleSmall,
                                            )
                                            Text(
                                                when (val alarm = nextAlarmStatus) {
                                                    NextAlarmStatus.Loading ->
                                                        "Checking Android for an upcoming alarm…"
                                                    NextAlarmStatus.Unavailable ->
                                                        "The next alarm could not be checked."
                                                    NextAlarmStatus.NoneReported ->
                                                        "No upcoming alarm-clock event reported."
                                                    is NextAlarmStatus.Reported ->
                                                        formatNextAlarmCountdown(
                                                            alarm.triggerAtMillis,
                                                            nowMillis.longValue,
                                                        )
                                                            ?: "No upcoming alarm-clock event reported."
                                                },
                                                color = Gold,
                                                style = MaterialTheme.typography.titleMedium,
                                            )
                                            Text(
                                                "This is a time window, not a sleep prediction. Android may not " +
                                                    "report every app’s alarm or whether one will sound.",
                                                color = SecondaryText,
                                                style = MaterialTheme.typography.bodySmall,
                                            )
                                        }
                                    }
                                }
                            }
                            sections.forEach { section ->
                                item(key = "morning-${section.title}") {
                                    Text(
                                        section.title,
                                        color = Gold,
                                        style = MaterialTheme.typography.titleMedium,
                                        modifier = Modifier.padding(top = 8.dp),
                                    )
                                }
                                if (section.widgets.isEmpty()) {
                                    item(key = "morning-empty-${section.title}") {
                                        if (metricsLoading) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                CircularProgressIndicator(
                                                    Modifier.size(18.dp),
                                                    color = Gold,
                                                    strokeWidth = 2.dp,
                                                )
                                                Text(
                                                    "Loading…",
                                                    color = SecondaryText,
                                                    modifier = Modifier.padding(start = 8.dp),
                                                )
                                            }
                                        } else {
                                            Text("No visible data for this section.", color = SecondaryText)
                                        }
                                    }
                                }
                                section.widgets.forEach { (widgetCategory, widget) ->
                                    item(key = "morning-${widgetVisibilityKey(widgetCategory, widget)}") {
                                        Card(
                                            Modifier
                                                .fillMaxWidth()
                                                .height(
                                                    if (widget.meter !=
                                                        null
                                                    ) {
                                                        180.dp
                                                    } else {
                                                        112.dp
                                                    },
                                                ).clickable {
                                                    expandedWidgetId.value = widgetVisibilityKey(widgetCategory, widget)
                                                },
                                            colors = CardDefaults.cardColors(containerColor = CardGold),
                                        ) {
                                            Column(Modifier.fillMaxSize().padding(12.dp)) {
                                                WidgetCardHeader(widget.title) {
                                                    expandedWidgetId.value = widgetVisibilityKey(widgetCategory, widget)
                                                }
                                                Box(
                                                    Modifier.fillMaxWidth().weight(1f),
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    if (metricsLoading &&
                                                        widgetCategory !in
                                                        setOf(HealthCategory.Weather, HealthCategory.Wellness) &&
                                                        !widget.hasDisplayableContent()
                                                    ) {
                                                        CircularProgressIndicator(
                                                            Modifier.size(20.dp),
                                                            color = Gold,
                                                            strokeWidth = 2.dp,
                                                        )
                                                    } else if (!widget.hasData) {
                                                        MetricEmptyState(
                                                            category = widgetCategory,
                                                            widget = widget,
                                                            healthConnectStatus = healthConnectStatus,
                                                            historyAccessAvailable = historyAccessAvailable,
                                                            historyAccessGranted = historyAccessGranted,
                                                            permissionSettingsAvailable = permissionSettingsAvailable,
                                                            onRequestHistoryAccess = onRequestHistoryAccess,
                                                            onOpenHealthConnectSettings = onOpenHealthConnectSettings,
                                                            onRequestWidgetPermission =
                                                            onRequestHealthWidgetPermissions,
                                                            onOpenPermissions = ::openPermissionsPage,
                                                        )
                                                    } else if (widget.meter != null) {
                                                        WidgetMeterDisplay(
                                                            widget.meter,
                                                            "${widget.title}: ${widget.value ?: "No data"}",
                                                            widget.value,
                                                            Modifier.fillMaxHeight().aspectRatio(1f),
                                                        )
                                                    } else {
                                                        Text(
                                                            widget.value ?: "No recorded value",
                                                            color = Gold,
                                                            style = MaterialTheme.typography.titleLarge,
                                                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                            item(
                                key = if (isMorning) "morning-overnight-readings-header" else "tonight-readings-header",
                            ) {
                                Text(
                                    if (isMorning) "Last night's readings" else "Today's readings",
                                    color = Gold,
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.padding(top = 8.dp),
                                )
                            }
                            when {
                                dailyOverviewLoading ->
                                    item(key = "overview-readings-loading") {
                                        CircularProgressIndicator(
                                            Modifier.size(20.dp),
                                            color = Gold,
                                            strokeWidth = 2.dp,
                                        )
                                    }
                                permissionsGranted[HealthCategory.Vitals] != true ->
                                    item(key = "overview-readings-permission") {
                                        Text(
                                            "Allow Health Connect vital-sign access to show hourly readings.",
                                            color = SecondaryText,
                                        )
                                    }
                                reportLines.isEmpty() ->
                                    item(key = "overview-readings-empty") {
                                        Text(
                                            if (isMorning) {
                                                "No overnight hourly readings recorded for last night."
                                            } else {
                                                "No hourly vital readings recorded today."
                                            },
                                            color = SecondaryText,
                                        )
                                    }
                                else ->
                                    items(reportLines, key = { "overview-vitals-${it.widgetTitle}" }) { line ->
                                        val target = journalDetailWidget(allWidgets, line)
                                        Card(
                                            Modifier.fillMaxWidth().clickable {
                                                target?.let {
                                                    expandedWidgetId.value =
                                                        widgetVisibilityKey(it.first, it.second)
                                                }
                                            },
                                            colors = CardDefaults.cardColors(containerColor = CardGold),
                                        ) {
                                            Column(
                                                Modifier.padding(12.dp),
                                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                Text(
                                                    line.widgetTitle.orEmpty(),
                                                    color = PrimaryText,
                                                    style = MaterialTheme.typography.titleSmall,
                                                )
                                                val hourlyTitle =
                                                    if (isMorning) {
                                                        "Hourly overnight readings"
                                                    } else {
                                                        "Hourly readings today"
                                                    }
                                                Text(
                                                    "$hourlyTitle · " +
                                                        "${line.sparkline.count { it != null }} recorded hours",
                                                    color = SecondaryText,
                                                    style = MaterialTheme.typography.bodySmall,
                                                )
                                                JournalSparkline(line.text, line.sparkline)
                                            }
                                        }
                                    }
                            }
                            if (period == DailyOverviewPeriod.Tonight) {
                                item(key = "night-medication-header") {
                                    Text(
                                        "Today's medication reminders",
                                        color = Gold,
                                        style = MaterialTheme.typography.titleMedium,
                                    )
                                    Text(
                                        "Schedules are user-entered; alert delivery never sets dose status.",
                                        color = SecondaryText,
                                    )
                                }
                                if (dailyOverviewLoading) {
                                    item(key = "night-medication-loading") {
                                        CircularProgressIndicator(
                                            Modifier.size(20.dp),
                                            color = Gold,
                                            strokeWidth = 2.dp,
                                        )
                                    }
                                } else if (todayDoseLines.isEmpty()) {
                                    item(key = "night-medication-empty") {
                                        Text(
                                            "No scheduled reminders or user-recorded dose statuses today.",
                                            color = SecondaryText,
                                        )
                                    }
                                } else {
                                    items(
                                        todayDoseLines,
                                        key = {
                                            "night-dose-${it.medicationDose?.medicationId}-${it.medicationDose?.time}"
                                        },
                                    ) { line ->
                                        Text(line.text, color = PrimaryText)
                                    }
                                }
                                item(key = "night-todays-exercise-header") {
                                    Text(
                                        "Today's workouts and activities",
                                        color = Gold,
                                        style = MaterialTheme.typography.titleMedium,
                                        modifier = Modifier.padding(top = 8.dp),
                                    )
                                }
                                item(key = "night-health-connect-workouts-header") {
                                    Text(
                                        "Health Connect workouts",
                                        color = PrimaryText,
                                        style = MaterialTheme.typography.titleSmall,
                                    )
                                }
                                if (todayWorkouts.isEmpty()) {
                                    item(key = "night-health-connect-workouts-empty") {
                                        Text(
                                            if (workoutWidget?.hasPermission ==
                                                true
                                            ) {
                                                "No Health Connect workouts recorded today."
                                            } else {
                                                "Health Connect workout access is not granted."
                                            },
                                            color = SecondaryText,
                                        )
                                    }
                                }
                                items(todayWorkouts, key = { "night-workout-${it.id}" }) { workout ->
                                    Card(
                                        Modifier.fillMaxWidth().clickable { workoutDetailId.value = workout.id },
                                        colors = CardDefaults.cardColors(containerColor = CardGold),
                                    ) {
                                        Column(
                                            Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Text(
                                                workout.title?.let {
                                                    "${workout.type} · $it"
                                                } ?: workout.type,
                                                color = PrimaryText,
                                                style = MaterialTheme.typography.titleSmall,
                                            )
                                            Text(
                                                "${workout.startLabel} · ${formatDurationMinutes(
                                                    workout.durationMinutes,
                                                )} · Health Connect · ${workout.source}",
                                                color = SecondaryText,
                                                style = MaterialTheme.typography.bodySmall,
                                            )
                                        }
                                    }
                                }
                                item(key = "night-local-activities-header") {
                                    Text(
                                        "On-device activities",
                                        color = PrimaryText,
                                        style = MaterialTheme.typography.titleSmall,
                                    )
                                }
                                if (todayActivities.isEmpty()) {
                                    item(
                                        key = "night-local-activities-empty",
                                    ) { Text("No on-device activities recorded today.", color = SecondaryText) }
                                }
                                items(todayActivities, key = { "night-activity-${it.id}" }) { activity ->
                                    Card(
                                        Modifier.fillMaxWidth().clickable { activityDetailId.value = activity.id },
                                        colors = CardDefaults.cardColors(containerColor = CardGold),
                                    ) {
                                        Column(
                                            Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Text(
                                                "${activity.type}${if (activity.isManual) " · Manual" else " · Detected"}",
                                                color = PrimaryText,
                                                style = MaterialTheme.typography.titleSmall,
                                            )
                                            Text(
                                                "${activity.startLabel} · ${formatDurationSeconds(
                                                    (activity.endMillis - activity.startMillis) / 1000,
                                                )} · ${(activity.distanceMeters / 100.0).roundToInt() / 10.0} km · ${activity.status.label}",
                                                color = SecondaryText,
                                                style = MaterialTheme.typography.bodySmall,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else if (selectedTab.intValue == journalTab) {
                    val currentWeekStart = journalWeekStart(LocalDate.now())
                    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp)) {
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            WhiteTextButton(
                                onClick = { onJournalWeekChanged(journalWeekStart.minusWeeks(1)) },
                            ) { Text("Older week") }
                            Text(
                                "${journalWeekStart.format(
                                    DateTimeFormatter.ofPattern("MMM d"),
                                )} – ${journalWeekStart.plusDays(
                                    6,
                                ).format(DateTimeFormatter.ofPattern("MMM d, yyyy"))}",
                                color = PrimaryText,
                                style = MaterialTheme.typography.titleSmall,
                            )
                            WhiteTextButton(
                                onClick = { onJournalWeekChanged(journalWeekStart.plusWeeks(1)) },
                                enabled =
                                    journalWeekStart < currentWeekStart,
                            ) { Text("Newer") }
                        }
                        Row(
                            Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "Optional context · stored on this device",
                                color = SecondaryText,
                                style = MaterialTheme.typography.bodySmall,
                            )
                            WhiteTextButton(onClick = {
                                clearDailyContextError.value = null
                                clearDailyContextRequested.value = true
                            }) { Text("Clear all context") }
                        }
                        Text(
                            "Reminder schedules do not show whether an alert arrived or a dose was taken.",
                            color = SecondaryText,
                            style = MaterialTheme.typography.bodySmall,
                        )
                        medicationDoseError.value?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                        if (journalLoading || metricsLoading) {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                CircularProgressIndicator(Modifier.size(20.dp), color = Gold, strokeWidth = 2.dp)
                                Text(
                                    "Loading journal…",
                                    color = SecondaryText,
                                    modifier = Modifier.padding(start = 8.dp),
                                )
                            }
                        }
                        androidx.compose.runtime.key(journalWeekStart) {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(journalDays, key = { it.date.toString() }) { day ->
                                    val futureJournalDate = isFutureJournalDate(day.date, LocalDate.now())
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = CardGold),
                                        modifier = Modifier.fillMaxWidth().alpha(if (futureJournalDate) 0.45f else 1f),
                                    ) {
                                        Column(
                                            Modifier.padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Text(
                                                day.date.format(DateTimeFormatter.ofPattern("EEEE - d MMMM yyyy")),
                                                color = Gold,
                                                style = MaterialTheme.typography.titleMedium,
                                            )
                                            val contextEntry = dailyContextEntries[day.date]
                                            Text(
                                                "Daily check-in",
                                                color = Gold,
                                                style = MaterialTheme.typography.titleSmall,
                                            )
                                            if (contextEntry == null) {
                                                Text(
                                                    "No context recorded; this is unknown, not a No response.",
                                                    color = SecondaryText,
                                                    style = MaterialTheme.typography.bodySmall,
                                                )
                                                if (!futureJournalDate) {
                                                    WhiteTextButton(
                                                        onClick = { editingDailyContextDate.value = day.date },
                                                    ) { Text("Add context") }
                                                }
                                            } else {
                                                dailyContextSummary(contextEntry).forEach { summary ->
                                                    Text(
                                                        summary,
                                                        color = SecondaryText,
                                                        style = MaterialTheme.typography.bodySmall,
                                                    )
                                                }
                                                Row {
                                                    WhiteTextButton(
                                                        onClick = { editingDailyContextDate.value = day.date },
                                                    ) { Text("Edit") }
                                                    WhiteTextButton(onClick = {
                                                        dailyContextDeleteError.value = null
                                                        deletingDailyContextDate.value = day.date
                                                    }) { Text("Delete") }
                                                }
                                            }
                                            if (day.lines.any { it.medicationDose != null }) {
                                                Text(
                                                    "Medication schedule",
                                                    color = Gold,
                                                    style = MaterialTheme.typography.titleSmall,
                                                )
                                                day.lines.forEach { line ->
                                                    val occurrence = line.medicationDose ?: return@forEach
                                                    Column {
                                                        JournalLineSummary(
                                                            line,
                                                            journalDetailWidget(allWidgets, line),
                                                        ) { target ->
                                                            expandedWidgetId.value =
                                                                widgetVisibilityKey(target.first, target.second)
                                                        }
                                                        if (!futureJournalDate) {
                                                            Row(
                                                                Modifier.horizontalScroll(rememberScrollState()),
                                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                            ) {
                                                                MedicationDoseStatus.entries.forEach { status ->
                                                                    FilterChip(
                                                                        selected =
                                                                            occurrence.recorded &&
                                                                                status == occurrence.status,
                                                                        onClick = {
                                                                            medicationDoseError.value =
                                                                                if (
                                                                                    onRecordMedicationDoseStatus(
                                                                                        occurrence,
                                                                                        status,
                                                                                    )
                                                                                ) {
                                                                                    null
                                                                                } else {
                                                                                    "Dose status could not be saved."
                                                                                }
                                                                        },
                                                                        label = { Text(status.label) },
                                                                        colors = selectedChipColors,
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                            if (day.lines.any { it.medicationDose == null }) {
                                                Text(
                                                    "Recorded day summary",
                                                    color = Gold,
                                                    style = MaterialTheme.typography.titleSmall,
                                                )
                                                day.lines.forEach { line ->
                                                    if (line.medicationDose == null) {
                                                        JournalLineSummary(
                                                            line,
                                                            journalDetailWidget(allWidgets, line),
                                                        ) { target ->
                                                            expandedWidgetId.value =
                                                                widgetVisibilityKey(target.first, target.second)
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else if (selectedTab.intValue == activityTab) {
                    Column(Modifier.fillMaxSize().padding(top = 12.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = false,
                                onClick = { selectedTab.intValue = activityCategoryTab },
                                label = { Text("Metrics") },
                                colors = selectedChipColors,
                            )
                            FilterChip(
                                selected = true,
                                onClick = { selectedTab.intValue = activityTab },
                                label = { Text("Workouts & activities") },
                                colors = selectedChipColors,
                            )
                        }
                        Text("Workouts & activities", color = PrimaryText, style = MaterialTheme.typography.titleMedium)
                        if (trackingSettingsAvailable) {
                            GoldButton(
                                onClick = { openActivityEditor(null) },
                                modifier = Modifier.fillMaxWidth(),
                                colors =
                                    ButtonDefaults.buttonColors(
                                        containerColor = ButtonGold,
                                        contentColor = BlackGold,
                                    ),
                            ) {
                                Text("Log activity manually")
                            }
                        }
                        if (autoActivities.isEmpty() && healthConnectWorkouts.isEmpty()) {
                            Text(
                                if (widgets[HealthCategory.Activity].orEmpty().any {
                                        it.title == "Recent workouts" &&
                                            it.hasPermission
                                    }
                                ) {
                                    "No local activities or Health Connect workouts in this range."
                                } else {
                                    "No local activities yet. Allow Health Connect activity access in " +
                                        "Settings → Permissions to show imported workouts."
                                },
                                color = SecondaryText,
                            )
                        } else {
                            LazyColumn(Modifier.weight(1f)) {
                                if (autoActivities.isEmpty()) {
                                    item { Text("No locally detected activities", color = SecondaryText) }
                                } else {
                                    item(key = "local-activities-header") {
                                        Text(
                                            "On-device activities",
                                            color = PrimaryText,
                                            style = MaterialTheme.typography.titleSmall,
                                        )
                                    }
                                }
                                items(autoActivities, key = { "local-${it.id}" }) { activity ->
                                    Card(
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                        colors = CardDefaults.cardColors(containerColor = CardGold),
                                    ) {
                                        Column(Modifier.padding(12.dp)) {
                                            Text(
                                                activity.type,
                                                color = PrimaryText,
                                                style = MaterialTheme.typography.titleMedium,
                                            )
                                            Text(
                                                "${activity.status.label}${if (activity.isManual) " · Manual" else ""}",
                                                color = SecondaryText,
                                                style = MaterialTheme.typography.labelSmall,
                                            )
                                            Text("${activity.startLabel} – ${activity.endLabel}", color = SecondaryText)
                                            Text(
                                                "${(activity.distanceMeters / 100.0).roundToInt() / 10.0} km · ${(activity.endMillis - activity.startMillis) / 60_000} min",
                                            )
                                            Text(
                                                activity.elevationGainMeters?.let {
                                                    "Estimated ascent: ${it.roundToInt()} m"
                                                }
                                                    ?: "Elevation unavailable",
                                                color = SecondaryText,
                                            )
                                            activity.contextNote.takeIf { it.isNotBlank() }?.let {
                                                Text(
                                                    "Note: $it",
                                                    color = SecondaryText,
                                                    style = MaterialTheme.typography.bodySmall,
                                                )
                                            }
                                            weatherSummaries[activity.id]?.let {
                                                Text(
                                                    it,
                                                    color = SecondaryText,
                                                    style = MaterialTheme.typography.bodySmall,
                                                )
                                            }
                                            Row {
                                                when (activity.status) {
                                                    AutoActivityStatus.Pending -> {
                                                        WhiteTextButton(onClick = {
                                                            onUpdateAutoActivity(
                                                                activity.copy(status = AutoActivityStatus.Confirmed),
                                                            )
                                                        }) { Text("Confirm") }
                                                        WhiteTextButton(onClick = {
                                                            onUpdateAutoActivity(
                                                                activity.copy(status = AutoActivityStatus.Dismissed),
                                                            )
                                                        }) { Text("Dismiss") }
                                                    }
                                                    AutoActivityStatus.Confirmed ->
                                                        WhiteTextButton(onClick = {
                                                            onUpdateAutoActivity(
                                                                activity.copy(status = AutoActivityStatus.Dismissed),
                                                            )
                                                        }) { Text("Dismiss") }
                                                    AutoActivityStatus.Dismissed ->
                                                        WhiteTextButton(onClick = {
                                                            onUpdateAutoActivity(
                                                                activity.copy(status = AutoActivityStatus.Pending),
                                                            )
                                                        }) { Text("Undo dismissal") }
                                                }
                                            }
                                            Row {
                                                WhiteTextButton(
                                                    onClick = { activityDetailId.value = activity.id },
                                                ) { Text("Details") }
                                                WhiteTextButton(
                                                    onClick = { openActivityEditor(activity) },
                                                ) { Text("Edit details") }
                                                WhiteTextButton(
                                                    onClick = { deletingActivityId.value = activity.id },
                                                ) { Text("Delete") }
                                            }
                                        }
                                    }
                                }
                                // shortcut: cross-source matching is not reliable; merge only with a validated deduplication key.
                                if (healthConnectWorkouts.isNotEmpty()) {
                                    item(key = "health-connect-workouts-header") {
                                        Text(
                                            "Imported Health Connect workouts",
                                            color = PrimaryText,
                                            style = MaterialTheme.typography.titleSmall,
                                        )
                                    }
                                    items(healthConnectWorkouts, key = { "health-workout-${it.id}" }) { workout ->
                                        Card(
                                            Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                            colors = CardDefaults.cardColors(containerColor = CardGold),
                                        ) {
                                            Column(Modifier.padding(12.dp)) {
                                                Text(
                                                    workout.title?.let { "${workout.type} · $it" } ?: workout.type,
                                                    color = PrimaryText,
                                                    style = MaterialTheme.typography.titleMedium,
                                                )
                                                Text(
                                                    "${workout.startLabel} – ${workout.endLabel}",
                                                    color = SecondaryText,
                                                )
                                                Text(
                                                    formatDurationMinutes(workout.durationMinutes) +
                                                        (
                                                            workout.distanceKilometers?.let {
                                                                " · ${"%.1f".format(
                                                                    it,
                                                                )} km"
                                                            }
                                                                ?: ""
                                                        ) +
                                                        (
                                                            workout.energyKilocalories?.let { " · ${it.toInt()} kcal" }
                                                                ?: ""
                                                        ),
                                                    color = SecondaryText,
                                                )
                                                Text(
                                                    "Source: ${workout.source} · Health Connect · read-only",
                                                    color = SecondaryText,
                                                )
                                                Text(
                                                    "Imported sessions are shown separately; no deduplication with on-device activities is assumed.",
                                                    color = SecondaryText,
                                                    style = MaterialTheme.typography.bodySmall,
                                                )
                                                WhiteTextButton(
                                                    onClick = { workoutDetailId.value = workout.id },
                                                ) { Text("Details") }
                                            }
                                        }
                                    }
                                }
                                if (plannedExerciseFeatureAvailable == true) {
                                    item(key = "planned-health-connect-workouts-header") {
                                        Text(
                                            "Planned Health Connect sessions",
                                            color = PrimaryText,
                                            style = MaterialTheme.typography.titleSmall,
                                        )
                                    }
                                    when {
                                        !plannedExercisePermissionGranted ->
                                            item(key = "planned-health-connect-workouts-permission") {
                                                Text(
                                                    "Optional planned-exercise access is not enabled. Open More → Settings → Permissions to allow it.",
                                                    color = SecondaryText,
                                                )
                                            }
                                        plannedExerciseReadFailed ->
                                            item(key = "planned-health-connect-workouts-error") {
                                                Text(
                                                    "Couldn't read planned exercise records. Check Health Connect access and retry.",
                                                    color = SecondaryText,
                                                )
                                            }
                                        healthConnectPlannedWorkouts.isEmpty() ->
                                            item(key = "planned-health-connect-workouts-empty") {
                                                Text(
                                                    "No planned records were returned for this window. Missing records or completion links do not establish that no plan exists or that training was not completed.",
                                                    color = SecondaryText,
                                                )
                                            }
                                        else ->
                                            items(
                                                healthConnectPlannedWorkouts,
                                                key = { "planned-health-workout-${it.id}" },
                                            ) { plan ->
                                                Card(
                                                    Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                                    colors = CardDefaults.cardColors(containerColor = CardGold),
                                                ) {
                                                    Column(Modifier.padding(12.dp)) {
                                                        Text(
                                                            plan.title
                                                                ?.takeIf(
                                                                    String::isNotBlank,
                                                                )?.let { "Planned · ${plan.type} · $it" }
                                                                ?: "Planned · ${plan.type}",
                                                            color = PrimaryText,
                                                            style = MaterialTheme.typography.titleMedium,
                                                        )
                                                        Text(
                                                            if (plan.hasExplicitTime) {
                                                                "Scheduled ${plan.startLabel}"
                                                            } else {
                                                                "${plan.startLabel} · time unspecified"
                                                            },
                                                            color = SecondaryText,
                                                        )
                                                        val planStructure =
                                                            listOfNotNull(
                                                                plan.blockCount.takeIf { it > 0 }?.let { "$it blocks" },
                                                                plan.stepCount
                                                                    .takeIf {
                                                                        it > 0
                                                                    }?.let { "$it planned steps" },
                                                            ).joinToString(" · ")
                                                        Text(
                                                            listOfNotNull(
                                                                "Planned ${formatDurationMinutes(
                                                                    plan.durationMinutes,
                                                                )}",
                                                                planStructure.takeIf(String::isNotEmpty),
                                                            ).joinToString(" · "),
                                                            color = SecondaryText,
                                                        )
                                                        Text(
                                                            "Source: ${plan.source} · Health Connect · read-only",
                                                            color = SecondaryText,
                                                        )
                                                        when (
                                                            val completion =
                                                                resolvePlannedWorkoutCompletion(
                                                                    plan,
                                                                    healthConnectWorkouts,
                                                                )
                                                        ) {
                                                            PlannedWorkoutCompletion.Unknown ->
                                                                Text(
                                                                    "No completion link returned; completion status is unknown.",
                                                                    color = SecondaryText,
                                                                )
                                                            PlannedWorkoutCompletion.ConflictingLinks ->
                                                                Text(
                                                                    "Conflicting explicit completion links; no session was selected.",
                                                                    color = SecondaryText,
                                                                )
                                                            PlannedWorkoutCompletion.LinkedSessionUnavailable ->
                                                                Text(
                                                                    "A completion link was returned, but its session is not in the displayed workout records.",
                                                                    color = SecondaryText,
                                                                )
                                                            is PlannedWorkoutCompletion.Linked ->
                                                                Text(
                                                                    "Explicitly linked completed session: ${completion.session.type} · ${completion.session.startLabel}",
                                                                    color = SecondaryText,
                                                                )
                                                        }
                                                        Text(
                                                            "A missing link does not establish non-completion or training compliance.",
                                                            color = SecondaryText,
                                                            style = MaterialTheme.typography.bodySmall,
                                                        )
                                                    }
                                                }
                                            }
                                    }
                                }
                            }
                        }
                    }
                } else if (medicationNotebookAvailable && selectedTab.intValue == medicationTab) {
                    Column(Modifier.fillMaxSize().padding(top = 12.dp)) {
                        Text(
                            "お薬手帳 · Medication history",
                            color = PrimaryText,
                            style = MaterialTheme.typography.titleLarge,
                        )
                        Text(
                            "Imported records stay on this device and do not confirm current use " +
                                "or provide dosing advice. Reminders can be delayed or missed; " +
                                "record dose statuses yourself in Journal.",
                            color = SecondaryText,
                            style = MaterialTheme.typography.bodySmall,
                        )
                        GoldButton(
                            onClick = onScanMedicationNotebook,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = ButtonGold, contentColor = BlackGold),
                        ) {
                            Text(
                                if (medicationQrPartsPending >
                                    0
                                ) {
                                    "Scan next QR part"
                                } else {
                                    "Scan JAHIS medication QR"
                                },
                            )
                        }
                        if (medicationQrPartsPending > 0) {
                            Text(
                                "Scan remaining QR symbols in printed order; some JAHIS data splits mid-record.",
                                color = SecondaryText,
                            )
                        }
                        medicationScanMessage?.let { Text(it, color = SecondaryText) }
                        Text(
                            "Health Connect records",
                            color = PrimaryText,
                            style = MaterialTheme.typography.titleMedium,
                        )
                        Text(
                            "Read-only loading. Health Connect status does not confirm current use; records are not copied to the local notebook or uploaded.",
                            color = SecondaryText,
                            style = MaterialTheme.typography.bodySmall,
                        )
                        when (healthConnectStatus) {
                            HealthConnectStatus.Available ->
                                GoldButton(
                                    onClick = onLoadHealthConnectMedicationRecords,
                                    enabled = !healthConnectMedicationLoading,
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                                    colors =
                                        ButtonDefaults.buttonColors(
                                            containerColor = ButtonGold,
                                            contentColor = BlackGold,
                                        ),
                                ) {
                                    Text(
                                        if (healthConnectMedicationLoading) {
                                            "Loading Health Connect records…"
                                        } else {
                                            "Load existing records"
                                        },
                                    )
                                }
                            HealthConnectStatus.UpdateRequired ->
                                Text(
                                    "Update Health Connect to load medical records.",
                                    color = SecondaryText,
                                )
                            HealthConnectStatus.Unavailable ->
                                Text(
                                    "Health Connect is unavailable on this device.",
                                    color = SecondaryText,
                                )
                            HealthConnectStatus.AndroidOnly -> Unit
                        }
                        healthConnectMedicationMessage?.let { Text(it, color = SecondaryText) }
                        if (medicationEntries.isEmpty() && healthConnectMedicationRecords.isEmpty()) {
                            Text("No medication records loaded", color = SecondaryText)
                        } else {
                            LazyColumn(Modifier.weight(1f)) {
                                if (medicationEntries.isEmpty()) {
                                    item { Text("No local medication records imported", color = SecondaryText) }
                                } else {
                                    item(key = "local-medication-header") {
                                        Text(
                                            "Local notebook",
                                            color = PrimaryText,
                                            style = MaterialTheme.typography.titleSmall,
                                        )
                                    }
                                }
                                items(medicationEntries, key = { "local-${it.id}" }) { entry ->
                                    MedicationRecordCard {
                                        Text(
                                            "${if (entry.recordType == MedicationRecordType.OverTheCounter) "OTC" else "Prescription"} · ${entry.name}",
                                            color = PrimaryText,
                                            style = MaterialTheme.typography.titleMedium,
                                        )
                                        if (entry.recordType == MedicationRecordType.Prescription) {
                                            Text(
                                                "Recorded amount: " +
                                                    listOfNotNull(
                                                        entry.amount,
                                                        entry.unit,
                                                    ).joinToString(" ").ifBlank { "unavailable" },
                                                color = SecondaryText,
                                            )
                                        } else {
                                            Text(
                                                "No dispensing amount is recorded for this OTC entry.",
                                                color = SecondaryText,
                                            )
                                        }
                                        entry.directions?.let { Text("Directions: $it", color = SecondaryText) }
                                        entry.productCode?.let { Text("Product code: $it", color = SecondaryText) }
                                        if (entry.recordType == MedicationRecordType.Prescription) {
                                            Text(
                                                "Dispensed: ${entry.dispensedOn ?: "unavailable"}",
                                                color = SecondaryText,
                                            )
                                            entry.pharmacy?.let { Text("Pharmacy: $it", color = SecondaryText) }
                                        } else {
                                            Text(
                                                "Use dates recorded: ${entry.useStartDate ?: "start not recorded"} – ${entry.useEndDate ?: "end not recorded"}",
                                                color = SecondaryText,
                                            )
                                            entry.recordedBy?.let {
                                                Text(
                                                    "Entry created by: ${when (it) {
                                                        "1" -> "health professional"
                                                        "2" -> "patient or family"
                                                        "8" -> "other"
                                                        else -> "unknown"
                                                    }}",
                                                    color = SecondaryText,
                                                )
                                            }
                                        }
                                        Text(
                                            when (entry.useStatus) {
                                                MedicationUseStatus.Unknown -> "Current use: unconfirmed"
                                                MedicationUseStatus.Current -> "Marked as currently taking by you"
                                                MedicationUseStatus.Past -> "Marked as past by you"
                                            },
                                            color = SecondaryText,
                                        )
                                        Row {
                                            if (entry.useStatus != MedicationUseStatus.Current) {
                                                WhiteTextButton(onClick = {
                                                    onUpdateMedicationEntry(
                                                        entry.copy(useStatus = MedicationUseStatus.Current),
                                                    )
                                                }) { Text("Mark current") }
                                            }
                                            if (entry.useStatus != MedicationUseStatus.Past) {
                                                WhiteTextButton(onClick = {
                                                    onUpdateMedicationEntry(
                                                        entry.copy(
                                                            useStatus = MedicationUseStatus.Past,
                                                            remindersPaused = true,
                                                        ),
                                                    )
                                                }) { Text("Mark past") }
                                            }
                                            if (entry.useStatus != MedicationUseStatus.Unknown) {
                                                WhiteTextButton(onClick = {
                                                    onUpdateMedicationEntry(
                                                        entry.copy(
                                                            useStatus = MedicationUseStatus.Unknown,
                                                            remindersPaused = true,
                                                        ),
                                                    )
                                                }) { Text("Clear status") }
                                            }
                                        }
                                        if (entry.useStatus == MedicationUseStatus.Current) {
                                            val plan = entry.reminderPlan
                                            if (plan == null) {
                                                WhiteTextButton(onClick = {
                                                    if (medicationReminderNotificationsEnabled) {
                                                        openReminderEditor(entry)
                                                    } else {
                                                        onRequestMedicationNotifications()
                                                    }
                                                }) {
                                                    Text(
                                                        if (medicationReminderNotificationsEnabled) {
                                                            "Set reminder schedule"
                                                        } else {
                                                            "Enable reminder notifications"
                                                        },
                                                    )
                                                }
                                            } else {
                                                Text(
                                                    "User-entered reminders: ${plan.times.joinToString()} · ${plan.startDate}–${plan.endDate}${if (entry.remindersPaused) " · paused" else ""}",
                                                    color = SecondaryText,
                                                    style = MaterialTheme.typography.bodySmall,
                                                )
                                                Row {
                                                    if (medicationReminderNotificationsEnabled) {
                                                        WhiteTextButton(onClick = {
                                                            onUpdateMedicationEntry(
                                                                entry.copy(remindersPaused = !entry.remindersPaused),
                                                            )
                                                        }) {
                                                            Text(
                                                                if (entry.remindersPaused) "Resume" else "Pause",
                                                            )
                                                        }
                                                        WhiteTextButton(
                                                            onClick = { openReminderEditor(entry) },
                                                        ) { Text("Edit schedule") }
                                                    } else {
                                                        WhiteTextButton(
                                                            onClick = onRequestMedicationNotifications,
                                                        ) { Text("Enable reminder notifications") }
                                                    }
                                                    WhiteTextButton(onClick = {
                                                        onUpdateMedicationEntry(
                                                            entry.copy(reminderPlan = null, remindersPaused = false),
                                                        )
                                                    }) { Text("Stop reminders") }
                                                }
                                            }
                                        }
                                        WhiteTextButton(
                                            onClick = { deletingMedicationId.value = entry.id },
                                        ) { Text("Delete record") }
                                    }
                                }
                                if (healthConnectMedicationRecords.isNotEmpty()) {
                                    item(key = "health-connect-medication-header") {
                                        Text(
                                            "Health Connect",
                                            color = PrimaryText,
                                            style = MaterialTheme.typography.titleSmall,
                                        )
                                    }
                                    items(healthConnectMedicationRecords, key = { "health-${it.id}" }) { record ->
                                        MedicationRecordCard {
                                            Text(
                                                record.name,
                                                color = PrimaryText,
                                                style = MaterialTheme.typography.titleMedium,
                                            )
                                            Text(record.resourceType, color = SecondaryText)
                                            Text("Source: ${record.source}", color = SecondaryText)
                                            record.date?.let { Text("Date recorded: $it", color = SecondaryText) }
                                            record.status?.let { Text("FHIR status: $it", color = SecondaryText) }
                                            Text(
                                                "Source status does not confirm current use. No reminders are created from this record.",
                                                color = SecondaryText,
                                                style = MaterialTheme.typography.bodySmall,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else if (settingsAvailable && selectedTab.intValue == settingsTab) {
                    val settingsPageBringIntoViewRequester = remember { BringIntoViewRequester() }
                    LaunchedEffect(activeSettingsPage) { settingsPageBringIntoViewRequester.bringIntoView() }
                    Column(
                        Modifier.fillMaxSize().padding(top = 12.dp).pointerInput(activeSettingsPage, settingsPages) {
                            var horizontalDrag = 0f
                            detectHorizontalDragGestures(
                                onDragStart = { horizontalDrag = 0f },
                                onHorizontalDrag = { change, amount ->
                                    horizontalDrag += amount
                                    change.consume()
                                },
                                onDragEnd = {
                                    val currentIndex = settingsPages.indexOf(activeSettingsPage)
                                    val nextIndex =
                                        tabIndexAfterSwipe(currentIndex, horizontalDrag, settingsPages.lastIndex)
                                    if (nextIndex != currentIndex) settingsPage.value = settingsPages[nextIndex]
                                },
                                onDragCancel = { horizontalDrag = 0f },
                            )
                        },
                    ) {
                        Row(
                            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            settingsPages.forEach { page ->
                                FilterChip(
                                    selected = activeSettingsPage == page,
                                    onClick = { settingsPage.value = page },
                                    label = { Text(page, maxLines = 1, softWrap = false) },
                                    colors = selectedChipColors,
                                    modifier =
                                        if (activeSettingsPage ==
                                            page
                                        ) {
                                            Modifier.bringIntoViewRequester(settingsPageBringIntoViewRequester)
                                        } else {
                                            Modifier
                                        },
                                )
                            }
                        }
                        when (activeSettingsPage) {
                            "Health insights" ->
                                if (healthInsightsSettingsAvailable) {
                                    Column(
                                        Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = 12.dp),
                                    ) {
                                        Text(
                                            "Optional personal-pattern review preview",
                                            color = PrimaryText,
                                            style = MaterialTheme.typography.titleMedium,
                                        )
                                        Text(
                                            "Off by default. When enabled, the For review page may show repeated recorded-sleep or overnight-vital patterns. Vital patterns require a stable source identity (including any recorded device, method and site metadata) on measured dates in the latest three night slots, at least 14 comparable prior nights, and repeated values outside that signal's own historical range. Missing nights are never filled from older observations, and a latest recorded sleep night older than yesterday suppresses overnight findings.",
                                            color = SecondaryText,
                                            modifier = Modifier.padding(vertical = 8.dp),
                                        )
                                        SettingsSwitchRow(
                                            "Enable in-app For review findings",
                                            healthInsightsEnabled,
                                            onCheckedChange = onHealthInsightsEnabledChanged,
                                        )
                                        SettingsSwitchRow(
                                            "Send Android notifications for new findings",
                                            healthInsightNotificationsEnabled,
                                            enabled = healthInsightsEnabled,
                                            onCheckedChange = onHealthInsightNotificationsEnabledChanged,
                                        )
                                        Text(
                                            "The personal range uses a 1.5×IQR exploratory fence and has not been clinically validated. Review frequency has not been evaluated with real exporter data; this remains an opt-in preview. Notifications are sent only after health data refreshes in the app; background monitoring is not provided. Readings can vary with device fit, exercise, sleep, travel, alcohol, medication and illness; co-moving signals are not independent confirmation. This does not diagnose or rule out illness or replace urgent care.",
                                            color = SecondaryText,
                                            modifier = Modifier.padding(vertical = 8.dp),
                                            style = MaterialTheme.typography.bodySmall,
                                        )
                                    }
                                }
                            "Navigation" ->
                                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = 12.dp)) {
                                    Text(
                                        "Footer pages",
                                        color = PrimaryText,
                                        style = MaterialTheme.typography.titleMedium,
                                    )
                                    Text(
                                        "Choose pages and their order. All pages remain available in More.",
                                        color = SecondaryText,
                                    )
                                    (
                                        selectedFooterNames.mapNotNull { selected ->
                                            allDestinations.firstOrNull {
                                                it.first ==
                                                    selected
                                            }
                                        } +
                                            allDestinations.filter { it.first !in selectedFooterNames }
                                    ).forEach { (name, _) ->
                                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                            Switch(
                                                checked = name in selectedFooterNames,
                                                onCheckedChange = { enabled ->
                                                    val updated =
                                                        if (enabled) {
                                                            selectedFooterNames + name
                                                        } else {
                                                            selectedFooterNames -
                                                                name
                                                        }
                                                    footerSelection.value = updated.joinToString("|")
                                                },
                                            )
                                            Text(name, color = PrimaryText, modifier = Modifier.weight(1f))
                                            val index = selectedFooterNames.indexOf(name)
                                            if (index > 0) {
                                                WhiteTextButton(onClick = {
                                                    val updated =
                                                        selectedFooterNames.toMutableList().also {
                                                            it.add(
                                                                index - 1,
                                                                it.removeAt(index),
                                                            )
                                                        }
                                                    footerSelection.value = updated.joinToString("|")
                                                }) { Text("↑") }
                                            }
                                            if (index >= 0 &&
                                                index < selectedFooterNames.lastIndex
                                            ) {
                                                WhiteTextButton(onClick = {
                                                    val updated =
                                                        selectedFooterNames.toMutableList().also {
                                                            it.add(
                                                                index + 1,
                                                                it.removeAt(index),
                                                            )
                                                        }
                                                    footerSelection.value = updated.joinToString("|")
                                                }) { Text("↓") }
                                            }
                                        }
                                    }
                                }
                            "Permissions" ->
                                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = 12.dp)) {
                                    Text(
                                        "Health Connect categories",
                                        color = PrimaryText,
                                        style = MaterialTheme.typography.titleMedium,
                                    )
                                    when (healthConnectStatus) {
                                        HealthConnectStatus.Available -> {
                                            Card(
                                                Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                                colors = CardDefaults.cardColors(containerColor = CardGold),
                                            ) {
                                                Column(
                                                    Modifier.padding(12.dp),
                                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                                ) {
                                                    Text(
                                                        "Older history access (>30 days)",
                                                        color = PrimaryText,
                                                        style = MaterialTheme.typography.titleSmall,
                                                    )
                                                    Text(
                                                        when {
                                                            historyAccessGranted ->
                                                                (
                                                                    "Status: enabled. Older records may be returned when Health Connect has them."
                                                                )
                                                            historyAccessAvailable ->
                                                                (
                                                                    "Status: off. Health Connect may limit reads to the last 30 days."
                                                                )
                                                            else ->
                                                                (
                                                                    "Status: not supported by this Health Connect version."
                                                                )
                                                        },
                                                        color = SecondaryText,
                                                        style = MaterialTheme.typography.bodySmall,
                                                    )
                                                    if (historyAccessAvailable && !historyAccessGranted) {
                                                        GoldButton(
                                                            onClick = onRequestHistoryAccess,
                                                            modifier = Modifier.fillMaxWidth(),
                                                            colors =
                                                                ButtonDefaults.buttonColors(
                                                                    containerColor = ButtonGold,
                                                                    contentColor = BlackGold,
                                                                ),
                                                        ) { Text("Allow older history") }
                                                    }
                                                }
                                            }
                                            Text(
                                                "Activity",
                                                color = PrimaryText,
                                                style = MaterialTheme.typography.titleSmall,
                                                modifier = Modifier.padding(top = 8.dp),
                                            )
                                            HealthCategoryPermissionControl(
                                                HealthCategory.Activity,
                                                permissionsGranted[HealthCategory.Activity] == true,
                                                { onRequestPermissions(HealthCategory.Activity) },
                                                HealthCategoryPermissionPresentation.SettingsRow,
                                            )
                                            Text(
                                                "Additional activity records",
                                                color = PrimaryText,
                                                style = MaterialTheme.typography.labelLarge,
                                                modifier = Modifier.padding(top = 4.dp),
                                            )
                                            if (!activityIntensityFeatureAvailable) {
                                                Text("Exercise intensity: not supported", color = SecondaryText)
                                            } else {
                                                PermissionSetting(
                                                    "Exercise intensity",
                                                    activityIntensityPermissionGranted,
                                                    onRequestActivityIntensityPermission,
                                                )
                                            }
                                            PermissionSetting(
                                                "Wheelchair push counts",
                                                wheelchairPushesPermissionGranted,
                                                onRequestWheelchairPushesPermission,
                                            )
                                            Text(
                                                "Optional, source-provided daily counts; missing records are unknown and are not converted to steps or calories.",
                                                color = SecondaryText,
                                            )
                                            when (plannedExerciseFeatureAvailable) {
                                                true -> {
                                                    PermissionSetting(
                                                        "Planned exercise sessions",
                                                        plannedExercisePermissionGranted,
                                                        onRequestPlannedExercisePermission,
                                                    )
                                                    Text(
                                                        "Plans are optional Health Connect records; missing completion links do not establish non-completion.",
                                                        color = SecondaryText,
                                                    )
                                                }
                                                false ->
                                                    Text(
                                                        "Planned exercise sessions: not supported by this Health Connect version",
                                                        color = SecondaryText,
                                                    )
                                                null ->
                                                    Text(
                                                        "Checking planned-exercise support…",
                                                        color = SecondaryText,
                                                    )
                                            }
                                            PermissionSetting(
                                                "Workout power",
                                                workoutPowerPermissionGranted,
                                                onRequestWorkoutPowerPermission,
                                            )
                                            PermissionSetting(
                                                "Workout speed and running cadence",
                                                workoutSpeedPermissionGranted && runningCadencePermissionGranted,
                                                onRequestWorkoutSeriesPermissions,
                                            )
                                            Text(
                                                "Sleep",
                                                color = PrimaryText,
                                                style = MaterialTheme.typography.titleSmall,
                                                modifier = Modifier.padding(top = 8.dp),
                                            )
                                            HealthCategoryPermissionControl(
                                                HealthCategory.Sleep,
                                                permissionsGranted[HealthCategory.Sleep] == true,
                                                { onRequestPermissions(HealthCategory.Sleep) },
                                                HealthCategoryPermissionPresentation.SettingsRow,
                                            )
                                            Text(
                                                "Vitals",
                                                color = PrimaryText,
                                                style = MaterialTheme.typography.titleSmall,
                                                modifier = Modifier.padding(top = 8.dp),
                                            )
                                            HealthCategoryPermissionControl(
                                                HealthCategory.Vitals,
                                                permissionsGranted[HealthCategory.Vitals] == true,
                                                { onRequestPermissions(HealthCategory.Vitals) },
                                                HealthCategoryPermissionPresentation.SettingsRow,
                                            )
                                            Text(
                                                "Body",
                                                color = PrimaryText,
                                                style = MaterialTheme.typography.titleSmall,
                                                modifier = Modifier.padding(top = 8.dp),
                                            )
                                            HealthCategoryPermissionControl(
                                                HealthCategory.Body,
                                                permissionsGranted[HealthCategory.Body] == true,
                                                { onRequestPermissions(HealthCategory.Body) },
                                                HealthCategoryPermissionPresentation.SettingsRow,
                                            )
                                            Text(
                                                "Nutrition & mindfulness",
                                                color = PrimaryText,
                                                style = MaterialTheme.typography.titleSmall,
                                                modifier = Modifier.padding(top = 8.dp),
                                            )
                                            PermissionSetting(
                                                "Hydration",
                                                hydrationPermissionGranted,
                                                onRequestHydrationPermission,
                                            )
                                            PermissionSetting(
                                                "Nutrition",
                                                nutritionPermissionGranted,
                                                onRequestNutritionPermission,
                                            )
                                            if (!mindfulnessFeatureAvailable) {
                                                Text("Mindfulness: not supported", color = SecondaryText)
                                            } else {
                                                PermissionSetting(
                                                    "Mindfulness",
                                                    mindfulnessPermissionGranted,
                                                    onRequestMindfulnessPermission,
                                                )
                                            }
                                            Text(
                                                "Medications",
                                                color = PrimaryText,
                                                style = MaterialTheme.typography.titleSmall,
                                                modifier = Modifier.padding(top = 8.dp),
                                            )
                                            when (healthConnectMedicationFeatureAvailable) {
                                                true ->
                                                    PermissionSetting(
                                                        "Medication records",
                                                        healthConnectMedicationPermissionGranted,
                                                        onRequestHealthConnectMedicationPermission,
                                                    )
                                                false ->
                                                    Text(
                                                        "Medication records: not supported",
                                                        color = SecondaryText,
                                                    )
                                                null ->
                                                    Text(
                                                        "Checking medication record support…",
                                                        color = SecondaryText,
                                                    )
                                            }
                                            Text(
                                                "Optional Health Connect reads are processed on-device, not copied into the app cache or uploaded by this app. Missing logs are unknown, not zero.",
                                                color = SecondaryText,
                                                modifier = Modifier.padding(top = 8.dp),
                                            )
                                        }
                                        HealthConnectStatus.Unavailable -> {
                                            Text(
                                                "Health Connect is unavailable. Install or enable it to manage health-data permissions.",
                                                color = SecondaryText,
                                            )
                                            WhiteTextButton(
                                                onClick = { onOpenHealthConnectSettings(false) },
                                            ) { Text("Install or enable Health Connect") }
                                        }
                                        HealthConnectStatus.UpdateRequired -> {
                                            Text(
                                                "Health Connect needs an update before permissions can be managed.",
                                                color = SecondaryText,
                                            )
                                            WhiteTextButton(
                                                onClick = { onOpenHealthConnectSettings(true) },
                                            ) { Text("Update Health Connect") }
                                        }
                                        HealthConnectStatus.AndroidOnly ->
                                            Text(
                                                "Health Connect permissions are available only on Android; no permission prompt is available on this platform.",
                                                color = SecondaryText,
                                            )
                                    }
                                    Text(
                                        "Device & app context (optional)",
                                        color = PrimaryText,
                                        style = MaterialTheme.typography.titleMedium,
                                        modifier = Modifier.padding(top = 12.dp),
                                    )
                                    Text(
                                        "Automatic activity tracking",
                                        color = PrimaryText,
                                        style = MaterialTheme.typography.titleSmall,
                                    )
                                    PermissionSetting(
                                        "Physical activity recognition",
                                        activityRecognitionPermissionGranted,
                                        onRequestActivityRecognitionPermission,
                                    )
                                    PermissionSetting(
                                        "Location access for tracking and weather",
                                        locationPermissionGranted,
                                        onRequestLocationPermission,
                                    )
                                    Text(
                                        "Location is requested only when you choose to allow it or enable one of these optional features.",
                                        color = SecondaryText,
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                    SettingsSwitchRow(
                                        label = "Background activity detection",
                                        checked = locationTrackingEnabled,
                                        onCheckedChange = onToggleLocationTracking,
                                    )
                                    Text(
                                        when {
                                            !locationTrackingEnabled ->
                                                "Off · low-power motion detection starts location sampling when movement is detected."
                                            locationTrackingRunning ->
                                                "Active · location updates continue in the background."
                                            else ->
                                                "Motion monitoring is on; location updates start when movement is detected."
                                        },
                                        color = SecondaryText,
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                    Text(
                                        "Android 10+ asks for physical activity recognition. If declined, activity detection remains available but uses five-minute location sampling and more battery.",
                                        color = SecondaryText,
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                    Text(
                                        "Hourly weather context",
                                        color = PrimaryText,
                                        style = MaterialTheme.typography.titleSmall,
                                        modifier = Modifier.padding(top = 8.dp),
                                    )
                                    SettingsSwitchRow(
                                        label = "Collect hourly weather context",
                                        checked = weatherContextEnabled,
                                        onCheckedChange = onWeatherContextChanged,
                                    )
                                    Text(
                                        "Optional and independent of activity detection. Uses low-power network location for hourly weather; the pressure sensor is sampled briefly once per hour. Coordinates are rounded before sending to Open-Meteo.",
                                        color = SecondaryText,
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                    Text(
                                        "Medication notebook scanner",
                                        color = PrimaryText,
                                        style = MaterialTheme.typography.titleSmall,
                                        modifier = Modifier.padding(top = 8.dp),
                                    )
                                    PermissionSetting(
                                        "Camera access",
                                        cameraPermissionGranted,
                                        onRequestCameraPermission,
                                    )
                                    Text(
                                        "Used to scan medication QR codes. No storage access is requested; scans are decoded on-device.",
                                        color = SecondaryText,
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                    Text(
                                        "Screen time & app usage",
                                        color = PrimaryText,
                                        style = MaterialTheme.typography.titleSmall,
                                        modifier = Modifier.padding(top = 8.dp),
                                    )
                                    PermissionSetting("Usage access", wellnessUsageAccessGranted, onRequestUsageAccess)
                                    Text(
                                        "Notification counts & media sessions",
                                        color = PrimaryText,
                                        style = MaterialTheme.typography.titleSmall,
                                        modifier = Modifier.padding(top = 8.dp),
                                    )
                                    PermissionSetting(
                                        "Notification access (counts and optional media tracking)",
                                        wellnessNotificationAccessGranted,
                                        onRequestNotificationAccess,
                                    )
                                    if (wellnessNotificationAccessGranted) {
                                        SettingsSwitchRow(
                                            label = "Track active media sessions",
                                            checked = musicListeningEnabled,
                                            onCheckedChange = onMusicListeningEnabledChanged,
                                        )
                                    }
                                    Text(
                                        "Optional and on-device. Uses playback state and creator metadata only; no audio is collected. Requires notification access; concurrent sessions may count as one.",
                                        color = SecondaryText,
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                    Text(
                                        "Insights & alerts",
                                        color = PrimaryText,
                                        style = MaterialTheme.typography.titleMedium,
                                        modifier = Modifier.padding(top = 16.dp),
                                    )
                                    if (healthInsightsSettingsAvailable) {
                                        Text(
                                            "Health insights (For review): ${if (healthInsightsEnabled) "On" else "Off"}",
                                            color = SecondaryText,
                                        )
                                        WhiteTextButton(
                                            onClick = { settingsPage.value = "Health insights" },
                                        ) { Text("Manage health insights") }
                                    }
                                    if (stepTargetSettingsAvailable) {
                                        Text(
                                            "Step target notifications: " +
                                                "${if (stepTargetNotificationsEnabled) "On" else "Off"} · " +
                                                "High heart-rate warning: " +
                                                (heartRateWarningThresholdBpm?.let { "$it bpm" } ?: "Off"),
                                            color = SecondaryText,
                                        )
                                        WhiteTextButton(
                                            onClick = { settingsPage.value = "Targets and alerts" },
                                        ) { Text("Manage targets and alerts") }
                                    }
                                    PermissionSetting(
                                        "App notifications",
                                        notificationsEnabled,
                                        onRequestMedicationNotifications,
                                    )
                                    if (!notificationsEnabled) {
                                        Text(
                                            "Enable notifications in app settings to receive activity alerts and medication reminders.",
                                            color = SecondaryText,
                                        )
                                    }
                                    GoldButton(
                                        onClick = onOpenBatterySettings,
                                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                        colors =
                                            ButtonDefaults.buttonColors(
                                                containerColor = ButtonGold,
                                                contentColor = BlackGold,
                                            ),
                                    ) { Text("App and battery settings") }
                                }
                            "Targets and alerts" ->
                                if (stepTargetSettingsAvailable) {
                                    Column(
                                        Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = 12.dp),
                                    ) {
                                        Text(
                                            "High heart-rate warning",
                                            color = PrimaryText,
                                            style = MaterialTheme.typography.titleSmall,
                                        )
                                        Text(
                                            "Optional threshold you choose. A warning uses a recent " +
                                                "Health Connect reading from the last 15 minutes; " +
                                                "it requires Heart rate read access. " +
                                                "Android notifications are sent after health data refreshes " +
                                                "in the app and require notification permission; otherwise " +
                                                "the banner appears while the app is open. " +
                                                "This is not a medical cutoff.",
                                            color = SecondaryText,
                                            modifier = Modifier.padding(vertical = 8.dp),
                                            style = MaterialTheme.typography.bodySmall,
                                        )
                                        OutlinedTextField(
                                            value = heartRateWarningThresholdInput.value,
                                            onValueChange = {
                                                heartRateWarningThresholdInput.value =
                                                    it.filter { character -> character.isDigit() }
                                                heartRateWarningThresholdError.value = null
                                            },
                                            label = { Text("Threshold · bpm (40–250)") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            singleLine = true,
                                        )
                                        heartRateWarningThresholdBpm?.let {
                                            Text("Current threshold: $it bpm", color = SecondaryText)
                                        }
                                        heartRateWarningThresholdError.value?.let {
                                            Text(it, color = MaterialTheme.colorScheme.error)
                                        }
                                        GoldButton(
                                            onClick = {
                                                val threshold = heartRateWarningThresholdInput.value.toIntOrNull()
                                                if (
                                                    threshold == null ||
                                                    threshold < MIN_HEART_RATE_WARNING_THRESHOLD_BPM ||
                                                    threshold > MAX_HEART_RATE_WARNING_THRESHOLD_BPM
                                                ) {
                                                    heartRateWarningThresholdError.value =
                                                        "Enter a whole number from 40 to 250 bpm."
                                                } else {
                                                    onHeartRateWarningThresholdChanged(threshold)
                                                    heartRateWarningThresholdError.value = null
                                                }
                                            },
                                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                                            colors =
                                                ButtonDefaults.buttonColors(
                                                    containerColor = ButtonGold,
                                                    contentColor = BlackGold,
                                                ),
                                        ) { Text("Save heart-rate threshold") }
                                        WhiteTextButton(onClick = {
                                            onHeartRateWarningThresholdChanged(null)
                                            heartRateWarningThresholdInput.value = ""
                                            heartRateWarningThresholdError.value = null
                                        }) { Text("Clear heart-rate warning") }
                                        Text(
                                            "Daily steps target",
                                            color = PrimaryText,
                                            style = MaterialTheme.typography.titleMedium,
                                        )
                                        Text(
                                            "Set a personal target for steps per day. It is stored on this device and is not medical advice.",
                                            color = SecondaryText,
                                            modifier = Modifier.padding(vertical = 8.dp),
                                        )
                                        OutlinedTextField(
                                            value = stepTargetInput.value,
                                            onValueChange = {
                                                stepTargetInput.value = it
                                                stepTargetError.value = null
                                            },
                                            label = { Text("Steps per day") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            singleLine = true,
                                        )
                                        Text(
                                            "Choose a whole number from 1 to 100,000 steps.",
                                            color = SecondaryText,
                                            style = MaterialTheme.typography.bodySmall,
                                        )
                                        stepTarget?.let { Text("Current target: $it steps/day", color = SecondaryText) }
                                        stepTargetError.value?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                                        GoldButton(
                                            onClick = {
                                                val target = stepTargetInput.value.toLongOrNull()
                                                if (target == null) {
                                                    stepTargetError.value = "Enter a whole-number target."
                                                } else {
                                                    val error = validateStepTarget(target)
                                                    if (error == null) {
                                                        onStepTargetChanged(target)
                                                        stepTargetError.value = null
                                                    } else {
                                                        stepTargetError.value = error
                                                    }
                                                }
                                            },
                                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                                            colors =
                                                ButtonDefaults.buttonColors(
                                                    containerColor = ButtonGold,
                                                    contentColor = BlackGold,
                                                ),
                                        ) { Text("Save target") }
                                        WhiteTextButton(onClick = {
                                            onStepTargetChanged(null)
                                            stepTargetInput.value = ""
                                            stepTargetError.value = null
                                        }) { Text("Clear target") }
                                        Text(
                                            "Personal sleep-duration goal",
                                            color = PrimaryText,
                                            style = MaterialTheme.typography.titleMedium,
                                            modifier = Modifier.padding(top = 16.dp),
                                        )
                                        Text(
                                            "Choose your own recorded-sleep-duration goal (1–24 hours). The Sleep page compares it with recorded session duration; this is not measured time in bed, medical advice, or sleep debt.",
                                            color = SecondaryText,
                                            modifier = Modifier.padding(vertical = 8.dp),
                                        )
                                        OutlinedTextField(
                                            value = sleepGoalInput.value,
                                            onValueChange = {
                                                sleepGoalInput.value = it
                                                sleepGoalError.value = null
                                            },
                                            label = { Text("Hours per night") },
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            singleLine = true,
                                        )
                                        sleepOpportunityGoalHours?.let {
                                            Text(
                                                "Current goal: $it hours/night",
                                                color = SecondaryText,
                                            )
                                        }
                                        sleepGoalError.value?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                                        GoldButton(
                                            onClick = {
                                                val goal = sleepGoalInput.value.toIntOrNull()
                                                if (goal == null || goal !in 1..24) {
                                                    sleepGoalError.value = "Enter a whole number from 1 to 24 hours."
                                                } else {
                                                    onSleepOpportunityGoalHoursChanged(goal)
                                                    sleepGoalError.value = null
                                                }
                                            },
                                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                                            colors =
                                                ButtonDefaults.buttonColors(
                                                    containerColor = ButtonGold,
                                                    contentColor = BlackGold,
                                                ),
                                        ) { Text("Save sleep goal") }
                                        WhiteTextButton(onClick = {
                                            onSleepOpportunityGoalHoursChanged(null)
                                            sleepGoalInput.value = ""
                                            sleepGoalError.value = null
                                        }) { Text("Clear sleep goal") }
                                        SettingsSwitchRow(
                                            label = "Include pre-sleep foreground app use",
                                            checked = preSleepAppUseEnabled,
                                            onCheckedChange = onPreSleepAppUseEnabledChanged,
                                        )
                                        Text(
                                            "Optional, off by default. Shows aggregate foreground time in the 2 hours before qualifying recorded sleep-session starts (last 7 local nights); requires Usage access. No app names are shown or saved. Windows without foreground transition events are unavailable, not zero; event counts cannot prove full coverage.",
                                            color = SecondaryText,
                                            style = MaterialTheme.typography.bodySmall,
                                        )
                                        Text(
                                            "Step target notification",
                                            color = PrimaryText,
                                            style = MaterialTheme.typography.titleMedium,
                                            modifier = Modifier.padding(top = 16.dp),
                                        )
                                        SettingsSwitchRow(
                                            label = "Notify me when today's target is reached",
                                            checked = stepTargetNotificationsEnabled,
                                            enabled =
                                                (stepTargetNotificationBackgroundReadAvailable && stepTarget != null) ||
                                                    stepTargetNotificationsEnabled,
                                            onCheckedChange = onStepTargetNotificationsChanged,
                                        )
                                        Text(
                                            "When enabled, healthdroido reads today's Health Connect step total about every 30 minutes. Android may delay background checks; this is not an exact schedule.",
                                            color = SecondaryText,
                                            style = MaterialTheme.typography.bodySmall,
                                        )
                                        when {
                                            !stepTargetNotificationBackgroundReadAvailable ->
                                                Text(
                                                    "Health Connect background reads are unavailable on this device or provider.",
                                                    color = SecondaryText,
                                                    style = MaterialTheme.typography.bodySmall,
                                                )
                                            stepTarget == null ->
                                                Text(
                                                    "Set a daily step target to enable notifications.",
                                                    color = SecondaryText,
                                                )
                                            stepTargetNotificationsEnabled &&
                                                !stepTargetNotificationNotificationsAllowed -> {
                                                Text(
                                                    "Step target notifications are disabled in Android notification settings.",
                                                    color = SecondaryText,
                                                )
                                                WhiteTextButton(
                                                    onClick = onOpenStepTargetNotificationSettings,
                                                ) { Text("Open notification settings") }
                                            }
                                            stepTargetNotificationsEnabled &&
                                                (
                                                    !stepTargetStepPermissionGranted ||
                                                        !stepTargetBackgroundPermissionGranted
                                                ) -> {
                                                Text(
                                                    "Health Connect step and background-read access are required.",
                                                    color = SecondaryText,
                                                )
                                                WhiteTextButton(
                                                    onClick = onRequestStepTargetPermissions,
                                                ) { Text("Grant Health Connect access") }
                                            }
                                            stepTargetNotificationsEnabled ->
                                                Text(
                                                    "Enabled. Checks may be delayed by Android, and at most one alert is sent per local day.",
                                                    color = SecondaryText,
                                                )
                                        }
                                    }
                                }
                            "Widgets" ->
                                if (widgetVisibilitySettingsAvailable) {
                                    Column(Modifier.fillMaxSize().padding(top = 12.dp)) {
                                        Text(
                                            "Widget visibility",
                                            color = PrimaryText,
                                            style = MaterialTheme.typography.titleMedium,
                                        )
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            WhiteTextButton(
                                                enabled = !metricsLoading && metricsLoadError == null,
                                                onClick = {
                                                    onWidgetVisibilityChanged(
                                                        hiddenWidgetIds +
                                                            widgetKeysWithoutData(
                                                                widgets,
                                                                wellnessAvailable,
                                                                metricsLoading,
                                                                metricsLoadError,
                                                            ),
                                                    )
                                                },
                                            ) { Text("Hide widgets without data") }
                                            WhiteTextButton(
                                                onClick = { onWidgetVisibilityChanged(emptySet()) },
                                            ) { Text("Show all") }
                                        }
                                        LazyColumn(Modifier.weight(1f)) {
                                            HealthCategory.entries.forEach { categoryGroup ->
                                                val entries = allWidgets.filter { it.first == categoryGroup }
                                                if (entries.isNotEmpty()) {
                                                    item(key = "header:${categoryGroup.name}") {
                                                        Text(
                                                            categoryGroup.title,
                                                            color = PrimaryText,
                                                            style = MaterialTheme.typography.titleMedium,
                                                            modifier = Modifier.padding(top = 12.dp, bottom = 4.dp),
                                                        )
                                                    }
                                                    items(entries, key = { (widgetCategory, widget) ->
                                                        widgetVisibilityKey(widgetCategory, widget)
                                                    }) { (widgetCategory, widget) ->
                                                        Row(
                                                            Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                        ) {
                                                            Text(
                                                                widget.title,
                                                                color = PrimaryText,
                                                                modifier = Modifier.weight(1f),
                                                            )
                                                            Switch(
                                                                checked =
                                                                    widgetVisibilityKey(widgetCategory, widget) !in
                                                                        hiddenWidgetIds,
                                                                onCheckedChange = { visible ->
                                                                    val key =
                                                                        widgetVisibilityKey(widgetCategory, widget)
                                                                    onWidgetVisibilityChanged(
                                                                        if (visible) {
                                                                            hiddenWidgetIds - key
                                                                        } else {
                                                                            hiddenWidgetIds +
                                                                                key
                                                                        },
                                                                    )
                                                                },
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            "Tracking" ->
                                Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(top = 12.dp)) {
                                    Text(
                                        "Workout tracking",
                                        color = PrimaryText,
                                        style = MaterialTheme.typography.titleMedium,
                                    )
                                    GoldButton(
                                        onClick = if (workoutActive) onEndWorkout else onStartWorkout,
                                        modifier = Modifier.fillMaxWidth(),
                                        colors =
                                            ButtonDefaults.buttonColors(
                                                containerColor = ButtonGold,
                                                contentColor = BlackGold,
                                            ),
                                    ) {
                                        Text(
                                            if (workoutActive) "End workout recording" else "Start workout recording",
                                        )
                                    }
                                    Text(
                                        if (workoutActive) {
                                            "Workout mode samples location about every 30 seconds and uses more battery."
                                        } else {
                                            "Optional workout recording samples about every 30 seconds; passive tracking uses low-power motion detection and starts location sampling when movement is detected."
                                        },
                                        color = SecondaryText,
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                    Text(
                                        "Background activity detection is managed in Settings → Permissions.",
                                        color = SecondaryText,
                                    )
                                    Text(
                                        lastLocationFixLabel
                                            ?: "No accepted fix yet · location accuracy must be ±150 m or better",
                                        color = SecondaryText,
                                    )
                                    Text(
                                        "Privacy and data",
                                        color = PrimaryText,
                                        style = MaterialTheme.typography.titleMedium,
                                        modifier = Modifier.padding(top = 12.dp),
                                    )
                                    Text(
                                        "Location services must be enabled. Samples are stored on this device for up to 24 hours; detections stay here and are not written to Health Connect.",
                                        color = SecondaryText,
                                        modifier = Modifier.padding(vertical = 8.dp),
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                    WhiteTextButton(onClick = {
                                        clearTrackingDataRequested.value = true
                                    }) { Text("Clear saved location and activity data") }
                                }
                        }
                    }
                } else if (selectedTab.intValue == exploratoryComparisonsTab) {
                    Column(Modifier.fillMaxSize().padding(top = 12.dp)) {
                        Text(
                            "Exploratory Comparisons",
                            color = PrimaryText,
                            style = MaterialTheme.typography.titleLarge,
                        )
                        if (visibleExploratoryComparisons.isEmpty()) {
                            Text(
                                "No comparison widgets are visible. Change widget visibility in Settings.",
                                color = SecondaryText,
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(top = 8.dp),
                            )
                        } else {
                            LazyColumn(
                                Modifier.weight(1f).padding(top = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                items(
                                    visibleExploratoryComparisons,
                                    key = { (widgetCategory, widget) -> widgetVisibilityKey(widgetCategory, widget) },
                                ) { (widgetCategory, widget) ->
                                    val widgetId = widgetVisibilityKey(widgetCategory, widget)
                                    Card(
                                        modifier =
                                            Modifier.fillMaxWidth().clickable {
                                                expandedWidgetId.value = widgetId
                                            },
                                        colors = CardDefaults.cardColors(containerColor = WidgetGold),
                                    ) {
                                        Column(
                                            Modifier.fillMaxWidth().padding(12.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            WidgetCardHeader(widget.title) { expandedWidgetId.value = widgetId }
                                            if (widget.hasPermission && widget.hasData) {
                                                widget.comparisonSummary?.let { summary ->
                                                    Text(
                                                        summary,
                                                        color = PrimaryText,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                        maxLines = 2,
                                                        overflow = TextOverflow.Ellipsis,
                                                    )
                                                }
                                            }
                                            if (!widget.hasPermission ||
                                                (
                                                    !widget.hasData &&
                                                        isHealthConnectMetric(widgetCategory, widget.title) &&
                                                        healthConnectStatus != HealthConnectStatus.Available
                                                )
                                            ) {
                                                MetricEmptyState(
                                                    category = widgetCategory,
                                                    widget = widget,
                                                    healthConnectStatus = healthConnectStatus,
                                                    historyAccessAvailable = historyAccessAvailable,
                                                    historyAccessGranted = historyAccessGranted,
                                                    permissionSettingsAvailable = permissionSettingsAvailable,
                                                    onRequestHistoryAccess = onRequestHistoryAccess,
                                                    onOpenHealthConnectSettings = onOpenHealthConnectSettings,
                                                    onRequestWidgetPermission = onRequestHealthWidgetPermissions,
                                                    onOpenPermissions = ::openPermissionsPage,
                                                )
                                            } else {
                                                val coverage =
                                                    when {
                                                        widget.comparisonCoverage != null -> widget.comparisonCoverage
                                                        widget.hasData -> "Coverage details in info"
                                                        else -> "Collecting baseline"
                                                    }
                                                Text(
                                                    coverage,
                                                    color = SecondaryText,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    modifier =
                                                        Modifier
                                                            .background(
                                                                CardGold,
                                                                MaterialTheme.shapes.small,
                                                            ).padding(horizontal = 8.dp, vertical = 4.dp),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                )
                                            }
                                            if (
                                                !widget.hasData &&
                                                widget.hasPermission &&
                                                isHealthConnectMetric(widgetCategory, widget.title) &&
                                                historyAccessAvailable &&
                                                !historyAccessGranted
                                            ) {
                                                MetricEmptyState(
                                                    category = widgetCategory,
                                                    widget = widget,
                                                    healthConnectStatus = healthConnectStatus,
                                                    historyAccessAvailable = historyAccessAvailable,
                                                    historyAccessGranted = historyAccessGranted,
                                                    permissionSettingsAvailable = permissionSettingsAvailable,
                                                    onRequestHistoryAccess = onRequestHistoryAccess,
                                                    onOpenHealthConnectSettings = onOpenHealthConnectSettings,
                                                    onRequestWidgetPermission = onRequestHealthWidgetPermissions,
                                                    onOpenPermissions = ::openPermissionsPage,
                                                    showMessage = false,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else if (selectedTab.intValue == moreLandingTab) {
                    Column(Modifier.fillMaxSize().padding(top = 12.dp)) {
                        Text("More", color = PrimaryText, style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Logs, body and context, insights, and system settings.",
                            color = SecondaryText,
                            style = MaterialTheme.typography.bodySmall,
                        )
                        LazyColumn(
                            Modifier.weight(1f).padding(top = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            displayedMoreSections.forEach { (sectionTitle, destinations) ->
                                item(key = "more-heading-$sectionTitle") {
                                    Text(sectionTitle, color = Gold, style = MaterialTheme.typography.titleMedium)
                                }
                                items(destinations, key = { it.first }) { (title, tabIndex) ->
                                    Card(
                                        modifier =
                                            Modifier.fillMaxWidth().clickable {
                                                selectedTab.intValue = tabIndex
                                                if (tabIndex == journalTab) onJournalTabOpened()
                                            },
                                        colors = CardDefaults.cardColors(containerColor = CardGold),
                                    ) {
                                        Row(
                                            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                title,
                                                color = PrimaryText,
                                                style = MaterialTheme.typography.titleMedium,
                                            )
                                            Text(
                                                "›",
                                                color = SecondaryText,
                                                style = MaterialTheme.typography.titleLarge,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        modifier = Modifier.fillMaxSize().padding(top = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (category == HealthCategory.Activity) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    FilterChip(
                                        selected = true,
                                        onClick = { selectedTab.intValue = activityCategoryTab },
                                        label = { Text("Metrics") },
                                        colors = selectedChipColors,
                                    )
                                    FilterChip(
                                        selected = false,
                                        onClick = { selectedTab.intValue = activityTab },
                                        label = { Text("Workouts & activities") },
                                        colors = selectedChipColors,
                                    )
                                }
                            }
                            if (trackingSettingsAvailable) {
                                item(span = { GridItemSpan(maxLineSpan) }) {
                                    GoldButton(
                                        onClick = if (workoutActive) onEndWorkout else onStartWorkout,
                                        modifier = Modifier.fillMaxWidth(),
                                        colors =
                                            ButtonDefaults.buttonColors(
                                                containerColor = ButtonGold,
                                                contentColor = BlackGold,
                                            ),
                                    ) {
                                        Text(if (workoutActive) "End workout recording" else "Start workout recording")
                                    }
                                }
                                item(span = { GridItemSpan(maxLineSpan) }) {
                                    WhiteTextButton(onClick = { openActivityEditor(null) }) {
                                        Text("Log activity manually")
                                    }
                                }
                            }
                        }
                        if (category == HealthCategory.Vitals && unrecordedVitals.isNotEmpty()) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                FilterChip(
                                    selected = showUnrecordedVitals.value,
                                    onClick = { showUnrecordedVitals.value = !showUnrecordedVitals.value },
                                    label = { Text("Unrecorded vitals · ${unrecordedVitals.size}") },
                                    colors = selectedChipColors,
                                )
                            }
                        }
                        if (currentWidgets.any { !isExploratoryComparisonWidget(it.title) } &&
                            !hasDisplayedPrimaryWidgets
                        ) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                Text(
                                    "No widgets are visible. Change widget visibility in Settings.",
                                    color = SecondaryText,
                                )
                            }
                        }
                        if (category == HealthCategory.Sleep) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                Card(
                                    modifier = Modifier.fillMaxWidth().aspectRatio(2f),
                                    colors = CardDefaults.cardColors(containerColor = WidgetGold),
                                ) {
                                    Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                                        WidgetCardHeader(
                                            "Sleep · last ${sleepDays.size.takeIf { it > 0 } ?: historyDays} nights",
                                        ) {
                                            allWidgets
                                                .firstOrNull {
                                                    it.first == HealthCategory.Sleep &&
                                                        it.second.title == "Last sleep"
                                                }?.let {
                                                    expandedWidgetId.value = widgetVisibilityKey(it.first, it.second)
                                                }
                                        }
                                        if (metricsLoading && sleepDays.isEmpty()) {
                                            CircularProgressIndicator(
                                                Modifier.align(Alignment.CenterHorizontally).size(24.dp),
                                                strokeWidth = 3.dp,
                                            )
                                        }
                                        Box(Modifier.fillMaxWidth().weight(1f).padding(top = 8.dp)) {
                                            Canvas(Modifier.fillMaxSize()) {
                                                listOf(4f, 8f).forEach { hours ->
                                                    val y = size.height * (1f - hours / 12f)
                                                    drawLine(
                                                        MutedGold.copy(alpha = 0.2f),
                                                        Offset(0f, y),
                                                        Offset(size.width, y),
                                                        1.dp.toPx(),
                                                    )
                                                }
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxSize(),
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                            ) {
                                                sleepDays.forEach { day ->
                                                    Column(
                                                        modifier = Modifier.weight(1f).fillMaxHeight(),
                                                        horizontalAlignment = Alignment.CenterHorizontally,
                                                    ) {
                                                        Box(
                                                            modifier = Modifier.weight(1f).fillMaxWidth(),
                                                            contentAlignment = Alignment.BottomCenter,
                                                        ) {
                                                            if (day.hasRecord) {
                                                                Box(
                                                                    modifier =
                                                                        Modifier
                                                                            .width(7.dp)
                                                                            .fillMaxHeight(
                                                                                (day.hours / 12f).coerceIn(0f, 1f),
                                                                            ).background(
                                                                                MutedGold,
                                                                                MaterialTheme.shapes.small,
                                                                            ),
                                                                )
                                                            }
                                                        }
                                                        Text(
                                                            day.label,
                                                            color = SecondaryText,
                                                            style = MaterialTheme.typography.labelSmall,
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        primaryWidgetGroups.forEach { (groupTitle, groupWidgets) ->
                            if (groupTitle != null &&
                                (
                                    groupWidgets.isNotEmpty() ||
                                        (
                                            category == HealthCategory.Vitals &&
                                                groupTitle == "Episodic & Targeted Measurements" &&
                                                availableVitals.isNotEmpty()
                                        )
                                )
                            ) {
                                item(span = { GridItemSpan(maxLineSpan) }) {
                                    Text(
                                        groupTitle,
                                        color = PrimaryText,
                                        style = MaterialTheme.typography.titleMedium,
                                        modifier = Modifier.padding(top = 8.dp, bottom = 2.dp),
                                    )
                                }
                            }
                            if (category == HealthCategory.Vitals &&
                                groupTitle == "Episodic & Targeted Measurements" &&
                                availableVitals.isNotEmpty()
                            ) {
                                item(span = { GridItemSpan(maxLineSpan) }) {
                                    FilterChip(
                                        selected = showAvailableVitals.value,
                                        onClick = { showAvailableVitals.value = !showAvailableVitals.value },
                                        label = {
                                            Text(
                                                if (showAvailableVitals.value) {
                                                    "Hide available vitals · ${availableVitals.size}"
                                                } else {
                                                    "Available Vitals (+) · ${availableVitals.size}"
                                                },
                                            )
                                        },
                                        colors = selectedChipColors,
                                    )
                                }
                            }
                            groupWidgets.forEach widgetLoop@{ widget ->
                                val widgetCategory = category ?: return@widgetLoop
                                item(span = {
                                    if (widget.title.startsWith("Wheelchair pushes · ") ||
                                        widget.title in
                                        setOf(
                                            "Activity · 7 days",
                                            "Activity intensity",
                                            "Personal trends",
                                            "Workout HR, pace, power + cadence",
                                            "Overnight vital trends",
                                        )
                                    ) {
                                        GridItemSpan(maxLineSpan)
                                    } else {
                                        GridItemSpan(1)
                                    }
                                }) {
                                    val widgetId = "${widgetCategory.name}:${widget.title}"
                                    val cardModifier =
                                        if (widget.title.startsWith("Wheelchair pushes · ") ||
                                            widget.title in
                                            setOf(
                                                "Activity · 7 days",
                                                "Activity intensity",
                                                "Personal trends",
                                                "Workout HR, pace, power + cadence",
                                                "Overnight vital trends",
                                            )
                                        ) {
                                            Modifier.fillMaxWidth().height(280.dp)
                                        } else {
                                            Modifier.fillMaxWidth().aspectRatio(1f)
                                        }
                                    Card(
                                        modifier = cardModifier.clickable { expandedWidgetId.value = widgetId },
                                        colors = CardDefaults.cardColors(containerColor = WidgetGold),
                                    ) {
                                        Box(Modifier.fillMaxSize()) {
                                            if (category == HealthCategory.Weather) {
                                                Text(
                                                    weatherBackgroundIcon(widget),
                                                    color = MutedGold.copy(alpha = 0.16f),
                                                    fontSize = 76.sp,
                                                    modifier =
                                                        Modifier
                                                            .align(
                                                                Alignment.CenterEnd,
                                                            ).padding(end = 8.dp)
                                                            .clearAndSetSemantics {},
                                                )
                                            }
                                            Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                                                WidgetCardHeader(widget.title) { expandedWidgetId.value = widgetId }
                                                val isLoading = isWidgetLoading(widget)
                                                val hasVisualization =
                                                    widget.weightTrend != null ||
                                                        widget.history.isNotEmpty() ||
                                                        widget.barItems.isNotEmpty()
                                                when {
                                                    isLoading ->
                                                        Box(
                                                            Modifier.fillMaxWidth().weight(1f),
                                                            contentAlignment = Alignment.Center,
                                                        ) {
                                                            CircularProgressIndicator(
                                                                Modifier.size(28.dp),
                                                                strokeWidth = 3.dp,
                                                            )
                                                        }
                                                    !widget.hasData && !widget.hasRecordedMetricHistory() ->
                                                        Box(
                                                            Modifier.fillMaxWidth().weight(1f),
                                                            contentAlignment = Alignment.Center,
                                                        ) {
                                                            MetricEmptyState(
                                                                category = widgetCategory,
                                                                widget = widget,
                                                                healthConnectStatus = healthConnectStatus,
                                                                historyAccessAvailable = historyAccessAvailable,
                                                                historyAccessGranted = historyAccessGranted,
                                                                permissionSettingsAvailable =
                                                                permissionSettingsAvailable,
                                                                onRequestHistoryAccess = onRequestHistoryAccess,
                                                                onOpenHealthConnectSettings =
                                                                onOpenHealthConnectSettings,
                                                                onRequestWidgetPermission =
                                                                onRequestHealthWidgetPermissions,
                                                                onOpenPermissions = ::openPermissionsPage,
                                                            )
                                                        }
                                                    widget.meter != null && widget.hasData ->
                                                        Box(
                                                            Modifier.fillMaxWidth().weight(1f),
                                                            contentAlignment = Alignment.Center,
                                                        ) {
                                                            WidgetMeterDisplay(
                                                                widget.meter,
                                                                "${widget.title}: ${widget.value ?: "No data"}",
                                                                widget.value,
                                                                Modifier.fillMaxSize(),
                                                            )
                                                        }
                                                    hasVisualization -> {
                                                        Text(
                                                            widget.value ?: "No data",
                                                            color = Gold,
                                                            style = MaterialTheme.typography.titleMedium,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis,
                                                            modifier = Modifier.padding(top = 4.dp),
                                                        )
                                                        if (widget.weightTrend != null) {
                                                            WeightTrendChart(
                                                                widget.weightTrend,
                                                                Modifier.fillMaxWidth().weight(1f),
                                                            )
                                                        } else if (widget.history.isNotEmpty()) {
                                                            Histogram(
                                                                widget.history,
                                                                Modifier.fillMaxWidth().weight(1f),
                                                                widget.historyTarget,
                                                                widget.scaleHistoryToDataRange,
                                                                showBinAverageMarkers =
                                                                    widget.title == "Heart-rate variability",
                                                            )
                                                        } else if (widget.title == "Personal trends" ||
                                                            widget.title == "Overnight vital trends"
                                                        ) {
                                                            Column(
                                                                Modifier.fillMaxWidth().weight(1f),
                                                                verticalArrangement = Arrangement.spacedBy(2.dp),
                                                            ) {
                                                                widget.barItems.forEach { item ->
                                                                    Row(
                                                                        Modifier.fillMaxWidth().weight(1f),
                                                                        verticalAlignment = Alignment.CenterVertically,
                                                                    ) {
                                                                        Text(
                                                                            item.label,
                                                                            color = SecondaryText,
                                                                            style = MaterialTheme.typography.labelSmall,
                                                                            modifier = Modifier.weight(0.28f),
                                                                            maxLines = 1,
                                                                        )
                                                                        Text(
                                                                            item.detail,
                                                                            color = PrimaryText,
                                                                            style = MaterialTheme.typography.labelSmall,
                                                                            modifier = Modifier.weight(0.72f),
                                                                            maxLines =
                                                                                if (widget.title ==
                                                                                    "Overnight vital trends"
                                                                                ) {
                                                                                    2
                                                                                } else {
                                                                                    1
                                                                                },
                                                                            overflow = TextOverflow.Ellipsis,
                                                                        )
                                                                    }
                                                                }
                                                            }
                                                        } else {
                                                            Column(
                                                                Modifier.fillMaxWidth().weight(1f),
                                                                verticalArrangement = Arrangement.spacedBy(4.dp),
                                                            ) {
                                                                val displayedItems =
                                                                    if (widget.title.startsWith(
                                                                            "Wheelchair pushes · ",
                                                                        )
                                                                    ) {
                                                                        widget.barItems
                                                                    } else {
                                                                        widget.barItems.take(3)
                                                                    }
                                                                displayedItems.forEach { item ->
                                                                    Row(
                                                                        Modifier
                                                                            .fillMaxWidth()
                                                                            .weight(
                                                                                1f,
                                                                            ).background(
                                                                                CardGold,
                                                                                MaterialTheme.shapes.small,
                                                                            ).padding(horizontal = 4.dp),
                                                                        verticalAlignment = Alignment.CenterVertically,
                                                                    ) {
                                                                        Text(
                                                                            item.label,
                                                                            color = SecondaryText,
                                                                            style = MaterialTheme.typography.labelSmall,
                                                                            modifier = Modifier.weight(0.28f),
                                                                            maxLines = 1,
                                                                        )
                                                                        Box(
                                                                            Modifier
                                                                                .weight(
                                                                                    0.72f,
                                                                                ).fillMaxHeight()
                                                                                .background(
                                                                                    MutedGold.copy(alpha = 0.16f),
                                                                                    MaterialTheme.shapes.small,
                                                                                ),
                                                                            contentAlignment = Alignment.CenterStart,
                                                                        ) {
                                                                            Box(
                                                                                Modifier
                                                                                    .fillMaxWidth(
                                                                                        item.fraction.coerceIn(0f, 1f),
                                                                                    ).fillMaxHeight()
                                                                                    .background(
                                                                                        MutedGold.copy(alpha = 0.35f),
                                                                                        MaterialTheme.shapes.small,
                                                                                    ),
                                                                            )
                                                                            Text(
                                                                                item.detail,
                                                                                color = PrimaryText,
                                                                                style =
                                                                                    MaterialTheme.typography.labelSmall,
                                                                                maxLines = 1,
                                                                                overflow = TextOverflow.Ellipsis,
                                                                                modifier =
                                                                                    Modifier.padding(
                                                                                        horizontal = 4.dp,
                                                                                    ),
                                                                            )
                                                                        }
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                    else ->
                                                        Box(
                                                            Modifier.fillMaxWidth().weight(1f),
                                                            contentAlignment = Alignment.Center,
                                                        ) {
                                                            Text(
                                                                widget.value ?: "No data",
                                                                color = Gold,
                                                                style = MaterialTheme.typography.headlineSmall,
                                                                textAlign =
                                                                    androidx.compose.ui.text.style.TextAlign.Center,
                                                            )
                                                        }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        if (category == HealthCategory.Body && bodySnapshotWidgets.isNotEmpty()) {
                            item(span = { GridItemSpan(maxLineSpan) }) {
                                Card(
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = CardDefaults.cardColors(containerColor = WidgetGold),
                                ) {
                                    Column(
                                        Modifier.fillMaxWidth().padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        WidgetCardHeader("Body snapshot") {
                                            bodySnapshotInfoVisible.value = true
                                        }
                                        Text(
                                            "Reference measures · source attribution stays with each row.",
                                            color = SecondaryText,
                                            style = MaterialTheme.typography.labelSmall,
                                        )
                                        val emptyBodyMetric =
                                            bodySnapshotWidgets
                                                .firstOrNull { row ->
                                                    if (row.hasData || isWidgetLoading(row)) {
                                                        false
                                                    } else {
                                                        when (
                                                            metricEmptyStateKind(
                                                                HealthCategory.Body,
                                                                healthConnectStatus,
                                                                row.hasPermission,
                                                                historyAccessAvailable,
                                                                historyAccessGranted,
                                                                row.title,
                                                                row.unavailableReason,
                                                            )
                                                        ) {
                                                            MetricEmptyStateKind.ProviderUnavailable,
                                                            MetricEmptyStateKind.ProviderUpdateRequired,
                                                            MetricEmptyStateKind.PermissionNeeded,
                                                            MetricEmptyStateKind.OlderHistoryRestricted,
                                                            -> true
                                                            MetricEmptyStateKind.AndroidOnly,
                                                            MetricEmptyStateKind.NoRecords,
                                                            MetricEmptyStateKind.DataUnavailable,
                                                            -> false
                                                        }
                                                    }
                                                }
                                        bodySnapshotWidgets
                                            .sortedBy { bodySnapshotMetricOrder(it.title) }
                                            .forEach { row ->
                                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                                    WidgetCardHeader(row.title) {
                                                        expandedWidgetId.value =
                                                            widgetVisibilityKey(HealthCategory.Body, row)
                                                    }
                                                    Text(
                                                        row.value ?: if (isWidgetLoading(row)) {
                                                            "Loading…"
                                                        } else {
                                                            metricEmptyStateMessage(
                                                                metricEmptyStateKind(
                                                                    HealthCategory.Body,
                                                                    healthConnectStatus,
                                                                    row.hasPermission,
                                                                    historyAccessAvailable,
                                                                    historyAccessGranted,
                                                                    row.title,
                                                                    row.unavailableReason,
                                                                ),
                                                                HealthCategory.Body,
                                                                row.supportingText,
                                                            )
                                                        },
                                                        color = if (row.value == null) SecondaryText else Gold,
                                                        style = MaterialTheme.typography.bodyMedium,
                                                    )
                                                    row.source?.let {
                                                        Text(
                                                            "Source: $it",
                                                            color = SecondaryText,
                                                            style = MaterialTheme.typography.labelSmall,
                                                        )
                                                    }
                                                    row.updatedAt?.let {
                                                        Text(
                                                            "Updated: $it",
                                                            color = SecondaryText,
                                                            style = MaterialTheme.typography.labelSmall,
                                                        )
                                                    }
                                                }
                                            }
                                        emptyBodyMetric?.let { row ->
                                            MetricEmptyState(
                                                category = HealthCategory.Body,
                                                widget = row,
                                                healthConnectStatus = healthConnectStatus,
                                                historyAccessAvailable = historyAccessAvailable,
                                                historyAccessGranted = historyAccessGranted,
                                                permissionSettingsAvailable = permissionSettingsAvailable,
                                                onRequestHistoryAccess = onRequestHistoryAccess,
                                                onOpenHealthConnectSettings = onOpenHealthConnectSettings,
                                                onRequestWidgetPermission = onRequestHealthWidgetPermissions,
                                                onOpenPermissions = ::openPermissionsPage,
                                                showMessage = false,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
            NavigationBar(
                modifier = Modifier.fillMaxWidth(),
                containerColor = BlackGold,
                tonalElevation = 0.dp,
            ) {
                footerDestinations.forEach { (name, tabIndex) ->
                    NavigationBarItem(
                        selected =
                            selectedTab.intValue == tabIndex ||
                                (name == "Activity" && selectedTab.intValue == activityTab),
                        onClick = { selectedTab.intValue = tabIndex },
                        icon = {
                            Text(
                                when (name) {
                                    "Overview" -> "⌂"
                                    "Activity", "Movement" -> "↗"
                                    "Sleep" -> "☾"
                                    "Vitals" -> "♡"
                                    "For review" -> "✓"
                                    "Body" -> "◉"
                                    "Wellness" -> "✦"
                                    "Weather" -> "☀"
                                    "Journal" -> "▤"
                                    "お薬手帳 · Medication" -> "＋"
                                    "Settings" -> "⚙"
                                    else -> "◇"
                                },
                                modifier = Modifier.clearAndSetSemantics {},
                            )
                        },
                        label = { Text(name) },
                    )
                }
                NavigationBarItem(
                    selected = moreNavigationSelected,
                    onClick = { selectedTab.intValue = moreLandingTab },
                    icon = { Text("⋯", modifier = Modifier.clearAndSetSemantics {}) },
                    label = { Text("More") },
                )
            }
            val expandedWidgetEntry =
                allWidgets.firstOrNull { (widgetCategory, widget) ->
                    widgetVisibilityKey(widgetCategory, widget) == expandedWidgetId.value
                }
            expandedWidgetEntry?.let { (widgetCategory, widget) ->
                AlertDialog(
                    onDismissRequest = { expandedWidgetId.value = null },
                    containerColor = HealthPalette.navy,
                    title = { Text(widget.title, color = PrimaryText) },
                    text = {
                        Column(
                            Modifier.verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            if (isWidgetLoading(widget)) {
                                Text("Loading…", color = SecondaryText, style = MaterialTheme.typography.bodySmall)
                            } else if (!widget.hasData) {
                                MetricEmptyState(
                                    category = widgetCategory,
                                    widget = widget,
                                    healthConnectStatus = healthConnectStatus,
                                    historyAccessAvailable = historyAccessAvailable,
                                    historyAccessGranted = historyAccessGranted,
                                    permissionSettingsAvailable = permissionSettingsAvailable,
                                    onRequestHistoryAccess = onRequestHistoryAccess,
                                    onOpenHealthConnectSettings = onOpenHealthConnectSettings,
                                    onRequestWidgetPermission = onRequestHealthWidgetPermissions,
                                    onOpenPermissions = ::openPermissionsPage,
                                )
                            } else {
                                Text(
                                    widget.value ?: "No data",
                                    color = Gold,
                                    style = MaterialTheme.typography.headlineSmall,
                                )
                            }
                            widget.supportingText?.let { Text(it, color = SecondaryText) }
                            widget.meter?.takeIf { widget.hasData }?.let { meter ->
                                WidgetMeterDisplay(
                                    meter,
                                    "${widget.title}: ${widget.value ?: "No data"}",
                                    modifier = Modifier.fillMaxWidth().height(200.dp),
                                )
                            }
                            widget.goalText?.let { Text(it, color = SecondaryText) }
                            widget.reviewNote?.let { Text(it, color = SecondaryText) }
                            widget.source?.let { Text("Source: $it", color = SecondaryText) }
                            widget.updatedAt?.let { Text("Updated: $it", color = SecondaryText) }
                            widget.vitalHistory?.let { days ->
                                Text(
                                    "Recent ${days.size}-day history · local dates, oldest first",
                                    color = SecondaryText,
                                )
                                Text(
                                    "Each entry is an individual reading. Missing dates mean no reading was returned; values are not averaged or interpolated.",
                                    color = SecondaryText,
                                )
                                Text(
                                    "Health Connect may limit older records by its history-access permission. " +
                                        "If supported, use Settings → Permissions → Allow older history access when expected readings are missing.",
                                    color = SecondaryText,
                                )
                                days.forEach { day ->
                                    Text(
                                        day.date.format(DateTimeFormatter.ofPattern("EEE, MMM d")),
                                        color = PrimaryText,
                                        style = MaterialTheme.typography.titleSmall,
                                    )
                                    if (day.measurements.isEmpty()) {
                                        Text("No recorded readings", color = SecondaryText)
                                    } else {
                                        day.measurements.forEach { measurement ->
                                            val time =
                                                measurement.measuredAt
                                                    .atZone(ZoneId.systemDefault())
                                                    .format(DateTimeFormatter.ofPattern("HH:mm:ss z"))
                                            Text(
                                                "$time · ${measurement.value} · ${measurement.source}",
                                                color = SecondaryText,
                                            )
                                        }
                                    }
                                }
                            }
                            if (widget.sourceComparisons.isNotEmpty()) {
                                Text("Nearby readings of this metric (within 5 min):", color = SecondaryText)
                                Text(
                                    "Readings are kept separate; no source is selected as correct or medically preferred.",
                                    color = SecondaryText,
                                )
                                Row(
                                    Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    widget.sourceComparisons.forEach { reading ->
                                        Column(
                                            Modifier
                                                .width(
                                                    190.dp,
                                                ).border(
                                                    BorderStroke(1.dp, MutedGold),
                                                    MaterialTheme.shapes.small,
                                                ).padding(8.dp),
                                            verticalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Text(
                                                reading.value,
                                                color = PrimaryText,
                                                style = MaterialTheme.typography.titleSmall,
                                            )
                                            Text("Source: ${reading.sourceLabel}", color = SecondaryText)
                                            Text(
                                                reading.timestampLabel ?: reading.measuredAt.toString(),
                                                color = SecondaryText,
                                            )
                                            reading.conversionNote?.let {
                                                Text(
                                                    "Conversion: $it",
                                                    color = SecondaryText,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            if (widget.history.isNotEmpty() && widget.historySourcesAvailable) {
                                Text("Source by interval (overlapping readings may combine):", color = SecondaryText)
                                widget.history.filter { it.hasValue }.forEach { bar ->
                                    Text(
                                        "${bar.label ?: "Interval"}: ${bar.sourceSummary ?: "source unavailable"}",
                                        color = SecondaryText,
                                    )
                                }
                            } else if (widget.history.isNotEmpty() && widget.historySourceAttributionRelevant) {
                                Text(
                                    "History may combine multiple sources; source attribution by interval is unavailable.",
                                    color = SecondaryText,
                                )
                            }
                            widget.barItems.forEach { item ->
                                if (widget.title == "Personal trends") {
                                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                        Text(item.label, color = SecondaryText, modifier = Modifier.weight(0.3f))
                                        Text(item.detail, color = PrimaryText, modifier = Modifier.weight(0.7f))
                                    }
                                } else {
                                    Row(
                                        Modifier
                                            .fillMaxWidth()
                                            .height(
                                                28.dp,
                                            ).background(CardGold, MaterialTheme.shapes.small)
                                            .padding(horizontal = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(item.label, color = SecondaryText, modifier = Modifier.weight(0.3f))
                                        Box(
                                            Modifier
                                                .weight(
                                                    0.7f,
                                                ).fillMaxHeight()
                                                .background(
                                                    MutedGold.copy(alpha = 0.16f),
                                                    MaterialTheme.shapes.small,
                                                ),
                                        ) {
                                            Box(
                                                Modifier
                                                    .fillMaxWidth(
                                                        item.fraction,
                                                    ).fillMaxHeight()
                                                    .background(
                                                        MutedGold.copy(alpha = 0.4f),
                                                        MaterialTheme.shapes.small,
                                                    ),
                                            )
                                            Text(
                                                item.detail,
                                                color = PrimaryText,
                                                style = MaterialTheme.typography.labelSmall,
                                                modifier =
                                                    Modifier
                                                        .align(
                                                            Alignment.CenterStart,
                                                        ).padding(horizontal = 4.dp),
                                            )
                                        }
                                    }
                                }
                            }
                            widget.weightTrend?.let { trend ->
                                Text(
                                    "Dots: recorded weights · line: 7-local-day median with ≥3 readings from one source · no values are interpolated",
                                    color = SecondaryText,
                                )
                                WeightTrendChart(trend, Modifier.fillMaxWidth().height(180.dp))
                                trend.points.forEach { point ->
                                    Text(
                                        "${weightTrendTimestamp(
                                            point.timeMillis,
                                        )} · ${"%.1f".format(
                                            point.kilograms,
                                        )} kg · ${point.source ?: "source unavailable"}",
                                        color = SecondaryText,
                                    )
                                }
                                trend.rollingMedians.forEach { point ->
                                    Text(
                                        "${weightTrendTimestamp(
                                            point.timeMillis,
                                        )} · 7-day same-source median ${"%.1f".format(
                                            point.kilograms,
                                        )} kg · ${point.source ?: point.sourceIdentity}",
                                        color = SecondaryText,
                                    )
                                }
                            }
                            if (widget.history.isNotEmpty()) {
                                widget.historyLabel?.let { label ->
                                    val includesAverage =
                                        label.contains("avg", ignoreCase = true) ||
                                            label.contains("mean", ignoreCase = true)
                                    Text(
                                        if (widget.historyTarget == null &&
                                            !includesAverage
                                        ) {
                                            "$label · thin line marks the average"
                                        } else {
                                            label
                                        },
                                        color = SecondaryText,
                                    )
                                }
                                if (widget.historyTarget != null) {
                                    Text(
                                        "Dimmer sections are below your ${widget.historyTarget.roundToInt()} target; brighter sections are above. A thin line marks the average.",
                                        color = SecondaryText,
                                    )
                                }
                                Histogram(
                                    widget.history,
                                    Modifier.fillMaxWidth().height(180.dp),
                                    widget.historyTarget,
                                    widget.scaleHistoryToDataRange,
                                    showBinAverageMarkers = widget.title == "Heart-rate variability",
                                )
                            }
                            if (widget.title == "Heart-rate variability" && widget.history.isNotEmpty()) {
                                Text(
                                    "Previous ${widget.history.size} complete local dates · daily RMSSD min / average / max in milliseconds. Missing dates are not filled.",
                                    color = SecondaryText,
                                )
                                widget.history.forEach { bar ->
                                    val summary =
                                        if (bar.hasValue) {
                                            "${"%.0f".format(
                                                bar.min,
                                            )} / ${"%.0f".format(bar.average)} / ${"%.0f".format(bar.max)} ms"
                                        } else {
                                            "No recorded readings"
                                        }
                                    Text("${bar.label}: $summary", color = SecondaryText)
                                }
                            }
                        }
                    },
                    confirmButton = { WhiteTextButton(onClick = { expandedWidgetId.value = null }) { Text("Close") } },
                )
            }
            if (bodySnapshotInfoVisible.value) {
                AlertDialog(
                    onDismissRequest = { bodySnapshotInfoVisible.value = false },
                    containerColor = HealthPalette.navy,
                    title = { Text("Body snapshot", color = PrimaryText) },
                    text = {
                        Text(
                            "Static and infrequent measures stay in separate rows. " +
                                "Each row keeps its own source and update time. " +
                                "Adult BMI uses the latest eligible weight and height records; " +
                                "the reference weight range uses height only. " +
                                "Both are population references, not a diagnosis or personal target. " +
                                "Use a row's info control for record details and conversions.",
                            color = SecondaryText,
                        )
                    },
                    confirmButton = {
                        WhiteTextButton(
                            onClick = { bodySnapshotInfoVisible.value = false },
                        ) {
                            Text("Close")
                        }
                    },
                )
            }
            val activityDetail = autoActivities.firstOrNull { it.id == activityDetailId.value }
            activityDetail?.let { activity ->
                AlertDialog(
                    onDismissRequest = { activityDetailId.value = null },
                    containerColor = HealthPalette.navy,
                    title = { Text("${activity.type} · details") },
                    text = {
                        Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState())) {
                            Text("${activity.startLabel} – ${activity.endLabel}", color = SecondaryText)
                            Text(
                                "${(activity.distanceMeters / 100.0).roundToInt() / 10.0} km · ${(activity.endMillis - activity.startMillis) / 60_000} min",
                            )
                            Text(
                                "Source: ${if (activity.isManual) "Manual entry" else "On-device activity detection"}",
                                color = SecondaryText,
                            )
                            activity.graphSamples
                                .mapNotNull { sample ->
                                    sample.speedMetersPerSecond?.let {
                                        sample.timeMillis to
                                            it * 3.6
                                    }
                                }.takeIf { it.isNotEmpty() }
                                ?.let { ActivityLineGraph("Speed", it, "km/h") }
                            activity.graphSamples
                                .mapNotNull { sample ->
                                    sample.altitudeMeters?.let {
                                        sample.timeMillis to
                                            it
                                    }
                                }.takeIf { it.isNotEmpty() }
                                ?.let { ActivityLineGraph("Altitude", it, "m") }
                        }
                    },
                    confirmButton = { WhiteTextButton(onClick = { activityDetailId.value = null }) { Text("Close") } },
                )
            }
            val workoutDetail = healthConnectWorkouts.firstOrNull { it.id == workoutDetailId.value }
            workoutDetail?.let { workout ->
                AlertDialog(
                    onDismissRequest = { workoutDetailId.value = null },
                    containerColor = HealthPalette.navy,
                    title = { Text("${workout.title ?: workout.type} · details") },
                    text = {
                        Column(Modifier.heightIn(max = 460.dp).verticalScroll(rememberScrollState())) {
                            Text("${workout.startLabel} – ${workout.endLabel}")
                            Text(formatDurationMinutes(workout.durationMinutes))
                            workout.distanceKilometers?.let { Text("Distance: ${"%.1f".format(it)} km") }
                            workout.energyKilocalories?.let { Text("Energy: ${it.toInt()} kcal") }
                            Text("Source: ${workout.source} · Health Connect · read-only", color = SecondaryText)
                            workout.plannedExerciseSessionId?.let { plannedId ->
                                val plan = healthConnectPlannedWorkouts.firstOrNull { it.id == plannedId }
                                Text(
                                    plan?.let {
                                        "Explicitly linked planned session: " +
                                            (it.title?.takeIf(String::isNotBlank) ?: it.type)
                                    }
                                        ?: "This session records an explicit planned-exercise link; " +
                                        "plan details are unavailable.",
                                    color = SecondaryText,
                                )
                            }
                            Text(
                                "Laps (${workout.laps.size})",
                                color = PrimaryText,
                                style = MaterialTheme.typography.titleSmall,
                            )
                            if (workout.laps.isEmpty()) {
                                Text("No lap records returned.", color = SecondaryText)
                            } else {
                                workout.laps.forEach { lap ->
                                    val length = lap.lengthMeters?.let { " · ${"%.1f".format(it)} m" }.orEmpty()
                                    Text(
                                        "Lap ${lap.number} · ${formatDurationSeconds(lap.durationSeconds)}$length",
                                        color = SecondaryText,
                                    )
                                    Text("${lap.startLabel} – ${lap.endLabel}", color = SecondaryText)
                                }
                            }
                            Text(
                                "Segments (${workout.segments.size})",
                                color = PrimaryText,
                                style = MaterialTheme.typography.titleSmall,
                            )
                            if (workout.segments.isEmpty()) {
                                Text("No segment records returned.", color = SecondaryText)
                            } else {
                                workout.segments.forEach { segment ->
                                    val details =
                                        listOfNotNull(
                                            segment.repetitions?.let { "$it reps" },
                                            segment.weightKilograms?.let { "${"%.1f".format(it)} kg" },
                                            segment.setIndex?.let { "recorded set index $it" },
                                            segment.rateOfPerceivedExertion?.let { "RPE ${"%.1f".format(it)}/10" },
                                        ).joinToString(" · ")
                                    Text(
                                        listOfNotNull(
                                            "${segment.type} · ${formatDurationSeconds(segment.durationSeconds)}",
                                            details.takeIf(String::isNotEmpty),
                                        ).joinToString(" · "),
                                        color = SecondaryText,
                                    )
                                    Text("${segment.startLabel} – ${segment.endLabel}", color = SecondaryText)
                                }
                            }
                        }
                    },
                    confirmButton = { WhiteTextButton(onClick = { workoutDetailId.value = null }) { Text("Close") } },
                )
            }
            val editingActivity = autoActivities.firstOrNull { it.id == editingActivityId.value }
            if (editingActivityId.value == manualActivityId || editingActivity != null) {
                AlertDialog(
                    onDismissRequest = { editingActivityId.value = null },
                    containerColor = HealthPalette.navy,
                    title = { Text(if (editingActivity == null) "Add activity" else "Edit activity") },
                    text = {
                        Column {
                            Row {
                                listOf("Walk", "Run", "Cycle").forEach { type ->
                                    WhiteTextButton(onClick = { editorType.value = type }) {
                                        Text(if (editorType.value == type) "✓ $type" else type)
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = editorStart.value,
                                onValueChange = { editorStart.value = it },
                                label = { Text("Start · YYYY-MM-DD HH:mm") },
                                singleLine = true,
                            )
                            OutlinedTextField(
                                value = editorEnd.value,
                                onValueChange = { editorEnd.value = it },
                                label = { Text("End · YYYY-MM-DD HH:mm") },
                                singleLine = true,
                            )
                            OutlinedTextField(
                                value = editorDistance.value,
                                onValueChange = { editorDistance.value = it },
                                label = { Text("Distance (km)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                singleLine = true,
                            )
                            OutlinedTextField(
                                value = editorContextNote.value,
                                onValueChange = { editorContextNote.value = limitActivityContextNote(it) },
                                label = { Text("Optional note · 500 characters max") },
                                maxLines = 4,
                            )
                            editorError.value?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                        }
                    },
                    confirmButton = {
                        WhiteTextButton(onClick = {
                            val error =
                                onSaveAutoActivity(
                                    AutoActivityDraft(
                                        editingActivity?.id,
                                        editorType.value,
                                        editorStart.value,
                                        editorEnd.value,
                                        editorDistance.value,
                                        editorContextNote.value,
                                    ),
                                )
                            if (error == null) editingActivityId.value = null else editorError.value = error
                        }) { Text("Save") }
                    },
                    dismissButton = {
                        WhiteTextButton(
                            onClick = { editingActivityId.value = null },
                        ) { Text("Cancel") }
                    },
                )
            }
            editingDailyContextDate.value?.let { date ->
                DailyContextEditor(
                    entry = dailyContextEntries[date] ?: DailyContextEntry(date),
                    onDismiss = { editingDailyContextDate.value = null },
                    onSave = { entry ->
                        if (onSaveDailyContext(entry)) {
                            editingDailyContextDate.value = null
                            true
                        } else {
                            false
                        }
                    },
                )
            }
            deletingDailyContextDate.value?.let { date ->
                ConfirmationDialog(
                    title = "Delete daily context?",
                    text = {
                        Column {
                            Text(
                                "This permanently deletes the context recorded for ${date.format(
                                    DateTimeFormatter.ofPattern("MMM d, yyyy"),
                                )}.",
                            )
                            dailyContextDeleteError.value?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                        }
                    },
                    confirmLabel = "Delete",
                    onConfirm = {
                        if (onDeleteDailyContext(date)) {
                            deletingDailyContextDate.value = null
                        } else {
                            dailyContextDeleteError.value = "The saved context could not be deleted."
                        }
                    },
                    onDismissRequest = { deletingDailyContextDate.value = null },
                )
            }
            if (clearDailyContextRequested.value) {
                ConfirmationDialog(
                    title = "Clear all context entries?",
                    text = {
                        Column {
                            Text(
                                "This permanently deletes all locally stored daily context entries. " +
                                    "Health Connect records are not changed.",
                            )
                            clearDailyContextError.value?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                        }
                    },
                    confirmLabel = "Clear all",
                    onConfirm = {
                        if (onClearDailyContext()) {
                            clearDailyContextRequested.value = false
                        } else {
                            clearDailyContextError.value = "The saved context could not be cleared."
                        }
                    },
                    onDismissRequest = { clearDailyContextRequested.value = false },
                )
            }
            if (clearMusicListeningDataRequested.value) {
                ConfirmationDialog(
                    title = "Clear listening history?",
                    text = {
                        Text(
                            "This permanently deletes the locally stored listening totals for the last 30 days.",
                        )
                    },
                    confirmLabel = "Clear history",
                    onConfirm = {
                        onClearMusicListeningData()
                        clearMusicListeningDataRequested.value = false
                    },
                    onDismissRequest = { clearMusicListeningDataRequested.value = false },
                )
            }
            if (clearTrackingDataRequested.value) {
                ConfirmationDialog(
                    title = "Clear tracking data?",
                    text = {
                        Text(
                            "This stops tracking and permanently deletes saved location samples and all detected activities.",
                        )
                    },
                    confirmLabel = "Clear data",
                    onConfirm = {
                        onClearTrackingData()
                        clearTrackingDataRequested.value = false
                    },
                    onDismissRequest = { clearTrackingDataRequested.value = false },
                )
            }
            autoActivities.firstOrNull { it.id == deletingActivityId.value }?.let { activity ->
                ConfirmationDialog(
                    title = "Delete activity?",
                    text = { Text("This permanently removes the saved activity from this device.") },
                    confirmLabel = "Delete",
                    onConfirm = {
                        onDeleteAutoActivity(activity.id)
                        deletingActivityId.value = null
                    },
                    onDismissRequest = { deletingActivityId.value = null },
                )
            }
            medicationEntries.firstOrNull { it.id == deletingMedicationId.value }?.let { entry ->
                ConfirmationDialog(
                    title = "Delete imported record?",
                    text = { Text("This removes ${entry.name} and its recorded dose statuses from this device.") },
                    confirmLabel = "Delete",
                    onConfirm = {
                        onDeleteMedicationEntry(entry.id)
                        deletingMedicationId.value = null
                    },
                    onDismissRequest = { deletingMedicationId.value = null },
                )
            }
            medicationEntries.firstOrNull { it.id == editingReminderId.value }?.let { entry ->
                AlertDialog(
                    onDismissRequest = { editingReminderId.value = null },
                    containerColor = HealthPalette.navy,
                    title = { Text("Set medication reminders") },
                    text = {
                        Column(Modifier.verticalScroll(rememberScrollState())) {
                            Text(
                                "Enter the confirmed course dates and reminder times yourself. These reminders are not dosing advice.",
                                color = SecondaryText,
                            )
                            OutlinedTextField(
                                value = reminderStartDate.value,
                                onValueChange = { reminderStartDate.value = it },
                                label = { Text("Start date · YYYY-MM-DD") },
                                singleLine = true,
                            )
                            OutlinedTextField(
                                value = reminderEndDate.value,
                                onValueChange = { reminderEndDate.value = it },
                                label = { Text("End date · YYYY-MM-DD") },
                                singleLine = true,
                            )
                            OutlinedTextField(
                                value = reminderTimes.value,
                                onValueChange = { reminderTimes.value = it },
                                label = { Text("Daily times · HH:mm, separated by commas") },
                                singleLine = true,
                            )
                            reminderError.value?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                        }
                    },
                    confirmButton = {
                        WhiteTextButton(
                            onClick = {
                                val plan =
                                    runCatching {
                                        createMedicationReminderPlan(
                                            reminderStartDate.value,
                                            reminderEndDate.value,
                                            reminderTimes.value,
                                        )
                                    }.getOrElse {
                                        reminderError.value = it.message ?: "Check the reminder schedule."
                                        null
                                    }
                                if (plan != null) {
                                    val error = onSaveMedicationReminder(entry.id, plan)
                                    if (error == null) editingReminderId.value = null else reminderError.value = error
                                }
                            },
                        ) {
                            Text("Save reminders")
                        }
                    },
                    dismissButton = {
                        WhiteTextButton(
                            onClick = { editingReminderId.value = null },
                        ) { Text("Cancel") }
                    },
                )
            }
        }
    }
}

@Composable
private fun DailyContextEditor(
    entry: DailyContextEntry,
    onDismiss: () -> Unit,
    onSave: (DailyContextEntry) -> Boolean,
) {
    val illness = remember(entry) { mutableStateOf(entry.illness) }
    val stress = remember(entry) { mutableStateOf(entry.stress) }
    val caffeine = remember(entry) { mutableStateOf(entry.caffeine) }
    val alcohol = remember(entry) { mutableStateOf(entry.alcohol) }
    val unusualRoutine = remember(entry) { mutableStateOf(entry.unusualRoutine) }
    val note = remember(entry) { mutableStateOf(entry.note.orEmpty()) }
    val energyRating = remember(entry) { mutableStateOf(entry.energyRating) }
    val error = remember(entry) { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = HealthPalette.navy,
        title = { Text("Daily context · ${entry.date.format(DateTimeFormatter.ofPattern("MMM d, yyyy"))}") },
        text = {
            Column(Modifier.heightIn(max = 520.dp).verticalScroll(rememberScrollState())) {
                Text(
                    "Optional check-in. Not recorded is different from No. " +
                        "Context is not inferred from sensors or medication schedules.",
                    color = SecondaryText,
                )
                DailyContextAnswer("Illness", illness.value) { illness.value = it }
                DailyContextAnswer("Stress", stress.value) { stress.value = it }
                DailyContextAnswer("Caffeine", caffeine.value) { caffeine.value = it }
                DailyContextAnswer("Alcohol", alcohol.value) { alcohol.value = it }
                DailyContextAnswer("Unusual routine", unusualRoutine.value) { unusualRoutine.value = it }
                DailyContextEnergyAnswer(energyRating.value) { energyRating.value = it }
                OutlinedTextField(
                    value = note.value,
                    onValueChange = { note.value = it.take(500) },
                    label = { Text("Optional note / symptoms · 500 characters max") },
                    maxLines = 4,
                )
                error.value?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            }
        },
        confirmButton = {
            WhiteTextButton(
                onClick = {
                    val updated =
                        entry.copy(
                            illness = illness.value,
                            stress = stress.value,
                            caffeine = caffeine.value,
                            alcohol = alcohol.value,
                            unusualRoutine = unusualRoutine.value,
                            energyRating = energyRating.value,
                            note = note.value.trim().takeIf(String::isNotEmpty),
                        )
                    if (!dailyContextHasContent(updated)) {
                        error.value =
                            "Record at least one answer, energy rating, or note. Unanswered fields stay unknown."
                    } else if (onSave(updated)) {
                        onDismiss()
                    } else {
                        error.value = "The context entry could not be saved."
                    }
                },
            ) {
                Text("Save")
            }
        },
        dismissButton = { WhiteTextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun DailyContextAnswer(
    label: String,
    answer: Boolean?,
    onAnswer: (Boolean?) -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(top = 8.dp)) {
        Text(label, color = PrimaryText, style = MaterialTheme.typography.labelLarge)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf<Pair<String, Boolean?>>(
                "Not recorded" to null,
                "No" to false,
                "Yes" to true,
            ).forEach { (text, value) ->
                FilterChip(
                    selected = answer == value,
                    onClick = { onAnswer(value) },
                    label = { Text(text) },
                )
            }
        }
    }
}

@Composable
private fun DailyContextEnergyAnswer(
    rating: Int?,
    onRating: (Int?) -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(top = 8.dp)) {
        Text("Energy (self-reported · 1 low–5 high)", color = PrimaryText, style = MaterialTheme.typography.labelLarge)
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            FilterChip(
                selected = rating == null,
                onClick = { onRating(null) },
                label = { Text("Not recorded") },
            )
            (1..5).forEach { value ->
                FilterChip(
                    selected = rating == value,
                    onClick = { onRating(value) },
                    label = { Text(value.toString()) },
                )
            }
        }
    }
}

private fun weatherBackgroundIcon(widget: HealthWidget): String =
    when (widget.title) {
        "Current conditions" -> "☁"
        "Temperature · 24h" -> "°"
        "Pressure · 24h" -> "↕"
        else -> ""
    }

private fun HealthCategory.loadingWidgetTitles(): List<String> =
    when (this) {
        HealthCategory.Activity ->
            listOf(
                "Steps today",
                "7-day steps average",
                "Distance",
                "Active calories",
                "Total calories",
                "Floors climbed",
                "Elevation gained",
                "Exercise",
                "Recent workouts",
                "Workouts this week",
                "Activity intensity",
                "Workout HR, pace, power + cadence",
                "Activity · 7 days",
                "Wheelchair pushes · 7 days",
            )
        HealthCategory.Sleep ->
            listOf(
                "Last sleep",
                "Sleep average",
                "Sleep timing consistency",
                "Exercise + next sleep",
                "Daily context + sleep + vitals · exploratory",
                "Sleep + next-morning vitals · exploratory",
                "Workout days + next-night sleep · exploratory",
            )
        HealthCategory.Vitals ->
            listOf(
                "Personal trends",
                "Heart rate",
                "Heart-rate variability",
                "Last night's HRV",
                "Resting heart rate",
                "Blood pressure",
                "Pulse pressure",
                "Blood glucose",
                "Oxygen saturation",
                "Respiratory rate",
                "Body temperature",
                "VO₂ max",
            )
        HealthCategory.Body ->
            listOf(
                "Weight",
                "Height",
                "Body fat",
                "Lean body mass",
                "Bone mass",
                "Body water mass",
                "Basal metabolic rate",
                "Adult BMI",
                "Adult BMI reference weight range",
                "Weight change · 90d",
                "Body fat · 90d",
                "Lean mass · 90d",
            )
        HealthCategory.Wellness ->
            listOf(
                "Sleep + app use · 24h",
                "Screen time today",
                "Notifications today",
                "Top apps today",
                "Screen time this week",
                "Noisiest apps today",
                "Noisiest apps this week",
                "Hydration logged · 7d",
                "Nutrition logged · 7d",
                "Caffeine timing + sleep · exploratory",
                "Mindfulness sessions · 7d",
            )
        HealthCategory.Weather ->
            listOf(
                "Current conditions",
                "Temperature · 24h",
                "Pressure · 24h",
                "Weather + sleep · exploratory",
            )
    }

@Composable
private fun MetricEmptyState(
    category: HealthCategory,
    widget: HealthWidget,
    healthConnectStatus: HealthConnectStatus,
    historyAccessAvailable: Boolean,
    historyAccessGranted: Boolean,
    permissionSettingsAvailable: Boolean,
    onRequestHistoryAccess: () -> Unit,
    onOpenHealthConnectSettings: (Boolean) -> Unit,
    onRequestWidgetPermission: (HealthCategory, HealthWidget) -> Unit,
    onOpenPermissions: () -> Unit,
    modifier: Modifier = Modifier.fillMaxWidth(),
    showMessage: Boolean = true,
) {
    val kind =
        metricEmptyStateKind(
            category,
            healthConnectStatus,
            widget.hasPermission,
            historyAccessAvailable,
            historyAccessGranted,
            widget.title,
            widget.unavailableReason,
        )
    Column(
        modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        if (showMessage) {
            Text(
                metricEmptyStateMessage(kind, category, widget.supportingText),
                color = SecondaryText,
                style = MaterialTheme.typography.bodySmall,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
        when (kind) {
            MetricEmptyStateKind.ProviderUnavailable ->
                WhiteTextButton(onClick = { onOpenHealthConnectSettings(false) }) { Text("Install or enable") }
            MetricEmptyStateKind.ProviderUpdateRequired ->
                WhiteTextButton(onClick = { onOpenHealthConnectSettings(true) }) { Text("Update Health Connect") }
            MetricEmptyStateKind.PermissionNeeded ->
                when {
                    isHealthConnectMetric(category, widget.title) ->
                        WhiteTextButton(onClick = { onRequestWidgetPermission(category, widget) }) { Text("Grant") }
                    permissionSettingsAvailable ->
                        WhiteTextButton(onClick = onOpenPermissions) { Text("Open permissions") }
                }
            MetricEmptyStateKind.OlderHistoryRestricted ->
                WhiteTextButton(onClick = onRequestHistoryAccess) { Text("Allow older history") }
            MetricEmptyStateKind.AndroidOnly,
            MetricEmptyStateKind.NoRecords,
            MetricEmptyStateKind.DataUnavailable,
            -> Unit
        }
    }
}

@Composable
private fun JournalLineSummary(
    line: JournalLine,
    target: Pair<HealthCategory, HealthWidget>?,
    onOpenWidget: (Pair<HealthCategory, HealthWidget>) -> Unit,
) {
    Column {
        Text(
            line.text,
            color = if (target != null) PrimaryText else SecondaryText,
            modifier =
                if (target != null) {
                    Modifier.fillMaxWidth().clickable { onOpenWidget(target) }.padding(vertical = 3.dp)
                } else {
                    Modifier.padding(vertical = 3.dp)
                },
        )
        if (line.sparkline.count { it != null } >= 2) JournalSparkline(line.text, line.sparkline)
    }
}

@Composable
private fun JournalSparkline(
    label: String,
    values: List<JournalSparklinePoint?>,
) {
    val present = values.filterNotNull()
    if (present.size < 2) return
    val minimum = present.minOf { it.minimum }
    val maximum = present.maxOf { it.maximum }
    val range = (maximum - minimum).takeIf { it > 0.0 } ?: 1.0
    Canvas(
        Modifier.fillMaxWidth().height(20.dp).semantics {
            contentDescription = "Hourly min, average, and max trend for $label: ${present.joinToString("; ") {
                "${"%.1f".format(it.minimum)}, ${"%.1f".format(it.average)}, ${"%.1f".format(it.maximum)}"
            }}"
        },
    ) {
        fun point(
            index: Int,
            value: Double,
        ): Offset =
            Offset(
                x = index.toFloat() / (values.lastIndex.coerceAtLeast(1)) * size.width,
                y =
                    if (maximum ==
                        minimum
                    ) {
                        size.height / 2
                    } else {
                        (1f - ((value - minimum) / range).toFloat()) * size.height
                    },
            )
        values.zipWithNext().forEachIndexed { index, (start, end) ->
            if (start != null && end != null) {
                drawLine(Gold, point(index, start.minimum), point(index + 1, end.minimum), strokeWidth = 1.dp.toPx())
                drawLine(Gold, point(index, start.average), point(index + 1, end.average), strokeWidth = 2.dp.toPx())
                drawLine(Gold, point(index, start.maximum), point(index + 1, end.maximum), strokeWidth = 1.dp.toPx())
            }
        }
    }
}

@Composable
private fun ActivityLineGraph(
    title: String,
    points: List<Pair<Long, Double>>,
    unit: String,
) {
    val values = points.filter { it.second.isFinite() }.sortedBy { it.first }
    if (values.isEmpty()) return
    val minimum = values.minOf { it.second }
    val maximum = values.maxOf { it.second }
    val padding = if (maximum > minimum) (maximum - minimum) * 0.1 else maxOf(kotlin.math.abs(minimum) * 0.05, 0.1)
    val low = minimum - padding
    val range = maximum - minimum + padding * 2
    Column(Modifier.fillMaxWidth().padding(top = 12.dp)) {
        Text(title, color = PrimaryText, style = MaterialTheme.typography.titleSmall)
        Text(
            "${"%.1f".format(minimum)}–${"%.1f".format(maximum)} $unit",
            color = SecondaryText,
            style = MaterialTheme.typography.labelSmall,
        )
        Canvas(Modifier.fillMaxWidth().height(120.dp)) {
            (1..3).forEach { line ->
                val y = size.height * line / 4f
                drawLine(MutedGold.copy(alpha = 0.2f), Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
            }
            val firstTime = values.first().first
            val duration = (values.last().first - firstTime).coerceAtLeast(1L)
            val coordinates =
                values.map { (time, value) ->
                    Offset(
                        ((time - firstTime).toFloat() / duration) * size.width,
                        (1f - ((value - low) / range).toFloat()) * size.height,
                    )
                }
            coordinates.zipWithNext().forEach { (start, end) ->
                drawLine(BrightGold, start, end, strokeWidth = 2.dp.toPx())
            }
            coordinates.forEach { drawCircle(BrightGold, 2.dp.toPx(), it) }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                Instant
                    .ofEpochMilli(
                        values.first().first,
                    ).atZone(ZoneId.systemDefault())
                    .format(DateTimeFormatter.ofPattern("HH:mm")),
                color = SecondaryText,
                style = MaterialTheme.typography.labelSmall,
            )
            Text(
                Instant
                    .ofEpochMilli(
                        values.last().first,
                    ).atZone(ZoneId.systemDefault())
                    .format(DateTimeFormatter.ofPattern("HH:mm")),
                color = SecondaryText,
                style = MaterialTheme.typography.labelSmall,
            )
        }
    }
}

private fun weightTrendTimestamp(timeMillis: Long): String =
    Instant.ofEpochMilli(timeMillis).atZone(ZoneId.systemDefault()).format(DateTimeFormatter.ofPattern("M/d HH:mm"))

@Composable
private fun WeightTrendChart(
    trend: WeightTrend,
    modifier: Modifier,
) {
    val points = trend.points.filter { it.kilograms.isFinite() && it.kilograms > 0.0 }
    val medianSeries =
        trend.rollingMedians
            .filter {
                it.kilograms.isFinite() && it.kilograms > 0.0
            }.groupBy { it.sourceIdentity }
    val values = points.map { it.kilograms } + trend.rollingMedians.map { it.kilograms }
    if (values.isEmpty()) return
    val minimum = values.min()
    val maximum = values.max()
    val padding = if (maximum > minimum) (maximum - minimum) * 0.1 else maxOf(abs(minimum) * 0.02, 0.1)
    val bottom = minimum - padding
    val valueRange = maximum - minimum + padding * 2
    Column(modifier) {
        Canvas(Modifier.fillMaxWidth().weight(1f)) {
            medianSeries.values.forEach { series ->
                val ordered = series.sortedBy { it.timeMillis }
                ordered.zipWithNext().forEach { (previous, next) ->
                    val previousDay =
                        Instant
                            .ofEpochMilli(
                                previous.timeMillis,
                            ).atZone(ZoneId.systemDefault())
                            .toLocalDate()
                    val nextDay = Instant.ofEpochMilli(next.timeMillis).atZone(ZoneId.systemDefault()).toLocalDate()
                    if (!nextDay.isAfter(previousDay.plusDays(6))) {
                        val previousX =
                            (
                                (previous.timeMillis - trend.startMillis).toDouble() /
                                    (trend.endMillis - trend.startMillis).coerceAtLeast(1L)
                            ).toFloat()
                                .coerceIn(0f, 1f) * size.width
                        val nextX =
                            (
                                (next.timeMillis - trend.startMillis).toDouble() /
                                    (trend.endMillis - trend.startMillis).coerceAtLeast(1L)
                            ).toFloat()
                                .coerceIn(0f, 1f) * size.width
                        val previousY = (1f - ((previous.kilograms - bottom) / valueRange).toFloat()) * size.height
                        val nextY = (1f - ((next.kilograms - bottom) / valueRange).toFloat()) * size.height
                        drawLine(MutedGold, Offset(previousX, previousY), Offset(nextX, nextY), 2.dp.toPx())
                    }
                }
            }
            trend.rollingMedians.filter { it.kilograms.isFinite() && it.kilograms > 0.0 }.forEach { point ->
                val x =
                    (
                        (point.timeMillis - trend.startMillis).toDouble() /
                            (trend.endMillis - trend.startMillis).coerceAtLeast(1L)
                    ).toFloat()
                        .coerceIn(0f, 1f) * size.width
                val y = (1f - ((point.kilograms - bottom) / valueRange).toFloat()) * size.height
                drawCircle(MutedGold, 3.dp.toPx(), Offset(x, y))
            }
            points.forEach { point ->
                val x =
                    (
                        (point.timeMillis - trend.startMillis).toDouble() /
                            (trend.endMillis - trend.startMillis).coerceAtLeast(1L)
                    ).toFloat()
                        .coerceIn(0f, 1f) * size.width
                val y = (1f - ((point.kilograms - bottom) / valueRange).toFloat()) * size.height
                drawCircle(BrightGold, 4.dp.toPx(), Offset(x, y))
            }
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(
                weightTrendTimestamp(trend.startMillis).substringBefore(' '),
                color = SecondaryText,
                style = MaterialTheme.typography.labelSmall,
            )
            Text(
                weightTrendTimestamp(trend.endMillis).substringBefore(' '),
                color = SecondaryText,
                style = MaterialTheme.typography.labelSmall,
            )
        }
    }
}

private val AutoActivityStatus.label: String
    get() =
        when (this) {
            AutoActivityStatus.Pending -> "Needs review"
            AutoActivityStatus.Confirmed -> "Confirmed"
            AutoActivityStatus.Dismissed -> "Dismissed"
        }

@Composable
private fun Histogram(
    values: List<HistoryBar>,
    modifier: Modifier,
    target: Float? = null,
    scaleToDataRange: Boolean = false,
    showBinAverageMarkers: Boolean = false,
) {
    val measured = values.filter { it.hasValue }
    val range = historyRange(values, scaleToDataRange)
    val minimum = range.minimum
    val maximum = range.maximum
    val average = measured.map { it.average }.average().toFloat()
    Column(modifier = modifier) {
        Box(Modifier.weight(1f).fillMaxWidth()) {
            Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                values.forEach { bar ->
                    Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        if (bar.hasValue) {
                            val range = maximum - minimum
                            Spacer(modifier = Modifier.weight((maximum - bar.max).coerceAtLeast(0.001f)))
                            val segments =
                                if (scaleToDataRange) {
                                    TargetBarSegments((bar.max - bar.min).coerceAtLeast(0f), 0f)
                                } else {
                                    splitHistoryBarAtTarget(bar, target)
                                }
                            val visualHeight = (bar.max - bar.min).coerceAtLeast(range * 0.02f)
                            val rangeHeight = bar.max - bar.min
                            val scale = if (rangeHeight > 0f) visualHeight / rangeHeight else 1f
                            val goldHeight = segments.gold * scale
                            val greenHeight = segments.green * scale
                            val splitAtTarget = greenHeight > 0f && goldHeight > 0f
                            val aboveTargetShape =
                                if (splitAtTarget) {
                                    RoundedCornerShape(
                                        topStart = 4.dp,
                                        topEnd = 4.dp,
                                    )
                                } else {
                                    MaterialTheme.shapes.small
                                }
                            val belowTargetShape =
                                if (splitAtTarget) {
                                    RoundedCornerShape(
                                        bottomStart = 4.dp,
                                        bottomEnd = 4.dp,
                                    )
                                } else {
                                    MaterialTheme.shapes.small
                                }
                            if (greenHeight > 0f) {
                                Box(
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .weight(greenHeight.coerceAtLeast(0.001f))
                                            .background(BrightGold, aboveTargetShape),
                                )
                            }
                            if (goldHeight > 0f || bar.max == bar.min) {
                                Box(
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .weight(
                                                goldHeight.coerceAtLeast(
                                                    if (bar.max ==
                                                        bar.min
                                                    ) {
                                                        visualHeight
                                                    } else {
                                                        0.001f
                                                    },
                                                ),
                                            ).background(MutedGold, belowTargetShape),
                                )
                            }
                            Spacer(modifier = Modifier.weight((bar.min - minimum).coerceAtLeast(0.001f)))
                        }
                    }
                }
            }
            Canvas(Modifier.fillMaxSize()) {
                (1..3).forEach { line ->
                    val y = size.height * line / 4f
                    drawLine(MutedGold.copy(alpha = 0.16f), Offset(0f, y), Offset(size.width, y), 1.dp.toPx())
                }
                val baseline = size.height - 1.dp.toPx()
                drawLine(
                    color = MutedGold.copy(alpha = 0.45f),
                    start = Offset(0f, baseline),
                    end = Offset(size.width, baseline),
                    strokeWidth = 1.dp.toPx(),
                )
                if (measured.isNotEmpty()) {
                    val averageY = size.height * (1f - ((average - minimum) / (maximum - minimum)).coerceIn(0f, 1f))
                    drawLine(
                        color = MutedGold,
                        start = Offset(0f, averageY),
                        end = Offset(size.width, averageY),
                        strokeWidth = 1.dp.toPx(),
                    )
                }
                if (showBinAverageMarkers) {
                    val markerSpacing = 6.dp.toPx()
                    val markerWidth = (size.width - markerSpacing * (values.size - 1)) / values.size
                    values.forEachIndexed { index, bar ->
                        if (bar.hasValue && bar.average.isFinite()) {
                            val y =
                                size.height *
                                    (1f - ((bar.average.coerceIn(minimum, maximum) - minimum) / (maximum - minimum)))
                            val x = index * (markerWidth + markerSpacing)
                            drawLine(
                                Gold,
                                Offset(x + markerWidth * 0.2f, y),
                                Offset(x + markerWidth * 0.8f, y),
                                2.dp.toPx(),
                            )
                        }
                    }
                }
                if (target != null && values.isNotEmpty()) {
                    val spacing = 6.dp.toPx()
                    val barWidth = (size.width - spacing * (values.size - 1)) / values.size
                    values.forEachIndexed { index, bar ->
                        val segments = splitHistoryBarAtTarget(bar, target)
                        if (segments.gold > 0f && segments.green > 0f) {
                            val y = size.height * (1f - ((target - minimum) / (maximum - minimum)).coerceIn(0f, 1f))
                            val x = index * (barWidth + spacing)
                            drawLine(Gold, Offset(x, y), Offset(x + barWidth, y), strokeWidth = 1.dp.toPx())
                        }
                    }
                }
            }
        }
        val firstLabel = values.firstOrNull()?.label?.takeIf { it.isNotBlank() }
        val lastLabel = values.lastOrNull()?.label?.takeIf { it.isNotBlank() }
        val dateRange =
            if (firstLabel != null &&
                lastLabel != null
            ) {
                "$firstLabel to $lastLabel"
            } else {
                "Selected date range"
            }
        Text(
            dateRange + if (values.any { !it.hasValue }) " · gaps indicate no reading was returned" else "",
            color = SecondaryText,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

@Composable
private fun GoldButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: ButtonColors = ButtonDefaults.buttonColors(containerColor = ButtonGold, contentColor = BlackGold),
    content: @Composable RowScope.() -> Unit,
) {
    Button(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        colors = colors,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
    ) {
        Row(content = content)
    }
}

@Composable
private fun WhiteTextButton(
    enabled: Boolean = true,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    TextButton(
        enabled = enabled,
        onClick = onClick,
        colors = ButtonDefaults.textButtonColors(contentColor = PrimaryText),
        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
    ) {
        content()
    }
}

@Composable
private fun ConfirmationDialog(
    title: String,
    text: @Composable () -> Unit,
    confirmLabel: String,
    onConfirm: () -> Unit,
    onDismissRequest: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        containerColor = HealthPalette.navy,
        title = { Text(title) },
        text = text,
        confirmButton = {
            WhiteTextButton(onClick = onConfirm) { Text(confirmLabel) }
        },
        dismissButton = {
            WhiteTextButton(onClick = onDismissRequest) { Text("Cancel") }
        },
    )
}

@Composable
private fun SettingsSwitchRow(
    label: String,
    checked: Boolean,
    enabled: Boolean = true,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(label, color = PrimaryText, modifier = Modifier.weight(1f))
        Switch(checked = checked, enabled = enabled, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun MedicationRecordCard(content: @Composable () -> Unit) {
    Card(
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = CardGold),
    ) {
        Column(Modifier.padding(12.dp)) {
            content()
        }
    }
}

@Composable
private fun PermissionSetting(
    label: String,
    allowed: Boolean,
    onAllow: () -> Unit,
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        if (allowed) {
            Text("$label: allowed", color = SecondaryText, modifier = Modifier.weight(1f))
            Text("✓", color = HealthPalette.green, style = MaterialTheme.typography.titleMedium)
        } else {
            Text(label, color = SecondaryText, modifier = Modifier.weight(1f))
            WhiteTextButton(onClick = onAllow) { Text("Allow") }
        }
    }
}

private enum class HealthCategoryPermissionPresentation {
    DashboardButton,
    SettingsRow,
}

@Composable
private fun HealthCategoryPermissionControl(
    category: HealthCategory,
    allowed: Boolean,
    onRequest: () -> Unit,
    presentation: HealthCategoryPermissionPresentation,
) {
    when (presentation) {
        HealthCategoryPermissionPresentation.DashboardButton ->
            if (!allowed) {
                GoldButton(
                    onClick = onRequest,
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = ButtonGold, contentColor = BlackGold),
                ) {
                    Text("Allow all ${category.title.lowercase()} permissions")
                }
            }
        HealthCategoryPermissionPresentation.SettingsRow -> {
            PermissionSetting(category.title, allowed, onRequest)
        }
    }
}

@Composable
private fun SwipeableTabPage(
    selectedTabIndex: Int,
    lastTabIndex: Int,
    swipeEnabled: Boolean = true,
    onSelectedTabChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    Box(
        modifier.pointerInput(selectedTabIndex, lastTabIndex, swipeEnabled) {
            if (swipeEnabled) {
                var horizontalDrag = 0f
                detectHorizontalDragGestures(
                    onDragStart = { horizontalDrag = 0f },
                    onHorizontalDrag = { change, amount ->
                        horizontalDrag += amount
                        change.consume()
                    },
                    onDragEnd = {
                        val nextTabIndex = tabIndexAfterSwipe(selectedTabIndex, horizontalDrag, lastTabIndex)
                        if (nextTabIndex != selectedTabIndex) onSelectedTabChange(nextTabIndex)
                    },
                )
            }
        },
    ) { content() }
}

internal fun tabIndexAfterSwipe(
    currentIndex: Int,
    horizontalDrag: Float,
    lastIndex: Int,
): Int =
    when {
        horizontalDrag < -80f -> (currentIndex + 1).coerceAtMost(lastIndex)
        horizontalDrag > 80f -> (currentIndex - 1).coerceAtLeast(0)
        else -> currentIndex
    }
