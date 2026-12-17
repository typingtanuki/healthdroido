package com.github.typingtanuki.healthdroido

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class MusicCreator(
    val id: String,
    val name: String,
)

data class MusicListeningSlice(
    val startEpochMillis: Long,
    val endEpochMillis: Long,
    val creator: MusicCreator?,
)

data class DailyMusicListeningSlice(
    val date: LocalDate,
    val durationMillis: Long,
    val creator: MusicCreator?,
)

fun splitMusicListeningSlice(
    slice: MusicListeningSlice,
    zone: ZoneId,
): List<DailyMusicListeningSlice> {
    if (slice.endEpochMillis <= slice.startEpochMillis) return emptyList()
    val dailySlices = mutableListOf<DailyMusicListeningSlice>()
    var cursor = slice.startEpochMillis
    while (cursor < slice.endEpochMillis) {
        val date = Instant.ofEpochMilli(cursor).atZone(zone).toLocalDate()
        val nextDay =
            date
                .plusDays(1)
                .atStartOfDay(zone)
                .toInstant()
                .toEpochMilli()
        val duration = minOf(slice.endEpochMillis, nextDay) - cursor
        if (duration <= 0L) break
        dailySlices += DailyMusicListeningSlice(date, duration, slice.creator)
        cursor += duration
    }
    return dailySlices
}

class MusicPlaybackAccumulator {
    private data class ActivePlayback(
        val startEpochMillis: Long,
        val startElapsedMillis: Long,
        val creator: MusicCreator?,
    )

    private var active: ActivePlayback? = null

    @Synchronized
    fun snapshot(elapsedMillis: Long): MusicListeningSlice? =
        active?.let { playback ->
            val duration = (elapsedMillis - playback.startElapsedMillis).coerceAtLeast(0)
            MusicListeningSlice(playback.startEpochMillis, playback.startEpochMillis + duration, playback.creator)
                .takeIf { it.endEpochMillis > it.startEpochMillis }
        }

    @Synchronized
    fun update(
        playing: Boolean,
        creator: MusicCreator?,
        epochMillis: Long,
        elapsedMillis: Long,
    ): MusicListeningSlice? {
        val previous = active
        val changed = previous != null && (!playing || previous.creator != creator)
        val slice =
            if (changed) {
                val duration = (elapsedMillis - previous.startElapsedMillis).coerceAtLeast(0)
                MusicListeningSlice(previous.startEpochMillis, previous.startEpochMillis + duration, previous.creator)
                    .takeIf { it.endEpochMillis > it.startEpochMillis }
            } else {
                null
            }
        active =
            when {
                !playing -> null
                previous == null || previous.creator != creator -> ActivePlayback(epochMillis, elapsedMillis, creator)
                else -> previous
            }
        return slice
    }
}
