package com.frostcapsule.ui.glass

import kotlin.math.max

data class GlassShaderParams(
    val ior: Float = 1.52f,
    val refractionStrength: Float = 1.0f,
    val frostDiffusion: Float = 0.55f,
    val cornerRadiusDp: Float = 26f,
    val bevelWidthDp: Float = 18f
) {
    fun sanitized(): GlassShaderParams = GlassShaderParams(
        ior = ior.coerceIn(MIN_IOR, MAX_IOR),
        refractionStrength = refractionStrength.coerceIn(0f, 2f),
        frostDiffusion = frostDiffusion.coerceIn(0f, 1f),
        cornerRadiusDp = max(0f, cornerRadiusDp),
        bevelWidthDp = max(1f, bevelWidthDp)
    )

    fun dispersionEtas(): Triple<Float, Float, Float> {
        val safeIor = ior.coerceIn(MIN_IOR, MAX_IOR)
        val etaR = 1.0f / max(1.05f, safeIor - 0.025f)
        val etaG = 1.0f / safeIor
        val etaB = 1.0f / (safeIor + 0.035f)
        return Triple(etaR, etaG, etaB)
    }

    fun canApplyShader(widthPx: Float, heightPx: Float): Boolean =
        widthPx > 1f && heightPx > 1f

    companion object {
        const val MIN_IOR = 1.10f
        const val MAX_IOR = 2.00f
    }
}
