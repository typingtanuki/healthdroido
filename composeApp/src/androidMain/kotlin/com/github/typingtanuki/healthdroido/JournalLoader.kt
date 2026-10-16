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
): List<JournalDay> {
    val dates = journalWeekDates(weekStart)
    val content = dates.associateWith { date -> JournalPeriod.entries.associateWith { mutableListOf<JournalLine>() }.toMutableMap() }.toMutableMap()
    val vitalSamples = mutableMapOf<Triple<LocalDate, JournalPeriod, String>, MutableList<Pair<java.time.Instant, Double>>>()
    val activitySamples = mutableMapOf<Triple<LocalDate, JournalPeriod, String>, MutableMap<java.time.Instant, Double>>()
    fun add(date: LocalDate, period: JournalPeriod, line: JournalLine) { content[date]?.get(period)?.add(line) }
    fun addVital(instant: java.time.Instant, name: String, value: Double) {
        val local = instant.atZone(zone)
        vitalSamples.getOrPut(Triple(journalBucketDate(local.toLocalDate(), local.toLocalTime()), journalPeriod(local.toLocalTime()), name)) { mutableListOf() }
            .add(instant to value)
    }
    val rangeStart = weekStart.atStartOfDay(zone).toInstant()
    val rangeEnd = weekStart.plusDays(7).atTime(6, 0).atZone(zone).toInstant()
    val range = TimeRangeFilter.between(rangeStart, rangeEnd)

    localActivities.filter { it.startMillis >= rangeStart.toEpochMilli() && it.startMillis < rangeEnd.toEpochMilli() }
        .forEach { activity ->
            val start = java.time.Instant.ofEpochMilli(activity.startMillis).atZone(zone)
            val duration = (activity.endMillis - activity.startMillis) / 60_000
            add(journalBucketDate(start.toLocalDate(), start.toLocalTime()), journalPeriod(start.toLocalTime()), JournalLine("${activity.type} · ${duration} min · ${"%.1f".format(activity.distanceMeters / 1000)} km · ${if (activity.isManual) "manual" else "detected"}"))
        }
    if (client != null) {
        val sleepPermission = HealthPermission.getReadPermission(SleepSessionRecord::class)
        val sleepSessions = if (sleepPermission in granted) {
            journalReadOrNull { reader.read(SleepSessionRecord::class, range) }.orEmpty()
        } else emptyList()
        dates.forEach { date ->
            JournalPeriod.entries.forEach { period ->
                val intervals = sleepSessions.map { it.startTime to it.endTime }.filter { (start, _) ->
                    val localStart = start.atZone(zone)
                    journalBucketDate(localStart.toLocalDate(), localStart.toLocalTime()) == date && journalPeriod(localStart.toLocalTime()) == period
                }
                val minutes = sumNonOverlappingDurations(intervals).toMinutes()
                if (minutes > 0) {
                    val sparkline = journalTimeSlices(date, period, zone).map { (sliceStart, sliceEnd) ->
                        val overlap = intervals.mapNotNull { (start, end) ->
                            val from = maxOf(start, sliceStart)
                            val to = minOf(end, sliceEnd)
                            (from to to).takeIf { from < to }
                        }
                        sumNonOverlappingDurations(overlap).toMinutes().toDouble().takeIf { overlap.isNotEmpty() }
                            ?.let { JournalSparklinePoint(it, it, it) }
                    }.trendOrEmpty()
                    add(date, period, JournalLine("Sleep: ${formatJournalDuration(minutes)}", HealthCategory.Sleep, "Last sleep", sparkline))
                }
            }
        }
        val sessionPermission = HealthPermission.getReadPermission(ExerciseSessionRecord::class)
        if (sessionPermission in granted) journalReadOrNull {
            reader.read(ExerciseSessionRecord::class, range).forEach { session ->
                val start = session.startTime.atZone(zone)
                add(journalBucketDate(start.toLocalDate(), start.toLocalTime()), journalPeriod(start.toLocalTime()), JournalLine("Workout · ${java.time.Duration.between(session.startTime, session.endTime).toMinutes()} min · Health Connect"))
            }
        }
        val metrics = buildSet {
            if (HealthPermission.getReadPermission(StepsRecord::class) in granted) add(StepsRecord.COUNT_TOTAL)
            if (HealthPermission.getReadPermission(FloorsClimbedRecord::class) in granted) add(FloorsClimbedRecord.FLOORS_CLIMBED_TOTAL)
            if (activityIntensitySupported && HealthPermission.getReadPermission(ActivityIntensityRecord::class) in granted) {
                add(ActivityIntensityRecord.INTENSITY_MINUTES_TOTAL)
            }
        }
        dates.forEach { date -> JournalPeriod.entries.forEach { period ->
            val slices = journalTimeSlices(date, period, zone)
            if (metrics.isNotEmpty()) journalReadOrNull {
                client.aggregateGroupByDuration(
                    AggregateGroupByDurationRequest(
                        metrics,
                        TimeRangeFilter.between(slices.first().first, slices.last().second),
                        java.time.Duration.ofHours(1),
                    ),
                ).forEach groups@{ group ->
                    val slice = slices.firstOrNull { group.startTime >= it.first && group.startTime < it.second } ?: return@groups
                    group.result[StepsRecord.COUNT_TOTAL]?.let { activitySamples.getOrPut(Triple(date, period, "steps")) { mutableMapOf() }[slice.first] = it.toDouble() }
                    group.result[FloorsClimbedRecord.FLOORS_CLIMBED_TOTAL]?.let { activitySamples.getOrPut(Triple(date, period, "floors")) { mutableMapOf() }[slice.first] = it }
                    group.result[ActivityIntensityRecord.INTENSITY_MINUTES_TOTAL]?.let { activitySamples.getOrPut(Triple(date, period, "intensity")) { mutableMapOf() }[slice.first] = it.toDouble() }
                }
            }
            fun addActivityMetric(key: String, label: String, unit: String, precision: Int = 0) {
                val samples = activitySamples[Triple(date, period, key)].orEmpty()
                val sliceValues = slices.map { samples[it.first] }
                val total = sliceValues.filterNotNull().takeIf { it.isNotEmpty() }?.sum() ?: return
                val sparkline = sliceValues.map { value -> value?.let { JournalSparklinePoint(it, it, it) } }.trendOrEmpty()
                val formatted = if (precision == 0) total.toLong().toString() else "%.${precision}f".format(total)
                add(date, period, JournalLine("$label: $formatted$unit", HealthCategory.Activity, when (key) {
                    "steps" -> "Steps today"
                    "floors" -> "Floors climbed"
                    else -> "Activity intensity"
                }, sparkline))
            }
            addActivityMetric("steps", "Steps", "")
            addActivityMetric("floors", "Floors climbed", "", 1)
            addActivityMetric("intensity", "Activity intensity", " min")
        } }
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
        val (date, period, name) = key
        val summary = summarizeJournalMeasurements(values.map { it.second }) ?: return@forEach
        val slices = journalTimeSlices(date, period, zone)
        val sparkline = slices.map { (start, end) ->
            summarizeJournalMeasurements(values.filter { it.first >= start && it.first < end }.map { it.second })
                ?.let { JournalSparklinePoint(it.minimum, it.average, it.maximum) }
        }.trendOrEmpty()
        val line = when (name) {
            "HRV" -> "HRV: ${"%.0f".format(summary.average)} ms"
            "Heart rate" -> formatJournalMetricRange(name, summary, "bpm")
            "Respiratory rate" -> formatJournalMetricRange(name, summary, "breaths/min", 1)
            else -> formatJournalMetricRange(name, summary, "%")
        }
        val widgetTitle = if (name == "HRV") "Heart-rate variability" else name
        add(date, period, JournalLine(line, HealthCategory.Vitals, widgetTitle, sparkline))
    }
    weatherSamples.filter { it.timeMillis >= rangeStart.toEpochMilli() && it.timeMillis < rangeEnd.toEpochMilli() }
        .filter { it.temperatureC != null || it.pressureHpa != null || it.weatherCode != null }
        .groupBy { sample ->
            val at = java.time.Instant.ofEpochMilli(sample.timeMillis).atZone(zone)
            journalBucketDate(at.toLocalDate(), at.toLocalTime()) to journalPeriod(at.toLocalTime())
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
            val slices = journalTimeSlices(bucket.first, bucket.second, zone)
            fun weatherSparkline(value: (WeatherSample) -> Double?): List<JournalSparklinePoint?> = slices.map { (start, end) ->
                summarizeJournalMeasurements(
                    samples.filter { it.timeMillis >= start.toEpochMilli() && it.timeMillis < end.toEpochMilli() }.mapNotNull(value),
                )?.let { JournalSparklinePoint(it.minimum, it.average, it.maximum) }
            }.trendOrEmpty()
            temperatures.takeIf { it.isNotEmpty() }?.let {
                add(bucket.first, bucket.second, JournalLine(
                    "Temperature: ${"%.1f".format(it.average())} °C avg",
                    HealthCategory.Weather,
                    "Current conditions",
                    weatherSparkline { it.temperatureC },
                ))
            }
            pressures.mapNotNull { it.pressureHpa }.takeIf { it.isNotEmpty() }?.let {
                add(bucket.first, bucket.second, JournalLine(
                    "Pressure: ${"%.1f".format(it.average())} hPa avg ($pressureSource)",
                    HealthCategory.Weather,
                    "Current conditions",
                    weatherSparkline { it.pressureHpa },
                ))
            }
            latest.weatherCode?.let {
                add(bucket.first, bucket.second, JournalLine("Weather: ${WeatherContextStore.weatherDescription(it)}", HealthCategory.Weather, "Current conditions"))
            }
        }
    medications.forEach { entry ->
        (dates + dates.last().plusDays(1)).forEach { date ->
            journalMedicationOccurrences(entry, date).forEach { time ->
                val at = date.atTime(java.time.LocalTime.parse(time)).atZone(zone)
                add(journalBucketDate(date, at.toLocalTime()), journalPeriod(at.toLocalTime()), JournalLine("${entry.name} · scheduled ${time}"))
            }
        }
    }
    return dates.map { date ->
        JournalDay(date, JournalPeriod.entries.mapNotNull { period ->
            content.getValue(date).getValue(period).takeIf { it.isNotEmpty() }?.let { JournalChunk(period, it) }
        })
    }
}
