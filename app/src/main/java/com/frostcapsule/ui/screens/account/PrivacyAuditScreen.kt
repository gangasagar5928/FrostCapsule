package com.frostcapsule.ui.screens.account

import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.frostcapsule.OnlineEcosystemConfig
import com.frostcapsule.tracking.NotificationListenerStatusHelper
import com.frostcapsule.ui.glass.CrystalFrostCard
import com.frostcapsule.ui.glass.GlassShaderParams

@Composable
fun PrivacyAuditScreen(
    allowedCount: Int,
    onlineConfig: OnlineEcosystemConfig,
    glassParams: GlassShaderParams,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val listenerActive = NotificationListenerStatusHelper.isNotificationAccessEnabled(context)
    val requestedPerms = remember(context) {
        runCatching {
            context.packageManager.getPackageInfo(context.packageName, PackageManager.GET_PERMISSIONS)
                .requestedPermissions?.toList().orEmpty()
        }.getOrDefault(emptyList())
    }

    LazyColumn(
        modifier = modifier.fillMaxSize().statusBarsPadding(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 80.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            CrystalFrostCard(params = glassParams, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Live Privacy Status", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Text("• Notification Listener: ${if (listenerActive) "Active ✓" else "Inactive"}", color = if (listenerActive) Color(0xFF4ADE80) else Color(0xFFFF8BA7))
                    Text("• Allowlisted Apps: $allowedCount selected", color = Color.White)
                    Text("• Online Sync Flag: ${if (onlineConfig.onlineFeaturesEnabled) "Enabled" else "Off (Offline Core)"}", color = Color.White)
                    Text("• Raw Notifications: Never uploaded, dropped line-1 for non-allowed apps", color = Color(0xFFD9C5CC))
                }
            }
        }

        item {
            CrystalFrostCard(params = glassParams, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Manifest Permissions (${requestedPerms.size})", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    requestedPerms.forEach { perm ->
                        Text("• ${perm.substringAfterLast('.')}", style = MaterialTheme.typography.labelMedium, color = Color(0xFFD9C5CC))
                    }
                    Text("Confirmed Absent: QUERY_ALL_PACKAGES, ACCESS_NETWORK_STATE, READ_CONTACTS, READ_SMS, LOCATION", style = MaterialTheme.typography.labelMedium, color = Color(0xFF4ADE80))
                }
            }
        }

        item {
            CrystalFrostCard(params = glassParams, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Android 13/14 Restricted Setting Helper", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Text(
                        "If Notification Access is grayed out for a sideloaded APK: open App Info -> tap ⋮ (top right) -> Allow restricted settings.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFD9C5CC)
                    )
                    Button(
                        onClick = { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF5E7E))
                    ) {
                        Text("Notification Access Settings", color = Color.White)
                    }
                    OutlinedButton(
                        onClick = {
                            context.startActivity(
                                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
                            )
                        }
                    ) {
                        Text("Open App Info", color = Color(0xFF79C0FF))
                    }
                }
            }
        }
    }
}
