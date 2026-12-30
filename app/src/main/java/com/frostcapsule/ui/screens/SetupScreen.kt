package com.frostcapsule.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LaptopMac
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.frostcapsule.data.model.AllowedAppEntity
import com.frostcapsule.tracking.InstalledAppInfo
import com.frostcapsule.tracking.NotificationListenerStatusHelper
import com.frostcapsule.ui.glass.CrystalFrostCard
import com.frostcapsule.ui.glass.GlassShaderParams

@Composable
fun SetupScreen(
    allowedApps: List<AllowedAppEntity>,
    installedApps: List<InstalledAppInfo>,
    isLoadingApps: Boolean,
    glassParams: GlassShaderParams,
    onToggleApp: (String, String, Boolean) -> Unit,
    onContinueGuest: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasListenerAccess by remember {
        mutableStateOf(NotificationListenerStatusHelper.isNotificationAccessEnabled(context))
    }
    var isBatteryUnrestricted by remember {
        mutableStateOf(isIgnoringBatteryOptimizations(context))
    }
    var searchQuery by remember { mutableStateOf("") }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasListenerAccess = NotificationListenerStatusHelper.isNotificationAccessEnabled(context)
                isBatteryUnrestricted = isIgnoringBatteryOptimizations(context)
                if (hasListenerAccess) {
                    NotificationListenerStatusHelper.requestRebind(context)
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val allowedPkgSet = remember(allowedApps) { allowedApps.map { it.packageName }.toSet() }
    val filteredApps = remember(installedApps, searchQuery) {
        if (searchQuery.isBlank()) installedApps else {
            installedApps.filter {
                it.label.contains(searchQuery.trim(), ignoreCase = true) ||
                    it.packageName.contains(searchQuery.trim(), ignoreCase = true)
            }
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "FrostCapsule",
                style = MaterialTheme.typography.displayLarge,
                color = Color.White
            )
            Text(
                text = "Private Sound Capsule · Offline-First Guest Mode",
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFFD9C5CC)
            )
        }

        item {
            CrystalFrostCard(params = glassParams, modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Lock, contentDescription = null, tint = Color(0xFFFF8BA7))
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            "Zero-Intrusion Privacy Guarantee",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                        Text(
                            "Only apps you toggle ON below are read. Chats, OTPs, and emails are discarded immediately and never leave your device.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFFE6D6DC)
                        )
                    }
                }
            }
        }

        item {
            CrystalFrostCard(params = glassParams, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            if (hasListenerAccess) Icons.Rounded.CheckCircle else Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = if (hasListenerAccess) Color(0xFF4ADE80) else Color(0xFFFFB4C4)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = if (hasListenerAccess) {
                                "1. Notification Access Active"
                            } else {
                                "1. Grant Notification Access"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Required for event-driven music & KDE Connect playback detection without background polling.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFD9C5CC)
                    )
                    if (!hasListenerAccess) {
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = {
                                context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF5E7E))
                        ) {
                            Text("Open Notification Access", color = Color.White)
                        }
                    }
                }
            }
        }

        item {
            CrystalFrostCard(params = glassParams, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Rounded.BatteryChargingFull,
                            contentDescription = null,
                            tint = if (isBatteryUnrestricted) Color(0xFF4ADE80) else Color(0xFF79C0FF)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            "Battery Optimization (Optional)",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = if (isBatteryUnrestricted) {
                            "Unrestricted — listener stays alive reliably on OEM ROMs."
                        } else {
                            "Optional: prevent aggressive OEM task killers from pausing KDE Connect tracking."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFD9C5CC)
                    )
                    if (!isBatteryUnrestricted) {
                        TextButton(
                            onClick = {
                                val intent = Intent(
                                    Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                                    Uri.parse("package:${context.packageName}")
                                )
                                runCatching { context.startActivity(intent) }
                            }
                        ) {
                            Text("Allow Unrestricted (Optional)", color = Color(0xFF79C0FF))
                        }
                    }
                }
            }
        }

        item {
            Text(
                text = "2. Choose Allowed Music & KDE Connect Apps (${allowedPkgSet.size} selected)",
                style = MaterialTheme.typography.titleMedium,
                color = Color.White
            )
            Spacer(Modifier.height(8.dp))
            CrystalFrostCard(
                params = glassParams.copy(cornerRadiusDp = 999f, bevelWidthDp = 12f),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = Color(0xFFD9C5CC))
                    Spacer(Modifier.width(10.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (searchQuery.isEmpty()) {
                            Text("Search Spotify, YT Music, KDE Connect...", color = Color(0xAAFFFFFF))
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.bodyMedium.copy(color = Color.White),
                            cursorBrush = SolidColor(Color(0xFFFF6B8B)),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }

        if (isLoadingApps) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    CircularProgressIndicator(color = Color(0xFFFF6B8B))
                }
            }
        } else {
            items(filteredApps, key = { it.packageName }) { app ->
                val isSelected = app.packageName in allowedPkgSet
                CrystalFrostCard(
                    params = glassParams.copy(cornerRadiusDp = 20f, bevelWidthDp = 12f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onToggleApp(app.packageName, app.label, !isSelected) }
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AppIconThumb(drawable = app.icon)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = app.label,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White
                                )
                                if (app.isKdeConnect) {
                                    Spacer(Modifier.width(8.dp))
                                    BadgeChip("Laptop Sync", Color(0xFF38BDF8))
                                } else if (app.isSuggestedMusicOrKde) {
                                    Spacer(Modifier.width(8.dp))
                                    BadgeChip("Music", Color(0xFFFF6B8B))
                                }
                            }
                            Text(
                                text = app.packageName,
                                style = MaterialTheme.typography.labelMedium,
                                color = Color(0x99FFFFFF)
                            )
                        }
                        Switch(
                            checked = isSelected,
                            onCheckedChange = { checked -> onToggleApp(app.packageName, app.label, checked) }
                        )
                    }
                }
            }
        }

        item {
            Spacer(Modifier.height(6.dp))
            Button(
                onClick = onContinueGuest,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF4D6D))
            ) {
                Text(
                    text = if (allowedPkgSet.isEmpty()) "Enter Personal Capsule (Guest Mode)" else "Start Tracking (${allowedPkgSet.size} Apps)",
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White
                )
            }
            Spacer(Modifier.height(32.dp))
        }
    }
}

@Composable
private fun BadgeChip(text: String, color: Color) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(color.copy(alpha = 0.22f))
            .padding(horizontal = 8.dp, vertical = 2.dp)
    ) {
        Text(text = text, style = MaterialTheme.typography.labelMedium, color = color)
    }
}

@Composable
private fun AppIconThumb(drawable: Drawable?) {
    val bitmap = remember(drawable) { drawable?.toSafeBitmap(96) }
    if (bitmap != null) {
        Image(
            bitmap = bitmap.asImageBitmap(),
            contentDescription = null,
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(10.dp))
        )
    } else {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(Color(0x33FFFFFF)),
            contentAlignment = Alignment.Center
        ) {
            Icon(Icons.Rounded.MusicNote, contentDescription = null, tint = Color.White)
        }
    }
}

private fun Drawable.toSafeBitmap(sizePx: Int): Bitmap? = runCatching {
    val bmp = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    setBounds(0, 0, canvas.width, canvas.height)
    draw(canvas)
    bmp
}.getOrNull()

private fun isIgnoringBatteryOptimizations(context: android.content.Context): Boolean {
    val pm = context.getSystemService(android.content.Context.POWER_SERVICE) as? PowerManager
    return pm?.isIgnoringBatteryOptimizations(context.packageName) == true
}
