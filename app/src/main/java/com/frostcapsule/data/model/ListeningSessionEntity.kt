package com.frostcapsule.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "listening_sessions",
    indices = [
        Index(value = ["dayKey"]),
        Index(value = ["startedAtEpochMs"]),
        Index(value = ["normalizedTitle", "normalizedArtist"]),
        Index(value = ["sourceType"]),
        Index(value = ["clientSessionUuid"], unique = true)
    ]
)
data class ListeningSessionEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val clientSessionUuid: String,
    val trackTitle: String,
    val normalizedTitle: String,
    val artistName: String,
    val normalizedArtist: String,
    val albumName: String,
    val packageName: String,
    val sourceType: SourceType,
    val startedAtEpochMs: Long,
    val endedAtEpochMs: Long,
    val listenedMs: Long,
    val trackDurationMs: Long,
    val countedAsPlay: Boolean,
    val dayKey: String,
    val hourOfDay: Int,
    val syncState: SyncState = SyncState.LOCAL_ONLY
)
