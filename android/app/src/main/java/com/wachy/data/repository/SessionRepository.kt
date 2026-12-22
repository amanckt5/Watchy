package com.wachy.data.repository

/**
 * Thrown when a security-sensitive remote operation is invoked before the
 * authoritative backend (Supabase) is connected.
 */
class BackendNotConnectedException(message: String) : IllegalStateException(message)

data class SessionRevocationResult(
    val revokedSessionCount: Int? = null,
    val isServerAuthoritative: Boolean = false,
    val message: String
)

/**
 * Boundary for current-device sign-out and remote multi-device session revocation.
 *
 * Remote revocation MUST be executed server-side (e.g. Supabase Auth global sign-out /
 * server-side refresh token revocation). The client must never fake a successful
 * revocation across other devices when the backend is unavailable.
 */
interface SessionRepository {
    suspend fun logoutCurrentDevice(): Result<Unit>
    suspend fun revokeAllDevices(): Result<SessionRevocationResult>
}

class MockSessionRepository(
    private val authRepository: AuthRepository
) : SessionRepository {

    override suspend fun logoutCurrentDevice(): Result<Unit> {
        // Ordinary logout clears only local session markers on this device.
        authRepository.clearCurrentDeviceSession()
        return Result.success(Unit)
    }

    override suspend fun revokeAllDevices(): Result<SessionRevocationResult> {
        // Honest fail-closed behavior: do NOT pretend remote devices were logged out
        // before Supabase Auth global revocation is connected.
        return Result.failure(
            BackendNotConnectedException(
                "Could not log out from all devices because Supabase session revocation is not connected yet. Use regular Log Out to sign out of this device only."
            )
        )
    }
}
