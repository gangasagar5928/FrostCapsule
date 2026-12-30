package com.frostcapsule.data.local

import com.frostcapsule.data.model.ChallengeProgress
import com.frostcapsule.data.model.FrostBadge
import com.frostcapsule.data.model.GamificationState
import com.frostcapsule.data.model.ListeningSessionEntity
import com.frostcapsule.data.model.SourceType
import java.time.LocalDate
import java.time.format.DateTimeFormatter

object GamificationEngine {

    const val DAILY_XP_CAP = 300
    const val XP_PER_LEVEL = 250

    fun evaluate(
        sessions: List<ListeningSessionEntity>,
        existingUnlockedTimestamps: Map<String, Long>,
        today: LocalDate,
        nowEpochMs: Long
    ): GamificationState {
        val todayKey = today.format(DateTimeFormatter.ISO_LOCAL_DATE)
        val countedSessions = sessions.filter { it.countedAsPlay }

        val sessionsByDay = countedSessions.groupBy { it.dayKey }
        var totalXp = 0
        var todayXp = 0

        for ((dayKey, daySessions) in sessionsByDay) {
            val dayXp = computeDayXp(daySessions)
            totalXp += dayXp
            if (dayKey == todayKey) {
                todayXp = dayXp
            }
        }

        val level = 1 + (totalXp / XP_PER_LEVEL)
        val xpIntoLevel = totalXp % XP_PER_LEVEL

        val todaySessions = sessionsByDay[todayKey].orEmpty()
        val todayDistinctTracks = todaySessions
            .map { "${it.normalizedTitle}::${it.normalizedArtist}" }
            .distinct()
            .size
        val todayDistinctArtists = todaySessions
            .map { it.normalizedArtist }
            .filter { it.isNotBlank() }
            .distinct()
            .size
        val todayKdePlays = todaySessions.count { it.sourceType == SourceType.KDE_CONNECT }

        val weekCutoff = today.minusDays(6).format(DateTimeFormatter.ISO_LOCAL_DATE)
        val activeDaysLast7 = sessionsByDay.keys.count { it >= weekCutoff }

        val challenges = listOf(
            ChallengeProgress(
                id = "daily_discovery",
                title = "Daily Discovery",
                description = "Play 3 distinct songs today",
                current = todayDistinctTracks.coerceAtMost(3),
                target = 3,
                rewardXp = 75,
                isWeekly = false
            ),
            ChallengeProgress(
                id = "artist_hop",
                title = "Artist Explorer",
                description = "Listen to 2 different artists today",
                current = todayDistinctArtists.coerceAtMost(2),
                target = 2,
                rewardXp = 50,
                isWeekly = false
            ),
            ChallengeProgress(
                id = "cross_device_flow",
                title = "Laptop Sync Flow",
                description = "Log 1 song via KDE Connect today",
                current = todayKdePlays.coerceAtMost(1),
                target = 1,
                rewardXp = 60,
                isWeekly = false
            ),
            ChallengeProgress(
                id = "weekly_rhythm",
                title = "Weekly Rhythm",
                description = "Listen on 4 days this week",
                current = activeDaysLast7.coerceAtMost(4),
                target = 4,
                rewardXp = 150,
                isWeekly = true
            )
        )

        val totalPlays = countedSessions.size
        val kdePlays = countedSessions.count { it.sourceType == SourceType.KDE_CONNECT }
        val uniqueArtists = countedSessions.map { it.normalizedArtist }.filter { it.isNotBlank() }.distinct().size
        val totalMinutes = sessions.sumOf { it.listenedMs } / 60_000L
        val nightPlays = countedSessions.count { it.hourOfDay >= 22 || it.hourOfDay < 5 }
        val streak = StreakCalculator.computeCurrentStreak(sessionsByDay.keys.toList(), today)

        val badgeDefs = listOf(
            BadgeDef("first_spin", "First Frost", "Complete your first tracked song play", "1 play", totalPlays >= 1),
            BadgeDef("cross_device", "Bridge Listener", "Track music from your laptop via KDE Connect", "1 KDE play", kdePlays >= 1),
            BadgeDef("streak_3", "Crystal Spark", "Maintain a 3-day listening streak", "3d streak", streak >= 3),
            BadgeDef("streak_7", "Glacier Habit", "Maintain a 7-day listening streak", "7d streak", streak >= 7),
            BadgeDef("explorer_10", "Sound Nomad", "Listen to 10 distinct artists", "10 artists", uniqueArtists >= 10),
            BadgeDef("hour_10", "Deep Listener", "Reach 600 total minutes listened", "600 min", totalMinutes >= 600L),
            BadgeDef("night_owl", "Midnight Prism", "Log 3 plays between 10 PM and 5 AM", "3 late plays", nightPlays >= 3),
            BadgeDef("centurion", "Centurion Capsule", "Reach 100 full song plays", "100 plays", totalPlays >= 100)
        )

        val newlyUnlocked = mutableMapOf<String, Long>()
        val badges = badgeDefs.map { def ->
            val priorTs = existingUnlockedTimestamps[def.id]
            val unlocked = priorTs != null || def.conditionMet
            val resolvedTs = when {
                priorTs != null -> priorTs
                def.conditionMet -> {
                    newlyUnlocked[def.id] = nowEpochMs
                    nowEpochMs
                }
                else -> null
            }
            FrostBadge(
                id = def.id,
                title = def.title,
                description = def.description,
                requirementLabel = def.requirementLabel,
                isUnlocked = unlocked,
                unlockedAtEpochMs = resolvedTs
            )
        }

        return GamificationState(
            totalXp = totalXp,
            todayXp = todayXp,
            dailyXpCap = DAILY_XP_CAP,
            level = level,
            xpIntoLevel = xpIntoLevel,
            xpForNextLevel = XP_PER_LEVEL,
            challenges = challenges,
            badges = badges,
            newlyUnlockedTimestamps = newlyUnlocked
        )
    }

    private fun computeDayXp(daySessions: List<ListeningSessionEntity>): Int {
        if (daySessions.isEmpty()) return 0
        // Deduplicate repeated plays of the exact same song within one day so loops cannot farm XP
        val distinctTrackCount = daySessions
            .map { "${it.normalizedTitle}::${it.normalizedArtist}" }
            .distinct()
            .size
        val distinctArtistCount = daySessions
            .map { it.normalizedArtist }
            .filter { it.isNotBlank() }
            .distinct()
            .size
        val hasKdePlay = daySessions.any { it.sourceType == SourceType.KDE_CONNECT }

        val rawXp = (distinctTrackCount * 25) +
            (distinctArtistCount * 15) +
            (if (hasKdePlay) 30 else 0) +
            40 // Daily continuity base
        return rawXp.coerceAtMost(DAILY_XP_CAP)
    }

    private data class BadgeDef(
        val id: String,
        val title: String,
        val description: String,
        val requirementLabel: String,
        val conditionMet: Boolean
    )
}
