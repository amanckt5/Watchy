package com.wachy.data.repository

import android.content.Context
import com.wachy.data.model.Gender
import com.wachy.data.model.ProfileInformation
import com.wachy.data.model.User
import com.wachy.data.model.UsernameAvailabilityResult
import com.wachy.data.model.UsernameValidator
import kotlinx.coroutines.delay
import java.util.UUID

enum class AuthType {
    PHONE,
    EMAIL
}

/**
 * Represents an authentication challenge issued by the backend.
 * Encapsulates the destination, its masked representation, authentication type,
 * and the exact code length expected for this challenge.
 */
data class OtpChallenge(
    val destination: String,
    val maskedDestination: String,
    val authType: AuthType,
    val codeLength: Int = 6
)

data class AuthResult(
    val isExistingUser: Boolean,
    val user: User?,
    val destination: String,
    val termsAccepted: Boolean = false,
    val termsAcceptedVersion: String? = null
)

interface AuthRepository {
    suspend fun sendOtp(
        destination: String,
        type: AuthType,
        expectedCodeLength: Int = 6
    ): Result<OtpChallenge>

    suspend fun verifyOtp(
        destination: String,
        otp: String,
        type: AuthType
    ): Result<AuthResult>

    suspend fun recordTermsConsent(
        destination: String,
        version: String = "1.0.0"
    ): Result<Boolean>

    suspend fun saveProfile(
        destination: String,
        profile: ProfileInformation
    ): Result<User>

    /**
     * Checks username availability via repository boundary.
     * NOTE: Mock implementation cannot guarantee global uniqueness; Supabase Postgres
     * UNIQUE constraint must remain authoritative when backend integration completes.
     */
    suspend fun checkUsernameAvailability(username: String): Result<UsernameAvailabilityResult>

    fun getPersistedProfile(): ProfileInformation?
    fun getPersistedUser(): User?
    fun hasActiveLocalSession(): Boolean
    fun clearCurrentDeviceSession()
    fun checkUserExists(destination: String): Boolean
    fun setSimulatedExistingUser(isExisting: Boolean)
}

class MockAuthRepositoryImpl(
    private val wachyRepository: WachyRepository,
    context: Context? = null
) : AuthRepository {

    private val prefs = context?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    // By default, simulate new user unless toggled or matching sample known list
    private var simulatedExistingUser: Boolean = false
    private val acceptedTermsMap = mutableMapOf<String, String>()
    private val userProfilesMap = mutableMapOf<String, ProfileInformation>()

    // Pre-registered mock usernames simulating server-taken handles (preview only)
    private val mockTakenUsernames = mutableSetOf(
        "alex_watcher",
        "maya_streams",
        "kenji_s",
        "elena_chill",
        "marcus_v",
        "chloe_b"
    )

    // Pre-registered mock destinations for testing
    private val existingDestinations = mutableSetOf(
        "+15551234567",
        "+919876543210",
        "alex@wachy.app",
        "existing@wachy.app"
    )

    init {
        getPersistedUser()?.let { persisted ->
            // Restore persisted user identity into in-memory WachyRepository on cold start
            kotlinx.coroutines.runBlocking {
                wachyRepository.updateCurrentUser(persisted)
            }
        }
    }

    override suspend fun sendOtp(
        destination: String,
        type: AuthType,
        expectedCodeLength: Int
    ): Result<OtpChallenge> {
        // Simulate network latency
        delay(600)

        val masked = when (type) {
            AuthType.PHONE -> {
                val digits = destination.filter { it.isDigit() }
                if (digits.length >= 4) {
                    val last4 = digits.takeLast(4)
                    val prefix = destination.substringBefore(digits.takeLast(4))
                    val maskedMiddle = "•".repeat(maxOf(digits.length - 4, 2))
                    "${destination.take(3)} $maskedMiddle$last4"
                } else destination
            }
            AuthType.EMAIL -> {
                val parts = destination.split("@")
                if (parts.size == 2 && parts[0].isNotEmpty()) {
                    val user = parts[0]
                    val maskedUser = if (user.length > 2) {
                        "${user.first()}${"•".repeat(minOf(user.length - 2, 5))}${user.last()}"
                    } else "${user.first()}•"
                    "$maskedUser@${parts[1]}"
                } else destination
            }
        }

        return Result.success(
            OtpChallenge(
                destination = destination,
                maskedDestination = masked,
                authType = type,
                codeLength = expectedCodeLength
            )
        )
    }

    override suspend fun verifyOtp(
        destination: String,
        otp: String,
        type: AuthType
    ): Result<AuthResult> {
        // Simulate network latency
        delay(800)

        // Mock verification error simulation: all zeros is treated as invalid for testing
        val isAllZeros = otp.all { it == '0' }
        if (isAllZeros || otp.isBlank()) {
            return Result.failure(IllegalArgumentException("Invalid verification code. Please check and try again."))
        }

        val isExisting = simulatedExistingUser || existingDestinations.contains(destination)
        val persistedProfile = getPersistedProfile()
        val hasUsername = persistedProfile != null && UsernameValidator.validateFormat(persistedProfile.username) == null

        val user = if (isExisting && hasUsername) {
            val profile = persistedProfile!!
            val existingUser = User(
                id = prefs?.getString(KEY_USER_ID, null) ?: "usr_${destination.hashCode().toString().take(8)}",
                username = UsernameValidator.normalize(profile.username),
                displayName = profile.name.ifBlank { "Wachy User" },
                avatarUrl = null,
                isOnline = true
            )
            persistSessionFlag(true)
            wachyRepository.updateCurrentUser(existingUser)
            existingUser
        } else if (isExisting) {
            val existingUser = User(
                id = "usr_${destination.hashCode().toString().take(8)}",
                username = if (type == AuthType.EMAIL) UsernameValidator.normalize(destination.substringBefore("@")) else "alex_cinema",
                displayName = if (type == AuthType.EMAIL) destination.substringBefore("@").replaceFirstChar { it.uppercase() } else "Alex Rivers",
                avatarUrl = null,
                isOnline = true
            )
            val seededProfile = ProfileInformation(
                name = existingUser.displayName,
                username = existingUser.username,
                birthDateMillis = 946684800000L,
                birthDateFormatted = "Jan 01, 2000",
                gender = Gender.OTHER
            )
            persistProfile(existingUser, seededProfile, destination)
            persistSessionFlag(true)
            wachyRepository.updateCurrentUser(existingUser)
            existingUser
        } else {
            null
        }

        return Result.success(
            AuthResult(
                isExistingUser = isExisting,
                user = user,
                destination = destination,
                termsAccepted = isExisting || acceptedTermsMap.containsKey(destination),
                termsAcceptedVersion = if (isExisting) "1.0.0" else acceptedTermsMap[destination]
            )
        )
    }

    override suspend fun recordTermsConsent(
        destination: String,
        version: String
    ): Result<Boolean> {
        delay(200)
        acceptedTermsMap[destination] = version
        return Result.success(true)
    }

    override suspend fun saveProfile(
        destination: String,
        profile: ProfileInformation
    ): Result<User> {
        val normalizedUsername = UsernameValidator.normalize(profile.username)
        val formatError = UsernameValidator.validateFormat(normalizedUsername)
        if (formatError != null) {
            return Result.failure(IllegalArgumentException(formatError))
        }
        val persistedCurrentUsername = prefs?.getString(KEY_USERNAME, null)?.let(UsernameValidator::normalize)
        if (normalizedUsername != persistedCurrentUsername && normalizedUsername in mockTakenUsernames) {
            return Result.failure(IllegalArgumentException("That username is already taken in preview data."))
        }

        delay(250)
        val normalizedProfile = profile.copy(
            name = profile.name.trim(),
            username = normalizedUsername
        )
        userProfilesMap[destination] = normalizedProfile
        if (destination.isNotBlank()) {
            existingDestinations.add(destination)
        }
        mockTakenUsernames.add(normalizedUsername)

        val newUser = User(
            id = prefs?.getString(KEY_USER_ID, null) ?: "usr_${UUID.randomUUID().toString().take(8)}",
            username = normalizedUsername,
            displayName = normalizedProfile.name,
            avatarUrl = null,
            isOnline = true
        )
        persistProfile(newUser, normalizedProfile, destination)
        persistSessionFlag(true)
        wachyRepository.updateCurrentUser(newUser)
        return Result.success(newUser)
    }

    override suspend fun checkUsernameAvailability(username: String): Result<UsernameAvailabilityResult> {
        val normalized = UsernameValidator.normalize(username)
        val formatError = UsernameValidator.validateFormat(normalized)
        if (formatError != null) {
            return Result.success(
                UsernameAvailabilityResult(
                    username = normalized,
                    isAvailable = false,
                    message = formatError,
                    isServerAuthoritative = false
                )
            )
        }

        delay(250)
        val currentOwnUsername = prefs?.getString(KEY_USERNAME, null)?.let(UsernameValidator::normalize)
        val isTaken = normalized != currentOwnUsername && normalized in mockTakenUsernames

        return Result.success(
            if (isTaken) {
                UsernameAvailabilityResult(
                    username = normalized,
                    isAvailable = false,
                    message = "@$normalized is already taken. Try another handle.",
                    isServerAuthoritative = false
                )
            } else {
                UsernameAvailabilityResult(
                    username = normalized,
                    isAvailable = true,
                    message = "@$normalized looks available (preview check — final uniqueness verified by server).",
                    isServerAuthoritative = false
                )
            }
        )
    }

    override fun getPersistedProfile(): ProfileInformation? {
        val prefs = prefs ?: return null
        val completed = prefs.getBoolean(KEY_PROFILE_COMPLETED, false)
        val username = prefs.getString(KEY_USERNAME, null).orEmpty()
        val name = prefs.getString(KEY_DISPLAY_NAME, null).orEmpty()
        if (!completed || username.isBlank()) return null
        val dobMillis = if (prefs.contains(KEY_DOB_MILLIS)) prefs.getLong(KEY_DOB_MILLIS, 0L) else null
        val dobFormatted = prefs.getString(KEY_DOB_FORMATTED, "").orEmpty()
        val genderName = prefs.getString(KEY_GENDER, null)
        val gender = genderName?.let { runCatching { Gender.valueOf(it) }.getOrNull() }
        return ProfileInformation(
            name = name,
            username = username,
            birthDateMillis = dobMillis,
            birthDateFormatted = dobFormatted,
            gender = gender
        )
    }

    override fun getPersistedUser(): User? {
        val profile = getPersistedProfile() ?: return null
        val id = prefs?.getString(KEY_USER_ID, null) ?: return null
        return User(
            id = id,
            username = profile.username,
            displayName = profile.name,
            avatarUrl = null,
            isOnline = true
        )
    }

    override fun hasActiveLocalSession(): Boolean {
        return prefs?.getBoolean(KEY_LOCAL_SESSION_ACTIVE, false) == true &&
                getPersistedProfile()?.isValid == true
    }

    override fun clearCurrentDeviceSession() {
        // Only clears active login flag for this device; preserves profile details on demo device
        // so returning existing users with a username can go directly to Home on sign-in.
        prefs?.edit()?.putBoolean(KEY_LOCAL_SESSION_ACTIVE, false)?.apply()
    }

    private fun persistProfile(user: User, profile: ProfileInformation, destination: String) {
        val editor = prefs?.edit() ?: return
        editor.putBoolean(KEY_PROFILE_COMPLETED, true)
            .putString(KEY_USER_ID, user.id)
            .putString(KEY_USERNAME, profile.username)
            .putString(KEY_DISPLAY_NAME, profile.name)
            .putString(KEY_DOB_FORMATTED, profile.birthDateFormatted)
            .putString(KEY_GENDER, profile.gender?.name)
            .putString(KEY_DESTINATION, destination)
        if (profile.birthDateMillis != null) {
            editor.putLong(KEY_DOB_MILLIS, profile.birthDateMillis)
        }
        editor.apply()
    }

    private fun persistSessionFlag(active: Boolean) {
        prefs?.edit()?.putBoolean(KEY_LOCAL_SESSION_ACTIVE, active)?.apply()
    }

    override fun checkUserExists(destination: String): Boolean {
        return simulatedExistingUser || existingDestinations.contains(destination)
    }

    override fun setSimulatedExistingUser(isExisting: Boolean) {
        simulatedExistingUser = isExisting
    }

    companion object {
        private const val PREFS_NAME = "wachy_auth_profile"
        private const val KEY_PROFILE_COMPLETED = "profile_completed"
        private const val KEY_LOCAL_SESSION_ACTIVE = "local_session_active"
        private const val KEY_USER_ID = "user_id"
        private const val KEY_USERNAME = "username"
        private const val KEY_DISPLAY_NAME = "display_name"
        private const val KEY_DOB_MILLIS = "dob_millis"
        private const val KEY_DOB_FORMATTED = "dob_formatted"
        private const val KEY_GENDER = "gender"
        private const val KEY_DESTINATION = "destination"
    }
}
