package com.frostcapsule.ui.screens.account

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.frostcapsule.OnlineEcosystemConfig
import com.frostcapsule.data.model.BackdropTheme
import com.frostcapsule.ui.components.HonestPreviewBanner
import com.frostcapsule.ui.glass.CrystalFrostCard
import com.frostcapsule.ui.glass.GlassShaderParams
import com.frostcapsule.ui.glass.ThemePresetRepository

private data class RoadmapStorePreset(
    val title: String,
    val description: String,
    val targetPrice: String,
    val colors: List<Color>
)

@Composable
fun FrostStoreScreen(
    activeTheme: BackdropTheme,
    onlineConfig: OnlineEcosystemConfig,
    glassParams: GlassShaderParams,
    onSelectBuiltInTheme: (BackdropTheme) -> Unit,
    modifier: Modifier = Modifier
) {
    val builtIns = ThemePresetRepository.builtInPresets()
    val storeCatalog = listOf(
        RoadmapStorePreset("Solaris Ember", "High-dispersion amber prism wave", "₹29", listOf(Color(0xFF7C2D12), Color(0xFFF59E0B))),
        RoadmapStorePreset("Kyoto Neon Glass", "Dual-tone cyan & magenta rim", "₹79", listOf(Color(0xFF831843), Color(0xFF06B6D4))),
        RoadmapStorePreset("Glacier Quartz", "Ultra-clear arctic silver refraction", "₹149", listOf(Color(0xFF0F172A), Color(0xFF93C5FD)))
    )

    LazyColumn(
        modifier = modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 80.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Built-In Crystal Themes (Free)", style = MaterialTheme.typography.titleMedium, color = Color.White)
        }

        items(builtIns) { preset ->
            val theme = BackdropTheme.fromId(preset.id)
            val isActive = theme == activeTheme
            CrystalFrostCard(
                params = glassParams.copy(cornerRadiusDp = 20f, bevelWidthDp = 12f),
                modifier = Modifier.fillMaxWidth().clickable { onSelectBuiltInTheme(theme) }
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.size(34.dp).clip(CircleShape).background(preset.paletteStops[2]))
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(preset.displayName, style = MaterialTheme.typography.titleMedium, color = Color.White)
                        Text("Offline built-in · Local cache ready", style = MaterialTheme.typography.labelMedium, color = Color(0xB3FFFFFF))
                    }
                    if (isActive) {
                        Icon(Icons.Rounded.CheckCircle, "Selected", tint = Color(0xFF4ADE80))
                    }
                }
            }
        }

        item {
            HonestPreviewBanner(
                title = "Frost Store Packs",
                detail = if (onlineConfig.playBillingConfigured) "Billing ready."
                else "Google Play Billing activates in Phase 6 (Task 11). Purchases are disabled in offline preview — no simulated transactions.",
                badgeLabel = "Billing Pending",
                glassParams = glassParams
            )
        }

        items(storeCatalog) { item ->
            CrystalFrostCard(
                params = glassParams.copy(cornerRadiusDp = 20f, bevelWidthDp = 12f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.size(34.dp).clip(CircleShape).background(item.colors[1]))
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(item.title, style = MaterialTheme.typography.titleMedium, color = Color.White)
                        Text(item.description, style = MaterialTheme.typography.labelMedium, color = Color(0xB3FFFFFF))
                    }
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color(0x26FFFFFF))
                            .padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Lock, null, tint = Color(0xCCFFFFFF), modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("${item.targetPrice} · Soon", style = MaterialTheme.typography.labelMedium, color = Color(0xCCFFFFFF))
                    }
                }
            }
        }
    }
}
