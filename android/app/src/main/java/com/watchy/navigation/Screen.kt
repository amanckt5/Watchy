package com.watchy.navigation

sealed class Screen(val route: String) {
    object Splash : Screen("splash")
    object Login : Screen("login")
    object PhoneInput : Screen("phone_input")
    object EmailInput : Screen("email_input")
    object OtpVerification : Screen("otp_verification")
    object WelcomeConsent : Screen("welcome_consent")
    object ProfileSetup : Screen("profile_setup")
    object Home : Screen("home")
    
    // Preserved for future isolation/redesign
    object Onboarding : Screen("onboarding")
}
