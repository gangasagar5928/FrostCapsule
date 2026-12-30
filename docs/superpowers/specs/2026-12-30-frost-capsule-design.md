# FrostCapsule — Offline-First Music Intelligence & Crystal Frost Ecosystem Design

## 1. Intent & Why

Build **FrostCapsule**, an offline-first, privacy-first Android application (API 33+, targeting Android 14+) that tracks music listening habits locally from user-allowlisted music apps and **KDE Connect** (`org.kde.kdeconnect_tp`), delivering an upgraded **Spotify Sound Capsule** experience in a **Crystal Frost / Liquid Glass** UI driven by **Snell's Law** refraction—with an **opt-in online ecosystem** (Supabase Auth/Sync, Frost Arena leaderboards, Gamification, Frost Store & Pro, Google Play Billing).

**Core principle:** The offline Personal Capsule (playback engine, Room history, statistics, Crystal Frost shaders, JSON export) must work 100% independently without registration or network access. Online ecosystem features are strictly opt-in, and deleting a cloud account deletes server-side data without interrupting offline app use.

---

## 2. Goals, Non-Goals & Anti-Goals

### Goals
- **Allowlist-only notification & media tracking:** Only read playback metadata from packages explicitly approved by the user; ignore all other notifications before reading any content.
- **KDE Connect laptop playback tracking:** Detect and attribute music mirrored from the user's laptop via `org.kde.kdeconnect_tp` alongside native phone players (Spotify, YouTube Music, Apple Music, etc.).
- **Upgraded Spotify Capsule insights:** Total minutes listened, play counts per song, Top Songs, Top Artists, Phone vs. Laptop (KDE Connect) split, Peak Listening Hour, and swipeable Capsule story cards across timeframes (`Today`, `7 Days`, `30 Days`, `All Time`).
- **True Snell's Law Crystal Frost UI:** Hardware-accelerated transparent glass cards that refract the live backdrop behind them using Snell's Law ($n_1 \sin\theta_1 = n_2 \sin\theta_2$) across curved rounded-rect bevels, with RGB chromatic dispersion, Fresnel specular rim highlights, and legible frosted centers.
- **Ultra-low battery background operation:** Pure event-driven architecture with zero background polling, zero `WakeLock`, and resilient OS rebinding on Android 14.

### Non-Goals
- No mandatory login, forced cloud sync, or advertising SDKs.
- No background data collection or uploading of raw notification payloads.
- No audio playback, streaming, or downloading inside the app.
- No support for Android 12 or lower (`minSdk = 33`, targeting Android 14+ `targetSdk = 35` where AGSL `RuntimeShader` + `RenderEffect` run natively across API 33–35).

### Anti-Goals
- Never reading, logging, caching, or inspecting notifications from non-allowlisted apps (chats, OTPs, banking, emails), and never uploading raw notification content.
- Never requesting unnecessary permissions (`QUERY_ALL_PACKAGES`, `ACCESS_NETWORK_STATE`, contacts, location, SMS).
- Never counting paused/idle notification time toward listening minutes, double-counting seek/buffer updates, or rewarding unhealthy XP farming.
- Never locking competitive leaderboards behind paid subscriptions or letting payments influence rankings.
- Never faking "glass" with flat gray translucent rectangles lacking optical refraction.

---

## 3. Technical Constraints & Platform Findings

1. **Android 14 AGSL Refraction (`RuntimeShader` + `RenderEffect` + `GraphicsLayer`):**
   - `RenderEffect.createRuntimeShaderEffect(shader, "backdrop")` is natively available on API 33+ (user runs Android 14 / API 34).
   - **Critical Compose Layering Rule:** On Android, `RenderEffect` applied to a `graphicsLayer` filters *that node's own recorded content*, not sibling nodes behind it. Therefore, glass surfaces must NOT rely on `RenderEffect` sampling implicit siblings. Instead, the UI uses an explicit two-tier `rememberGraphicsLayer()` capture pipeline:
     - **Tier 1 (`wallpaperLayer`):** Draws the animated crimson-wave backdrop shader into a `GraphicsLayer`. Standard cards (`HeroCard`, `CapsulePager`, list cards) draw a translated/clipped slice of `wallpaperLayer` with the Snell's Law `RenderEffect` applied, then render crisp foreground text/controls on top.
     - **Tier 2 (`contentUnderFloatingChromeLayer`):** Records the full scrollable body (wallpaper + scrolling cards/rows) into a second `GraphicsLayer` (excluding the floating chrome itself to prevent recursion). Floating glass elements (sticky `CrystalFrostPill` timeframe bar, `HistoryScreen` floating search pill, floating bottom navigation pill) draw the clipped region of `contentUnderFloatingChromeLayer` through the Snell's Law `RenderEffect` so scrolling cards and icons visibly bend through the floating pill rims.
   - Android SDK platforms `android-34`, `android-35`, `android-36`, build-tools `34.0.0`–`36.0.0`, and Java 17 are installed on the build machine.
2. **KDE Connect Media Notification Behavior:**
   - KDE Connect (`org.kde.kdeconnect_tp`) surfaces laptop MPRIS media controls on Android either as a `MediaStyle` notification attached to a `MediaSession` OR as a standard media notification carrying `EXTRA_TITLE` / `EXTRA_TEXT` and Play/Pause notification actions depending on desktop player and plugin state.
   - A dual-path tracker (`MediaSessionManager` primary + allowlisted notification `extras` fallback) is required so KDE Connect tracks reliably regardless of how KDE Connect posts the update.
3. **OEM Battery Killing (ColorOS / OxygenOS / HyperOS / OneUI):**
   - Event-driven `NotificationListenerService` consumes negligible battery while idle because Android SystemUI wakes it only on notification/session events.
   - However, aggressive OEM task killers can unbind `NotificationListenerService` if battery optimization restricts the app. The app must combine `requestRebind()` + `BOOT_COMPLETED` recovery with an optional one-tap Battery Optimization exemption guide in onboarding.
4. **Workspace State:** `d:\Timepass` is currently empty (greenfield project).

---

## 4. Approaches Considered

| Approach | Pros | Cons | Decision |
|---|---|---|---|
| **Native Kotlin + Jetpack Compose + AGSL `RuntimeShader` + Room** | First-class `NotificationListenerService` & `MediaSessionManager`; zero bridge overhead; native `RenderEffect` Snell's law refraction on live Compose backdrop; smallest APK; ideal battery life | Android 13+ only for native `RenderEffect` (matches user's Android 14 phone) | **CHOSEN** |
| **Flutter + Impeller GLSL + Kotlin Bridge** | Cross-platform | Extra Dart/Kotlin MethodChannel complexity for background listener; larger APK; live backdrop refraction behind scrollable lists requires extra platform-layer workarounds | Rejected |
| **Legacy XML Views + OpenGL ES Surface** | Works on older Android | High UI boilerplate; poor ergonomics for swipeable Capsule cards and dynamic Compose lists | Rejected |

---

## 5. System Architecture

### 5.1 Privacy, Optional Networking & Permissions Model
- **Offline-First Core with Optional `INTERNET`:** `AndroidManifest.xml` includes standard `android.permission.INTERNET` solely for opt-in online ecosystem services (Supabase Auth, PostgreSQL sync, Frost Arena, Frost Store, Google Play Billing). Online sync is **disabled by default**; `ACCESS_NETWORK_STATE`, `QUERY_ALL_PACKAGES`, advertising SDKs, and background telemetry are omitted completely.
- **Line-1 Package Gate:** Both `NotificationListenerService.onNotificationPosted(sbn)` / `onNotificationRemoved(sbn)` and `MediaSessionManager.OnActiveSessionsChangedListener` check an in-memory `volatile Set<String>` of user-approved `packageName`s as their very first operation. Non-allowlisted packages return immediately before accessing `notification.extras`, `title`, `text`, or `MediaMetadata`. Raw notification content is never uploaded.
- **Launcher-Only App Discovery:** Declare `<queries><intent><action android:name="android.intent.action.MAIN"/><category android:name="android.intent.category.LAUNCHER"/></intent></queries>` in `AndroidManifest.xml` to populate the App Allowlist Picker without requesting `QUERY_ALL_PACKAGES`.
- **Cloud Account Independence & Deletion:** Users can operate purely as a local guest indefinitely. Opting into cloud sync requires explicit consent; deleting a cloud account removes server-side PostgreSQL/Auth records while leaving all local Room data and offline Capsule functionality intact.
- **User Data Sovereignty:** Settings provides one-tap **Export Local JSON** (via Android Storage Access Framework `ACTION_CREATE_DOCUMENT`) and **Wipe All Listening Data**.

### 5.2 Background Tracking & Battery Optimization
- **Zero Polling / Zero WakeLocks:** No background timer, coroutine loop, or `PARTIAL_WAKE_LOCK` runs while music plays or idles.
- **Event-Driven Accounting:** Active playback start/pause/stop timestamps are recorded using monotonic `SystemClock.elapsedRealtime()`. Duration deltas are accumulated only when state transitions or when the UI reads live active state.
- **Dual-Path Tracking Engine:**
  1. **Primary (`MediaSessionManager` + `MediaController.Callback`):**
     - Registers `OnActiveSessionsChangedListener` using the `NotificationListenerService` `ComponentName`.
     - Subscribes to `MediaController.Callback` (`onPlaybackStateChanged`, `onMetadataChanged`, `onSessionDestroyed`) ONLY for controllers whose `packageName` is in `allowedPackages`.
     - Reads `METADATA_KEY_TITLE`, `METADATA_KEY_ARTIST`, `METADATA_KEY_ALBUM`, `METADATA_KEY_DURATION`, and `PlaybackState.STATE_PLAYING` vs `STATE_PAUSED` / `STATE_STOPPED`.
  2. **Fallback (Allowlisted Notification Extras Parser):**
     - Used when an allowlisted package (notably `org.kde.kdeconnect_tp`) posts/updates a notification without an active `MediaSession` or with empty `MediaMetadata`.
     - Extracts `EXTRA_TITLE` and `EXTRA_TEXT` (handling `"Title - Artist"` split heuristics if artist field is combined) and inspects `Notification.actions` labels/icons (e.g., `"Pause"` action present -> playing; `"Play"` action present -> paused) to infer playback state accurately.
- **Session State Machine, Cross-Package Arbitration & Loop Handling:**
  - Normalized Track Key: `(lowercaseTrimmedTitle, lowercaseTrimmedArtist)` for cross-package matching, plus `packageName` for session origin.
  - **Single Active Playback Arbiter (Cross-Package Deduplication):** A user listens to one primary stream at a time; concurrent `STATE_PLAYING` sessions across multiple allowlisted apps (e.g., laptop Spotify mirrored by `org.kde.kdeconnect_tp` while phone Spotify also shows *"Playing on Laptop"* via Spotify Connect) must NEVER double-count minutes or plays.
    - If two allowlisted packages report `STATE_PLAYING` for the **same normalized `(title, artist)`**, merge into one active session: prefer `SourceType.KDE_CONNECT` attribution whenever `org.kde.kdeconnect_tp` is actively reporting that track, while borrowing richer metadata (`durationMs`, `albumName`) from the sibling `MediaSession`.
    - If two allowlisted packages report `STATE_PLAYING` for **different** tracks simultaneously, the most recently started/updated active stream owns the active session (pausing/finalizing the prior one).
  - Source Attribution: `packageName == "org.kde.kdeconnect_tp"` -> `SourceType.KDE_CONNECT` (labeled *Laptop · KDE Connect*); all other allowed packages -> `SourceType.PHONE`.
  - **Pause / Seek / Buffer Handling:** If the same track key re-posts or resumes within a 10-minute pause window, the existing session resumes without incrementing play count.
  - **Repeat-One / Immediate Replay Detection:** Track `lastKnownPositionMs` from `PlaybackState`. If an active session already accumulated `>= 30_000L` (or `>= durationMs / 2`) and `position` wraps backward from `>= 50%` of `durationMs` (or `>= 30_000L` if duration unknown) back to `< 15_000L` (OR, for position-less notification-only sources like KDE Connect fallback, a notification re-posts cleanly after `>= max(durationMs * 0.85, 60_000L)` elapsed since segment start), finalize the completed loop (`countedAsPlay = true`) and immediately open a fresh session for the new play.
  - **Play Count Threshold:** When a session ends (track changes, loop rollover, session/notification disappears, or pause exceeds 10 minutes), `countedAsPlay = true` if `listenedMs >= 30_000L` OR `(durationMs > 0 && listenedMs >= durationMs / 2)`.
  - **Stale-Session Safety Cap:** A single uninterrupted segment without a position update, loop rollover, or stop event is capped at `max(durationMs * 1.25, 15 * 60_000L)` if `durationMs > 0` (or `15 * 60_000L` if unknown) so a missed OS callback never inflates hours of fake listening time. Because Repeat-One loops start fresh segments on rollover, looping tracks are never truncated by the cap.
  - **Lifecycle Persistence:** Flushes active session progress on track change, loop rollover, pause, `onDestroy()`, and checkpoints (>=15s segments on pause/switch). Calls `NotificationListenerService.requestRebind()` from `Application.onCreate()` and `BOOT_COMPLETED` receiver.

### 5.3 Local Storage (Room SQLite & Migration Strategy)
- **Schema Versioning & Migrations:** Enable Room `exportSchema = true` (schemas saved under `app/schemas/`) with explicit `Migration` objects for future upgrades (no silent destructive data loss).
- **Stable Identity & Sync Metadata:** `UserIdentityPreferences` maintains a local stable `localProfileId` (UUID generated once offline), optional `cloudUserId: String?`, `cloudSyncEnabled: Boolean = false`, and `lastSyncedAtEpochMs: Long?`.
- **`listening_sessions` table (`ListeningSessionEntity`):**
  - `id: Long` (auto-generated PK), `clientSessionUuid: String` (stable UUID for idempotent future cloud sync)
  - `trackTitle: String`, `normalizedTitle: String`
  - `artistName: String`, `normalizedArtist: String`
  - `albumName: String`
  - `packageName: String`
  - `sourceType: String` (`PHONE` | `KDE_CONNECT`)
  - `startedAtEpochMs: Long`
  - `endedAtEpochMs: Long`
  - `listenedMs: Long`
  - `trackDurationMs: Long`
  - `countedAsPlay: Boolean`
  - `dayKey: String` (`YYYY-MM-DD`, indexed)
  - `hourOfDay: Int` (`0..23`)
  - `syncState: String` (`LOCAL_ONLY` | `PENDING_SYNC` | `SYNCED`)
- **`daily_aggregates` table (`DailyAggregateEntity`):** Precomputed daily/source aggregate snapshots (`dayKey`, `totalListenedMs`, `totalPlays`, `phoneMs`, `kdeConnectMs`, `updatedAtEpochMs`) supporting fast local summaries and future Arena score validation without repeatedly scanning raw sessions.
- **Aggregated Queries (DAO):**
  - Total minutes & total counted plays per timeframe (`Today`, `7 Days`, `30 Days`, `All Time`).
  - Top Songs: grouped by `(normalizedTitle, normalizedArtist)` -> sum of `countedAsPlay`, sum of `listenedMs`, primary `sourceType`.
  - Top Artists: grouped by `normalizedArtist` -> sum of `countedAsPlay`, sum of `listenedMs`, top track.
  - Source Split: total minutes & plays for `PHONE` vs `KDE_CONNECT`.
  - Peak Listening Hour (`0..23` histogram) & consecutive listening day streak.
- **Allowed Apps (`AllowedAppEntity` / DataStore):**
  - Stores only `{ packageName, displayLabel, addedAtEpochMs }`.

### 5.4 Crystal Frost Snell's Law Shader (AGSL)
Visual design target (derived directly from user's iOS Liquid Glass reference aesthetic):
- **Aesthetic Balance:** Deep crimson-to-burgundy liquid wave backdrop behind high-clarity transparent rounded cards (`8–14%` subtle glass tint, light interior frost diffusion `~12dp` blur for WCAG text legibility, and a pronounced `14–22dp` curved optical rim that strongly bends background shapes and scrolling elements with faint RGB prism fringing and sharp `1dp` top-left / bottom-right specular edge glints).
- **Floating Chrome over Scrolling Content:** Sticky/floating pills (timeframe switcher pill, floating search pill on History, floating bottom navigation capsule) sit above scrolling lists and refract live list items/cards passing underneath them, reproducing the curved lens distortion seen on floating search pills.
- **Two-Tier `rememberGraphicsLayer` Rendering Pipeline:**
  - `CrystalFrostCard` (sitting on wallpaper): draws its aligned slice of `wallpaperLayer` through `RenderEffect.createRuntimeShaderEffect(crystalFrostShader, "backdrop")`.
  - `CrystalFrostFloatingPill` (floating over scrolling lists): draws its aligned slice of `contentUnderFloatingChromeLayer` (recorded via `Modifier.drawWithContent` into a `GraphicsLayer` before floating overlays draw) through the same `crystalFrostShader`, avoiding any recursive self-sampling.
- **Optical Math inside `crystal_frost.agsl`:**
  1. **Rounded-Rect SDF:** Compute signed distance $d$ from card boundary (`sdRoundedBox`) and analytical gradient $\nabla d$ to obtain outward 2D edge normal $\vec{n}_{2d}$.
  2. **Virtual Curved Bevel Profile:** Inside the outer bezel zone ($-\text{bevelWidth} < d \le 0$), map depth to a smooth convex curvature slope $s$ (quarter-circle / cubic ease) yielding a 3D surface normal:
     $$\vec{N} = \text{normalize}\big(n_{2d}.x \cdot s,\; n_{2d}.y \cdot s,\; \sqrt{\max(0.001, 1 - s^2)}\big)$$
  3. **Snell's Law Refraction + Chromatic Dispersion:**
     - Using air-to-crown-glass index ratio $\eta = n_1 / n_2$ (`1.0 / 1.52`, user-adjustable), compute refracted view vector $\vec{R} = \text{refract}(\vec{I}, \vec{N}, \eta)$ for incident $\vec{I} = (0, 0, -1)$.
     - Sample the `"backdrop"` shader input at UV displaced by $\vec{R}.xy \times \text{refractionStrength}$ separately for R ($\eta_R = 1/1.50$), G ($\eta_G = 1/1.52$), and B ($\eta_B = 1/1.55$) along the curved edge to produce natural prism dispersion.
  4. **Frosted Center vs. Clear Rim:** Blend multi-tap frosted blur in the flat interior ($d < -\text{bevelWidth}$) with crystal-clear magnified/bent sampling along the bevel rim, overlaid with subtle translucent glass tint and dark/light adaptive text scrim so typography remains crisp.
  5. **Fresnel & Directional Specular Rim:** Compute Fresnel term $(1 - \max(\text{dot}(-\vec{I}, \vec{N}), 0))^3$ + directional light catch at top-left and bottom-right corners to draw the luminous liquid-glass contour.
- **Downloadable & Locally Cached Theme Descriptors:** Themes are represented via `CrystalThemePreset` descriptors (`id`, `displayName`, `paletteStops`, `defaultGlassParams`, `isBuiltIn`, `cachedVersion`) persisted locally with built-in offline defaults (*Crimson Wave*, *Sapphire Deep*, *Obsidian Aurora*, *Emerald Prism*) so future Frost Store themes drop cleanly into the local cache without network dependency.

### 5.5 Screens & Navigation
1. **Onboarding & Privacy Setup (`SetupScreen`):**
   - **Privacy Pledge Card:** Explicitly highlights offline-first default, allowlist-only filtering, zero `QUERY_ALL_PACKAGES` / `ACCESS_NETWORK_STATE`, and local-only DB unless user opts into cloud services.
   - **Notification Access Card:** Live permission status + button to `ACTION_NOTIFICATION_LISTENER_SETTINGS`.
   - **App Allowlist Picker:** Searchable list of installed launcher apps with well-known music players (`Spotify`, `YouTube Music`, `Apple Music`, `SoundCloud`, `TIDAL`, `Samsung Music`, `Poweramp`) and **`KDE Connect`** pinned/badged at top if installed.
   - **Battery Reliability Card (Optional):** Explains event-driven zero-poll design + optional one-tap button to disable OS battery restrictions (never required to proceed).
   - **Guest-First Flow:** Preserves immediate offline guest entry with zero forced registration.
2. **Capsule Home (`CapsuleScreen`):**
   - Top bar: App title, live tracking indicator pill (shows active Phone or Laptop/KDE Connect song when playing), Account/Online Services entry badge (optional sign-in / guest status), Settings gear.
   - Timeframe selector pill (`Today`, `7D`, `30D`, `All`) rendered as a Snell's-law `CrystalFrostPill`.
   - **Hero Sound Capsule Card:** Total Minutes Listened (large display metric), Total Plays, Active Streak (days), Phone vs. Laptop (KDE Connect) split bar.
   - **Swipeable Upgraded Capsule Stories (`HorizontalPager`):**
     1. *Listening Pulse* — Minutes, plays, daily average.
     2. *Top Songs* — Top 5 tracks with play counts (`×14`) & minutes (`42m`).
     3. *Top Artists* — Top 5 artists with minutes, plays, and share %.
     4. *Cross-Device Mix* — Phone vs. Laptop (KDE Connect) minutes & top laptop track.
     5. *Listening Clock* — 24-hour glass bar histogram & Peak Listening Hour badge.
   - Scrollable Top Songs & Top Artists preview sections below pager with "See All" drill-down.
3. **History & Full Rankings (`HistoryScreen`):**
   - Floating search bar (`CrystalFrostFloatingPill` hovering over scrolling play rows so passing cards bend through its curved rim), filter chips (`All`, `Phone`, `Laptop · KDE Connect`), and segmented toggle (`Play Log`, `All Songs`, `All Artists`).
   - Swipe/tap to delete individual misattributed sessions if needed.
4. **Settings & Glass Lab (`SettingsScreen`):**
   - Manage Allowed Apps (add/remove anytime).
   - **Crystal Frost Tuner:** Backdrop theme picker + Glass Refraction Strength (`IOR` / bevel width) & Frost Diffusion sliders with live preview.
   - Data Controls: Export JSON, Wipe All Data (with confirmation), Privacy Verification view (confirms no `QUERY_ALL_PACKAGES` / `ACCESS_NETWORK_STATE`, offline-only default, and raw notifications never uploaded).
   - Online Account Entry Point (Opt-In): Shows Guest Mode status, optional Supabase sign-in/sync entry point (Phase 2), and Cloud Account Deletion guarantee (preserves offline data).

---

## 6. Expanded 22-Screen Navigation & Experience Architecture (Phase 1B)

FrostCapsule connects all 22 screens into a single typed Compose Navigation graph (`NavHost` + `FrostRoute`) backed by shared Crystal Frost design tokens, hoisted Tier-2 floating chrome (`LiquidBackdropCanvas` `floatingOverlay`), and local persistence for profile, avatar, achievements, and themes.

### Architectural Rules
1. **Local-First Reality:** Analytics, streaks, XP, badges, song/artist deep-dives, and Wrapped story cards compute strictly from real Room `listening_sessions` & `daily_aggregates`. Zero mock stats or fake achievements.
2. **Honest Online Previews:** Online-backed destinations (`FrostArena`, `FrostStore` paid packs, `FrostPro`, `AuthEntry`, `InviteQr` friend invites) are fully navigable, clearly display *"Supabase Sync Pending (Phase 2)"* or *"Google Play Billing Pending (Phase 6)"* badges, and never simulate fake purchases, fake logins, or fake leaderboard ranks.
3. **Unified Navigation Graph (`FrostRoute`):**
   - **Onboarding Flow (Linear + Skip-as-Guest):** `OnboardingWelcome` -> `OnboardingPrivacy` -> `OnboardingPermissions` -> `OnboardingApps` -> `OnboardingProfile` (saves guest profile + Crystal Avatar locally, marks onboarding complete, routes to `Capsule`).
   - **Primary 4-Tab Floating Bottom Pill:** `Capsule` · `Quests` (XP/Badges/Arena hub) · `History` · `Settings` (Profile/Store/Privacy hub).
   - **Contextual Detail Routes:** Top bar back pills (`CrystalFrostFloatingPill`) for `SongDetail(title, artist)`, `ArtistDetail(artist)`, `StreakCalendar`, `WrappedStudio`, `LiveNowPlaying`, `XpHub`, `Challenges`, `BadgeVault`, `FrostArena`, `InviteQr`, `FrostStore`, `FrostPro`, `AuthEntry`, `PrivacyAudit`, `CloudAccountData`, `AllowedApps`.

### 22-Screen Inventory
- **Section A — Onboarding & Identity (5 screens):**
  1. `OnboardingWelcomeScreen` (Hero crystal card + Guest-first promise)
  2. `OnboardingPrivacyScreen` (Line-1 allowlist & raw-notification isolation)
  3. `OnboardingPermissionsScreen` (Notification Listener grant + optional Battery Optimization)
  4. `OnboardingAppsScreen` (Searchable Allowed Apps & KDE Connect picker)
  5. `OnboardingProfileScreen` (Display name, vibe tagline, interactive Crystal Frost Avatar builder)
- **Section B — Personal Capsule & Deep-Dives (6 screens):**
  6. `CapsuleScreen` (Hero metrics, live banner, 5-card story pager, quick links to Calendar/Wrapped, Top Songs & Top Artists previews)
  7. `SongDetailScreen` (Real Room plays, minutes, Phone vs KDE Connect split, hourly activity, play vs skip count)
  8. `ArtistDetailScreen` (Real Room artist minutes, % share, top songs by artist, device split)
  9. `StreakCalendarScreen` (Monthly listening heatmap + daily breakdown on tap + current & longest streaks)
  10. `WrappedStudioScreen` (Live Room-backed Sound DNA & Wrapped cards + real offscreen PNG card export via Android Share Sheet)
  11. `LiveNowPlayingScreen` (Immersive live session focus card with Phone vs Laptop/KDE badge & active elapsed readout)
- **Section C — Gamification & Arena (5 screens):**
  12. `XpHubScreen` (Healthy daily-capped XP engine — max 300 XP/day rewarding variety, streaks & KDE Connect cross-device plays, never AFK hours)
  13. `ChallengesScreen` (Daily & Weekly goals evaluated against live Room queries)
  14. `BadgeVaultScreen` (Unlockable Crystal Frost badges persisted locally with real unlock timestamps)
  15. `FrostArenaScreen` (Global Weekly/Monthly, Friends, Artist competitions — displays user's real local stats + honest Supabase Phase 2 pending state)
  16. `InviteQrScreen` (Real generated QR matrix for local profile code + honest Phase 2 friend-linking notice)
- **Section D — Store, Account & Privacy (6 screens):**
  17. `FrostStoreScreen` (Live-selectable 4 built-in themes + Store preview presets honestly labeled Play Billing Phase 6 pending)
  18. `FrostProScreen` (Free vs Pro breakdown + honest Play Billing Phase 6 pending notice)
  19. `AuthEntryScreen` (Guest Mode active status + Sign-In / Sign-Up preview labeled Supabase Phase 2 pending)
  20. `PrivacyAuditScreen` (Live manifest permission audit, allowlist count, feature flags)
  21. `CloudAccountDataScreen` (SAF JSON export, Wipe Local Data, Delete Cloud Account preserving offline app)
  22. `AllowedAppsScreen` (Standalone Allowed Apps & KDE Connect manager)

---

## 7. Ecosystem Expansion Phases (Tasks 7–12)

- **Phase 2 (Task 7) — Online Infrastructure:** Supabase Auth (Guest + Google + Email), PostgreSQL user profiles, explicit opt-in cloud sync, RLS policies, cloud account deletion preserving offline usage.
- **Phase 3 (Task 8) — Frost Arena:** Global weekly/monthly, friends, artist, and regional leaderboards powered by precomputed aggregate scores + server-side anti-cheat score validation.
- **Phase 4 (Task 9) — Gamification:** Capped healthy-listening XP & levels, daily/weekly challenges, badges, rank progression, seasonal rewards, shareable achievement cards.
- **Phase 5 (Task 10) — Frost Store & Pro:** Downloadable Crystal Frost presets, custom wallpapers/shaders, profile cosmetics, advanced insights & story customization, Pro entitlements.
- **Phase 6 (Task 11) — Payments & Revenue:** Google Play Billing (Pro Monthly ₹79 / Annual ₹499, one-time themes ₹29–149, voluntary support, disclosed affiliates, purchase restore, expiry handling; payments never affect leaderboard ranks).
- **Phase 7 (Task 12) — Production Readiness:** Security audit, DB indexing, API rate limits, monitoring, sync conflict resolution, load testing, Play Store release prep.

---

## 8. Left to the Builder

- Exact Gradle version catalog (`libs.versions.toml`), Compose BOM, Room/KSP, and Material 3 dependency versions compatible with installed `android-34`/`35`/`36` SDK.
- Exact UI spacing, font weights, animations, and vector icon selection within the Crystal Frost theme.
- Unit tests for the tracking state machine (deduplication, 30s play threshold, KDE Connect notification parsing, stale-session cap, non-allowlisted package drop) and Room DAO aggregation queries.
- Verification of APK build via Gradle and UI/shader validation on emulator or `adb`-connected Android 14 device if available.
