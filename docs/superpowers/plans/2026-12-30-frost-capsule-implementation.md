# FrostCapsule Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Build FrostCapsule, a privacy-first Android 14+ application that tracks listening sessions from user-allowlisted music apps and KDE Connect (`org.kde.kdeconnect_tp`) in an upgraded Spotify Sound Capsule UI rendered with Snell's Law Crystal Frost glass shaders.

**Architecture:** Pure event-driven `NotificationListenerService` + `MediaSessionManager` observer filters packages on line 1 against a volatile user allowlist, feeds a deterministic pure-Kotlin playback state machine (`SessionTrackerEngine`) using monotonic `SystemClock.elapsedRealtime()` deltas (zero polling, zero `WakeLock`), and stores sessions in local Room SQLite. The Jetpack Compose UI renders a two-tier `rememberGraphicsLayer()` capture pipeline with Android 14 AGSL `RuntimeShader` + `RenderEffect` to bend both the animated crimson-wave wallpaper and live scrolling list content through curved glass bevels using Snell's Law refraction.

**Tech Stack:** Kotlin 2.1.0, AGP 8.7.3, Gradle 8.11.1, Jetpack Compose (Material 3, `HorizontalPager`, `rememberGraphicsLayer`), Android 14 AGSL `RuntimeShader` + `RenderEffect`, Room + KSP, DataStore Preferences, JUnit4 + Robolectric + Coroutines Test.

**Spec:** [2026-12-30-frost-capsule-design.md](file:///d:/Timepass/docs/superpowers/specs/2026-12-30-frost-capsule-design.md)

## Global Constraints

- `minSdk = 33`, `compileSdk = 35`, `targetSdk = 35` (native AGSL `RuntimeShader` + `RenderEffect` across API 33–35), with explicit `org.jetbrains.kotlin.plugin.compose` for Kotlin 2.1.0.
- Allow standard `android.permission.INTERNET` strictly for opt-in online ecosystem services (disabled by default); omit `android.permission.ACCESS_NETWORK_STATE`, `android.permission.QUERY_ALL_PACKAGES`, advertising SDKs, and background telemetry.
- Line-1 allowlist guard: discard any notification or `MediaController` whose `packageName` is not in the user's allowlist before reading `extras`, `title`, `text`, or `MediaMetadata`; never upload raw notification content.
- Zero polling timers, zero coroutine ticker loops, zero `PARTIAL_WAKE_LOCK`; compute active duration strictly from `SystemClock.elapsedRealtime()` state-transition deltas.
- Single global active playback arbiter: never double-count concurrent phone + KDE Connect playback for the same track; attribute matching concurrent streams to `SourceType.KDE_CONNECT`.
- Two-tier `rememberGraphicsLayer()` capture so floating glass pills refract live scrolling content without recursive self-sampling.
- Offline core must remain 100% functional without sign-in or internet, and cloud account deletion must preserve offline access.

## Review Focus

- **KDE Connect combined or malformed extras:** `EXTRA_TITLE` holding `"Artist - Title"` or `"Title - Artist"`, missing `EXTRA_TEXT`, or localized/empty `Notification.actions` when no `MediaSession` is attached -> tested in Task 3 & Task 4.
- **Midnight & clock-edge sessions:** Sessions crossing `23:55 -> 00:05`, non-monotonic/zero delta safety, and consecutive-day streak math across month boundaries -> tested in Task 2 & Task 3.
- **Non-allowlisted sensitive notifications mid-playback:** WhatsApp/OTP/banking notifications posted/removed while music plays must leave the active music session untouched and write zero DB rows -> tested in Task 3 & Task 4.
- **Concurrent Spotify Connect + KDE Connect duplicate:** Both `com.spotify.music` and `org.kde.kdeconnect_tp` playing same song (including minor `"feat."`/whitespace diffs) must merge into 1 `KDE_CONNECT` session -> tested in Task 3.
- **Empty DB, zero-duration tracks & ungranted permission states:** Capsule metrics, percentages, histograms, JSON export, and manifest permission checks must remain crash-free with zero division-by-zero -> tested in Task 1, Task 2 & Task 6.

---

## File Structure Overview

- `gradle/libs.versions.toml`, `build.gradle.kts`, `settings.gradle.kts`, `app/build.gradle.kts`, `gradle/wrapper/*` — Project & dependency configuration.
- `app/src/main/AndroidManifest.xml` — Zero-internet manifest, `<queries>` launcher intent, `MediaNotificationListenerService`, `BootRebindReceiver`.
- `app/src/main/java/com/frostcapsule/FrostCapsuleApp.kt` — Application class, Room/DB/Tracker graph, `requestRebind()`.
- `app/src/main/java/com/frostcapsule/data/model/*` — `SourceType`, `TimeframeFilter`, `BackdropTheme`, `ListeningSessionEntity`, `AllowedAppEntity`, aggregation DTOs.
- `app/src/main/java/com/frostcapsule/data/local/*` — `FrostDatabase`, `ListeningSessionDao`, `AllowedAppDao`, `UserPreferencesRepository`, `ListeningJsonExporter`, `StreakCalculator`.
- `app/src/main/java/com/frostcapsule/tracking/*` — `TrackMetadataNormalizer`, `PlaybackSignal`, `ActiveTrackSnapshot`, `SessionTrackerEngine`, `MediaNotificationListenerService`, `BootRebindReceiver`, `InstalledAppRepository`.
- `app/src/main/res/raw/crystal_frost.agsl`, `app/src/main/res/raw/liquid_backdrop.agsl` — AGSL Snell's Law refraction & animated wave shaders.
- `app/src/main/java/com/frostcapsule/ui/glass/*` — `BackdropCaptureScope`, `CrystalFrostCard`, `CrystalFrostFloatingPill`, `LiquidBackdropCanvas`, `GlassShaderParams`.
- `app/src/main/java/com/frostcapsule/ui/screens/*` — `SetupScreen`, `CapsuleScreen`, `CapsuleStoryPager`, `HistoryScreen`, `SettingsScreen`.
- `app/src/main/java/com/frostcapsule/ui/FrostCapsuleViewModel.kt`, `MainActivity.kt` — State holder, navigation, floating bottom pill.

---

### Task 1: Project Scaffold, Gradle Setup & Privacy Manifest Guard

**Files:**
- Create: `settings.gradle.kts`, `build.gradle.kts`, `gradle/libs.versions.toml`, `gradle.properties`, `gradle/wrapper/gradle-wrapper.properties`, `gradlew`, `gradlew.bat`, `local.properties`
- Create: `app/build.gradle.kts`, `app/src/main/AndroidManifest.xml`
- Create: `app/src/main/java/com/frostcapsule/FrostCapsuleApp.kt`, `app/src/main/res/values/strings.xml`, `app/src/main/res/values/themes.xml`
- Test: `app/src/test/java/com/frostcapsule/PrivacyManifestTest.kt`

**Interfaces:**
- Produces: Gradle Android module `:app` (`applicationId = "com.frostcapsule"`, `minSdk = 33`, `compileSdk = 35`, `targetSdk = 35`, Compose + Room + KSP + Coroutines + Robolectric test harness) and `FrostCapsuleApp` base singleton locator.

- [ ] **Step 1: Initialize git repository & Gradle wrapper files**
  Create `gradle/wrapper/gradle-wrapper.properties` pointing to `gradle-8.11.1-bin.zip`, `gradlew` / `gradlew.bat` (or generate via `gradle wrapper` / copy from cached dist), `local.properties` with `sdk.dir=d\\:\\\\android_sdk`, and `gradle.properties` (`android.useAndroidX=true`, `kotlin.code.style=official`, `org.gradle.jvmargs=-Xmx2048m`).

- [ ] **Step 2: Configure `gradle/libs.versions.toml`, root `build.gradle.kts`, `settings.gradle.kts`, and `app/build.gradle.kts`**
  Pin AGP `8.7.3`, Kotlin `2.1.0`, KSP `2.1.0-1.0.29`, Compose BOM `2024.12.01`, Room `2.6.1`, DataStore `1.1.1`, Navigation Compose `2.8.5`, Lifecycle `2.8.7`, Coroutines `1.9.0`, JUnit `4.13.2`, Robolectric `4.14.1`, AndroidX Test Core `1.6.1`. Enable `buildFeatures { compose = true }` and `testOptions { unitTests.isIncludeAndroidResources = true }`.

- [ ] **Step 3: Write failing manifest privacy test in `app/src/test/java/com/frostcapsule/PrivacyManifestTest.kt`**
```kotlin
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PrivacyManifestTest {
    @Test
    fun manifest_allowsOptionalInternetAndOmitsInvasivePermissions() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val pkgInfo = context.packageManager.getPackageInfo(
            context.packageName,
            PackageManager.GET_PERMISSIONS
        )
        val requested = pkgInfo.requestedPermissions?.toSet().orEmpty()
        assertTrue(Manifest.permission.INTERNET in requested)
        assertFalse(Manifest.permission.ACCESS_NETWORK_STATE in requested)
        assertFalse(Manifest.permission.QUERY_ALL_PACKAGES in requested)
        assertFalse(Manifest.permission.READ_CONTACTS in requested)
        assertFalse(Manifest.permission.READ_SMS in requested)
        assertFalse(Manifest.permission.ACCESS_FINE_LOCATION in requested)
    }
}
```

- [ ] **Step 4: Run test to verify it fails**
  Run: `.\gradlew.bat :app:testDebugUnitTest --tests "com.frostcapsule.PrivacyManifestTest"`
  Expected: FAIL (missing `AndroidManifest.xml` / `FrostCapsuleApp`).

- [ ] **Step 5: Create `AndroidManifest.xml`, `OnlineEcosystemConfig.kt`, and `FrostCapsuleApp.kt`**
  - `AndroidManifest.xml`: declare `<queries>` with `ACTION_MAIN` + `CATEGORY_LAUNCHER`; include `INTERNET` for opt-in services while omitting `ACCESS_NETWORK_STATE`, `QUERY_ALL_PACKAGES`, contacts/SMS/location; declare `FrostCapsuleApp`, `RECEIVE_BOOT_COMPLETED` (for `BootRebindReceiver`), `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` (optional settings intent only).
  - `OnlineEcosystemConfig`: `data class OnlineEcosystemConfig(val onlineFeaturesEnabled: Boolean = false, val supabaseConfigured: Boolean = false)` (offline-first default = `false`, no background data collection).
  - `FrostCapsuleApp`: `Application` class initializing app container stub and calling `requestListenerRebind(context)`.

- [ ] **Step 6: Run test and verify it passes**
  Run: `.\gradlew.bat :app:testDebugUnitTest --tests "com.frostcapsule.PrivacyManifestTest"`
  Expected: PASS.

- [ ] **Step 7: Commit**
```bash
git init
git add .
git commit -m "chore: scaffold FrostCapsule Android 14 project with zero-network manifest"
```

---

### Task 2: Local Storage (Room Database, Migrations, Identity, Aggregates, Preferences & JSON Export)

**Files:**
- Create: `app/src/main/java/com/frostcapsule/data/model/Enums.kt`
- Create: `app/src/main/java/com/frostcapsule/data/model/ListeningSessionEntity.kt`
- Create: `app/src/main/java/com/frostcapsule/data/model/DailyAggregateEntity.kt`
- Create: `app/src/main/java/com/frostcapsule/data/model/AllowedAppEntity.kt`
- Create: `app/src/main/java/com/frostcapsule/data/model/CapsuleStatsModels.kt`
- Create: `app/src/main/java/com/frostcapsule/data/local/ListeningSessionDao.kt`
- Create: `app/src/main/java/com/frostcapsule/data/local/DailyAggregateDao.kt`
- Create: `app/src/main/java/com/frostcapsule/data/local/AllowedAppDao.kt`
- Create: `app/src/main/java/com/frostcapsule/data/local/FrostDatabase.kt`
- Create: `app/src/main/java/com/frostcapsule/data/local/StreakCalculator.kt`
- Create: `app/src/main/java/com/frostcapsule/data/local/UserPreferencesRepository.kt`
- Create: `app/src/main/java/com/frostcapsule/data/local/ListeningJsonExporter.kt`
- Test: `app/src/test/java/com/frostcapsule/data/StreakCalculatorTest.kt`
- Test: `app/src/test/java/com/frostcapsule/data/ListeningSessionDaoTest.kt`
- Test: `app/src/test/java/com/frostcapsule/data/ListeningJsonExporterTest.kt`

**Interfaces:**
- Produces:
  - `enum class SourceType { PHONE, KDE_CONNECT }`
  - `enum class SyncState { LOCAL_ONLY, PENDING_SYNC, SYNCED }`
  - `enum class TimeframeFilter(val label: String, val daysBack: Int?)` (`TODAY`, `SEVEN_DAYS`, `THIRTY_DAYS`, `ALL_TIME`)
  - `enum class BackdropTheme(val displayName: String)` (`CRIMSON_WAVE`, `SAPPHIRE_DEEP`, `OBSIDIAN_AURORA`, `EMERALD_PRISM`)
  - `ListeningSessionEntity(..., clientSessionUuid: String, syncState: SyncState)`, `DailyAggregateEntity(...)`, `AllowedAppEntity(packageName, displayLabel, addedAtEpochMs)`
  - `FrostDatabase` with `exportSchema = true` (KSP `room.schemaLocation` configured in `app/build.gradle.kts`) and explicit `MIGRATION_1_2` migration scaffold/testability.
  - `UserPreferencesRepository` preserving stable `localProfileId` (UUID), optional `cloudUserId: String?`, `cloudSyncEnabled: Boolean = false`, glass shader params, theme preset ID, and `clearCloudIdentityPreservingLocalData()`.
  - `ListeningSessionDao`: `insertOrUpdate(entity): Long`, `observeSummary(sinceEpochMs)`, `observeTopSongs(sinceEpochMs, limit)`, `observeTopArtists(sinceEpochMs, limit)`, `observeSourceBreakdown(sinceEpochMs)`, `observeHourlyHistogram(sinceEpochMs)`, `observeDistinctDayKeys(sinceEpochMs)`, `observeRecentSessions(sinceEpochMs, sourceFilter, query)`, `getAllOnce(): List<ListeningSessionEntity>`, `deleteById(id: Long)`, `deleteAll()`
  - `AllowedAppDao`: `observeAll(): Flow<List<AllowedAppEntity>>`, `getAllPackages(): List<String>`, `upsert(app)`, `deleteByPackage(packageName)`
  - `StreakCalculator.computeCurrentStreak(dayKeys: List<String>, today: LocalDate): Int`
  - `ListeningJsonExporter.toJson(sessions: List<ListeningSessionEntity>, exportedAtIso: String): String`

- [ ] **Step 1: Write failing tests for streak math, Room DAO queries, and JSON exporter**
  - `StreakCalculatorTest`: consecutive days across month boundary (`2026-11-29`, `2026-11-30`, `2026-12-01`), streak still alive if latest play was yesterday vs broken if gap >= 2 days, empty list returns `0`.
  - `ListeningSessionDaoTest` (Robolectric in-memory Room DB): inserts phone + `KDE_CONNECT` rows, verifies `observeTopSongs` sums `countedAsPlay` and `listenedMs` per normalized `(trackTitle, artistName)` (ignoring non-counted skips `<30s` in play count while preserving listened ms), verifies `observeSourceBreakdown` splits `PHONE` vs `KDE_CONNECT`, verifies `deleteAll()` leaves 0 rows.
  - `ListeningJsonExporterTest`: empty list produces valid JSON `{ "schemaVersion": 1, "sessionCount": 0, "sessions": [] }` without throwing; populated list escapes quotes cleanly.

- [ ] **Step 2: Run tests to verify they fail**
  Run: `.\gradlew.bat :app:testDebugUnitTest --tests "com.frostcapsule.data.*"`
  Expected: FAIL (classes unresolved).

- [ ] **Step 3: Implement model classes, Room entities/DAOs/DB, `StreakCalculator`, `UserPreferencesRepository`, and `ListeningJsonExporter`**
  - Store normalized keys (`normalizedTitle`, `normalizedArtist`) alongside display `trackTitle`/`artistName` in `ListeningSessionEntity` with indices on `dayKey`, `startedAtEpochMs`, `(normalizedTitle, normalizedArtist)`, and `sourceType`.
  - Use `UserPreferencesRepository` (DataStore `preferencesDataStore("frost_prefs")`) for `refractionStrength: Float` (default `1.0f`), `ior: Float` (default `1.52f`), `frostDiffusion: Float` (default `0.55f`), `backdropTheme: BackdropTheme` (default `CRIMSON_WAVE`), and `onboardingCompleted: Boolean`.

- [ ] **Step 4: Run tests to verify they pass**
  Run: `.\gradlew.bat :app:testDebugUnitTest --tests "com.frostcapsule.data.*"`
  Expected: PASS.

- [ ] **Step 5: Commit**
```bash
git add app/src/main/java/com/frostcapsule/data app/src/test/java/com/frostcapsule/data
git commit -m "feat: add local Room storage, streak calculator, preferences, and JSON exporter"
```

---

### Task 3: Pure-Kotlin Playback Tracking Engine, Cross-Package Arbiter & KDE Connect Parser

**Files:**
- Create: `app/src/main/java/com/frostcapsule/tracking/TrackMetadataNormalizer.kt`
- Create: `app/src/main/java/com/frostcapsule/tracking/PlaybackSignal.kt`
- Create: `app/src/main/java/com/frostcapsule/tracking/SessionTrackerEngine.kt`
- Test: `app/src/test/java/com/frostcapsule/tracking/TrackMetadataNormalizerTest.kt`
- Test: `app/src/test/java/com/frostcapsule/tracking/SessionTrackerEngineTest.kt`

**Interfaces:**
- Consumes: `SourceType`, `ListeningSessionEntity` (Task 2).
- Produces:
  - `data class PlaybackSignal(val packageName: String, val rawTitle: String, val rawArtist: String, val albumName: String, val isPlaying: Boolean, val durationMs: Long, val positionMs: Long?, val isFromMediaSession: Boolean, val eventElapsedMs: Long, val eventEpochMs: Long)`
  - `data class ActiveTrackSnapshot(val trackTitle: String, val artistName: String, val albumName: String, val sourceType: SourceType, val packageName: String, val isPlaying: Boolean, val startedAtElapsedMs: Long, val accumulatedBeforeCurrentPlayMs: Long, val durationMs: Long)`
  - `fun interface SessionPersistenceSink { suspend fun saveSession(session: ListeningSessionEntity) }` (or synchronous callback interface `(ListeningSessionEntity) -> Unit` wrapped by listener IO dispatcher)
  - `class SessionTrackerEngine(private val onSessionFinalized: (ListeningSessionEntity) -> Unit, private val zoneIdProvider: () -> ZoneId = { ZoneId.systemDefault() })`:
    - `fun updateAllowedPackages(packages: Set<String>)`
    - `fun onPlaybackSignal(signal: PlaybackSignal)`
    - `fun onSourceRemoved(packageName: String, eventElapsedMs: Long, eventEpochMs: Long)`
    - `fun onShutdownFlush(eventElapsedMs: Long, eventEpochMs: Long)`
    - `fun currentSnapshot(): ActiveTrackSnapshot?`

- [ ] **Step 1: Write failing unit tests covering all tracking & Review Focus cases**
  - `TrackMetadataNormalizerTest`:
    - Splits `"CRXSXDE - HARDCORE FREAK"` with blank artist into `title="HARDCORE FREAK"`, `artist="CRXSXDE"` (and handles `"Song — Artist"` em-dash).
    - Normalizes `"Song (feat. Artist B)"` / extra spaces cleanly into stable `NormalizedTrackKey`.
  - `SessionTrackerEngineTest` (all 8 core scenarios + Review Focus):
    1. **Allowlist line-1 isolation**: WhatsApp (`com.whatsapp`) signal arriving while Spotify is playing is ignored immediately, active Spotify session continues uninterrupted, zero finalized rows emitted for WhatsApp.
    2. **30s / 50% play threshold**: 20s listen before skip -> `countedAsPlay = false` (still records `listenedMs = 20_000`); 45s listen -> `countedAsPlay = true`; 25s of 40s interlude (`>= 50%`) -> `countedAsPlay = true`.
    3. **Pause & seek deduplication**: Play 20s -> pause 2m -> resume same song 25s -> change song => emits 1 session with `listenedMs = 45_000`, `countedAsPlay = true`. Pause > 10m closes old session and starts new one.
    4. **Concurrent Spotify Connect + KDE Connect deduplication**: `com.spotify.music` plays `"Track A"` + `org.kde.kdeconnect_tp` also reports `"Track A"` simultaneously -> merges into 1 active session with `sourceType = SourceType.KDE_CONNECT`, borrowing `durationMs = 210_000` from Spotify's `MediaSession`, emitting exact wall-clock `listenedMs` (never 2x).
    5. **Repeat-One loop detection**: `positionMs` advances to `175_000 / 180_000` then wraps to `1_200` on same track -> finalizes loop #1 (`countedAsPlay = true`) and starts loop #2 fresh; also tests position-less KDE Connect notification re-post after `>= 85%` duration.
    6. **Stale-session safety cap**: Unclosed segment with unknown duration running 40 minutes without updates clamps segment delta to `15 * 60_000L` (`900_000ms`), never adding fake hours.
    7. **Midnight crossing**: Session starting at `2026-12-30T23:55:00` and ending at `00:05:00` records valid positive `listenedMs = 600_000`, `dayKey = "2026-12-30"`, `hourOfDay = 23`.
    8. **Shutdown flush**: `onShutdownFlush` persists currently accumulated active session safely.

- [ ] **Step 2: Run tests to verify they fail**
  Run: `.\gradlew.bat :app:testDebugUnitTest --tests "com.frostcapsule.tracking.*"`
  Expected: FAIL (classes not implemented).

- [ ] **Step 3: Implement `TrackMetadataNormalizer`, `PlaybackSignal`, and `SessionTrackerEngine`**
  Implement exact state machine, single-arbiter cross-package merging, loop rollover detection, stale segment clamping, and monotonic `elapsedMs` guard (`coerceAtLeast(0L)`).

- [ ] **Step 4: Run tests to verify they pass**
  Run: `.\gradlew.bat :app:testDebugUnitTest --tests "com.frostcapsule.tracking.*"`
  Expected: PASS.

- [ ] **Step 5: Commit**
```bash
git add app/src/main/java/com/frostcapsule/tracking app/src/test/java/com/frostcapsule/tracking
git commit -m "feat: implement playback tracking state machine, KDE Connect parser, and cross-app deduplication"
```

---

### Task 4: Android `NotificationListenerService`, `MediaSession` Bridge & Installed App Picker

**Files:**
- Create: `app/src/main/java/com/frostcapsule/tracking/NotificationPlaybackExtractor.kt`
- Create: `app/src/main/java/com/frostcapsule/tracking/MediaNotificationListenerService.kt`
- Create: `app/src/main/java/com/frostcapsule/tracking/BootRebindReceiver.kt`
- Create: `app/src/main/java/com/frostcapsule/tracking/InstalledAppRepository.kt`
- Modify: `app/src/main/AndroidManifest.xml` (register `MediaNotificationListenerService` and `BootRebindReceiver`)
- Modify: `app/src/main/java/com/frostcapsule/FrostCapsuleApp.kt` (wire DB, engine, `StateFlow<ActiveTrackSnapshot?>`, `requestRebind()`)
- Test: `app/src/test/java/com/frostcapsule/tracking/NotificationPlaybackExtractorTest.kt`

**Interfaces:**
- Consumes: `SessionTrackerEngine`, `PlaybackSignal`, `AllowedAppDao`, `ListeningSessionDao` (Tasks 2–3).
- Produces:
  - `NotificationPlaybackExtractor.extract(sbn: StatusBarNotification, elapsedMs: Long, epochMs: Long): PlaybackSignal?`
  - `MediaNotificationListenerService`: binds `MediaSessionManager.OnActiveSessionsChangedListener`, registers `MediaController.Callback` for allowlisted packages only, syncs `volatile Set<String> allowedPackages` from `AllowedAppDao`, exposes `LivePlaybackBridge.activeTrack: StateFlow<ActiveTrackSnapshot?>`.
  - `InstalledAppRepository.loadLaunchableApps(): List<InstalledAppInfo>` (`packageName`, `label`, `isSuggestedMusicOrKde`, `icon: Drawable?`).

- [ ] **Step 1: Write failing tests for `NotificationPlaybackExtractor` (Robolectric)**
  - Extracts KDE Connect (`org.kde.kdeconnect_tp`) `EXTRA_TITLE` + `EXTRA_TEXT` + `"Pause"` action -> `isPlaying = true`.
  - `"Play"` action -> `isPlaying = false`.
  - Combined `"Artist - Track"` in `EXTRA_TITLE` with empty `EXTRA_TEXT` -> parsed cleanly.
  - Non-media / empty-title notification returns `null`.

- [ ] **Step 2: Run test to verify it fails**
  Run: `.\gradlew.bat :app:testDebugUnitTest --tests "com.frostcapsule.tracking.NotificationPlaybackExtractorTest"`
  Expected: FAIL.

- [ ] **Step 3: Implement `NotificationPlaybackExtractor`, `MediaNotificationListenerService`, `BootRebindReceiver`, `InstalledAppRepository`, and update `AndroidManifest.xml` + `FrostCapsuleApp.kt`**
  - Put `if (sbn.packageName !in allowedPackages) return` as the very first statement of `onNotificationPosted` and `onNotificationRemoved`, and filter `controllers` by `controller.packageName in allowedPackages` before calling `controller.metadata` or registering callbacks.
  - Register `MediaNotificationListenerService` with `BIND_NOTIFICATION_LISTENER_SERVICE` and `BootRebindReceiver` with `BOOT_COMPLETED`.
  - Write finalized sessions to `ListeningSessionDao` via a `SupervisorJob() + Dispatchers.IO` scope owned by the service.

- [ ] **Step 4: Run tests to verify they pass**
  Run: `.\gradlew.bat :app:testDebugUnitTest --tests "com.frostcapsule.tracking.*"`
  Expected: PASS.

- [ ] **Step 5: Commit**
```bash
git add app/src/main/AndroidManifest.xml app/src/main/java/com/frostcapsule app/src/test/java/com/frostcapsule/tracking
git commit -m "feat: wire Android NotificationListenerService, MediaSession tracking, and launcher app discovery"
```

---

### Task 5: Crystal Frost Snell's Law AGSL Shaders & Two-Tier `GraphicsLayer` UI System

**Files:**
- Create: `app/src/main/res/raw/crystal_frost.agsl`
- Create: `app/src/main/res/raw/liquid_backdrop.agsl`
- Create: `app/src/main/java/com/frostcapsule/ui/glass/GlassShaderParams.kt`
- Create: `app/src/main/java/com/frostcapsule/ui/glass/LiquidBackdropCanvas.kt`
- Create: `app/src/main/java/com/frostcapsule/ui/glass/CrystalFrostSurface.kt`
- Create: `app/src/main/java/com/frostcapsule/ui/theme/FrostTheme.kt`
- Test: `app/src/test/java/com/frostcapsule/ui/GlassShaderParamsTest.kt`

**Interfaces:**
- Consumes: `BackdropTheme` (Task 2).
- Produces:
  - `data class GlassShaderParams(val ior: Float = 1.52f, val refractionStrength: Float = 1.0f, val frostDiffusion: Float = 0.55f, val cornerRadiusDp: Float = 26f, val bevelWidthDp: Float = 18f)` with `sanitized()` clamping `ior` to `[1.10f, 2.00f]`, `refractionStrength` to `[0f, 2f]`, `frostDiffusion` to `[0f, 1f]`.
  - `CrystalThemePreset` (`id`, `displayName`, `paletteStops`, `isBuiltIn`, `cachedJsonPath`) + `ThemePresetRepository` (loads offline built-in presets with local file cache hook for downloadable Frost Store presets).
  - `BackdropState` (`wallpaperLayer: GraphicsLayer`, `floatingUnderlayLayer: GraphicsLayer`) + `CompositionLocalProvider(LocalBackdropState)`
  - `@Composable fun LiquidBackdropCanvas(theme: BackdropTheme, modifier: Modifier, content: @Composable () -> Unit)`
  - `@Composable fun CrystalFrostCard(modifier: Modifier, params: GlassShaderParams, content: @Composable BoxScope.() -> Unit)` (refract `wallpaperLayer`)
  - `@Composable fun CrystalFrostFloatingPill(modifier: Modifier, params: GlassShaderParams, content: @Composable BoxScope.() -> Unit)` (refract `floatingUnderlayLayer` for live scrolling content underneath!)

- [ ] **Step 1: Write failing test for `GlassShaderParams` optical math & clamping**
  Verify `eta = 1.0f / ior` bounds, zero-dimension guard (`width <= 0 || height <= 0` safely skips shader uniform division by zero), and theme palette stops for all 4 `BackdropTheme` values.

- [ ] **Step 2: Run test to verify it fails**
  Run: `.\gradlew.bat :app:testDebugUnitTest --tests "com.frostcapsule.ui.GlassShaderParamsTest"`
  Expected: FAIL.

- [ ] **Step 3: Author `crystal_frost.agsl`, `liquid_backdrop.agsl`, `CrystalFrostSurface.kt`, `LiquidBackdropCanvas.kt`, and `FrostTheme.kt`**
  - `crystal_frost.agsl`:
    1. Compute `sdRoundedBox` distance `d` and analytical 2D outward edge normal `n2d`.
    2. Map `-bevelWidth < d <= 0` to convex surface slope `s`, build 3D normal `N = normalize(vec3(n2d * s, sqrt(max(0.001, 1.0 - s*s))))`.
    3. Compute Snell's Law refracted rays `refract(vec3(0,0,-1), N, etaR/G/B)` with `etaG = 1.0 / ior`, `etaR = 1.0 / (ior - 0.025)`, `etaB = 1.0 / (ior + 0.035)` and displace sample coordinates of `uniform shader backdrop`.
    4. Blend crisp refracted bezel with 9-tap Gaussian-weighted frosted sample inside flat interior (`d < -bevelWidth`) controlled by `frostDiffusion`.
    5. Apply Fresnel rim glow + top-left/bottom-right specular highlight + subtle glass tint (`0.10` white/theme tint + crisp `1px` edge stroke) for high text contrast.
  - `CrystalFrostCard` & `CrystalFrostFloatingPill`: measure `positionInRoot()` and `size`, translate the corresponding `GraphicsLayer` (`wallpaperLayer` or `floatingUnderlayLayer`) into local coordinates inside a clipped draw layer wrapped with `RenderEffect.createRuntimeShaderEffect(shader, "backdrop")`, then draw foreground Compose content cleanly above it (zero recursion).

- [ ] **Step 4: Run test to verify it passes**
  Run: `.\gradlew.bat :app:testDebugUnitTest --tests "com.frostcapsule.ui.GlassShaderParamsTest"`
  Expected: PASS.

- [ ] **Step 5: Commit**
```bash
git add app/src/main/res/raw app/src/main/java/com/frostcapsule/ui/glass app/src/main/java/com/frostcapsule/ui/theme app/src/test/java/com/frostcapsule/ui
git commit -m "feat: add AGSL Snell's Law Crystal Frost shader and two-tier GraphicsLayer capture"
```

---

### Task 6: Capsule Screens, Setup, History, Settings & Final Build Verification

**Files:**
- Create: `app/src/main/java/com/frostcapsule/ui/FrostCapsuleViewModel.kt`
- Create: `app/src/main/java/com/frostcapsule/ui/screens/SetupScreen.kt`
- Create: `app/src/main/java/com/frostcapsule/ui/screens/CapsuleScreen.kt`
- Create: `app/src/main/java/com/frostcapsule/ui/screens/CapsuleStoryPager.kt`
- Create: `app/src/main/java/com/frostcapsule/ui/screens/HistoryScreen.kt`
- Create: `app/src/main/java/com/frostcapsule/ui/screens/SettingsScreen.kt`
- Create: `app/src/main/java/com/frostcapsule/MainActivity.kt`
- Test: `app/src/test/java/com/frostcapsule/ui/FrostCapsuleViewModelTest.kt`

**Interfaces:**
- Consumes: `ListeningSessionDao`, `AllowedAppDao`, `UserPreferencesRepository`, `ListeningJsonExporter`, `StreakCalculator`, `InstalledAppRepository`, `LivePlaybackBridge`, `CrystalFrostCard`, `CrystalFrostFloatingPill`, `LiquidBackdropCanvas` (Tasks 2, 4, 5).
- Produces: Complete runnable `MainActivity` with 3-tab floating Crystal Frost bottom pill (`Capsule`, `History`, `Settings`), first-run Setup gate, and `FrostCapsuleViewModel`.

- [ ] **Step 1: Write failing ViewModel tests (`FrostCapsuleViewModelTest`)**
  - Empty DB emits zeroed `CapsuleUiState` (0 minutes, 0 plays, 0 streak, empty lists, 0% share without NaN/crash).
  - Timeframe switch (`TODAY` -> `ALL_TIME`) updates summary & top lists.
  - Toggle allowlist app inserts/removes package in `AllowedAppDao`.
  - `wipeAllData()` clears all listening sessions while preserving user's allowlist & theme prefs.

- [ ] **Step 2: Run test to verify it fails**
  Run: `.\gradlew.bat :app:testDebugUnitTest --tests "com.frostcapsule.ui.FrostCapsuleViewModelTest"`
  Expected: FAIL.

- [ ] **Step 3: Implement `FrostCapsuleViewModel`, `SetupScreen`, `CapsuleScreen`, `CapsuleStoryPager`, `HistoryScreen`, `SettingsScreen`, and `MainActivity`**
  - `SetupScreen`: Privacy Pledge (offline-first default, local DB, allowlist-only, raw notifications never uploaded), Notification Access status + button (`Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS`), searchable App Allowlist Picker (Music apps & KDE Connect pinned first), **optional** Battery Optimization exemption shortcut (`ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS`, never blocks onboarding), and **Guest-First** entry button alongside optional Account/Online Services link.
  - `CapsuleScreen`: Top bar with Account/Guest status entry badge + Live "Now Tracking" mini-pill (`Phone` vs `Laptop · KDE Connect`), floating Timeframe `CrystalFrostFloatingPill` (`Today`, `7D`, `30D`, `All`), Hero Capsule Card (total minutes, total plays, active streak, phone/laptop split), 5-card `HorizontalPager` Capsule Stories (*Listening Pulse*, *Top Songs*, *Top Artists*, *Cross-Device Mix*, *Listening Clock* 24h histogram), plus Top Songs & Top Artists sections.
  - `HistoryScreen`: Scrollable play log / all songs / all artists underneath a floating search `CrystalFrostFloatingPill` + source filter chips (`All`, `Phone`, `Laptop · KDE Connect`) + delete single entry.
  - `SettingsScreen`: Manage Allowed Apps, Crystal Frost Tuner (downloadable/cached `CrystalThemePreset` picker, Refraction Strength, IOR, Frost Diffusion with live glass preview card), Online Account & Sync section (Guest status, opt-in Supabase entry point, Delete Cloud Account keeping offline data intact), Export JSON via SAF `ActivityResultContracts.CreateDocument("application/json")`, Wipe All Data confirmation dialog, Privacy Audit status card.
  - `MainActivity`: Edge-to-edge (`enableEdgeToEdge()`), wraps root in `LiquidBackdropCanvas`, records scrollable page body into `floatingUnderlayLayer` while floating top pills & bottom navigation `CrystalFrostFloatingPill` hover above it.

- [ ] **Step 4: Run full unit test suite & build debug APK**
  Run: `.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug`
  Expected: All unit tests PASS and `app/build/outputs/apk/debug/app-debug.apk` builds with exit code 0.

- [ ] **Step 5: Verify privacy & device check (if adb device attached)**
  Run: `d:\android_sdk\platform-tools\aapt2.exe` or `.\gradlew.bat :app:lintDebug` (or check APK permissions via `aapt` / `apkanalyzer` if available) and check `d:\android_sdk\platform-tools\adb.exe devices`.

- [ ] **Step 6: Commit**
```bash
git add app/src/main app/src/test
git commit -m "feat: implement FrostCapsule UI screens, Spotify Capsule stories, and glass tuner"
```

---

> **Completed Foundation (Tasks 1–6):** Tasks 1–6 below are implemented and verified (36/36 unit tests passing, `app-debug.apk` built on branch `frost-capsule-implementation`). Next milestone: **Phase 1B (Tasks 6A–6E)** — Unified Navigation Architecture & 22-Screen Crystal Frost Suite.

---

### Task 6A: Navigation Architecture, Local Profile/Avatar Persistence & Healthy XP/Badge Engine

**Files:**
- Create: `app/src/main/java/com/frostcapsule/ui/navigation/FrostRoute.kt`
- Create: `app/src/main/java/com/frostcapsule/data/model/GamificationModels.kt`
- Create: `app/src/main/java/com/frostcapsule/data/local/GamificationEngine.kt`
- Modify: `app/src/main/java/com/frostcapsule/OnlineEcosystemConfig.kt` (add `arenaOnlineEnabled`, `storeOnlineEnabled`, `playBillingConfigured` feature flags, all `false` by default)
- Modify: `app/src/main/java/com/frostcapsule/data/local/UserPreferencesRepository.kt` (persist `displayName`, `vibeTag`, `avatarShapeId`, `avatarHueIndex`, `avatarFrameId`, `unlockedBadgesJson`)
- Test: `app/src/test/java/com/frostcapsule/data/GamificationEngineTest.kt`
- Test: `app/src/test/java/com/frostcapsule/ui/FrostRouteTest.kt`

**Interfaces:**
- Produces:
  - Sealed `FrostRoute` graph covering all 22 destinations across Onboarding, 4 primary tabs (`Capsule`, `Quests`, `History`, `Settings`), Capsule deep-dives (`SongDetail`, `ArtistDetail`, `StreakCalendar`, `WrappedStudio`, `LiveNowPlaying`), Gamification/Arena (`XpHub`, `Challenges`, `BadgeVault`, `FrostArena`, `InviteQr`), and Store/Account/Privacy (`FrostStore`, `FrostPro`, `AuthEntry`, `PrivacyAudit`, `CloudAccountData`, `AllowedApps`), with URL-safe route encoding/decoding for song/artist arguments.
  - `GamificationEngine.evaluate(sessions: List<ListeningSessionEntity>, today: LocalDate)`: computes daily-capped XP (`<= 300 XP/day`, rewarding distinct tracks/artists, streaks, and KDE Connect plays — never uncapped AFK duration), level progression, daily/weekly challenges, and unlockable badges strictly from real Room data.

- [ ] **Step 1: Write failing tests (`GamificationEngineTest`, `FrostRouteTest`)**
  - Verify daily XP cap (`<= 300 XP/day`) even when 20 hours of sessions exist on one day.
  - Verify empty Room sessions produce `0 XP`, `Level 1`, `0 unlocked badges` (no mock achievements!).
  - Verify `FrostRoute.SongDetail` / `ArtistDetail` round-trips titles with spaces, slashes, and unicode cleanly.
- [ ] **Step 2: Run tests to verify RED**
- [ ] **Step 3: Implement `FrostRoute`, `GamificationModels`, `GamificationEngine`, feature flags, and profile/avatar persistence**
- [ ] **Step 4: Run tests to verify GREEN & commit**

---

### Task 6B: 5-Screen Guest-First Onboarding & Crystal Avatar Studio

**Files:**
- Create: `app/src/main/java/com/frostcapsule/ui/screens/onboarding/OnboardingFlow.kt` (implements `OnboardingWelcomeScreen`, `OnboardingPrivacyScreen`, `OnboardingPermissionsScreen`, `OnboardingAppsScreen`, `OnboardingProfileScreen` + `CrystalAvatarBadge` reusable composable)
- Create: `app/src/main/java/com/frostcapsule/ui/components/FrostCommonComponents.kt` (reusable `FrostTopBackBar`, `HonestPreviewBanner`, `FrostMetricChip` with 48dp touch targets & accessibility semantics)
- Test: `app/src/test/java/com/frostcapsule/ui/OnboardingFlowStateTest.kt`

- [ ] **Step 1: Write failing state/validation test for profile defaults & step progression**
- [ ] **Step 2: Run test to verify RED**
- [ ] **Step 3: Implement 5 connected onboarding screens with Back/Skip-as-Guest & live Avatar preview**
- [ ] **Step 4: Run tests to verify GREEN & commit**

---

### Task 6C: Capsule Deep-Dives (`SongDetail`, `ArtistDetail`, `StreakCalendar`, `LiveNowPlaying`, `WrappedStudio`)

**Files:**
- Create: `app/src/main/java/com/frostcapsule/ui/screens/capsule/SongDetailScreen.kt`
- Create: `app/src/main/java/com/frostcapsule/ui/screens/capsule/ArtistDetailScreen.kt`
- Create: `app/src/main/java/com/frostcapsule/ui/screens/capsule/StreakCalendarScreen.kt`
- Create: `app/src/main/java/com/frostcapsule/ui/screens/capsule/LiveNowPlayingScreen.kt`
- Create: `app/src/main/java/com/frostcapsule/ui/screens/capsule/WrappedStudioScreen.kt`
- Create: `app/src/main/java/com/frostcapsule/ui/screens/capsule/WrappedCardBitmapExporter.kt`
- Modify: `app/src/main/java/com/frostcapsule/ui/screens/CapsuleScreen.kt` (wire clickable Top Songs, Top Artists, Live Banner, Streak Calendar & Wrapped Studio tiles)
- Test: `app/src/test/java/com/frostcapsule/ui/CalendarHeatmapTest.kt`

- [ ] **Step 1: Write failing tests for monthly calendar grid & streak/day aggregation from Room sessions**
- [ ] **Step 2: Run tests to verify RED**
- [ ] **Step 3: Implement all 5 Capsule deep-dive screens using real Room data + FileProvider/MediaStore-free Bitmap Share Sheet export**
- [ ] **Step 4: Run tests to verify GREEN & commit**

---

### Task 6D: Gamification & Honest Arena (`XpHub`, `Challenges`, `BadgeVault`, `FrostArena`, `InviteQr`)

**Files:**
- Create: `app/src/main/java/com/frostcapsule/ui/screens/arena/XpHubScreen.kt`
- Create: `app/src/main/java/com/frostcapsule/ui/screens/arena/ChallengesScreen.kt`
- Create: `app/src/main/java/com/frostcapsule/ui/screens/arena/BadgeVaultScreen.kt`
- Create: `app/src/main/java/com/frostcapsule/ui/screens/arena/FrostArenaScreen.kt`
- Create: `app/src/main/java/com/frostcapsule/ui/screens/arena/InviteQrScreen.kt`
- Create: `app/src/main/java/com/frostcapsule/ui/screens/arena/SimpleQrMatrix.kt`
- Test: `app/src/test/java/com/frostcapsule/ui/SimpleQrMatrixTest.kt`

- [ ] **Step 1: Write failing test for deterministic QR/matrix pattern encoding of local profile code**
- [ ] **Step 2: Run test to verify RED**
- [ ] **Step 3: Implement `XpHub`, `Challenges`, `BadgeVault` (100% live local Room data) + `FrostArena` & `InviteQr` (with explicit Supabase Phase 2 pending banners and zero fake ranks/bots)**
- [ ] **Step 4: Run tests to verify GREEN & commit**

---

### Task 6E: Store, Account & Privacy Suite + Unified `NavHost` Integration & Full APK Verification

**Files:**
- Create: `app/src/main/java/com/frostcapsule/ui/screens/account/FrostStoreScreen.kt`
- Create: `app/src/main/java/com/frostcapsule/ui/screens/account/FrostProScreen.kt`
- Create: `app/src/main/java/com/frostcapsule/ui/screens/account/AuthEntryScreen.kt`
- Create: `app/src/main/java/com/frostcapsule/ui/screens/account/PrivacyAuditScreen.kt`
- Create: `app/src/main/java/com/frostcapsule/ui/screens/account/CloudAccountDataScreen.kt`
- Create: `app/src/main/java/com/frostcapsule/ui/screens/account/AllowedAppsScreen.kt`
- Modify: `app/src/main/java/com/frostcapsule/ui/screens/SettingsScreen.kt` (hub linking cleanly to Store, Pro, Auth, Privacy Audit, Cloud/Data, Allowed Apps)
- Modify: `app/src/main/java/com/frostcapsule/ui/FrostCapsuleViewModel.kt` (expose profile, avatar, gamification, song/artist detail, and calendar flows)
- Modify: `app/src/main/java/com/frostcapsule/MainActivity.kt` (replace single-tab switcher with `NavHost` over all 22 routes + shared hoisted 4-tab floating bottom pill & contextual top floating back bar)
- Test: `app/src/test/java/com/frostcapsule/ui/NavigationCompletenessTest.kt`

- [ ] **Step 1: Write failing test verifying all 22 `FrostRoute` entries have unique route patterns & reachable navigation helpers**
- [ ] **Step 2: Run test to verify RED**
- [ ] **Step 3: Implement all 6 Store/Account/Privacy screens + unified `NavHost` + `FrostCapsuleViewModel` bindings**
- [ ] **Step 4: Run full suite & assemble debug APK (`.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug --console=plain`)**
- [ ] **Step 5: Verify `aapt2 dump permissions` and commit**

---

## Ecosystem Roadmap (Phase 2–7: Tasks 7–12, Subsequent Milestones)

- **Task 7 (Phase 2 — Online Infrastructure):** Supabase Auth (Guest + Google + Email), PostgreSQL user profiles, opt-in cloud sync, RLS policies, cloud account deletion preserving offline usage.
- **Task 8 (Phase 3 — Frost Arena):** Global weekly/monthly, friends, artist, and regional leaderboards driven by precomputed aggregate scores and server-side score validation.
- **Task 9 (Phase 4 — Gamification):** Healthy-listening-capped XP & levels, daily/weekly challenges, badges, rank progression, seasonal rewards, shareable achievement cards.
- **Task 10 (Phase 5 — Frost Store & Pro):** Downloadable `CrystalThemePreset` packs, custom wallpapers/shaders, profile cosmetics, advanced insights & story customization, Pro entitlements.
- **Task 11 (Phase 6 — Payments & Revenue):** Google Play Billing (Pro Monthly ₹79 / Annual ₹499, one-time themes ₹29–149, voluntary support, disclosed affiliates, purchase restoration, expiry handling; payments never affect rankings).
- **Task 12 (Phase 7 — Production Readiness):** Security audit, PostgreSQL indexing, API rate limits, monitoring, offline/online conflict handling, load testing, Play Store release prep.

## Plan Self-Review Summary
- Spec coverage: All Phase 1 requirements + Tasks 1–6 roadmap modifications (optional `INTERNET` with offline-first default, stable IDs/migrations/aggregates, auth-independent tracker, zero raw-notification upload, cacheable theme presets, guest-first onboarding + account entry) mapped 1:1 to Tasks 1–6, with Phases 2–7 cleanly staged in Tasks 7–12.
- Every task includes TDD tests, exact interfaces, exact verification commands, and Review Focus edge cases.
