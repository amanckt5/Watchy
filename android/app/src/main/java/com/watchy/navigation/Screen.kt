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
    object GlobalChat : Screen("global_chat")
    object GlobalChatComments : Screen("global_chat_comments/{messageId}") {
        fun createRoute(messageId: String) = "global_chat_comments/$messageId"
    }
    object Notifications : Screen("notifications")
    object Settings : Screen("settings")
    object Profile : Screen("profile")
    
    // Minimal navigation routes for future screens (to be designed later)
    object History : Screen("history")
    object Chat : Screen("chat")
    object Recents : Screen("recents")
    object CreateParty : Screen("create_party")
    
    // Preserved for future isolation/redesign
    object Onboarding : Screen("onboarding")
}
