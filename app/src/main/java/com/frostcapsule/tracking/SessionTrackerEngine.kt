package com.frostcapsule.tracking

import com.frostcapsule.data.model.ListeningSessionEntity
import com.frostcapsule.data.model.SourceType
import com.frostcapsule.data.model.SyncState
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.UUID
import kotlin.math.max

class SessionTrackerEngine(
    private val onSessionFinalized: (ListeningSessionEntity) -> Unit,
    private val zoneIdProvider: () -> ZoneId = { ZoneId.systemDefault() }
) {
    private val lock = Any()

    @Volatile
    private var allowedPackages: Set<String> = emptySet()

    private var active: ActiveSession? = null

    private data class ActiveSession(
        val key: NormalizedTrackKey,
        var displayTitle: String,
        var displayArtist: String,
        var albumName: String,
        var primaryPackage: String,
        var sourceType: SourceType,
        val startedAtEpochMs: Long,
        var sessionStartElapsedMs: Long,
        var lastTickElapsedMs: Long,
        var lastPausedElapsedMs: Long?,
        var lastEventEpochMs: Long,
        var accumulatedMs: Long,
        var durationMs: Long,
        var lastPositionMs: Long?,
        var isPlaying: Boolean,
        val packageStates: MutableMap<String, Boolean> = mutableMapOf()
    )

    fun updateAllowedPackages(
        packages: Set<String>,
        eventElapsedMs: Long? = null,
        eventEpochMs: Long? = null
    ) {
        val updated = packages.toSet()
        allowedPackages = updated
        synchronized(lock) {
            val current = active ?: return
            val elapsed = eventElapsedMs ?: current.lastTickElapsedMs
            val epoch = eventEpochMs ?: current.lastEventEpochMs
            val revoked = current.packageStates.keys.filter { it !in updated }
            if (revoked.isEmpty()) return
            advanceClock(current, elapsed, epoch)
            revoked.forEach { current.packageStates.remove(it) }
            if (current.packageStates.isEmpty()) {
                finalizeCurrent(epoch)
            } else {
                current.isPlaying = current.packageStates.values.any { it }
                if (!current.isPlaying) {
                    current.lastPausedElapsedMs = elapsed
                }
            }
        }
    }

    fun onPlaybackSignal(signal: PlaybackSignal) {
        // Line-1 privacy guard: drop non-allowlisted packages before touching metadata
        if (signal.packageName !in allowedPackages) return

        val (resolvedTitle, resolvedArtist) = TrackMetadataNormalizer.resolveTitleAndArtist(
            signal.rawTitle,
            signal.rawArtist
        )
        if (resolvedTitle.isBlank()) return

        val incomingKey = TrackMetadataNormalizer.normalizeKey(resolvedTitle, resolvedArtist)

        synchronized(lock) {
            val current = active
            if (current == null) {
                if (signal.isPlaying) {
                    active = createSession(signal, incomingKey, resolvedTitle, resolvedArtist)
                }
                return
            }

            // Advance active clock up to this event
            advanceClock(current, signal.eventElapsedMs, signal.eventEpochMs)

            if (current.key == incomingKey) {
                handleSameTrackSignal(current, signal, resolvedTitle, resolvedArtist)
            } else {
                // Different track: switch if incoming is playing; if paused, clear this package from current
                if (signal.isPlaying) {
                    finalizeCurrent(signal.eventEpochMs)
                    active = createSession(signal, incomingKey, resolvedTitle, resolvedArtist)
                } else if (signal.packageName in current.packageStates) {
                    current.packageStates[signal.packageName] = false
                    val anyPlaying = current.packageStates.values.any { it }
                    if (current.isPlaying && !anyPlaying) {
                        current.lastPausedElapsedMs = signal.eventElapsedMs
                    }
                    current.isPlaying = anyPlaying
                }
            }
        }
    }

    fun onSourceRemoved(packageName: String, eventElapsedMs: Long, eventEpochMs: Long) {
        if (packageName !in allowedPackages) return
        synchronized(lock) {
            val current = active ?: return
            if (packageName !in current.packageStates) return
            advanceClock(current, eventElapsedMs, eventEpochMs)
            current.packageStates.remove(packageName)
            if (current.packageStates.isEmpty()) {
                finalizeCurrent(eventEpochMs)
            } else {
                current.isPlaying = current.packageStates.values.any { it }
                if (!current.isPlaying) {
                    current.lastPausedElapsedMs = eventElapsedMs
                }
            }
        }
    }

    fun onShutdownFlush(eventElapsedMs: Long, eventEpochMs: Long) {
        synchronized(lock) {
            val current = active ?: return
            advanceClock(current, eventElapsedMs, eventEpochMs)
            finalizeCurrent(eventEpochMs)
        }
    }

    fun currentSnapshot(): ActiveTrackSnapshot? = synchronized(lock) {
        val current = active ?: return null
        ActiveTrackSnapshot(
            trackTitle = current.displayTitle,
            artistName = current.displayArtist,
            albumName = current.albumName,
            sourceType = current.sourceType,
            packageName = current.primaryPackage,
            isPlaying = current.isPlaying,
            startedAtElapsedMs = current.lastTickElapsedMs,
            accumulatedBeforeCurrentPlayMs = current.accumulatedMs,
            durationMs = current.durationMs
        )
    }

    private fun handleSameTrackSignal(
        current: ActiveSession,
        signal: PlaybackSignal,
        resolvedTitle: String,
        resolvedArtist: String
    ) {
        // Check pause timeout (>10 minutes paused -> start fresh session on resume)
        val pausedAt = current.lastPausedElapsedMs
        if (!current.isPlaying && signal.isPlaying && pausedAt != null) {
            val pausedDuration = (signal.eventElapsedMs - pausedAt).coerceAtLeast(0L)
            if (pausedDuration > PAUSE_SESSION_TIMEOUT_MS) {
                finalizeCurrent(signal.eventEpochMs)
                active = createSession(signal, current.key, resolvedTitle, resolvedArtist)
                return
            }
        }

        // Check Repeat-One loop rollover
        val reachedPlayQualification = current.accumulatedMs >= MIN_PLAY_COUNT_MS ||
            (current.durationMs > 0L && current.accumulatedMs >= current.durationMs / 2L)

        val isPositionRollover = if (reachedPlayQualification && signal.isPlaying && signal.positionMs != null) {
            val prevPos = current.lastPositionMs
            val rolloverThreshold = if (current.durationMs > 0L) {
                max(MIN_PLAY_COUNT_MS, current.durationMs / 2L)
            } else {
                MIN_PLAY_COUNT_MS
            }
            prevPos != null && prevPos >= rolloverThreshold && signal.positionMs < LOOP_ROLLOVER_MAX_POS_MS
        } else {
            false
        }

        val isNotificationReplayRollover = !isPositionRollover &&
            reachedPlayQualification &&
            signal.isPlaying &&
            current.isPlaying &&
            signal.positionMs == null &&
            !signal.isFromMediaSession &&
            when {
                current.durationMs > 0L ->
                    current.accumulatedMs >= (current.durationMs * 0.85).toLong().coerceAtLeast(60_000L)
                signal.packageName == KDE_CONNECT_PACKAGE ->
                    current.accumulatedMs >= 180_000L
                else -> false
            }

        if (isPositionRollover || isNotificationReplayRollover) {
            finalizeCurrent(signal.eventEpochMs)
            active = createSession(signal, current.key, resolvedTitle, resolvedArtist)
            return
        }

        // Merge cross-package attributes (KDE Connect attribution priority + sibling metadata)
        if (signal.packageName == KDE_CONNECT_PACKAGE && current.sourceType != SourceType.KDE_CONNECT) {
            current.sourceType = SourceType.KDE_CONNECT
            current.primaryPackage = signal.packageName
        }
        if (current.durationMs <= 0L && signal.durationMs > 0L) {
            current.durationMs = signal.durationMs
        }
        if (current.albumName.isBlank() && signal.albumName.isNotBlank()) {
            current.albumName = signal.albumName
        }
        if (signal.positionMs != null) {
            current.lastPositionMs = signal.positionMs
        }

        current.packageStates[signal.packageName] = signal.isPlaying
        val anyPlaying = current.packageStates.values.any { it }
        if (current.isPlaying && !anyPlaying) {
            current.lastPausedElapsedMs = signal.eventElapsedMs
        } else if (anyPlaying) {
            current.lastPausedElapsedMs = null
        }
        current.isPlaying = anyPlaying
        current.lastTickElapsedMs = max(current.lastTickElapsedMs, signal.eventElapsedMs)
        current.lastEventEpochMs = max(current.lastEventEpochMs, signal.eventEpochMs)
    }

    private fun createSession(
        signal: PlaybackSignal,
        key: NormalizedTrackKey,
        title: String,
        artist: String
    ): ActiveSession {
        val source = if (signal.packageName == KDE_CONNECT_PACKAGE) {
            SourceType.KDE_CONNECT
        } else {
            SourceType.PHONE
        }
        return ActiveSession(
            key = key,
            displayTitle = title,
            displayArtist = artist,
            albumName = signal.albumName.trim(),
            primaryPackage = signal.packageName,
            sourceType = source,
            startedAtEpochMs = signal.eventEpochMs,
            sessionStartElapsedMs = signal.eventElapsedMs,
            lastTickElapsedMs = signal.eventElapsedMs,
            lastPausedElapsedMs = null,
            lastEventEpochMs = signal.eventEpochMs,
            accumulatedMs = 0L,
            durationMs = signal.durationMs.coerceAtLeast(0L),
            lastPositionMs = signal.positionMs,
            isPlaying = signal.isPlaying,
            packageStates = mutableMapOf(signal.packageName to signal.isPlaying)
        )
    }

    private fun advanceClock(session: ActiveSession, eventElapsedMs: Long, eventEpochMs: Long) {
        if (eventElapsedMs <= session.lastTickElapsedMs) {
            session.lastEventEpochMs = max(session.lastEventEpochMs, eventEpochMs)
            return
        }
        if (session.isPlaying) {
            val rawDelta = (eventElapsedMs - session.lastTickElapsedMs).coerceAtLeast(0L)
            val maxSegment = if (session.durationMs > 0L) {
                max((session.durationMs * 1.25).toLong(), STALE_CAP_MS)
            } else {
                STALE_CAP_MS
            }
            session.accumulatedMs += rawDelta.coerceAtMost(maxSegment)
        }
        session.lastTickElapsedMs = eventElapsedMs
        session.lastEventEpochMs = max(session.lastEventEpochMs, eventEpochMs)
    }

    private fun finalizeCurrent(endedAtEpochMs: Long) {
        val current = active ?: return
        active = null
        if (current.accumulatedMs <= 0L) return

        val counted = current.accumulatedMs >= MIN_PLAY_COUNT_MS ||
            (current.durationMs > 0L && current.accumulatedMs >= current.durationMs / 2L)

        val zonedStart = Instant.ofEpochMilli(current.startedAtEpochMs).atZone(zoneIdProvider())
        val dayKey = zonedStart.toLocalDate().format(DateTimeFormatter.ISO_LOCAL_DATE)
        val hourOfDay = zonedStart.hour

        onSessionFinalized(
            ListeningSessionEntity(
                clientSessionUuid = UUID.randomUUID().toString(),
                trackTitle = current.displayTitle,
                normalizedTitle = current.key.normalizedTitle,
                artistName = current.displayArtist,
                normalizedArtist = current.key.normalizedArtist,
                albumName = current.albumName,
                packageName = current.primaryPackage,
                sourceType = current.sourceType,
                startedAtEpochMs = current.startedAtEpochMs,
                endedAtEpochMs = max(current.startedAtEpochMs, endedAtEpochMs),
                listenedMs = current.accumulatedMs,
                trackDurationMs = current.durationMs,
                countedAsPlay = counted,
                dayKey = dayKey,
                hourOfDay = hourOfDay,
                syncState = SyncState.LOCAL_ONLY
            )
        )
    }

    companion object {
        const val KDE_CONNECT_PACKAGE = "org.kde.kdeconnect_tp"
        const val MIN_PLAY_COUNT_MS = 30_000L
        const val PAUSE_SESSION_TIMEOUT_MS = 10 * 60_000L
        const val STALE_CAP_MS = 15 * 60_000L
        const val LOOP_ROLLOVER_MAX_POS_MS = 15_000L
    }
}
