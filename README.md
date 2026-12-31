# FrostCapsule

Privacy-first Android Sound Capsule analytics with Snell's Law Crystal Frost glass shaders and cross-device KDE Connect tracking.

## Highlights
- **Allowlist-Only Privacy:** Non-allowlisted app notifications are dropped on line 1 before inspecting extras or metadata. Zero `QUERY_ALL_PACKAGES`, `ACCESS_NETWORK_STATE`, or background telemetry.
- **Phone + Laptop (KDE Connect):** Tracks native Android `MediaSession` players and `org.kde.kdeconnect_tp` laptop playback via a single active playback arbiter with Repeat-One rollover and 30s/50% play thresholding.
- **Zero-Poll Battery Efficiency:** Pure event-driven `NotificationListenerService` using monotonic `SystemClock.elapsedRealtime()` deltas—no polling timers or `WakeLock`s.
- **Snell's Law Crystal Frost UI:** Android 13+ AGSL `RuntimeShader` + two-tier `rememberGraphicsLayer()` refraction with RGB chromatic dispersion, interactive listening trend graphs, Phone vs Laptop donut charts, 24h rhythm wave, Streak Calendar, and PNG Wrapped Studio.
- **Offline-First Core:** Full Room SQLite history, daily aggregates, JSON export, healthy 300 XP/day quests, and badge vault work completely offline in Guest Mode.

## Build & Test
```powershell
.\gradlew.bat :app:testDebugUnitTest :app:assembleDebug
```
