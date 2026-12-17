package com.github.typingtanuki.healthdroido

internal data class WheelchairPushReading(
    val localDate: String,
    val count: Long,
    val sourceId: String,
)

internal data class WheelchairPushDay(
    val localDate: String,
    val count: Long?,
)

internal data class WheelchairPushSourceTrend(
    val sourceId: String,
    val days: List<WheelchairPushDay>,
) {
    val recordedDays: Int get() = days.count { it.count != null }
    val recordedPushes: Long get() = days.sumOf { it.count ?: 0L }
}

internal fun wheelchairPushSourceTrends(
    localDates: List<String>,
    readings: List<WheelchairPushReading>,
): List<WheelchairPushSourceTrend> {
    if (localDates.isEmpty() || readings.isEmpty()) return emptyList()
    val includedDates = localDates.toSet()
    val countsBySourceAndDate =
        readings
            .asSequence()
            .filter { it.localDate in includedDates }
            .groupBy { it.sourceId }
            .mapValues { (_, sourceReadings) ->
                sourceReadings.groupBy { it.localDate }.mapValues { (_, dayReadings) ->
                    dayReadings.sumOf { it.count }
                }
            }
    return countsBySourceAndDate.keys.sorted().map { sourceId ->
        val countsByDate = countsBySourceAndDate.getValue(sourceId)
        WheelchairPushSourceTrend(
            sourceId = sourceId,
            days = localDates.map { date -> WheelchairPushDay(date, countsByDate[date]) },
        )
    }
}
