package com.frostcapsule.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ShowChart
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LaptopMac
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.frostcapsule.data.model.SourceType
import com.frostcapsule.ui.CapsuleUiState
import com.frostcapsule.ui.components.HourlyRhythmWaveChart
import com.frostcapsule.ui.components.ListeningTrendLineChart
import com.frostcapsule.ui.components.SourceSplitDonutChart
import com.frostcapsule.ui.components.WeekdayBarsChart
import com.frostcapsule.ui.glass.CrystalFrostCard
import com.frostcapsule.ui.glass.GlassShaderParams
import com.frostcapsule.ui.theme.FrostTokens
import kotlin.math.roundToInt

@Composable
fun CapsuleStoryPager(
    state: CapsuleUiState,
    glassParams: GlassShaderParams,
    modifier: Modifier = Modifier
) {
    val pagerState = rememberPagerState(pageCount = { 6 })

    Column(modifier = modifier.fillMaxWidth()) {
        HorizontalPager(
            state = pagerState,
            pageSpacing = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(276.dp)
        ) { page ->
            CrystalFrostCard(
                params = glassParams,
                modifier = Modifier.fillMaxSize()
            ) {
                when (page) {
                    0 -> PulseStoryPage(state)
                    1 -> TrendStoryPage(state)
                    2 -> TopSongsStoryPage(state)
                    3 -> TopArtistsStoryPage(state)
                    4 -> CrossDeviceStoryPage(state)
                    else -> ListeningClockStoryPage(state)
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center
        ) {
            repeat(6) { idx ->
                val selected = pagerState.currentPage == idx
                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .size(if (selected) 18.dp else 6.dp, 6.dp)
                        .clip(CircleShape)
                        .background(if (selected) Color.White else Color(0x55FFFFFF))
                )
            }
        }
    }
}

@Composable
private fun StoryHeader(icon: ImageVector, title: String, subtitle: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, tint = FrostTokens.ColorRamp.AccentRoseSoft, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium, color = FrostTokens.ColorRamp.TextPrimary)
            Text(subtitle, style = MaterialTheme.typography.labelMedium, color = FrostTokens.ColorRamp.TextMuted)
        }
    }
}

@Composable
private fun PulseStoryPage(state: CapsuleUiState) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(18.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        StoryHeader(Icons.Rounded.AutoAwesome, "Weekly Rhythm", state.listeningMood.label)
        WeekdayBarsChart(weekdays = state.weekdayMomentum)
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            StatPill("Streak", "${state.currentStreakDays}d")
            StatPill("Peak", state.peakHour?.let { formatHour(it) } ?: "--")
            StatPill("Plays", "${state.totalPlays}")
        }
    }
}

@Composable
private fun TrendStoryPage(state: CapsuleUiState) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(18.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        StoryHeader(Icons.AutoMirrored.Rounded.ShowChart, "7-Day Trajectory", "Tap any day to inspect")
        ListeningTrendLineChart(points = state.dailyTrend14.takeLast(7))
    }
}

@Composable
private fun TopSongsStoryPage(state: CapsuleUiState) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(18.dp)
    ) {
        StoryHeader(Icons.Rounded.GraphicEq, "Top Songs", "Most played in ${state.timeframe.label}")
        Spacer(Modifier.height(10.dp))
        if (state.topSongs.isEmpty()) {
            EmptyStoryPrompt("Play a track on phone or KDE Connect to rank your Top Songs.")
        } else {
            val maxMs = state.topSongs.first().totalListenedMs.coerceAtLeast(1L)
            state.topSongs.take(5).forEachIndexed { idx, song ->
                val barFrac = (song.totalListenedMs.toFloat() / maxMs.toFloat()).coerceIn(0.08f, 1f)
                Column(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("${idx + 1}", style = MaterialTheme.typography.labelMedium, color = FrostTokens.ColorRamp.AccentRoseSoft, modifier = Modifier.width(18.dp))
                        Text(
                            song.trackTitle,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = FrostTokens.ColorRamp.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (song.primarySource == SourceType.KDE_CONNECT) {
                            Icon(Icons.Rounded.LaptopMac, "Laptop", tint = FrostTokens.ColorRamp.AccentSky, modifier = Modifier.padding(end = 6.dp).size(13.dp))
                        }
                        Text("×${song.playCount} · ${song.totalListenedMs / 60_000L}m", style = MaterialTheme.typography.labelMedium, color = FrostTokens.ColorRamp.TextPrimary)
                    }
                    Spacer(Modifier.height(2.dp))
                    Box(modifier = Modifier.padding(start = 18.dp).fillMaxWidth().height(3.dp).clip(CircleShape).background(Color(0x20FFFFFF))) {
                        Box(modifier = Modifier.fillMaxWidth(barFrac).height(3.dp).background(FrostTokens.ColorRamp.AccentRose))
                    }
                }
            }
        }
    }
}

@Composable
private fun TopArtistsStoryPage(state: CapsuleUiState) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(18.dp)
    ) {
        StoryHeader(Icons.Rounded.Person, "Top Artists", "Who owned your ${state.timeframe.label}")
        Spacer(Modifier.height(10.dp))
        if (state.topArtists.isEmpty()) {
            EmptyStoryPrompt("Your top artists and share bars appear automatically.")
        } else {
            val totalMs = state.topArtists.sumOf { it.totalListenedMs }.coerceAtLeast(1L)
            state.topArtists.take(5).forEachIndexed { idx, artist ->
                val share = ((artist.totalListenedMs * 100f) / totalMs).roundToInt()
                val frac = (artist.totalListenedMs.toFloat() / totalMs.toFloat()).coerceIn(0.06f, 1f)
                Column(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("${idx + 1}", style = MaterialTheme.typography.labelMedium, color = FrostTokens.ColorRamp.AccentRoseSoft, modifier = Modifier.width(18.dp))
                        Text(
                            artist.artistName,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Medium,
                            color = FrostTokens.ColorRamp.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Text("${artist.totalListenedMs / 60_000L}m · $share%", style = MaterialTheme.typography.labelMedium, color = FrostTokens.ColorRamp.TextPrimary)
                    }
                    Spacer(Modifier.height(2.dp))
                    Box(modifier = Modifier.padding(start = 18.dp).fillMaxWidth().height(3.dp).clip(CircleShape).background(Color(0x20FFFFFF))) {
                        Box(modifier = Modifier.fillMaxWidth(frac).height(3.dp).background(FrostTokens.ColorRamp.AccentSky))
                    }
                }
            }
        }
    }
}

@Composable
private fun CrossDeviceStoryPage(state: CapsuleUiState) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(18.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        StoryHeader(Icons.Rounded.LaptopMac, "Phone vs Laptop", "KDE Connect cross-device mix")
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            SourceSplitDonutChart(
                phoneMinutes = state.phoneMinutes,
                kdeMinutes = state.kdeMinutes,
                size = 104.dp
            )
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.PhoneAndroid, null, tint = FrostTokens.ColorRamp.AccentRose, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Phone: ${state.phoneMinutes}m (${state.phoneSharePercent.roundToInt()}%)", style = MaterialTheme.typography.bodyMedium, color = FrostTokens.ColorRamp.TextPrimary)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.LaptopMac, null, tint = FrostTokens.ColorRamp.AccentSky, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Laptop: ${state.kdeMinutes}m (${state.kdeSharePercent.roundToInt()}%)", style = MaterialTheme.typography.bodyMedium, color = FrostTokens.ColorRamp.TextPrimary)
                }
            }
        }
        val topLaptopSong = state.topSongs.firstOrNull { it.primarySource == SourceType.KDE_CONNECT }
        Text(
            text = if (topLaptopSong != null) {
                "Top Laptop Track: ${topLaptopSong.trackTitle} (${topLaptopSong.playCount} plays)"
            } else {
                "Play music on your laptop with KDE Connect connected to track it here."
            },
            style = MaterialTheme.typography.labelMedium,
            color = FrostTokens.ColorRamp.TextSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun ListeningClockStoryPage(state: CapsuleUiState) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(18.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        StoryHeader(
            Icons.Rounded.Schedule,
            "24h Listening Clock",
            state.peakHour?.let { "Peak hour: ${formatHour(it)}" } ?: "Tap any hour bar"
        )
        HourlyRhythmWaveChart(
            hourlyMinutes = state.hourlyMinutes,
            peakHour = state.peakHour
        )
    }
}

@Composable
private fun StatPill(label: String, value: String) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(Color(0x24FFFFFF))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text("$label: ", style = MaterialTheme.typography.labelMedium, color = FrostTokens.ColorRamp.TextMuted)
        Text(value, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = FrostTokens.ColorRamp.TextPrimary)
    }
}

@Composable
private fun EmptyStoryPrompt(msg: String) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(msg, style = MaterialTheme.typography.bodyMedium, color = FrostTokens.ColorRamp.TextSecondary)
    }
}

fun formatHour(hour: Int): String {
    val h = ((hour % 24) + 24) % 24
    return when {
        h == 0 -> "12 AM"
        h < 12 -> "$h AM"
        h == 12 -> "12 PM"
        else -> "${h - 12} PM"
    }
}
