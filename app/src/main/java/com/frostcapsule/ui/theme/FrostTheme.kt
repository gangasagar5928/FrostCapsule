package com.frostcapsule.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.max

object FrostTokens {
    object Space {
        val xs = 4.dp
        val sm = 8.dp
        val md = 16.dp
        val lg = 24.dp
        val xl = 32.dp
    }

    object Radius {
        val card = 24.dp
        val row = 16.dp
        val chip = 12.dp
        val pill = 999.dp

        fun nested(outerDp: Float, paddingDp: Float): Float =
            max(4f, outerDp - paddingDp)
    }

    object ColorRamp {
        val TextPrimary = Color(0xFFFFF9FB)
        val TextSecondary = Color(0xFFECDCE2)
        val TextMuted = Color(0xFFC7AEB8)
        val Hairline = Color(0x1EFFFFFF)
        val HairlineActive = Color(0x52FFFFFF)
        val AccentRose = Color(0xFFFF5E7E)
        val AccentRoseSoft = Color(0xFFFF8BA7)
        val AccentSky = Color(0xFF79C0FF)
        val SemanticSuccess = Color(0xFF4ADE80)
        val SemanticAmber = Color(0xFFFBBF24)
    }
}

private val FrostDarkScheme = darkColorScheme(
    primary = FrostTokens.ColorRamp.AccentRose,
    onPrimary = Color(0xFF1A0208),
    secondary = FrostTokens.ColorRamp.AccentSky,
    background = Color(0xFF120308),
    surface = Color(0xFF1E0810),
    onBackground = FrostTokens.ColorRamp.TextPrimary,
    onSurface = FrostTokens.ColorRamp.TextPrimary,
    onSurfaceVariant = FrostTokens.ColorRamp.TextSecondary
)

private val FrostTypography = Typography(
    displayLarge = TextStyle(
        fontSize = 44.sp,
        lineHeight = 48.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-1.0).sp,
        fontFeatureSettings = "tnum"
    ),
    headlineMedium = TextStyle(
        fontSize = 24.sp,
        lineHeight = 30.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.3).sp,
        fontFeatureSettings = "tnum"
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.Medium,
        fontFeatureSettings = "tnum"
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Normal,
        fontFeatureSettings = "tnum"
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.1.sp,
        fontFeatureSettings = "tnum"
    )
)

@Composable
fun FrostCapsuleTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = FrostDarkScheme,
        typography = FrostTypography,
        content = content
    )
}
