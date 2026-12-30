package com.frostcapsule.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.frostcapsule.data.model.BackdropTheme
import com.frostcapsule.data.model.FrostAvatarConfig
import com.frostcapsule.data.model.UserPreferencesState
import com.frostcapsule.ui.components.CrystalAvatarBadge
import com.frostcapsule.ui.glass.CrystalFrostCard
import com.frostcapsule.ui.glass.GlassShaderParams
import com.frostcapsule.ui.motion.tactilePress
import com.frostcapsule.ui.theme.FrostTokens

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    prefs: UserPreferencesState,
    allowedCount: Int,
    glassParams: GlassShaderParams,
    onSelectTheme: (BackdropTheme) -> Unit,
    onUpdateGlassTuning: (Float, Float, Float) -> Unit,
    onOpenStore: () -> Unit = {},
    onOpenPro: () -> Unit = {},
    onOpenAuth: () -> Unit = {},
    onOpenPrivacyAudit: () -> Unit = {},
    onOpenCloudData: () -> Unit = {},
    onEditAllowedApps: () -> Unit,
    modifier: Modifier = Modifier
) {
    val avatar = FrostAvatarConfig(prefs.avatarShapeId, prefs.avatarHueIndex, prefs.avatarFrameId)

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text("Settings & Studio", style = MaterialTheme.typography.headlineMedium, color = Color.White)
        }

        item {
            CrystalFrostCard(
                params = glassParams,
                modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenAuth)
            ) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    CrystalAvatarBadge(config = avatar, size = 54.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(prefs.displayName, style = MaterialTheme.typography.titleMedium, color = Color.White)
                        Text(
                            if (prefs.cloudUserId == null) "Guest Mode · Offline Core" else "Linked Account",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFFFF8BA7)
                        )
                    }
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = Color(0xCCFFFFFF))
                }
            }
        }

        item {
            CrystalFrostCard(params = glassParams, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Crystal Frost Tuner (Snell's Law)", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Spacer(Modifier.height(10.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BackdropTheme.entries.forEach { theme ->
                            val selected = prefs.backdropTheme == theme
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(FrostTokens.Radius.pill))
                                    .background(if (selected) Color(0x66FF5E7E) else Color(0x28FFFFFF))
                                    .tactilePress(role = Role.Button) { onSelectTheme(theme) }
                                    .padding(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    theme.displayName,
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }

                    Spacer(Modifier.height(12.dp))
                    Text("Index of Refraction (IOR): ${"%.2f".format(prefs.ior)}", color = Color.White, style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = prefs.ior,
                        onValueChange = { onUpdateGlassTuning(it, prefs.refractionStrength, prefs.frostDiffusion) },
                        valueRange = 1.15f..1.90f,
                        colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color(0xFFFF5E7E))
                    )

                    Text("Rim Light Bend: ${"%.2f".format(prefs.refractionStrength)}×", color = Color.White, style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = prefs.refractionStrength,
                        onValueChange = { onUpdateGlassTuning(prefs.ior, it, prefs.frostDiffusion) },
                        valueRange = 0f..1.8f,
                        colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color(0xFFFF5E7E))
                    )

                    Text("Frost Diffusion: ${(prefs.frostDiffusion * 100).toInt()}%", color = Color.White, style = MaterialTheme.typography.labelMedium)
                    Slider(
                        value = prefs.frostDiffusion,
                        onValueChange = { onUpdateGlassTuning(prefs.ior, prefs.refractionStrength, it) },
                        valueRange = 0f..1f,
                        colors = SliderDefaults.colors(thumbColor = Color.White, activeTrackColor = Color(0xFFFF5E7E))
                    )
                }
            }
        }

        item {
            SettingsNavRow(Icons.Rounded.Palette, "Frost Store & Themes", "4 built-in + Store previews", glassParams, onOpenStore)
        }
        item {
            SettingsNavRow(Icons.Rounded.WorkspacePremium, "FrostCapsule Pro", "Free vs Pro roadmap", glassParams, onOpenPro)
        }
        item {
            SettingsNavRow(Icons.Rounded.Apps, "Allowed Apps ($allowedCount)", "Music players & KDE Connect", glassParams, onEditAllowedApps)
        }
        item {
            SettingsNavRow(Icons.Rounded.Security, "Privacy & Restricted Setting Audit", "Inspect permissions & listener", glassParams, onOpenPrivacyAudit)
        }
        item {
            SettingsNavRow(Icons.Rounded.Storage, "Data Export, Wipe & Cloud", "JSON export & account unlink", glassParams, onOpenCloudData)
        }
        item {
            SettingsNavRow(Icons.Rounded.AccountCircle, "Account & Online Sync", "Guest active · Phase 2 preview", glassParams, onOpenAuth)
        }
    }
}

@Composable
private fun SettingsNavRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    glassParams: GlassShaderParams,
    onClick: () -> Unit
) {
    CrystalFrostCard(
        params = glassParams.copy(cornerRadiusDp = 20f, bevelWidthDp = 12f),
        modifier = Modifier.fillMaxWidth().tactilePress(role = Role.Button, onClick = onClick)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(FrostTokens.Space.md),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = FrostTokens.ColorRamp.AccentRoseSoft)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = FrostTokens.ColorRamp.TextPrimary)
                Text(subtitle, style = MaterialTheme.typography.labelMedium, color = FrostTokens.ColorRamp.TextMuted)
            }
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null, tint = FrostTokens.ColorRamp.TextMuted)
        }
    }
}
