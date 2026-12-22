package com.wachy.navigation

import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerDefaults
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalDensity
import com.wachy.ui.components.WachyBottomNavigationBar
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.wachy.data.repository.MockAuthRepositoryImpl
import com.wachy.data.repository.MockModerationRepository
import com.wachy.data.repository.MockNotificationRepository
import com.wachy.data.repository.MockSessionRepository
import com.wachy.data.repository.MockSystemMessageRepository
import com.wachy.data.repository.MockWachyRepositoryImpl
import com.wachy.ui.components.WachyBottomNavigationBar
import com.wachy.ui.screens.auth.EmailInputScreen
import com.wachy.ui.screens.auth.LoginScreen
import com.wachy.ui.screens.auth.OtpVerificationScreen
import com.wachy.ui.screens.auth.PhoneInputScreen
import com.wachy.ui.screens.auth.ProfileInformationScreen
import com.wachy.ui.screens.auth.WelcomeConsentScreen
import com.wachy.ui.screens.chat.DmListScreen
import com.wachy.ui.screens.chat.DmRequestsScreen
import com.wachy.ui.screens.chat.DmThreadScreen
import com.wachy.ui.screens.chat.GlobalChatCommentScreen
import com.wachy.ui.screens.chat.GlobalChatScreen
import com.wachy.ui.screens.home.HomeScreen
import com.wachy.ui.screens.messages.SystemMessagesScreen
import com.wachy.ui.screens.notifications.NotificationsScreen
import com.wachy.ui.screens.party.CreatePartyScreen
import com.wachy.ui.screens.profile.ProfileScreen
import com.wachy.ui.screens.recents.RecentPeopleScreen
import com.wachy.ui.screens.room.WatchRoomScreen
import com.wachy.ui.screens.settings.SettingsScreen
import com.wachy.ui.screens.splash.SplashScreen
import com.wachy.ui.theme.WachyAccentPreset
import com.wachy.viewmodel.AuthViewModel
import com.wachy.viewmodel.DmViewModel
import com.wachy.viewmodel.GlobalChatViewModel
import com.wachy.viewmodel.HomeViewModel
import com.wachy.viewmodel.NotificationsViewModel
import com.wachy.viewmodel.SystemMessageViewModel

@Composable
fun WachyNavGraph(
    navController: NavHostController,
    startDestination: String = Screen.Splash.route,
    onAccentChanged: (WachyAccentPreset) -> Unit = {}
) {
    val context = LocalContext.current
    val appPrefs = remember(context) {
        context.applicationContext.getSharedPreferences("wachy_settings", Context.MODE_PRIVATE)
    }
    val appContext = remember(context) { context.applicationContext }
    val wachyRepository = remember { MockWachyRepositoryImpl() }
    val authRepository = remember(appContext) { MockAuthRepositoryImpl(wachyRepository, appContext) }
    val sessionRepository = remember(authRepository) { MockSessionRepository(authRepository) }
    val moderationRepository = remember(appContext) { MockModerationRepository(appContext) }
    val notificationRepository = remember(appContext, moderationRepository) {
        MockNotificationRepository(appContext, moderationRepository)
    }
    val systemMessageRepository = remember(appContext, moderationRepository) {
        MockSystemMessageRepository(appContext, moderationRepository)
    }
    val authFactory = remember(authRepository, wachyRepository, sessionRepository) {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return AuthViewModel(authRepository, wachyRepository, sessionRepository) as T
            }
        }
    }
    val notificationsFactory = remember(notificationRepository, moderationRepository) {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return NotificationsViewModel(notificationRepository, moderationRepository) as T
            }
        }
    }
    val systemMessageFactory = remember(systemMessageRepository, moderationRepository) {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return SystemMessageViewModel(systemMessageRepository, moderationRepository) as T
            }
        }
    }
    val homeFactory = remember(appPrefs) {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>): T {
                return HomeViewModel(appPrefs) as T
            }
        }
    }
    val authViewModel: AuthViewModel = viewModel(factory = authFactory)
    val homeViewModel: HomeViewModel = viewModel(factory = homeFactory)
    val notificationsViewModel: NotificationsViewModel = viewModel(factory = notificationsFactory)
    val systemMessageViewModel: SystemMessageViewModel = viewModel(factory = systemMessageFactory)
    val dmViewModel: DmViewModel = viewModel()
    val globalChatViewModel: GlobalChatViewModel = viewModel()

    // Subscribe ONLY to accentPreset at root so search/chat/toast/room updates never recompose NavHost or HorizontalPager
    val accentPresetFlow = remember(homeViewModel) {
        homeViewModel.uiState.map { it.accentPreset }.distinctUntilChanged()
    }
    val currentAccentPreset by accentPresetFlow.collectAsState(initial = WachyAccentPreset.DEFAULT)

    LaunchedEffect(currentAccentPreset) {
        onAccentChanged(currentAccentPreset)
    }

    val pagerState = rememberPagerState(
        initialPage = 0,
        pageCount = { PRIMARY_NAV_ROUTES.size }
    )
    val navScope = rememberCoroutineScope()

    val navigatePrimaryTab: (String) -> Unit = remember(navController, pagerState, navScope) {
        { route ->
            val targetIdx = PRIMARY_NAV_ROUTES.indexOf(route)
            if (targetIdx != -1) {
                val currentRoute = navController.currentBackStackEntry?.destination?.route
                if (currentRoute != Screen.Home.route) {
                    navController.popBackStack(Screen.Home.route, inclusive = false)
                }
                if (targetIdx != pagerState.targetPage || pagerState.isScrollInProgress) {
                    navScope.launch {
                        pagerState.animateScrollToPage(
                            page = targetIdx,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioNoBouncy,
                                stiffness = Spring.StiffnessMedium
                            )
                        )
                    }
                }
            } else {
                navController.navigate(route) {
                    popUpTo(Screen.Home.route) {
                        saveState = true
                    }
                    launchSingleTop = true
                    restoreState = true
                }
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = startDestination,
        enterTransition = {
            val fromIdx = PRIMARY_NAV_ROUTES.indexOf(initialState.destination.route)
            val toIdx = PRIMARY_NAV_ROUTES.indexOf(targetState.destination.route)
            if (fromIdx != -1 && toIdx != -1 && fromIdx != toIdx) {
                val forward = toIdx > fromIdx
                slideInHorizontally(
                    animationSpec = tween(240, easing = FastOutSlowInEasing),
                    initialOffsetX = { width -> if (forward) width else -width }
                ) + fadeIn(tween(180))
            } else {
                fadeIn(tween(180))
            }
        },
        exitTransition = {
            val fromIdx = PRIMARY_NAV_ROUTES.indexOf(initialState.destination.route)
            val toIdx = PRIMARY_NAV_ROUTES.indexOf(targetState.destination.route)
            if (fromIdx != -1 && toIdx != -1 && fromIdx != toIdx) {
                val forward = toIdx > fromIdx
                slideOutHorizontally(
                    animationSpec = tween(240, easing = FastOutSlowInEasing),
                    targetOffsetX = { width -> if (forward) -width / 3 else width / 3 }
                ) + fadeOut(tween(160))
            } else {
                fadeOut(tween(150))
            }
        },
        popEnterTransition = {
            val fromIdx = PRIMARY_NAV_ROUTES.indexOf(initialState.destination.route)
            val toIdx = PRIMARY_NAV_ROUTES.indexOf(targetState.destination.route)
            if (fromIdx != -1 && toIdx != -1 && fromIdx != toIdx) {
                val forward = toIdx > fromIdx
                slideInHorizontally(
                    animationSpec = tween(240, easing = FastOutSlowInEasing),
                    initialOffsetX = { width -> if (forward) width else -width }
                ) + fadeIn(tween(180))
            } else {
                fadeIn(tween(180))
            }
        },
        popExitTransition = {
            val fromIdx = PRIMARY_NAV_ROUTES.indexOf(initialState.destination.route)
            val toIdx = PRIMARY_NAV_ROUTES.indexOf(targetState.destination.route)
            if (fromIdx != -1 && toIdx != -1 && fromIdx != toIdx) {
                val forward = toIdx > fromIdx
                slideOutHorizontally(
                    animationSpec = tween(240, easing = FastOutSlowInEasing),
                    targetOffsetX = { width -> if (forward) -width / 3 else width / 3 }
                ) + fadeOut(tween(160))
            } else {
                fadeOut(tween(150))
            }
        }
    ) {
        // 1. Splash Screen
        composable(Screen.Splash.route) {
            SplashScreen(
                onNavigateNext = {
                    val destination = if (authViewModel.hasActiveSession() && authViewModel.hasPersistedUsername()) {
                        Screen.Home.route
                    } else {
                        Screen.Login.route
                    }
                    navController.navigate(destination) {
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
            val authState by authViewModel.uiState.collectAsState()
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
            val authState by authViewModel.uiState.collectAsState()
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
            val authState by authViewModel.uiState.collectAsState()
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

        // 6. Profile Information Screen (Mandatory Username + Profile Details)
        composable(Screen.ProfileSetup.route) {
            val authState by authViewModel.uiState.collectAsState()
            ProfileInformationScreen(
                name = authState.profileName,
                username = authState.profileUsername,
                usernameStatus = authState.usernameStatus,
                usernameFeedback = authState.usernameFeedback,
                birthDateFormatted = authState.profileBirthDateFormatted,
                birthDateMillis = authState.profileBirthDateMillis,
                selectedGender = authState.profileGender,
                isSaving = authState.isSavingProfile,
                errorMessage = authState.profileError,
                onNameChanged = { authViewModel.onProfileNameChanged(it) },
                onUsernameChanged = { authViewModel.onProfileUsernameChanged(it) },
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
            val authState by authViewModel.uiState.collectAsState()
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

        // 8. Primary 4-Tab HorizontalPager with isolated stationary floating WachyBottomNavigationBar
        composable(Screen.Home.route) {
            val isNotHome by remember(pagerState) {
                derivedStateOf { pagerState.currentPage != 0 }
            }
            val isHomePageActive by remember(pagerState) {
                derivedStateOf { pagerState.currentPage == 0 || pagerState.targetPage == 0 }
            }

            BackHandler(enabled = isNotHome) {
                navScope.launch {
                    pagerState.animateScrollToPage(
                        page = 0,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMedium
                        )
                    )
                }
            }

            Box(modifier = Modifier.fillMaxSize()) {
                HorizontalPager(
                    state = pagerState,
                    beyondViewportPageCount = 1,
                    flingBehavior = PagerDefaults.flingBehavior(
                        state = pagerState,
                        snapPositionalThreshold = 0.22f
                    ),
                    key = { page -> PRIMARY_NAV_ROUTES[page] },
                    modifier = Modifier.fillMaxSize()
                ) { page ->
                    when (PRIMARY_NAV_ROUTES[page]) {
                        Screen.Home.route -> {
                            HomeScreen(
                                viewModel = homeViewModel,
                                onNavigateToGlobalChat = { navigatePrimaryTab(Screen.GlobalChat.route) },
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
                                onNavigateToChat = { navigatePrimaryTab(Screen.Chat.route) },
                                onNavigateToRecents = {
                                    navController.navigate(Screen.Recents.route)
                                },
                                onNavigateToRecentPeople = { navigatePrimaryTab(Screen.RecentPeople.route) },
                                onNavigateToCreateParty = {
                                    navController.navigate(Screen.CreateParty.route)
                                },
                                onJoinParty = { roomId ->
                                    val joined = homeViewModel.enterRoomById(roomId)
                                    if (joined != null) {
                                        navController.navigate(Screen.WatchRoom.createRoute(joined.internalId))
                                    }
                                },
                                isActivePage = isHomePageActive,
                                showBottomNavBar = false
                            )
                        }

                        Screen.Chat.route -> {
                            DmListScreen(
                                dmViewModel = dmViewModel,
                                onOpenConversation = { conversationId ->
                                    navController.navigate(Screen.DmThread.createRoute(conversationId))
                                },
                                onOpenRequests = {
                                    navController.navigate(Screen.DmRequests.route)
                                },
                                onNavigateToRoute = { route ->
                                    if (route != Screen.Chat.route) {
                                        navigatePrimaryTab(route)
                                    }
                                },
                                onCreateParty = {
                                    navController.navigate(Screen.CreateParty.route)
                                },
                                showBottomNavBar = false
                            )
                        }

                        Screen.GlobalChat.route -> {
                            GlobalChatScreen(
                                viewModel = globalChatViewModel,
                                onNavigateBack = { navigatePrimaryTab(Screen.Home.route) },
                                onOpenComments = { messageId ->
                                    navController.navigate(Screen.GlobalChatComments.createRoute(messageId))
                                },
                                onNavigateToNotifications = {
                                    navController.navigate(Screen.Notifications.route)
                                },
                                reserveBottomNavSpace = true
                            )
                        }

                        Screen.RecentPeople.route -> {
                            RecentPeopleScreen(
                                viewModel = homeViewModel,
                                dmViewModel = dmViewModel,
                                onOpenProfile = { userId ->
                                    navController.navigate(Screen.UserProfile.createRoute(userId))
                                },
                                onNavigateToRoute = { route ->
                                    if (route != Screen.RecentPeople.route) {
                                        navigatePrimaryTab(route)
                                    }
                                },
                                onCreateParty = {
                                    navController.navigate(Screen.CreateParty.route)
                                },
                                showBottomNavBar = false
                            )
                        }
                    }
                }

                // Isolated bottom nav overlay: reading targetPage & IME insets here NEVER recomposes HorizontalPager
                PrimaryTabsBottomNavOverlay(
                    pagerState = pagerState,
                    onNavigateToRoute = navigatePrimaryTab,
                    onCreateParty = {
                        navController.navigate(Screen.CreateParty.route)
                    },
                    modifier = Modifier.align(Alignment.BottomCenter)
                )
            }
        }

        // 9. Global Chat Screen
        composable(Screen.GlobalChat.route) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .wachyHorizontalTabSwipe(
                        currentRoute = Screen.GlobalChat.route,
                        onNavigateToRoute = navigatePrimaryTab
                    )
            ) {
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

        // 11. Wachy-Wide Shared Notification Center
        composable(Screen.Notifications.route) {
            NotificationsScreen(
                viewModel = notificationsViewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        // 12. Main Wachy Application Settings
        composable(Screen.Settings.route) {
            val authState by authViewModel.uiState.collectAsState()
            SettingsScreen(
                viewModel = homeViewModel,
                onNavigateBack = { navController.popBackStack() },
                onNavigateProfile = { navController.navigate(Screen.Profile.route) },
                onNavigateSystemMessages = { navController.navigate(Screen.SystemMessages.route) },
                onLogout = {
                    authViewModel.logoutCurrentDevice {
                        navController.navigate(Screen.Login.route) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                },
                onLogoutAllDevices = {
                    authViewModel.logoutAllDevices {
                        navController.navigate(Screen.Login.route) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                },
                isRevokingAllSessions = authState.isRevokingAllSessions,
                sessionErrorMessage = authState.sessionErrorMessage,
                onDismissSessionError = { authViewModel.clearSessionError() }
            )
        }

        // 12b. System Messages Screen
        composable(Screen.SystemMessages.route) {
            SystemMessagesScreen(
                viewModel = systemMessageViewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        // 13. User Profile Screen
        composable(Screen.Profile.route) {
            val authState by authViewModel.uiState.collectAsState()
            ProfileScreen(
                viewModel = homeViewModel,
                currentUser = authState.currentUser,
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
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .wachyHorizontalTabSwipe(
                        currentRoute = Screen.Chat.route,
                        onNavigateToRoute = navigatePrimaryTab
                    )
            ) {
                DmListScreen(
                    dmViewModel = dmViewModel,
                    onOpenConversation = { conversationId ->
                        navController.navigate(Screen.DmThread.createRoute(conversationId))
                    },
                    onOpenRequests = {
                        navController.navigate(Screen.DmRequests.route)
                    },
                    onNavigateToRoute = { route ->
                        if (route != Screen.Chat.route) {
                            navigatePrimaryTab(route)
                        }
                    },
                    onCreateParty = {
                        navController.navigate(Screen.CreateParty.route)
                    }
                )
            }
        }

        composable(
            route = Screen.DmThread.route,
            arguments = listOf(navArgument("conversationId") { type = NavType.StringType })
        ) { backStackEntry ->
            val conversationId = backStackEntry.arguments?.getString("conversationId") ?: return@composable
            DmThreadScreen(
                conversationId = conversationId,
                dmViewModel = dmViewModel,
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(Screen.DmRequests.route) {
            DmRequestsScreen(
                dmViewModel = dmViewModel,
                onNavigateBack = { navController.popBackStack() },
                onOpenConversation = { conversationId ->
                    navController.navigate(Screen.DmThread.createRoute(conversationId))
                }
            )
        }

        composable(Screen.RecentPeople.route) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .wachyHorizontalTabSwipe(
                        currentRoute = Screen.RecentPeople.route,
                        onNavigateToRoute = navigatePrimaryTab
                    )
            ) {
                RecentPeopleScreen(
                    viewModel = homeViewModel,
                    dmViewModel = dmViewModel,
                    onOpenProfile = { userId ->
                        navController.navigate(Screen.UserProfile.createRoute(userId))
                    },
                    onNavigateToRoute = { route ->
                        if (route != Screen.RecentPeople.route) {
                            navigatePrimaryTab(route)
                        }
                    },
                    onCreateParty = {
                        navController.navigate(Screen.CreateParty.route)
                    }
                )
            }
        }

        composable(
            route = Screen.UserProfile.route,
            arguments = listOf(navArgument("userId") { type = NavType.StringType })
        ) { backStackEntry ->
            val userId = backStackEntry.arguments?.getString("userId") ?: return@composable
            val inspectedUser = homeViewModel.getRecentPersonById(userId)
            ProfileScreen(
                viewModel = homeViewModel,
                inspectedUser = inspectedUser,
                onNavigateBack = { navController.popBackStack() },
                onNavigateSettings = { navController.navigate(Screen.Settings.route) }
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
            CreatePartyScreen(
                homeViewModel = homeViewModel,
                onRoomCreated = { roomId ->
                    navController.navigate(Screen.WatchRoom.createRoute(roomId)) {
                        popUpTo(Screen.CreateParty.route) { inclusive = true }
                    }
                },
                onNavigateBack = { navController.popBackStack() }
            )
        }

        composable(
            route = Screen.WatchRoom.route,
            arguments = listOf(navArgument("roomId") { type = NavType.StringType })
        ) { backStackEntry ->
            val roomId = backStackEntry.arguments?.getString("roomId") ?: return@composable
            WatchRoomScreen(
                partyId = roomId,
                homeViewModel = homeViewModel,
                onOpenChat = { navController.navigate(Screen.GlobalChat.route) },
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
            WachyBottomNavigationBar(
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
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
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

@Composable
private fun PrimaryTabsBottomNavOverlay(
    pagerState: PagerState,
    onNavigateToRoute: (String) -> Unit,
    onCreateParty: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val isImeOpen = WindowInsets.ime.getBottom(density) > 0
    if (isImeOpen) return

    // targetPage updates immediately when a swipe commits — zero lag waiting for settle
    val activeTabRoute by remember(pagerState) {
        derivedStateOf {
            PRIMARY_NAV_ROUTES.getOrElse(pagerState.targetPage) { Screen.Home.route }
        }
    }

    WachyBottomNavigationBar(
        currentRoute = activeTabRoute,
        onNavigateToRoute = onNavigateToRoute,
        onCreateParty = onCreateParty,
        modifier = modifier
    )
}
