package com.frostcapsule.ui.screens.onboarding

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.LaptopMac
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.frostcapsule.data.model.FrostAvatarConfig
import com.frostcapsule.tracking.InstalledAppInfo
import com.frostcapsule.tracking.NotificationListenerStatusHelper
import com.frostcapsule.ui.components.CrystalAvatarBadge
import com.frostcapsule.ui.components.CrystalAvatarPalette
import com.frostcapsule.ui.components.LiveSpectrumPreviewCanvas
import com.frostcapsule.ui.glass.CrystalFrostCard
import com.frostcapsule.ui.glass.GlassShaderParams
import com.frostcapsule.ui.motion.tactilePress
import com.frostcapsule.ui.theme.FrostTokens

data class SanitizedProfileDraft(
    val displayName: String,
    val vibeTag: String,
    val shapeId: Int,
    val hueIndex: Int,
    val frameId: Int
)

object OnboardingDraftValidator {
    fun sanitize(
        displayName: String,
        vibeTag: String,
        shapeId: Int,
        hueIndex: Int,
        frameId: Int
    ): SanitizedProfileDraft = SanitizedProfileDraft(
        displayName = displayName.trim().ifEmpty { "Listener" }.take(28),
        vibeTag = vibeTag.trim().ifEmpty { "Pure Acoustics" }.take(40),
        shapeId = shapeId.coerceIn(0, CrystalAvatarPalette.shapeNames.lastIndex),
        hueIndex = hueIndex.coerceIn(0, CrystalAvatarPalette.hues.lastIndex),
        frameId = frameId.coerceIn(0, CrystalAvatarPalette.frameNames.lastIndex)
    )
}

@Composable
fun OnboardingWelcomeScreen(
    glassParams: GlassShaderParams,
    onNext: () -> Unit,
    onSkipAsGuest: () -> Unit,
    modifier: Modifier = Modifier
) {
    var previewPresetIdx by remember { mutableIntStateOf(1) }
    val iorPresets = listOf(
        "Soft 1.35" to 1.35f,
        "Crystal 1.52" to 1.52f,
        "Prism 1.78" to 1.78f
    )
    val interactiveParams = remember(glassParams, previewPresetIdx) {
        glassParams.copy(
            ior = iorPresets[previewPresetIdx].second,
            refractionStrength = 0.85f + previewPresetIdx * 0.35f
        ).sanitized()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(FrostTokens.Space.lg)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(FrostTokens.Space.md)) {
            StepProgressHeader(step = 1, total = 5, label = "Welcome")
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                CrystalAvatarBadge(config = FrostAvatarConfig(shapeId = 0, hueIndex = 0, frameId = 3), size = 64.dp)
                Column {
                    Text("FrostCapsule", style = MaterialTheme.typography.headlineMedium, color = FrostTokens.ColorRamp.TextPrimary)
                    Text(
                        "Private Sound Capsule · Crystal Frost",
                        style = MaterialTheme.typography.bodyMedium,
                        color = FrostTokens.ColorRamp.TextSecondary
                    )
                }
            }

            // Interactive Snell's Law Crystal Frost showcase with live acoustic waveform
            CrystalFrostCard(params = interactiveParams, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Interactive Glass Optics",
                            style = MaterialTheme.typography.titleMedium,
                            color = FrostTokens.ColorRamp.TextPrimary
                        )
                        Text(
                            "IOR ${"%.2f".format(interactiveParams.ior)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = FrostTokens.ColorRamp.AccentRoseSoft
                        )
                    }
                    LiveSpectrumPreviewCanvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp)
                    )
                    Text(
                        "Tap a refractive profile below to bend the backdrop through Snell's Law before setup.",
                        style = MaterialTheme.typography.labelMedium,
                        color = FrostTokens.ColorRamp.TextSecondary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        iorPresets.forEachIndexed { idx, (label, _) ->
                            val selected = previewPresetIdx == idx
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(FrostTokens.Radius.pill))
                                    .background(if (selected) Color(0x55FF5E7E) else Color(0x22FFFFFF))
                                    .tactilePress { previewPresetIdx = idx }
                                    .padding(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Text(label, style = MaterialTheme.typography.labelMedium, color = FrostTokens.ColorRamp.TextPrimary)
                            }
                        }
                    }
                }
            }

            CrystalFrostCard(params = glassParams, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    FeatureRow(Icons.Rounded.AutoAwesome, "Live Sound Capsule & Graphs", "Daily trend lines, 24h rhythm, top songs, artists & shareable PNGs.")
                    FeatureRow(Icons.Rounded.LaptopMac, "Phone + Laptop (KDE Connect)", "Tracks music playing on your laptop automatically via KDE Connect.")
                    FeatureRow(Icons.Rounded.Lock, "Zero-Network Local Core", "Works 100% offline in Guest Mode. Only apps you pick are read.")
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = onNext,
                modifier = Modifier.fillMaxWidth().height(52.dp),
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(containerColor = FrostTokens.ColorRamp.AccentRose)
            ) {
                Text("Personalize My Capsule", fontWeight = FontWeight.SemiBold, color = Color.White)
            }
            TextButton(onClick = onSkipAsGuest, modifier = Modifier.fillMaxWidth()) {
                Text("Enter Capsule Now (Guest Mode)", color = FrostTokens.ColorRamp.TextSecondary)
            }
        }
    }
}

@Composable
fun OnboardingPrivacyScreen(
    glassParams: GlassShaderParams,
    onBack: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(20.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            StepProgressHeader(step = 2, total = 5, label = "Privacy Architecture")
            Text("Privacy Built In", style = MaterialTheme.typography.headlineMedium, color = Color.White)
            CrystalFrostCard(params = glassParams, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    FeatureRow(Icons.Rounded.Security, "Line-1 App Allowlist Gate", "Non-selected apps (WhatsApp, OTPs, banking, mail) are dropped before reading a single character.")
                    FeatureRow(Icons.Rounded.Lock, "Raw Notifications Never Uploaded", "Even if you opt into online Arena later, raw notification text stays on-device forever.")
                    FeatureRow(Icons.Rounded.BatteryChargingFull, "Zero Polling · Zero WakeLocks", "OS-pushed media events compute time from monotonic clocks with negligible battery cost.")
                }
            }
        }
        OnboardingNavButtons(onBack = onBack, onNext = onNext, nextLabel = "Continue")
    }
}

@Composable
fun OnboardingPermissionsScreen(
    glassParams: GlassShaderParams,
    onBack: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var hasListenerAccess by remember {
        mutableStateOf(NotificationListenerStatusHelper.isNotificationAccessEnabled(context))
    }
    var isBatteryUnrestricted by remember { mutableStateOf(isIgnoringBattery(context)) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasListenerAccess = NotificationListenerStatusHelper.isNotificationAccessEnabled(context)
                isBatteryUnrestricted = isIgnoringBattery(context)
                if (hasListenerAccess) NotificationListenerStatusHelper.requestRebind(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(20.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
            StepProgressHeader(step = 3, total = 5, label = "System Permissions")
            Text("Enable Music Listener", style = MaterialTheme.typography.headlineMedium, color = Color.White)

            CrystalFrostCard(params = glassParams, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            if (hasListenerAccess) Icons.Rounded.CheckCircle else Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = if (hasListenerAccess) Color(0xFF4ADE80) else Color(0xFFFF8BA7)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            if (hasListenerAccess) "Notification Access Active" else "Notification Access Needed",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White
                        )
                    }
                    Text(
                        "Grants permission for FrostCapsule to listen to playback events from apps you allow on the next screen.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFD9C5CC)
                    )
                    if (!hasListenerAccess) {
                        Button(
                            onClick = { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF5E7E))
                        ) {
                            Text("Open Notification Access", color = Color.White)
                        }
                        Text(
                            "Seeing Android's \"Restricted setting\" popup on a sideloaded APK? Open App Info -> tap ⋮ (top-right) -> \"Allow restricted settings\", then return here.",
                            style = MaterialTheme.typography.labelMedium,
                            color = Color(0xFFFFD1DC)
                        )
                        OutlinedButton(
                            onClick = {
                                val appInfoIntent = Intent(
                                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                                    Uri.parse("package:${context.packageName}")
                                )
                                runCatching { context.startActivity(appInfoIntent) }
                            }
                        ) {
                            Text("Open App Info (Unlock Restricted Setting)", color = Color(0xFF79C0FF))
                        }
                    }
                }
            }

            CrystalFrostCard(params = glassParams, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Battery Optimization (Optional)", style = MaterialTheme.typography.titleMedium, color = Color.White)
                    Text(
                        if (isBatteryUnrestricted) "Unrestricted — stays alive across OEM ROMs."
                        else "Optional: keeps KDE Connect tracking reliable on ColorOS / OxygenOS / HyperOS.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFD9C5CC)
                    )
                    if (!isBatteryUnrestricted) {
                        TextButton(onClick = {
                            val intent = Intent(
                                Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                                Uri.parse("package:${context.packageName}")
                            )
                            runCatching { context.startActivity(intent) }
                        }) {
                            Text("Allow Unrestricted (Optional)", color = Color(0xFF79C0FF))
                        }
                    }
                }
            }
        }
        OnboardingNavButtons(onBack = onBack, onNext = onNext, nextLabel = "Choose Apps")
    }
}

@Composable
fun OnboardingAppsScreen(
    allowedApps: List<AllowedAppEntity>,
    installedApps: List<InstalledAppInfo>,
    isLoadingApps: Boolean,
    glassParams: GlassShaderParams,
    onToggleApp: (String, String, Boolean) -> Unit,
    onBack: () -> Unit,
    onNext: () -> Unit,
    modifier: Modifier = Modifier
) {
    var searchQuery by remember { mutableStateOf("") }
    val allowedSet = remember(allowedApps) { allowedApps.map { it.packageName }.toSet() }
    val filtered = remember(installedApps, searchQuery) {
        if (searchQuery.isBlank()) installedApps else {
            installedApps.filter {
                it.label.contains(searchQuery.trim(), ignoreCase = true) ||
                    it.packageName.contains(searchQuery.trim(), ignoreCase = true)
            }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp)
    ) {
        StepProgressHeader(step = 4, total = 5, label = "Allowed Apps (${allowedSet.size} selected)")
        Spacer(Modifier.height(8.dp))
        Text("Pick Music & KDE Connect", style = MaterialTheme.typography.headlineMedium, color = Color.White)
        Spacer(Modifier.height(8.dp))
        CrystalFrostCard(
            params = glassParams.copy(cornerRadiusDp = 999f, bevelWidthDp = 12f),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 11.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Search, null, tint = Color(0xFFD9C5CC))
                Spacer(Modifier.width(10.dp))
                Box(modifier = Modifier.weight(1f)) {
                    if (searchQuery.isEmpty()) Text("Search Spotify, YT Music, KDE Connect...", color = Color(0x99FFFFFF))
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
        Spacer(Modifier.height(10.dp))
        Box(modifier = Modifier.weight(1f)) {
            if (isLoadingApps) {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Color(0xFFFF6B8B))
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), contentPadding = PaddingValues(bottom = 8.dp)) {
                    items(filtered, key = { it.packageName }) { app ->
                        val selected = app.packageName in allowedSet
                        AllowedAppRow(app = app, selected = selected, glassParams = glassParams) {
                            onToggleApp(app.packageName, app.label, !selected)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        OnboardingNavButtons(onBack = onBack, onNext = onNext, nextLabel = "Customize Profile")
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingProfileScreen(
    initialName: String,
    initialVibe: String,
    initialAvatar: FrostAvatarConfig,
    glassParams: GlassShaderParams,
    onBack: () -> Unit,
    onFinishGuest: (SanitizedProfileDraft) -> Unit,
    modifier: Modifier = Modifier
) {
    var name by remember { mutableStateOf(initialName) }
    var vibe by remember { mutableStateOf(initialVibe) }
    var shapeId by remember { mutableIntStateOf(initialAvatar.shapeId) }
    var hueIndex by remember { mutableIntStateOf(initialAvatar.hueIndex) }
    var frameId by remember { mutableIntStateOf(initialAvatar.frameId) }

    val previewConfig = FrostAvatarConfig(shapeId, hueIndex, frameId)

    Column(
        modifier = modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(20.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            StepProgressHeader(step = 5, total = 5, label = "Your Frost Identity")
            Text("Create Local Profile", style = MaterialTheme.typography.headlineMedium, color = Color.White)

            CrystalFrostCard(params = glassParams, modifier = Modifier.fillMaxWidth()) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CrystalAvatarBadge(config = previewConfig, size = 84.dp)
                    GlassInputField(label = "Display Name", value = name, onValueChange = { name = it })
                    GlassInputField(label = "Music Vibe Tag", value = vibe, onValueChange = { vibe = it })

                    Text("Emblem Shape", style = MaterialTheme.typography.labelMedium, color = Color(0xFFD9C5CC))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        CrystalAvatarPalette.shapeNames.forEachIndexed { idx, label ->
                            SelectorChip(label = label, selected = shapeId == idx) { shapeId = idx }
                        }
                    }

                    Text("Crystal Hue", style = MaterialTheme.typography.labelMedium, color = Color(0xFFD9C5CC))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        CrystalAvatarPalette.hues.forEachIndexed { idx, color ->
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(color)
                                    .border(
                                        width = if (hueIndex == idx) 3.dp else 1.dp,
                                        color = if (hueIndex == idx) Color.White else Color(0x55FFFFFF),
                                        shape = CircleShape
                                    )
                                    .clickable { hueIndex = idx }
                            )
                        }
                    }

                    Text("Frame Style", style = MaterialTheme.typography.labelMedium, color = Color(0xFFD9C5CC))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        CrystalAvatarPalette.frameNames.forEachIndexed { idx, label ->
                            SelectorChip(label = label, selected = frameId == idx) { frameId = idx }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        OnboardingNavButtons(
            onBack = onBack,
            onNext = {
                onFinishGuest(OnboardingDraftValidator.sanitize(name, vibe, shapeId, hueIndex, frameId))
            },
            nextLabel = "Enter Sound Capsule"
        )
    }
}

@Composable
fun AllowedAppRow(
    app: InstalledAppInfo,
    selected: Boolean,
    glassParams: GlassShaderParams,
    onClick: () -> Unit
) {
    CrystalFrostCard(
        params = glassParams.copy(cornerRadiusDp = 20f, bevelWidthDp = 12f),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AppIconThumb(drawable = app.icon)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(app.label, style = MaterialTheme.typography.titleMedium, color = Color.White)
                    if (app.isKdeConnect) {
                        Spacer(Modifier.width(8.dp))
                        TinyTag("Laptop Sync", Color(0xFF38BDF8))
                    } else if (app.isSuggestedMusicOrKde) {
                        Spacer(Modifier.width(8.dp))
                        TinyTag("Music", Color(0xFFFF6B8B))
                    }
                }
                Text(app.packageName, style = MaterialTheme.typography.labelMedium, color = Color(0x99FFFFFF))
            }
            Switch(checked = selected, onCheckedChange = { onClick() })
        }
    }
}

@Composable
private fun StepProgressHeader(step: Int, total: Int, label: String) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text("Step $step of $total · $label", style = MaterialTheme.typography.labelMedium, color = Color(0xFFFF8BA7))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
            repeat(total) { idx ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(if (idx < step) Color(0xFFFF5E7E) else Color(0x33FFFFFF))
                )
            }
        }
    }
}

@Composable
private fun FeatureRow(icon: androidx.compose.ui.graphics.vector.ImageVector, title: String, body: String) {
    Row(verticalAlignment = Alignment.Top) {
        Icon(icon, contentDescription = null, tint = Color(0xFFFF8BA7), modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(12.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium, color = Color.White)
            Text(body, style = MaterialTheme.typography.bodyMedium, color = Color(0xFFD9C5CC))
        }
    }
}

@Composable
private fun OnboardingNavButtons(onBack: () -> Unit, onNext: () -> Unit, nextLabel: String) {
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
        OutlinedButton(
            onClick = onBack,
            modifier = Modifier.weight(0.38f).height(50.dp),
            shape = RoundedCornerShape(999.dp)
        ) {
            Text("Back", color = Color.White)
        }
        Button(
            onClick = onNext,
            modifier = Modifier.weight(0.62f).height(50.dp),
            shape = RoundedCornerShape(999.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFF4D6D))
        ) {
            Text(nextLabel, fontWeight = FontWeight.SemiBold, color = Color.White)
        }
    }
}

@Composable
private fun GlassInputField(label: String, value: String, onValueChange: (String) -> Unit) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = Color(0xCCFFFFFF))
        Spacer(Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0x22FFFFFF))
                .padding(horizontal = 14.dp, vertical = 11.dp)
        ) {
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyMedium.copy(color = Color.White),
                cursorBrush = SolidColor(Color(0xFFFF6B8B)),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun SelectorChip(label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(if (selected) Color(0x66FF5E7E) else Color(0x26FFFFFF))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp)
    ) {
        Text(label, color = Color.White, style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
private fun TinyTag(text: String, color: Color) {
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
            modifier = Modifier.size(38.dp).clip(RoundedCornerShape(10.dp))
        )
    } else {
        Box(
            modifier = Modifier.size(38.dp).clip(CircleShape).background(Color(0x33FFFFFF)),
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

private fun isIgnoringBattery(context: Context): Boolean {
    val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
    return pm?.isIgnoringBatteryOptimizations(context.packageName) == true
}
