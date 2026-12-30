package com.frostcapsule

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.frostcapsule.ui.FrostCapsuleViewModel
import com.frostcapsule.ui.MainTab
import com.frostcapsule.ui.glass.CrystalFrostFloatingPill
import com.frostcapsule.ui.glass.GlassShaderParams
import com.frostcapsule.ui.glass.LiquidBackdropCanvas
import com.frostcapsule.ui.screens.CapsuleScreen
import com.frostcapsule.ui.screens.HistoryScreen
import com.frostcapsule.ui.screens.SettingsScreen
import com.frostcapsule.ui.screens.SetupScreen
import com.frostcapsule.ui.theme.FrostCapsuleTheme

class MainActivity : ComponentActivity() {

    private val viewModel: FrostCapsuleViewModel by viewModels {
        val container = (application as FrostCapsuleApp).container
        FrostCapsuleViewModel.Factory(
            sessionDao = container.database.listeningSessionDao(),
            dailyAggregateDao = container.database.dailyAggregateDao(),
            allowedAppDao = container.database.allowedAppDao(),
            preferencesRepository = container.preferencesRepository,
            activeTrackFlow = container.activeTrack,
            installedAppsLoader = { container.installedAppRepository.loadLaunchableApps() }
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            FrostCapsuleTheme {
                val prefs by viewModel.preferences.collectAsStateWithLifecycle()
                val allowedApps by viewModel.allowedApps.collectAsStateWithLifecycle()
                val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
                val isLoadingApps by viewModel.isLoadingApps.collectAsStateWithLifecycle()
                val capsuleState by viewModel.capsuleState.collectAsStateWithLifecycle()
                val historyState by viewModel.historyState.collectAsStateWithLifecycle()

                var currentTab by remember { mutableStateOf(MainTab.CAPSULE) }
                var editingApps by remember { mutableStateOf(false) }

                val glassParams = remember(prefs) {
                    GlassShaderParams(
                        ior = prefs.ior,
                        refractionStrength = prefs.refractionStrength,
                        frostDiffusion = prefs.frostDiffusion
                    ).sanitized()
                }

                val showSetup = !prefs.onboardingCompleted || editingApps

                LiquidBackdropCanvas(
                    theme = prefs.backdropTheme,
                    modifier = Modifier.fillMaxSize(),
                    floatingOverlay = {
                        if (!showSetup) {
                            CrystalFrostFloatingPill(
                                params = glassParams.copy(cornerRadiusDp = 999f, bevelWidthDp = 16f),
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .navigationBarsPadding()
                                    .padding(bottom = 14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    MainTab.entries.forEach { tab ->
                                        val selected = currentTab == tab
                                        val icon = when (tab) {
                                            MainTab.CAPSULE -> Icons.Rounded.AutoAwesome
                                            MainTab.HISTORY -> Icons.Rounded.History
                                            MainTab.SETTINGS -> Icons.Rounded.Tune
                                        }
                                        Row(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(if (selected) Color(0x45FFFFFF) else Color.Transparent)
                                                .clickable { currentTab = tab }
                                                .padding(horizontal = 16.dp, vertical = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = icon,
                                                contentDescription = tab.label,
                                                tint = Color.White,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Text(
                                                text = tab.label,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                color = Color.White
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        if (showSetup) {
                            SetupScreen(
                                allowedApps = allowedApps,
                                installedApps = installedApps,
                                isLoadingApps = isLoadingApps,
                                glassParams = glassParams,
                                onToggleApp = viewModel::toggleAllowedApp,
                                onContinueGuest = {
                                    viewModel.setOnboardingCompleted(true)
                                    editingApps = false
                                }
                            )
                        } else {
                            when (currentTab) {
                                MainTab.CAPSULE -> CapsuleScreen(
                                    state = capsuleState,
                                    glassParams = glassParams,
                                    isGuestMode = prefs.cloudUserId == null,
                                    onSelectTimeframe = viewModel::setTimeframe,
                                    onOpenAccountOrSettings = { currentTab = MainTab.SETTINGS },
                                    onSeeFullHistory = { currentTab = MainTab.HISTORY }
                                )

                                MainTab.HISTORY -> HistoryScreen(
                                    state = historyState,
                                    glassParams = glassParams,
                                    onQueryChange = viewModel::setHistoryQuery,
                                    onSourceFilterChange = viewModel::setHistorySourceFilter,
                                    onDeleteSession = viewModel::deleteSession
                                )

                                MainTab.SETTINGS -> SettingsScreen(
                                    prefs = prefs,
                                    allowedCount = allowedApps.size,
                                    glassParams = glassParams,
                                    onSelectTheme = viewModel::setBackdropTheme,
                                    onUpdateGlassTuning = viewModel::setGlassTuning,
                                    onEditAllowedApps = {
                                        viewModel.refreshInstalledApps()
                                        editingApps = true
                                    },
                                    onExportJson = viewModel::exportListeningJson,
                                    onWipeAllData = viewModel::wipeAllData,
                                    onClearCloudAccount = viewModel::clearCloudAccountPreservingLocal
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
