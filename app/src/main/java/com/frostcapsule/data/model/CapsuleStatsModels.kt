package com.frostcapsule.data.model

data class CapsuleSummaryProjection(
    val totalListenedMs: Long,
    val totalPlays: Int,
    val uniqueTracks: Int,
    val uniqueArtists: Int
)

data class TopSongProjection(
    val trackTitle: String,
    val artistName: String,
    val normalizedTitle: String,
    val normalizedArtist: String,
    val playCount: Int,
    val totalListenedMs: Long,
    val primarySource: SourceType
)

data class TopArtistProjection(
    val artistName: String,
    val normalizedArtist: String,
    val playCount: Int,
    val totalListenedMs: Long,
    val sampleTrack: String
)

data class SourceBreakdownProjection(
    val sourceType: SourceType,
    val totalListenedMs: Long,
    val playCount: Int
)

data class HourlyHistogramProjection(
    val hourOfDay: Int,
    val totalListenedMs: Long,
    val playCount: Int
)

data class UserPreferencesState(
    val localProfileId: String,
    val displayName: String = "Listener",
    val vibeTag: String = "Pure Acoustics",
    val avatarShapeId: Int = 0,
    val avatarHueIndex: Int = 0,
    val avatarFrameId: Int = 0,
    val unlockedBadges: Map<String, Long> = emptyMap(),
    val cloudUserId: String? = null,
    val cloudSyncEnabled: Boolean = false,
    val lastSyncedAtEpochMs: Long? = null,
    val backdropTheme: BackdropTheme = BackdropTheme.CRIMSON_WAVE,
    val ior: Float = 1.52f,
    val refractionStrength: Float = 1.0f,
    val frostDiffusion: Float = 0.55f,
    val onboardingCompleted: Boolean = false
)
