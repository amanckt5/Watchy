package com.watchy.data.repository

import com.watchy.data.model.ProfileInformation
import com.watchy.data.model.User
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

    fun checkUserExists(destination: String): Boolean
    fun setSimulatedExistingUser(isExisting: Boolean)
}

class MockAuthRepositoryImpl(
    private val watchyRepository: WatchyRepository
) : AuthRepository {

    // By default, simulate new user unless toggled or matching sample known list
    private var simulatedExistingUser: Boolean = false
    private val acceptedTermsMap = mutableMapOf<String, String>()
    private val userProfilesMap = mutableMapOf<String, ProfileInformation>()

    // Pre-registered mock destinations for testing
    private val existingDestinations = mutableSetOf(
        "+15551234567",
        "+919876543210",
        "alex@watchy.app",
        "existing@watchy.app"
    )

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

        val user = if (isExisting) {
            val existingUser = User(
                id = "usr_${destination.hashCode().toString().take(8)}",
                username = if (type == AuthType.EMAIL) destination.substringBefore("@") else "alex_cinema",
                displayName = if (type == AuthType.EMAIL) destination.substringBefore("@").replaceFirstChar { it.uppercase() } else "Alex Rivers",
                avatarUrl = null,
                isOnline = true
            )
            watchyRepository.updateCurrentUser(existingUser)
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
        delay(300)
        userProfilesMap[destination] = profile
        existingDestinations.add(destination)

        val newUser = User(
            id = "usr_${UUID.randomUUID().toString().take(8)}",
            username = profile.name.lowercase().replace(" ", "_"),
            displayName = profile.name,
            avatarUrl = null,
            isOnline = true
        )
        return Result.success(newUser)
    }

    override fun checkUserExists(destination: String): Boolean {
        return simulatedExistingUser || existingDestinations.contains(destination)
    }

    override fun setSimulatedExistingUser(isExisting: Boolean) {
        simulatedExistingUser = isExisting
    }
}
