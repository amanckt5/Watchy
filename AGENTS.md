# WATCHY — MASTER ENGINEERING, STABILITY & FUTURE PRODUCT REQUIREMENTS

## Core Engineering Principles

### 1. Primary Engineering Priorities
1. Stability
2. Long-session reliability
3. Smooth video/realtime experience
4. Performance
5. Battery/resource efficiency
6. Maintainability
7. Security
8. Features
9. Visual polish

*A visually impressive feature is never more important than stability.*

### 2. Long-Session Stability
- Designed for continuous 30m, 1h, 2h, and 3+ hour watch parties without performance degradation or memory bloat.
- No memory leaks, unbounded collections, or orphaned coroutine jobs.

### 3. Kotlin-First Architecture
- Primary stack: Kotlin, Jetpack Compose, Material 3, Kotlin Coroutines, StateFlow / Flow, ViewModels, and Lifecycle-aware APIs.
- Do not introduce multi-language complexity (Java/C++) unless strictly dictated by platform libraries or measured bottlenecks.

### 4. Modular & Decoupled Frontend
- Use clean repository/interface boundaries.
- Frontend must not be tightly coupled to backend implementation details.
- Avoid over-engineering today's screens for unreleased future systems.

### 5. Memory & Lifecycle Discipline
- Bounded data collections for chat, reactions, logs, and feeds.
- Proper cleanup of coroutine scopes, listeners, and media player instances when leaving screens or parties.
- Do not perform blocking I/O or heavy computations on the UI thread.
- Adhere to the measurement cycle: `MEASURE -> IDENTIFY -> FIX -> MEASURE AGAIN`.

### 6. Centralized WatchyTheme
- Maintain dynamic Android System Light and Dark theme support via `MaterialTheme.colorScheme` tokens.

### 7. Current Development Rule (Step-by-Step)
- Build Watchy frontend one screen at a time according to the active roadmap.
- **DO NOT** prematurely implement future backend/economy systems (Coins, Gifts, Premium, Locked DMs, WebSockets, WebRTC, Payment SDKs, Community feeds).
- When future economy systems are built, the backend is strictly authoritative—the Android client never controls balances, transactions, or permissions.

## Background Media & Android Compatibility Requirements (Android 9–17)

Watchy supports Android 9, 10, 11, 12, 13, 14, 15, 16 and 17 (API levels 28 through 35+).

### 1. Background Playback Lifecycle
- When the user minimizes Watchy or presses Home during an active party, audio continues playing in the background while video decoding/rendering is gracefully reduced or suspended.
- Audio/media session remains alive without destroying and recreating the entire player pipeline.
- When returning to the foreground, video smoothly re-attaches and syncs to the authoritative party timestamp.
- Screen-off/lock behavior follows designated Watchy playback policies (not treated identically to simple minimizing).

### 2. Media3 & Service Architecture
- When real media playback is integrated, utilize Android Media3 with `MediaSessionService` + `MediaController` living outside the Compose Activity lifecycle.
- Architecture must sustain continuous 30m, 1h, 2h+ sessions without unbounded memory growth or player recreation on configuration/theme changes.
- Pipeline flow: `Compose UI` -> `MediaController` -> `MediaSessionService` -> `Player Pipeline`.

### 3. Foreground Service & Android 12+ Compliance
- Use `FOREGROUND_SERVICE` and `FOREGROUND_SERVICE_MEDIA_PLAYBACK` with `foregroundServiceType="mediaPlayback"` for user-perceptible active media playback only.
- Foreground playback services must be initiated while the app is in the foreground and media is actively playing (never attempted after already backgrounded).
- Manifest permissions must remain strictly minimal with appropriate API level guards.

### 4. Audio-Only Mode & Resource Discipline
- Dedicated Audio-Only mode selects legitimate audio-only representations/streams where available rather than merely hiding video rendering while decoding video data.

### 5. Future Voice Chat & Contextual Permissions
- Background voice chat will be handled as a separate future subsystem with contextual runtime microphone permission requests only when activated by the user.
- No unsolicited permission prompts on onboarding/first launch.

### 6. Battery Optimization & Troubleshooting
- Optional troubleshooting setting for battery optimization ("Allow unrestricted battery usage") remains off by default, is not requested on launch, and directs to system settings only when explicitly triggered by the user.

### 7. Google Play Compliance & Stability
- Zero unused foreground service declarations.
- Resilient to activity recreation and configuration changes (e.g., Light/Dark mode toggles).

