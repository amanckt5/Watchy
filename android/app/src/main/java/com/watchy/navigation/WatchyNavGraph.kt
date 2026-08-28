package com.watchy.navigation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.watchy.data.repository.MockAuthRepositoryImpl
import com.watchy.data.repository.MockWatchyRepositoryImpl
import com.watchy.ui.components.WatchyBottomNavigationBar
import com.watchy.ui.screens.auth.EmailInputScreen
import com.watchy.ui.screens.auth.LoginScreen
import com.watchy.ui.screens.auth.OtpVerificationScreen
import com.watchy.ui.screens.auth.PhoneInputScreen
import com.watchy.ui.screens.auth.ProfileInformationScreen
import com.watchy.ui.screens.auth.WelcomeConsentScreen
import com.watchy.ui.screens.chat.GlobalChatCommentScreen
import com.watchy.ui.screens.chat.GlobalChatScreen
import com.watchy.ui.screens.home.HomeScreen
import com.watchy.ui.screens.notifications.NotificationsScreen
import com.watchy.ui.screens.profile.ProfileScreen
import com.watchy.ui.screens.settings.SettingsScreen
import com.watchy.ui.screens.splash.SplashScreen
import com.watchy.viewmodel.AuthViewModel
import com.watchy.viewmodel.GlobalChatViewModel
import com.watchy.viewmodel.HomeViewModel

@Composable
fun WatchyNavGraph(
    navController: NavHostController,
    startDestination: String = Screen.Splash.route
) {
    val watchyRepository = remember { MockWatchyRepositoryImpl() }
    val authRepository = remember { MockAuthRepositoryImpl(watchyRepository) }
    val authViewModel = remember { AuthViewModel(authRepository, watchyRepository) }
    val authState by authViewModel.uiState.collectAsState()
    val homeViewModel = remember { HomeViewModel() }
    val globalChatViewModel = remember { GlobalChatViewModel() }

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

        // 2. Login Screen
        composable(Screen.Login.route) {
            LoginScreen(
                onContinueWithGoogle = {
                    authViewModel.setSimulateExistingUser(true)
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
                },
                onContinueWithFacebook = {
                    authViewModel.setSimulateExistingUser(true)
                    navController.navigate(Screen.Home.route) {
                        popUpTo(Screen.Login.route) { inclusive = true }
                    }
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

        // 5. OTP Verification Screen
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
                            navController.navigate(Screen.Home.route) {
                                popUpTo(Screen.Login.route) { inclusive = true }
                            }
                        },
                        onNewUser = {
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

        // 6. Profile Information Screen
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
                            navController.navigate(Screen.WelcomeConsent.route)
                        }
                    )
                },
                onNavigateBack = { navController.popBackStack() }
            )
        }

        // 7. Welcome / Terms & Privacy Consent Screen
        composable(Screen.WelcomeConsent.route) {
            WelcomeConsentScreen(
                isLoading = authState.isRecordingTerms,
                onAcceptAndContinue = {
                    authViewModel.acceptTermsAndContinue(
                        onConsentAccepted = {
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

        // 8. Official NEW Home Screen
        composable(Screen.Home.route) {
            HomeScreen(
                viewModel = homeViewModel,
                onNavigateToGlobalChat = {
                    navController.navigate(Screen.GlobalChat.route)
                },
                onNavigateToNotifications = {
                    navController.navigate(Screen.Notifications.route)
                },
                onNavigateToSettings = {
                    navController.navigate(Screen.Settings.route)
                },
                onNavigateToProfile = {
                    navController.navigate(Screen.Profile.route)
                },
                onNavigateToHistory = {
                    navController.navigate(Screen.History.route)
                },
                onNavigateToChat = {
                    navController.navigate(Screen.Chat.route)
                },
                onNavigateToRecents = {
                    navController.navigate(Screen.Recents.route)
                },
                onNavigateToCreateParty = {
                    navController.navigate(Screen.CreateParty.route)
                }
            )
        }

        // 9. Global Chat Screen
        composable(Screen.GlobalChat.route) {
            GlobalChatScreen(
                viewModel = globalChatViewModel,
                onNavigateBack = { navController.popBackStack() },
                onOpenComments = { messageId ->
                    navController.navigate(Screen.GlobalChatComments.createRoute(messageId))
                },
                onNavigateToNotifications = {
                    navController.navigate(Screen.Notifications.route)
                }
            )
        }

        // 10. Dedicated Comment Thread Screen
        composable(
            route = Screen.GlobalChatComments.route,
            arguments = listOf(navArgument("messageId") { type = NavType.StringType })
        ) { backStackEntry ->
            val messageId = backStackEntry.arguments?.getString("messageId") ?: ""
            GlobalChatCommentScreen(
                messageId = messageId,
                viewModel = globalChatViewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        // 11. Watchy-Wide Shared Notification Center
        composable(Screen.Notifications.route) {
            NotificationsScreen(
                onNavigateBack = { navController.popBackStack() }
            )
        }

        // 12. Main Watchy Application Settings
        composable(Screen.Settings.route) {
            SettingsScreen(
                viewModel = homeViewModel,
                onNavigateBack = { navController.popBackStack() },
                onNavigateProfile = { navController.navigate(Screen.Profile.route) },
                onLogout = {
                    navController.navigate(Screen.Login.route) {
                        popUpTo(0) { inclusive = true }
                    }
                }
            )
        }

        // 13. User Profile Screen
        composable(Screen.Profile.route) {
            ProfileScreen(
                viewModel = homeViewModel,
                onNavigateBack = { navController.popBackStack() },
                onNavigateSettings = { navController.navigate(Screen.Settings.route) }
            )
        }

        // Minimal Placeholders for Future Screens (To be designed in future roadmaps)
        composable(Screen.History.route) {
            MinimalPlaceholderScreen(
                title = "Watched History",
                subtitle = "History screen will be designed in a future update.",
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Screen.Chat.route) {
            MainTabPlaceholderScreen(
                title = "Chat",
                subtitle = "Direct messaging and group chats will be designed in a future update.",
                currentRoute = Screen.Chat.route,
                onNavigateToRoute = { route ->
                    if (route == Screen.Home.route) {
                        navController.navigate(Screen.Home.route) {
                            popUpTo(Screen.Home.route) { inclusive = true }
                        }
                    } else {
                        navController.navigate(route)
                    }
                },
                onCreateParty = {
                    navController.navigate(Screen.CreateParty.route)
                }
            )
        }

        composable(Screen.Recents.route) {
            MainTabPlaceholderScreen(
                title = "Recents",
                subtitle = "Recent parties and watched history will be designed in a future update.",
                currentRoute = Screen.Recents.route,
                onNavigateToRoute = { route ->
                    if (route == Screen.Home.route) {
                        navController.navigate(Screen.Home.route) {
                            popUpTo(Screen.Home.route) { inclusive = true }
                        }
                    } else {
                        navController.navigate(route)
                    }
                },
                onCreateParty = {
                    navController.navigate(Screen.CreateParty.route)
                }
            )
        }

        composable(Screen.CreateParty.route) {
            MinimalPlaceholderScreen(
                title = "Create Watch Party",
                subtitle = "Create Party flow will be designed in a future update.",
                onNavigateBack = { navController.popBackStack() }
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MainTabPlaceholderScreen(
    title: String,
    subtitle: String,
    currentRoute: String,
    onNavigateToRoute: (String) -> Unit,
    onCreateParty: () -> Unit
) {
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(title, fontWeight = FontWeight.Bold) },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        },
        bottomBar = {
            WatchyBottomNavigationBar(
                currentRoute = currentRoute,
                onNavigateToRoute = onNavigateToRoute,
                onCreateParty = onCreateParty
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun MinimalPlaceholderScreen(
    title: String,
    subtitle: String,
    onNavigateBack: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(title, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.Default.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
