package com.frostcapsule.data

import com.frostcapsule.data.local.GamificationEngine
import com.frostcapsule.data.model.ListeningSessionEntity
import com.frostcapsule.data.model.SourceType
import com.frostcapsule.data.model.SyncState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class GamificationEngineTest {

    private fun makeSession(
        uuid: String,
        title: String,
        artist: String,
        source: SourceType = SourceType.PHONE,
        dayKey: String = "2026-12-30",
        hour: Int = 14,
        listenedMs: Long = 180_000L,
        counted: Boolean = true
    ) = ListeningSessionEntity(
        clientSessionUuid = uuid,
        trackTitle = title,
        normalizedTitle = title.lowercase(),
        artistName = artist,
        normalizedArtist = artist.lowercase(),
        albumName = "",
        packageName = if (source == SourceType.KDE_CONNECT) "org.kde.kdeconnect_tp" else "com.spotify.music",
        sourceType = source,
        startedAtEpochMs = 1_000L,
        endedAtEpochMs = 1_000L + listenedMs,
        listenedMs = listenedMs,
        trackDurationMs = 200_000L,
        countedAsPlay = counted,
        dayKey = dayKey,
        hourOfDay = hour,
        syncState = SyncState.LOCAL_ONLY
    )

    @Test
    fun emptySessions_producesZeroXpLevelOneAndZeroBadges() {
        val state = GamificationEngine.evaluate(
            sessions = emptyList(),
            existingUnlockedTimestamps = emptyMap(),
            today = LocalDate.of(2026, 12, 30),
            nowEpochMs = 99_999L
        )
        assertEquals(0, state.totalXp)
        assertEquals(0, state.todayXp)
        assertEquals(1, state.level)
        assertTrue(state.badges.none { it.isUnlocked })
        assertTrue(state.newlyUnlockedTimestamps.isEmpty())
    }

    @Test
    fun dailyXpCap_enforces300MaxAndIgnoresDuplicateTrackFarming() {
        // 30 distinct tracks on same day would exceed 300 XP without cap
        val manyDistinct = (1..30).map { i ->
            makeSession("d-$i", "Track $i", "Artist $i", source = SourceType.KDE_CONNECT)
        }
        val capped = GamificationEngine.evaluate(
            sessions = manyDistinct,
            existingUnlockedTimestamps = emptyMap(),
            today = LocalDate.of(2026, 12, 30),
            nowEpochMs = 50_000L
        )
        assertEquals(300, capped.todayXp)
        assertEquals(300, capped.totalXp)

        // Repeating the exact same song 20 times on one day earns XP once for that track, not 20x
        val repeatedSame = (1..20).map { i ->
            makeSession("r-$i", "Loop Song", "Same Artist")
        }
        val singleTrack = GamificationEngine.evaluate(
            sessions = repeatedSame,
            existingUnlockedTimestamps = emptyMap(),
            today = LocalDate.of(2026, 12, 30),
            nowEpochMs = 50_000L
        )
        assertTrue("Repeated loop must not award duplicate XP per replay", singleTrack.todayXp < 100)
        assertEquals(singleTrack.todayXp, singleTrack.totalXp)
    }

    @Test
    fun badges_preserveExistingUnlockTimestampsAndEvaluateChallengesHonestly() {
        val sessions = listOf(
            makeSession("1", "Song 1", "Artist 1", source = SourceType.KDE_CONNECT, hour = 23),
            makeSession("2", "Song 2", "Artist 2", source = SourceType.PHONE, hour = 23),
            makeSession("3", "Song 3", "Artist 2", source = SourceType.PHONE, hour = 23)
        )
        val prior = mapOf("first_spin" to 12_345L)
        val state = GamificationEngine.evaluate(
            sessions = sessions,
            existingUnlockedTimestamps = prior,
            today = LocalDate.of(2026, 12, 30),
            nowEpochMs = 88_888L
        )
        val firstSpin = state.badges.first { it.id == "first_spin" }
        assertTrue(firstSpin.isUnlocked)
        assertEquals(12_345L, firstSpin.unlockedAtEpochMs)

        val kdeBadge = state.badges.first { it.id == "cross_device" }
        assertTrue(kdeBadge.isUnlocked)
        assertEquals(88_888L, kdeBadge.unlockedAtEpochMs)
        assertEquals(88_888L, state.newlyUnlockedTimestamps["cross_device"])

        val discovery = state.challenges.first { it.id == "daily_discovery" }
        assertTrue(discovery.isCompleted)
        val streak7 = state.badges.first { it.id == "streak_7" }
        assertFalse(streak7.isUnlocked)
    }
}
