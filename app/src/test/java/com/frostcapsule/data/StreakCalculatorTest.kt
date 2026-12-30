package com.frostcapsule.data

import com.frostcapsule.data.local.StreakCalculator
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

class StreakCalculatorTest {

    @Test
    fun computeCurrentStreak_emptyListReturnsZero() {
        assertEquals(0, StreakCalculator.computeCurrentStreak(emptyList(), LocalDate.of(2026, 12, 30)))
    }

    @Test
    fun computeCurrentStreak_countsAcrossMonthBoundaryWithDuplicates() {
        val days = listOf("2026-11-29", "2026-11-30", "2026-11-30", "2026-12-01")
        assertEquals(3, StreakCalculator.computeCurrentStreak(days, LocalDate.of(2026, 12, 1)))
    }

    @Test
    fun computeCurrentStreak_staysAliveWhenLatestPlayWasYesterday() {
        val days = listOf("2026-12-28", "2026-12-29")
        assertEquals(2, StreakCalculator.computeCurrentStreak(days, LocalDate.of(2026, 12, 30)))
    }

    @Test
    fun computeCurrentStreak_resetsWhenGapIsTwoOrMoreDays() {
        val days = listOf("2026-12-26", "2026-12-27")
        assertEquals(0, StreakCalculator.computeCurrentStreak(days, LocalDate.of(2026, 12, 30)))
    }
}
