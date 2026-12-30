package com.frostcapsule.ui.screens

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.frostcapsule.data.model.BackdropTheme
import com.frostcapsule.data.model.UserPreferencesState
import com.frostcapsule.ui.glass.CrystalFrostCard
import com.frostcapsule.ui.glass.GlassShaderParams
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    prefs: UserPreferencesState,
    allowedCount: Int,
    glassParams: GlassShaderParams,
    onSelectTheme: (BackdropTheme) -> Unit,
    onUpdateGlassTuning: (Float, Float, Float) -> Unit,
    onEditAllowedApps: () -> Unit,
    onExportJson: suspend () -> String,
    onWipeAllData: () -> Unit,
    onClearCloudAccount: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var confirmWipe by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val json = onExportJson()
                    withContext(Dispatchers.IO) {
                        val stream = context.contentResolver.openOutputStream(uri)
                            ?: throw IOException("Unable to open export stream")
                        stream.use { out ->
                            out.write(json.toByteArray(Charsets.UTF_8))
                        }
                    }
                }.onSuccess {
                    Toast.makeText(context, "Exported FrostCapsule JSON", Toast.LENGTH_SHORT).show()
                }.onFailure {
                    Toast.makeText(context, "Export failed", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 110.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text("Settings & Glass Lab", style = MaterialTheme.typography.headlineMedium, color = Color.White)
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
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(if (selected) Color(0x66FF5E7E) else Color(0x28FFFFFF))
                                    .clickable { onSelectTheme(theme) }
                                    .padding(horizontal = 12.dp, vertical = 7.dp)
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

                    Spacer(Modifier.height(14.dp))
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
            CrystalFrostCard(params = glassParams, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Allowed Apps & Listener", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Text(
                        "$allowedCount app(s) permitted. Non-allowlisted notifications are dropped before reading.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFD9C5CC)
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = onEditAllowedApps,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF5E7E))
                    ) {
                        Text("Manage Allowed Apps", color = Color.White)
                    }
                }
            }
        }

        item {
            CrystalFrostCard(params = glassParams, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Online Ecosystem & Account (Opt-In)", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (prefs.cloudUserId == null) {
                            "Guest Mode active (Offline-first). Local ID: ${prefs.localProfileId.take(8)}…\nFrost Arena, Cloud Sync, and Frost Store stay off until opted in (Phase 2)."
                        } else {
                            "Linked Cloud ID: ${prefs.cloudUserId}\nDeleting cloud data never removes local offline listening history."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFD9C5CC)
                    )
                    if (prefs.cloudUserId != null) {
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(onClick = onClearCloudAccount) {
                            Text("Delete Cloud Link (Keep Offline Data)", color = Color(0xFFFF8BA7))
                        }
                    }
                }
            }
        }

        item {
            CrystalFrostCard(params = glassParams, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Privacy Audit & Data Control", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "• Offline-first core (0 background telemetry)\n• No QUERY_ALL_PACKAGES / ACCESS_NETWORK_STATE\n• Raw notifications never uploaded",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFD9C5CC)
                    )
                    Spacer(Modifier.height(12.dp))
                    Row {
                        Button(
                            onClick = { exportLauncher.launch("frostcapsule-listening-export.json") },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0x44FFFFFF))
                        ) {
                            Text("Export JSON", color = Color.White)
                        }
                        Spacer(Modifier.width(10.dp))
                        OutlinedButton(onClick = { confirmWipe = true }) {
                            Text("Wipe Data", color = Color(0xFFFF8BA7))
                        }
                    }
                }
            }
        }
    }

    if (confirmWipe) {
        AlertDialog(
            onDismissRequest = { confirmWipe = false },
            title = { Text("Wipe Local Listening History?") },
            text = { Text("Removes all saved plays and minutes locally. Your allowed apps list and theme settings stay intact.") },
            confirmButton = {
                TextButton(onClick = {
                    onWipeAllData()
                    confirmWipe = false
                }) {
                    Text("Wipe", color = Color(0xFFFF5E7E))
                }
            },
            dismissButton = {
                TextButton(onClick = { confirmWipe = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}
