package com.github.typingtanuki.healthdroido

import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.ExerciseSessionRecord
import androidx.health.connect.client.records.FloorsClimbedRecord
import androidx.health.connect.client.records.HeartRateRecord
import androidx.health.connect.client.records.OxygenSaturationRecord
import androidx.health.connect.client.records.RespiratoryRateRecord
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.AggregateRequest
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
    reader: JournalRecordReader,
): List<JournalDay> {
    val dates = journalWeekDates(weekStart)
    val content = dates.associateWith { date -> JournalPeriod.entries.associateWith { mutableListOf<JournalLine>() }.toMutableMap() }.toMutableMap()
    val vitalSamples = mutableMapOf<Triple<LocalDate, JournalPeriod, String>, MutableList<Double>>()
    fun add(date: LocalDate, period: JournalPeriod, line: JournalLine) { content[date]?.get(period)?.add(line) }
    fun addVital(instant: java.time.Instant, name: String, value: Double) {
        val local = instant.atZone(zone)
        vitalSamples.getOrPut(Triple(local.toLocalDate(), journalPeriod(local.toLocalTime()), name)) { mutableListOf() }.add(value)
    }
    val rangeStart = weekStart.atStartOfDay(zone).toInstant()
    val rangeEnd = weekStart.plusDays(7).atStartOfDay(zone).toInstant()
    val range = TimeRangeFilter.between(rangeStart, rangeEnd)

    localActivities.filter { it.startMillis >= rangeStart.toEpochMilli() && it.startMillis < rangeEnd.toEpochMilli() }
        .forEach { activity ->
            val start = java.time.Instant.ofEpochMilli(activity.startMillis).atZone(zone)
            val duration = (activity.endMillis - activity.startMillis) / 60_000
            add(start.toLocalDate(), journalPeriod(start.toLocalTime()), JournalLine("${activity.type} · ${duration} min · ${"%.1f".format(activity.distanceMeters / 1000)} km · ${if (activity.isManual) "manual" else "detected"}"))
        }
    if (client != null) {
        val sessionPermission = HealthPermission.getReadPermission(ExerciseSessionRecord::class)
        if (sessionPermission in granted) journalReadOrNull {
            reader.read(ExerciseSessionRecord::class, range).forEach { session ->
                val start = session.startTime.atZone(zone)
                add(start.toLocalDate(), journalPeriod(start.toLocalTime()), JournalLine("Workout · ${java.time.Duration.between(session.startTime, session.endTime).toMinutes()} min · Health Connect"))
            }
        }
        val metrics = buildSet {
            if (HealthPermission.getReadPermission(StepsRecord::class) in granted) add(StepsRecord.COUNT_TOTAL)
            if (HealthPermission.getReadPermission(FloorsClimbedRecord::class) in granted) add(FloorsClimbedRecord.FLOORS_CLIMBED_TOTAL)
        }
        // shortcut: up to 35 bounded aggregate reads per week; batch only if measured latency warrants it.
        if (metrics.isNotEmpty()) dates.forEach { date ->
            JournalPeriod.entries.forEach { period ->
                val totals = mutableMapOf<JournalPeriod, MutableMap<String, Double>>()
                for ((start, end) in journalPeriodIntervals(date, period, zone)) {
                    val values = journalReadOrNull { client.aggregate(AggregateRequest(metrics, TimeRangeFilter.between(start, end))) } ?: continue
                    val byMetric = totals.getOrPut(period) { mutableMapOf() }
                    values[StepsRecord.COUNT_TOTAL]?.let { byMetric.merge("steps", it.toDouble(), Double::plus) }
                    values[FloorsClimbedRecord.FLOORS_CLIMBED_TOTAL]?.let { byMetric.merge("floors", it, Double::plus) }
                }
                totals[period]?.let { values ->
                    values["steps"]?.let { add(date, period, JournalLine("Steps · ${it.toLong()}", HealthCategory.Activity, "Steps today")) }
                    values["floors"]?.let { add(date, period, JournalLine("Floors climbed · ${"%.1f".format(it)}", HealthCategory.Activity, "Floors climbed")) }
                }
            }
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
    }
    vitalSamples.forEach { (key, values) ->
        val (date, period, name) = key
        val summary = summarizeJournalMeasurements(values) ?: return@forEach
        val unit = when (name) { "Heart rate" -> "bpm"; "Respiratory rate" -> "breaths/min"; else -> "%" }
        val precision = if (name == "Respiratory rate") 1 else 0
        val stats = listOf(summary.minimum, summary.average, summary.maximum).joinToString(" / ") { "${"%.${precision}f".format(it)} $unit" }
        add(date, period, JournalLine("$name · min / avg / max: $stats", HealthCategory.Vitals, name))
    }
    weatherSamples.filter { it.timeMillis >= rangeStart.toEpochMilli() && it.timeMillis < rangeEnd.toEpochMilli() }
        .filter { it.temperatureC != null || it.pressureHpa != null || it.weatherCode != null }
        .groupBy { sample ->
            val at = java.time.Instant.ofEpochMilli(sample.timeMillis).atZone(zone)
            at.toLocalDate() to journalPeriod(at.toLocalTime())
        }.forEach { (bucket, samples) ->
            val sample = samples.maxBy { it.timeMillis }
            val detail = listOfNotNull(
                sample.weatherCode?.let(WeatherContextStore::weatherDescription),
                sample.temperatureC?.let { "${"%.1f".format(it)} °C" },
                sample.pressureHpa?.let { "${"%.1f".format(it)} hPa${if (sample.pressureIsDeviceMeasured) " · device" else " · modeled"}" },
            ).joinToString(" · ")
            add(bucket.first, bucket.second, JournalLine("Weather · $detail", HealthCategory.Weather, "Current conditions"))
        }
    medications.forEach { entry ->
        dates.forEach { date ->
            journalMedicationOccurrences(entry, date).forEach { time ->
                val at = date.atTime(java.time.LocalTime.parse(time)).atZone(zone)
                add(date, journalPeriod(at.toLocalTime()), JournalLine("${entry.name} · scheduled ${time}"))
            }
        }
    }
    return dates.map { date ->
        JournalDay(date, JournalPeriod.entries.mapNotNull { period ->
            content.getValue(date).getValue(period).takeIf { it.isNotEmpty() }?.let { JournalChunk(period, it) }
        })
    }
}
