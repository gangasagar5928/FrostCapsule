package com.frostcapsule.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.frostcapsule.ui.motion.FrostMotion
import com.frostcapsule.ui.motion.LocalReducedMotion
import com.frostcapsule.ui.screens.formatHour
import com.frostcapsule.ui.theme.FrostTokens
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun ListeningTrendLineChart(
    points: List<DailyTrendPoint>,
    modifier: Modifier = Modifier
) {
    if (points.isEmpty()) return
    var selectedIdx by remember(points.size) { mutableIntStateOf(points.lastIndex) }
    val safeIdx = selectedIdx.coerceIn(0, points.lastIndex)
    val selected = points[safeIdx]
    val maxMinutes = (points.maxOfOrNull { it.totalMinutes } ?: 0L).coerceAtLeast(1L)
    val hasAnyActivity = points.any { it.totalMinutes > 0L || it.plays > 0 }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .semantics { contentDescription = "Daily listening minutes trend graph" },
        verticalArrangement = Arrangement.spacedBy(FrostTokens.Space.sm)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${selected.shortLabel} · ${selected.totalMinutes} min · ${selected.plays} plays",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Medium,
                color = FrostTokens.ColorRamp.TextPrimary
            )
            if (!hasAnyActivity) {
                Text(
                    text = "Tap points once plays arrive",
                    style = MaterialTheme.typography.labelMedium,
                    color = FrostTokens.ColorRamp.TextMuted
                )
            }
        }

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(128.dp)
                .pointerInput(points) {
                    detectTapGestures { offset ->
                        if (points.size > 1 && size.width > 0) {
                            val step = size.width.toFloat() / (points.size - 1)
                            val idx = (offset.x / step).roundToInt().coerceIn(0, points.lastIndex)
                            selectedIdx = idx
                        }
                    }
                }
        ) {
            val w = size.width
            val h = size.height
            val padTop = 10.dp.toPx()
            val padBottom = 14.dp.toPx()
            val chartH = (h - padTop - padBottom).coerceAtLeast(1f)

            // Quiet 4-step horizontal grid
            for (g in 0..3) {
                val y = padTop + chartH * (g / 3f)
                drawLine(
                    color = FrostTokens.ColorRamp.Hairline,
                    start = Offset(0f, y),
                    end = Offset(w, y),
                    strokeWidth = 1.dp.toPx()
                )
            }

            val coords = points.mapIndexed { index, pt ->
                val x = if (points.size == 1) w / 2f else w * (index.toFloat() / (points.size - 1))
                val frac = if (hasAnyActivity) (pt.totalMinutes.toFloat() / maxMinutes.toFloat()).coerceIn(0f, 1f) else 0f
                val y = padTop + chartH * (1f - frac)
                Offset(x, y)
            }

            if (coords.size >= 2) {
                val linePath = Path().apply {
                    moveTo(coords[0].x, coords[0].y)
                    for (i in 0 until coords.lastIndex) {
                        val p0 = coords[i]
                        val p1 = coords[i + 1]
                        val cx = (p0.x + p1.x) / 2f
                        cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
                    }
                }
                val areaPath = Path().apply {
                    addPath(linePath)
                    lineTo(coords.last().x, padTop + chartH)
                    lineTo(coords.first().x, padTop + chartH)
                    close()
                }
                drawPath(
                    path = areaPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            FrostTokens.ColorRamp.AccentRose.copy(alpha = 0.36f),
                            FrostTokens.ColorRamp.AccentRose.copy(alpha = 0.02f)
                        ),
                        startY = padTop,
                        endY = padTop + chartH
                    )
                )
                drawPath(
                    path = linePath,
                    color = FrostTokens.ColorRamp.AccentRose,
                    style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                )
            }

            coords.forEachIndexed { idx, pt ->
                val isSel = idx == safeIdx
                drawCircle(
                    color = if (isSel) Color.White else FrostTokens.ColorRamp.AccentRose,
                    radius = if (isSel) 5.5.dp.toPx() else 3.dp.toPx(),
                    center = pt
                )
                if (isSel) {
                    drawCircle(
                        color = FrostTokens.ColorRamp.AccentRose.copy(alpha = 0.45f),
                        radius = 9.dp.toPx(),
                        center = pt
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(points.first().shortLabel, style = MaterialTheme.typography.labelMedium, color = FrostTokens.ColorRamp.TextMuted)
            if (points.size >= 3) {
                Text(points[points.size / 2].shortLabel, style = MaterialTheme.typography.labelMedium, color = FrostTokens.ColorRamp.TextMuted)
            }
            Text(points.last().shortLabel, style = MaterialTheme.typography.labelMedium, color = FrostTokens.ColorRamp.TextMuted)
        }
    }
}

@Composable
fun SourceSplitDonutChart(
    phoneMinutes: Long,
    kdeMinutes: Long,
    size: Dp = 96.dp,
    modifier: Modifier = Modifier
) {
    val total = phoneMinutes + kdeMinutes
    val targetPhoneSweep = if (total > 0L) (phoneMinutes.toFloat() / total.toFloat()) * 360f else 0f
    val phoneSweep by animateFloatAsState(
        targetValue = targetPhoneSweep,
        animationSpec = FrostMotion.SnappySpring,
        label = "donut_phone"
    )

    Box(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "Phone $phoneMinutes min, Laptop KDE Connect $kdeMinutes min" },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = 10.dp.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
            val topLeft = Offset(inset, inset)

            // Base track
            drawArc(
                color = Color(0x28FFFFFF),
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round)
            )

            if (total > 0L) {
                if (phoneSweep > 1f) {
                    drawArc(
                        color = FrostTokens.ColorRamp.AccentRose,
                        startAngle = -90f,
                        sweepAngle = phoneSweep.coerceAtMost(359f),
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                }
                val kdeSweep = (360f - phoneSweep).coerceAtLeast(0f)
                if (kdeSweep > 1f) {
                    drawArc(
                        color = FrostTokens.ColorRamp.AccentSky,
                        startAngle = -90f + phoneSweep,
                        sweepAngle = kdeSweep.coerceAtMost(359f),
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokePx, cap = StrokeCap.Round)
                    )
                }
            }
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "${total}m",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = FrostTokens.ColorRamp.TextPrimary
            )
            Text(
                text = "total",
                style = MaterialTheme.typography.labelMedium,
                color = FrostTokens.ColorRamp.TextMuted
            )
        }
    }
}

@Composable
fun HourlyRhythmWaveChart(
    hourlyMinutes: List<Long>,
    peakHour: Int?,
    modifier: Modifier = Modifier
) {
    var selectedHour by remember(peakHour) { mutableIntStateOf(peakHour ?: 12) }
    val safeHours = if (hourlyMinutes.size == 24) hourlyMinutes else List(24) { 0L }
    val maxVal = (safeHours.maxOrNull() ?: 0L).coerceAtLeast(1L)
    val selectedMin = safeHours[selectedHour.coerceIn(0, 23)]

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(FrostTokens.Space.sm)
    ) {
        Text(
            text = "${formatHour(selectedHour)} · $selectedMin min",
            style = MaterialTheme.typography.labelMedium,
            color = FrostTokens.ColorRamp.TextPrimary
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            safeHours.forEachIndexed { hour, mins ->
                val frac = (mins.toFloat() / maxVal.toFloat()).coerceIn(0.08f, 1f)
                val isSelected = hour == selectedHour
                val isPeak = hour == peakHour && mins > 0L
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height((84f * frac).dp)
                        .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                        .background(
                            when {
                                isSelected -> Color.White
                                isPeak -> FrostTokens.ColorRamp.AccentRose
                                mins > 0L -> Color(0x99FFFFFF)
                                else -> Color(0x22FFFFFF)
                            }
                        )
                        .clickable { selectedHour = hour }
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("12a", style = MaterialTheme.typography.labelMedium, color = FrostTokens.ColorRamp.TextMuted)
            Text("6a", style = MaterialTheme.typography.labelMedium, color = FrostTokens.ColorRamp.TextMuted)
            Text("12p", style = MaterialTheme.typography.labelMedium, color = FrostTokens.ColorRamp.TextMuted)
            Text("6p", style = MaterialTheme.typography.labelMedium, color = FrostTokens.ColorRamp.TextMuted)
        }
    }
}

@Composable
fun WeekdayBarsChart(
    weekdays: List<WeekdayMomentumPoint>,
    modifier: Modifier = Modifier
) {
    if (weekdays.isEmpty()) return
    val maxMin = (weekdays.maxOfOrNull { it.totalMinutes } ?: 0L).coerceAtLeast(1L)
    val bestDay = weekdays.maxByOrNull { it.totalMinutes }?.takeIf { it.totalMinutes > 0L }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(92.dp),
        horizontalArrangement = Arrangement.spacedBy(FrostTokens.Space.sm),
        verticalAlignment = Alignment.Bottom
    ) {
        weekdays.forEach { day ->
            val frac = (day.totalMinutes.toFloat() / maxMin.toFloat()).coerceIn(0.10f, 1f)
            val isBest = day == bestDay
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height((62f * frac).dp)
                        .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp))
                        .background(
                            if (isBest) FrostTokens.ColorRamp.AccentRose
                            else if (day.totalMinutes > 0L) Color(0x88FFFFFF)
                            else Color(0x22FFFFFF)
                        )
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = day.shortLabel.take(3),
                    style = MaterialTheme.typography.labelMedium,
                    color = if (isBest) FrostTokens.ColorRamp.TextPrimary else FrostTokens.ColorRamp.TextMuted
                )
            }
        }
    }
}

@Composable
fun LiveSpectrumPreviewCanvas(
    modifier: Modifier = Modifier,
    barCount: Int = 28,
    accentColor: Color = FrostTokens.ColorRamp.AccentRose
) {
    val reducedMotion = LocalReducedMotion.current
    val phase = if (reducedMotion) {
        0f
    } else {
        val transition = rememberInfiniteTransition(label = "spectrum")
        val anim by transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 3_600, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "spectrum_phase"
        )
        anim
    }

    Canvas(modifier = modifier) {
        val count = barCount.coerceAtLeast(8)
        val totalW = size.width
        val gap = 3.dp.toPx()
        val barW = ((totalW - gap * (count - 1)) / count).coerceAtLeast(2f)
        val maxH = size.height

        for (i in 0 until count) {
            val t = i.toFloat() / (count - 1)
            val envelope = 1f - abs(t - 0.5f) * 1.15f
            val wave = 0.5f + 0.5f * sin(phase + i * 0.55f)
            val barH = (maxH * (0.18f + 0.78f * envelope * wave)).coerceIn(4f, maxH)
            val x = i * (barW + gap)
            val y = (maxH - barH) / 2f
            drawRoundRect(
                brush = Brush.verticalGradient(
                    colors = listOf(Color.White.copy(alpha = 0.9f), accentColor.copy(alpha = 0.85f)),
                    startY = y,
                    endY = y + barH
                ),
                topLeft = Offset(x, y),
                size = Size(barW, barH),
                cornerRadius = CornerRadius(barW / 2f, barW / 2f)
            )
        }
    }
}
