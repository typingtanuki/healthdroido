package com.github.typingtanuki.healthdroido

import java.time.LocalDate
import java.time.LocalTime

fun isOvernightSleepStart(time: LocalTime): Boolean = time < LocalTime.of(6, 0) || time >= LocalTime.of(18, 0)

private const val MIN_PAIRED_SLEEP_NIGHTS = 14
private const val MIN_SLEEP_GROUP_NIGHTS = 5

data class SleepVitalObservation(
    val date: LocalDate,
    val sleepMinutes: Long,
    val vitalValue: Double,
    val source: String?,
)

data class SleepVitalGroup(
    val nights: Int,
    val meanSleepHours: Double,
    val meanVitalValue: Double,
    val sources: String?,
)

data class SleepVitalComparison(
    val pairedNights: Int,
    val recordedSleepNights: Int,
    val shorterSleep: SleepVitalGroup,
    val longerSleep: SleepVitalGroup,
)

fun compareSleepAndMorningVital(
    observations: List<SleepVitalObservation>,
    recordedSleepNights: Int,
): SleepVitalComparison? {
    val valid = observations.filter { it.sleepMinutes > 0 && it.vitalValue.isFinite() && it.vitalValue > 0 }
    if (valid.size != observations.size || valid.map { it.date }.distinct().size != valid.size) return null
    if (recordedSleepNights < valid.size ||
        valid.size < MIN_PAIRED_SLEEP_NIGHTS ||
        valid.size * 2 < recordedSleepNights
    ) {
        return null
    }

    val sortedSleep = valid.map { it.sleepMinutes }.sorted()
    val middle = sortedSleep.size / 2
    val median =
        if (sortedSleep.size % 2 == 0) {
            sortedSleep[middle - 1] / 2.0 + sortedSleep[middle] / 2.0
        } else {
            sortedSleep[middle].toDouble()
        }
    val shorter = valid.filter { it.sleepMinutes < median }
    val longer = valid.filter { it.sleepMinutes >= median }
    if (shorter.size < MIN_SLEEP_GROUP_NIGHTS || longer.size < MIN_SLEEP_GROUP_NIGHTS) return null

    fun group(nights: List<SleepVitalObservation>) =
        SleepVitalGroup(
            nights.size,
            nights.map { it.sleepMinutes / 60.0 }.average(),
            nights.map { it.vitalValue }.average(),
            summarizeHistorySources(nights.map { it.source }),
        )
    return SleepVitalComparison(valid.size, recordedSleepNights, group(shorter), group(longer))
}
