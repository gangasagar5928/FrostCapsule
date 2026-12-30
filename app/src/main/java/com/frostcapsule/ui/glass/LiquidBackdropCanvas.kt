package com.frostcapsule.ui.glass

import android.graphics.RuntimeShader
import android.provider.Settings
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalContext
import com.frostcapsule.data.model.BackdropTheme
import com.frostcapsule.ui.motion.LocalReducedMotion

class BackdropCaptureState(
    val wallpaperLayer: GraphicsLayer,
    val floatingUnderlayLayer: GraphicsLayer,
    val activePreset: CrystalThemePreset
)

val LocalBackdropCaptureState = staticCompositionLocalOf<BackdropCaptureState?> { null }

@Composable
fun LiquidBackdropCanvas(
    theme: BackdropTheme,
    modifier: Modifier = Modifier,
    floatingOverlay: @Composable BoxScope.() -> Unit = {},
    content: @Composable BoxScope.() -> Unit
) {
    val context = LocalContext.current
    val preset = remember(theme) { ThemePresetRepository.presetFor(theme) }
    val shaderSource = remember { ShaderSourceCache.liquidBackdrop(context) }
    val runtimeShader = remember(shaderSource) { RuntimeShader(shaderSource) }

    val reducedMotion = remember(context) {
        runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        }.getOrDefault(false)
    }

    val timeState: State<Float> = if (reducedMotion) {
        remember { mutableFloatStateOf(0f) }
    } else {
        val transition = rememberInfiniteTransition(label = "backdrop_wave")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 62.8318f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 90_000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "backdrop_time"
        )
    }

    val wallpaperLayer = rememberGraphicsLayer()
    val floatingUnderlayLayer = rememberGraphicsLayer()
    val captureState = remember(wallpaperLayer, floatingUnderlayLayer, preset) {
        BackdropCaptureState(wallpaperLayer, floatingUnderlayLayer, preset)
    }

    CompositionLocalProvider(
        LocalBackdropCaptureState provides captureState,
        LocalReducedMotion provides reducedMotion
    ) {
        Box(modifier = modifier.fillMaxSize()) {
            // Tier 1: Animated crimson-wave (or selected theme) wallpaper recorded into wallpaperLayer
            Canvas(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithContent {
                        wallpaperLayer.record {
                            this@drawWithContent.drawContent()
                        }
                        drawLayer(wallpaperLayer)
                    }
            ) {
                if (size.width > 1f && size.height > 1f) {
                    val stops = preset.paletteStops
                    runtimeShader.setFloatUniform("resolution", size.width, size.height)
                    runtimeShader.setFloatUniform("time", timeState.value)
                    runtimeShader.setFloatUniform("colorDeep", stops[0].red, stops[0].green, stops[0].blue, 1f)
                    runtimeShader.setFloatUniform("colorMid", stops[1].red, stops[1].green, stops[1].blue, 1f)
                    runtimeShader.setFloatUniform("colorBright", stops[2].red, stops[2].green, stops[2].blue, 1f)
                    runtimeShader.setFloatUniform("colorAccent", stops[3].red, stops[3].green, stops[3].blue, 1f)
                    drawRect(brush = ShaderBrush(runtimeShader))
                }
            }

            // Tier 2: Full scrollable body (wallpaper + cards/lists) recorded into floatingUnderlayLayer
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithContent {
                        floatingUnderlayLayer.record {
                            this@drawWithContent.drawContent()
                        }
                        drawLayer(floatingUnderlayLayer)
                    }
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawLayer(wallpaperLayer)
                }
                content()
            }

            // Floating chrome rendered outside floatingUnderlayLayer to eliminate recursion
            floatingOverlay()
        }
    }
}
