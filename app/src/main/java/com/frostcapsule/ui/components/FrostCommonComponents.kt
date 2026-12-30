package com.frostcapsule.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.frostcapsule.data.model.FrostAvatarConfig
import com.frostcapsule.ui.glass.CrystalFrostCard
import com.frostcapsule.ui.glass.CrystalFrostFloatingPill
import com.frostcapsule.ui.glass.GlassShaderParams
import com.frostcapsule.ui.motion.tactilePress
import com.frostcapsule.ui.theme.FrostTokens
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

object CrystalAvatarPalette {
    val hues = listOf(
        Color(0xFFFF5E7E),
        Color(0xFF60A5FA),
        Color(0xFF34D399),
        Color(0xFFC084FC),
        Color(0xFFFBBF24),
        Color(0xFF38BDF8)
    )
    val shapeNames = listOf("Prism", "Hex", "Diamond", "Orb", "Star")
    val frameNames = listOf("Clean", "Halo", "Facet", "Crown")

    fun hueColor(index: Int): Color = hues[index.coerceIn(0, hues.lastIndex)]
}

@Composable
fun CrystalAvatarBadge(
    config: FrostAvatarConfig,
    size: Dp = 64.dp,
    modifier: Modifier = Modifier
) {
    val accent = CrystalAvatarPalette.hueColor(config.hueIndex)
    val shapeLabel = CrystalAvatarPalette.shapeNames[config.shapeId.coerceIn(0, 4)]

    Box(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "Crystal Frost avatar, $shapeLabel emblem" },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val radius = this.size.minDimension / 2f

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(accent.copy(alpha = 0.45f), accent.copy(alpha = 0.10f)),
                    center = center,
                    radius = radius
                )
            )

            // Frame style
            when (config.frameId.coerceIn(0, 3)) {
                1 -> drawCircle(color = accent.copy(alpha = 0.85f), radius = radius * 0.92f, style = Stroke(width = 3.dp.toPx()))
                2 -> {
                    val hex = polygonPath(center, radius * 0.92f, 6, 0f)
                    drawPath(hex, color = Color.White.copy(alpha = 0.7f), style = Stroke(width = 2.dp.toPx()))
                }
                3 -> {
                    drawCircle(color = Color.White.copy(alpha = 0.85f), radius = radius * 0.94f, style = Stroke(width = 2.dp.toPx()))
                    drawCircle(color = accent, radius = radius * 0.80f, style = Stroke(width = 1.5.dp.toPx()))
                }
                else -> drawCircle(color = Color.White.copy(alpha = 0.45f), radius = radius * 0.94f, style = Stroke(width = 1.5.dp.toPx()))
            }

            // Inner emblem shape
            val innerR = radius * 0.48f
            when (config.shapeId.coerceIn(0, 4)) {
                0 -> drawPath(polygonPath(center, innerR, 3, -90f), color = Color.White)
                1 -> drawPath(polygonPath(center, innerR, 6, -30f), color = Color.White)
                2 -> drawPath(polygonPath(center, innerR, 4, 0f), color = Color.White)
                3 -> drawCircle(color = Color.White, radius = innerR * 0.75f)
                else -> drawPath(starPath(center, innerR, innerR * 0.46f, 5), color = Color.White)
            }
        }
    }
}

private fun polygonPath(center: Offset, radius: Float, sides: Int, startDeg: Float): Path {
    val path = Path()
    for (i in 0 until sides) {
        val rad = ((startDeg + i * (360f / sides)) * PI / 180.0).toFloat()
        val x = center.x + radius * cos(rad)
        val y = center.y + radius * sin(rad)
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}

private fun starPath(center: Offset, outerR: Float, innerR: Float, points: Int): Path {
    val path = Path()
    val step = 180f / points
    for (i in 0 until points * 2) {
        val r = if (i % 2 == 0) outerR else innerR
        val rad = ((-90f + i * step) * PI / 180.0).toFloat()
        val x = center.x + r * cos(rad)
        val y = center.y + r * sin(rad)
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}

@Composable
fun FrostTopBackBar(
    title: String,
    glassParams: GlassShaderParams,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        CrystalFrostFloatingPill(
            params = glassParams.copy(cornerRadiusDp = 999f, bevelWidthDp = 12f),
            modifier = Modifier
                .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .tactilePress(role = Role.Button, onClick = onBack)
                .semantics { contentDescription = "Back" }
        ) {
            Box(
                modifier = Modifier.size(48.dp),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Navigate back",
                    tint = Color.White
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        CrystalFrostFloatingPill(
            params = glassParams.copy(cornerRadiusDp = 999f, bevelWidthDp = 12f),
            modifier = Modifier.weight(1f, fill = false)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)
            )
        }
    }
}

@Composable
fun HonestPreviewBanner(
    title: String,
    detail: String,
    badgeLabel: String,
    glassParams: GlassShaderParams,
    modifier: Modifier = Modifier
) {
    CrystalFrostCard(params = glassParams, modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(FrostTokens.Space.md)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.CloudQueue, contentDescription = null, tint = FrostTokens.ColorRamp.AccentSky)
                Spacer(Modifier.width(FrostTokens.Space.sm))
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = FrostTokens.ColorRamp.TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(FrostTokens.Radius.pill))
                        .background(Color(0x2879C0FF))
                        .border(1.dp, Color(0x5579C0FF), CircleShape)
                        .padding(horizontal = FrostTokens.Space.sm, vertical = FrostTokens.Space.xs)
                ) {
                    Text(badgeLabel, style = MaterialTheme.typography.labelMedium, color = FrostTokens.ColorRamp.AccentSky)
                }
            }
            Spacer(Modifier.size(FrostTokens.Space.sm))
            Text(detail, style = MaterialTheme.typography.bodyMedium, color = FrostTokens.ColorRamp.TextSecondary)
        }
    }
}

@Composable
fun FrostMetricChip(
    label: String,
    value: String,
    accentColor: Color = Color(0xFFFF8BA7),
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0x24FFFFFF))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = Color(0xBFFFFFFF))
        Text(value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = accentColor)
    }
}
