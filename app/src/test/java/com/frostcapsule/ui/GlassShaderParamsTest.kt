package com.frostcapsule.ui

import com.frostcapsule.data.model.BackdropTheme
import com.frostcapsule.ui.glass.GlassShaderParams
import com.frostcapsule.ui.glass.ThemePresetRepository
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class GlassShaderParamsTest {

    @Test
    fun sanitized_clampsOpticalParametersWithinSafeBounds() {
        val extremeLow = GlassShaderParams(
            ior = 0.5f,
            refractionStrength = -1.0f,
            frostDiffusion = -0.3f,
            cornerRadiusDp = -5f,
            bevelWidthDp = 0f
        ).sanitized()
        assertEquals(1.10f, extremeLow.ior, 0.0001f)
        assertEquals(0.0f, extremeLow.refractionStrength, 0.0001f)
        assertEquals(0.0f, extremeLow.frostDiffusion, 0.0001f)
        assertEquals(0.0f, extremeLow.cornerRadiusDp, 0.0001f)
        assertEquals(1.0f, extremeLow.bevelWidthDp, 0.0001f)

        val extremeHigh = GlassShaderParams(
            ior = 3.4f,
            refractionStrength = 9.0f,
            frostDiffusion = 2.0f
        ).sanitized()
        assertEquals(2.00f, extremeHigh.ior, 0.0001f)
        assertEquals(2.0f, extremeHigh.refractionStrength, 0.0001f)
        assertEquals(1.0f, extremeHigh.frostDiffusion, 0.0001f)
    }

    @Test
    fun dispersionEtas_followSnellChromaticOrderAndGuardZeroDimensions() {
        val params = GlassShaderParams(ior = 1.52f).sanitized()
        val (etaR, etaG, etaB) = params.dispersionEtas()
        assertTrue("Red eta should exceed green eta", etaR > etaG)
        assertTrue("Green eta should exceed blue eta", etaG > etaB)
        assertEquals(1.0f / 1.52f, etaG, 0.0001f)

        assertFalse(params.canApplyShader(0f, 200f))
        assertFalse(params.canApplyShader(200f, 0f))
        assertTrue(params.canApplyShader(300f, 160f))
    }

    @Test
    fun builtInPresets_coverAllThemesWithOfflineDefaults() {
        val presets = ThemePresetRepository.builtInPresets()
        assertEquals(BackdropTheme.entries.size, presets.size)
        assertTrue(presets.all { it.isBuiltIn && it.paletteStops.size >= 3 })
    }
}
