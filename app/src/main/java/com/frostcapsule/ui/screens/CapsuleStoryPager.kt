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
import com.frostcapsule.ui.glass.CrystalFrostCard
import com.frostcapsule.ui.glass.GlassShaderParams
import kotlin.math.roundToInt

@Composable
fun CapsuleStoryPager(
    state: CapsuleUiState,
    glassParams: GlassShaderParams,
    modifier: Modifier = Modifier
) {
    val pagerState = rememberPagerState(pageCount = { 5 })

    Column(modifier = modifier.fillMaxWidth()) {
        HorizontalPager(
            state = pagerState,
            pageSpacing = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .height(258.dp)
        ) { page ->
            CrystalFrostCard(
                params = glassParams,
                modifier = Modifier.fillMaxSize()
            ) {
                when (page) {
                    0 -> PulseStoryPage(state)
                    1 -> TopSongsStoryPage(state)
                    2 -> TopArtistsStoryPage(state)
                    3 -> CrossDeviceStoryPage(state)
                    else -> ListeningClockStoryPage(state)
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center
        ) {
            repeat(5) { idx ->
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
        Icon(icon, contentDescription = null, tint = Color(0xFFFF8BA7), modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium, color = Color.White)
            Text(subtitle, style = MaterialTheme.typography.labelMedium, color = Color(0xB3FFFFFF))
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
        StoryHeader(Icons.Rounded.AutoAwesome, "Listening Pulse", "${state.timeframe.label} Sound Capsule")
        Column {
            Text(
                text = "${state.totalMinutes} min",
                style = MaterialTheme.typography.displayLarge,
                color = Color.White
            )
            Text(
                text = "${state.totalPlays} full plays · ${state.uniqueTracks} tracks · ${state.uniqueArtists} artists",
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFEBD9DF)
            )
        }
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            StatPill("Streak", "${state.currentStreakDays} days")
            StatPill("Peak Hour", state.peakHour?.let { formatHour(it) } ?: "--")
        }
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
            EmptyStoryPrompt("Play a track on phone or KDE Connect to fill your Top Songs.")
        } else {
            state.topSongs.take(5).forEachIndexed { idx, song ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "${idx + 1}",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFFF8BA7),
                        modifier = Modifier.width(18.dp)
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            song.trackTitle,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            song.artistName.ifBlank { "Unknown Artist" },
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xB3FFFFFF),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (song.primarySource == SourceType.KDE_CONNECT) {
                        Icon(
                            Icons.Rounded.LaptopMac,
                            contentDescription = "Laptop",
                            tint = Color(0xFF79C0FF),
                            modifier = Modifier
                                .padding(end = 6.dp)
                                .size(14.dp)
                        )
                    }
                    Text(
                        "×${song.playCount} · ${song.totalListenedMs / 60_000L}m",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White
                    )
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
            EmptyStoryPrompt("Your top artists will rank here automatically.")
        } else {
            val totalMs = state.topArtists.sumOf { it.totalListenedMs }.coerceAtLeast(1L)
            state.topArtists.take(5).forEachIndexed { idx, artist ->
                val share = ((artist.totalListenedMs * 100f) / totalMs).roundToInt()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "${idx + 1}",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFFF8BA7),
                        modifier = Modifier.width(18.dp)
                    )
                    Text(
                        artist.artistName,
                        style = MaterialTheme.typography.bodyMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        "${artist.totalListenedMs / 60_000L}m · $share%",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White
                    )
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
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.PhoneAndroid, null, tint = Color(0xFFFF8BA7), modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Phone", color = Color(0xD9FFFFFF), style = MaterialTheme.typography.labelMedium)
                }
                Text("${state.phoneMinutes} min", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                Text("${state.phoneSharePercent.roundToInt()}%", color = Color(0xFFFF8BA7))
            }
            Column(horizontalAlignment = Alignment.End) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.LaptopMac, null, tint = Color(0xFF79C0FF), modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Laptop · KDE", color = Color(0xD9FFFFFF), style = MaterialTheme.typography.labelMedium)
                }
                Text("${state.kdeMinutes} min", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                Text("${state.kdeSharePercent.roundToInt()}%", color = Color(0xFF79C0FF))
            }
        }
        val topLaptopSong = state.topSongs.firstOrNull { it.primarySource == SourceType.KDE_CONNECT }
        Text(
            text = if (topLaptopSong != null) {
                "Top Laptop Track: ${topLaptopSong.trackTitle} (${topLaptopSong.playCount} plays)"
            } else {
                "Play music on your laptop with KDE Connect connected to track it here."
            },
            style = MaterialTheme.typography.bodyMedium,
            color = Color(0xE0FFFFFF),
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
            "Listening Clock",
            state.peakHour?.let { "Peak hour: ${formatHour(it)}" } ?: "No peak hour yet"
        )
        val maxVal = (state.hourlyMinutes.maxOrNull() ?: 1L).coerceAtLeast(1L)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(110.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            state.hourlyMinutes.forEachIndexed { hour, mins ->
                val ratio = (mins.toFloat() / maxVal.toFloat()).coerceIn(0.06f, 1f)
                val isPeak = hour == state.peakHour
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height((100f * ratio).dp)
                        .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                        .background(
                            if (isPeak) Color(0xFFFF6B8B)
                            else if (mins > 0) Color(0x99FFFFFF)
                            else Color(0x22FFFFFF)
                        )
                )
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text("12 AM", style = MaterialTheme.typography.labelMedium, color = Color(0x99FFFFFF))
            Text("6 AM", style = MaterialTheme.typography.labelMedium, color = Color(0x99FFFFFF))
            Text("12 PM", style = MaterialTheme.typography.labelMedium, color = Color(0x99FFFFFF))
            Text("6 PM", style = MaterialTheme.typography.labelMedium, color = Color(0x99FFFFFF))
        }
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
        Text("$label: ", style = MaterialTheme.typography.labelMedium, color = Color(0xB3FFFFFF))
        Text(value, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, color = Color.White)
    }
}

@Composable
private fun EmptyStoryPrompt(msg: String) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(msg, style = MaterialTheme.typography.bodyMedium, color = Color(0xCCFFFFFF))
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
