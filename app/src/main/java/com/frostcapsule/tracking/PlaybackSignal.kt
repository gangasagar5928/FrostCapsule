package com.frostcapsule.tracking

import com.frostcapsule.data.model.SourceType

data class PlaybackSignal(
    val packageName: String,
    val rawTitle: String,
    val rawArtist: String,
    val albumName: String,
    val isPlaying: Boolean,
    val durationMs: Long,
    val positionMs: Long?,
    val isFromMediaSession: Boolean,
    val eventElapsedMs: Long,
    val eventEpochMs: Long
)

data class ActiveTrackSnapshot(
    val trackTitle: String,
    val artistName: String,
    val albumName: String,
    val sourceType: SourceType,
    val packageName: String,
    val isPlaying: Boolean,
    val startedAtElapsedMs: Long,
    val accumulatedBeforeCurrentPlayMs: Long,
    val durationMs: Long
)
