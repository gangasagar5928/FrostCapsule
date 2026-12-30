package com.frostcapsule.ui.glass

import android.content.Context
import android.graphics.RenderEffect
import android.graphics.RuntimeShader
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.frostcapsule.R

object ShaderSourceCache {
    @Volatile
    private var crystalFrostSource: String? = null

    @Volatile
    private var liquidBackdropSource: String? = null

    fun crystalFrost(context: Context): String =
        crystalFrostSource ?: synchronized(this) {
            crystalFrostSource ?: context.resources
                .openRawResource(R.raw.crystal_frost)
                .bufferedReader()
                .use { it.readText() }
                .also { crystalFrostSource = it }
        }

    fun liquidBackdrop(context: Context): String =
        liquidBackdropSource ?: synchronized(this) {
            liquidBackdropSource ?: context.resources
                .openRawResource(R.raw.liquid_backdrop)
                .bufferedReader()
                .use { it.readText() }
                .also { liquidBackdropSource = it }
        }
}

@Composable
fun CrystalFrostCard(
    modifier: Modifier = Modifier,
    params: GlassShaderParams = GlassShaderParams(),
    content: @Composable BoxScope.() -> Unit
) {
    val captureState = LocalBackdropCaptureState.current
    CrystalFrostSurface(
        sourceLayer = captureState?.wallpaperLayer,
        tintColor = captureState?.activePreset?.tintColor ?: Color(0x1E26050D),
        params = params,
        modifier = modifier,
        content = content
    )
}

@Composable
fun CrystalFrostFloatingPill(
    modifier: Modifier = Modifier,
    params: GlassShaderParams = GlassShaderParams(cornerRadiusDp = 999f, bevelWidthDp = 16f),
    content: @Composable BoxScope.() -> Unit
) {
    val captureState = LocalBackdropCaptureState.current
    CrystalFrostSurface(
        sourceLayer = captureState?.floatingUnderlayLayer,
        tintColor = captureState?.activePreset?.tintColor ?: Color(0x1C140A0E),
        params = params,
        modifier = modifier,
        content = content
    )
}

@Composable
private fun CrystalFrostSurface(
    sourceLayer: GraphicsLayer?,
    tintColor: Color,
    params: GlassShaderParams,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val safeParams = remember(params) { params.sanitized() }
    val density = LocalDensity.current
    val context = LocalContext.current
    val shaderSource = remember { ShaderSourceCache.crystalFrost(context) }
    val runtimeShader = remember(shaderSource) { RuntimeShader(shaderSource) }

    var rootPos by remember { mutableStateOf(Offset.Zero) }
    var boxSize by remember { mutableStateOf(IntSize.Zero) }

    val shape = RoundedCornerShape(safeParams.cornerRadiusDp.dp)
    val cornerPx = with(density) { safeParams.cornerRadiusDp.dp.toPx() }
    val bevelPx = with(density) { safeParams.bevelWidthDp.dp.toPx() }

    Box(
        modifier = modifier
            .onGloballyPositioned { coords ->
                rootPos = coords.positionInRoot()
                boxSize = coords.size
            }
            .clip(shape)
    ) {
        if (sourceLayer != null && safeParams.canApplyShader(boxSize.width.toFloat(), boxSize.height.toFloat())) {
            val w = boxSize.width.toFloat()
            val h = boxSize.height.toFloat()
            val effect = remember(w, h, cornerPx, bevelPx, safeParams, tintColor) {
                runtimeShader.setFloatUniform("resolution", w, h)
                runtimeShader.setFloatUniform("cornerRadius", cornerPx.coerceAtMost(minOf(w, h) * 0.5f))
                runtimeShader.setFloatUniform("bevelWidth", bevelPx)
                runtimeShader.setFloatUniform("ior", safeParams.ior)
                runtimeShader.setFloatUniform("refractionStrength", safeParams.refractionStrength)
                runtimeShader.setFloatUniform("frostDiffusion", safeParams.frostDiffusion)
                runtimeShader.setFloatUniform(
                    "tintColor",
                    tintColor.red,
                    tintColor.green,
                    tintColor.blue,
                    tintColor.alpha
                )
                RenderEffect
                    .createRuntimeShaderEffect(runtimeShader, "backdrop")
                    .asComposeRenderEffect()
            }

            // Offscreen backdrop slice passes through Snell's Law AGSL shader
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        clip = true
                        this.shape = shape
                        renderEffect = effect
                    }
                    .drawBehind {
                        translate(left = -rootPos.x, top = -rootPos.y) {
                            drawLayer(sourceLayer)
                        }
                    }
            )
        } else {
            // Safe fallback when previewing outside LiquidBackdropCanvas or before first layout pass
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(Color(0x331B0B10))
                    .border(1.dp, Color(0x55FFFFFF), shape)
            )
        }

        // Foreground UI content rendered cleanly above refracted glass without shader distortion
        content()
    }
}
