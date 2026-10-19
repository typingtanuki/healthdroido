package com.github.typingtanuki.healthdroido

import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ActivityIntensityRecord
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.FloorsClimbedRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.HeartRateVariabilityRmssdRecord
import androidx.health.connect.client.records.OxygenSaturationRecord
import androidx.health.connect.client.records.RespiratoryRateRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.records.SleepSessionRecord
import androidx.health.connect.client.request.AggregateGroupByDurationRequest
import androidx.health.connect.client.time.TimeRangeFilter
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.CancellationException

private suspend fun <T> journalReadOrNull(block: suspend () -> T): T? = try {
    block()
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (_: Exception) {
    null
}

private fun formatJournalDuration(minutes: Long): String =
    if (minutes < 60) "$minutes min" else "${minutes / 60}h ${minutes % 60}m"

private fun List<JournalSparklinePoint?>.trendOrEmpty(): List<JournalSparklinePoint?> = journalSparklineValues(this).orEmpty()

internal interface JournalRecordReader {
    suspend fun <T : androidx.health.connect.client.records.Record> read(type: kotlin.reflect.KClass<T>, range: TimeRangeFilter): List<T>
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
): List<JournalDay> {
    val dates = (if (includePreviousDate) listOf(weekStart.minusDays(1)) else emptyList()) + journalWeekDates(weekStart)
    val content = dates.associateWith { mutableListOf<JournalLine>() }.toMutableMap()
    val vitalSamples = mutableMapOf<Pair<LocalDate, String>, MutableList<Pair<java.time.Instant, Double>>>()
    val activitySamples = mutableMapOf<Pair<LocalDate, String>, MutableMap<java.time.Instant, Double>>()
    fun add(date: LocalDate, line: JournalLine) { content[date]?.add(line) }
    fun addVital(instant: java.time.Instant, name: String, value: Double) {
        vitalSamples.getOrPut(instant.atZone(zone).toLocalDate() to name) { mutableListOf() }.add(instant to value)
    }
    val rangeStart = (if (includePreviousDate) weekStart.minusDays(1) else weekStart).atStartOfDay(zone).toInstant()
    val rangeEnd = weekStart.plusDays(7).atStartOfDay(zone).toInstant()
    val range = TimeRangeFilter.between(rangeStart, rangeEnd)

    localActivities.filter { it.startMillis >= rangeStart.toEpochMilli() && it.startMillis < rangeEnd.toEpochMilli() }
        .forEach { activity ->
            val start = java.time.Instant.ofEpochMilli(activity.startMillis).atZone(zone)
            val duration = (activity.endMillis - activity.startMillis) / 60_000
            add(start.toLocalDate(), JournalLine("${activity.type} · ${duration} min · ${"%.1f".format(activity.distanceMeters / 1000)} km · ${if (activity.isManual) "manual" else "detected"}"))
        }
    if (client != null) {
        val sleepPermission = HealthPermission.getReadPermission(SleepSessionRecord::class)
        val sleepSessions = if (sleepPermission in granted) {
            journalReadOrNull { reader.read(SleepSessionRecord::class, range) }.orEmpty()
        } else emptyList()
        dates.forEach { date ->
            val intervals = sleepSessions.map { it.startTime to it.endTime }
                .filter { it.first.atZone(zone).toLocalDate() == date }
            val minutes = sumNonOverlappingDurations(intervals).toMinutes()
            if (minutes > 0) {
                val sparkline = journalTimeSlices(date, zone).map { (sliceStart, sliceEnd) ->
                    val overlap = intervals.mapNotNull { (start, end) ->
                        val from = maxOf(start, sliceStart)
                        val to = minOf(end, sliceEnd)
                        (from to to).takeIf { from < to }
                    }
                    sumNonOverlappingDurations(overlap).toMinutes().toDouble().takeIf { overlap.isNotEmpty() }
                        ?.let { JournalSparklinePoint(it, it, it) }
                }.trendOrEmpty()
                add(date, JournalLine("Sleep: ${formatJournalDuration(minutes)}", HealthCategory.Sleep, "Last sleep", sparkline))
            }
        }
        val sessionPermission = HealthPermission.getReadPermission(ExerciseSessionRecord::class)
        if (sessionPermission in granted) journalReadOrNull {
            reader.read(ExerciseSessionRecord::class, range).forEach { session ->
                val start = session.startTime.atZone(zone)
                add(start.toLocalDate(), JournalLine("Workout · ${java.time.Duration.between(session.startTime, session.endTime).toMinutes()} min · Health Connect"))
            }
        }
        val metrics = buildSet {
            if (HealthPermission.getReadPermission(StepsRecord::class) in granted) add(StepsRecord.COUNT_TOTAL)
            if (HealthPermission.getReadPermission(FloorsClimbedRecord::class) in granted) add(FloorsClimbedRecord.FLOORS_CLIMBED_TOTAL)
            if (activityIntensitySupported && HealthPermission.getReadPermission(ActivityIntensityRecord::class) in granted) {
                add(ActivityIntensityRecord.INTENSITY_MINUTES_TOTAL)
            }
        }
        dates.forEach { date ->
            val slices = journalTimeSlices(date, zone)
            if (metrics.isNotEmpty()) journalReadOrNull {
                client.aggregateGroupByDuration(
                    AggregateGroupByDurationRequest(
                        metrics,
                        TimeRangeFilter.between(slices.first().first, slices.last().second),
                        java.time.Duration.ofHours(1),
                    ),
                ).forEach groups@{ group ->
                    val slice = slices.firstOrNull { group.startTime >= it.first && group.startTime < it.second } ?: return@groups
                    group.result[StepsRecord.COUNT_TOTAL]?.let { activitySamples.getOrPut(date to "steps") { mutableMapOf() }[slice.first] = it.toDouble() }
                    group.result[FloorsClimbedRecord.FLOORS_CLIMBED_TOTAL]?.let { activitySamples.getOrPut(date to "floors") { mutableMapOf() }[slice.first] = it }
                    group.result[ActivityIntensityRecord.INTENSITY_MINUTES_TOTAL]?.let { activitySamples.getOrPut(date to "intensity") { mutableMapOf() }[slice.first] = it.toDouble() }
                }
            }
            fun addActivityMetric(key: String, label: String, unit: String, precision: Int = 0) {
                val samples = activitySamples[date to key].orEmpty()
                val sliceValues = slices.map { samples[it.first] }
                val total = sliceValues.filterNotNull().takeIf { it.isNotEmpty() }?.sum() ?: return
                val sparkline = if (key == "steps" || key == "floors") {
                    journalCumulativeSparkline(sliceValues).orEmpty()
                } else {
                    sliceValues.map { value -> value?.let { JournalSparklinePoint(it, it, it) } }.trendOrEmpty()
                }
                val formatted = if (precision == 0) total.toLong().toString() else "%.${precision}f".format(total)
                add(date, JournalLine("$label: $formatted$unit", HealthCategory.Activity, when (key) {
                    "steps" -> "Steps today"
                    "floors" -> "Floors climbed"
                    else -> "Activity intensity"
                }, sparkline))
            }
            addActivityMetric("steps", "Steps", "")
            addActivityMetric("floors", "Floors climbed", "", 1)
            addActivityMetric("intensity", "Activity intensity", " min")
        }
        val vitalPermissions = listOf(
            HeartRateRecord::class to HealthPermission.getReadPermission(HeartRateRecord::class),
            RespiratoryRateRecord::class to HealthPermission.getReadPermission(RespiratoryRateRecord::class),
            OxygenSaturationRecord::class to HealthPermission.getReadPermission(OxygenSaturationRecord::class),
        )
        if (vitalPermissions[0].second in granted) journalReadOrNull {
            reader.read(HeartRateRecord::class, range).forEach { record -> record.samples.forEach { sample ->
                addVital(sample.time, "Heart rate", sample.beatsPerMinute.toDouble())
            } }
        }
        if (vitalPermissions[1].second in granted) journalReadOrNull {
            reader.read(RespiratoryRateRecord::class, range).forEach { record ->
                addVital(record.time, "Respiratory rate", record.rate)
            }
        }
        if (vitalPermissions[2].second in granted) journalReadOrNull {
            reader.read(OxygenSaturationRecord::class, range).forEach { record ->
                addVital(record.time, "Oxygen saturation", record.percentage.value)
            }
        }
        val hrvPermission = HealthPermission.getReadPermission(HeartRateVariabilityRmssdRecord::class)
        if (hrvPermission in granted) journalReadOrNull {
            reader.read(HeartRateVariabilityRmssdRecord::class, range).forEach { record ->
                addVital(record.time, "HRV", record.heartRateVariabilityMillis)
            }
        }
    }
    vitalSamples.forEach { (key, values) ->
        val (date, name) = key
        val summary = summarizeJournalMeasurements(values.map { it.second }) ?: return@forEach
        val slices = journalTimeSlices(date, zone)
        val sparkline = slices.map { (start, end) ->
            summarizeJournalMeasurements(values.filter { it.first >= start && it.first < end }.map { it.second })
                ?.let { JournalSparklinePoint(it.minimum, it.average, it.maximum) }
        }
        val line = when (name) {
            "HRV" -> "HRV: ${"%.0f".format(summary.average)} ms"
            "Heart rate" -> formatJournalMetricRange(name, summary, "bpm")
            "Respiratory rate" -> formatJournalMetricRange(name, summary, "breaths/min", 1)
            else -> formatJournalMetricRange(name, summary, "%")
        }
        val widgetTitle = if (name == "HRV") "Heart-rate variability" else name
        add(date, JournalLine(line, HealthCategory.Vitals, widgetTitle, sparkline))
    }
    weatherSamples.filter { it.timeMillis >= rangeStart.toEpochMilli() && it.timeMillis < rangeEnd.toEpochMilli() }
        .filter { it.temperatureC != null || it.pressureHpa != null || it.weatherCode != null }
        .groupBy { sample ->
            val at = java.time.Instant.ofEpochMilli(sample.timeMillis).atZone(zone)
            at.toLocalDate()
        }.forEach { (bucket, samples) ->
            val latest = samples.maxBy { it.timeMillis }
            val temperatures = samples.mapNotNull { it.temperatureC }
            val pressures = samples.filter { it.pressureHpa != null }
            val pressureSource = when {
                pressures.isEmpty() -> null
                pressures.all { it.pressureIsDeviceMeasured } -> "device"
                pressures.none { it.pressureIsDeviceMeasured } -> "modeled"
                else -> "mixed sources"
            }
            val slices = journalTimeSlices(bucket, zone)
            fun weatherSparkline(value: (WeatherSample) -> Double?): List<JournalSparklinePoint?> = slices.map { (start, end) ->
                summarizeJournalMeasurements(
                    samples.filter { it.timeMillis >= start.toEpochMilli() && it.timeMillis < end.toEpochMilli() }.mapNotNull(value),
                )?.let { JournalSparklinePoint(it.minimum, it.average, it.maximum) }
            }.trendOrEmpty()
            temperatures.takeIf { it.isNotEmpty() }?.let {
                add(bucket, JournalLine(
                    "Temperature: ${"%.1f".format(it.average())} °C avg",
                    HealthCategory.Weather,
                    "Current conditions",
                    weatherSparkline { it.temperatureC },
                ))
            }
            pressures.mapNotNull { it.pressureHpa }.takeIf { it.isNotEmpty() }?.let {
                add(bucket, JournalLine(
                    "Pressure: ${"%.1f".format(it.average())} hPa avg ($pressureSource)",
                    HealthCategory.Weather,
                    "Current conditions",
                    weatherSparkline { it.pressureHpa },
                ))
            }
            latest.weatherCode?.let {
                add(bucket, JournalLine("Weather: ${WeatherContextStore.weatherDescription(it)}", HealthCategory.Weather, "Current conditions"))
            }
        }
    medications.forEach { entry ->
        dates.forEach { date ->
            journalMedicationDoseOccurrences(entry, date).forEach { occurrence ->
                val label = when {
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
    return dates.map { date -> JournalDay(date, content.getValue(date)) }
}
