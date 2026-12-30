package com.frostcapsule.ui

import com.frostcapsule.ui.motion.FrostMotion
import com.frostcapsule.ui.theme.FrostTokens
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class FrostDesignTokensTest {

    @Test
    fun spacingTokens_strictlyFollow4DpGrid() {
        val spacings = listOf(
            FrostTokens.Space.xs,
            FrostTokens.Space.sm,
            FrostTokens.Space.md,
            FrostTokens.Space.lg,
            FrostTokens.Space.xl
        )
        spacings.forEach { dp ->
            assertEquals("Spacing $dp must be multiple of 4dp", 0f, dp.value % 4f, 0.001f)
        }
    }

    @Test
    fun nestedRadii_satisfyInnerEqualsOuterMinusPadding() {
        val inner = FrostTokens.Radius.nested(
            outerDp = FrostTokens.Radius.card.value,
            paddingDp = FrostTokens.Space.md.value
        )
        assertTrue(inner >= 4f)
        assertEquals(FrostTokens.Radius.card.value - FrostTokens.Space.md.value, inner, 0.001f)
    }

    @Test
    fun easeOutCurve_startsFastAndEndsSmoothlyAtOne() {
        assertEquals(0f, FrostMotion.EaseOut.transform(0f), 0.001f)
        assertTrue(FrostMotion.EaseOut.transform(0.25f) > 0.50f)
        assertEquals(1f, FrostMotion.EaseOut.transform(1f), 0.001f)
    }
}
