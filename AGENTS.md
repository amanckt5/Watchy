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
