package com.github.typingtanuki.healthdroido

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

private val Gold = Color(0xFFF2B544)
private val BrightGold = Color(0xFFFFD166)
private val BlackGold = Color(0xFF0D0E0F)
private val CardGold = Color(0xFF1D1F21)
private val PrimaryText = Color(0xFFF3F0E8)
private val SecondaryText = Color(0xFFC8C2B4)

enum class HealthConnectStatus { Available, Unavailable, UpdateRequired, AndroidOnly }

enum class HealthCategory(val title: String) {
    Activity("Activity"),
    Sleep("Sleep"),
    Vitals("Vitals"),
    Body("Body"),
}

data class HistoryBar(
    val min: Float,
    val max: Float,
    val hasValue: Boolean = true,
    val average: Float = max,
)
data class HealthWidget(
    val title: String,
    val value: String?,
    val supportingText: String?,
    val hasPermission: Boolean,
    val history: List<HistoryBar> = emptyList(),
    val historyLabel: String? = null,
    val source: String? = null,
    val updatedAt: String? = null,
    val otherSources: List<String> = emptyList(),
    val goalText: String? = null,
)
data class SleepDay(val label: String, val hours: Float, val hasRecord: Boolean = hours > 0f)

@Composable
fun App(
    widgets: Map<HealthCategory, List<HealthWidget>>,
    permissionsGranted: Map<HealthCategory, Boolean>,
    sleepDays: List<SleepDay>,
    onRequestPermissions: (HealthCategory) -> Unit,
    autoActivities: List<AutoActivity> = emptyList(),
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
    locationTrackingRunning: Boolean = false,
    lastLocationFixLabel: String? = null,
    onClearTrackingData: () -> Unit = {},
    healthConnectStatus: HealthConnectStatus = HealthConnectStatus.Available,
    historyAccessAvailable: Boolean = false,
    historyAccessGranted: Boolean = false,
    onRequestHistoryAccess: () -> Unit = {},
    historyDays: Int = 14,
    onHistoryDaysChanged: (Int) -> Unit = {},
    stepTargetSettingsAvailable: Boolean = false,
    stepTarget: Long? = null,
    onStepTargetChanged: (Long?) -> Unit = {},
) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = Gold,
            onPrimary = BlackGold,
            secondary = BrightGold,
            onSecondary = BlackGold,
            background = BlackGold,
            onBackground = PrimaryText,
            surface = CardGold,
            onSurface = PrimaryText,
            surfaceVariant = CardGold,
            onSurfaceVariant = SecondaryText,
            primaryContainer = Color(0xFF3A2C15),
            onPrimaryContainer = BrightGold,
            outline = Color(0xFF806525),
        ),
    ) {
        Column(modifier = Modifier.fillMaxSize().background(BlackGold).padding(16.dp)) {
            Text("healthdroido", color = Gold, style = MaterialTheme.typography.headlineMedium)
            when (healthConnectStatus) {
                HealthConnectStatus.Available -> Unit
                HealthConnectStatus.Unavailable -> Text("Health Connect is unavailable. Install or enable Health Connect to read health records.", color = BrightGold)
                HealthConnectStatus.UpdateRequired -> Text("Update Health Connect to enable health data access.", color = BrightGold)
                HealthConnectStatus.AndroidOnly -> Text("Health Connect access is currently available only on Android.", color = BrightGold)
            }
            if (healthConnectStatus == HealthConnectStatus.Available) {
                Text(
                    when {
                        historyAccessGranted -> "Health Connect history access is enabled. Empty states mean no records were returned for the dates shown."
                        historyAccessAvailable -> "Health Connect may limit access to records older than 30 days before first permission was granted; no-data states can reflect that limit."
                        else -> "This Health Connect version cannot grant older-history access; records outside its standard history window may be unavailable."
                    },
                    color = SecondaryText,
                    style = MaterialTheme.typography.labelSmall,
                )
                if (historyAccessAvailable && !historyAccessGranted) {
                    TextButton(onClick = onRequestHistoryAccess) { Text("Allow older history access") }
                }
            }
            val selectedTab = rememberSaveable { mutableIntStateOf(0) }
            val editingActivityId = rememberSaveable { mutableStateOf<String?>(null) }
            val editorType = rememberSaveable { mutableStateOf("Walk") }
            val editorStart = rememberSaveable { mutableStateOf("") }
            val editorEnd = rememberSaveable { mutableStateOf("") }
            val editorDistance = rememberSaveable { mutableStateOf("") }
            val editorError = rememberSaveable { mutableStateOf<String?>(null) }
            val deletingActivityId = rememberSaveable { mutableStateOf<String?>(null) }
            val clearTrackingDataRequested = rememberSaveable { mutableStateOf(false) }
            val stepTargetInput = rememberSaveable { mutableStateOf(stepTarget?.toString().orEmpty()) }
            val stepTargetError = rememberSaveable { mutableStateOf<String?>(null) }
            val manualActivityId = "__manual_activity__"
            fun openActivityEditor(activity: AutoActivity?) {
                editingActivityId.value = activity?.id ?: manualActivityId
                editorType.value = activity?.type ?: "Walk"
                editorStart.value = activity?.startEditText.orEmpty()
                editorEnd.value = activity?.endEditText.orEmpty()
                editorDistance.value = activity?.distanceMeters?.let { "${it / 1000.0}" }.orEmpty()
                editorError.value = null
            }
            val activityTab = HealthCategory.entries.size
            val settingsTab = activityTab + 1
            PrimaryTabRow(selectedTabIndex = selectedTab.intValue) {
                HealthCategory.entries.forEachIndexed { index, category ->
                    Tab(
                        selected = selectedTab.intValue == index,
                        onClick = { selectedTab.intValue = index },
                        text = { Text(category.title) },
                    )
                }
                Tab(
                    selected = selectedTab.intValue == activityTab,
                    onClick = { selectedTab.intValue = activityTab },
                    text = { Text("Detected") },
                )
                if (stepTargetSettingsAvailable) {
                    Tab(
                        selected = selectedTab.intValue == settingsTab,
                        onClick = { selectedTab.intValue = settingsTab },
                        text = { Text("Settings") },
                    )
                }
            }
            val category = HealthCategory.entries.getOrNull(selectedTab.intValue)
            if (healthConnectStatus == HealthConnectStatus.Available && category != null && category != HealthCategory.Body) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(7, 14, 30).forEach { days ->
                        FilterChip(
                            selected = historyDays == days,
                            onClick = { onHistoryDaysChanged(days) },
                            label = { Text("${days}d") },
                        )
                    }
                }
                Text(
                    "Daily charts and sleep use this range; hourly charts remain on 24 hours.",
                    color = SecondaryText,
                    style = MaterialTheme.typography.labelSmall,
                )
            }
            if (healthConnectStatus == HealthConnectStatus.Available && category != null && permissionsGranted[category] != true) {
                Button(
                    onClick = { onRequestPermissions(category) },
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                ) {
                    Text("Allow all ${category.title.lowercase()} permissions")
                }
            }
            if (selectedTab.intValue == activityTab) {
                Column(Modifier.weight(1f).fillMaxWidth().padding(top = 12.dp)) {
                    Button(
                        onClick = if (workoutActive) onEndWorkout else onStartWorkout,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(if (workoutActive) "End workout recording" else "Start workout recording")
                    }
                    Text(
                        if (workoutActive) "Workout mode samples location about every 30 seconds and uses more battery."
                        else "Optional workout recording samples about every 30 seconds; passive tracking remains about every 5 minutes.",
                        color = SecondaryText,
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Button(
                        onClick = { onToggleLocationTracking(!locationTrackingEnabled) },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(if (locationTrackingEnabled) "Stop background tracking" else "Start background tracking")
                    }
                    Text(
                        when {
                            !locationTrackingEnabled -> "Tracking is off"
                            locationTrackingRunning -> "Tracking is active"
                            else -> "Tracking is starting or was stopped by Android"
                        },
                        color = if (locationTrackingRunning) Gold else SecondaryText,
                    )
                    Text(lastLocationFixLabel ?: "No accepted location fix yet", color = SecondaryText)
                    Text(
                        "Location services must be enabled. Samples are stored on this device for up to 24 hours; detections stay here and are not written to Health Connect.",
                        color = SecondaryText,
                        modifier = Modifier.padding(vertical = 8.dp),
                        style = MaterialTheme.typography.bodySmall,
                    )
                    if (!notificationsEnabled) {
                        Text("Enable notifications in app settings to receive activity alerts.", color = SecondaryText)
                    }
                    Button(onClick = onOpenBatterySettings, modifier = Modifier.fillMaxWidth()) {
                        Text("App and battery settings")
                    }
                    TextButton(onClick = { clearTrackingDataRequested.value = true }) {
                        Text("Clear saved location and activity data")
                    }
                    Button(onClick = { openActivityEditor(null) }, modifier = Modifier.fillMaxWidth()) {
                        Text("Add activity manually")
                    }
                    if (autoActivities.isEmpty()) {
                        Text("No activities detected yet", color = SecondaryText)
                    } else {
                        LazyColumn(Modifier.weight(1f)) {
                            items(autoActivities, key = { it.id }) { activity ->
                                Card(
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    colors = CardDefaults.cardColors(containerColor = CardGold),
                                ) {
                                    Column(Modifier.padding(12.dp)) {
                                        Text(activity.type, color = Gold, style = MaterialTheme.typography.titleMedium)
                                        Text(
                                            "${activity.status.label}${if (activity.isManual) " · Manual" else ""}",
                                            color = SecondaryText,
                                            style = MaterialTheme.typography.labelSmall,
                                        )
                                        Text("${activity.startLabel} – ${activity.endLabel}", color = SecondaryText)
                                        Text("${(activity.distanceMeters / 100.0).roundToInt() / 10.0} km · ${(activity.endMillis - activity.startMillis) / 60_000} min")
                                        Text(activity.elevationGainMeters?.let { "Estimated ascent: ${it.roundToInt()} m" } ?: "Elevation unavailable", color = SecondaryText)
                                        Row {
                                            when (activity.status) {
                                                AutoActivityStatus.Pending -> {
                                                    TextButton(onClick = { onUpdateAutoActivity(activity.copy(status = AutoActivityStatus.Confirmed)) }) { Text("Confirm") }
                                                    TextButton(onClick = { onUpdateAutoActivity(activity.copy(status = AutoActivityStatus.Dismissed)) }) { Text("Dismiss") }
                                                }
                                                AutoActivityStatus.Confirmed -> TextButton(onClick = { onUpdateAutoActivity(activity.copy(status = AutoActivityStatus.Dismissed)) }) { Text("Dismiss") }
                                                AutoActivityStatus.Dismissed -> TextButton(onClick = { onUpdateAutoActivity(activity.copy(status = AutoActivityStatus.Pending)) }) { Text("Undo dismissal") }
                                            }
                                        }
                                        Row {
                                            TextButton(onClick = { openActivityEditor(activity) }) { Text("Edit details") }
                                            TextButton(onClick = { deletingActivityId.value = activity.id }) { Text("Delete") }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else if (stepTargetSettingsAvailable && selectedTab.intValue == settingsTab) {
                Column(Modifier.weight(1f).fillMaxWidth().padding(top = 16.dp)) {
                    Text("Daily steps target", color = Gold, style = MaterialTheme.typography.titleLarge)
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
                    Text("Choose a whole number from 1 to 100,000 steps.", color = SecondaryText, style = MaterialTheme.typography.bodySmall)
                    stepTarget?.let { Text("Current target: $it steps/day", color = SecondaryText) }
                    stepTargetError.value?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                    Button(
                        onClick = {
                            val target = stepTargetInput.value.toLongOrNull()
                            if (target == null) {
                                stepTargetError.value = "Enter a whole-number target."
                            } else {
                                val error = validateStepTarget(target)
                                if (error == null) {
                                    onStepTargetChanged(target)
                                    stepTargetError.value = null
                                } else stepTargetError.value = error
                            }
                        },
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    ) { Text("Save target") }
                    TextButton(onClick = {
                        onStepTargetChanged(null)
                        stepTargetInput.value = ""
                        stepTargetError.value = null
                    }) { Text("Clear target") }
                }
            } else LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(top = 12.dp)
                    .pointerInput(selectedTab.intValue) {
                        var horizontalDrag = 0f
                        detectHorizontalDragGestures(
                            onDragStart = { horizontalDrag = 0f },
                            onHorizontalDrag = { change, amount ->
                                horizontalDrag += amount
                                change.consume()
                            },
                            onDragEnd = {
                                if (horizontalDrag < -80f) {
                                    selectedTab.intValue = (selectedTab.intValue + 1).coerceAtMost(HealthCategory.entries.size + if (stepTargetSettingsAvailable) 1 else 0)
                                } else if (horizontalDrag > 80f) {
                                    selectedTab.intValue = (selectedTab.intValue - 1).coerceAtLeast(0)
                                }
                            },
                        )
                    },
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (category == HealthCategory.Sleep) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Card(
                            modifier = Modifier.fillMaxWidth().aspectRatio(2f),
                            colors = CardDefaults.cardColors(containerColor = CardGold),
                        ) {
                            Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                                Text("Sleep · last ${sleepDays.size.takeIf { it > 0 } ?: historyDays} nights", color = Gold, style = MaterialTheme.typography.titleMedium)
                                Row(
                                    modifier = Modifier.fillMaxWidth().weight(1f).padding(top = 8.dp),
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
                                                        modifier = Modifier
                                                            .width(7.dp)
                                                            .fillMaxHeight((day.hours / 12f).coerceIn(0f, 1f))
                                                            .background(Gold, MaterialTheme.shapes.small),
                                                    )
                                                }
                                            }
                                            Text(day.label, color = SecondaryText, style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                widgets[category].orEmpty().forEach { widget ->
                    item {
                        Card(
                            modifier = Modifier.fillMaxWidth().aspectRatio(1f),
                            colors = CardDefaults.cardColors(containerColor = CardGold),
                        ) {
                            Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().weight(1f),
                                    verticalArrangement = Arrangement.Center,
                                ) {
                                    Text(widget.title, color = Gold, style = MaterialTheme.typography.titleSmall)
                                    Text(
                                        widget.value ?: if (widget.hasPermission) "No data" else "Permission needed",
                                        style = MaterialTheme.typography.headlineSmall,
                                        modifier = Modifier.padding(top = 4.dp),
                                    )
                                    widget.supportingText?.let {
                                        Text(it, color = SecondaryText, style = MaterialTheme.typography.labelSmall)
                                    }
                                    widget.goalText?.let {
                                        Text(it, color = Gold, style = MaterialTheme.typography.labelSmall)
                                    }
                                    widget.source?.let {
                                        Text("Source: $it", color = SecondaryText, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    if (widget.otherSources.isNotEmpty()) {
                                        Text(
                                            "Possible overlap (±5 min): ${widget.otherSources.joinToString()}",
                                            color = SecondaryText,
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    if (widget.history.isNotEmpty()) {
                                        Text("History may include multiple sources", color = SecondaryText, style = MaterialTheme.typography.labelSmall)
                                    }
                                    widget.updatedAt?.let {
                                        Text("Updated: $it", color = SecondaryText, style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                                if (widget.history.isNotEmpty()) {
                                    Histogram(widget.history, Modifier.fillMaxWidth().weight(1f))
                                    widget.historyLabel?.let {
                                        Text("$it · avg", color = SecondaryText, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }
            val editingActivity = autoActivities.firstOrNull { it.id == editingActivityId.value }
            if (editingActivityId.value == manualActivityId || editingActivity != null) {
                AlertDialog(
                    onDismissRequest = { editingActivityId.value = null },
                    title = { Text(if (editingActivity == null) "Add activity" else "Edit activity") },
                    text = {
                        Column {
                            Row {
                                listOf("Walk", "Run", "Cycle").forEach { type ->
                                    TextButton(onClick = { editorType.value = type }) {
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
                            editorError.value?.let { Text(it, color = MaterialTheme.colorScheme.error) }
                        }
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            val error = onSaveAutoActivity(
                                AutoActivityDraft(
                                    editingActivity?.id,
                                    editorType.value,
                                    editorStart.value,
                                    editorEnd.value,
                                    editorDistance.value,
                                ),
                            )
                            if (error == null) editingActivityId.value = null else editorError.value = error
                        }) { Text("Save") }
                    },
                    dismissButton = { TextButton(onClick = { editingActivityId.value = null }) { Text("Cancel") } },
                )
            }
            if (clearTrackingDataRequested.value) {
                AlertDialog(
                    onDismissRequest = { clearTrackingDataRequested.value = false },
                    title = { Text("Clear tracking data?") },
                    text = { Text("This stops tracking and permanently deletes saved location samples and all detected activities.") },
                    confirmButton = {
                        TextButton(onClick = {
                            onClearTrackingData()
                            clearTrackingDataRequested.value = false
                        }) { Text("Clear data") }
                    },
                    dismissButton = { TextButton(onClick = { clearTrackingDataRequested.value = false }) { Text("Cancel") } },
                )
            }
            autoActivities.firstOrNull { it.id == deletingActivityId.value }?.let { activity ->
                AlertDialog(
                    onDismissRequest = { deletingActivityId.value = null },
                    title = { Text("Delete activity?") },
                    text = { Text("This permanently removes the saved activity from this device.") },
                    confirmButton = {
                        TextButton(onClick = {
                            onDeleteAutoActivity(activity.id)
                            deletingActivityId.value = null
                        }) { Text("Delete") }
                    },
                    dismissButton = { TextButton(onClick = { deletingActivityId.value = null }) { Text("Cancel") } },
                )
            }
        }
    }
}

private val AutoActivityStatus.label: String
    get() = when (this) {
        AutoActivityStatus.Pending -> "Needs review"
        AutoActivityStatus.Confirmed -> "Confirmed"
        AutoActivityStatus.Dismissed -> "Dismissed"
    }

@Composable
private fun Histogram(values: List<HistoryBar>, modifier: Modifier) {
    val measured = values.filter { it.hasValue }
    val minimum = 0f
    val maximum = measured.maxOfOrNull { it.max }?.coerceAtLeast(1f) ?: 1f
    val average = measured.map { it.average }.average().toFloat()
    Box(modifier = modifier) {
        Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            values.forEach { bar ->
                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    if (bar.hasValue) {
                        val range = maximum - minimum
                        Spacer(modifier = Modifier.weight((maximum - bar.max).coerceAtLeast(0.001f)))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight((bar.max - bar.min).coerceAtLeast(range * 0.02f))
                                .background(Gold, MaterialTheme.shapes.small),
                        )
                        Spacer(modifier = Modifier.weight((bar.min - minimum).coerceAtLeast(0.001f)))
                    }
                }
            }
        }
        Canvas(Modifier.fillMaxSize()) {
            val baseline = size.height - 1.dp.toPx()
            drawLine(
                color = Gold.copy(alpha = 0.65f),
                start = Offset(0f, baseline),
                end = Offset(size.width, baseline),
                strokeWidth = 1.dp.toPx(),
            )
            if (measured.isNotEmpty()) {
                val averageY = size.height * (1f - (average / maximum).coerceIn(0f, 1f))
                drawLine(
                    color = Color.White,
                    start = Offset(0f, averageY),
                    end = Offset(size.width, averageY),
                    strokeWidth = 1.dp.toPx(),
                )
            }
        }
    }
}
