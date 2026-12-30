package com.frostcapsule.ui.screens.capsule

import com.frostcapsule.data.model.ListeningSessionEntity
import com.frostcapsule.data.model.SourceType

data class SongDetailStats(
    val trackTitle: String,
    val artistName: String,
    val albumName: String,
    val playCount: Int,
    val skipCount: Int,
    val totalListenedMs: Long,
    val phoneMs: Long,
    val kdeMs: Long,
    val hourlyPlays: List<Int>,
    val recentSessions: List<ListeningSessionEntity>
)

data class ArtistSongItem(
    val trackTitle: String,
    val normalizedTitle: String,
    val playCount: Int,
    val totalListenedMs: Long,
    val primarySource: SourceType
)

data class ArtistDetailStats(
    val artistName: String,
    val playCount: Int,
    val totalListenedMs: Long,
    val shareOfTotalPercent: Float,
    val phoneMs: Long,
    val kdeMs: Long,
    val rankedSongs: List<ArtistSongItem>
)

object SongArtistStatsAggregator {

    fun buildSongDetail(
        normalizedTitle: String,
        normalizedArtist: String,
        allSessions: List<ListeningSessionEntity>
    ): SongDetailStats {
        val matching = allSessions.filter {
            it.normalizedTitle == normalizedTitle &&
                (normalizedArtist.isEmpty() || it.normalizedArtist == normalizedArtist)
        }
        val first = matching.firstOrNull()
        val hourly = MutableList(24) { 0 }
        var plays = 0
        var skips = 0
        var totalMs = 0L
        var phoneMs = 0L
        var kdeMs = 0L

        for (s in matching) {
            totalMs += s.listenedMs
            if (s.countedAsPlay) plays++ else skips++
            if (s.sourceType == SourceType.KDE_CONNECT) kdeMs += s.listenedMs else phoneMs += s.listenedMs
            if (s.hourOfDay in 0..23 && s.countedAsPlay) hourly[s.hourOfDay]++
        }

        return SongDetailStats(
            trackTitle = first?.trackTitle ?: normalizedTitle,
            artistName = first?.artistName ?: normalizedArtist,
            albumName = matching.firstOrNull { it.albumName.isNotBlank() }?.albumName.orEmpty(),
            playCount = plays,
            skipCount = skips,
            totalListenedMs = totalMs,
            phoneMs = phoneMs,
            kdeMs = kdeMs,
            hourlyPlays = hourly,
            recentSessions = matching.take(25)
        )
    }

    fun buildArtistDetail(
        normalizedArtist: String,
        allSessions: List<ListeningSessionEntity>
    ): ArtistDetailStats {
        val matching = allSessions.filter { it.normalizedArtist == normalizedArtist }
        val grandTotalMs = allSessions.sumOf { it.listenedMs }
        val artistTotalMs = matching.sumOf { it.listenedMs }
        val share = if (grandTotalMs > 0L) (artistTotalMs * 100f) / grandTotalMs else 0f

        val groupedSongs = matching.groupBy { it.normalizedTitle }.map { (normTitle, rows) ->
            val hasKde = rows.any { it.sourceType == SourceType.KDE_CONNECT }
            ArtistSongItem(
                trackTitle = rows.first().trackTitle,
                normalizedTitle = normTitle,
                playCount = rows.count { it.countedAsPlay },
                totalListenedMs = rows.sumOf { it.listenedMs },
                primarySource = if (hasKde) SourceType.KDE_CONNECT else SourceType.PHONE
            )
        }.sortedByDescending { it.totalListenedMs }

        return ArtistDetailStats(
            artistName = matching.firstOrNull()?.artistName ?: normalizedArtist,
            playCount = matching.count { it.countedAsPlay },
            totalListenedMs = artistTotalMs,
            shareOfTotalPercent = share,
            phoneMs = matching.filter { it.sourceType == SourceType.PHONE }.sumOf { it.listenedMs },
            kdeMs = matching.filter { it.sourceType == SourceType.KDE_CONNECT }.sumOf { it.listenedMs },
            rankedSongs = groupedSongs
        )
    }
}
