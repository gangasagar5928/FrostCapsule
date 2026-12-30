package com.frostcapsule.ui.screens.account

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.frostcapsule.data.model.UserPreferencesState
import com.frostcapsule.ui.glass.CrystalFrostCard
import com.frostcapsule.ui.glass.GlassShaderParams
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException

@Composable
fun CloudAccountDataScreen(
    prefs: UserPreferencesState,
    glassParams: GlassShaderParams,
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
                        stream.use { out -> out.write(json.toByteArray(Charsets.UTF_8)) }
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
        modifier = modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 80.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            CrystalFrostCard(params = glassParams, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Local Data Export", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Text("Save your complete Room listening history as portable JSON.", color = Color(0xFFD9C5CC))
                    Button(
                        onClick = { exportLauncher.launch("frostcapsule-listening-export.json") },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF5E7E))
                    ) {
                        Text("Export JSON", color = Color.White)
                    }
                }
            }
        }

        item {
            CrystalFrostCard(params = glassParams, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Cloud Account Independence", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Text(
                        if (prefs.cloudUserId == null) "No cloud account linked. Offline Capsule runs independently."
                        else "Linked Cloud ID: ${prefs.cloudUserId}. Deleting cloud link preserves all local plays.",
                        color = Color(0xFFD9C5CC)
                    )
                    if (prefs.cloudUserId != null) {
                        OutlinedButton(onClick = onClearCloudAccount) {
                            Text("Delete Cloud Link (Keep Local Data)", color = Color(0xFFFF8BA7))
                        }
                    }
                }
            }
        }

        item {
            CrystalFrostCard(params = glassParams, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Wipe Local History", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Text("Deletes all local plays and daily aggregates while keeping your allowed apps and theme.", color = Color(0xFFD9C5CC))
                    OutlinedButton(onClick = { confirmWipe = true }) {
                        Text("Wipe Listening History", color = Color(0xFFFF8BA7))
                    }
                }
            }
        }
    }

    if (confirmWipe) {
        AlertDialog(
            onDismissRequest = { confirmWipe = false },
            title = { Text("Wipe Local Listening History?") },
            text = { Text("Removes all saved plays and daily aggregates locally.") },
            confirmButton = {
                TextButton(onClick = {
                    onWipeAllData()
                    confirmWipe = false
                }) { Text("Wipe", color = Color(0xFFFF5E7E)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmWipe = false }) { Text("Cancel") }
            }
        )
    }
}
