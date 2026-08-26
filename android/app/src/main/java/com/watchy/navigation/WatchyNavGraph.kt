package com.watchy.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.watchy.data.repository.MockAuthRepositoryImpl
import com.watchy.data.repository.MockWatchyRepositoryImpl
import com.watchy.ui.screens.auth.EmailInputScreen
import com.watchy.ui.screens.auth.LoginScreen
import com.watchy.ui.screens.auth.OtpVerificationScreen
import com.watchy.ui.screens.auth.PhoneInputScreen
import com.watchy.ui.screens.auth.ProfileInformationScreen
import com.watchy.ui.screens.auth.WelcomeConsentScreen
import com.watchy.ui.screens.home.HomeScreen
import com.watchy.ui.screens.splash.SplashScreen
import com.watchy.viewmodel.AuthViewModel

@Composable
fun WatchyNavGraph(
    navController: NavHostController,
    startDestination: String = Screen.Splash.route
) {
    val watchyRepository = remember { MockWatchyRepositoryImpl() }
    val authRepository = remember { MockAuthRepositoryImpl(watchyRepository) }
    val authViewModel = remember { AuthViewModel(authRepository, watchyRepository) }
    val authState by authViewModel.uiState.collectAsState()

    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        // 1. Splash Screen
        composable(Screen.Splash.route) {
            SplashScreen(
                onNavigateNext = {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(Screen.Splash.route) { inclusive = true }
                    }
                }
            )
        }

        // 2. Login Screen (No bottom terms placeholder)
        composable(Screen.Login.route) {
            LoginScreen(
                onContinueWithGoogle = {
                    // Mock Google Authentication
                    authViewModel.setSimulateExistingUser(true)
                    navController.navigate(Screen.Home.route)
                },
                onContinueWithFacebook = {
                    // Mock Facebook Authentication
                    authViewModel.setSimulateExistingUser(true)
                    navController.navigate(Screen.Home.route)
                },
                onContinueWithEmail = {
                    navController.navigate(Screen.EmailInput.route)
                },
                onContinueWithPhone = {
                    navController.navigate(Screen.PhoneInput.route)
                }
            )
        }

        // 3. Phone Number Input Screen
        composable(Screen.PhoneInput.route) {
            PhoneInputScreen(
                selectedCountry = authState.selectedCountry,
                phoneNumber = authState.phoneNumberInput,
                isPhoneValid = authState.isPhoneValid,
                isLoading = authState.isLoading,
                errorMessage = authState.errorMessage,
                onCountrySelected = { authViewModel.onCountrySelected(it) },
                onPhoneNumberChanged = { authViewModel.onPhoneNumberChanged(it) },
                onContinue = {
                    authViewModel.submitPhone(
                        onSuccess = {
                            navController.navigate(Screen.OtpVerification.route)
                        }
                    )
                },
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        // 4. Email Input Screen
        composable(Screen.EmailInput.route) {
            EmailInputScreen(
                email = authState.emailInput,
                isEmailValid = authState.isEmailValid,
                isLoading = authState.isLoading,
                errorMessage = authState.errorMessage,
                onEmailChanged = { authViewModel.onEmailChanged(it) },
                onContinue = {
                    authViewModel.submitEmail(
                        onSuccess = {
                            navController.navigate(Screen.OtpVerification.route)
                        }
                    )
                },
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        // 5. OTP Verification Screen (Reusable for Phone and Email, Length-Agnostic)
        composable(Screen.OtpVerification.route) {
            OtpVerificationScreen(
                challenge = authState.challenge,
                otpCode = authState.otpCode,
                isVerifying = authState.isOtpVerifying,
                errorMessage = authState.otpError,
                resendCountdown = authState.resendCountdown,
                canResend = authState.canResendOtp,
                onOtpChanged = { authViewModel.onOtpCodeChanged(it) },
                onVerify = {
                    authViewModel.verifyOtp(
                        onExistingUser = {
                            // Existing User -> Navigate directly to Home
                            navController.navigate(Screen.Home.route) {
                                popUpTo(Screen.Login.route) { inclusive = true }
                            }
                        },
                        onNewUser = {
                            // New User -> Navigate to Profile Information Screen (First)
                            navController.navigate(Screen.ProfileSetup.route) {
                                popUpTo(Screen.Login.route) { inclusive = false }
                            }
                        }
                    )
                },
                onResend = { authViewModel.resendOtp() },
                onChangeDestination = { navController.popBackStack() },
                onNavigateBack = { navController.popBackStack() }
            )
        }

        // 6. Profile Information Screen (New User step 1: Name, DOB, Gender)
        composable(Screen.ProfileSetup.route) {
            ProfileInformationScreen(
                name = authState.profileName,
                birthDateFormatted = authState.profileBirthDateFormatted,
                birthDateMillis = authState.profileBirthDateMillis,
                selectedGender = authState.profileGender,
                isSaving = authState.isSavingProfile,
                onNameChanged = { authViewModel.onProfileNameChanged(it) },
                onBirthDateSelected = { millis, formatted ->
                    authViewModel.onProfileBirthDateSelected(millis, formatted)
                },
                onGenderSelected = { authViewModel.onProfileGenderSelected(it) },
                onContinue = {
                    authViewModel.completeProfile(
                        onSuccess = {
                            // After completing profile info, proceed to Terms & Conditions Consent
                            navController.navigate(Screen.WelcomeConsent.route)
                        }
                    )
                },
                onNavigateBack = { navController.popBackStack() }
            )
        }

        // 7. Welcome / Terms & Privacy Consent Screen (New User step 2: Consent acceptance)
        composable(Screen.WelcomeConsent.route) {
            WelcomeConsentScreen(
                isLoading = authState.isRecordingTerms,
                onAcceptAndContinue = {
                    authViewModel.acceptTermsAndContinue(
                        onConsentAccepted = {
                            // After accepting terms, enter Home
                            navController.navigate(Screen.Home.route) {
                                popUpTo(Screen.Login.route) { inclusive = true }
                            }
                        }
                    )
                },
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        // 8. Home Screen (Existing User outcome or after profile setup)
        composable(Screen.Home.route) {
            HomeScreen(
                onNavigateCreateParty = { /* Party host */ },
                onNavigateJoinParty = { /* Party join */ },
                onNavigateProfile = { /* Profile */ },
                onNavigateSettings = { /* Settings */ }
            )
        }
    }
}
