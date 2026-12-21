package com.wachy.navigation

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
    object SystemMessages : Screen("system_messages")
    object Settings : Screen("settings")
    object Profile : Screen("profile")
    
    // Minimal navigation routes for future screens (to be designed later)
    object History : Screen("history")
    object Chat : Screen("chat")
    object DmThread : Screen("dm_thread/{conversationId}") {
        fun createRoute(conversationId: String) = "dm_thread/$conversationId"
    }
    object DmRequests : Screen("dm_requests")
    object Recents : Screen("recents")
    object RecentPeople : Screen("recent_people")
    object UserProfile : Screen("user_profile/{userId}") {
        fun createRoute(userId: String) = "user_profile/$userId"
    }
    object CreateParty : Screen("create_party")
    object WatchRoom : Screen("watch_room/{roomId}") {
        fun createRoute(roomId: String) = "watch_room/$roomId"
    }

    // Preserved for future isolation/redesign
    object Onboarding : Screen("onboarding")
}
