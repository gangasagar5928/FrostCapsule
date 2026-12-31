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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.frostcapsule.data.model.FrostAvatarConfig
import com.frostcapsule.ui.FrostCapsuleViewModel
import com.frostcapsule.ui.HistorySubTab
import com.frostcapsule.ui.MainTab
import com.frostcapsule.ui.components.FrostTopBackBar
import com.frostcapsule.ui.glass.CrystalFrostFloatingPill
import com.frostcapsule.ui.glass.GlassShaderParams
import com.frostcapsule.ui.glass.LiquidBackdropCanvas
import com.frostcapsule.ui.motion.FrostMotion
import com.frostcapsule.ui.motion.tactilePress
import com.frostcapsule.ui.navigation.FrostRoute
import com.frostcapsule.ui.screens.CapsuleScreen
import com.frostcapsule.ui.screens.CapsuleTimeframeFloatingPill
import com.frostcapsule.ui.screens.HistoryFloatingHeader
import com.frostcapsule.ui.screens.HistoryScreen
import com.frostcapsule.ui.screens.SettingsScreen
import com.frostcapsule.ui.screens.account.AllowedAppsScreen
import com.frostcapsule.ui.screens.account.AuthEntryScreen
import com.frostcapsule.ui.screens.account.CloudAccountDataScreen
import com.frostcapsule.ui.screens.account.FrostProScreen
import com.frostcapsule.ui.screens.account.FrostStoreScreen
import com.frostcapsule.ui.screens.account.PrivacyAuditScreen
import com.frostcapsule.ui.screens.arena.BadgeVaultScreen
import com.frostcapsule.ui.screens.arena.ChallengesScreen
import com.frostcapsule.ui.screens.arena.FrostArenaScreen
import com.frostcapsule.ui.screens.arena.InviteQrScreen
import com.frostcapsule.ui.screens.arena.XpHubScreen
import com.frostcapsule.ui.screens.capsule.ArtistDetailScreen
import com.frostcapsule.ui.screens.capsule.LiveNowPlayingScreen
import com.frostcapsule.ui.screens.capsule.SongDetailScreen
import com.frostcapsule.ui.screens.capsule.StreakCalendarScreen
import com.frostcapsule.ui.screens.capsule.WrappedStudioScreen
import com.frostcapsule.ui.screens.onboarding.OnboardingAppsScreen
import com.frostcapsule.ui.screens.onboarding.OnboardingPermissionsScreen
import com.frostcapsule.ui.screens.onboarding.OnboardingPrivacyScreen
import com.frostcapsule.ui.screens.onboarding.OnboardingProfileScreen
import com.frostcapsule.ui.screens.onboarding.OnboardingWelcomeScreen
import com.frostcapsule.ui.theme.FrostCapsuleTheme

class MainActivity : ComponentActivity() {

    private val viewModel: FrostCapsuleViewModel by viewModels {
        val container = (application as FrostCapsuleApp).container
        FrostCapsuleViewModel.Factory(
            database = container.database,
            preferencesRepository = container.preferencesRepository,
            activeTrackFlow = container.activeTrack,
            installedAppsLoader = { container.installedAppRepository.loadLaunchableApps() }
        )
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val onlineConfig = (application as FrostCapsuleApp).onlineConfig

        setContent {
            FrostCapsuleTheme {
                val prefs by viewModel.preferences.collectAsStateWithLifecycle()
                val allowedApps by viewModel.allowedApps.collectAsStateWithLifecycle()
                val installedApps by viewModel.installedApps.collectAsStateWithLifecycle()
                val isLoadingApps by viewModel.isLoadingApps.collectAsStateWithLifecycle()
                val capsuleState by viewModel.capsuleState.collectAsStateWithLifecycle()
                val historyState by viewModel.historyState.collectAsStateWithLifecycle()
                val allSessions by viewModel.allSessions.collectAsStateWithLifecycle()
                val gamification by viewModel.gamificationState.collectAsStateWithLifecycle()

                var historySubTab by rememberSaveable { mutableStateOf(HistorySubTab.PLAY_LOG) }

                val glassParams = remember(prefs.ior, prefs.refractionStrength, prefs.frostDiffusion) {
                    GlassShaderParams(
                        ior = prefs.ior,
                        refractionStrength = prefs.refractionStrength,
                        frostDiffusion = prefs.frostDiffusion
                    ).sanitized()
                }

                // Wait until DataStore loads initial localProfileId before deciding startDestination
                if (prefs.localProfileId.isEmpty()) {
                    LiquidBackdropCanvas(theme = prefs.backdropTheme, modifier = Modifier.fillMaxSize()) {}
                    return@FrostCapsuleTheme
                }

                val navController = rememberNavController()
                val backStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = backStackEntry?.destination?.route
                val startRoute = if (prefs.onboardingCompleted) FrostRoute.TAB_CAPSULE else FrostRoute.ONBOARDING_WELCOME

                val completeOnboardingAsGuest: () -> Unit = {
                    viewModel.setOnboardingCompleted(true)
                    navController.navigate(FrostRoute.TAB_CAPSULE) {
                        popUpTo(FrostRoute.ONBOARDING_WELCOME) { inclusive = true }
                        launchSingleTop = true
                    }
                }

                LiquidBackdropCanvas(
                    theme = prefs.backdropTheme,
                    modifier = Modifier.fillMaxSize(),
                    floatingOverlay = {
                        // Top floating chrome rendered strictly outside Tier-2 underlay
                        when {
                            currentRoute == FrostRoute.TAB_CAPSULE -> CapsuleTimeframeFloatingPill(
                                selectedTimeframe = capsuleState.timeframe,
                                glassParams = glassParams,
                                onSelectTimeframe = viewModel::setTimeframe,
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .statusBarsPadding()
                                    .padding(top = 10.dp)
                            )

                            currentRoute == FrostRoute.TAB_HISTORY -> HistoryFloatingHeader(
                                query = historyState.query,
                                sourceFilter = historyState.sourceFilter,
                                subTab = historySubTab,
                                glassParams = glassParams,
                                onQueryChange = viewModel::setHistoryQuery,
                                onSourceFilterChange = viewModel::setHistorySourceFilter,
                                onSubTabChange = { historySubTab = it },
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .fillMaxWidth()
                                    .statusBarsPadding()
                            )

                            currentRoute != null && !FrostRoute.isPrimaryTab(currentRoute) && !FrostRoute.isOnboarding(currentRoute) -> {
                                FrostTopBackBar(
                                    title = FrostRoute.titleForRoute(currentRoute),
                                    glassParams = glassParams,
                                    onBack = { navController.popBackStack() },
                                    modifier = Modifier
                                        .align(Alignment.TopCenter)
                                        .statusBarsPadding()
                                )
                            }
                        }

                        // 4-tab floating bottom glass pill on primary destinations
                        if (FrostRoute.isPrimaryTab(currentRoute)) {
                            val tabs = listOf(
                                Triple(FrostRoute.TAB_CAPSULE, MainTab.CAPSULE.label, Icons.Rounded.AutoAwesome),
                                Triple(FrostRoute.TAB_QUESTS, "Quests", Icons.Rounded.EmojiEvents),
                                Triple(FrostRoute.TAB_HISTORY, MainTab.HISTORY.label, Icons.Rounded.History),
                                Triple(FrostRoute.TAB_SETTINGS, MainTab.SETTINGS.label, Icons.Rounded.Tune)
                            )
                            CrystalFrostFloatingPill(
                                params = glassParams.copy(cornerRadiusDp = 999f, bevelWidthDp = 16f),
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .navigationBarsPadding()
                                    .padding(bottom = 14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
                                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                                ) {
                                    tabs.forEach { (route, label, icon) ->
                                        val selected = currentRoute == route
                                        Row(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(999.dp))
                                                .background(if (selected) Color(0x45FFFFFF) else Color.Transparent)
                                                .tactilePress(role = Role.Tab) {
                                                    if (currentRoute != route) {
                                                        navController.navigate(route) {
                                                            popUpTo(FrostRoute.TAB_CAPSULE) { saveState = true }
                                                            launchSingleTop = true
                                                            restoreState = true
                                                        }
                                                    }
                                                }
                                                .padding(horizontal = 12.dp, vertical = 9.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(icon, contentDescription = label, tint = Color.White, modifier = Modifier.size(18.dp))
                                            Text(
                                                text = label,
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
                        NavHost(
                            navController = navController,
                            startDestination = startRoute,
                            enterTransition = {
                                if (FrostRoute.isPrimaryTab(targetState.destination.route) &&
                                    FrostRoute.isPrimaryTab(initialState.destination.route)
                                ) {
                                    FrostMotion.tabEnter()
                                } else {
                                    FrostMotion.detailEnter()
                                }
                            },
                            exitTransition = {
                                if (FrostRoute.isPrimaryTab(targetState.destination.route) &&
                                    FrostRoute.isPrimaryTab(initialState.destination.route)
                                ) {
                                    FrostMotion.tabExit()
                                } else {
                                    FrostMotion.detailExit()
                                }
                            },
                            popEnterTransition = { FrostMotion.detailPopEnter() },
                            popExitTransition = { FrostMotion.detailPopExit() }
                        ) {
                            // Section A: 5 Onboarding Screens
                            composable(FrostRoute.ONBOARDING_WELCOME) {
                                OnboardingWelcomeScreen(
                                    glassParams = glassParams,
                                    onNext = { navController.navigate(FrostRoute.ONBOARDING_PRIVACY) },
                                    onSkipAsGuest = completeOnboardingAsGuest
                                )
                            }
                            composable(FrostRoute.ONBOARDING_PRIVACY) {
                                OnboardingPrivacyScreen(
                                    glassParams = glassParams,
                                    onBack = { navController.popBackStack() },
                                    onNext = { navController.navigate(FrostRoute.ONBOARDING_PERMISSIONS) }
                                )
                            }
                            composable(FrostRoute.ONBOARDING_PERMISSIONS) {
                                OnboardingPermissionsScreen(
                                    glassParams = glassParams,
                                    onBack = { navController.popBackStack() },
                                    onNext = {
                                        viewModel.refreshInstalledApps()
                                        navController.navigate(FrostRoute.ONBOARDING_APPS)
                                    }
                                )
                            }
                            composable(FrostRoute.ONBOARDING_APPS) {
                                OnboardingAppsScreen(
                                    allowedApps = allowedApps,
                                    installedApps = installedApps,
                                    isLoadingApps = isLoadingApps,
                                    glassParams = glassParams,
                                    onToggleApp = viewModel::toggleAllowedApp,
                                    onBack = { navController.popBackStack() },
                                    onNext = { navController.navigate(FrostRoute.ONBOARDING_PROFILE) }
                                )
                            }
                            composable(FrostRoute.ONBOARDING_PROFILE) {
                                OnboardingProfileScreen(
                                    initialName = prefs.displayName,
                                    initialVibe = prefs.vibeTag,
                                    initialAvatar = FrostAvatarConfig(prefs.avatarShapeId, prefs.avatarHueIndex, prefs.avatarFrameId),
                                    glassParams = glassParams,
                                    onBack = { navController.popBackStack() },
                                    onFinishGuest = { draft ->
                                        viewModel.saveProfileAndAvatar(
                                            draft.displayName,
                                            draft.vibeTag,
                                            draft.shapeId,
                                            draft.hueIndex,
                                            draft.frameId
                                        )
                                        completeOnboardingAsGuest()
                                    }
                                )
                            }

                            // Primary 4 Tabs
                            composable(FrostRoute.TAB_CAPSULE) {
                                CapsuleScreen(
                                    state = capsuleState,
                                    prefs = prefs,
                                    allowedAppsCount = allowedApps.size,
                                    glassParams = glassParams,
                                    onOpenAccountOrSettings = { navController.navigate(FrostRoute.ACCOUNT_AUTH) },
                                    onSeeFullHistory = {
                                        navController.navigate(FrostRoute.TAB_HISTORY) {
                                            popUpTo(FrostRoute.TAB_CAPSULE) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    onOpenSongDetail = { title, artist ->
                                        navController.navigate(FrostRoute.songDetail(title, artist))
                                    },
                                    onOpenArtistDetail = { artist ->
                                        navController.navigate(FrostRoute.artistDetail(artist))
                                    },
                                    onOpenCalendar = { navController.navigate(FrostRoute.CAPSULE_CALENDAR) },
                                    onOpenWrapped = { navController.navigate(FrostRoute.CAPSULE_WRAPPED) },
                                    onOpenLiveNow = { navController.navigate(FrostRoute.CAPSULE_LIVE) },
                                    onOpenQuests = {
                                        navController.navigate(FrostRoute.TAB_QUESTS) {
                                            popUpTo(FrostRoute.TAB_CAPSULE) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    onOpenStore = { navController.navigate(FrostRoute.STORE_PRESETS) },
                                    onOpenPrivacyAudit = { navController.navigate(FrostRoute.PRIVACY_AUDIT) },
                                    onOpenAllowedApps = {
                                        viewModel.refreshInstalledApps()
                                        navController.navigate(FrostRoute.ALLOWED_APPS)
                                    }
                                )
                            }
                            composable(FrostRoute.TAB_QUESTS) {
                                XpHubScreen(
                                    prefs = prefs,
                                    gamification = gamification,
                                    glassParams = glassParams,
                                    onOpenChallenges = { navController.navigate(FrostRoute.QUESTS_CHALLENGES) },
                                    onOpenBadges = { navController.navigate(FrostRoute.QUESTS_BADGES) },
                                    onOpenArena = { navController.navigate(FrostRoute.QUESTS_ARENA) },
                                    onOpenInviteQr = { navController.navigate(FrostRoute.QUESTS_INVITE) }
                                )
                            }
                            composable(FrostRoute.TAB_HISTORY) {
                                HistoryScreen(
                                    state = historyState,
                                    subTab = historySubTab,
                                    glassParams = glassParams,
                                    onDeleteSession = viewModel::deleteSession
                                )
                            }
                            composable(FrostRoute.TAB_SETTINGS) {
                                SettingsScreen(
                                    prefs = prefs,
                                    allowedCount = allowedApps.size,
                                    glassParams = glassParams,
                                    onSelectTheme = viewModel::setBackdropTheme,
                                    onUpdateGlassTuning = viewModel::setGlassTuning,
                                    onOpenStore = { navController.navigate(FrostRoute.STORE_PRESETS) },
                                    onOpenPro = { navController.navigate(FrostRoute.STORE_PRO) },
                                    onOpenAuth = { navController.navigate(FrostRoute.ACCOUNT_AUTH) },
                                    onOpenPrivacyAudit = { navController.navigate(FrostRoute.PRIVACY_AUDIT) },
                                    onOpenCloudData = { navController.navigate(FrostRoute.CLOUD_ACCOUNT_DATA) },
                                    onEditAllowedApps = {
                                        viewModel.refreshInstalledApps()
                                        navController.navigate(FrostRoute.ALLOWED_APPS)
                                    }
                                )
                            }

                            // Section B: Capsule Deep-Dives
                            composable(
                                route = FrostRoute.CAPSULE_SONG_PATTERN,
                                arguments = listOf(
                                    navArgument("title") { type = NavType.StringType },
                                    navArgument("artist") { type = NavType.StringType }
                                )
                            ) { entry ->
                                val title = FrostRoute.decodeArg(entry.arguments?.getString("title").orEmpty())
                                val artist = FrostRoute.decodeArg(entry.arguments?.getString("artist").orEmpty())
                                SongDetailScreen(
                                    normalizedTitle = title,
                                    normalizedArtist = artist,
                                    allSessions = allSessions,
                                    glassParams = glassParams,
                                    onOpenArtist = { navController.navigate(FrostRoute.artistDetail(it)) }
                                )
                            }
                            composable(
                                route = FrostRoute.CAPSULE_ARTIST_PATTERN,
                                arguments = listOf(navArgument("artist") { type = NavType.StringType })
                            ) { entry ->
                                val artist = FrostRoute.decodeArg(entry.arguments?.getString("artist").orEmpty())
                                ArtistDetailScreen(
                                    normalizedArtist = artist,
                                    allSessions = allSessions,
                                    glassParams = glassParams,
                                    onOpenSong = { t, a -> navController.navigate(FrostRoute.songDetail(t, a)) }
                                )
                            }
                            composable(FrostRoute.CAPSULE_CALENDAR) {
                                StreakCalendarScreen(allSessions = allSessions, glassParams = glassParams)
                            }
                            composable(FrostRoute.CAPSULE_WRAPPED) {
                                WrappedStudioScreen(
                                    state = capsuleState,
                                    displayName = prefs.displayName,
                                    theme = prefs.backdropTheme,
                                    glassParams = glassParams
                                )
                            }
                            composable(FrostRoute.CAPSULE_LIVE) {
                                LiveNowPlayingScreen(activeTrack = capsuleState.activeTrack, glassParams = glassParams)
                            }

                            // Section C: Gamification & Arena Previews
                            composable(FrostRoute.QUESTS_CHALLENGES) {
                                ChallengesScreen(challenges = gamification.challenges, glassParams = glassParams)
                            }
                            composable(FrostRoute.QUESTS_BADGES) {
                                BadgeVaultScreen(badges = gamification.badges, glassParams = glassParams)
                            }
                            composable(FrostRoute.QUESTS_ARENA) {
                                FrostArenaScreen(
                                    prefs = prefs,
                                    capsule = capsuleState,
                                    gamification = gamification,
                                    onlineConfig = onlineConfig,
                                    glassParams = glassParams
                                )
                            }
                            composable(FrostRoute.QUESTS_INVITE) {
                                InviteQrScreen(prefs = prefs, glassParams = glassParams)
                            }

                            // Section D: Store, Account & Privacy
                            composable(FrostRoute.STORE_PRESETS) {
                                FrostStoreScreen(
                                    activeTheme = prefs.backdropTheme,
                                    onlineConfig = onlineConfig,
                                    glassParams = glassParams,
                                    onSelectBuiltInTheme = viewModel::setBackdropTheme
                                )
                            }
                            composable(FrostRoute.STORE_PRO) {
                                FrostProScreen(onlineConfig = onlineConfig, glassParams = glassParams)
                            }
                            composable(FrostRoute.ACCOUNT_AUTH) {
                                AuthEntryScreen(prefs = prefs, onlineConfig = onlineConfig, glassParams = glassParams)
                            }
                            composable(FrostRoute.PRIVACY_AUDIT) {
                                PrivacyAuditScreen(
                                    allowedCount = allowedApps.size,
                                    onlineConfig = onlineConfig,
                                    glassParams = glassParams
                                )
                            }
                            composable(FrostRoute.CLOUD_ACCOUNT_DATA) {
                                CloudAccountDataScreen(
                                    prefs = prefs,
                                    glassParams = glassParams,
                                    onExportJson = viewModel::exportListeningJson,
                                    onWipeAllData = viewModel::wipeAllData,
                                    onClearCloudAccount = viewModel::clearCloudAccountPreservingLocal
                                )
                            }
                            composable(FrostRoute.ALLOWED_APPS) {
                                AllowedAppsScreen(
                                    allowedApps = allowedApps,
                                    installedApps = installedApps,
                                    isLoadingApps = isLoadingApps,
                                    glassParams = glassParams,
                                    onToggleApp = viewModel::toggleAllowedApp
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
