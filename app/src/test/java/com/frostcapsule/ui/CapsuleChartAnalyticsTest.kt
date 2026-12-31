package com.frostcapsule.ui

import com.frostcapsule.data.model.ListeningSessionEntity
import com.frostcapsule.data.model.SourceType
import com.frostcapsule.data.model.SyncState
import com.frostcapsule.ui.components.CapsuleChartAnalytics
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class CapsuleChartAnalyticsTest {

    private fun session(
        id: String,
        dayKey: String,
        hour: Int,
        ms: Long,
        counted: Boolean,
        source: SourceType = SourceType.PHONE
    ) = ListeningSessionEntity(
        clientSessionUuid = id,
        trackTitle = "Track $id",
        normalizedTitle = "track $id",
        artistName = "Artist $id",
        normalizedArtist = "artist $id",
        albumName = "",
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
    fun buildDailyTrend_padsMissingDaysWithZeroAndSplitsSources() {
        val today = LocalDate.of(2026, 12, 30)
        val sessions = listOf(
            session("1", "2026-12-28", 10, 120_000L, true, SourceType.PHONE),
            session("2", "2026-12-30", 22, 180_000L, true, SourceType.KDE_CONNECT),
            session("3", "2026-12-30", 23, 60_000L, false, SourceType.PHONE)
        )

        val trend = CapsuleChartAnalytics.buildDailyTrend(sessions, days = 7, today = today)
        assertEquals(7, trend.size)
        assertEquals("2026-12-24", trend.first().dayKey)
        assertEquals("2026-12-30", trend.last().dayKey)

        val dec28 = trend.first { it.dayKey == "2026-12-28" }
        assertEquals(2L, dec28.totalMinutes)
        assertEquals(1, dec28.plays)

        val dec29 = trend.first { it.dayKey == "2026-12-29" }
        assertEquals(0L, dec29.totalMinutes)
        assertEquals(0, dec29.plays)

        val dec30 = trend.last()
        assertEquals(4L, dec30.totalMinutes)
        assertEquals(1, dec30.plays)
        assertEquals(3L, dec30.kdeMinutes)
        assertEquals(1L, dec30.phoneMinutes)
    }

    @Test
    fun buildWeekdayMomentumAndMood_computes7BucketsAndHonestEmptyMood() {
        val emptyMood = CapsuleChartAnalytics.classifyMood(emptyList())
        assertEquals("Awaiting First Play", emptyMood.label)

        val sessions = listOf(
            // 2026-12-30 is Wednesday
            session("1", "2026-12-30", 23, 300_000L, true),
            session("2", "2026-12-30", 23, 180_000L, true)
        )
        val weekdays = CapsuleChartAnalytics.buildWeekdayMomentum(sessions)
        assertEquals(7, weekdays.size)
        val wed = weekdays.first { it.shortLabel == "Wed" }
        assertEquals(8L, wed.totalMinutes)
        assertEquals(2, wed.plays)

        val mood = CapsuleChartAnalytics.classifyMood(sessions)
        assertTrue(mood.label.contains("Night"))
    }
}
