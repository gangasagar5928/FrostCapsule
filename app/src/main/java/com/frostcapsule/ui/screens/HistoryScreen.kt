package com.frostcapsule.ui.screens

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LaptopMac
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.frostcapsule.data.model.SourceType
import com.frostcapsule.ui.HistorySubTab
import com.frostcapsule.ui.HistoryUiState
import com.frostcapsule.ui.glass.CrystalFrostCard
import com.frostcapsule.ui.glass.CrystalFrostFloatingPill
import com.frostcapsule.ui.glass.GlassShaderParams

@Composable
fun HistoryScreen(
    state: HistoryUiState,
    glassParams: GlassShaderParams,
    onQueryChange: (String) -> Unit,
    onSourceFilterChange: (SourceType?) -> Unit,
    onDeleteSession: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var subTab by remember { mutableStateOf(HistorySubTab.PLAY_LOG) }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 128.dp,
                bottom = 110.dp
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (subTab) {
                HistorySubTab.PLAY_LOG -> {
                    if (state.sessions.isEmpty()) {
                        item { EmptyHistoryCard(glassParams) }
                    } else {
                        items(state.sessions, key = { it.id }) { session ->
                            CrystalFrostCard(
                                params = glassParams.copy(cornerRadiusDp = 20f, bevelWidthDp = 12f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = if (session.sourceType == SourceType.KDE_CONNECT) {
                                            Icons.Rounded.LaptopMac
                                        } else {
                                            Icons.Rounded.PhoneAndroid
                                        },
                                        contentDescription = null,
                                        tint = if (session.sourceType == SourceType.KDE_CONNECT) {
                                            Color(0xFF79C0FF)
                                        } else {
                                            Color(0xFFFF8BA7)
                                        },
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = session.trackTitle,
                                            style = MaterialTheme.typography.titleMedium,
                                            color = Color.White,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${session.artistName.ifBlank { "Unknown" }} · ${formatDuration(session.listenedMs)} · ${if (session.countedAsPlay) "Play" else "Skip"}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = Color(0xCCFFFFFF),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(onClick = { onDeleteSession(session.id) }) {
                                        Icon(
                                            Icons.Rounded.DeleteOutline,
                                            contentDescription = "Delete entry",
                                            tint = Color(0x99FFFFFF)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                HistorySubTab.ALL_SONGS -> {
                    if (state.allSongs.isEmpty()) {
                        item { EmptyHistoryCard(glassParams) }
                    } else {
                        itemsIndexed(state.allSongs) { idx, song ->
                            CrystalFrostCard(
                                params = glassParams.copy(cornerRadiusDp = 20f, bevelWidthDp = 12f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("${idx + 1}", color = Color(0xFFFF8BA7), modifier = Modifier.width(28.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(song.trackTitle, color = Color.White, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                        Text(song.artistName.ifBlank { "Unknown" }, color = Color(0xB3FFFFFF), style = MaterialTheme.typography.labelMedium)
                                    }
                                    Text("${song.playCount}× · ${song.totalListenedMs / 60_000L}m", color = Color.White)
                                }
                            }
                        }
                    }
                }

                HistorySubTab.ALL_ARTISTS -> {
                    if (state.allArtists.isEmpty()) {
                        item { EmptyHistoryCard(glassParams) }
                    } else {
                        itemsIndexed(state.allArtists) { idx, artist ->
                            CrystalFrostCard(
                                params = glassParams.copy(cornerRadiusDp = 20f, bevelWidthDp = 12f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("${idx + 1}", color = Color(0xFFFF8BA7), modifier = Modifier.width(28.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(artist.artistName, color = Color.White, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                        Text("Top: ${artist.sampleTrack}", color = Color(0xB3FFFFFF), style = MaterialTheme.typography.labelMedium, maxLines = 1)
                                    }
                                    Text("${artist.playCount}× · ${artist.totalListenedMs / 60_000L}m", color = Color.White)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Floating Crystal Frost search bar + filters bending live scrolling list underneath
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            CrystalFrostFloatingPill(
                params = glassParams.copy(cornerRadiusDp = 999f, bevelWidthDp = 16f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = Color.White)
                    Spacer(Modifier.width(10.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (state.query.isEmpty()) {
                            Text("Search songs or artists...", color = Color(0xB3FFFFFF))
                        }
                        BasicTextField(
                            value = state.query,
                            onValueChange = onQueryChange,
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = Color.White),
                            cursorBrush = SolidColor(Color(0xFFFF6B8B)),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    HistorySubTab.entries.forEach { tab ->
                        FilterPill(
                            label = tab.label,
                            selected = subTab == tab,
                            onClick = { subTab = tab }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterPill(
                        label = "All",
                        selected = state.sourceFilter == null,
                        onClick = { onSourceFilterChange(null) }
                    )
                    FilterPill(
                        label = "KDE",
                        selected = state.sourceFilter == SourceType.KDE_CONNECT,
                        onClick = { onSourceFilterChange(SourceType.KDE_CONNECT) }
                    )
                }
            }
        }
    }
}

@Composable
private fun FilterPill(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) Color(0x55FF5E7E) else Color(0x28FFFFFF))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = Color.White,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
        )
    }
}

@Composable
private fun EmptyHistoryCard(glassParams: GlassShaderParams) {
    CrystalFrostCard(params = glassParams, modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "No matching tracks found.",
            style = MaterialTheme.typography.bodyMedium,
            color = Color(0xCCFFFFFF),
            modifier = Modifier.padding(18.dp)
        )
    }
}

private fun formatDuration(ms: Long): String {
    val sec = (ms / 1_000L).coerceAtLeast(0L)
    val m = sec / 60L
    val s = sec % 60L
    return "${m}m ${s}s"
}
