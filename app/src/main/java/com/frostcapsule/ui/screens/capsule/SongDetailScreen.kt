package com.frostcapsule.ui.screens.capsule

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.frostcapsule.data.model.ListeningSessionEntity
import com.frostcapsule.data.model.SourceType
import com.frostcapsule.ui.components.FrostMetricChip
import com.frostcapsule.ui.glass.CrystalFrostCard
import com.frostcapsule.ui.glass.GlassShaderParams
import com.frostcapsule.ui.screens.formatHour

@Composable
fun SongDetailScreen(
    normalizedTitle: String,
    normalizedArtist: String,
    allSessions: List<ListeningSessionEntity>,
    glassParams: GlassShaderParams,
    onOpenArtist: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val stats = remember(normalizedTitle, normalizedArtist, allSessions) {
        SongArtistStatsAggregator.buildSongDetail(normalizedTitle, normalizedArtist, allSessions)
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 80.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            CrystalFrostCard(params = glassParams, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stats.trackTitle, style = MaterialTheme.typography.headlineMedium, color = Color.White)
                    Text(
                        text = stats.artistName.ifBlank { "Unknown Artist" },
                        style = MaterialTheme.typography.titleMedium,
                        color = Color(0xFFFF8BA7),
                        modifier = Modifier.clickable(enabled = normalizedArtist.isNotBlank()) {
                            onOpenArtist(normalizedArtist)
                        }
                    )
                    if (stats.albumName.isNotBlank()) {
                        Text("Album: ${stats.albumName}", style = MaterialTheme.typography.bodyMedium, color = Color(0xCCFFFFFF))
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        FrostMetricChip("Plays", "${stats.playCount}", Color(0xFFFF8BA7), Modifier.weight(1f))
                        FrostMetricChip("Minutes", "${stats.totalListenedMs / 60_000L}m", Color.White, Modifier.weight(1f))
                        FrostMetricChip("Skips", "${stats.skipCount}", Color(0xFFD9C5CC), Modifier.weight(1f))
                    }
                }
            }
        }

        item {
            CrystalFrostCard(params = glassParams, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Cross-Device Listening", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Phone: ${stats.phoneMs / 60_000L}m", color = Color(0xFFFF8BA7))
                        Text("Laptop · KDE Connect: ${stats.kdeMs / 60_000L}m", color = Color(0xFF79C0FF))
                    }
                    val maxHour = (stats.hourlyPlays.maxOrNull() ?: 1).coerceAtLeast(1)
                    Row(
                        modifier = Modifier.fillMaxWidth().height(64.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        stats.hourlyPlays.forEach { count ->
                            val frac = (count.toFloat() / maxHour).coerceIn(0.08f, 1f)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height((58f * frac).dp)
                                    .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                                    .background(if (count > 0) Color(0xFFFF6B8B) else Color(0x22FFFFFF))
                            )
                        }
                    }
                    val peak = stats.hourlyPlays.indices.maxByOrNull { stats.hourlyPlays[it] }
                    if (peak != null && stats.hourlyPlays[peak] > 0) {
                        Text("Most played around ${formatHour(peak)}", style = MaterialTheme.typography.labelMedium, color = Color(0xCCFFFFFF))
                    }
                }
            }
        }

        item {
            Text("Recent Plays (${stats.recentSessions.size})", style = MaterialTheme.typography.titleMedium, color = Color.White)
        }

        items(stats.recentSessions, key = { it.id }) { row ->
            CrystalFrostCard(
                params = glassParams.copy(cornerRadiusDp = 18f, bevelWidthDp = 10f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        "${row.dayKey} · ${formatHour(row.hourOfDay)}",
                        color = Color.White,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        "${row.listenedMs / 1_000L}s · ${if (row.sourceType == SourceType.KDE_CONNECT) "KDE" else "Phone"} · ${if (row.countedAsPlay) "Play" else "Skip"}",
                        color = if (row.countedAsPlay) Color(0xFF4ADE80) else Color(0xB3FFFFFF),
                        fontWeight = FontWeight.Medium,
                        style = MaterialTheme.typography.labelMedium
                    )
                }
            }
        }
    }
}
