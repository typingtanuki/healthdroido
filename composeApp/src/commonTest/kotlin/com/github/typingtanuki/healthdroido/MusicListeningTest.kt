package com.github.typingtanuki.healthdroido

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class MusicListeningTest {
    @Test
    fun accumulatesOnlyCompletedPlaybackAndSplitsOnMetadataChanges() {
        val accumulator = MusicPlaybackAccumulator()
        val artist = MusicCreator("player:artist-1", "Artist One")
        val podcast = MusicCreator("player:show-1", "Show One")

        assertNull(accumulator.update(true, artist, epochMillis = 1_000, elapsedMillis = 100))
        assertNull(accumulator.update(true, artist, epochMillis = 9_000, elapsedMillis = 2_100))
        assertEquals(
            MusicListeningSlice(1_000, 6_100, artist),
            accumulator.update(true, podcast, epochMillis = 6_000, elapsedMillis = 5_200),
        )
        assertEquals(
            MusicListeningSlice(6_000, 9_000, podcast),
            accumulator.update(false, null, epochMillis = 9_000, elapsedMillis = 8_200),
        )
    }

    @Test
    fun splitsListeningDurationAtLocalMidnight() {
        val creator = MusicCreator("artist", "Artist")
        val slice =
            MusicListeningSlice(
                Instant.parse("2026-01-01T23:59:58Z").toEpochMilli(),
                Instant.parse("2026-01-02T00:00:03Z").toEpochMilli(),
                creator,
            )

        assertEquals(
            listOf(
                DailyMusicListeningSlice(LocalDate.parse("2026-01-01"), 2_000, creator),
                DailyMusicListeningSlice(LocalDate.parse("2026-01-02"), 3_000, creator),
            ),
            splitMusicListeningSlice(slice, ZoneOffset.UTC),
        )
        assertEquals(
            emptyList(),
            splitMusicListeningSlice(slice.copy(endEpochMillis = slice.startEpochMillis), ZoneOffset.UTC),
        )
    }

    @Test
    fun recordsUnknownCreatorsWithoutAttributingThemAndIgnoresNegativeElapsedTime() {
        val accumulator = MusicPlaybackAccumulator()
        assertNull(accumulator.update(true, null, epochMillis = 1_000, elapsedMillis = 100))
        assertEquals(
            MusicListeningSlice(1_000, 3_000, null),
            accumulator.update(false, null, epochMillis = 3_000, elapsedMillis = 2_100),
        )
        assertNull(accumulator.update(false, null, epochMillis = 3_100, elapsedMillis = 2_200))
    }
}
