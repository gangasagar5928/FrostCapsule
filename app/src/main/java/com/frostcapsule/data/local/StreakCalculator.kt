package com.frostcapsule.data.local

import java.time.LocalDate

object StreakCalculator {

    fun computeCurrentStreak(dayKeys: List<String>, today: LocalDate): Int {
        if (dayKeys.isEmpty()) return 0
        val distinctDates = dayKeys.mapNotNull { runCatching { LocalDate.parse(it) }.getOrNull() }
            .toSet()
        if (distinctDates.isEmpty()) return 0

        var cursor = when {
            today in distinctDates -> today
            today.minusDays(1) in distinctDates -> today.minusDays(1)
            else -> return 0
        }

        var streak = 0
        while (cursor in distinctDates) {
            streak++
            cursor = cursor.minusDays(1)
        }
        return streak
    }
}
