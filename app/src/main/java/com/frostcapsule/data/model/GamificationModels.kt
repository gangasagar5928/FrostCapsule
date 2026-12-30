package com.frostcapsule.data.model

data class FrostAvatarConfig(
    val shapeId: Int = 0,
    val hueIndex: Int = 0,
    val frameId: Int = 0
)

data class ChallengeProgress(
    val id: String,
    val title: String,
    val description: String,
    val current: Int,
    val target: Int,
    val rewardXp: Int,
    val isWeekly: Boolean
) {
    val isCompleted: Boolean get() = current >= target
    val progressFraction: Float get() = if (target > 0) (current.toFloat() / target).coerceIn(0f, 1f) else 0f
}

data class FrostBadge(
    val id: String,
    val title: String,
    val description: String,
    val requirementLabel: String,
    val isUnlocked: Boolean,
    val unlockedAtEpochMs: Long?
)

data class GamificationState(
    val totalXp: Int = 0,
    val todayXp: Int = 0,
    val dailyXpCap: Int = 300,
    val level: Int = 1,
    val xpIntoLevel: Int = 0,
    val xpForNextLevel: Int = 250,
    val challenges: List<ChallengeProgress> = emptyList(),
    val badges: List<FrostBadge> = emptyList(),
    val newlyUnlockedTimestamps: Map<String, Long> = emptyMap()
)
