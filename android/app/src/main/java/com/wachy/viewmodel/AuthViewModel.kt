package com.wachy.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.wachy.data.model.Country
import com.wachy.data.model.CountryRepository
import com.wachy.data.model.Gender
import com.wachy.data.model.ProfileInformation
import com.wachy.data.model.User
import com.wachy.data.model.UsernameAvailabilityStatus
import com.wachy.data.model.UsernameValidator
import com.wachy.data.repository.AuthRepository
import com.wachy.data.repository.AuthResult
import com.wachy.data.repository.AuthType
import com.wachy.data.repository.OtpChallenge
import com.wachy.data.repository.SessionRepository
import com.wachy.data.repository.WachyRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class AuthUiState(
    // Global Auth State
    val isAuthenticated: Boolean = false,
    val isLoading: Boolean = false,
    val errorMessage: String? = null,

    // Phone Input State
    val selectedCountry: Country = CountryRepository.defaultCountry,
    val phoneNumberInput: String = "",
    val isPhoneValid: Boolean = false,

    // Email Input State
    val emailInput: String = "",
    val isEmailValid: Boolean = false,

    // OTP Challenge & Verification State
    val challenge: OtpChallenge = OtpChallenge(
        destination = "",
        maskedDestination = "",
        authType = AuthType.PHONE,
        codeLength = 6
    ),
    val otpCode: String = "",
    val isOtpVerifying: Boolean = false,
    val otpError: String? = null,
    val resendCountdown: Int = 30,
    val canResendOtp: Boolean = false,

    // Post-OTP Destination
    val authResult: AuthResult? = null,
    val termsAccepted: Boolean = false,
    val isRecordingTerms: Boolean = false,

    // Profile Setup State (New User Step)
    val profileName: String = "",
    val profileUsername: String = "",
    val usernameStatus: UsernameAvailabilityStatus = UsernameAvailabilityStatus.IDLE,
    val usernameFeedback: String? = null,
    val profileBirthDateMillis: Long? = null,
    val profileBirthDateFormatted: String = "",
    val profileGender: Gender? = null,
    val isProfileValid: Boolean = false,
    val isSavingProfile: Boolean = false,
    val profileError: String? = null,
    val currentUser: User? = null,

    // Session Management State
    val isRevokingAllSessions: Boolean = false,
    val sessionErrorMessage: String? = null,

    // Testing simulation flags
    val simulateExistingUser: Boolean = false,
    val configuredCodeLength: Int = 6
)

class AuthViewModel(
    private val authRepository: AuthRepository,
    private val wachyRepository: WachyRepository,
    private val sessionRepository: SessionRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private var countdownJob: Job? = null
    private var usernameCheckJob: Job? = null

    init {
        val persistedUser = authRepository.getPersistedUser()
        val persistedProfile = authRepository.getPersistedProfile()
        if (persistedUser != null || persistedProfile != null) {
            _uiState.value = _uiState.value.copy(
                currentUser = persistedUser,
                profileName = persistedProfile?.name.orEmpty(),
                profileUsername = persistedProfile?.username.orEmpty(),
                profileBirthDateMillis = persistedProfile?.birthDateMillis,
                profileBirthDateFormatted = persistedProfile?.birthDateFormatted.orEmpty(),
                profileGender = persistedProfile?.gender
            )
        }
    }

    fun hasPersistedUsername(): Boolean {
        val profile = authRepository.getPersistedProfile()
        return profile != null && UsernameValidator.validateFormat(profile.username) == null
    }

    fun hasActiveSession(): Boolean = authRepository.hasActiveLocalSession()

    // ==========================================
    // Phone Number Flow
    // ==========================================
    fun onCountrySelected(country: Country) {
        val isValid = CountryRepository.isPlausiblyValidNumber(
            country = country,
            digitsOnly = _uiState.value.phoneNumberInput.filter { it.isDigit() }
        )
        _uiState.value = _uiState.value.copy(
            selectedCountry = country,
            isPhoneValid = isValid,
            errorMessage = null
        )
    }

    fun onPhoneNumberChanged(newNumber: String) {
        val digitsOnly = newNumber.filter { it.isDigit() }
        val isValid = CountryRepository.isPlausiblyValidNumber(
            country = _uiState.value.selectedCountry,
            digitsOnly = digitsOnly
        )
        _uiState.value = _uiState.value.copy(
            phoneNumberInput = digitsOnly,
            isPhoneValid = isValid,
            errorMessage = null
        )
    }

    fun submitPhone(onSuccess: (destination: String) -> Unit) {
        val state = _uiState.value
        val digits = state.phoneNumberInput.filter { it.isDigit() }
        if (!state.isPhoneValid) {
            _uiState.value = state.copy(errorMessage = "Please enter a valid phone number.")
            return
        }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)
            val fullPhone = "${state.selectedCountry.dialCode}$digits"

            val result = authRepository.sendOtp(
                destination = fullPhone,
                type = AuthType.PHONE,
                expectedCodeLength = state.configuredCodeLength
            )

            if (result.isSuccess) {
                val challenge = result.getOrThrow()
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    challenge = challenge,
                    otpCode = "",
                    otpError = null
                )
                startResendCountdown()
                onSuccess(fullPhone)
            } else {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = "Failed to send code. Please try again."
                )
            }
        }
    }

    // ==========================================
    // Email Flow
    // ==========================================
    fun onEmailChanged(newEmail: String) {
        val trimmed = newEmail.trim()
        val isValid = isValidEmailFormat(trimmed)
        _uiState.value = _uiState.value.copy(
            emailInput = trimmed,
            isEmailValid = isValid,
            errorMessage = null
        )
    }

    fun submitEmail(onSuccess: (destination: String) -> Unit) {
        val state = _uiState.value
        val email = state.emailInput.trim()
        if (!state.isEmailValid) {
            _uiState.value = state.copy(errorMessage = "Please enter a valid email address.")
            return
        }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, errorMessage = null)

            val result = authRepository.sendOtp(
                destination = email,
                type = AuthType.EMAIL,
                expectedCodeLength = state.configuredCodeLength
            )

            if (result.isSuccess) {
                val challenge = result.getOrThrow()
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    challenge = challenge,
                    otpCode = "",
                    otpError = null
                )
                startResendCountdown()
                onSuccess(email)
            } else {
                _uiState.value = _uiState.value.copy(
                    isLoading = false,
                    errorMessage = "Failed to send code. Please try again."
                )
            }
        }
    }

    // ==========================================
    // OTP Verification Flow (Length-Agnostic)
    // ==========================================
    fun onOtpCodeChanged(newCode: String) {
        val maxLen = _uiState.value.challenge.codeLength
        val filtered = newCode.filter { it.isDigit() }.take(maxLen)
        _uiState.value = _uiState.value.copy(
            otpCode = filtered,
            otpError = null
        )
    }

    fun verifyOtp(
        onExistingUser: () -> Unit,
        onNewUser: () -> Unit
    ) {
        val state = _uiState.value
        val expectedLength = state.challenge.codeLength

        if (state.otpCode.length < expectedLength) {
            _uiState.value = state.copy(
                otpError = "Please enter the complete verification code."
            )
            return
        }

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isOtpVerifying = true, otpError = null)

            val result = authRepository.verifyOtp(
                destination = state.challenge.destination,
                otp = state.otpCode,
                type = state.challenge.authType
            )

            _uiState.value = _uiState.value.copy(isOtpVerifying = false)

            result.onSuccess { authResult ->
                _uiState.value = _uiState.value.copy(
                    authResult = authResult,
                    currentUser = authResult.user ?: _uiState.value.currentUser,
                    isAuthenticated = true
                )
                val existingWithUsername = authResult.isExistingUser &&
                        authResult.user != null &&
                        UsernameValidator.validateFormat(authResult.user.username) == null
                if (existingWithUsername) {
                    onExistingUser()
                } else {
                    onNewUser()
                }
            }.onFailure { error ->
                _uiState.value = _uiState.value.copy(
                    otpError = error.message ?: "Invalid verification code. Please check and try again."
                )
            }
        }
    }

    fun resendOtp() {
        val state = _uiState.value
        if (!state.canResendOtp || state.challenge.destination.isBlank()) return

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true, otpError = null)
            val result = authRepository.sendOtp(
                destination = state.challenge.destination,
                type = state.challenge.authType,
                expectedCodeLength = state.challenge.codeLength
            )
            _uiState.value = _uiState.value.copy(isLoading = false)
            if (result.isSuccess) {
                startResendCountdown()
            } else {
                _uiState.value = _uiState.value.copy(otpError = "Could not resend code. Please try again.")
            }
        }
    }

    private fun startResendCountdown() {
        countdownJob?.cancel()
        _uiState.value = _uiState.value.copy(resendCountdown = 30, canResendOtp = false)
        countdownJob = viewModelScope.launch {
            for (sec in 29 downTo 0) {
                delay(1000)
                _uiState.value = _uiState.value.copy(
                    resendCountdown = sec,
                    canResendOtp = sec == 0
                )
            }
        }
    }

    // ==========================================
    // Welcome / Terms & Consent Flow
    // ==========================================
    fun acceptTermsAndContinue(onConsentAccepted: () -> Unit) {
        val destination = _uiState.value.challenge.destination
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isRecordingTerms = true)
            authRepository.recordTermsConsent(destination = destination, version = "1.0.0")
            _uiState.value = _uiState.value.copy(
                isRecordingTerms = false,
                termsAccepted = true
            )
            onConsentAccepted()
        }
    }

    // ==========================================
    // Profile Information Flow (New User Step)
    // ==========================================
    fun onProfileNameChanged(name: String) {
        val currentState = _uiState.value
        val isValid = checkProfileValidity(
            name = name,
            usernameStatus = currentState.usernameStatus,
            birthDateMillis = currentState.profileBirthDateMillis,
            gender = currentState.profileGender
        )
        _uiState.value = currentState.copy(
            profileName = name,
            isProfileValid = isValid,
            profileError = null
        )
    }

    fun onProfileUsernameChanged(rawUsername: String) {
        val sanitized = rawUsername
            .removePrefix("@")
            .lowercase()
            .filter { it.isLetterOrDigit() || it == '_' || it == '.' }
            .take(UsernameValidator.MAX_LENGTH)

        usernameCheckJob?.cancel()

        val formatError = UsernameValidator.validateFormat(sanitized)
        if (sanitized.isEmpty()) {
            _uiState.value = _uiState.value.copy(
                profileUsername = "",
                usernameStatus = UsernameAvailabilityStatus.INVALID,
                usernameFeedback = "Username is required before entering Home.",
                isProfileValid = false,
                profileError = null
            )
            return
        }
        if (formatError != null) {
            _uiState.value = _uiState.value.copy(
                profileUsername = sanitized,
                usernameStatus = UsernameAvailabilityStatus.INVALID,
                usernameFeedback = formatError,
                isProfileValid = false,
                profileError = null
            )
            return
        }

        _uiState.value = _uiState.value.copy(
            profileUsername = sanitized,
            usernameStatus = UsernameAvailabilityStatus.CHECKING,
            usernameFeedback = "Checking availability...",
            isProfileValid = false,
            profileError = null
        )

        usernameCheckJob = viewModelScope.launch {
            delay(300)
            val result = authRepository.checkUsernameAvailability(sanitized)
            if (_uiState.value.profileUsername != sanitized) return@launch

            result.onSuccess { availability ->
                val status = if (availability.isAvailable) {
                    UsernameAvailabilityStatus.AVAILABLE
                } else {
                    UsernameAvailabilityStatus.TAKEN
                }
                val isValid = checkProfileValidity(
                    name = _uiState.value.profileName,
                    usernameStatus = status,
                    birthDateMillis = _uiState.value.profileBirthDateMillis,
                    gender = _uiState.value.profileGender
                )
                _uiState.value = _uiState.value.copy(
                    usernameStatus = status,
                    usernameFeedback = availability.message,
                    isProfileValid = isValid
                )
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(
                    usernameStatus = UsernameAvailabilityStatus.ERROR,
                    usernameFeedback = err.message ?: "Unable to check username availability right now.",
                    isProfileValid = false
                )
            }
        }
    }

    fun onProfileBirthDateSelected(millis: Long?, formatted: String) {
        val currentState = _uiState.value
        val isValid = checkProfileValidity(
            name = currentState.profileName,
            usernameStatus = currentState.usernameStatus,
            birthDateMillis = millis,
            gender = currentState.profileGender
        )
        _uiState.value = currentState.copy(
            profileBirthDateMillis = millis,
            profileBirthDateFormatted = formatted,
            isProfileValid = isValid,
            profileError = null
        )
    }

    fun onProfileGenderSelected(gender: Gender) {
        val currentState = _uiState.value
        val isValid = checkProfileValidity(
            name = currentState.profileName,
            usernameStatus = currentState.usernameStatus,
            birthDateMillis = currentState.profileBirthDateMillis,
            gender = gender
        )
        _uiState.value = currentState.copy(
            profileGender = gender,
            isProfileValid = isValid,
            profileError = null
        )
    }

    fun completeProfile(onSuccess: () -> Unit) {
        val state = _uiState.value
        val formatError = UsernameValidator.validateFormat(state.profileUsername)
        if (formatError != null) {
            _uiState.value = state.copy(
                usernameStatus = UsernameAvailabilityStatus.INVALID,
                usernameFeedback = formatError,
                isProfileValid = false
            )
            return
        }
        if (state.usernameStatus != UsernameAvailabilityStatus.AVAILABLE) {
            _uiState.value = state.copy(
                profileError = "Please choose an available username before continuing."
            )
            return
        }
        if (!state.isProfileValid) return

        val profile = ProfileInformation(
            name = state.profileName.trim(),
            username = UsernameValidator.normalize(state.profileUsername),
            birthDateMillis = state.profileBirthDateMillis,
            birthDateFormatted = state.profileBirthDateFormatted,
            gender = state.profileGender
        )

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSavingProfile = true, profileError = null)

            val destination = state.challenge.destination
            val saveResult = authRepository.saveProfile(destination, profile)

            saveResult.onSuccess { updatedUser ->
                wachyRepository.updateCurrentUser(updatedUser)
                _uiState.value = _uiState.value.copy(
                    isSavingProfile = false,
                    currentUser = updatedUser,
                    isAuthenticated = true
                )
                onSuccess()
            }.onFailure { err ->
                _uiState.value = _uiState.value.copy(
                    isSavingProfile = false,
                    profileError = err.message ?: "Could not save profile. Please try again."
                )
            }
        }
    }

    private fun checkProfileValidity(
        name: String,
        usernameStatus: UsernameAvailabilityStatus,
        birthDateMillis: Long?,
        gender: Gender?
    ): Boolean {
        val isNameValid = name.trim().length >= 2
        val isUsernameReady = usernameStatus == UsernameAvailabilityStatus.AVAILABLE
        val isDobValid = birthDateMillis != null && birthDateMillis <= System.currentTimeMillis()
        val isGenderValid = gender != null
        return isNameValid && isUsernameReady && isDobValid && isGenderValid
    }

    // ==========================================
    // Session Management (Current vs All Devices)
    // ==========================================
    fun logoutCurrentDevice(onLoggedOut: () -> Unit) {
        viewModelScope.launch {
            sessionRepository.logoutCurrentDevice()
            _uiState.value = _uiState.value.copy(
                isAuthenticated = false,
                sessionErrorMessage = null
            )
            onLoggedOut()
        }
    }

    fun logoutAllDevices(onRevoked: () -> Unit) {
        if (_uiState.value.isRevokingAllSessions) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(
                isRevokingAllSessions = true,
                sessionErrorMessage = null
            )
            val result = sessionRepository.revokeAllDevices()
            result.onSuccess {
                _uiState.value = _uiState.value.copy(
                    isRevokingAllSessions = false,
                    isAuthenticated = false,
                    sessionErrorMessage = null
                )
                onRevoked()
            }.onFailure { err ->
                // Honest failure: do NOT falsely mark the user as logged out from all devices
                _uiState.value = _uiState.value.copy(
                    isRevokingAllSessions = false,
                    sessionErrorMessage = err.message
                        ?: "Failed to revoke all active sessions. Please try again."
                )
            }
        }
    }

    fun clearSessionError() {
        _uiState.value = _uiState.value.copy(sessionErrorMessage = null)
    }

    // ==========================================
    // Simulation / Testing Helpers
    // ==========================================
    fun setSimulateExistingUser(isExisting: Boolean) {
        authRepository.setSimulatedExistingUser(isExisting)
        _uiState.value = _uiState.value.copy(simulateExistingUser = isExisting)
    }

    fun setConfiguredCodeLength(length: Int) {
        _uiState.value = _uiState.value.copy(
            configuredCodeLength = length,
            challenge = _uiState.value.challenge.copy(codeLength = length)
        )
    }

    private fun isValidEmailFormat(email: String): Boolean {
        return email.isNotBlank() &&
                email.contains("@") &&
                email.substringAfter("@").contains(".") &&
                !email.startsWith("@") &&
                !email.endsWith("@") &&
                email.length >= 5
    }
}
