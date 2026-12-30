package com.frostcapsule.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private val FrostDarkScheme = darkColorScheme(
    primary = Color(0xFFFF6B8B),
    onPrimary = Color(0xFF1A0208),
    secondary = Color(0xFF79C0FF),
    background = Color(0xFF120308),
    surface = Color(0xFF1E0810),
    onBackground = Color(0xFFFDF8FA),
    onSurface = Color(0xFFFDF8FA),
    onSurfaceVariant = Color(0xFFD9C5CC)
)

private val FrostTypography = Typography(
    displayLarge = TextStyle(
        fontSize = 44.sp,
        lineHeight = 48.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-1.2).sp
    ),
    headlineMedium = TextStyle(
        fontSize = 24.sp,
        lineHeight = 30.sp,
        fontWeight = FontWeight.SemiBold
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        lineHeight = 22.sp,
        fontWeight = FontWeight.SemiBold
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Normal
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Medium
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
