package com.github.typingtanuki.healthdroido

import java.time.Duration
import java.time.Instant

const val MIN_HEART_RATE_WARNING_THRESHOLD_BPM = 40
const val MAX_HEART_RATE_WARNING_THRESHOLD_BPM = 250
private val heartRateWarningMaxAge: Duration = Duration.ofMinutes(15)

data class HeartRateReading(
    val beatsPerMinute: Long,
    val measuredAt: Instant,
)

fun isCurrentHeartRateAboveThreshold(
    reading: HeartRateReading?,
    thresholdBpm: Int?,
    now: Instant,
): Boolean {
    val threshold = thresholdBpm ?: return false
    if (reading == null ||
        threshold !in MIN_HEART_RATE_WARNING_THRESHOLD_BPM..MAX_HEART_RATE_WARNING_THRESHOLD_BPM
    ) {
        return false
    }
    if (reading.beatsPerMinute <= threshold) return false
    if (reading.measuredAt > now) return false
    return Duration.between(reading.measuredAt, now) <= heartRateWarningMaxAge
}
