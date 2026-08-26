package com.watchy.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.watchy.data.model.Country
import com.watchy.data.model.CountryRepository
import com.watchy.data.model.Gender
import com.watchy.data.model.ProfileInformation
import com.watchy.data.model.User
import com.watchy.data.repository.AuthRepository
import com.watchy.data.repository.AuthResult
import com.watchy.data.repository.AuthType
import com.watchy.data.repository.OtpChallenge
import com.watchy.data.repository.WatchyRepository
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
    val profileBirthDateMillis: Long? = null,
    val profileBirthDateFormatted: String = "",
    val profileGender: Gender? = null,
    val isProfileValid: Boolean = false,
    val isSavingProfile: Boolean = false,

    // Testing simulation flags
    val simulateExistingUser: Boolean = false,
    val configuredCodeLength: Int = 6
)

class AuthViewModel(
    private val authRepository: AuthRepository,
    private val watchyRepository: WatchyRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(AuthUiState())
    val uiState: StateFlow<AuthUiState> = _uiState.asStateFlow()

    private var countdownJob: Job? = null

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
                    isAuthenticated = true
                )
                if (authResult.isExistingUser) {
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
            birthDateMillis = currentState.profileBirthDateMillis,
            gender = currentState.profileGender
        )
        _uiState.value = currentState.copy(
            profileName = name,
            isProfileValid = isValid
        )
    }

    fun onProfileBirthDateSelected(millis: Long?, formatted: String) {
        val currentState = _uiState.value
        val isValid = checkProfileValidity(
            name = currentState.profileName,
            birthDateMillis = millis,
            gender = currentState.profileGender
        )
        _uiState.value = currentState.copy(
            profileBirthDateMillis = millis,
            profileBirthDateFormatted = formatted,
            isProfileValid = isValid
        )
    }

    fun onProfileGenderSelected(gender: Gender) {
        val currentState = _uiState.value
        val isValid = checkProfileValidity(
            name = currentState.profileName,
            birthDateMillis = currentState.profileBirthDateMillis,
            gender = gender
        )
        _uiState.value = currentState.copy(
            profileGender = gender,
            isProfileValid = isValid
        )
    }

    fun completeProfile(onSuccess: () -> Unit) {
        val state = _uiState.value
        if (!state.isProfileValid) return

        val profile = ProfileInformation(
            name = state.profileName.trim(),
            birthDateMillis = state.profileBirthDateMillis,
            birthDateFormatted = state.profileBirthDateFormatted,
            gender = state.profileGender
        )

        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSavingProfile = true)

            // Save profile via authRepository
            val destination = state.challenge.destination
            val saveResult = authRepository.saveProfile(destination, profile)

            // Also update WatchyRepository current user display name
            saveResult.onSuccess { updatedUser ->
                watchyRepository.updateCurrentUser(updatedUser)
            }

            _uiState.value = _uiState.value.copy(isSavingProfile = false)
            onSuccess()
        }
    }

    private fun checkProfileValidity(
        name: String,
        birthDateMillis: Long?,
        gender: Gender?
    ): Boolean {
        val isNameValid = name.trim().length >= 2
        val isDobValid = birthDateMillis != null && birthDateMillis <= System.currentTimeMillis()
        val isGenderValid = gender != null
        return isNameValid && isDobValid && isGenderValid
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
