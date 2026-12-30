package com.frostcapsule.ui

import com.frostcapsule.data.model.ListeningSessionEntity
import com.frostcapsule.data.model.SourceType
import com.frostcapsule.data.model.SyncState
import com.frostcapsule.ui.screens.capsule.CalendarHeatmapBuilder
import com.frostcapsule.ui.screens.capsule.SongArtistStatsAggregator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.YearMonth

class CalendarHeatmapTest {

    private fun session(
        id: String,
        title: String,
        artist: String,
        dayKey: String,
        hour: Int,
        ms: Long,
        counted: Boolean,
        source: SourceType
    ) = ListeningSessionEntity(
        clientSessionUuid = id,
        trackTitle = title,
        normalizedTitle = title.lowercase(),
        artistName = artist,
        normalizedArtist = artist.lowercase(),
        albumName = "Album",
        packageName = if (source == SourceType.KDE_CONNECT) "org.kde.kdeconnect_tp" else "com.spotify.music",
        sourceType = source,
        startedAtEpochMs = 1_000L,
        endedAtEpochMs = 1_000L + ms,
        listenedMs = ms,
        trackDurationMs = 180_000L,
        countedAsPlay = counted,
        dayKey = dayKey,
        hourOfDay = hour,
        syncState = SyncState.LOCAL_ONLY
    )

    @Test
    fun buildMonthGrid_aggregatesDaysAndComputesLongestStreak() {
        val sessions = listOf(
            session("1", "A", "X", "2026-12-01", 10, 120_000L, true, SourceType.PHONE),
            session("2", "B", "X", "2026-12-02", 11, 180_000L, true, SourceType.KDE_CONNECT),
            session("3", "C", "Y", "2026-12-03", 22, 60_000L, true, SourceType.PHONE),
            session("4", "D", "Z", "2026-12-10", 14, 240_000L, true, SourceType.PHONE)
        )
        val grid = CalendarHeatmapBuilder.buildMonthGrid(YearMonth.of(2026, 12), sessions)
        assertEquals(31, grid.days.size)
        assertEquals(3, grid.longestStreakAllTime)
        val dec2 = grid.days.first { it.date.dayOfMonth == 2 }
        assertEquals(3L, dec2.totalMinutes)
        assertEquals(1, dec2.playCount)
    }

    @Test
    fun songAndArtistAggregators_computeExactDeviceSplitAndCounts() {
        val sessions = listOf(
            session("1", "Nightcall", "Kavinsky", "2026-12-30", 21, 180_000L, true, SourceType.KDE_CONNECT),
            session("2", "Nightcall", "Kavinsky", "2026-12-30", 22, 120_000L, true, SourceType.PHONE),
            session("3", "Nightcall", "Kavinsky", "2026-12-30", 22, 10_000L, false, SourceType.PHONE),
            session("4", "Pacific Coast", "Kavinsky", "2026-12-30", 22, 120_000L, true, SourceType.PHONE)
        )
        val song = SongArtistStatsAggregator.buildSongDetail("nightcall", "kavinsky", sessions)
        assertEquals(2, song.playCount)
        assertEquals(1, song.skipCount)
        assertEquals(310_000L, song.totalListenedMs)
        assertEquals(180_000L, song.kdeMs)
        assertEquals(130_000L, song.phoneMs)

        val artist = SongArtistStatsAggregator.buildArtistDetail("kavinsky", sessions)
        assertEquals(3, artist.playCount)
        assertEquals(2, artist.rankedSongs.size)
        assertTrue(artist.shareOfTotalPercent > 99f)
    }
}
