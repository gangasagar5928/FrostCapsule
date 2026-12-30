package com.frostcapsule.ui

import com.frostcapsule.ui.components.CrystalAvatarPalette
import com.frostcapsule.ui.screens.onboarding.OnboardingDraftValidator
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OnboardingFlowStateTest {

    @Test
    fun sanitizeProfileDraft_fallsBackSafelyAndBoundsIndices() {
        val clean = OnboardingDraftValidator.sanitize(
            displayName = "   ",
            vibeTag = "   ",
            shapeId = 99,
            hueIndex = -4,
            frameId = 12
        )
        assertEquals("Listener", clean.displayName)
        assertEquals("Pure Acoustics", clean.vibeTag)
        assertEquals(4, clean.shapeId)
        assertEquals(0, clean.hueIndex)
        assertEquals(3, clean.frameId)
    }

    @Test
    fun avatarPalette_providesDistinctCrystalHuesAndShapes() {
        assertEquals(6, CrystalAvatarPalette.hues.size)
        assertEquals(5, CrystalAvatarPalette.shapeNames.size)
        assertEquals(4, CrystalAvatarPalette.frameNames.size)
        assertTrue(CrystalAvatarPalette.hueColor(2).alpha == 1f)
    }
}
