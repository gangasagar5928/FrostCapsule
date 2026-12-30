package com.frostcapsule.tracking

import com.frostcapsule.data.model.ListeningSessionEntity
import com.frostcapsule.data.model.SourceType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.ZoneOffset

class SessionTrackerEngineTest {

    private val emitted = mutableListOf<ListeningSessionEntity>()
    private val engine = SessionTrackerEngine(
        onSessionFinalized = { emitted += it },
        zoneIdProvider = { ZoneOffset.UTC }
    ).apply {
        updateAllowedPackages(setOf("com.spotify.music", "org.kde.kdeconnect_tp"))
    }

    @Test
    fun nonAllowlistedPackage_isIgnoredWithoutInterruptingActivePlayback() {
        engine.onPlaybackSignal(
            PlaybackSignal(
                packageName = "com.spotify.music",
                rawTitle = "Nightcall",
                rawArtist = "Kavinsky",
                albumName = "OutRun",
                isPlaying = true,
                durationMs = 240_000L,
                positionMs = 0L,
                isFromMediaSession = true,
                eventElapsedMs = 1_000L,
                eventEpochMs = 1_000_000L
            )
        )
        engine.onPlaybackSignal(
            PlaybackSignal(
                packageName = "com.whatsapp",
                rawTitle = "Mom",
                rawArtist = "OTP 9921",
                albumName = "",
                isPlaying = true,
                durationMs = 0L,
                positionMs = null,
                isFromMediaSession = false,
                eventElapsedMs = 15_000L,
                eventEpochMs = 1_014_000L
            )
        )
        engine.onSourceRemoved("com.whatsapp", eventElapsedMs = 20_000L, eventEpochMs = 1_019_000L)
        engine.onShutdownFlush(eventElapsedMs = 46_000L, eventEpochMs = 1_045_000L)

        assertEquals(1, emitted.size)
        assertEquals("Nightcall", emitted[0].trackTitle)
        assertEquals(45_000L, emitted[0].listenedMs)
        assertTrue(emitted[0].countedAsPlay)
    }

    @Test
    fun playCountThreshold_respects30SecondsAndHalfOfShortTrack() {
        // 20s of 200s track -> not counted as play
        engine.onPlaybackSignal(
            PlaybackSignal("com.spotify.music", "Long", "A", "", true, 200_000L, 0L, true, 0L, 1_000L)
        )
        // Switch at 20s to short 40s track
        engine.onPlaybackSignal(
            PlaybackSignal("com.spotify.music", "Short", "B", "", true, 40_000L, 0L, true, 20_000L, 21_000L)
        )
        // Listen 22s (>= 50% of 40s) and flush
        engine.onShutdownFlush(eventElapsedMs = 42_000L, eventEpochMs = 43_000L)

        assertEquals(2, emitted.size)
        assertFalse(emitted[0].countedAsPlay)
        assertEquals(20_000L, emitted[0].listenedMs)
        assertTrue(emitted[1].countedAsPlay)
        assertEquals(22_000L, emitted[1].listenedMs)
    }

    @Test
    fun pauseAndResumeWithin10Minutes_mergesIntoSinglePlay() {
        engine.onPlaybackSignal(
            PlaybackSignal("com.spotify.music", "Song 1", "Artist", "", true, 200_000L, 0L, true, 0L, 0L)
        )
        engine.onPlaybackSignal(
            PlaybackSignal("com.spotify.music", "Song 1", "Artist", "", false, 200_000L, 20_000L, true, 20_000L, 20_000L)
        )
        // Resume 2 minutes later
        engine.onPlaybackSignal(
            PlaybackSignal("com.spotify.music", "Song 1", "Artist", "", true, 200_000L, 20_000L, true, 140_000L, 140_000L)
        )
        engine.onShutdownFlush(eventElapsedMs = 165_000L, eventEpochMs = 165_000L)

        assertEquals(1, emitted.size)
        assertEquals(45_000L, emitted[0].listenedMs)
        assertTrue(emitted[0].countedAsPlay)
    }

    @Test
    fun concurrentSpotifyAndKdeConnect_mergesToSingleKdeConnectSessionWithoutDoubleCounting() {
        engine.onPlaybackSignal(
            PlaybackSignal("com.spotify.music", "Nightcall (feat. Test)", "Kavinsky", "OutRun", true, 210_000L, 0L, true, 0L, 10_000L)
        )
        engine.onPlaybackSignal(
            PlaybackSignal("org.kde.kdeconnect_tp", "Nightcall", "Kavinsky", "", true, 0L, null, false, 1_000L, 11_000L)
        )
        engine.onShutdownFlush(eventElapsedMs = 60_000L, eventEpochMs = 70_000L)

        assertEquals(1, emitted.size)
        assertEquals(SourceType.KDE_CONNECT, emitted[0].sourceType)
        assertEquals(210_000L, emitted[0].trackDurationMs)
        assertEquals(60_000L, emitted[0].listenedMs)
        assertTrue(emitted[0].countedAsPlay)
    }

    @Test
    fun repeatOneLoop_detectsPositionRolloverAndCountsEachLoop() {
        engine.onPlaybackSignal(
            PlaybackSignal("com.spotify.music", "LoopTrack", "Artist", "", true, 180_000L, 0L, true, 0L, 0L)
        )
        engine.onPlaybackSignal(
            PlaybackSignal("com.spotify.music", "LoopTrack", "Artist", "", true, 180_000L, 175_000L, true, 175_000L, 175_000L)
        )
        // Loop rollover back to 1.2s
        engine.onPlaybackSignal(
            PlaybackSignal("com.spotify.music", "LoopTrack", "Artist", "", true, 180_000L, 1_200L, true, 180_000L, 180_000L)
        )
        engine.onShutdownFlush(eventElapsedMs = 220_000L, eventEpochMs = 220_000L)

        assertEquals(2, emitted.size)
        assertEquals(180_000L, emitted[0].listenedMs)
        assertTrue(emitted[0].countedAsPlay)
        assertEquals(40_000L, emitted[1].listenedMs)
        assertTrue(emitted[1].countedAsPlay)
    }

    @Test
    fun staleUnupdatedSegment_capsAt15MinutesWhenDurationUnknown() {
        engine.onPlaybackSignal(
            PlaybackSignal("org.kde.kdeconnect_tp", "Ambient", "Artist", "", true, 0L, null, false, 0L, 0L)
        )
        engine.onShutdownFlush(eventElapsedMs = 40 * 60_000L, eventEpochMs = 40 * 60_000L)

        assertEquals(1, emitted.size)
        assertEquals(15 * 60_000L, emitted[0].listenedMs)
    }

    @Test
    fun midnightCrossing_attributesStartDayKeyAndHour() {
        val startEpoch = Instant.parse("2026-12-30T23:55:00Z").toEpochMilli()
        val endEpoch = Instant.parse("2026-12-31T00:05:00Z").toEpochMilli()

        engine.onPlaybackSignal(
            PlaybackSignal("com.spotify.music", "Late Track", "Artist", "", true, 700_000L, 0L, true, 10_000L, startEpoch)
        )
        engine.onShutdownFlush(eventElapsedMs = 610_000L, eventEpochMs = endEpoch)

        assertEquals(1, emitted.size)
        assertEquals("2026-12-30", emitted[0].dayKey)
        assertEquals(23, emitted[0].hourOfDay)
        assertEquals(600_000L, emitted[0].listenedMs)
        assertNull(engine.currentSnapshot())
    }

    @Test
    fun outOfOrderElapsedTimestamp_doesNotRewindClockOrInflateMinutes() {
        engine.onPlaybackSignal(
            PlaybackSignal("com.spotify.music", "ClockTrack", "Artist", "", true, 200_000L, 0L, true, 100_000L, 100_000L)
        )
        // Out-of-order earlier elapsed timestamp arrives (40_000L < 100_000L)
        engine.onPlaybackSignal(
            PlaybackSignal("com.spotify.music", "ClockTrack", "Artist", "", true, 200_000L, 5_000L, true, 40_000L, 90_000L)
        )
        engine.onShutdownFlush(eventElapsedMs = 110_000L, eventEpochMs = 110_000L)

        assertEquals(1, emitted.size)
        assertEquals(10_000L, emitted[0].listenedMs)
    }

    @Test
    fun revokingAllowedPackage_flushesGhostSessionImmediately() {
        engine.onPlaybackSignal(
            PlaybackSignal("com.spotify.music", "Ghost", "Artist", "", true, 200_000L, 0L, true, 0L, 0L)
        )
        engine.onPlaybackSignal(
            PlaybackSignal("com.spotify.music", "Ghost", "Artist", "", true, 200_000L, 35_000L, true, 35_000L, 35_000L)
        )
        engine.updateAllowedPackages(setOf("org.kde.kdeconnect_tp"), eventElapsedMs = 35_000L, eventEpochMs = 35_000L)

        assertNull(engine.currentSnapshot())
        assertEquals(1, emitted.size)
        assertEquals(35_000L, emitted[0].listenedMs)
    }

    @Test
    fun samePackageSwitchingToPausedDifferentTrack_pausesActiveTrackInsteadOfAccruing() {
        engine.onPlaybackSignal(
            PlaybackSignal("com.spotify.music", "Track A", "Artist", "", true, 200_000L, 0L, true, 0L, 0L)
        )
        // Same package emits paused signal for Track B at 20s
        engine.onPlaybackSignal(
            PlaybackSignal("com.spotify.music", "Track B", "Artist", "", false, 200_000L, 0L, true, 20_000L, 20_000L)
        )
        // Shutdown 40s later: Track A must stay at 20s, not 60s
        engine.onShutdownFlush(eventElapsedMs = 60_000L, eventEpochMs = 60_000L)

        assertEquals(1, emitted.size)
        assertEquals(20_000L, emitted[0].listenedMs)
    }

    @Test
    fun notificationReplayRollover_usesAccumulatedPlayTimeNotWallClockPauseGap() {
        engine.onPlaybackSignal(
            PlaybackSignal("com.spotify.music", "LongMix", "DJ", "", true, 100_000L, 0L, true, 0L, 0L)
        )
        engine.onPlaybackSignal(
            PlaybackSignal("org.kde.kdeconnect_tp", "LongMix", "DJ", "", false, 0L, null, false, 20_000L, 20_000L)
        )
        // Pause Spotify too for 90s
        engine.onPlaybackSignal(
            PlaybackSignal("com.spotify.music", "LongMix", "DJ", "", false, 100_000L, 20_000L, true, 20_000L, 20_000L)
        )
        // Resume via KDE notification at 110s (wall-clock > 85s, but played time only 20s -> must NOT split!)
        engine.onPlaybackSignal(
            PlaybackSignal("org.kde.kdeconnect_tp", "LongMix", "DJ", "", true, 0L, null, false, 110_000L, 110_000L)
        )
        engine.onShutdownFlush(eventElapsedMs = 135_000L, eventEpochMs = 135_000L)

        assertEquals(1, emitted.size)
        assertEquals(45_000L, emitted[0].listenedMs)
    }
}
