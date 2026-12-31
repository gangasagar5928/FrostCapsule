package com.frostcapsule.ui.screens.capsule

import android.os.SystemClock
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.LaptopMac
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.frostcapsule.data.model.SourceType
import com.frostcapsule.tracking.ActiveTrackSnapshot
import com.frostcapsule.ui.components.LiveSpectrumPreviewCanvas
import com.frostcapsule.ui.glass.CrystalFrostCard
import com.frostcapsule.ui.glass.GlassShaderParams
import kotlinx.coroutines.delay

@Composable
fun LiveNowPlayingScreen(
    activeTrack: ActiveTrackSnapshot?,
    glassParams: GlassShaderParams,
    modifier: Modifier = Modifier
) {
    var liveElapsedMs by remember(activeTrack) { mutableLongStateOf(0L) }

    // UI-only tick while screen is active on screen; background listener never polls
    LaunchedEffect(activeTrack) {
        if (activeTrack == null) {
            liveElapsedMs = 0L
            return@LaunchedEffect
        }
        while (true) {
            val currentSegment = if (activeTrack.isPlaying) {
                (SystemClock.elapsedRealtime() - activeTrack.startedAtElapsedMs).coerceAtLeast(0L)
            } else {
                0L
            }
            liveElapsedMs = activeTrack.accumulatedBeforeCurrentPlayMs + currentSegment
            delay(1_000L)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .padding(horizontal = 20.dp, vertical = 90.dp),
        contentAlignment = Alignment.Center
    ) {
        CrystalFrostCard(params = glassParams, modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (activeTrack == null) {
                    Icon(Icons.Rounded.GraphicEq, null, tint = Color(0x99FFFFFF), modifier = Modifier.size(54.dp))
                    Text("Nothing Playing Right Now", style = MaterialTheme.typography.headlineMedium, color = Color.White)
                    Text(
                        "Play music on your phone or laptop (KDE Connect) to watch live Crystal Frost tracking.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFD9C5CC)
                    )
                } else {
                    val isKde = activeTrack.sourceType == SourceType.KDE_CONNECT
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(if (isKde) Color(0x3379C0FF) else Color(0x33FF5E7E)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (isKde) Icons.Rounded.LaptopMac else Icons.Rounded.PhoneAndroid,
                            contentDescription = null,
                            tint = if (isKde) Color(0xFF79C0FF) else Color(0xFFFF8BA7),
                            modifier = Modifier.size(34.dp)
                        )
                    }
                    Text(
                        if (activeTrack.isPlaying) {
                            if (isKde) "LIVE · LAPTOP VIA KDE CONNECT" else "LIVE · PHONE PLAYBACK"
                        } else {
                            "PAUSED"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (activeTrack.isPlaying) Color(0xFF4ADE80) else Color(0xFFFBBF24)
                    )
                    Text(activeTrack.trackTitle, style = MaterialTheme.typography.headlineMedium, color = Color.White)
                    Text(
                        activeTrack.artistName.ifBlank { activeTrack.packageName },
                        style = MaterialTheme.typography.titleMedium,
                        color = Color(0xFFEBD9DF)
                    )
                    if (activeTrack.isPlaying) {
                        LiveSpectrumPreviewCanvas(
                            modifier = Modifier.fillMaxWidth().height(42.dp),
                            accentColor = if (isKde) Color(0xFF79C0FF) else Color(0xFFFF5E7E)
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        Text("Tracked: ${formatMmSs(liveElapsedMs)}", color = Color.White)
                        if (activeTrack.durationMs > 0L) {
                            Text("Length: ${formatMmSs(activeTrack.durationMs)}", color = Color(0xB3FFFFFF))
                        }
                    }
                }
            }
        }
    }
}

private fun formatMmSs(ms: Long): String {
    val totalSec = (ms / 1_000L).coerceAtLeast(0L)
    val m = totalSec / 60L
    val s = totalSec % 60L
    return "%d:%02d".format(m, s)
}
