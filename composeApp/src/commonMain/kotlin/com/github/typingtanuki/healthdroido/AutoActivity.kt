package com.github.typingtanuki.healthdroido

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class TrackPoint(
    val latitude: Double,
    val longitude: Double,
    val timeMillis: Long,
    val altitudeMeters: Double? = null,
    val handled: Boolean = false,
    val accuracyMeters: Float? = null,
)

enum class AutoActivityStatus { Pending, Confirmed, Dismissed }

data class AutoActivityGraphSample(
    val timeMillis: Long,
    val speedMetersPerSecond: Double?,
    val altitudeMeters: Double?,
)

data class AutoActivityDraft(
    val id: String?,
    val type: String,
    val startLocalTime: String,
    val endLocalTime: String,
    val distanceKm: String,
    val contextNote: String,
)

data class AutoActivity(
    val id: String,
    val type: String,
    val startMillis: Long,
    val endMillis: Long,
    val distanceMeters: Double,
    val elevationGainMeters: Double? = null,
    val startLabel: String = "",
    val endLabel: String = "",
    val startEditText: String = "",
    val endEditText: String = "",
    val status: AutoActivityStatus = AutoActivityStatus.Pending,
    val isManual: Boolean = false,
    val contextNote: String = "",
    val graphSamples: List<AutoActivityGraphSample> = emptyList(),
)

const val PASSIVE_LOCATION_INTERVAL_MILLIS = 5 * 60_000L
const val WORKOUT_LOCATION_INTERVAL_MILLIS = 30_000L
const val MAX_TRACKING_LOCATION_ACCURACY_METERS = 150f
const val MAX_WEATHER_LOCATION_ACCURACY_METERS = 5_000f
const val MAX_ACTIVITY_CONTEXT_NOTE_LENGTH = 500

fun limitActivityContextNote(note: String) = note.take(MAX_ACTIVITY_CONTEXT_NOTE_LENGTH)

fun locationIntervalMillis(workoutActive: Boolean) =
    if (workoutActive) WORKOUT_LOCATION_INTERVAL_MILLIS else PASSIVE_LOCATION_INTERVAL_MILLIS

fun locationTrackingServiceRequired(
    activityTrackingEnabled: Boolean,
    weatherTrackingEnabled: Boolean,
) = activityTrackingEnabled || weatherTrackingEnabled

fun activityLocationUpdatesRequired(
    activityTrackingEnabled: Boolean,
    workoutActive: Boolean,
    motionActive: Boolean,
    motionRecognitionReady: Boolean,
) = activityTrackingEnabled && (workoutActive || motionActive || !motionRecognitionReady)

data class LocationTrackingState(
    val enabled: Boolean,
    val running: Boolean,
    val workoutActive: Boolean,
)

fun locationTrackingStateAfterStartupFailure() =
    LocationTrackingState(enabled = false, running = false, workoutActive = false)

fun isTrackingLocationAccuracyAcceptable(accuracyMeters: Float): Boolean =
    accuracyMeters.isFinite() && accuracyMeters in 0f..MAX_TRACKING_LOCATION_ACCURACY_METERS

fun isWeatherLocationAccuracyAcceptable(accuracyMeters: Float): Boolean =
    accuracyMeters.isFinite() && accuracyMeters in 0f..MAX_WEATHER_LOCATION_ACCURACY_METERS

fun validateStepTarget(target: Long): String? =
    if (target in 1..100_000) null else "Choose a daily target from 1 to 100,000 steps."

fun validateAutoActivity(
    startMillis: Long?,
    endMillis: Long?,
    distanceMeters: Double?,
): String? =
    when {
        startMillis == null || endMillis == null -> "Enter both start and end times."
        endMillis <= startMillis -> "End time must be after start time."
        distanceMeters == null || !distanceMeters.isFinite() || distanceMeters <= 0.0 || distanceMeters > 1_000_000.0 ->
            "Distance must be greater than 0 and no more than 1,000 km."
        else -> null
    }

fun markTrackPointsHandled(
    points: List<TrackPoint>,
    activities: List<AutoActivity>,
): List<TrackPoint> {
    val intervals =
        activities
            .map { it.startMillis..it.endMillis }
            .sortedBy { it.first }
            .fold(mutableListOf<LongRange>()) { merged, range ->
                val previous = merged.lastOrNull()
                if (previous != null && range.first <= previous.last) {
                    merged[merged.lastIndex] = previous.first..maxOf(previous.last, range.last)
                } else {
                    merged += range
                }
                merged
            }
    return points.map { point ->
        var low = 0
        var high = intervals.lastIndex
        var covered = false
        while (low <= high) {
            val mid = (low + high) ushr 1
            val interval = intervals[mid]
            when {
                point.timeMillis < interval.first -> high = mid - 1
                point.timeMillis > interval.last -> low = mid + 1
                else -> {
                    covered = true
                    break
                }
            }
        }
        if (!point.handled && covered) point.copy(handled = true) else point
    }
}

fun detectFinishedActivities(
    points: List<TrackPoint>,
    nowMillis: Long,
): List<AutoActivity> {
    val recent = points.filter { nowMillis - it.timeMillis in 0..86_400_000 }
    val movingPairs =
        recent.indices.drop(1).filter { index ->
            val previous = recent[index - 1]
            val current = recent[index]
            !previous.handled &&
                !current.handled &&
                current.timeMillis - previous.timeMillis <= 15 * 60_000L &&
                distanceMeters(previous, current) >=
                maxOf(
                    25.0,
                    (previous.accuracyMeters.orZero() + current.accuracyMeters.orZero()).toDouble(),
                )
        }
    val groups = mutableListOf<MutableList<Int>>()
    val handledPrefix = IntArray(recent.size + 1)
    recent.indices.forEach { index ->
        handledPrefix[index + 1] = handledPrefix[index] + if (recent[index].handled) 1 else 0
    }
    movingPairs.forEach { index ->
        val group = groups.lastOrNull()
        val previousIndex = group?.last() ?: index
        val crossesHandledPoint =
            group != null &&
                handledPrefix[index] - handledPrefix[previousIndex + 1] > 0
        if (group == null ||
            crossesHandledPoint ||
            recent[index].timeMillis - recent[group.last()].timeMillis > 15 * 60_000
        ) {
            groups += mutableListOf(index - 1, index)
        } else if (group.last() != index) {
            group += index
        }
    }

    return groups.mapNotNull { indices ->
        val start = recent[indices.first()]
        val end = recent[indices.last()]
        val duration = end.timeMillis - start.timeMillis
        if (indices.size < 3 ||
            duration < 10 * 60_000 ||
            nowMillis - end.timeMillis < 30 * 60_000
        ) {
            return@mapNotNull null
        }
        val segments =
            indices.zipWithNext().map { (a, b) ->
                val previous = recent[a]
                val current = recent[b]
                val elapsedSeconds = (current.timeMillis - previous.timeMillis) / 1_000.0
                val distance = distanceMeters(previous, current)
                distance to if (elapsedSeconds > 0.0) distance / elapsedSeconds else null
            }
        val distance = segments.sumOf { it.first }
        if (distance < 300.0) return@mapNotNull null
        val speeds = segments.mapNotNull { it.second }.sorted()
        if (speeds.isEmpty()) return@mapNotNull null
        val typicalSpeedKmh = speeds[(speeds.size - 1) / 2] * 3.6
        val type =
            when {
                typicalSpeedKmh < 8.5 -> "Walk"
                typicalSpeedKmh < 15.0 -> "Run"
                else -> "Cycle"
            }
        val altitudes = indices.map { recent[it].altitudeMeters }
        val elevationGain =
            if (altitudes.all { it != null }) {
                altitudes.filterNotNull().zipWithNext().sumOf { (a, b) -> (b - a - 3.0).coerceAtLeast(0.0) }
            } else {
                null
            }
        val graphSamples =
            indices.mapIndexed { index, pointIndex ->
                val point = recent[pointIndex]
                val speed = if (index == 0) null else segments.getOrNull(index - 1)?.second
                AutoActivityGraphSample(point.timeMillis, speed, point.altitudeMeters)
            }
        AutoActivity(
            "${start.timeMillis}-${end.timeMillis}",
            type,
            start.timeMillis,
            end.timeMillis,
            distance,
            elevationGainMeters = elevationGain,
            graphSamples = graphSamples,
        )
    }
}

private fun Float?.orZero(): Float = this ?: 0f

private fun distanceMeters(
    a: TrackPoint,
    b: TrackPoint,
): Double {
    val earthRadius = 6_371_000.0

    fun radians(degrees: Double) = degrees * PI / 180.0
    val lat1 = radians(a.latitude)
    val lat2 = radians(b.latitude)
    val deltaLat = radians(b.latitude - a.latitude)
    val deltaLon = radians(b.longitude - a.longitude)
    val h = sin(deltaLat / 2) * sin(deltaLat / 2) + cos(lat1) * cos(lat2) * sin(deltaLon / 2) * sin(deltaLon / 2)
    return 2 * earthRadius * atan2(sqrt(h), sqrt(1 - h))
}
