package com.github.typingtanuki.healthdroido

import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ActiveCaloriesBurnedRecord
import androidx.health.connect.client.records.ActivityIntensityRecord
import androidx.health.connect.client.records.BasalMetabolicRateRecord
import androidx.health.connect.client.records.BloodGlucoseRecord
import androidx.health.connect.client.records.BloodPressureRecord
import androidx.health.connect.client.records.BodyFatRecord
import androidx.health.connect.client.records.BodyTemperatureRecord
import androidx.health.connect.client.records.BodyWaterMassRecord
import androidx.health.connect.client.records.BoneMassRecord
import androidx.health.connect.client.records.CyclingPedalingCadenceRecord
import androidx.health.connect.client.records.DistanceRecord
import androidx.health.connect.client.records.ElevationGainedRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.FloorsClimbedRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.HeartRateVariabilityRmssdRecord
import androidx.health.connect.client.records.HeightRecord
import androidx.health.connect.client.records.LeanBodyMassRecord
import androidx.health.connect.client.records.OxygenSaturationRecord
import androidx.health.connect.client.records.PowerRecord
import androidx.health.connect.client.records.RespiratoryRateRecord
import androidx.health.connect.client.records.RestingHeartRateRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.records.SpeedRecord
import androidx.health.connect.client.records.StepsCadenceRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.TotalCaloriesBurnedRecord
import androidx.health.connect.client.records.WeightRecord
import androidx.health.connect.client.request.AggregateGroupByDurationRequest
import androidx.health.connect.client.time.TimeRangeFilter
import kotlinx.coroutines.CancellationException
import java.time.LocalDate
import java.time.ZoneId

private suspend fun <T> journalReadOrNull(
    strict: Boolean = false,
    block: suspend () -> T,
): T? =
    try {
        block()
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Exception) {
        if (strict) throw error
        null
    }

private data class JournalVitalSample(
    val instant: java.time.Instant,
    val value: Double,
    val source: HealthMeasurementSource,
)

private fun List<JournalSparklinePoint?>.trendOrEmpty(): List<JournalSparklinePoint?> =
    journalSparklineValues(this).orEmpty()

internal interface JournalRecordReader {
    suspend fun <T : androidx.health.connect.client.records.Record> read(
        type: kotlin.reflect.KClass<T>,
        range: TimeRangeFilter,
    ): List<T>
}

internal suspend fun loadHealthJournalWeek(
    client: HealthConnectClient?,
    granted: Set<String>,
    weekStart: LocalDate,
    zone: ZoneId,
    localActivities: List<AutoActivity>,
    weatherSamples: List<WeatherSample>,
    medications: List<MedicationEntry>,
    activityIntensitySupported: Boolean,
    reader: JournalRecordReader,
    includePreviousDate: Boolean = false,
    strictReads: Boolean = false,
    requestedDates: List<LocalDate>? = null,
): List<JournalDay> {
    val dates =
        requestedDates
            ?: (if (includePreviousDate) listOf(weekStart.minusDays(1)) else emptyList()) + journalWeekDates(weekStart)
    val content = dates.associateWith { mutableListOf<JournalLine>() }.toMutableMap()
    val sleepMinutesByDate = mutableMapOf<LocalDate, Long?>()
    val vitalSamples = mutableMapOf<Pair<LocalDate, String>, MutableList<JournalVitalSample>>()
    val activitySamples = mutableMapOf<Pair<LocalDate, String>, MutableMap<java.time.Instant, Double>>()
    val workoutMetricsByDate = mutableMapOf<LocalDate, MutableList<WorkoutMetricObservation>>()
    val bodyMetricsByDate = mutableMapOf<LocalDate, MutableList<BodyMetricObservation>>()
    val vitalMetricsByDate = mutableMapOf<LocalDate, MutableList<JournalVitalSummary>>()

    fun add(
        date: LocalDate,
        line: JournalLine,
    ) {
        content[date]?.add(line)
    }

    fun addVital(
        instant: java.time.Instant,
        name: String,
        value: Double,
        source: HealthMeasurementSource,
    ) {
        vitalSamples
            .getOrPut(instant.atZone(zone).toLocalDate() to name) { mutableListOf() }
            .add(JournalVitalSample(instant, value, source))
    }

    fun journalSource(
        packageName: String,
        deviceType: Int?,
        manufacturer: String?,
        model: String?,
        method: Int?,
    ) = HealthMeasurementSource(packageName, deviceType, manufacturer, model, method)

    fun addMeasurement(
        instant: java.time.Instant,
        title: String,
        category: HealthCategory,
        value: String,
        source: String,
        numericValue: Double? = null,
    ) {
        val date = instant.atZone(zone).toLocalDate()
        add(date, JournalLine("$title: $value · $source", category, title))
        if (category == HealthCategory.Body && numericValue?.isFinite() == true) {
            bodyMetricsByDate
                .getOrPut(date) { mutableListOf() }
                .add(BodyMetricObservation(title, instant.toEpochMilli(), numericValue, source))
        }
    }
    val rangeStart = dates.min().atStartOfDay(zone).toInstant()
    val rangeEnd =
        dates
            .max()
            .plusDays(1)
            .atStartOfDay(zone)
            .toInstant()
    val range = TimeRangeFilter.between(rangeStart, rangeEnd)

    localActivities
        .filter { it.startMillis >= rangeStart.toEpochMilli() && it.startMillis < rangeEnd.toEpochMilli() }
        .forEach { activity ->
            val start =
                java.time.Instant
                    .ofEpochMilli(activity.startMillis)
                    .atZone(zone)
            val duration = (activity.endMillis - activity.startMillis) / 60_000
            add(
                start.toLocalDate(),
                JournalLine(
                    "${activity.type} · ${formatDurationMinutes(duration)} · ${"%.1f".format(
                        activity.distanceMeters / 1000,
                    )} km · ${if (activity.isManual) "manual" else "detected"}",
                ),
            )
        }
    if (client != null) {
        val sleepPermission = HealthPermission.getReadPermission(SleepSessionRecord::class)
        val sleepSessions =
            if (sleepPermission in granted) {
                journalReadOrNull(strictReads) { reader.read(SleepSessionRecord::class, range) }.orEmpty()
            } else {
                emptyList()
            }
        dates.forEach { date ->
            val intervals =
                sleepSessions
                    .map { it.startTime to it.endTime }
                    .filter { it.first.atZone(zone).toLocalDate() == date }
            val minutes = sumNonOverlappingDurations(intervals).toMinutes()
            sleepMinutesByDate[date] = minutes.takeIf { it > 0 }
            if (minutes > 0) {
                val sparkline =
                    journalTimeSlices(date, zone)
                        .map { (sliceStart, sliceEnd) ->
                            val overlap =
                                intervals.mapNotNull { (start, end) ->
                                    val from = maxOf(start, sliceStart)
                                    val to = minOf(end, sliceEnd)
                                    (from to to).takeIf { from < to }
                                }
                            sumNonOverlappingDurations(overlap)
                                .toMinutes()
                                .toDouble()
                                .takeIf { overlap.isNotEmpty() }
                                ?.let { JournalSparklinePoint(it, it, it) }
                        }.trendOrEmpty()
                add(
                    date,
                    JournalLine(
                        "Sleep: ${formatDurationMinutes(minutes)}",
                        HealthCategory.Sleep,
                        "Last sleep",
                        sparkline,
                    ),
                )
            }
        }
        val sessionPermission = HealthPermission.getReadPermission(ExerciseSessionRecord::class)
        val exerciseSessions =
            if (sessionPermission in granted) {
                journalReadOrNull(strictReads) { reader.read(ExerciseSessionRecord::class, range) }.orEmpty()
            } else {
                emptyList()
            }
        val heartRatePermission = HealthPermission.getReadPermission(HeartRateRecord::class)
        val heartRateRecords =
            if (heartRatePermission in granted) {
                journalReadOrNull(strictReads) { reader.read(HeartRateRecord::class, range) }.orEmpty()
            } else {
                emptyList()
            }
        val distancePermission = HealthPermission.getReadPermission(DistanceRecord::class)
        val distanceRecords =
            if (distancePermission in granted) {
                journalReadOrNull(strictReads) { reader.read(DistanceRecord::class, range) }.orEmpty()
            } else {
                emptyList()
            }
        val workoutWindows =
            exerciseSessions.map {
                WorkoutSessionWindow(it.startTime, it.endTime, it.metadata.dataOrigin.packageName)
            }
        val distanceMetrics =
            distanceRecords.map {
                TimedWorkoutMetric(it.startTime, it.endTime, it.metadata.dataOrigin.packageName, it.distance.inMeters)
            }
        exerciseSessions.forEach { session ->
            val start = session.startTime.atZone(zone)
            add(
                start.toLocalDate(),
                JournalLine(
                    "Workout · ${formatDurationSeconds(
                        java.time.Duration
                            .between(session.startTime, session.endTime)
                            .seconds,
                    )} · Health Connect",
                ),
            )
        }
        val powerPermission = HealthPermission.getReadPermission(PowerRecord::class)
        val powerRecords =
            if (powerPermission in granted) {
                journalReadOrNull(strictReads) { reader.read(PowerRecord::class, range) }.orEmpty()
            } else {
                emptyList()
            }
        val cadencePermission = HealthPermission.getReadPermission(CyclingPedalingCadenceRecord::class)
        val cadenceRecords =
            if (cadencePermission in granted) {
                journalReadOrNull(strictReads) { reader.read(CyclingPedalingCadenceRecord::class, range) }.orEmpty()
            } else {
                emptyList()
            }
        val speedPermission = HealthPermission.getReadPermission(SpeedRecord::class)
        val speedRecords =
            if (speedPermission in granted) {
                journalReadOrNull(strictReads) { reader.read(SpeedRecord::class, range) }.orEmpty()
            } else {
                emptyList()
            }
        val runningCadencePermission = HealthPermission.getReadPermission(StepsCadenceRecord::class)
        val runningCadenceRecords =
            if (runningCadencePermission in granted) {
                journalReadOrNull(strictReads) { reader.read(StepsCadenceRecord::class, range) }.orEmpty()
            } else {
                emptyList()
            }

        fun belongsToSingleWorkout(
            recordStart: java.time.Instant,
            recordEnd: java.time.Instant,
            source: String,
            session: ExerciseSessionRecord,
        ) = session.metadata.dataOrigin.packageName == source &&
            recordStart >= session.startTime &&
            recordEnd <= session.endTime &&
            exerciseSessions.count {
                it.metadata.dataOrigin.packageName == source &&
                    recordStart >= it.startTime &&
                    recordEnd <= it.endTime
            } == 1
        exerciseSessions.forEach { session ->
            val source = session.metadata.dataOrigin.packageName
            val activity =
                ExerciseSessionRecord.EXERCISE_TYPE_INT_TO_STRING_MAP[session.exerciseType]
                    ?.replace('_', ' ')
                    ?.lowercase()
                    ?.replaceFirstChar(Char::uppercase) ?: "Workout"
            val date = session.startTime.atZone(zone).toLocalDate()
            val durationMinutes =
                java.time.Duration
                    .between(session.startTime, session.endTime)
                    .toMinutes()
            val sessionStartMillis = session.startTime.toEpochMilli()
            val powerSamples =
                powerRecords
                    .filter {
                        it.metadata.dataOrigin.packageName == source &&
                            belongsToSingleWorkout(it.startTime, it.endTime, source, session)
                    }.flatMap { it.samples }
                    .map { it.power.inWatts }
                    .filter(Double::isFinite)
            powerSamples.average().takeIf { it.isFinite() && powerSamples.isNotEmpty() }?.let {
                workoutMetricsByDate
                    .getOrPut(date) { mutableListOf() }
                    .add(
                        WorkoutMetricObservation(
                            activity,
                            source,
                            "Power (W)",
                            date,
                            sessionStartMillis,
                            it,
                            durationMinutes,
                            powerSamples.size,
                        ),
                    )
            }
            val speedSamples =
                speedRecords
                    .filter {
                        it.metadata.dataOrigin.packageName == source &&
                            belongsToSingleWorkout(it.startTime, it.endTime, source, session)
                    }.flatMap { it.samples }
                    .map { it.speed.inMetersPerSecond }
                    .filter(Double::isFinite)
            speedSamples.average().takeIf { it.isFinite() && speedSamples.isNotEmpty() }?.let {
                workoutMetricsByDate
                    .getOrPut(date) { mutableListOf() }
                    .add(
                        WorkoutMetricObservation(
                            activity,
                            source,
                            "Speed (m/s)",
                            date,
                            sessionStartMillis,
                            it,
                            durationMinutes,
                            speedSamples.size,
                        ),
                    )
            }
            val heartRateSamples =
                heartRateRecords
                    .filter {
                        it.metadata.dataOrigin.packageName == source &&
                            belongsToSingleWorkout(it.startTime, it.endTime, source, session)
                    }.flatMap { it.samples }
                    .filter {
                        it.time >= session.startTime && it.time < session.endTime && it.beatsPerMinute > 0
                    }.distinctBy { it.time to it.beatsPerMinute }
            if (heartRateSamples.size >= 2) {
                val averageHeartRate = heartRateSamples.map { it.beatsPerMinute.toDouble() }.average()
                if (averageHeartRate.isFinite()) {
                    workoutMetricsByDate
                        .getOrPut(date) { mutableListOf() }
                        .add(
                            WorkoutMetricObservation(
                                activity,
                                source,
                                "Average heart rate (bpm)",
                                date,
                                sessionStartMillis,
                                averageHeartRate,
                                durationMinutes,
                                heartRateSamples.size,
                            ),
                        )
                }
            }
            if (session.exerciseType in
                setOf(
                    ExerciseSessionRecord.EXERCISE_TYPE_RUNNING,
                    ExerciseSessionRecord.EXERCISE_TYPE_RUNNING_TREADMILL,
                )
            ) {
                val distance =
                    sumUnambiguousSessionMetric(
                        WorkoutSessionWindow(session.startTime, session.endTime, source),
                        workoutWindows,
                        distanceMetrics,
                    )
                val paceMinutesPerKilometer =
                    distance?.takeIf { it.isFinite() && it > 0.0 }?.let {
                        java.time.Duration
                            .between(session.startTime, session.endTime)
                            .seconds / 60.0 * 1000.0 / it
                    }
                paceMinutesPerKilometer?.takeIf { it.isFinite() && it > 0.0 }?.let {
                    workoutMetricsByDate
                        .getOrPut(date) { mutableListOf() }
                        .add(
                            WorkoutMetricObservation(
                                activity,
                                source,
                                "Elapsed pace (min/km)",
                                date,
                                sessionStartMillis,
                                it,
                                durationMinutes,
                            ),
                        )
                }
            }
            if (session.exerciseType in
                setOf(
                    ExerciseSessionRecord.EXERCISE_TYPE_BIKING,
                    ExerciseSessionRecord.EXERCISE_TYPE_BIKING_STATIONARY,
                )
            ) {
                val cadenceSamples =
                    cadenceRecords
                        .filter {
                            it.metadata.dataOrigin.packageName == source &&
                                belongsToSingleWorkout(it.startTime, it.endTime, source, session)
                        }.flatMap { it.samples }
                        .map { it.revolutionsPerMinute }
                        .filter(Double::isFinite)
                cadenceSamples.average().takeIf { it.isFinite() && cadenceSamples.isNotEmpty() }?.let {
                    workoutMetricsByDate
                        .getOrPut(date) { mutableListOf() }
                        .add(
                            WorkoutMetricObservation(
                                activity,
                                source,
                                "Cadence (rpm)",
                                date,
                                sessionStartMillis,
                                it,
                                durationMinutes,
                                cadenceSamples.size,
                            ),
                        )
                }
            }
            if (session.exerciseType in
                setOf(
                    ExerciseSessionRecord.EXERCISE_TYPE_RUNNING,
                    ExerciseSessionRecord.EXERCISE_TYPE_RUNNING_TREADMILL,
                )
            ) {
                val runningCadenceSamples =
                    runningCadenceRecords
                        .filter {
                            it.metadata.dataOrigin.packageName == source &&
                                belongsToSingleWorkout(it.startTime, it.endTime, source, session)
                        }.flatMap { it.samples }
                        .map { it.rate }
                        .filter(Double::isFinite)
                runningCadenceSamples.average().takeIf { it.isFinite() && runningCadenceSamples.isNotEmpty() }?.let {
                    workoutMetricsByDate
                        .getOrPut(date) { mutableListOf() }
                        .add(
                            WorkoutMetricObservation(
                                activity,
                                source,
                                "Running cadence (steps/min)",
                                date,
                                sessionStartMillis,
                                it,
                                durationMinutes,
                                runningCadenceSamples.size,
                            ),
                        )
                }
            }
        }
        val metrics =
            buildSet {
                if (HealthPermission.getReadPermission(StepsRecord::class) in granted) add(StepsRecord.COUNT_TOTAL)
                if (HealthPermission.getReadPermission(DistanceRecord::class) in
                    granted
                ) {
                    add(DistanceRecord.DISTANCE_TOTAL)
                }
                if (HealthPermission.getReadPermission(ActiveCaloriesBurnedRecord::class) in
                    granted
                ) {
                    add(ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL)
                }
                if (HealthPermission.getReadPermission(TotalCaloriesBurnedRecord::class) in
                    granted
                ) {
                    add(TotalCaloriesBurnedRecord.ENERGY_TOTAL)
                }
                if (HealthPermission.getReadPermission(ElevationGainedRecord::class) in
                    granted
                ) {
                    add(ElevationGainedRecord.ELEVATION_GAINED_TOTAL)
                }
                if (HealthPermission.getReadPermission(ExerciseSessionRecord::class) in
                    granted
                ) {
                    add(ExerciseSessionRecord.EXERCISE_DURATION_TOTAL)
                }
                if (HealthPermission.getReadPermission(FloorsClimbedRecord::class) in
                    granted
                ) {
                    add(FloorsClimbedRecord.FLOORS_CLIMBED_TOTAL)
                }
                if (activityIntensitySupported &&
                    HealthPermission.getReadPermission(ActivityIntensityRecord::class) in granted
                ) {
                    add(ActivityIntensityRecord.INTENSITY_MINUTES_TOTAL)
                }
            }
        dates.forEach { date ->
            val slices = journalTimeSlices(date, zone)
            if (metrics.isNotEmpty()) {
                journalReadOrNull(strictReads) {
                    client
                        .aggregateGroupByDuration(
                            AggregateGroupByDurationRequest(
                                metrics,
                                TimeRangeFilter.between(slices.first().first, slices.last().second),
                                java.time.Duration.ofHours(1),
                            ),
                        ).forEach groups@{ group ->
                            val slice =
                                slices.firstOrNull { group.startTime >= it.first && group.startTime < it.second }
                                    ?: return@groups
                            group.result[StepsRecord.COUNT_TOTAL]?.let {
                                activitySamples.getOrPut(date to "steps") { mutableMapOf() }[slice.first] =
                                    it.toDouble()
                            }
                            group.result[DistanceRecord.DISTANCE_TOTAL]?.let {
                                activitySamples.getOrPut(date to "distance") { mutableMapOf() }[slice.first] =
                                    it.inKilometers
                            }
                            group.result[ActiveCaloriesBurnedRecord.ACTIVE_CALORIES_TOTAL]?.let {
                                activitySamples.getOrPut(
                                    date to "activeCalories",
                                ) { mutableMapOf() }[slice.first] =
                                    it.inKilocalories
                            }
                            group.result[TotalCaloriesBurnedRecord.ENERGY_TOTAL]?.let {
                                activitySamples.getOrPut(
                                    date to "totalCalories",
                                ) { mutableMapOf() }[slice.first] =
                                    it.inKilocalories
                            }
                            group.result[ElevationGainedRecord.ELEVATION_GAINED_TOTAL]?.let {
                                activitySamples.getOrPut(
                                    date to "elevation",
                                ) { mutableMapOf() }[slice.first] =
                                    it.inMeters
                            }
                            group.result[ExerciseSessionRecord.EXERCISE_DURATION_TOTAL]?.let {
                                activitySamples.getOrPut(
                                    date to "exercise",
                                ) { mutableMapOf() }[slice.first] =
                                    it.toMinutes().toDouble()
                            }
                            group.result[FloorsClimbedRecord.FLOORS_CLIMBED_TOTAL]?.let {
                                activitySamples.getOrPut(
                                    date to "floors",
                                ) { mutableMapOf() }[slice.first] =
                                    it
                            }
                            group.result[ActivityIntensityRecord.INTENSITY_MINUTES_TOTAL]?.let {
                                activitySamples.getOrPut(
                                    date to "intensity",
                                ) { mutableMapOf() }[slice.first] =
                                    it.toDouble()
                            }
                        }
                }
            }

            fun addActivityMetric(
                key: String,
                label: String,
                unit: String,
                precision: Int = 0,
            ) {
                val samples = activitySamples[date to key].orEmpty()
                val sliceValues = slices.map { samples[it.first] }
                val total = sliceValues.filterNotNull().takeIf { it.isNotEmpty() }?.sum() ?: return
                val sparkline =
                    if (key == "steps" || key == "floors") {
                        journalCumulativeSparkline(sliceValues).orEmpty()
                    } else {
                        sliceValues.map { value -> value?.let { JournalSparklinePoint(it, it, it) } }.trendOrEmpty()
                    }
                val formatted = if (precision == 0) total.toLong().toString() else "%.${precision}f".format(total)
                add(
                    date,
                    JournalLine(
                        "$label: $formatted$unit",
                        HealthCategory.Activity,
                        when (key) {
                            "steps" -> "Steps today"
                            "distance" -> "Distance"
                            "activeCalories" -> "Active calories"
                            "totalCalories" -> "Total calories"
                            "elevation" -> "Elevation gained"
                            "exercise" -> "Exercise"
                            "floors" -> "Floors climbed"
                            else -> "Activity intensity"
                        },
                        sparkline,
                    ),
                )
            }
            addActivityMetric("steps", "Steps", "")
            addActivityMetric("distance", "Distance", " km", 1)
            addActivityMetric("activeCalories", "Active calories", " kcal")
            addActivityMetric("totalCalories", "Total calories", " kcal")
            addActivityMetric("elevation", "Elevation gained", " m", 1)
            addActivityMetric("exercise", "Exercise", " min")
            addActivityMetric("floors", "Floors climbed", "", 1)
            addActivityMetric("intensity", "Activity intensity", " min")
        }
        val vitalPermissions =
            listOf(
                HeartRateRecord::class to HealthPermission.getReadPermission(HeartRateRecord::class),
                RespiratoryRateRecord::class to HealthPermission.getReadPermission(RespiratoryRateRecord::class),
                OxygenSaturationRecord::class to HealthPermission.getReadPermission(OxygenSaturationRecord::class),
            )
        if (vitalPermissions[0].second in granted) {
            heartRateRecords.forEach { record ->
                val source =
                    journalSource(
                        record.metadata.dataOrigin.packageName,
                        record.metadata.device?.type,
                        record.metadata.device?.manufacturer,
                        record.metadata.device?.model,
                        record.metadata.recordingMethod,
                    )
                record.samples.forEach { sample ->
                    addVital(sample.time, "Heart rate", sample.beatsPerMinute.toDouble(), source)
                }
            }
        }
        if (vitalPermissions[1].second in granted) {
            journalReadOrNull(strictReads) {
                reader.read(RespiratoryRateRecord::class, range).forEach { record ->
                    val source =
                        journalSource(
                            record.metadata.dataOrigin.packageName,
                            record.metadata.device?.type,
                            record.metadata.device?.manufacturer,
                            record.metadata.device?.model,
                            record.metadata.recordingMethod,
                        )
                    addVital(record.time, "Respiratory rate", record.rate, source)
                }
            }
        }
        if (vitalPermissions[2].second in granted) {
            journalReadOrNull(strictReads) {
                reader.read(OxygenSaturationRecord::class, range).forEach { record ->
                    val source =
                        journalSource(
                            record.metadata.dataOrigin.packageName,
                            record.metadata.device?.type,
                            record.metadata.device?.manufacturer,
                            record.metadata.device?.model,
                            record.metadata.recordingMethod,
                        )
                    addVital(record.time, "Oxygen saturation", record.percentage.value, source)
                }
            }
        }
        val restingPermission = HealthPermission.getReadPermission(RestingHeartRateRecord::class)
        if (restingPermission in granted) {
            journalReadOrNull(strictReads) {
                reader.read(RestingHeartRateRecord::class, range).forEach {
                    addMeasurement(
                        it.time,
                        "Resting heart rate",
                        HealthCategory.Vitals,
                        "${it.beatsPerMinute} bpm",
                        it.metadata.dataOrigin.packageName,
                    )
                }
            }
        }
        val bloodPressurePermission = HealthPermission.getReadPermission(BloodPressureRecord::class)
        if (bloodPressurePermission in granted) {
            journalReadOrNull(strictReads) {
                reader.read(BloodPressureRecord::class, range).forEach { record ->
                    val systolic = record.systolic.inMillimetersOfMercury
                    val diastolic = record.diastolic.inMillimetersOfMercury
                    addMeasurement(
                        record.time,
                        "Blood pressure",
                        HealthCategory.Vitals,
                        "${systolic.toInt()}/${diastolic.toInt()} mmHg",
                        record.metadata.dataOrigin.packageName,
                    )
                    addMeasurement(
                        record.time,
                        "Pulse pressure",
                        HealthCategory.Vitals,
                        "${(systolic - diastolic).toInt()} mmHg",
                        record.metadata.dataOrigin.packageName,
                    )
                }
            }
        }
        val glucosePermission = HealthPermission.getReadPermission(BloodGlucoseRecord::class)
        if (glucosePermission in granted) {
            journalReadOrNull(strictReads) {
                reader.read(BloodGlucoseRecord::class, range).forEach {
                    addMeasurement(
                        it.time,
                        "Blood glucose",
                        HealthCategory.Vitals,
                        "${"%.1f".format(it.level.inMillimolesPerLiter)} mmol/L",
                        it.metadata.dataOrigin.packageName,
                    )
                }
            }
        }
        val temperaturePermission = HealthPermission.getReadPermission(BodyTemperatureRecord::class)
        if (temperaturePermission in granted) {
            journalReadOrNull(strictReads) {
                reader.read(BodyTemperatureRecord::class, range).forEach {
                    addMeasurement(
                        it.time,
                        "Body temperature",
                        HealthCategory.Vitals,
                        "${"%.1f".format(it.temperature.inCelsius)} °C",
                        it.metadata.dataOrigin.packageName,
                    )
                }
            }
        }
        val hrvPermission = HealthPermission.getReadPermission(HeartRateVariabilityRmssdRecord::class)
        if (hrvPermission in granted) {
            journalReadOrNull(strictReads) {
                reader.read(HeartRateVariabilityRmssdRecord::class, range).forEach { record ->
                    val source =
                        journalSource(
                            record.metadata.dataOrigin.packageName,
                            record.metadata.device?.type,
                            record.metadata.device?.manufacturer,
                            record.metadata.device?.model,
                            record.metadata.recordingMethod,
                        )
                    addVital(record.time, "HRV", record.heartRateVariabilityMillis, source)
                }
            }
        }

        suspend fun <T : androidx.health.connect.client.records.Record> readBody(
            permission: String,
            type: kotlin.reflect.KClass<T>,
            addRecord: (T) -> Unit,
        ) {
            if (permission in granted) {
                journalReadOrNull(strictReads) {
                    reader.read(type, range).forEach(addRecord)
                }
            }
        }
        readBody(HealthPermission.getReadPermission(WeightRecord::class), WeightRecord::class) {
            addMeasurement(
                it.time,
                "Weight",
                HealthCategory.Body,
                "${"%.1f".format(it.weight.inKilograms)} kg",
                it.metadata.dataOrigin.packageName,
                it.weight.inKilograms,
            )
        }
        readBody(HealthPermission.getReadPermission(HeightRecord::class), HeightRecord::class) {
            addMeasurement(
                it.time,
                "Height",
                HealthCategory.Body,
                "${"%.0f".format(it.height.inMeters * 100)} cm",
                it.metadata.dataOrigin.packageName,
                it.height.inMeters * 100,
            )
        }
        readBody(HealthPermission.getReadPermission(BodyFatRecord::class), BodyFatRecord::class) {
            addMeasurement(
                it.time,
                "Body fat",
                HealthCategory.Body,
                "${"%.1f".format(it.percentage.value)}%",
                it.metadata.dataOrigin.packageName,
                it.percentage.value,
            )
        }
        readBody(HealthPermission.getReadPermission(LeanBodyMassRecord::class), LeanBodyMassRecord::class) {
            addMeasurement(
                it.time,
                "Lean body mass",
                HealthCategory.Body,
                "${"%.1f".format(it.mass.inKilograms)} kg",
                it.metadata.dataOrigin.packageName,
                it.mass.inKilograms,
            )
        }
        readBody(HealthPermission.getReadPermission(BoneMassRecord::class), BoneMassRecord::class) {
            addMeasurement(
                it.time,
                "Bone mass",
                HealthCategory.Body,
                "${"%.1f".format(it.mass.inKilograms)} kg",
                it.metadata.dataOrigin.packageName,
                it.mass.inKilograms,
            )
        }
        readBody(HealthPermission.getReadPermission(BodyWaterMassRecord::class), BodyWaterMassRecord::class) {
            addMeasurement(
                it.time,
                "Body water mass",
                HealthCategory.Body,
                "${"%.1f".format(it.mass.inKilograms)} kg",
                it.metadata.dataOrigin.packageName,
                it.mass.inKilograms,
            )
        }
        readBody(HealthPermission.getReadPermission(BasalMetabolicRateRecord::class), BasalMetabolicRateRecord::class) {
            addMeasurement(
                it.time,
                "Basal metabolic rate",
                HealthCategory.Body,
                "${it.basalMetabolicRate.inKilocaloriesPerDay.toInt()} kcal/day",
                it.metadata.dataOrigin.packageName,
                it.basalMetabolicRate.inKilocaloriesPerDay,
            )
        }
    }
    vitalSamples.forEach { (key, values) ->
        val (date, name) = key
        val summary = summarizeJournalMeasurements(values.map { it.value }) ?: return@forEach
        val slices = journalTimeSlices(date, zone)
        val sparkline =
            slices.map { (start, end) ->
                summarizeJournalMeasurements(values.filter { it.instant >= start && it.instant < end }.map { it.value })
                    ?.let { JournalSparklinePoint(it.minimum, it.average, it.maximum) }
            }
        val line =
            when (name) {
                "HRV" -> "HRV: ${"%.0f".format(summary.average)} ms"
                "Heart rate" -> formatJournalMetricRange(name, summary, "bpm")
                "Respiratory rate" -> formatJournalMetricRange(name, summary, "breaths/min", 1)
                else -> formatJournalMetricRange(name, summary, "%")
            }
        val widgetTitle = if (name == "HRV") "Heart-rate variability" else name
        val unit =
            when (name) {
                "HRV" -> "ms"
                "Heart rate" -> "bpm"
                "Respiratory rate" -> "breaths/min"
                else -> "%"
            }
        values.groupBy { it.source }.forEach sourceGroup@{ (source, sourceSamples) ->
            val sourceValues = sourceSamples.map { it.value }.filter { it.isFinite() && it > 0.0 }
            val sourceSummary = summarizeJournalMeasurements(sourceValues) ?: return@sourceGroup
            vitalMetricsByDate.getOrPut(date) { mutableListOf() }.add(
                JournalVitalSummary(widgetTitle, unit, source, sourceSummary, sourceValues.size),
            )
        }
        add(date, JournalLine(line, HealthCategory.Vitals, widgetTitle, sparkline))
    }
    weatherSamples
        .filter { it.timeMillis >= rangeStart.toEpochMilli() && it.timeMillis < rangeEnd.toEpochMilli() }
        .filter { it.temperatureC != null || it.pressureHpa != null || it.weatherCode != null }
        .groupBy { sample ->
            val at =
                java.time.Instant
                    .ofEpochMilli(sample.timeMillis)
                    .atZone(zone)
            at.toLocalDate()
        }.forEach { (bucket, samples) ->
            val latest = samples.maxBy { it.timeMillis }
            val temperatures = samples.mapNotNull { it.temperatureC }
            val pressures = samples.filter { it.pressureHpa != null }
            val pressureSource =
                when {
                    pressures.isEmpty() -> null
                    pressures.all { it.pressureIsDeviceMeasured } -> "device"
                    pressures.none { it.pressureIsDeviceMeasured } -> "modeled"
                    else -> "mixed sources"
                }
            val slices = journalTimeSlices(bucket, zone)

            fun weatherSparkline(value: (WeatherSample) -> Double?): List<JournalSparklinePoint?> =
                slices
                    .map { (start, end) ->
                        summarizeJournalMeasurements(
                            samples
                                .filter { it.timeMillis >= start.toEpochMilli() && it.timeMillis < end.toEpochMilli() }
                                .mapNotNull(
                                    value,
                                ),
                        )?.let { JournalSparklinePoint(it.minimum, it.average, it.maximum) }
                    }.trendOrEmpty()
            temperatures.takeIf { it.isNotEmpty() }?.let {
                add(
                    bucket,
                    JournalLine(
                        "Temperature: ${"%.1f".format(it.average())} °C avg",
                        HealthCategory.Weather,
                        "Current conditions",
                        weatherSparkline { it.temperatureC },
                    ),
                )
            }
            pressures.mapNotNull { it.pressureHpa }.takeIf { it.isNotEmpty() }?.let {
                add(
                    bucket,
                    JournalLine(
                        "Pressure: ${"%.1f".format(it.average())} hPa avg ($pressureSource)",
                        HealthCategory.Weather,
                        "Current conditions",
                        weatherSparkline { it.pressureHpa },
                    ),
                )
            }
            latest.weatherCode?.let {
                add(
                    bucket,
                    JournalLine(
                        "Weather: ${WeatherContextStore.weatherDescription(it)}",
                        HealthCategory.Weather,
                        "Current conditions",
                    ),
                )
            }
        }
    medications.forEach { entry ->
        dates.forEach { date ->
            journalMedicationDoseOccurrences(entry, date).forEach { occurrence ->
                val label =
                    when {
                        occurrence.scheduled && occurrence.recorded ->
                            "scheduled ${occurrence.time} · user recorded ${occurrence.status.label}"
                        occurrence.scheduled -> "scheduled ${occurrence.time} · no dose status recorded"
                        else -> "user-recorded dose ${occurrence.time} · ${occurrence.status.label}"
                    }
                add(
                    date,
                    JournalLine(
                        "${entry.name} · $label",
                        medicationDose = occurrence,
                    ),
                )
            }
        }
    }
    return dates.map { date ->
        JournalDay(
            date,
            content.getValue(date),
            sleepMinutesByDate[date],
            workoutMetricsByDate[date].orEmpty(),
            bodyMetricsByDate[date].orEmpty(),
            vitalMetricsByDate[date].orEmpty(),
        )
    }
}
