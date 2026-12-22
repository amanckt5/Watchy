import React, { useState, useEffect, useRef } from 'react';
import {
  Smartphone,
  Layers,
  Code2,
  Lock,
  Phone,
  Mail,
  ShieldCheck,
  CheckCircle2,
  AlertCircle,
  Copy,
  Check,
  ArrowLeft,
  ChevronDown,
  Search,
  X,
  Play,
  RotateCcw,
  RefreshCw,
  Sun,
  Moon,
  Home,
  UserPlus,
  Palette,
  ExternalLink,
  Edit3,
  Sliders,
  FileText,
  ShieldAlert,
  Calendar,
  User,
  Sparkles,
  Heart,
  MessageSquare,
  Send,
  Smile,
  VolumeX,
  Volume2,
  Flag,
  MoreVertical,
  Film,
  Tv,
  Radio,
  Users,
  Flame,
  ThumbsUp,
  MessageCircle,
  Bell,
  BellOff,
  Settings,
  UserX,
  MessageSquareText,
  Home as HomeIcon,
  Crown,
  Clock,
  PlusCircle,
  KeyRound
} from 'lucide-react';
import {
  HomeScreenPreview,
  PrivatePasswordSubmitResult,
  RoomCodeLookupResult
} from './components/HomeScreenPreview';
import { CreateRoomScreen, RoomScreen } from './components/CreateAndRoomViews';
import { SettingsScreenPreview, APP_LANGUAGES } from './components/SettingsScreenPreview';
import { SystemMessagesScreen } from './components/SystemMessagesScreen';
import { NotificationsScreenPreview } from './components/NotificationsScreenPreview';
import { WachyErrorBoundary } from './components/WachyErrorBoundary';
import { ProfileScreenPreview } from './components/ProfileScreenPreview';
import { RecentPeopleScreen } from './components/RecentPeopleViews';
import { PermissionDialogPreview, PermissionType } from './components/PermissionDialogPreview';
import { WachyBottomNav, MainNavRoute } from './components/WachyBottomNav';
import { WachyWordmark } from './components/WachyWordmark';
import {
  applyAccentCssVars,
  getAccentPresetById,
  getNextSwipeRoute,
  loadSavedAccentId,
  PRIMARY_SWIPE_ORDER,
  saveAccentId
} from './utils/accentTheme';
import {
  DmContactProfileModal,
  DmListScreen,
  DmRequestsScreen,
  DmThreadScreen
} from './components/DmChatViews';
import {
  ConnectionRequest,
  DmContactProfile,
  DmConversation,
  DmDeleteMode,
  DmDeletionRecord,
  DmMessage,
  DmMessageType,
  INITIAL_CONNECTION_REQUESTS,
  INITIAL_DM_CONVERSATIONS,
  INITIAL_DM_MESSAGES
} from './types/dm';
import {
  PrivateJoinRequest,
  RoomChatMessage,
  RoomCodeCooldownRecord,
  RoomInvitation,
  RoomParticipant,
  RoomPermissionSet,
  RoomPrivacyOption,
  RoomType,
  WachyRoom
} from './types/room';
import { RecentPersonInteraction } from './types/recentPeople';
import {
  allocateRoomCode,
  canEnterRoomDirectly,
  canUserApproveRequests,
  canUserInvite,
  canUserManageVideo,
  canUserSendGroupChat,
  createInitialInvitations,
  createInitialRooms,
  CURRENT_PREVIEW_USER,
  DEFAULT_ROOM_CODE_CONFIG,
  DIRECTORY_PEERS,
  isRoomOwner,
  normalizeRoomCode,
  validateNumericPassword,
  validateVideoLink
} from './utils/roomLifecycle';
import {
  createInitialRecentPeople,
  createStressTestRecentPeople,
  upsertRecentInteraction
} from './utils/recentPeople';
import {
  UsernameAvailabilityStatus,
  loadPersistedProfile,
  mockUsernameRepository,
  sanitizeUsernameInput,
  savePersistedProfile,
  validateUsernameFormat
} from './utils/usernameValidation';
import { mockSessionRepository } from './utils/sessionRepository';

interface ScreenDef {
  id: string;
  name: string;
  order: number;
  route: string;
  title: string;
  subtitle: string;
  description: string;
  icon: React.ComponentType<{ className?: string }>;
  category: 'Entry' | 'Auth' | 'App';
}

const SCREENS: ScreenDef[] = [
  {
    id: 'splash',
    name: 'Splash',
    order: 1,
    route: 'splash',
    title: 'Wachy Splash',
    subtitle: 'Official Brand Entrance',
    description: 'Choreographed brand entrance featuring the official Wachy wordmark, "Watch it together" tagline, and auto-transition to Login.',
    icon: Play,
    category: 'Entry'
  },
  {
    id: 'login',
    name: 'Log In',
    order: 2,
    route: 'login',
    title: 'Wachy Login',
    subtitle: 'Watch it together',
    description: 'Passwordless authentication portal supporting Google, Facebook, Phone + OTP, and Email + OTP. (Terms/Privacy removed from Login footer as required).',
    icon: Lock,
    category: 'Auth'
  },
  {
    id: 'phone_input',
    name: 'Phone Auth',
    order: 3,
    route: 'phone_input',
    title: 'Enter Phone Number',
    subtitle: 'International validation & Country picker',
    description: 'International phone input with searchable country picker (flags, dial codes, min/max rules), local validation, and OTP trigger.',
    icon: Phone,
    category: 'Auth'
  },
  {
    id: 'email_input',
    name: 'Email Auth',
    order: 4,
    route: 'email_input',
    title: 'Enter Email',
    subtitle: 'Local email validation',
    description: 'Passwordless email entry with format validation, clean touch targets, and simulated OTP dispatch.',
    icon: Mail,
    category: 'Auth'
  },
  {
    id: 'otp_verification',
    name: 'OTP Verification',
    order: 5,
    route: 'otp_verification',
    title: 'Enter the verification code',
    subtitle: 'Unified length-agnostic verification',
    description: 'Single reusable length-agnostic OTP input field adapting naturally to 4, 6, or 8-digit challenges, with auto-focus, paste, 30s resend timer, and conditional routing.',
    icon: ShieldCheck,
    category: 'Auth'
  },
  {
    id: 'profile_setup',
    name: 'Profile Info',
    order: 6,
    route: 'profile_setup',
    title: 'Profile Information',
    subtitle: 'New User Step 1: Basic Details',
    description: 'Required profile information collecting Name, Date of Birth (calendar selector, no future dates), and Gender (3 icon-based cards: Male, Female, Other / LGBTQ+).',
    icon: UserPlus,
    category: 'Auth'
  },
  {
    id: 'welcome_consent',
    name: 'Welcome & Terms',
    order: 7,
    route: 'welcome_consent',
    title: 'Your account is ready.',
    subtitle: 'New User Step 2: Terms Consent',
    description: 'Welcome screen with community responsibility guidelines, interactive Terms & Privacy Policy links, and required "Accept and Continue" consent before entering Home.',
    icon: FileText,
    category: 'Auth'
  },
  {
    id: 'home',
    name: 'Home',
    order: 8,
    route: 'home',
    title: 'Wachy Home Hub',
    subtitle: 'Watch Parties & Discovery Hub',
    description: 'Official Wachy discovery hub with live party feed, categorized search, watched history, top bar with Wachy wordmark branding, application settings, and contextual permissions.',
    icon: HomeIcon,
    category: 'App'
  },
  {
    id: 'create_party',
    name: 'Create Room',
    order: 8,
    route: 'create_party',
    title: 'Create Room',
    subtitle: 'Watch Party or Hangout Room',
    description: 'Create a Watch Party (with supported video URL) or Hangout Room (empty video source) with Public or numeric-password Private privacy.',
    icon: PlusCircle,
    category: 'App'
  },
  {
    id: 'watch_room',
    name: 'Watch / Hangout Room',
    order: 8,
    route: 'watch_room',
    title: 'Active Room',
    subtitle: 'Watch Party & Hangout Experience',
    description: 'Unified room experience supporting Hangout-to-Watch-Party transitions, JIT mic permissions, room chat, invitations, join approvals, and owner/admin controls.',
    icon: Tv,
    category: 'App'
  },
  {
    id: 'chat',
    name: 'Chats (DM)',
    order: 9,
    route: 'chat',
    title: 'Direct Messages',
    subtitle: '1-on-1 Chats & Requests',
    description: 'Clean one-to-one messaging list with activity sorting, outgoing Sent/Read ticks, subtle online ring privacy indicator, and unified Connection Requests.',
    icon: MessageCircle,
    category: 'App'
  },
  {
    id: 'dm_requests',
    name: 'Connection Requests',
    order: 10,
    route: 'dm_requests',
    title: 'Connection Requests',
    subtitle: 'Unified Friend & DM Requests',
    description: 'Unified connection requests where accepting establishes friendship and enables one-to-one direct messaging, with Decline and Block confirmation.',
    icon: UserPlus,
    category: 'App'
  },
  {
    id: 'global_chat',
    name: 'Global Chat',
    order: 11,
    route: 'global_chat',
    title: 'Global Chat',
    subtitle: 'Unified Public Cinema Lounge',
    description: 'Unified Global Chat feed with 3-dot message menu, 9 reaction emojis, dedicated comment threads, and chat settings.',
    icon: MessageSquare,
    category: 'App'
  },
  {
    id: 'global_chat_comments',
    name: 'Comments',
    order: 10,
    route: 'global_chat_comments',
    title: 'Comment Thread',
    subtitle: 'Dedicated discussion thread',
    description: 'Dedicated thread screen showing parent message, conversation replies, 9 reactions, and moderation menu.',
    icon: MessageSquareText,
    category: 'App'
  },
  {
    id: 'recent_people',
    name: 'Recent People',
    order: 11,
    route: 'recent_people',
    title: 'Recent People',
    subtitle: 'Random Room Interactions (Max 100)',
    description: 'Up to 100 unique user profiles interacted with in random rooms, sorted newest first with direct profile inspection.',
    icon: Users,
    category: 'App'
  },
  {
    id: 'notifications',
    name: 'Notifications',
    order: 11,
    route: 'notifications',
    title: 'Notifications',
    subtitle: 'Wachy Notification Center',
    description: 'Shared application-wide notification center for watch party invitations, mentions, and system updates.',
    icon: Bell,
    category: 'App'
  },
  {
    id: 'system_messages',
    name: 'Wachy Messages',
    order: 12,
    route: 'system_messages',
    title: 'Wachy Messages',
    subtitle: 'System Message Center',
    description: 'Backend-controlled official announcements, maintenance notices, and emergency broadcasts.',
    icon: Bell,
    category: 'App'
  },
  {
    id: 'settings',
    name: 'Settings',
    order: 12,
    route: 'settings',
    title: 'Application Settings',
    subtitle: 'Preferences & System Controls',
    description: 'Main Wachy settings: Stop Invitations, NSFW content filter (age-gating ready), Picture-in-Picture, Language picker, and App permissions status.',
    icon: Settings,
    category: 'App'
  },
  {
    id: 'profile',
    name: 'Profile',
    order: 13,
    route: 'profile',
    title: 'User Profile',
    subtitle: 'Identity & Statistics',
    description: 'User profile with contextual avatar upload permissions, watch party stats, friends count, and preferences summary.',
    icon: User,
    category: 'App'
  }
];

interface CountryData {
  code: string;
  name: string;
  dialCode: string;
  flag: string;
  minLength: number;
  maxLength: number;
  hint: string;
}

const COUNTRIES: CountryData[] = [
  { code: 'US', name: 'United States', dialCode: '+1', flag: '🇺🇸', minLength: 10, maxLength: 10, hint: '555 123 4567' },
  { code: 'IN', name: 'India', dialCode: '+91', flag: '🇮🇳', minLength: 10, maxLength: 10, hint: '98765 43210' },
  { code: 'GB', name: 'United Kingdom', dialCode: '+44', flag: '🇬🇧', minLength: 10, maxLength: 11, hint: '7911 123456' },
  { code: 'CA', name: 'Canada', dialCode: '+1', flag: '🇨🇦', minLength: 10, maxLength: 10, hint: '555 123 4567' },
  { code: 'AU', name: 'Australia', dialCode: '+61', flag: '🇦🇺', minLength: 9, maxLength: 9, hint: '412 345 678' },
  { code: 'DE', name: 'Germany', dialCode: '+49', flag: '🇩🇪', minLength: 10, maxLength: 11, hint: '151 23456789' },
  { code: 'FR', name: 'France', dialCode: '+33', flag: '🇫🇷', minLength: 9, maxLength: 9, hint: '6 12 34 56 78' },
  { code: 'JP', name: 'Japan', dialCode: '+81', flag: '🇯🇵', minLength: 10, maxLength: 11, hint: '90 1234 5678' },
  { code: 'BR', name: 'Brazil', dialCode: '+55', flag: '🇧🇷', minLength: 10, maxLength: 11, hint: '11 91234 5678' },
  { code: 'AE', name: 'United Arab Emirates', dialCode: '+971', flag: '🇦🇪', minLength: 9, maxLength: 9, hint: '50 123 4567' },
  { code: 'SG', name: 'Singapore', dialCode: '+65', flag: '🇸🇬', minLength: 8, maxLength: 8, hint: '8123 4567' },
  { code: 'NG', name: 'Nigeria', dialCode: '+234', flag: '🇳🇬', minLength: 10, maxLength: 10, hint: '802 123 4567' }
];

const KOTLIN_CODE_SAMPLES: { [key: string]: { path: string; description: string; content: string } } = {
  'WelcomeConsentScreen.kt': {
    path: 'app/src/main/java/com/wachy/ui/screens/auth/WelcomeConsentScreen.kt',
    description: 'New user Welcome & Terms of Service consent screen with interactive legal links',
    content: `package com.wachy.ui.screens.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WelcomeConsentScreen(
    isLoading: Boolean,
    onAcceptAndContinue: () -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val scrollState = rememberScrollState()

    var activeLegalDialog by remember { mutableStateOf<String?>(null) } // "terms" | "privacy" | null

    Scaffold(
        topBar = {
            TopAppBar(
                title = {},
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = colorScheme.onBackground
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = colorScheme.background
                )
            )
        },
        containerColor = colorScheme.background,
        modifier = modifier
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 24.dp)
                .verticalScroll(scrollState),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Spacer(modifier = Modifier.height(8.dp))

                // Title
                Text(
                    text = "Your account is ready.",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 28.sp,
                        letterSpacing = (-0.5).sp
                    ),
                    color = colorScheme.onBackground
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Subtitle / Intro Message
                Text(
                    text = "Find people, join watch parties, chat, and discover a new way to watch together.",
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontSize = 16.sp,
                        lineHeight = 24.sp
                    ),
                    color = colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(32.dp))

                // Community Responsibility Card
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = colorScheme.surface,
                    border = androidx.compose.foundation.BorderStroke(
                        width = 1.dp,
                        color = colorScheme.outline.copy(alpha = 0.5f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .background(
                                    color = colorScheme.primary.copy(alpha = 0.12f),
                                    shape = RoundedCornerShape(10.dp)
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Security,
                                contentDescription = null,
                                tint = colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Community Responsibility",
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp
                                ),
                                color = colorScheme.onSurface
                            )

                            Spacer(modifier = Modifier.height(4.dp))

                            Text(
                                text = "Help us keep Wachy peaceful and respectful by behaving responsibly and reporting unlawful or harmful activity. We take reports seriously and take action when appropriate.",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = 13.sp,
                                    lineHeight = 19.sp
                                ),
                                color = colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(36.dp))

            // Bottom Action Area with Interactive Legal Consent
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Interactive Legal Consent Text
                val consentString = buildAnnotatedString {
                    append("By continuing, you agree to Wachy's ")
                    pushStringAnnotation(tag = "TERMS", annotation = "terms")
                    withStyle(
                        style = SpanStyle(
                            color = colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    ) {
                        append("Terms of Service")
                    }
                    pop()
                    append(" and acknowledge our ")
                    pushStringAnnotation(tag = "PRIVACY", annotation = "privacy")
                    withStyle(
                        style = SpanStyle(
                            color = colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    ) {
                        append("Privacy Policy")
                    }
                    pop()
                    append(".")
                }

                androidx.compose.foundation.text.ClickableText(
                    text = consentString,
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    ),
                    onClick = { offset ->
                        consentString.getStringAnnotations(tag = "TERMS", start = offset, end = offset)
                            .firstOrNull()?.let { activeLegalDialog = "terms" }
                        consentString.getStringAnnotations(tag = "PRIVACY", start = offset, end = offset)
                            .firstOrNull()?.let { activeLegalDialog = "privacy" }
                    },
                    modifier = Modifier.padding(horizontal = 8.dp)
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Primary Button: Accept and Continue
                Button(
                    onClick = onAcceptAndContinue,
                    enabled = !isLoading,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = colorScheme.primary,
                        contentColor = colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp)
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            color = colorScheme.onPrimary,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(20.dp)
                        )
                    } else {
                        Text(
                            text = "Accept and Continue",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            )
                        )
                    }
                }
            }
        }
    }
}`
  },
  'LoginScreen.kt': {
    path: 'app/src/main/java/com/wachy/ui/screens/auth/LoginScreen.kt',
    description: 'Clean Login screen without terms footer (moved to post-OTP new user consent)',
    content: `package com.wachy.ui.screens.auth

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun LoginScreen(
    onContinueWithGoogle: () -> Unit = {},
    onContinueWithFacebook: () -> Unit = {},
    onContinueWithEmail: () -> Unit = {},
    onContinueWithPhone: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp)
                .padding(top = 40.dp, bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(modifier = Modifier.height(16.dp))

            // Upper Branding Section
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "WACHY",
                    style = MaterialTheme.typography.displaySmall.copy(
                        fontWeight = FontWeight.Black,
                        letterSpacing = 6.sp,
                        fontSize = 32.sp
                    ),
                    color = colorScheme.onBackground
                )

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = "Watch it together",
                    style = MaterialTheme.typography.bodyLarge.copy(
                        fontWeight = FontWeight.Normal,
                        letterSpacing = 0.3.sp,
                        fontSize = 15.sp
                    ),
                    color = colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            // 4 Auth Action Cards Stack
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                AuthActionCard(
                    icon = { GoogleIconVector() },
                    label = "Continue with Google",
                    onClick = onContinueWithGoogle
                )

                AuthActionCard(
                    icon = { FacebookIconVector() },
                    label = "Continue with Facebook",
                    onClick = onContinueWithFacebook
                )

                AuthActionCard(
                    icon = {
                        Icon(
                            imageVector = Icons.Default.Email,
                            contentDescription = null,
                            tint = colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    label = "Continue with Email",
                    onClick = onContinueWithEmail
                )

                AuthActionCard(
                    icon = {
                        Icon(
                            imageVector = Icons.Default.Phone,
                            contentDescription = null,
                            tint = colorScheme.onSurface,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    label = "Continue with Phone Number",
                    onClick = onContinueWithPhone
                )
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}`
  },
  'WachyNavGraph.kt': {
    path: 'app/src/main/java/com/wachy/navigation/WachyNavGraph.kt',
    description: 'Central navigation graph with new user vs existing user branching and terms consent step',
    content: `package com.wachy.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.wachy.ui.screens.auth.*
import com.wachy.ui.screens.home.HomeScreen
import com.wachy.ui.screens.splash.SplashScreen
import com.wachy.viewmodel.AuthViewModel

@Composable
fun WachyNavGraph(
    navController: NavHostController,
    startDestination: String = Screen.Splash.route
) {
    val authViewModel = remember { ... }
    val authState by authViewModel.uiState.collectAsState()

    NavHost(
        navController = navController,
        startDestination = startDestination
    ) {
        composable(Screen.Splash.route) { ... }
        composable(Screen.Login.route) { ... }
        composable(Screen.PhoneInput.route) { ... }
        composable(Screen.EmailInput.route) { ... }

        // OTP Verification Screen
        composable(Screen.OtpVerification.route) {
            OtpVerificationScreen(
                ...,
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
                }
            )
        }

        // Profile Information Screen (New User Step 1: Basic Details)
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
                            // After saving profile, navigate to Welcome & Terms Consent
                            navController.navigate(Screen.WelcomeConsent.route)
                        }
                    )
                },
                onNavigateBack = { navController.popBackStack() }
            )
        }

        // Welcome / Terms & Privacy Consent Screen (New User Step 2: Consent)
        composable(Screen.WelcomeConsent.route) {
            WelcomeConsentScreen(
                isLoading = authState.isRecordingTerms,
                onAcceptAndContinue = {
                    authViewModel.acceptTermsAndContinue(
                        onConsentAccepted = {
                            // After accepting terms, enter Home Hub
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

        // Home Screen (Existing User outcome or after profile setup)
        composable(Screen.Home.route) {
            HomeScreen(...)
        }
    }
}`
  },
  'ProfileInformationScreen.kt': {
    path: 'app/src/main/java/com/wachy/ui/screens/auth/ProfileInformationScreen.kt',
    description: 'Jetpack Compose Profile Information Screen collecting strictly Name, Date of Birth, and Gender (3 icon-based cards)',
    content: `package com.wachy.ui.screens.auth

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Female
import androidx.compose.material.icons.filled.Male
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Transgender
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wachy.data.model.Gender
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProfileInformationScreen(
    name: String,
    birthDateFormatted: String,
    birthDateMillis: Long?,
    selectedGender: Gender?,
    isSaving: Boolean,
    onNameChanged: (String) -> Unit,
    onBirthDateSelected: (Long?, String) -> Unit,
    onGenderSelected: (Gender) -> Unit,
    onContinue: () -> Unit,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val scrollState = rememberScrollState()
    var showDatePickerDialog by remember { mutableStateOf(false) }

    val isNameValid = name.trim().length >= 2
    val isDobValid = birthDateMillis != null && birthDateMillis <= System.currentTimeMillis()
    val isGenderValid = selectedGender != null
    val isFormComplete = isNameValid && isDobValid && isGenderValid && !isSaving

    Scaffold(
        topBar = {
            TopAppBar(
                title = {},
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = colorScheme.onBackground
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = colorScheme.background)
            )
        },
        containerColor = colorScheme.background,
        modifier = modifier
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 24.dp)
                .verticalScroll(scrollState),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Profile Information",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        fontSize = 28.sp,
                        letterSpacing = (-0.5).sp
                    ),
                    color = colorScheme.onBackground
                )

                Spacer(modifier = Modifier.height(8.dp))

                Text(
                    text = "Enter your basic details to set up your account and start watching together.",
                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp, lineHeight = 21.sp),
                    color = colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(28.dp))

                // 1. NAME
                Text("Name", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = colorScheme.onBackground)
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = name,
                    onValueChange = onNameChanged,
                    placeholder = { Text("Enter your name", color = colorScheme.onSurfaceVariant.copy(alpha = 0.6f)) },
                    leadingIcon = { Icon(Icons.Default.Person, null, tint = if (name.isNotBlank()) colorScheme.primary else colorScheme.onSurfaceVariant) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Next),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Spacer(modifier = Modifier.height(24.dp))

                // 2. DATE OF BIRTH
                Text("Date of birth", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = colorScheme.onBackground)
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    onClick = { showDatePickerDialog = true },
                    shape = RoundedCornerShape(16.dp),
                    color = colorScheme.surface,
                    border = BorderStroke(1.dp, if (birthDateMillis != null) colorScheme.primary else colorScheme.outline.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth().height(56.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CalendarMonth, null, tint = if (birthDateMillis != null) colorScheme.primary else colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(if (birthDateFormatted.isNotBlank()) birthDateFormatted else "Select your birth date")
                        }
                        if (birthDateMillis != null) {
                            Icon(Icons.Default.CheckCircle, "Valid date", tint = colorScheme.primary)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // 3. GENDER (3 ICON-BASED VISUAL CARDS)
                Text("Gender", fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = colorScheme.onBackground)
                Spacer(modifier = Modifier.height(10.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GenderOptionCard(Gender.MALE, Icons.Default.Male, selectedGender == Gender.MALE, { onGenderSelected(Gender.MALE) }, Modifier.weight(1f))
                    GenderOptionCard(Gender.FEMALE, Icons.Default.Female, selectedGender == Gender.FEMALE, { onGenderSelected(Gender.FEMALE) }, Modifier.weight(1f))
                    GenderOptionCard(Gender.OTHER, Icons.Default.Transgender, selectedGender == Gender.OTHER, { onGenderSelected(Gender.OTHER) }, Modifier.weight(1.1f))
                }
            }

            Spacer(modifier = Modifier.height(36.dp))

            // 4. CONTINUE BUTTON
            Button(
                onClick = onContinue,
                enabled = isFormComplete,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth().height(54.dp).padding(bottom = 24.dp)
            ) {
                if (isSaving) {
                    CircularProgressIndicator(color = colorScheme.onPrimary, strokeWidth = 2.dp, modifier = Modifier.size(20.dp))
                } else {
                    Text("Continue", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                }
            }
        }
    }
}`
  },
  'ProfileInformation.kt': {
    path: 'app/src/main/java/com/wachy/data/model/ProfileInformation.kt',
    description: 'Profile data model capturing Name, Date of Birth, and Gender for future backend submission',
    content: `package com.wachy.data.model

enum class Gender(val displayName: String, val accessibilityLabel: String) {
    MALE("Male", "Male gender selection"),
    FEMALE("Female", "Female gender selection"),
    OTHER("Other / LGBTQ+", "Other or LGBTQ+ gender selection")
}

data class ProfileInformation(
    val name: String = "",
    val birthDateMillis: Long? = null,
    val birthDateFormatted: String = "",
    val gender: Gender? = null
) {
    val isValid: Boolean
        get() = name.trim().length >= 2 &&
                birthDateMillis != null &&
                birthDateMillis <= System.currentTimeMillis() &&
                gender != null
}`
  },
  'AuthRepository.kt': {
    path: 'app/src/main/java/com/wachy/data/repository/AuthRepository.kt',
    description: 'Repository handling authentication challenges, user existence check, and terms consent storage',
    content: `package com.wachy.data.repository

data class AuthResult(
    val isExistingUser: Boolean,
    val user: User?,
    val destination: String,
    val termsAccepted: Boolean = false,
    val termsAcceptedVersion: String? = null
)

interface AuthRepository {
    suspend fun sendOtp(destination: String, type: AuthType, expectedCodeLength: Int = 6): Result<OtpChallenge>
    suspend fun verifyOtp(destination: String, otp: String, type: AuthType): Result<AuthResult>
    suspend fun recordTermsConsent(destination: String, version: String = "1.0.0"): Result<Boolean>
    suspend fun saveProfile(destination: String, profile: ProfileInformation): Result<User>
    fun checkUserExists(destination: String): Boolean
    fun setSimulatedExistingUser(isExisting: Boolean)
}`
  },
  'HomeScreen.kt': {
    path: 'app/src/main/java/com/wachy/ui/screens/home/HomeScreen.kt',
    description: 'Official Wachy Home discovery and watch party hub with search, history button, 4 categories, and modular floating bottom navigation',
    content: `package com.wachy.ui.screens.home

import androidx.compose.animation.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wachy.data.model.*
import com.wachy.navigation.Screen
import com.wachy.ui.components.WachyBottomNavigationBar
import com.wachy.ui.theme.*
import com.wachy.viewmodel.HomeViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel,
    onNavigateToGlobalChat: () -> Unit,
    onNavigateToNotifications: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToProfile: () -> Unit,
    onNavigateToHistory: () -> Unit = {},
    onNavigateToChat: () -> Unit = {},
    onNavigateToRecents: () -> Unit = {},
    onNavigateToCreateParty: () -> Unit = {},
    onJoinParty: (String) -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            HomeTopBar(
                onOpenHamburger = { viewModel.setHamburgerOpen(true) },
                onNavigateToSettings = onNavigateToSettings,
                onNavigateToNotifications = onNavigateToNotifications,
                onNavigateToProfile = onNavigateToProfile
            )
        },
        bottomBar = {
            WachyBottomNavigationBar(
                currentRoute = Screen.Home.route,
                onNavigateToRoute = { route ->
                    when (route) {
                        Screen.Home.route -> { /* Already here */ }
                        Screen.GlobalChat.route -> onNavigateToGlobalChat()
                        Screen.Chat.route -> onNavigateToChat()
                        Screen.RecentPeople.route -> onNavigateToRecents()
                    }
                },
                onCreateParty = { viewModel.setCreatePartySheetOpen(true) }
            )
        }
    ) { paddingValues ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(paddingValues),
            contentPadding = PaddingValues(bottom = 80.dp)
        ) {
            // Search Bar + History Button Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedTextField(
                        value = uiState.searchQuery,
                        onValueChange = { viewModel.onSearchQueryChanged(it) },
                        placeholder = { Text("Search parties, videos, users") },
                        modifier = Modifier.weight(1f).height(52.dp),
                        shape = RoundedCornerShape(16.dp)
                    )
                    Surface(
                        onClick = onNavigateToHistory,
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.height(52.dp)
                    ) {
                        Text("History", modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp))
                    }
                }
            }

            // Categories: Invited | Friends | Trending | All
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CategoryFilter.values().forEach { category ->
                        FilterChip(
                            selected = uiState.selectedCategory == category,
                            onClick = { viewModel.onCategorySelected(category) },
                            label = { Text(category.displayName) }
                        )
                    }
                }
            }

            // Category Description Heading
            item {
                Text(
                    text = uiState.selectedCategory.headingDescription,
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                )
            }

            // Live Party Rooms Feed
            items(uiState.filteredPartyRooms, key = { it.id }) { room ->
                WatchPartyFeedCard(room = room, onJoinRoom = { onJoinParty(room.roomCode) })
            }
        }
    }
}`
  },
  'WachyBottomNavigationBar.kt': {
    path: 'app/src/main/java/com/wachy/ui/components/WachyBottomNavigationBar.kt',
    description: 'Rebalanced 5-slot floating translucent bottom navigation bar with exclusive Wachy custom icons for Home, Chats, +, Global Chat, and Recent People',
    content: `package com.wachy.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.wachy.navigation.Screen
import com.wachy.ui.theme.WachyPrimary

@Composable
fun WachyBottomNavigationBar(
    currentRoute: String,
    onNavigateToRoute: (String) -> Unit,
    onCreateParty: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.88f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.16f)),
            modifier = Modifier.fillMaxWidth().height(66.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BottomNavTabSlot("Home", currentRoute == Screen.Home.route, Modifier.weight(1f)) { onNavigateToRoute(Screen.Home.route) }
                BottomNavTabSlot("Chats", currentRoute == Screen.Chat.route, Modifier.weight(1f)) { onNavigateToRoute(Screen.Chat.route) }

                // Central '+' Independent Create Action (Exact Horizontal Center)
                Box(modifier = Modifier.weight(1f).fillMaxHeight(), contentAlignment = Alignment.Center) {
                    Box(
                        modifier = Modifier.size(46.dp).clip(RoundedCornerShape(16.dp))
                            .background(Brush.linearGradient(listOf(WachyPrimary, Color(0xFF8273F5))))
                            .border(1.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(16.dp))
                            .clickable { onCreateParty() },
                        contentAlignment = Alignment.Center
                    ) {
                        WachyCreateNavIcon(tint = Color.White)
                    }
                }

                BottomNavTabSlot("Global Chat", currentRoute == Screen.GlobalChat.route, Modifier.weight(1f)) { onNavigateToRoute(Screen.GlobalChat.route) }
                BottomNavTabSlot("Recent", currentRoute == Screen.RecentPeople.route, Modifier.weight(1f)) { onNavigateToRoute(Screen.RecentPeople.route) }
            }
        }
    }
}`
  },
  'GlobalChatScreen.kt': {
    path: 'app/src/main/java/com/wachy/ui/screens/chat/GlobalChatScreen.kt',
    description: 'Real-time cinema chat lounge with topic filters, bounded memory buffer, reactions, and moderation actions',
    content: `package com.wachy.ui.screens.chat

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlobalChatScreen(
    viewModel: GlobalChatViewModel,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Global Chat") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Category Filter Pills
            ChatCategoryFilterRow(
                selectedCategory = uiState.selectedCategory,
                onCategorySelected = viewModel::onCategorySelected
            )

            // Bounded Chat Message Feed
            LazyColumn(
                modifier = Modifier.weight(1f),
                reverseLayout = false
            ) {
                items(uiState.messages, key = { it.id }) { message ->
                    ChatMessageItem(
                        message = message,
                        onReactionClick = { emoji -> viewModel.toggleReaction(message.id, emoji) },
                        onReportUser = { viewModel.reportMessage(message.id) },
                        onMuteUser = { viewModel.muteUser(message.senderId) }
                    )
                }
            }

            // Message Input Bar
            ChatInputBar(
                text = uiState.inputText,
                onTextChange = viewModel::onInputTextChanged,
                onSend = viewModel::sendMessage
            )
        }
    }
}`
  }
};

export default function App() {
  const [activeTab, setActiveTab] = useState<'simulator' | 'architecture' | 'code'>('simulator');
  const [currentScreenId, setCurrentScreenId] = useState<string>('splash');
  const [themeMode, setThemeMode] = useState<'dark' | 'light'>('dark');
  const [activeCodeFile, setActiveCodeFile] = useState<string>('WelcomeConsentScreen.kt');
  const [copiedCode, setCopiedCode] = useState(false);

  // Phone Auth State
  const [selectedCountry, setSelectedCountry] = useState<CountryData>(COUNTRIES[0]);
  const [phoneNumber, setPhoneNumber] = useState<string>('');
  const [showCountrySheet, setShowCountrySheet] = useState<boolean>(false);
  const [countrySearchQuery, setCountrySearchQuery] = useState<string>('');

  // Email Auth State
  const [emailInput, setEmailInput] = useState<string>('');

  // OTP State (Length-Agnostic Challenge Model)
  const [authType, setAuthType] = useState<'phone' | 'email'>('phone');
  const [activeDestination, setActiveDestination] = useState<string>('+1 (555) 123-4567');
  const [maskedDestination, setMaskedDestination] = useState<string>('+1 ••••••4567');
  const [expectedCodeLength, setExpectedCodeLength] = useState<number>(6); // Configurable challenge length: 4, 6, 8
  const [otpValue, setOtpValue] = useState<string>('');
  const [otpError, setOtpError] = useState<string | null>(null);
  const [isVerifying, setIsVerifying] = useState<boolean>(false);
  const [isLoadingSend, setIsLoadingSend] = useState<boolean>(false);
  const [isRecordingConsent, setIsRecordingConsent] = useState<boolean>(false);
  const [resendCountdown, setResendCountdown] = useState<number>(30);
  const [canResend, setCanResend] = useState<boolean>(false);

  // User State Testing Toggle (Simulate Existing User vs New User)
  const [simulateExistingUser, setSimulateExistingUser] = useState<boolean>(false);
  const [termsAccepted, setTermsAccepted] = useState<boolean>(false);

  // Profile Setup State (New User + persisted username across restarts)
  const initialPersistedProfile = useRef(loadPersistedProfile()).current;
  const [profileName, setProfileName] = useState<string>(initialPersistedProfile?.name ?? '');
  const [profileUsername, setProfileUsername] = useState<string>(initialPersistedProfile?.username ?? '');
  const [usernameStatus, setUsernameStatus] = useState<UsernameAvailabilityStatus>(
    initialPersistedProfile?.username ? 'available' : 'idle'
  );
  const [usernameFeedback, setUsernameFeedback] = useState<string | null>(
    initialPersistedProfile?.username
      ? `@${initialPersistedProfile.username} saved on this device (preview mode).`
      : null
  );
  const [profileDob, setProfileDob] = useState<string>(initialPersistedProfile?.dob ?? '');
  const [profileGender, setProfileGender] = useState<'male' | 'female' | 'other' | null>(
    initialPersistedProfile?.gender ?? null
  );
  const [isSavingProfile, setIsSavingProfile] = useState<boolean>(false);
  const [isRevokingAllSessions, setIsRevokingAllSessions] = useState<boolean>(false);
  const [sessionErrorMessage, setSessionErrorMessage] = useState<string | null>(null);
  const usernameCheckTimerRef = useRef<number | null>(null);

  // Legal Preview Modal Dialog
  const [activeLegalModal, setActiveLegalModal] = useState<'terms' | 'privacy' | null>(null);

  // Global Chat State (Unified Single Feed, 9 Emojis, Dedicated Comment Threads, Chat Settings)
  const ALLOWED_EMOJIS = ['❤️', '👍', '👎', '😆', '😭', '🤡', '💀', '💋', '🐧'];
  
  const [chatInputText, setChatInputText] = useState('');
  const [commentInputText, setCommentInputText] = useState('');
  const [activeCommentMessageId, setActiveCommentMessageId] = useState<string | null>(null);
  
  const [mutedUsers, setMutedUsers] = useState<Array<{ userId: string; displayName: string; username: string }>>([]);
  const [globalChatNotificationsEnabled, setGlobalChatNotificationsEnabled] = useState<boolean>(true);
  const [isGlobalChatSettingsOpen, setIsGlobalChatSettingsOpen] = useState<boolean>(false);
  
  const [selectedProfileUser, setSelectedProfileUser] = useState<{
    userId: string;
    displayName: string;
    username: string;
    bio: string;
    isOnline: boolean;
  } | null>(null);

  const [activeReportTarget, setActiveReportTarget] = useState<{
    targetId: string;
    authorName: string;
    authorUsername: string;
    contentSnippet: string;
  } | null>(null);

  const [activeReactionPickerMsgId, setActiveReactionPickerMsgId] = useState<string | null>(null);
  const [activeReactionPickerCommentId, setActiveReactionPickerCommentId] = useState<string | null>(null);
  const [openMessageMenuId, setOpenMessageMenuId] = useState<string | null>(null);
  const [openCommentMenuId, setOpenCommentMenuId] = useState<string | null>(null);
  const [chatNotification, setChatNotification] = useState<string | null>(null);
  const chatBottomRef = useRef<HTMLDivElement | null>(null);
  const commentsBottomRef = useRef<HTMLDivElement | null>(null);

  const [chatMessages, setChatMessages] = useState<Array<{
    id: string;
    senderId: string;
    senderName: string;
    senderUsername: string;
    senderAvatar: string;
    content: string;
    timestamp: string;
    reactions: { [emoji: string]: number };
    userReaction: string | null;
    commentCount: number;
    isOnline: boolean;
    isSelf: boolean;
  }>>([
    {
      id: 'msg-1',
      senderId: 'user-kai',
      senderName: 'Kai Tanaka',
      senderUsername: 'kai_cinema',
      senderAvatar: 'https://images.unsplash.com/photo-1535713875002-d1d0cf377fde?w=100&auto=format&fit=crop&q=60',
      content: 'Starting an Interstellar 4K IMAX watch party in 15 minutes! Everyone is welcome to join the lobby.',
      timestamp: '12:41 PM',
      reactions: { '❤️': 8, '👍': 14, '🐧': 3 },
      userReaction: '❤️',
      commentCount: 2,
      isOnline: true,
      isSelf: false
    },
    {
      id: 'msg-2',
      senderId: 'user-elena',
      senderName: 'Elena Rostova',
      senderUsername: 'elena_films',
      senderAvatar: 'https://images.unsplash.com/photo-1494790108377-be9c29b29330?w=100&auto=format&fit=crop&q=60',
      content: 'The sound design and Hans Zimmer score in Dune Part Two is genuinely unmatched this decade.',
      timestamp: '12:42 PM',
      reactions: { '👍': 19, '😆': 4 },
      userReaction: null,
      commentCount: 1,
      isOnline: true,
      isSelf: false
    },
    {
      id: 'msg-3',
      senderId: 'user-marcus',
      senderName: 'Marcus Vance',
      senderUsername: 'marcus_v',
      senderAvatar: 'https://images.unsplash.com/photo-1570295999919-56ceb5ecca61?w=100&auto=format&fit=crop&q=60',
      content: 'Has anyone seen the new Chainsaw Man movie teaser? The MAPPA keyframes look unbelievable!',
      timestamp: '12:43 PM',
      reactions: { '💀': 12, '❤️': 6 },
      userReaction: null,
      commentCount: 0,
      isOnline: false,
      isSelf: false
    }
  ]);

  const [commentsByMessageId, setCommentsByMessageId] = useState<{
    [messageId: string]: Array<{
      id: string;
      messageId: string;
      senderId: string;
      senderName: string;
      senderUsername: string;
      senderAvatar: string;
      content: string;
      timestamp: string;
      reactions: { [emoji: string]: number };
      userReaction: string | null;
      isOnline: boolean;
      isSelf: boolean;
    }>;
  }>({
    'msg-1': [
      {
        id: 'c-1',
        messageId: 'msg-1',
        senderId: 'user-elena',
        senderName: 'Elena Rostova',
        senderUsername: 'elena_films',
        senderAvatar: 'https://images.unsplash.com/photo-1494790108377-be9c29b29330?w=100&auto=format&fit=crop&q=60',
        content: 'Count me in! Getting my headphones ready.',
        timestamp: '12:42 PM',
        reactions: { '👍': 4, '❤️': 2 },
        userReaction: '👍',
        isOnline: true,
        isSelf: false
      },
      {
        id: 'c-2',
        messageId: 'msg-1',
        senderId: 'user-marcus',
        senderName: 'Marcus Vance',
        senderUsername: 'marcus_v',
        senderAvatar: 'https://images.unsplash.com/photo-1570295999919-56ceb5ecca61?w=100&auto=format&fit=crop&q=60',
        content: 'Is spatial audio supported in this party?',
        timestamp: '12:44 PM',
        reactions: { '🐧': 1 },
        userReaction: null,
        isOnline: false,
        isSelf: false
      }
    ],
    'msg-2': [
      {
        id: 'c-3',
        messageId: 'msg-2',
        senderId: 'user-kai',
        senderName: 'Kai Tanaka',
        senderUsername: 'kai_cinema',
        senderAvatar: 'https://images.unsplash.com/photo-1535713875002-d1d0cf377fde?w=100&auto=format&fit=crop&q=60',
        content: 'Completely agree. Especially the worm-riding sequence!',
        timestamp: '12:45 PM',
        reactions: { '❤️': 3 },
        userReaction: null,
        isOnline: true,
        isSelf: false
      }
    ]
  });

  const handleSendChatMessage = () => {
    if (!chatInputText.trim()) return;
    const now = new Date();
    const timeString = now.toLocaleTimeString([], { hour: 'numeric', minute: '2-digit', hour12: true });
    
    const newMsg = {
      id: `msg-${Date.now()}`,
      senderId: 'current-user',
      senderName: profileName.trim() || 'You',
      senderUsername: (profileName.trim() || 'you').toLowerCase().replace(/\s+/g, '_'),
      senderAvatar: 'https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=100&auto=format&fit=crop&q=60',
      content: chatInputText.trim(),
      timestamp: timeString,
      reactions: {},
      userReaction: null,
      commentCount: 0,
      isOnline: true,
      isSelf: true
    };

    setChatMessages((prev) => {
      const updated = [...prev, newMsg];
      return updated.slice(-100); // Bounded to 100 messages
    });

    setChatInputText('');
    setTimeout(() => {
      chatBottomRef.current?.scrollIntoView({ behavior: 'smooth' });
    }, 100);
  };

  const handleSendComment = () => {
    if (!commentInputText.trim() || !activeCommentMessageId) return;
    const now = new Date();
    const timeString = now.toLocaleTimeString([], { hour: 'numeric', minute: '2-digit', hour12: true });

    const newComment = {
      id: `comment-${Date.now()}`,
      messageId: activeCommentMessageId,
      senderId: 'current-user',
      senderName: profileName.trim() || 'You',
      senderUsername: (profileName.trim() || 'you').toLowerCase().replace(/\s+/g, '_'),
      senderAvatar: 'https://images.unsplash.com/photo-1534528741775-53994a69daeb?w=100&auto=format&fit=crop&q=60',
      content: commentInputText.trim(),
      timestamp: timeString,
      reactions: {},
      userReaction: null,
      isOnline: true,
      isSelf: true
    };

    setCommentsByMessageId((prev) => ({
      ...prev,
      [activeCommentMessageId]: [...(prev[activeCommentMessageId] || []), newComment]
    }));

    // Update parent message comment count
    setChatMessages((prev) =>
      prev.map((msg) =>
        msg.id === activeCommentMessageId
          ? { ...msg, commentCount: msg.commentCount + 1 }
          : msg
      )
    );

    setCommentInputText('');
    setTimeout(() => {
      commentsBottomRef.current?.scrollIntoView({ behavior: 'smooth' });
    }, 100);
  };

  const handleToggleReaction = (msgId: string, emoji: string) => {
    if (!ALLOWED_EMOJIS.includes(emoji)) return;
    setChatMessages((prev) =>
      prev.map((msg) => {
        if (msg.id !== msgId) return msg;
        const currentReaction = msg.userReaction;
        const nextReactions = { ...msg.reactions };

        if (currentReaction === emoji) {
          // Toggle off
          const newCount = (nextReactions[emoji] || 1) - 1;
          if (newCount <= 0) delete nextReactions[emoji];
          else nextReactions[emoji] = newCount;
          return { ...msg, userReaction: null, reactions: nextReactions };
        } else {
          // Remove old reaction if any
          if (currentReaction && nextReactions[currentReaction]) {
            const oldRem = nextReactions[currentReaction] - 1;
            if (oldRem <= 0) delete nextReactions[currentReaction];
            else nextReactions[currentReaction] = oldRem;
          }
          nextReactions[emoji] = (nextReactions[emoji] || 0) + 1;
          return { ...msg, userReaction: emoji, reactions: nextReactions };
        }
      })
    );
    setActiveReactionPickerMsgId(null);
  };

  const handleToggleCommentReaction = (messageId: string, commentId: string, emoji: string) => {
    if (!ALLOWED_EMOJIS.includes(emoji)) return;
    setCommentsByMessageId((prev) => {
      const list = prev[messageId] || [];
      const updatedList = list.map((c) => {
        if (c.id !== commentId) return c;
        const currentReaction = c.userReaction;
        const nextReactions = { ...c.reactions };

        if (currentReaction === emoji) {
          const newCount = (nextReactions[emoji] || 1) - 1;
          if (newCount <= 0) delete nextReactions[emoji];
          else nextReactions[emoji] = newCount;
          return { ...c, userReaction: null, reactions: nextReactions };
        } else {
          if (currentReaction && nextReactions[currentReaction]) {
            const oldRem = nextReactions[currentReaction] - 1;
            if (oldRem <= 0) delete nextReactions[currentReaction];
            else nextReactions[currentReaction] = oldRem;
          }
          nextReactions[emoji] = (nextReactions[emoji] || 0) + 1;
          return { ...c, userReaction: emoji, reactions: nextReactions };
        }
      });
      return { ...prev, [messageId]: updatedList };
    });
    setActiveReactionPickerCommentId(null);
  };

  const handleMuteUser = (userId: string, displayName: string, username: string) => {
    if (!mutedUsers.some((u) => u.userId === userId)) {
      setMutedUsers((prev) => [...prev, { userId, displayName, username }]);
      showNotification(`Muted @${username}`);
    }
  };

  const handleUnmuteUser = (userId: string, username: string) => {
    setMutedUsers((prev) => prev.filter((u) => u.userId !== userId));
    showNotification(`Unmuted @${username}`);
  };

  const handleSubmitReport = () => {
    if (!activeReportTarget) return;
    showNotification(`Report submitted for @${activeReportTarget.authorUsername}`);
    setActiveReportTarget(null);
  };

  const showNotification = (msg: string) => {
    setChatNotification(msg);
    setTimeout(() => setChatNotification(null), 3000);
  };

  // Permissions State
  const [activePermissionType, setActivePermissionType] = useState<PermissionType | null>(null);
  const [grantedPermissions, setGrantedPermissions] = useState<Set<PermissionType>>(
    new Set(['notifications'])
  );

  const handleGrantPermission = (type: PermissionType) => {
    setGrantedPermissions((prev) => new Set([...prev, type]));
    setActivePermissionType(null);
    showNotification(`${type.charAt(0).toUpperCase() + type.slice(1)} permission granted!`);
  };

  // Privacy Setting: Show my online status (persisted in localStorage)
  const [showOnlineStatus, setShowOnlineStatus] = useState<boolean>(() => {
    try {
      const saved = localStorage.getItem('wachy_show_online_status');
      return saved === null ? true : saved === 'true';
    } catch {
      return true;
    }
  });

  const handleToggleShowOnlineStatus = () => {
    setShowOnlineStatus((prev) => {
      const next = !prev;
      try {
        localStorage.setItem('wachy_show_online_status', String(next));
      } catch {
        // Ignore storage errors
      }
      return next;
    });
  };

  const [lastSeenVisible, setLastSeenVisible] = useState<boolean>(() => {
    try {
      const saved = localStorage.getItem('wachy_last_seen_visible');
      return saved === null ? true : saved === 'true';
    } catch { return true; }
  });
  const handleToggleLastSeen = () => {
    setLastSeenVisible((prev) => {
      const next = !prev;
      try { localStorage.setItem('wachy_last_seen_visible', String(next)); } catch {}
      return next;
    });
  };

  const [invitationsAllowed, setInvitationsAllowed] = useState<boolean>(() => {
    try {
      const saved = localStorage.getItem('wachy_invitations_allowed');
      return saved === null ? true : saved === 'true';
    } catch { return true; }
  });
  const handleToggleInvitations = () => {
    setInvitationsAllowed((prev) => {
      const next = !prev;
      try { localStorage.setItem('wachy_invitations_allowed', String(next)); } catch {}
      return next;
    });
  };

  const [friendRequestAlertMode, setFriendRequestAlertMode] = useState<'popup' | 'silent'>(() => {
    try {
      const saved = localStorage.getItem('wachy_friend_request_alert_mode');
      return saved === 'silent' ? 'silent' : 'popup';
    } catch { return 'popup'; }
  });
  const handleChangeFriendRequestAlertMode = (mode: 'popup' | 'silent') => {
    setFriendRequestAlertMode(mode);
    try { localStorage.setItem('wachy_friend_request_alert_mode', mode); } catch {}
  };

  const [nsfwContentEnabled, setNsfwContentEnabled] = useState<boolean>(() => {
    try {
      const saved = localStorage.getItem('wachy_nsfw_enabled');
      return saved === 'true';
    } catch { return false; }
  });
  const handleToggleNsfw = () => {
    setNsfwContentEnabled((prev) => {
      const next = !prev;
      try { localStorage.setItem('wachy_nsfw_enabled', String(next)); } catch {}
      return next;
    });
  };

  const [pipEnabled, setPipEnabled] = useState<boolean>(() => {
    try {
      const saved = localStorage.getItem('wachy_pip_enabled');
      return saved === null ? true : saved === 'true';
    } catch { return true; }
  });
  const handleTogglePip = () => {
    setPipEnabled((prev) => {
      const next = !prev;
      try { localStorage.setItem('wachy_pip_enabled', String(next)); } catch {}
      return next;
    });
  };

  const [selectedLanguage, setSelectedLanguage] = useState(() => {
    try {
      const savedCode = localStorage.getItem('wachy_selected_language_code');
      const found = APP_LANGUAGES.find((l) => l.code === savedCode);
      return found || APP_LANGUAGES[0];
    } catch { return APP_LANGUAGES[0]; }
  });
  const handleSelectLanguage = (lang: typeof APP_LANGUAGES[0]) => {
    setSelectedLanguage(lang);
    try { localStorage.setItem('wachy_selected_language_code', lang.code); } catch {}
  };

  // Theme Accent Colour Setting (persisted in localStorage, synced to CSS vars)
  const [selectedAccentId, setSelectedAccentId] = useState<string>(() => loadSavedAccentId());

  useEffect(() => {
    applyAccentCssVars(getAccentPresetById(selectedAccentId), themeMode);
  }, [selectedAccentId, themeMode]);

  const handleSelectAccent = (accentId: string) => {
    const resolved = getAccentPresetById(accentId).id;
    setSelectedAccentId(resolved);
    saveAccentId(resolved);
  };

  // Lightweight horizontal swipe navigation across primary bottom-nav tabs
  // Strictly excludes central '+' Create Room, modals, inputs, buttons & horizontal scroll containers
  const swipeStartRef = useRef<{ x: number; y: number; pointerId: number } | null>(null);

  const shouldIgnoreSwipeTarget = (target: EventTarget | null): boolean => {
    if (!(target instanceof HTMLElement)) return true;
    if (
      target.closest(
        'input, textarea, select, button, a, [role="dialog"], [contenteditable="true"], [data-no-swipe="true"]'
      )
    ) {
      return true;
    }
    let node: HTMLElement | null = target;
    while (node) {
      const style = window.getComputedStyle(node);
      if (
        (style.overflowX === 'auto' || style.overflowX === 'scroll') &&
        node.scrollWidth > node.clientWidth + 2
      ) {
        return true;
      }
      node = node.parentElement;
    }
    return false;
  };

  const handleViewportPointerDown = (e: React.PointerEvent<HTMLDivElement>) => {
    if (e.pointerType === 'mouse' && e.button !== 0) return;
    if (!(PRIMARY_SWIPE_ORDER as readonly string[]).includes(currentScreenId)) {
      swipeStartRef.current = null;
      return;
    }
    if (shouldIgnoreSwipeTarget(e.target)) {
      swipeStartRef.current = null;
      return;
    }
    swipeStartRef.current = { x: e.clientX, y: e.clientY, pointerId: e.pointerId };
  };

  const handleViewportPointerUp = (e: React.PointerEvent<HTMLDivElement>) => {
    const start = swipeStartRef.current;
    swipeStartRef.current = null;
    if (!start || start.pointerId !== e.pointerId) return;
    const dx = e.clientX - start.x;
    const dy = e.clientY - start.y;
    if (Math.abs(dx) < 64 || Math.abs(dx) <= Math.abs(dy) * 1.6) return;
    const nextRoute = getNextSwipeRoute(currentScreenId, dx < 0 ? 'left' : 'right');
    if (nextRoute && nextRoute !== currentScreenId) {
      setCurrentScreenId(nextRoute);
    }
  };

  const handleViewportPointerCancel = () => {
    swipeStartRef.current = null;
  };

  // One-to-One DM State (isolated from Global Chat; Friend = DM Contact)
  const [dmConversations, setDmConversations] = useState<DmConversation[]>(INITIAL_DM_CONVERSATIONS);
  const [dmMessagesByConv, setDmMessagesByConv] = useState<Record<string, DmMessage[]>>(INITIAL_DM_MESSAGES);
  // Simulated peer-side visibility for mock representation of single-side vs both-sides deletion.
  // In production, both-sides deletion must be executed authoritatively by the backend server.
  const [peerVisibleConversationIds, setPeerVisibleConversationIds] = useState<string[]>(() =>
    INITIAL_DM_CONVERSATIONS.map((c) => c.id)
  );
  const [dmDeletionHistory, setDmDeletionHistory] = useState<DmDeletionRecord[]>([]);
  const [connectionRequests, setConnectionRequests] = useState<ConnectionRequest[]>(
    INITIAL_CONNECTION_REQUESTS
  );
  const [dmFriendIds, setDmFriendIds] = useState<string[]>([
    'user_elena',
    'user_kai',
    'user_sneha',
    'user_aryan',
    'user_marcus',
    'user_kenji'
  ]);
  const [outgoingFriendRequestIds, setOutgoingFriendRequestIds] = useState<string[]>([]);
  const [blockedUserIds, setBlockedUserIds] = useState<string[]>([]);
  const [blockedByUserIds] = useState<string[]>([]);
  const [activeDmConversationId, setActiveDmConversationId] = useState<string>('dm_elena');
  const [selectedDmProfile, setSelectedDmProfile] = useState<DmContactProfile | null>(null);

  // Centralized Room Lifecycle State (Watch Party & Hangout Rooms)
  const [rooms, setRooms] = useState<WachyRoom[]>(() => createInitialRooms());
  const [invitations, setInvitations] = useState<RoomInvitation[]>(() => createInitialInvitations());
  const [joinRequests, setJoinRequests] = useState<PrivateJoinRequest[]>([]);
  const [cooldownCodes, setCooldownCodes] = useState<RoomCodeCooldownRecord[]>([]);
  const [roomCodeCursor, setRoomCodeCursor] = useState<number>(15);
  const [activeRoomId, setActiveRoomId] = useState<string>('room_internal_001');
  const [roomChatByRoomId, setRoomChatByRoomId] = useState<Record<string, RoomChatMessage[]>>(() => ({
    room_internal_001: [
      {
        id: 'rc_init_001_j1',
        senderId: 'system',
        senderName: 'Wachy',
        content: 'Sophia Lin joined the room',
        timestampLabel: '2m ago'
      },
      {
        id: 'rc_init_001_m1',
        senderId: 'user-aryan',
        senderName: 'Aryan Sharma',
        content: 'Volume levels feel awesome right now. Ready when everyone is!',
        timestampLabel: '1m ago'
      },
      {
        id: 'rc_init_001_j2',
        senderId: 'system',
        senderName: 'Wachy',
        content: 'Marcus Cole joined the room',
        timestampLabel: 'Just now'
      }
    ],
    room_internal_002: [
      {
        id: 'rc_init_002_j1',
        senderId: 'system',
        senderName: 'Wachy',
        content: 'David Kim joined the room',
        timestampLabel: '4m ago'
      },
      {
        id: 'rc_init_002_m1',
        senderId: 'user-sophia',
        senderName: 'Sophia Lin',
        content: 'Pull up a chair! What sci-fi series should we queue next?',
        timestampLabel: '2m ago'
      }
    ]
  }));

  // Recent People Interaction History (max 100 unique random-room users; separate from Friends/DMs)
  const [recentPeople, setRecentPeople] = useState<RecentPersonInteraction[]>(() =>
    createInitialRecentPeople()
  );
  const [inspectedProfileUser, setInspectedProfileUser] =
    useState<RecentPersonInteraction | null>(null);
  const [profileReturnScreenId, setProfileReturnScreenId] = useState<string>('home');

  const handleRecordRoomInteraction = (
    roomId: string,
    participant: RoomParticipant,
    actionLabel: string
  ) => {
    const room = rooms.find((r) => r.internalId === roomId && r.status === 'ACTIVE');
    if (!room) return;
    setRecentPeople((prev) =>
      upsertRecentInteraction(
        prev,
        {
          userId: participant.userId,
          displayName: participant.displayName,
          username: participant.username,
          avatarUrl: participant.avatarUrl,
          bio: 'Random watch room participant.',
          lastInteractionText: actionLabel,
          lastRoomCode: room.roomCode,
          lastInteractedAtMs: Date.now()
        },
        CURRENT_PREVIEW_USER.userId
      )
    );
  };

  const appendRoomSystemMessage = (roomId: string, content: string) => {
    const sysMsg: RoomChatMessage = {
      id: `room_sys_${Date.now()}_${Math.random().toString(36).slice(2, 6)}`,
      senderId: 'system',
      senderName: 'Room System',
      content,
      timestampLabel: 'Just now'
    };
    setRoomChatByRoomId((prev) => ({
      ...prev,
      [roomId]: [...(prev[roomId] || []), sysMsg].slice(-100)
    }));
  };

  const handleCreateRoom = (params: {
    roomType?: 'WATCH_PARTY' | 'HANGOUT';
    videoUrlInput: string;
    customTitle: string;
    privacy: RoomPrivacyOption;
    numericPassword: string;
  }): { ok: true; roomId: string } | { ok: false; error: string } => {
    const roomType = params.roomType ?? 'WATCH_PARTY';
    const videoRes = validateVideoLink(params.videoUrlInput);
    if (roomType === 'WATCH_PARTY') {
      if (videoRes.kind === 'empty') {
        return {
          ok: false,
          error: 'Paste a playable video link to create a Watch Party, or switch to Hangout Room.'
        };
      }
      if (videoRes.kind === 'invalid') {
        return { ok: false, error: videoRes.errorMessage };
      }
    }
    if (params.privacy === 'PRIVATE') {
      const pwRes = validateNumericPassword(params.numericPassword);
      if (!pwRes.valid) {
        return {
          ok: false,
          error: 'errorMessage' in pwRes ? pwRes.errorMessage : 'Invalid password.'
        };
      }
    }

    const nowMs = Date.now();
    const activeCodes = rooms.filter((r) => r.status === 'ACTIVE').map((r) => r.roomCode);
    const { code, nextCursorSlot, activeCooldowns } = allocateRoomCode(
      activeCodes,
      cooldownCodes,
      roomCodeCursor,
      DEFAULT_ROOM_CODE_CONFIG,
      nowMs
    );

    const internalId = `room_${nowMs}`;
    const videoSource =
      roomType === 'WATCH_PARTY' && videoRes.kind === 'valid' ? videoRes.metadata : null;
    const cleanedTitle = params.customTitle.trim();
    const title =
      cleanedTitle ||
      videoSource?.title ||
      `${CURRENT_PREVIEW_USER.displayName}'s ${roomType === 'WATCH_PARTY' ? 'Watch Party' : 'Hangout Room'}`;

    const newRoom: WachyRoom = {
      internalId,
      roomCode: code,
      title,
      roomType,
      videoSource,
      privacy: params.privacy,
      numericPassword: params.privacy === 'PRIVATE' ? params.numericPassword : null,
      ownerId: CURRENT_PREVIEW_USER.userId,
      ownerName: CURRENT_PREVIEW_USER.displayName,
      ownerUsername: CURRENT_PREVIEW_USER.username,
      ownerAvatarUrl: CURRENT_PREVIEW_USER.avatarUrl,
      admins: [],
      participants: [
        {
          userId: CURRENT_PREVIEW_USER.userId,
          displayName: CURRENT_PREVIEW_USER.displayName,
          username: CURRENT_PREVIEW_USER.username,
          avatarUrl: CURRENT_PREVIEW_USER.avatarUrl,
          isOwner: true,
          isOnline: true
        }
      ],
      status: 'ACTIVE',
      hasFriendInside: false,
      isTrending: false,
      category: roomType === 'WATCH_PARTY' ? 'Watch Party' : 'Hangout',
      thumbnailUrl: videoSource?.thumbnailUrl,
      createdAtMs: nowMs
    };

    setRooms((prev) => [newRoom, ...prev]);
    setCooldownCodes(activeCooldowns);
    setRoomCodeCursor(nextCursorSlot);
    setActiveRoomId(internalId);
    setRoomChatByRoomId((prev) => ({
      ...prev,
      [internalId]: [
        {
          id: `room_sys_${nowMs}`,
          senderId: 'system',
          senderName: 'Room System',
          content: `${
            roomType === 'WATCH_PARTY' ? 'Watch Party' : 'Hangout Room'
          } ${code} created (${params.privacy === 'PRIVATE' ? 'Private' : 'Public'}).`,
          timestampLabel: 'Now'
        }
      ]
    }));
    setCurrentScreenId('watch_room');
    showNotification(`Created room ${code}`);
    return { ok: true, roomId: internalId };
  };

  const handleLookupRoomByCode = (rawCode: string): RoomCodeLookupResult => {
    const normalized = normalizeRoomCode(rawCode);
    if (!normalized) {
      return { kind: 'not_found', queryCode: rawCode };
    }
    const target = rooms.find((r) => normalizeRoomCode(r.roomCode) === normalized);
    if (!target) {
      return { kind: 'not_found', queryCode: normalized };
    }
    if (target.status !== 'ACTIVE') {
      return { kind: 'unavailable', reason: 'This room has ended and is no longer active.' };
    }
    if (canEnterRoomDirectly(target, CURRENT_PREVIEW_USER.userId, invitations, joinRequests)) {
      return { kind: 'public_or_authorized', room: target };
    }
    const existingPending = joinRequests.find(
      (req) =>
        req.roomId === target.internalId &&
        req.requesterId === CURRENT_PREVIEW_USER.userId &&
        req.status === 'PENDING'
    );
    if (existingPending) {
      return { kind: 'already_pending', roomCode: target.roomCode, request: existingPending };
    }
    return {
      kind: 'requires_password',
      roomCode: target.roomCode,
      hostDisplayName: target.ownerName
    };
  };

  const handleSubmitPrivatePassword = (
    roomCode: string,
    password: string
  ): PrivatePasswordSubmitResult => {
    const normalized = normalizeRoomCode(roomCode);
    const pwRes = validateNumericPassword(password);
    if (!pwRes.valid) {
      return {
        kind: 'error',
        message: 'errorMessage' in pwRes ? pwRes.errorMessage : 'Invalid password.'
      };
    }
    const target = rooms.find(
      (r) => normalizeRoomCode(r.roomCode) === normalized && r.status === 'ACTIVE'
    );
    if (!target) {
      return { kind: 'error', message: 'This room is no longer active.' };
    }
    if (target.numericPassword !== password) {
      return { kind: 'error', message: 'Incorrect room password. Please try again.' };
    }

    const existingPending = joinRequests.find(
      (req) =>
        req.roomId === target.internalId &&
        req.requesterId === CURRENT_PREVIEW_USER.userId &&
        req.status === 'PENDING'
    );
    if (existingPending) {
      return { kind: 'already_pending', request: existingPending };
    }

    const nowMs = Date.now();
    const newReq: PrivateJoinRequest = {
      id: `req_${nowMs}`,
      roomId: target.internalId,
      roomCode: target.roomCode,
      requesterId: CURRENT_PREVIEW_USER.userId,
      requesterName: CURRENT_PREVIEW_USER.displayName,
      requesterUsername: CURRENT_PREVIEW_USER.username,
      status: 'PENDING',
      createdAtMs: nowMs,
      updatedAtMs: nowMs
    };
    setJoinRequests((prev) => [...prev, newReq]);
    showNotification(`Password verified. Join request sent for ${target.roomCode}.`);
    return { kind: 'request_submitted', request: newReq };
  };

  const handleEnterRoom = (roomId: string) => {
    const target = rooms.find((r) => r.internalId === roomId && r.status === 'ACTIVE');
    if (!target) {
      showNotification('This room has ended or is no longer available.');
      return;
    }
    if (!canEnterRoomDirectly(target, CURRENT_PREVIEW_USER.userId, invitations, joinRequests)) {
      showNotification('Authorization required to join this Private room.');
      return;
    }
    const alreadyInRoom = target.participants.some((p) => p.userId === CURRENT_PREVIEW_USER.userId);
    setInvitations((prev) =>
      prev.map((inv) =>
        inv.roomId === roomId &&
        inv.targetUserId === CURRENT_PREVIEW_USER.userId &&
        inv.status === 'PENDING'
          ? { ...inv, status: 'ACCEPTED' }
          : inv
      )
    );
    if (!alreadyInRoom) {
      setRooms((prev) =>
        prev.map((r) => {
          if (r.internalId !== roomId) return r;
          if (
            r.participants.some((p) => p.userId === CURRENT_PREVIEW_USER.userId) ||
            r.participants.length >= 50
          ) {
            return r;
          }
          return {
            ...r,
            participants: [
              ...r.participants,
              {
                userId: CURRENT_PREVIEW_USER.userId,
                displayName: CURRENT_PREVIEW_USER.displayName,
                username: CURRENT_PREVIEW_USER.username,
                avatarUrl: CURRENT_PREVIEW_USER.avatarUrl,
                isOwner: false,
                isOnline: true
              }
            ]
          };
        })
      );
      appendRoomSystemMessage(roomId, `${CURRENT_PREVIEW_USER.displayName} joined the room`);
    }
    setActiveRoomId(roomId);
    setCurrentScreenId('watch_room');
  };

  const handleDeclineInvitation = (invitationId: string) => {
    setInvitations((prev) =>
      prev.map((inv) => (inv.id === invitationId ? { ...inv, status: 'DECLINED' } : inv))
    );
    showNotification('Invitation declined');
  };

  const handleApproveJoinRequest = (requestId: string, actorUserId: string = CURRENT_PREVIEW_USER.userId) => {
    const req = joinRequests.find((r) => r.id === requestId);
    if (!req) return;
    const targetRoom = rooms.find((r) => r.internalId === req.roomId && r.status === 'ACTIVE');
    if (!targetRoom || !canUserApproveRequests(targetRoom, actorUserId)) {
      showNotification('Missing permission to approve join requests.');
      return;
    }
    const alreadyParticipant = targetRoom.participants.some((p) => p.userId === req.requesterId);
    setJoinRequests((prev) =>
      prev.map((r) => (r.id === requestId ? { ...r, status: 'APPROVED', updatedAtMs: Date.now() } : r))
    );
    if (!alreadyParticipant) {
      setRooms((prev) =>
        prev.map((r) => {
          if (r.internalId !== req.roomId) return r;
          if (
            r.participants.some((p) => p.userId === req.requesterId) ||
            r.participants.length >= 50
          ) {
            return r;
          }
          return {
            ...r,
            participants: [
              ...r.participants,
              {
                userId: req.requesterId,
                displayName: req.requesterName,
                username: req.requesterUsername,
                isOwner: false,
                isOnline: true
              }
            ]
          };
        })
      );
      appendRoomSystemMessage(req.roomId, `${req.requesterName} joined the room`);
    }
    showNotification(`Approved ${req.requesterName} for ${targetRoom.roomCode}`);
  };

  const handleRejectJoinRequest = (requestId: string, actorUserId: string = CURRENT_PREVIEW_USER.userId) => {
    const req = joinRequests.find((r) => r.id === requestId);
    if (!req) return;
    const targetRoom = rooms.find((r) => r.internalId === req.roomId && r.status === 'ACTIVE');
    if (!targetRoom || !canUserApproveRequests(targetRoom, actorUserId)) {
      showNotification('Missing permission to reject join requests.');
      return;
    }
    setJoinRequests((prev) =>
      prev.map((r) => (r.id === requestId ? { ...r, status: 'REJECTED', updatedAtMs: Date.now() } : r))
    );
    showNotification(`Rejected ${req.requesterName}'s request`);
  };

  const handleSimulateJoinRequest = (roomId: string) => {
    const room = rooms.find((r) => r.internalId === roomId && r.status === 'ACTIVE');
    if (!room) return;
    const candidate =
      DIRECTORY_PEERS.find(
        (p) =>
          p.userId !== room.ownerId &&
          !joinRequests.some(
            (req) => req.roomId === roomId && req.requesterId === p.userId && req.status === 'PENDING'
          )
      ) || DIRECTORY_PEERS[0];
    const nowMs = Date.now();
    setJoinRequests((prev) => [
      ...prev,
      {
        id: `req_sim_${nowMs}`,
        roomId: room.internalId,
        roomCode: room.roomCode,
        requesterId: candidate.userId,
        requesterName: candidate.displayName,
        requesterUsername: candidate.username,
        status: 'PENDING',
        createdAtMs: nowMs,
        updatedAtMs: nowMs
      }
    ]);
    showNotification(`Incoming request from ${candidate.displayName}`);
  };

  const handleSendRoomInvite = (roomId: string, peerId: string) => {
    const room = rooms.find((r) => r.internalId === roomId && r.status === 'ACTIVE');
    const peer = DIRECTORY_PEERS.find((p) => p.userId === peerId);
    if (!room || !peer) return;
    if (!canUserInvite(room, CURRENT_PREVIEW_USER.userId)) {
      showNotification('You do not have permission to invite users to this room.');
      return;
    }
    const alreadyPending = invitations.some(
      (i) => i.roomId === roomId && i.targetUserId === peerId && i.status === 'PENDING'
    );
    if (alreadyPending) return;
    const nowMs = Date.now();
    const newInvite: RoomInvitation = {
      id: `inv_${nowMs}`,
      roomId: room.internalId,
      roomCode: room.roomCode,
      roomTitle: room.title,
      roomType: room.roomType,
      hostName: room.ownerName,
      targetUserId: peer.userId,
      targetUsername: peer.username,
      invitedByUserId: CURRENT_PREVIEW_USER.userId,
      status: 'PENDING',
      createdAtMs: nowMs
    };
    setInvitations((prev) => [newInvite, ...prev]);
    showNotification(`Invited ${peer.displayName} to ${room.roomCode}`);
  };

  const handleRevokeRoomInvite = (invitationId: string) => {
    setInvitations((prev) =>
      prev.map((inv) => (inv.id === invitationId ? { ...inv, status: 'REVOKED' } : inv))
    );
    showNotification('Invitation revoked');
  };

  const handleTransitionVideoSource = (
    roomId: string,
    rawUrl: string
  ): { ok: true } | { ok: false; error: string } => {
    const room = rooms.find((r) => r.internalId === roomId && r.status === 'ACTIVE');
    if (!room) return { ok: false, error: 'Room is no longer active.' };
    if (room.roomType !== 'WATCH_PARTY') {
      return {
        ok: false,
        error: 'Videos cannot be played inside a Hangout Room. Owner can switch room type in Settings.'
      };
    }
    if (!canUserManageVideo(room, CURRENT_PREVIEW_USER.userId)) {
      return { ok: false, error: 'Only the owner or a video-authorized admin can update the video.' };
    }
    const res = validateVideoLink(rawUrl);
    if (res.kind !== 'valid') {
      return {
        ok: false,
        error: res.kind === 'invalid' ? res.errorMessage : 'Paste a valid playable video URL.'
      };
    }
    setRooms((prev) =>
      prev.map((r) =>
        r.internalId === roomId
          ? {
              ...r,
              videoSource: res.metadata,
              thumbnailUrl: res.metadata.thumbnailUrl || r.thumbnailUrl
            }
          : r
      )
    );
    appendRoomSystemMessage(
      roomId,
      `Video updated to ${res.metadata.title} (${res.metadata.platform}).`
    );
    showNotification(`Video updated in ${room.roomCode}`);
    return { ok: true };
  };

  const handleConvertRoomType = (
    roomId: string,
    targetRoomType: RoomType,
    rawVideoUrl: string = ''
  ): { ok: true } | { ok: false; error: string } => {
    const room = rooms.find((r) => r.internalId === roomId && r.status === 'ACTIVE');
    if (!room) return { ok: false, error: 'Room is no longer active.' };
    if (!isRoomOwner(room, CURRENT_PREVIEW_USER.userId)) {
      return { ok: false, error: 'Only the room owner can change the room type.' };
    }
    if (room.roomType === targetRoomType) {
      return { ok: true };
    }

    if (targetRoomType === 'WATCH_PARTY') {
      const candidate = rawVideoUrl.trim() || room.videoSource?.rawUrl || '';
      const res = validateVideoLink(candidate);
      if (res.kind !== 'valid') {
        return {
          ok: false,
          error:
            res.kind === 'invalid'
              ? res.errorMessage
              : 'A valid video source is required before switching to a Watch Party.'
        };
      }
      setRooms((prev) =>
        prev.map((r) =>
          r.internalId === roomId
            ? {
                ...r,
                roomType: 'WATCH_PARTY',
                videoSource: res.metadata,
                category: r.category === 'Hangout' ? 'Watch Party' : r.category,
                thumbnailUrl: res.metadata.thumbnailUrl || r.thumbnailUrl
              }
            : r
        )
      );
      appendRoomSystemMessage(
        roomId,
        `Room changed to Watch Party: ${res.metadata.title} · Mic disabled.`
      );
      showNotification(`Switched to Watch Party (${room.roomCode})`);
      return { ok: true };
    }

    // WATCH_PARTY -> HANGOUT: release video source cleanly, preserve session & members
    setRooms((prev) =>
      prev.map((r) =>
        r.internalId === roomId
          ? {
              ...r,
              roomType: 'HANGOUT',
              videoSource: null,
              category: r.category === 'Watch Party' ? 'Hangout' : r.category
            }
          : r
      )
    );
    appendRoomSystemMessage(
      roomId,
      'Room changed to Hangout Room · Video stopped & mic enabled.'
    );
    showNotification(`Switched to Hangout Room (${room.roomCode})`);
    return { ok: true };
  };

  const handleUpdateRoomPrivacy = (
    roomId: string,
    privacy: RoomPrivacyOption,
    numericPassword: string = ''
  ): { ok: true } | { ok: false; error: string } => {
    const room = rooms.find((r) => r.internalId === roomId && r.status === 'ACTIVE');
    if (!room) return { ok: false, error: 'Room is no longer active.' };
    if (!isRoomOwner(room, CURRENT_PREVIEW_USER.userId)) {
      return { ok: false, error: 'Only the room owner can change room privacy.' };
    }
    if (privacy === 'PRIVATE') {
      const pwRes = validateNumericPassword(numericPassword);
      if (pwRes.valid === false) {
        return { ok: false, error: pwRes.errorMessage };
      }
    }
    setRooms((prev) =>
      prev.map((r) =>
        r.internalId === roomId
          ? {
              ...r,
              privacy,
              numericPassword: privacy === 'PRIVATE' ? numericPassword : null
            }
          : r
      )
    );
    showNotification(`Room privacy set to ${privacy === 'PRIVATE' ? 'Private' : 'Public'}`);
    return { ok: true };
  };

  const handleUpdateRoomSettings = (
    roomId: string,
    patch: Partial<
      Pick<
        WachyRoom,
        | 'allowHostOnlyPlayback'
        | 'allowVideoQueue'
        | 'allowGroupChat'
        | 'allowParticipantMic'
        | 'isVoiceEnabled'
      >
    >
  ) => {
    const room = rooms.find((r) => r.internalId === roomId && r.status === 'ACTIVE');
    if (!room || !isRoomOwner(room, CURRENT_PREVIEW_USER.userId)) return;
    setRooms((prev) =>
      prev.map((r) => (r.internalId === roomId ? { ...r, ...patch } : r))
    );
  };

  const handleUpdateAdminPermissions = (
    roomId: string,
    peerId: string,
    perms: RoomPermissionSet
  ) => {
    const room = rooms.find((r) => r.internalId === roomId);
    const peer = DIRECTORY_PEERS.find((p) => p.userId === peerId);
    if (!room || !peer || !isRoomOwner(room, CURRENT_PREVIEW_USER.userId)) return;

    const hasAnyPerm =
      perms.canApproveJoinRequests || perms.canInviteUsers || perms.canManageVideo;

    setRooms((prev) =>
      prev.map((r) => {
        if (r.internalId !== roomId) return r;
        const filtered = r.admins.filter((a) => a.userId !== peerId);
        return {
          ...r,
          admins: hasAnyPerm
            ? [
                ...filtered,
                {
                  userId: peer.userId,
                  displayName: peer.displayName,
                  username: peer.username,
                  permissions: perms,
                  assignedByOwnerId: r.ownerId
                }
              ]
            : filtered
        };
      })
    );
  };

  const handleDestroyRoom = (roomId: string) => {
    const room = rooms.find((r) => r.internalId === roomId);
    if (!room || !isRoomOwner(room, CURRENT_PREVIEW_USER.userId)) return;
    const nowMs = Date.now();
    setRooms((prev) =>
      prev.map((r) => (r.internalId === roomId ? { ...r, status: 'DESTROYED' } : r))
    );
    setInvitations((prev) =>
      prev.map((inv) =>
        inv.roomId === roomId && inv.status === 'PENDING'
          ? { ...inv, status: 'EXPIRED' }
          : inv
      )
    );
    setJoinRequests((prev) =>
      prev.map((req) =>
        req.roomId === roomId && req.status === 'PENDING'
          ? { ...req, status: 'EXPIRED', updatedAtMs: nowMs }
          : req
      )
    );
    setCooldownCodes((prev) => [
      ...prev.filter((c) => nowMs < c.availableAtMs),
      {
        roomCode: room.roomCode,
        releasedAtMs: nowMs,
        availableAtMs: nowMs + DEFAULT_ROOM_CODE_CONFIG.cooldownDurationMs
      }
    ]);
    setCurrentScreenId('home');
    showNotification(`Room ${room.roomCode} destroyed • Code placed in cooldown`);
  };

  const handleSendRoomChatMessage = (roomId: string, text: string) => {
    const clean = text.trim();
    if (!clean) return;
    const targetRoom = rooms.find((r) => r.internalId === roomId && r.status === 'ACTIVE');
    if (targetRoom && !canUserSendGroupChat(targetRoom, CURRENT_PREVIEW_USER.userId)) {
      showNotification('Group chat is currently restricted to Host & Admins.');
      return;
    }
    const msg: RoomChatMessage = {
      id: `room_msg_${Date.now()}`,
      senderId: CURRENT_PREVIEW_USER.userId,
      senderName: CURRENT_PREVIEW_USER.displayName,
      content: clean,
      timestampLabel: 'Now',
      isSelf: true
    };
    setRoomChatByRoomId((prev) => ({
      ...prev,
      [roomId]: [...(prev[roomId] || []), msg].slice(-100)
    }));

    const room = targetRoom;
    const activePeer = room?.participants.find(
      (p) => p.userId !== CURRENT_PREVIEW_USER.userId && p.userId !== 'system'
    );
    if (room && activePeer) {
      handleRecordRoomInteraction(room.internalId, activePeer, `Chatted in ${room.title}`);
    }
  };

  const handleOpenDmConversation = (conversationId: string) => {
    setDmConversations((prev) =>
      prev.map((c) => (c.id === conversationId ? { ...c, unreadCount: 0 } : c))
    );
    setActiveDmConversationId(conversationId);
    setCurrentScreenId('dm_thread');
  };

  const handleSendDmMessage = (
    conversationId: string,
    content: string,
    type: DmMessageType = 'text',
    attachmentLabel?: string
  ) => {
    const cleanText = content.trim();
    if (type === 'text' && !cleanText) return;
    const nowMs = Date.now();
    const newMsg: DmMessage = {
      id: `dm_msg_${nowMs}`,
      conversationId,
      senderId: 'me',
      isOutgoing: true,
      type,
      content: cleanText,
      attachmentLabel,
      timestampLabel: 'Just now',
      timestampMs: nowMs,
      status: 'sent'
    };

    setDmMessagesByConv((prev) => {
      const existing = prev[conversationId] || [];
      return {
        ...prev,
        [conversationId]: [...existing, newMsg].slice(-200)
      };
    });

    setDmConversations((prev) =>
      prev.map((c) =>
        c.id === conversationId
          ? {
              ...c,
              latestMessageText: cleanText,
              latestMessageType: type,
              latestMessageAttachmentLabel: attachmentLabel,
              latestMessageTimeLabel: 'Just now',
              latestMessageTimestampMs: nowMs,
              unreadCount: 0,
              isLatestOutgoing: true,
              latestMessageStatus: 'sent'
            }
          : c
      )
    );

    setPeerVisibleConversationIds((prev) =>
      prev.includes(conversationId) ? prev : [...prev, conversationId]
    );
  };

  const handleToggleDmMute = (conversationId: string) => {
    setDmConversations((prev) =>
      prev.map((c) => {
        if (c.id !== conversationId) return c;
        const nextMuted = !c.isMuted;
        showNotification(nextMuted ? `Muted ${c.participantName}` : `Unmuted ${c.participantName}`);
        return { ...c, isMuted: nextMuted };
      })
    );
  };

  const handleDeleteDmConversation = (
    conversationId: string,
    mode: DmDeleteMode = 'self_only'
  ) => {
    const target = dmConversations.find((c) => c.id === conversationId);
    setDmConversations((prev) => prev.filter((c) => c.id !== conversationId));
    setDmMessagesByConv((prev) => {
      const next = { ...prev };
      delete next[conversationId];
      return next;
    });
    if (mode === 'both_sides') {
      setPeerVisibleConversationIds((prev) => prev.filter((id) => id !== conversationId));
    }
    if (target) {
      setDmDeletionHistory((prev) =>
        [
          ...prev,
          {
            conversationId,
            participantId: target.participantId,
            mode,
            deletedAtMs: Date.now()
          }
        ].slice(-50)
      );
      showNotification(
        mode === 'both_sides'
          ? `Deleted chat with ${target.participantName} for both sides`
          : `Deleted chat with ${target.participantName} from your side`
      );
    }
  };

  const handleSendFriendRequest = (userId: string, displayName: string) => {
    if (
      !userId ||
      userId === CURRENT_PREVIEW_USER.userId ||
      blockedUserIds.includes(userId) ||
      blockedByUserIds.includes(userId) ||
      dmFriendIds.includes(userId) ||
      connectionRequests.some((r) => r.senderId === userId) ||
      outgoingFriendRequestIds.includes(userId)
    ) {
      return;
    }
    setOutgoingFriendRequestIds((prev) => (prev.includes(userId) ? prev : [...prev, userId]));
    showNotification(`Friend request sent to ${displayName}`);
  };

  const handleRemoveRecentPerson = (userId: string) => {
    const target = recentPeople.find((p) => p.userId === userId);
    if (!target) return;
    setRecentPeople((prev) => prev.filter((p) => p.userId !== userId));
    showNotification(`Removed ${target.displayName} from Recent People`);
  };

  const handleAcceptConnectionRequest = (requestId: string) => {
    const req = connectionRequests.find((r) => r.id === requestId);
    if (!req) return;
    if (blockedUserIds.includes(req.senderId) || blockedByUserIds.includes(req.senderId)) return;
    setConnectionRequests((prev) => prev.filter((r) => r.id !== requestId));
    setOutgoingFriendRequestIds((prev) => prev.filter((id) => id !== req.senderId));
    setDmFriendIds((prev) => (prev.includes(req.senderId) ? prev : [...prev, req.senderId]));

    const nowMs = Date.now();
    const introText = req.introMessage?.trim();
    const existing = dmConversations.find((c) => c.participantId === req.senderId);

    if (existing) {
      setDmConversations((prev) =>
        prev.map((c) =>
          c.id === existing.id
            ? {
                ...c,
                isFriend: true,
                ...(introText
                  ? {
                      latestMessageText: introText,
                      latestMessageType: 'text' as const,
                      latestMessageTimeLabel: 'Just now',
                      latestMessageTimestampMs: nowMs,
                      isLatestOutgoing: false,
                      unreadCount: c.unreadCount + 1
                    }
                  : {})
              }
            : c
        )
      );
      if (introText) {
        const introMsg: DmMessage = {
          id: `dm_msg_req_${nowMs}`,
          conversationId: existing.id,
          senderId: req.senderId,
          isOutgoing: false,
          type: 'text',
          content: introText,
          timestampLabel: 'Just now',
          timestampMs: nowMs
        };
        setDmMessagesByConv((prev) => ({
          ...prev,
          [existing.id]: [...(prev[existing.id] || []), introMsg].slice(-200)
        }));
      }
      showNotification(`Connected with ${req.displayName}`);
      return;
    }

    const newConvId = `dm_${req.senderId}`;
    const firstMsgs: DmMessage[] = introText
      ? [
          {
            id: `dm_msg_req_${nowMs}`,
            conversationId: newConvId,
            senderId: req.senderId,
            isOutgoing: false,
            type: 'text',
            content: introText,
            timestampLabel: 'Just now',
            timestampMs: nowMs
          }
        ]
      : [];

    const newConv: DmConversation = {
      id: newConvId,
      participantId: req.senderId,
      participantName: req.displayName,
      participantUsername: req.username,
      participantAvatar: req.avatar,
      participantBio: req.bio,
      isFriend: true,
      isOnline: req.isOnline,
      participantAllowsOnlineStatus: req.allowsOnlineStatus,
      latestMessageText: introText || 'Connected — say hello!',
      latestMessageType: 'text',
      latestMessageTimeLabel: 'Just now',
      latestMessageTimestampMs: nowMs,
      unreadCount: introText ? 1 : 0,
      isLatestOutgoing: false,
      isMuted: false
    };
    setDmConversations((prev) => [newConv, ...prev]);
    setDmMessagesByConv((prev) => ({ ...prev, [newConvId]: firstMsgs }));
    setPeerVisibleConversationIds((prev) =>
      prev.includes(newConvId) ? prev : [...prev, newConvId]
    );
    showNotification(`Connected with ${req.displayName}`);
  };

  const handleDeclineConnectionRequest = (requestId: string) => {
    const req = connectionRequests.find((r) => r.id === requestId);
    setConnectionRequests((prev) => prev.filter((r) => r.id !== requestId));
    if (req) {
      showNotification(`Declined request from ${req.displayName}`);
    }
  };

  const handleBlockDmUser = (userId: string, username: string) => {
    const removedConvIds = dmConversations
      .filter((c) => c.participantId === userId)
      .map((c) => c.id);

    setBlockedUserIds((prev) => (prev.includes(userId) ? prev : [...prev, userId]));
    setDmFriendIds((prev) => prev.filter((id) => id !== userId));
    setOutgoingFriendRequestIds((prev) => prev.filter((id) => id !== userId));
    setDmConversations((prev) => prev.filter((c) => c.participantId !== userId));
    setDmMessagesByConv((prev) => {
      const next = { ...prev };
      removedConvIds.forEach((id) => delete next[id]);
      return next;
    });
    setPeerVisibleConversationIds((prev) =>
      prev.filter((id) => !removedConvIds.includes(id))
    );
    setConnectionRequests((prev) => prev.filter((r) => r.senderId !== userId));
    setSelectedDmProfile(null);
    if (
      currentScreenId === 'dm_thread' &&
      dmConversations.find((c) => c.id === activeDmConversationId)?.participantId === userId
    ) {
      setCurrentScreenId('chat');
    }
    showNotification(`Blocked @${username}`);
  };

  const handleMessageDmProfile = (profile: DmContactProfile) => {
    if (blockedUserIds.includes(profile.userId)) return;
    const existing = dmConversations.find((c) => c.participantId === profile.userId);
    if (existing) {
      setSelectedDmProfile(null);
      handleOpenDmConversation(existing.id);
      return;
    }
    const newConvId = `dm_${profile.userId}`;
    const newConv: DmConversation = {
      id: newConvId,
      participantId: profile.userId,
      participantName: profile.displayName,
      participantUsername: profile.username,
      participantAvatar: profile.avatar,
      participantBio: profile.bio,
      isFriend: true,
      isOnline: profile.isOnline,
      participantAllowsOnlineStatus: profile.allowsOnlineStatus,
      latestMessageText: 'Say hello!',
      latestMessageType: 'text',
      latestMessageTimeLabel: 'Now',
      latestMessageTimestampMs: Date.now(),
      unreadCount: 0,
      isLatestOutgoing: false,
      isMuted: false
    };
    setDmConversations((prev) => [newConv, ...prev]);
    setDmFriendIds((prev) =>
      prev.includes(profile.userId) ? prev : [...prev, profile.userId]
    );
    setDmMessagesByConv((prev) => ({ ...prev, [newConvId]: [] }));
    setPeerVisibleConversationIds((prev) =>
      prev.includes(newConvId) ? prev : [...prev, newConvId]
    );
    setSelectedDmProfile(null);
    setActiveDmConversationId(newConvId);
    setCurrentScreenId('dm_thread');
  };

  // Splash animation step
  const [splashAnimationStep, setSplashAnimationStep] = useState<number>(0);
  const [deviceTime, setDeviceTime] = useState('12:45');
  const [loginFeedback, setLoginFeedback] = useState<string | null>(null);

  const otpInputRef = useRef<HTMLInputElement | null>(null);

  // Update device clock
  useEffect(() => {
    const updateTime = () => {
      const now = new Date();
      setDeviceTime(now.toLocaleTimeString([], { hour: '2-digit', minute: '2-digit', hour12: false }));
    };
    updateTime();
    const timer = setInterval(updateTime, 10000);
    return () => clearInterval(timer);
  }, []);

  // Splash auto-sequence
  useEffect(() => {
    if (currentScreenId === 'splash') {
      setSplashAnimationStep(0);
      const t1 = setTimeout(() => setSplashAnimationStep(1), 200);
      const t2 = setTimeout(() => setSplashAnimationStep(2), 600);
      const t3 = setTimeout(() => setSplashAnimationStep(3), 1100);
      const t4 = setTimeout(() => setSplashAnimationStep(4), 1600);
      const t5 = setTimeout(() => {
        setCurrentScreenId('login');
      }, 2600);

      return () => {
        clearTimeout(t1);
        clearTimeout(t2);
        clearTimeout(t3);
        clearTimeout(t4);
        clearTimeout(t5);
      };
    }
  }, [currentScreenId]);

  // Focus OTP Input automatically when OTP screen opens
  useEffect(() => {
    if (currentScreenId === 'otp_verification') {
      setTimeout(() => {
        otpInputRef.current?.focus();
      }, 150);
    }
  }, [currentScreenId]);

  // Resend Countdown Timer
  useEffect(() => {
    let timer: NodeJS.Timeout;
    if (currentScreenId === 'otp_verification' && resendCountdown > 0) {
      timer = setInterval(() => {
        setResendCountdown((prev) => {
          if (prev <= 1) {
            setCanResend(true);
            return 0;
          }
          return prev - 1;
        });
      }, 1000);
    }
    return () => clearInterval(timer);
  }, [currentScreenId, resendCountdown]);

  // Phone Validation
  const isPhoneValid = () => {
    const digits = phoneNumber.replace(/\D/g, '');
    return digits.length >= selectedCountry.minLength && digits.length <= selectedCountry.maxLength;
  };

  // Email Validation
  const isEmailValid = () => {
    const emailRegex = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
    return emailRegex.test(emailInput.trim());
  };

  // Masking helpers
  const getMaskedPhone = (dialCode: string, num: string) => {
    const digits = num.replace(/\D/g, '');
    if (digits.length >= 4) {
      const last4 = digits.slice(-4);
      const hidden = '•'.repeat(Math.max(digits.length - 4, 2));
      return `${dialCode} ${hidden}${last4}`;
    }
    return `${dialCode} ${digits}`;
  };

  const getMaskedEmail = (email: string) => {
    const [user, domain] = email.split('@');
    if (!domain) return email;
    const maskedUser =
      user.length > 2 ? `${user[0]}${'•'.repeat(Math.min(user.length - 2, 5))}${user[user.length - 1]}` : `${user[0]}•`;
    return `${maskedUser}@${domain}`;
  };

  // Action: Submit Phone
  const handleContinuePhone = () => {
    if (!isPhoneValid()) return;
    setIsLoadingSend(true);
    setTimeout(() => {
      setIsLoadingSend(false);
      const digits = phoneNumber.replace(/\D/g, '');
      const full = `${selectedCountry.dialCode} ${digits}`;
      setAuthType('phone');
      setActiveDestination(full);
      setMaskedDestination(getMaskedPhone(selectedCountry.dialCode, digits));
      setOtpValue('');
      setOtpError(null);
      setResendCountdown(30);
      setCanResend(false);
      setCurrentScreenId('otp_verification');
    }, 600);
  };

  // Action: Submit Email
  const handleContinueEmail = () => {
    if (!isEmailValid()) return;
    setIsLoadingSend(true);
    setTimeout(() => {
      setIsLoadingSend(false);
      setAuthType('email');
      setActiveDestination(emailInput.trim());
      setMaskedDestination(getMaskedEmail(emailInput.trim()));
      setOtpValue('');
      setOtpError(null);
      setResendCountdown(30);
      setCanResend(false);
      setCurrentScreenId('otp_verification');
    }, 600);
  };

  // Action: Handle Single OTP Input Change
  const handleOtpChange = (newVal: string) => {
    const digitsOnly = newVal.replace(/\D/g, '').slice(0, expectedCodeLength);
    setOtpValue(digitsOnly);
    setOtpError(null);

    // Auto-verify when required length reached
    if (digitsOnly.length === expectedCodeLength) {
      triggerOtpVerify(digitsOnly);
    }
  };

  // Action: Verify OTP Code
  const triggerOtpVerify = (codeToVerify?: string) => {
    const otp = codeToVerify ?? otpValue;
    if (otp.length !== expectedCodeLength) {
      setOtpError('Please enter the complete verification code.');
      return;
    }

    setIsVerifying(true);
    setOtpError(null);

    setTimeout(() => {
      setIsVerifying(false);
      // If user typed all zeros (e.g. 0000, 000000, 00000000), show mock failure for error testing
      const isAllZeros = otp.split('').every((c) => c === '0');
      if (isAllZeros) {
        setOtpError('Invalid verification code. Please check and try again.');
        return;
      }

      // Check user repository outcome
      const savedProfile = loadPersistedProfile();
      const hasValidUsername =
        savedProfile !== null && validateUsernameFormat(savedProfile.username) === null;
      if (simulateExistingUser && hasValidUsername) {
        // Existing user who already has a username -> directly to Home
        setCurrentScreenId('home');
      } else {
        // New user or existing user missing username -> mandatory Profile Setup
        setCurrentScreenId('profile_setup');
      }
    }, 800);
  };

  // Action: Accept and Continue on Welcome & Terms Screen (Step 2 of 2 -> Home Hub)
  const handleAcceptTermsAndContinue = () => {
    setIsRecordingConsent(true);
    setTimeout(() => {
      setIsRecordingConsent(false);
      setTermsAccepted(true);
      setCurrentScreenId('home');
    }, 500);
  };

  // Profile Validation Helpers
  const isProfileNameValid = () => profileName.trim().length >= 2;
  const isProfileUsernameValid = () =>
    validateUsernameFormat(profileUsername) === null && usernameStatus === 'available';
  const isProfileDobValid = () => {
    if (!profileDob) return false;
    const selected = new Date(profileDob);
    const now = new Date();
    return selected.getTime() <= now.getTime();
  };
  const isProfileGenderValid = () => profileGender !== null;
  const isProfileComplete = () =>
    isProfileNameValid() &&
    isProfileUsernameValid() &&
    isProfileDobValid() &&
    isProfileGenderValid();

  const handleUsernameChange = (raw: string) => {
    const sanitized = sanitizeUsernameInput(raw);
    setProfileUsername(sanitized);
    if (usernameCheckTimerRef.current) {
      window.clearTimeout(usernameCheckTimerRef.current);
      usernameCheckTimerRef.current = null;
    }
    const formatErr = validateUsernameFormat(sanitized);
    if (!sanitized) {
      setUsernameStatus('invalid');
      setUsernameFeedback('Username is required before entering Home.');
      return;
    }
    if (formatErr) {
      setUsernameStatus('invalid');
      setUsernameFeedback(formatErr);
      return;
    }
    setUsernameStatus('checking');
    setUsernameFeedback('Checking availability...');
    usernameCheckTimerRef.current = window.setTimeout(async () => {
      try {
        const res = await mockUsernameRepository.checkAvailability(sanitized);
        setUsernameStatus(res.isAvailable ? 'available' : 'taken');
        setUsernameFeedback(res.message);
      } catch {
        setUsernameStatus('error');
        setUsernameFeedback('Unable to check username availability right now.');
      }
    }, 280);
  };

  // Action: Complete Profile Setup (New User Step 1 of 2 -> Welcome & Terms)
  const handleCompleteProfile = () => {
    if (!isProfileComplete()) return;
    setIsSavingProfile(true);
    setTimeout(() => {
      savePersistedProfile({
        name: profileName.trim(),
        username: profileUsername,
        dob: profileDob,
        gender: profileGender || 'other',
        profileCompleted: true
      });
      setIsSavingProfile(false);
      setCurrentScreenId('welcome_consent');
    }, 450);
  };

  const handleLogoutCurrentDevice = async () => {
    await mockSessionRepository.logoutCurrentDevice();
    setCurrentScreenId('login');
    showNotification('Logged out from this device');
  };

  const handleLogoutAllDevices = async () => {
    if (isRevokingAllSessions) return;
    setIsRevokingAllSessions(true);
    setSessionErrorMessage(null);
    const res = await mockSessionRepository.revokeAllDevices();
    setIsRevokingAllSessions(false);
    if (res.ok) {
      setCurrentScreenId('login');
      showNotification('Logged out from all devices');
    } else {
      // Honest failure: do NOT falsely show user as logged out from all devices
      setSessionErrorMessage(
        res.errorMessage || 'Failed to revoke all active sessions. Please try again.'
      );
    }
  };

  const formatDisplayDob = (dateStr: string) => {
    if (!dateStr) return '';
    try {
      const parts = dateStr.split('-');
      if (parts.length === 3) {
        const d = new Date(Number(parts[0]), Number(parts[1]) - 1, Number(parts[2]));
        return d.toLocaleDateString('en-US', { month: 'short', day: 'numeric', year: 'numeric' });
      }
      return dateStr;
    } catch {
      return dateStr;
    }
  };

  // Action: Resend Code
  const handleResendCode = () => {
    if (!canResend) return;
    setCanResend(false);
    setResendCountdown(30);
    setOtpError(null);
    setLoginFeedback(`A fresh ${expectedCodeLength}-digit code has been dispatched.`);
    setTimeout(() => setLoginFeedback(null), 3000);
  };

  const copyCode = (text: string) => {
    navigator.clipboard.writeText(text);
    setCopiedCode(true);
    setTimeout(() => setCopiedCode(false), 2000);
  };

  return (
    <div className="min-h-screen bg-[#07070D] text-slate-100 font-sans flex flex-col selection:bg-[#6C5CE7] selection:text-white">
      {/* Global Top App Header */}
      <header className="border-b border-[#1E1E2F] bg-[#0C0C16]/95 backdrop-blur-md sticky top-0 z-50">
        <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 h-16 flex items-center justify-between">
          <div className="flex items-center space-x-3">
            <div className="w-10 h-10 rounded-xl bg-gradient-to-br from-[#6C5CE7] to-[#5849DF] p-2 flex items-center justify-center shadow-lg shadow-[#6C5CE7]/20 text-white font-black text-base">
              W
            </div>
            <div>
              <div className="flex items-center space-x-2">
                <span className="font-black tracking-wider text-base text-white">WACHY</span>
                <span className="text-[10px] px-2 py-0.5 rounded-full bg-[#6C5CE7]/20 text-[#A29BFE] font-mono font-medium border border-[#6C5CE7]/30">
                  New User Terms Consent Flow
                </span>
              </div>
              <p className="text-xs text-slate-400">Post-OTP Consent • Terms & Privacy Links • Clean Login UI</p>
            </div>
          </div>

          {/* Tab Navigation */}
          <div className="flex items-center space-x-2">
            <div className="flex p-1 bg-[#141422] rounded-xl border border-[#232338]">
              <button
                onClick={() => setActiveTab('simulator')}
                className={`px-3.5 py-1.5 rounded-lg text-xs font-semibold flex items-center space-x-1.5 transition ${
                  activeTab === 'simulator' ? 'bg-[#6C5CE7] text-white shadow-md' : 'text-slate-400 hover:text-white'
                }`}
              >
                <Smartphone className="w-3.5 h-3.5" />
                <span>Device Simulator</span>
              </button>
              <button
                onClick={() => setActiveTab('architecture')}
                className={`px-3.5 py-1.5 rounded-lg text-xs font-semibold flex items-center space-x-1.5 transition ${
                  activeTab === 'architecture' ? 'bg-[#6C5CE7] text-white shadow-md' : 'text-slate-400 hover:text-white'
                }`}
              >
                <Layers className="w-3.5 h-3.5" />
                <span>Architecture</span>
              </button>
              <button
                onClick={() => setActiveTab('code')}
                className={`px-3.5 py-1.5 rounded-lg text-xs font-semibold flex items-center space-x-1.5 transition ${
                  activeTab === 'code' ? 'bg-[#6C5CE7] text-white shadow-md' : 'text-slate-400 hover:text-white'
                }`}
              >
                <Code2 className="w-3.5 h-3.5" />
                <span>Kotlin Code</span>
              </button>
            </div>
          </div>
        </div>
      </header>

      {/* Main Content Area */}
      <main className="flex-1 max-w-7xl w-full mx-auto px-4 sm:px-6 lg:px-8 py-6">
        {activeTab === 'simulator' && (
          <div className="grid grid-cols-1 lg:grid-cols-12 gap-8 items-start">
            {/* Left Column: Screen Navigation & State Inspector */}
            <div className="lg:col-span-5 space-y-6">
              {/* Screen Selector Stepper */}
              <div className="bg-[#0E0E1B] border border-[#202035] rounded-2xl p-5 shadow-xl space-y-4">
                <div className="flex items-center justify-between">
                  <h3 className="text-sm font-bold text-white uppercase tracking-wider flex items-center space-x-2">
                    <Layers className="w-4 h-4 text-[#6C5CE7]" />
                    <span>Authentication Flow Steps</span>
                  </h3>
                  <span className="text-xs text-slate-400 font-mono">
                    {SCREENS.findIndex((s) => s.id === currentScreenId) + 1} / {SCREENS.length}
                  </span>
                </div>

                <div className="space-y-1.5">
                  {SCREENS.map((screen) => {
                    const isActive = screen.id === currentScreenId;
                    const Icon = screen.icon;
                    const isNewUserStep = screen.id === 'welcome_consent' || screen.id === 'profile_setup';
                    const isExistingUserStep = screen.id === 'home';

                    return (
                      <button
                        key={screen.id}
                        onClick={() => {
                          setCurrentScreenId(screen.id);
                          if (screen.id === 'splash') setSplashAnimationStep(0);
                        }}
                        className={`w-full p-3 rounded-xl flex items-center justify-between text-left transition ${
                          isActive
                            ? 'bg-[#6C5CE7]/20 border border-[#6C5CE7] shadow-lg shadow-[#6C5CE7]/10'
                            : 'bg-[#141424] border border-[#1E1E30] hover:bg-[#1A1A2E] text-slate-300'
                        }`}
                      >
                        <div className="flex items-center space-x-3">
                          <div
                            className={`w-7 h-7 rounded-lg flex items-center justify-center text-xs font-bold ${
                              isActive ? 'bg-[#6C5CE7] text-white' : 'bg-[#1C1C30] text-slate-400'
                            }`}
                          >
                            <Icon className="w-3.5 h-3.5" />
                          </div>
                          <div>
                            <div className="flex items-center space-x-2">
                              <span className="text-xs font-semibold text-white">{screen.name}</span>
                              {isNewUserStep && (
                                <span className="text-[9px] px-1.5 py-0.2 rounded bg-[#6C5CE7]/30 text-[#A29BFE] font-mono">
                                  New User
                                </span>
                              )}
                              {isExistingUserStep && (
                                <span className="text-[9px] px-1.5 py-0.2 rounded bg-emerald-500/20 text-emerald-400 font-mono">
                                  Existing
                                </span>
                              )}
                            </div>
                            <div className="text-[11px] text-slate-400 line-clamp-1">{screen.subtitle}</div>
                          </div>
                        </div>
                        {isActive && <div className="w-2 h-2 rounded-full bg-[#00CEC9] animate-pulse" />}
                      </button>
                    );
                  })}
                </div>
              </div>

              {/* User State Toggle: Existing vs New User */}
              <div className="bg-[#0E0E1B] border border-[#202035] rounded-2xl p-5 shadow-xl space-y-4">
                <h3 className="text-sm font-bold text-white uppercase tracking-wider flex items-center justify-between">
                  <span className="flex items-center space-x-2">
                    <ShieldCheck className="w-4 h-4 text-[#00CEC9]" />
                    <span>New vs Existing User Branching</span>
                  </span>
                  <span className="text-[10px] font-mono text-slate-400">Post-OTP Routing</span>
                </h3>

                <p className="text-xs text-slate-400 leading-relaxed">
                  Toggle whether the logging-in user is an existing account holder or a brand new user:
                </p>

                <div className="grid grid-cols-2 gap-2">
                  <button
                    onClick={() => {
                      setSimulateExistingUser(false);
                      setTermsAccepted(false);
                    }}
                    className={`p-3 rounded-xl border text-left transition ${
                      !simulateExistingUser
                        ? 'bg-[#6C5CE7]/20 border-[#6C5CE7] text-white shadow-md'
                        : 'bg-[#141424] border-[#222238] text-slate-400 hover:text-white'
                    }`}
                  >
                    <div className="text-xs font-bold flex items-center space-x-1.5">
                      <UserPlus className="w-3.5 h-3.5 text-[#A29BFE]" />
                      <span>New User</span>
                    </div>
                    <p className="text-[10px] text-slate-400 mt-1">
                      OTP → Welcome & Terms Consent → Profile Setup
                    </p>
                  </button>

                  <button
                    onClick={() => {
                      setSimulateExistingUser(true);
                      setTermsAccepted(true);
                    }}
                    className={`p-3 rounded-xl border text-left transition ${
                      simulateExistingUser
                        ? 'bg-emerald-500/20 border-emerald-500 text-white shadow-md'
                        : 'bg-[#141424] border-[#222238] text-slate-400 hover:text-white'
                    }`}
                  >
                    <div className="text-xs font-bold flex items-center space-x-1.5">
                      <CheckCircle2 className="w-3.5 h-3.5 text-emerald-400" />
                      <span>Existing User</span>
                    </div>
                    <p className="text-[10px] text-slate-400 mt-1">
                      OTP → Skips Terms Consent → Direct to Home Hub
                    </p>
                  </button>
                </div>

                {/* Consent Status Indicator */}
                <div className="p-3 rounded-xl bg-[#141424] border border-[#222238] text-xs flex items-center justify-between">
                  <span className="text-slate-400">Terms Consent Record:</span>
                  <span
                    className={`font-mono text-[11px] px-2 py-0.5 rounded font-semibold ${
                      termsAccepted
                        ? 'bg-emerald-500/20 text-emerald-400 border border-emerald-500/30'
                        : 'bg-amber-500/20 text-amber-400 border border-amber-500/30'
                    }`}
                  >
                    {termsAccepted ? 'Accepted (v1.0.0)' : 'Pending Acceptance'}
                  </span>
                </div>
              </div>

              {/* Dynamic OTP Challenge Length Tester */}
              <div className="bg-[#0E0E1B] border border-[#202035] rounded-2xl p-5 shadow-xl space-y-4">
                <h3 className="text-sm font-bold text-white uppercase tracking-wider flex items-center justify-between">
                  <span className="flex items-center space-x-2">
                    <Sliders className="w-4 h-4 text-[#6C5CE7]" />
                    <span>Dynamic OTP Code Length</span>
                  </span>
                  <span className="text-[10px] font-mono text-[#A29BFE] bg-[#6C5CE7]/15 px-2 py-0.5 rounded border border-[#6C5CE7]/30">
                    {expectedCodeLength} Digits
                  </span>
                </h3>

                <div className="grid grid-cols-3 gap-2">
                  {[4, 6, 8].map((length) => (
                    <button
                      key={length}
                      onClick={() => {
                        setExpectedCodeLength(length);
                        setOtpValue('');
                        setOtpError(null);
                      }}
                      className={`p-3 rounded-xl border text-center transition ${
                        expectedCodeLength === length
                          ? 'bg-[#6C5CE7]/20 border-[#6C5CE7] text-white shadow-md font-bold'
                          : 'bg-[#141424] border-[#222238] text-slate-400 hover:text-white'
                      }`}
                    >
                      <div className="text-sm">{length} Digits</div>
                      <div className="text-[10px] text-slate-400 font-mono mt-0.5">
                        {'•'.repeat(length)}
                      </div>
                    </button>
                  ))}
                </div>
              </div>

              {/* System Theme Controller */}
              <div className="bg-[#0E0E1B] border border-[#202035] rounded-2xl p-5 shadow-xl space-y-4">
                <div className="flex items-center justify-between">
                  <h3 className="text-sm font-bold text-white uppercase tracking-wider flex items-center space-x-2">
                    <Palette className="w-4 h-4 text-[#A29BFE]" />
                    <span>Android System Theme</span>
                  </h3>
                  <div className="flex bg-[#141426] p-1 rounded-xl border border-[#26263D]">
                    <button
                      onClick={() => setThemeMode('dark')}
                      className={`px-3 py-1 rounded-lg text-xs font-medium flex items-center space-x-1 transition ${
                        themeMode === 'dark' ? 'bg-[#2B2B45] text-white' : 'text-slate-400 hover:text-white'
                      }`}
                    >
                      <Moon className="w-3 h-3 text-[#A29BFE]" />
                      <span>Dark</span>
                    </button>
                    <button
                      onClick={() => setThemeMode('light')}
                      className={`px-3 py-1 rounded-lg text-xs font-medium flex items-center space-x-1 transition ${
                        themeMode === 'light' ? 'bg-white text-slate-900 shadow-sm' : 'text-slate-400 hover:text-white'
                      }`}
                    >
                      <Sun className="w-3 h-3 text-amber-500" />
                      <span>Light</span>
                    </button>
                  </div>
                </div>
                <p className="text-xs text-slate-400">
                  The Welcome & Terms consent screen automatically follows Wachy's centralized system theme tokens.
                </p>
              </div>

              {/* Private Room Code & Approval Testing Helper (Simulator Column Only) */}
              <div className="bg-[#0E0E1B] border border-[#202035] rounded-2xl p-5 shadow-xl space-y-3">
                <div className="flex items-center justify-between">
                  <h3 className="text-sm font-bold text-white uppercase tracking-wider flex items-center space-x-2">
                    <KeyRound className="w-4 h-4 text-[#00CEC9]" />
                    <span>Room Code & Approval Tester</span>
                  </h3>
                  <span className="text-[10px] font-mono text-[#00CEC9] bg-[#00CEC9]/15 px-2 py-0.5 rounded border border-[#00CEC9]/30">
                    {rooms.filter((r) => r.status === 'ACTIVE').length} Active
                  </span>
                </div>
                <div className="p-3 rounded-xl bg-[#141424] border border-[#222238] text-xs space-y-1">
                  <div className="flex items-center justify-between">
                    <span className="text-slate-400">Unlisted Private Room:</span>
                    <span className="font-mono font-bold text-wachy-accent-light">W0014</span>
                  </div>
                  <div className="flex items-center justify-between">
                    <span className="text-slate-400">Numeric Password:</span>
                    <span className="font-mono font-bold text-emerald-400">1234</span>
                  </div>
                  <div className="flex items-center justify-between">
                    <span className="text-slate-400">Cooldown Codes:</span>
                    <span className="font-mono text-slate-300">
                      {cooldownCodes.filter((c) => Date.now() < c.availableAtMs).length}
                    </span>
                  </div>
                </div>
                {joinRequests
                  .filter(
                    (req) =>
                      req.requesterId === CURRENT_PREVIEW_USER.userId && req.status === 'PENDING'
                  )
                  .map((req) => (
                    <div
                      key={req.id}
                      className="p-3 rounded-xl bg-amber-500/10 border border-amber-500/30 space-y-2"
                    >
                      <div className="text-[11px] font-semibold text-amber-300">
                        Pending Private Join Request for {req.roomCode}
                      </div>
                      <div className="flex items-center space-x-2">
                        <button
                          type="button"
                          onClick={() => handleApproveJoinRequest(req.id, 'user-david')}
                          className="flex-1 py-1.5 rounded-lg bg-emerald-500 hover:bg-emerald-600 text-white text-[11px] font-bold transition"
                        >
                          Simulate Host Approve
                        </button>
                        <button
                          type="button"
                          onClick={() => handleRejectJoinRequest(req.id, 'user-david')}
                          className="flex-1 py-1.5 rounded-lg bg-rose-500/20 hover:bg-rose-500/30 text-rose-300 border border-rose-500/40 text-[11px] font-bold transition"
                        >
                          Reject
                        </button>
                      </div>
                    </div>
                  ))}
              </div>

              {/* Recent People History Tester (Simulator Column Only) */}
              <div className="bg-[#0E0E1B] border border-[#202035] rounded-2xl p-5 shadow-xl space-y-3">
                <div className="flex items-center justify-between">
                  <h3 className="text-sm font-bold text-white uppercase tracking-wider flex items-center space-x-2">
                    <Users className="w-4 h-4 text-wachy-accent-light" />
                    <span>Recent People Tester</span>
                  </h3>
                  <span className="text-[10px] font-mono text-wachy-accent-light bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end/15 px-2 py-0.5 rounded border border-wachy-accent-active/30">
                    {recentPeople.length} / 100
                  </span>
                </div>
                <p className="text-xs text-slate-400">
                  Test the 100-profile ceiling, empty state, and random-room interaction history.
                </p>
                <div className="grid grid-cols-3 gap-2">
                  <button
                    type="button"
                    onClick={() => {
                      setRecentPeople(createInitialRecentPeople());
                      setCurrentScreenId('recent_people');
                      showNotification('Loaded 5 random room interactions');
                    }}
                    className="py-2 px-2 rounded-xl bg-[#141424] hover:bg-[#1C1C32] border border-[#222238] text-[11px] font-semibold text-slate-200 transition cursor-pointer"
                  >
                    Seeded (5)
                  </button>
                  <button
                    type="button"
                    onClick={() => {
                      setRecentPeople(createStressTestRecentPeople(105));
                      setCurrentScreenId('recent_people');
                      showNotification('Simulated 105 interactions → capped at 100');
                    }}
                    className="py-2 px-2 rounded-xl bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end/20 hover:bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end/30 border border-wachy-accent-active/50 text-[11px] font-semibold text-white transition cursor-pointer"
                  >
                    Cap 105 → 100
                  </button>
                  <button
                    type="button"
                    onClick={() => {
                      setRecentPeople([]);
                      setCurrentScreenId('recent_people');
                      showNotification('Cleared Recent People for empty state');
                    }}
                    className="py-2 px-2 rounded-xl bg-[#141424] hover:bg-[#1C1C32] border border-[#222238] text-[11px] font-semibold text-slate-300 transition cursor-pointer"
                  >
                    Empty State
                  </button>
                </div>
              </div>
            </div>

            {/* Right Column: Android Device Simulator */}
            <div className="lg:col-span-7 flex justify-center">
              <div className="relative w-full max-w-[390px] bg-[#0A0A12] rounded-[52px] p-4 shadow-2xl shadow-wachy-accent-active/15 border-[5px] border-[#25253A] ring-1 ring-white/10">
                {/* Speaker & Camera Island */}
                <div className="absolute top-6 left-1/2 -translate-x-1/2 w-32 h-5 bg-[#10101C] rounded-full z-40 flex items-center justify-center space-x-2 border border-white/5 shadow-inner">
                  <div className="w-3 h-3 rounded-full bg-[#05050A] border border-[#2E2E4A]" />
                  <div className="w-10 h-1.5 rounded-full bg-[#1A1A2E]" />
                </div>

                {/* Inner Device Screen */}
                <div
                  onPointerDown={handleViewportPointerDown}
                  onPointerUp={handleViewportPointerUp}
                  onPointerCancel={handleViewportPointerCancel}
                  className={`rounded-[42px] overflow-hidden min-h-[680px] flex flex-col relative border transition-colors duration-300 ${
                    themeMode === 'light' ? 'wachy-gradient-bg-light border-slate-200 text-[#0F172A]' : 'bg-[#0E0E12] border-[#1C1C2E] text-white'
                  }`}
                >
                  {/* Android Status Bar */}
                  <div
                    className={`h-7 px-6 pt-1 flex items-center justify-between text-xs select-none z-30 transition-colors duration-300 ${
                      themeMode === 'light' ? 'text-slate-700' : 'text-slate-400'
                    }`}
                  >
                    <span className="font-semibold text-[11px]">{deviceTime}</span>
                    <div className="flex items-center space-x-2 text-[10px]">
                      <span className="font-mono text-[9px] px-1 py-0.2 bg-emerald-500/20 text-emerald-600 dark:text-emerald-400 rounded">5G</span>
                      <span>100%</span>
                    </div>
                  </div>

                  {/* ======================================================== */}
                  {/* SCREEN 1: SPLASH SCREEN */}
                  {/* ======================================================== */}
                  {currentScreenId === 'splash' && (
                    <div className="flex-1 flex flex-col items-center justify-between p-6 relative select-none">
                      <div className="h-6" />
                      <div className="flex flex-col items-center text-center z-10 w-full">
                        <div
                          className={`transition-all duration-700 ease-out transform ${
                            splashAnimationStep >= 1 ? 'opacity-100 translate-y-0' : 'opacity-0 translate-y-4'
                          }`}
                        >
                          <h1
                            className={`text-4xl font-black tracking-[0.25em] uppercase ${
                              themeMode === 'light' ? 'text-[#0F172A]' : 'text-white'
                            }`}
                          >
                            WACHY
                          </h1>
                        </div>

                        <div
                          className={`mt-3 transition-all duration-700 ease-out delay-200 transform ${
                            splashAnimationStep >= 2 ? 'opacity-100 translate-y-0' : 'opacity-0 translate-y-3'
                          }`}
                        >
                          <p
                            className={`text-sm font-medium tracking-wide ${
                              themeMode === 'light' ? 'text-slate-600' : 'text-slate-400'
                            }`}
                          >
                            Watch it together
                          </p>
                        </div>
                      </div>

                      {/* Bottom Loading Indicator & Skip */}
                      <div className="w-full flex flex-col items-center space-y-4 pb-4">
                        <div
                          className={`w-6 h-6 border-2 border-wachy-accent-active border-t-transparent rounded-full animate-spin transition-opacity duration-500 ${
                            splashAnimationStep >= 3 ? 'opacity-100' : 'opacity-0'
                          }`}
                        />
                        <button
                          onClick={() => setCurrentScreenId('login')}
                          className="text-xs text-slate-500 hover:text-slate-400 transition"
                        >
                          Tap to skip
                        </button>
                      </div>
                    </div>
                  )}

                  {/* ======================================================== */}
                  {/* SCREEN 2: LOGIN SCREEN (NO TERMS FOOTER) */}
                  {/* ======================================================== */}
                  {currentScreenId === 'login' && (
                    <div className="flex-1 flex flex-col justify-between p-6 relative select-none">
                      {/* Top Header */}
                      <div className="text-center pt-8">
                        <WachyWordmark size="xl" themeMode={themeMode} />
                        <p className={`text-xs mt-1 font-medium ${themeMode === 'light' ? 'text-slate-500' : 'text-slate-400'}`}>
                          Watch it together
                        </p>
                      </div>

                      {/* Feedback Toast */}
                      {loginFeedback && (
                        <div className="p-2.5 rounded-xl bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end/20 border border-wachy-accent-active/40 text-wachy-accent-light text-xs text-center animate-fade-in">
                          {loginFeedback}
                        </div>
                      )}

                      {/* 4 Passwordless Auth Buttons */}
                      <div className="space-y-3 py-4">
                        {/* 1. Continue with Google */}
                        <button
                          type="button"
                          onClick={() => {
                            setLoginFeedback('Google Mock Authentication: Logged in');
                            setTimeout(() => {
                              setCurrentScreenId(simulateExistingUser ? 'home' : 'profile_setup');
                            }, 500);
                          }}
                          className={`w-full h-13 py-3.5 px-5 rounded-2xl active:scale-[0.98] text-[13px] font-semibold flex items-center justify-start space-x-3.5 transition shadow-sm border ${
                            themeMode === 'light'
                              ? 'bg-white hover:bg-slate-50 border-slate-200 text-[#0F172A] shadow-slate-200/50'
                              : 'bg-[#191922] hover:bg-[#22222E] border-[#2A2A38] text-white'
                          }`}
                        >
                          <div className="w-6 h-6 rounded-full bg-white flex items-center justify-center p-1 shrink-0 shadow-sm border border-slate-100">
                            <svg className="w-full h-full" viewBox="0 0 24 24">
                              <path
                                fill="#4285F4"
                                d="M22.56 12.25c0-.78-.07-1.53-.2-2.25H12v4.26h5.92c-.26 1.37-1.04 2.53-2.21 3.31v2.77h3.57c2.08-1.92 3.28-4.74 3.28-8.09z"
                              />
                              <path
                                fill="#34A853"
                                d="M12 23c2.97 0 5.46-.98 7.28-2.66l-3.57-2.77c-.98.66-2.23 1.06-3.71 1.06-2.86 0-5.29-1.93-6.16-4.53H2.18v2.84C3.99 20.53 7.7 23 12 23z"
                              />
                              <path
                                fill="#FBBC05"
                                d="M5.84 14.09c-.22-.66-.35-1.36-.35-2.09s.13-1.43.35-2.09V7.06H2.18C1.43 8.55 1 10.22 1 12s.43 3.45 1.18 4.94l2.85-2.22.81-.63z"
                              />
                              <path
                                fill="#EA4335"
                                d="M12 5.38c1.62 0 3.06.56 4.21 1.64l3.15-3.15C17.45 2.09 14.97 1 12 1 7.7 1 3.47 2.18 7.06l3.66 2.84c.87-2.6 3.3-4.52 6.16-4.52z"
                              />
                            </svg>
                          </div>
                          <span className="flex-1 text-left">Continue with Google</span>
                        </button>

                        {/* 2. Continue with Facebook */}
                        <button
                          type="button"
                          onClick={() => {
                            setLoginFeedback('Facebook Mock Authentication: Logged in');
                            setTimeout(() => {
                              setCurrentScreenId(simulateExistingUser ? 'home' : 'profile_setup');
                            }, 500);
                          }}
                          className={`w-full h-13 py-3.5 px-5 rounded-2xl active:scale-[0.98] text-[13px] font-semibold flex items-center justify-start space-x-3.5 transition shadow-sm border ${
                            themeMode === 'light'
                              ? 'bg-white hover:bg-slate-50 border-slate-200 text-[#0F172A] shadow-slate-200/50'
                              : 'bg-[#191922] hover:bg-[#22222E] border-[#2A2A38] text-white'
                          }`}
                        >
                          <div className="w-6 h-6 rounded-full bg-[#1877F2] flex items-center justify-center shrink-0 shadow-sm">
                            <svg className="w-3.5 h-3.5 fill-white" viewBox="0 0 24 24">
                              <path d="M24 12.073c0-6.627-5.373-12-12-12s-12 5.373-12 12c0 5.99 4.388 10.954 10.125 11.854v-8.385H7.078v-3.47h3.047V9.43c0-3.007 1.792-4.669 4.533-4.669 1.312 0 2.686.235 2.686.235v2.953H15.83c-1.491 0-1.956.925-1.956 1.874v2.25h3.328l-.532 3.47h-2.796v8.385C19.612 23.027 24 18.062 24 12.073z" />
                            </svg>
                          </div>
                          <span className="flex-1 text-left">Continue with Facebook</span>
                        </button>

                        {/* 3. Continue with Email */}
                        <button
                          type="button"
                          onClick={() => setCurrentScreenId('email_input')}
                          className={`w-full h-13 py-3.5 px-5 rounded-2xl active:scale-[0.98] text-[13px] font-semibold flex items-center justify-start space-x-3.5 transition shadow-sm border ${
                            themeMode === 'light'
                              ? 'bg-white hover:bg-slate-50 border-slate-200 text-[#0F172A] shadow-slate-200/50'
                              : 'bg-[#191922] hover:bg-[#22222E] border-[#2A2A38] text-white'
                          }`}
                        >
                          <div
                            className={`w-6 h-6 rounded-full flex items-center justify-center shrink-0 ${
                              themeMode === 'light' ? 'bg-slate-100' : 'bg-white/10'
                            }`}
                          >
                            <Mail className={`w-3.5 h-3.5 ${themeMode === 'light' ? 'text-slate-700' : 'text-white'}`} />
                          </div>
                          <span className="flex-1 text-left">Continue with Email</span>
                        </button>

                        {/* 4. Continue with Phone Number */}
                        <button
                          type="button"
                          onClick={() => setCurrentScreenId('phone_input')}
                          className={`w-full h-13 py-3.5 px-5 rounded-2xl active:scale-[0.98] text-[13px] font-semibold flex items-center justify-start space-x-3.5 transition shadow-sm border ${
                            themeMode === 'light'
                              ? 'bg-white hover:bg-slate-50 border-slate-200 text-[#0F172A] shadow-slate-200/50'
                              : 'bg-[#191922] hover:bg-[#22222E] border-[#2A2A38] text-white'
                          }`}
                        >
                          <div
                            className={`w-6 h-6 rounded-full flex items-center justify-center shrink-0 ${
                              themeMode === 'light' ? 'bg-slate-100' : 'bg-white/10'
                            }`}
                          >
                            <Phone className={`w-3.5 h-3.5 ${themeMode === 'light' ? 'text-slate-700' : 'text-white'}`} />
                          </div>
                          <span className="flex-1 text-left">Continue with Phone Number</span>
                        </button>
                      </div>

                      {/* Spacer to replace removed bottom terms footer */}
                      <div className="h-6" />
                    </div>
                  )}

                  {/* ======================================================== */}
                  {/* SCREEN 3: PHONE NUMBER INPUT */}
                  {/* ======================================================== */}
                  {currentScreenId === 'phone_input' && (
                    <div className="flex-1 flex flex-col justify-between p-6 relative select-none">
                      {/* Top Bar */}
                      <div>
                        <button
                          onClick={() => setCurrentScreenId('login')}
                          className={`w-10 h-10 -ml-2 rounded-full flex items-center justify-center transition active:scale-95 ${
                            themeMode === 'light' ? 'text-slate-600 hover:bg-slate-200/60' : 'text-slate-400 hover:bg-white/10'
                          }`}
                        >
                          <ArrowLeft className="w-5 h-5" />
                        </button>

                        <div className="mt-4">
                          <h2 className="text-2xl font-bold tracking-tight">Enter your phone number</h2>
                          <p className={`text-sm mt-1.5 ${themeMode === 'light' ? 'text-slate-600' : 'text-slate-400'}`}>
                            We'll send you a one-time verification code.
                          </p>
                        </div>

                        {/* Phone Input Control with Country Picker Trigger */}
                        <div className="mt-8 flex items-center space-x-2.5">
                          {/* Country Selector Button */}
                          <button
                            type="button"
                            onClick={() => setShowCountrySheet(true)}
                            className={`h-14 px-3.5 rounded-2xl flex items-center space-x-2 border transition shrink-0 ${
                              themeMode === 'light'
                                ? 'bg-white border-slate-200 hover:bg-slate-50 text-slate-800'
                                : 'bg-[#191922] border-[#2A2A38] hover:bg-[#22222E] text-white'
                            }`}
                          >
                            <span className="text-xl">{selectedCountry.flag}</span>
                            <span className="text-sm font-semibold">{selectedCountry.dialCode}</span>
                            <ChevronDown className="w-4 h-4 text-slate-400" />
                          </button>

                          {/* Phone digits input */}
                          <div className="relative flex-1">
                            <input
                              type="tel"
                              value={phoneNumber}
                              onChange={(e) => setPhoneNumber(e.target.value.replace(/\D/g, ''))}
                              placeholder={selectedCountry.hint}
                              className={`w-full h-14 px-4 pr-10 rounded-2xl border text-sm font-medium tracking-wide transition outline-none ${
                                themeMode === 'light'
                                  ? 'bg-white border-slate-200 focus:border-wachy-accent-active text-slate-900 placeholder:text-slate-400'
                                  : 'bg-[#191922] border-[#2A2A38] focus:border-wachy-accent-active text-white placeholder:text-slate-500'
                              }`}
                            />
                            {phoneNumber && (
                              <button
                                onClick={() => setPhoneNumber('')}
                                className="absolute right-3 top-1/2 -translate-y-1/2 text-slate-400 hover:text-slate-600 dark:hover:text-white"
                              >
                                <X className="w-4 h-4" />
                              </button>
                            )}
                          </div>
                        </div>

                        {/* Validation format guide */}
                        {phoneNumber && !isPhoneValid() && (
                          <div className="mt-2.5 px-1">
                            <p className="text-[11px] text-amber-500 flex items-center space-x-1">
                              <AlertCircle className="w-3 h-3 shrink-0" />
                              <span>
                                Enter {selectedCountry.minLength}–{selectedCountry.maxLength} digits for {selectedCountry.name}
                              </span>
                            </p>
                          </div>
                        )}
                      </div>

                      {/* Continue Button */}
                      <div className="pb-2">
                        <button
                          type="button"
                          onClick={handleContinuePhone}
                          disabled={!isPhoneValid() || isLoadingSend}
                          className={`w-full h-14 rounded-2xl font-semibold text-sm transition flex items-center justify-center space-x-2 ${
                            isPhoneValid() && !isLoadingSend
                              ? 'bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end hover:brightness-95 text-wachy-on-accent shadow-lg shadow-wachy-accent-active/30 active:scale-[0.98]'
                              : 'bg-slate-200 dark:bg-[#1E1E2C] text-slate-400 dark:text-slate-600 cursor-not-allowed'
                          }`}
                        >
                          {isLoadingSend ? (
                            <RefreshCw className="w-5 h-5 animate-spin" />
                          ) : (
                            <span>Continue</span>
                          )}
                        </button>
                      </div>

                      {/* Searchable Country Picker Bottom Sheet Modal */}
                      {showCountrySheet && (
                        <div className="absolute inset-0 bg-black/60 backdrop-blur-xs z-50 flex flex-col justify-end">
                          <div
                            className={`rounded-t-[32px] p-5 max-h-[85%] flex flex-col border-t ${
                              themeMode === 'light' ? 'bg-white border-slate-200' : 'bg-[#141422] border-[#2B2B45]'
                            }`}
                          >
                            <div className="w-12 h-1 bg-slate-400/40 rounded-full mx-auto mb-3" />
                            <div className="flex items-center justify-between mb-3">
                              <h3 className="text-base font-bold">Select Country</h3>
                              <button
                                onClick={() => setShowCountrySheet(false)}
                                className="w-7 h-7 rounded-full bg-slate-200 dark:bg-white/10 flex items-center justify-center text-slate-500 dark:text-slate-300"
                              >
                                <X className="w-4 h-4" />
                              </button>
                            </div>

                            {/* Search */}
                            <div className="relative mb-3">
                              <Search className="w-4 h-4 absolute left-3 top-1/2 -translate-y-1/2 text-slate-400" />
                              <input
                                type="text"
                                value={countrySearchQuery}
                                onChange={(e) => setCountrySearchQuery(e.target.value)}
                                placeholder="Search country or dial code..."
                                className={`w-full h-10 pl-9 pr-4 rounded-xl border text-xs outline-none ${
                                  themeMode === 'light'
                                    ? 'bg-slate-50 border-slate-200 text-slate-900'
                                    : 'bg-[#0E0E18] border-[#2A2A38] text-white'
                                }`}
                              />
                            </div>

                            {/* Country List */}
                            <div className="overflow-y-auto custom-scrollbar space-y-1 max-h-[300px] pr-1">
                              {COUNTRIES.filter(
                                (c) =>
                                  c.name.toLowerCase().includes(countrySearchQuery.toLowerCase()) ||
                                  c.dialCode.includes(countrySearchQuery) ||
                                  c.code.toLowerCase().includes(countrySearchQuery.toLowerCase())
                              ).map((country) => (
                                <button
                                  key={country.code}
                                  onClick={() => {
                                    setSelectedCountry(country);
                                    setShowCountrySheet(false);
                                  }}
                                  className={`w-full p-2.5 rounded-xl flex items-center justify-between text-xs transition ${
                                    selectedCountry.code === country.code
                                      ? 'bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end/20 text-wachy-accent-active dark:text-wachy-accent-light font-bold'
                                      : 'hover:bg-slate-100 dark:hover:bg-white/5 text-slate-700 dark:text-slate-300'
                                  }`}
                                >
                                  <div className="flex items-center space-x-2.5">
                                    <span className="text-lg">{country.flag}</span>
                                    <span>{country.name}</span>
                                  </div>
                                  <span className="font-mono text-slate-400">{country.dialCode}</span>
                                </button>
                              ))}
                            </div>
                          </div>
                        </div>
                      )}
                    </div>
                  )}

                  {/* ======================================================== */}
                  {/* SCREEN 4: EMAIL INPUT */}
                  {/* ======================================================== */}
                  {currentScreenId === 'email_input' && (
                    <div className="flex-1 flex flex-col justify-between p-6 relative select-none">
                      {/* Top Bar */}
                      <div>
                        <button
                          onClick={() => setCurrentScreenId('login')}
                          className={`w-10 h-10 -ml-2 rounded-full flex items-center justify-center transition active:scale-95 ${
                            themeMode === 'light' ? 'text-slate-600 hover:bg-slate-200/60' : 'text-slate-400 hover:bg-white/10'
                          }`}
                        >
                          <ArrowLeft className="w-5 h-5" />
                        </button>

                        <div className="mt-4">
                          <h2 className="text-2xl font-bold tracking-tight">Enter your email</h2>
                          <p className={`text-sm mt-1.5 ${themeMode === 'light' ? 'text-slate-600' : 'text-slate-400'}`}>
                            We'll send you a one-time verification code.
                          </p>
                        </div>

                        {/* Email Input Field */}
                        <div className="mt-8 relative">
                          <input
                            type="email"
                            value={emailInput}
                            onChange={(e) => setEmailInput(e.target.value)}
                            placeholder="name@example.com"
                            className={`w-full h-14 pl-11 pr-10 rounded-2xl border text-sm font-medium transition outline-none ${
                              themeMode === 'light'
                                ? 'bg-white border-slate-200 focus:border-wachy-accent-active text-slate-900 placeholder:text-slate-400'
                                : 'bg-[#191922] border-[#2A2A38] focus:border-wachy-accent-active text-white placeholder:text-slate-500'
                            }`}
                          />
                          <Mail className="w-5 h-5 absolute left-3.5 top-1/2 -translate-y-1/2 text-slate-400" />
                          {emailInput && (
                            <button
                              onClick={() => setEmailInput('')}
                              className="absolute right-3 top-1/2 -translate-y-1/2 text-slate-400 hover:text-slate-600 dark:hover:text-white"
                            >
                              <X className="w-4 h-4" />
                            </button>
                          )}
                        </div>

                        {/* Format guide */}
                        <div className="mt-2.5 px-1">
                          {emailInput && !isEmailValid() ? (
                            <p className="text-[11px] text-amber-500">Please enter a valid email format (e.g. name@domain.com)</p>
                          ) : (
                            <p className="text-[11px] text-slate-400">Passwordless sign in with one-time verification.</p>
                          )}
                        </div>
                      </div>

                      {/* Continue Button */}
                      <div className="pb-2">
                        <button
                          type="button"
                          onClick={handleContinueEmail}
                          disabled={!isEmailValid() || isLoadingSend}
                          className={`w-full h-14 rounded-2xl font-semibold text-sm transition flex items-center justify-center space-x-2 ${
                            isEmailValid() && !isLoadingSend
                              ? 'bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end hover:brightness-95 text-wachy-on-accent shadow-lg shadow-wachy-accent-active/30 active:scale-[0.98]'
                              : 'bg-slate-200 dark:bg-[#1E1E2C] text-slate-400 dark:text-slate-600 cursor-not-allowed'
                          }`}
                        >
                          {isLoadingSend ? (
                            <RefreshCw className="w-5 h-5 animate-spin" />
                          ) : (
                            <span>Continue</span>
                          )}
                        </button>
                      </div>
                    </div>
                  )}

                  {/* ======================================================== */}
                  {/* SCREEN 5: OTP VERIFICATION (LENGTH-AGNOSTIC REUSABLE) */}
                  {/* ======================================================== */}
                  {currentScreenId === 'otp_verification' && (
                    <div className="flex-1 flex flex-col justify-between p-6 relative select-none">
                      <div>
                        {/* Back button */}
                        <button
                          onClick={() => setCurrentScreenId(authType === 'phone' ? 'phone_input' : 'email_input')}
                          className={`w-10 h-10 -ml-2 rounded-full flex items-center justify-center transition active:scale-95 ${
                            themeMode === 'light' ? 'text-slate-600 hover:bg-slate-200/60' : 'text-slate-400 hover:bg-white/10'
                          }`}
                        >
                          <ArrowLeft className="w-5 h-5" />
                        </button>

                        {/* Header: "Enter the verification code" */}
                        <div className="mt-4">
                          <h2 className="text-2xl font-bold tracking-tight">Enter the verification code</h2>
                          <div className="mt-2 flex items-start justify-between">
                            <div>
                              <p className={`text-xs ${themeMode === 'light' ? 'text-slate-500' : 'text-slate-400'}`}>
                                We sent a verification code to
                              </p>
                              <p className="text-sm font-semibold mt-0.5 tracking-wide">{maskedDestination}</p>
                            </div>
                            <button
                              onClick={() => setCurrentScreenId(authType === 'phone' ? 'phone_input' : 'email_input')}
                              className="text-xs font-semibold text-wachy-accent-active dark:text-wachy-accent-light hover:underline flex items-center space-x-1 pt-1"
                            >
                              <Edit3 className="w-3 h-3" />
                              <span>Edit</span>
                            </button>
                          </div>
                        </div>

                        {/* Single Length-Agnostic OTP Input Field */}
                        <div className="mt-8">
                          <div
                            className={`relative w-full h-16 rounded-2xl border transition-all duration-200 flex items-center px-4 ${
                              otpError
                                ? 'border-red-500 bg-red-500/10'
                                : otpValue.length > 0
                                ? 'border-wachy-accent-active bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end/5 shadow-sm shadow-wachy-accent-active/10'
                                : themeMode === 'light'
                                ? 'bg-white border-slate-200 focus-within:border-wachy-accent-active'
                                : 'bg-[#191922] border-[#2A2A38] focus-within:border-wachy-accent-active'
                            }`}
                          >
                            <input
                              ref={otpInputRef}
                              type="text"
                              inputMode="numeric"
                              pattern="[0-9]*"
                              maxLength={expectedCodeLength}
                              value={otpValue}
                              onChange={(e) => handleOtpChange(e.target.value)}
                              placeholder={'•'.repeat(expectedCodeLength)}
                              disabled={isVerifying}
                              className={`w-full bg-transparent text-center font-mono font-bold text-2xl tracking-[0.4em] outline-none ${
                                otpError
                                  ? 'text-red-500'
                                  : themeMode === 'light'
                                  ? 'text-slate-900 placeholder:text-slate-300'
                                  : 'text-white placeholder:text-slate-600'
                              }`}
                            />

                            {otpValue && !isVerifying && (
                              <button
                                onClick={() => {
                                  setOtpValue('');
                                  setOtpError(null);
                                  otpInputRef.current?.focus();
                                }}
                                className="absolute right-3.5 text-slate-400 hover:text-slate-600 dark:hover:text-white"
                              >
                                <X className="w-4 h-4" />
                              </button>
                            )}
                          </div>

                          {/* Error feedback */}
                          {otpError && (
                            <p className="text-xs text-red-500 mt-3 text-center flex items-center justify-center space-x-1">
                              <AlertCircle className="w-3.5 h-3.5" />
                              <span>{otpError}</span>
                            </p>
                          )}
                        </div>

                        {/* Resend Action & Countdown */}
                        <div className="mt-6 text-center">
                          {canResend ? (
                            <button
                              onClick={handleResendCode}
                              className="text-xs font-semibold text-wachy-accent-active dark:text-wachy-accent-light hover:underline inline-flex items-center space-x-1.5"
                            >
                              <RefreshCw className="w-3.5 h-3.5" />
                              <span>Resend Code</span>
                            </button>
                          ) : (
                            <p className="text-xs text-slate-400">
                              Resend code in <span className="font-bold text-wachy-accent-active dark:text-wachy-accent-light">{resendCountdown}s</span>
                            </p>
                          )}
                        </div>

                        {/* Development Quick Test Hint */}
                        <div className="mt-8 p-3 rounded-xl bg-slate-100 dark:bg-white/5 border border-slate-200 dark:border-white/10 text-[11px] text-slate-500 dark:text-slate-400">
                          <span className="font-semibold text-slate-700 dark:text-slate-200">Dev Hint:</span> Any {expectedCodeLength} digits will succeed. Enter <code className="text-red-400">{'0'.repeat(expectedCodeLength)}</code> to test invalid error.
                        </div>
                      </div>

                      {/* Verify Button */}
                      <div className="pb-2">
                        <button
                          type="button"
                          onClick={() => triggerOtpVerify()}
                          disabled={otpValue.length !== expectedCodeLength || isVerifying}
                          className={`w-full h-14 rounded-2xl font-semibold text-sm transition flex items-center justify-center space-x-2 ${
                            otpValue.length === expectedCodeLength && !isVerifying
                              ? 'bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end hover:brightness-95 text-wachy-on-accent shadow-lg shadow-wachy-accent-active/30 active:scale-[0.98]'
                              : 'bg-slate-200 dark:bg-[#1E1E2C] text-slate-400 dark:text-slate-600 cursor-not-allowed'
                          }`}
                        >
                          {isVerifying ? (
                            <RefreshCw className="w-5 h-5 animate-spin" />
                          ) : (
                            <span>Verify Code</span>
                          )}
                        </button>
                      </div>
                    </div>
                  )}

                  {/* ======================================================== */}
                  {/* ======================================================== */}
                  {/* SCREEN 6: PROFILE SETUP (NEW USER STEP 1: BASIC DETAILS) */}
                  {/* ======================================================== */}
                  {currentScreenId === 'profile_setup' && (
                    <div className="flex-1 flex flex-col justify-between p-6 relative select-none overflow-y-auto">
                      <div>
                        {/* Header navigation bar */}
                        <div className="flex items-center justify-between">
                          <button
                            onClick={() => setCurrentScreenId('otp_verification')}
                            className={`w-10 h-10 -ml-2 rounded-full flex items-center justify-center transition active:scale-95 ${
                              themeMode === 'light' ? 'text-slate-700 hover:bg-slate-200/60' : 'text-slate-200 hover:bg-white/10'
                            }`}
                            title="Back to OTP Verification"
                          >
                            <ArrowLeft className="w-5 h-5" />
                          </button>
                          <span className={`text-[11px] font-semibold px-2.5 py-0.5 rounded-full ${
                            themeMode === 'light' ? 'bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end/10 text-wachy-accent-active' : 'bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end/20 text-wachy-accent-light'
                          }`}>
                            Step 1 of 2
                          </span>
                        </div>

                        <div className="mt-4">
                          <h2 className={`text-2xl font-bold tracking-tight ${
                            themeMode === 'light' ? 'text-slate-900' : 'text-white'
                          }`}>
                            Profile Information
                          </h2>
                          <p className={`text-xs mt-1 leading-relaxed ${
                            themeMode === 'light' ? 'text-slate-600' : 'text-slate-300'
                          }`}>
                            Enter your basic details to set up your account and start watching together.
                          </p>

                          {/* Profile Fields Collection */}
                          <div className="mt-6 space-y-5">
                            {/* 1. NAME FIELD */}
                            <div>
                              <div className="flex justify-between items-center mb-1.5">
                                <label className={`text-xs font-semibold ${
                                  themeMode === 'light' ? 'text-slate-700' : 'text-slate-200'
                                }`}>
                                  Name
                                </label>
                                {profileName.trim().length > 0 && (
                                  <span className={`text-[10px] font-medium ${isProfileNameValid() ? 'text-emerald-500' : 'text-amber-500'}`}>
                                    {isProfileNameValid() ? 'Valid' : 'Min 2 characters'}
                                  </span>
                                )}
                              </div>
                              <div className="relative">
                                <div className="absolute inset-y-0 left-0 pl-3.5 flex items-center pointer-events-none text-slate-400">
                                  <User className="w-4 h-4" />
                                </div>
                                <input
                                  type="text"
                                  value={profileName}
                                  onChange={(e) => setProfileName(e.target.value)}
                                  placeholder="Enter your name"
                                  className={`w-full h-12 pl-10 pr-4 rounded-xl border text-sm font-medium transition focus:outline-none focus:ring-2 focus:ring-wachy-accent-active/50 ${
                                    themeMode === 'light'
                                      ? 'bg-slate-50 border-slate-300 text-slate-900 focus:bg-white placeholder:text-slate-400'
                                      : 'bg-[#151525] border-[#2A2A40] text-white focus:bg-[#19192C] placeholder:text-slate-500'
                                  }`}
                                />
                              </div>
                            </div>

                            {/* 1B. USERNAME FIELD (MANDATORY) */}
                            <div>
                              <div className="flex justify-between items-center mb-1.5">
                                <label className={`text-xs font-semibold ${
                                  themeMode === 'light' ? 'text-slate-700' : 'text-slate-200'
                                }`}>
                                  Username
                                </label>
                                {usernameStatus === 'checking' && (
                                  <span className="text-[10px] font-medium text-wachy-accent-active">
                                    Checking...
                                  </span>
                                )}
                                {usernameStatus === 'available' && (
                                  <span className="text-[10px] font-medium text-emerald-500">
                                    Available (preview)
                                  </span>
                                )}
                                {(usernameStatus === 'invalid' || usernameStatus === 'taken' || usernameStatus === 'error') && (
                                  <span className="text-[10px] font-medium text-rose-500">
                                    Unavailable / Invalid
                                  </span>
                                )}
                              </div>
                              <div className="relative">
                                <div className="absolute inset-y-0 left-0 pl-3.5 flex items-center pointer-events-none text-slate-400 text-sm font-bold">
                                  @
                                </div>
                                <input
                                  type="text"
                                  value={profileUsername}
                                  onChange={(e) => handleUsernameChange(e.target.value)}
                                  placeholder="choose_a_username"
                                  autoCapitalize="none"
                                  autoCorrect="off"
                                  className={`w-full h-12 pl-9 pr-4 rounded-xl border text-sm font-medium transition focus:outline-none focus:ring-2 ${
                                    usernameStatus === 'invalid' || usernameStatus === 'taken' || usernameStatus === 'error'
                                      ? 'border-rose-500 focus:ring-rose-500/40'
                                      : usernameStatus === 'available'
                                      ? 'border-emerald-500/70 focus:ring-emerald-500/40'
                                      : 'focus:ring-wachy-accent-active/50'
                                  } ${
                                    themeMode === 'light'
                                      ? 'bg-slate-50 border-slate-300 text-slate-900 focus:bg-white placeholder:text-slate-400'
                                      : 'bg-[#151525] border-[#2A2A40] text-white focus:bg-[#19192C] placeholder:text-slate-500'
                                  }`}
                                />
                              </div>
                              <p
                                className={`text-[10px] mt-1 leading-snug ${
                                  usernameStatus === 'invalid' || usernameStatus === 'taken' || usernameStatus === 'error'
                                    ? 'text-rose-400'
                                    : usernameStatus === 'available'
                                    ? 'text-emerald-400'
                                    : 'text-slate-400'
                                }`}
                              >
                                {usernameFeedback ||
                                  '3–20 chars: lowercase letters, numbers, dots (.) and underscores (_). Final uniqueness is enforced server-side.'}
                              </p>
                            </div>

                            {/* 2. DATE OF BIRTH FIELD */}
                            <div>
                              <div className="flex justify-between items-center mb-1.5">
                                <label className={`text-xs font-semibold ${
                                  themeMode === 'light' ? 'text-slate-700' : 'text-slate-200'
                                }`}>
                                  Date of birth
                                </label>
                                {profileDob && (
                                  <span className={`text-[10px] font-medium ${isProfileDobValid() ? 'text-emerald-500' : 'text-rose-500'}`}>
                                    {isProfileDobValid() ? formatDisplayDob(profileDob) : 'Invalid date'}
                                  </span>
                                )}
                              </div>
                              <div className="relative">
                                <div className="absolute inset-y-0 left-0 pl-3.5 flex items-center pointer-events-none text-slate-400">
                                  <Calendar className="w-4 h-4" />
                                </div>
                                <input
                                  type="date"
                                  max={new Date().toISOString().split('T')[0]}
                                  value={profileDob}
                                  onChange={(e) => setProfileDob(e.target.value)}
                                  className={`w-full h-12 pl-10 pr-4 rounded-xl border text-sm font-medium transition focus:outline-none focus:ring-2 focus:ring-wachy-accent-active/50 ${
                                    themeMode === 'light'
                                      ? 'bg-slate-50 border-slate-300 text-slate-900 focus:bg-white placeholder:text-slate-400'
                                      : 'bg-[#151525] border-[#2A2A40] text-white focus:bg-[#19192C] placeholder:text-slate-500'
                                  }`}
                                />
                              </div>
                            </div>

                            {/* 3. GENDER SELECTION (3 ICON-BASED VISUAL CARDS) */}
                            <div>
                              <div className="flex justify-between items-center mb-2">
                                <label className={`text-xs font-semibold ${
                                  themeMode === 'light' ? 'text-slate-700' : 'text-slate-200'
                                }`}>
                                  Gender
                                </label>
                                {profileGender && (
                                  <span className="text-[10px] font-medium text-emerald-500">
                                    Selected
                                  </span>
                                )}
                              </div>
                              <div className="grid grid-cols-3 gap-2.5">
                                {/* Option 1: Male */}
                                <button
                                  type="button"
                                  onClick={() => setProfileGender('male')}
                                  aria-label="Select Male gender"
                                  className={`p-3 rounded-2xl border flex flex-col items-center justify-center text-center transition active:scale-95 ${
                                    profileGender === 'male'
                                      ? themeMode === 'light'
                                        ? 'border-wachy-accent-active bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end/10 text-wachy-accent-active ring-1 ring-wachy-accent-active'
                                        : 'border-wachy-accent-active bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end/20 text-wachy-accent-light ring-1 ring-wachy-accent-active'
                                      : themeMode === 'light'
                                      ? 'border-slate-200 bg-slate-50 hover:bg-slate-100 text-slate-700'
                                      : 'border-[#222238] bg-[#141424] hover:bg-[#1C1C30] text-slate-300'
                                  }`}
                                >
                                  <div className={`w-8 h-8 rounded-full flex items-center justify-center mb-1.5 ${
                                    profileGender === 'male'
                                      ? 'bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end text-wachy-on-accent'
                                      : themeMode === 'light' ? 'bg-slate-200 text-slate-700' : 'bg-white/10 text-slate-300'
                                  }`}>
                                    <span className="text-sm font-bold">♂</span>
                                  </div>
                                  <span className={`text-xs font-bold ${
                                    profileGender === 'male'
                                      ? themeMode === 'light' ? 'text-wachy-accent-active' : 'text-white'
                                      : themeMode === 'light' ? 'text-slate-700' : 'text-slate-300'
                                  }`}>Male</span>
                                </button>

                                {/* Option 2: Female */}
                                <button
                                  type="button"
                                  onClick={() => setProfileGender('female')}
                                  aria-label="Select Female gender"
                                  className={`p-3 rounded-2xl border flex flex-col items-center justify-center text-center transition active:scale-95 ${
                                    profileGender === 'female'
                                      ? themeMode === 'light'
                                        ? 'border-wachy-accent-active bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end/10 text-wachy-accent-active ring-1 ring-wachy-accent-active'
                                        : 'border-wachy-accent-active bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end/20 text-wachy-accent-light ring-1 ring-wachy-accent-active'
                                      : themeMode === 'light'
                                      ? 'border-slate-200 bg-slate-50 hover:bg-slate-100 text-slate-700'
                                      : 'border-[#222238] bg-[#141424] hover:bg-[#1C1C30] text-slate-300'
                                  }`}
                                >
                                  <div className={`w-8 h-8 rounded-full flex items-center justify-center mb-1.5 ${
                                    profileGender === 'female'
                                      ? 'bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end text-wachy-on-accent'
                                      : themeMode === 'light' ? 'bg-slate-200 text-slate-700' : 'bg-white/10 text-slate-300'
                                  }`}>
                                    <span className="text-sm font-bold">♀</span>
                                  </div>
                                  <span className={`text-xs font-bold ${
                                    profileGender === 'female'
                                      ? themeMode === 'light' ? 'text-wachy-accent-active' : 'text-white'
                                      : themeMode === 'light' ? 'text-slate-700' : 'text-slate-300'
                                  }`}>Female</span>
                                </button>

                                {/* Option 3: Other / LGBTQ+ */}
                                <button
                                  type="button"
                                  onClick={() => setProfileGender('other')}
                                  aria-label="Select Other or LGBTQ+ gender"
                                  className={`p-3 rounded-2xl border flex flex-col items-center justify-center text-center transition active:scale-95 ${
                                    profileGender === 'other'
                                      ? themeMode === 'light'
                                        ? 'border-wachy-accent-active bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end/10 text-wachy-accent-active ring-1 ring-wachy-accent-active'
                                        : 'border-wachy-accent-active bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end/20 text-wachy-accent-light ring-1 ring-wachy-accent-active'
                                      : themeMode === 'light'
                                      ? 'border-slate-200 bg-slate-50 hover:bg-slate-100 text-slate-700'
                                      : 'border-[#222238] bg-[#141424] hover:bg-[#1C1C30] text-slate-300'
                                  }`}
                                >
                                  <div className={`w-8 h-8 rounded-full flex items-center justify-center mb-1.5 ${
                                    profileGender === 'other'
                                      ? 'bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end text-wachy-on-accent'
                                      : themeMode === 'light' ? 'bg-slate-200 text-slate-700' : 'bg-white/10 text-slate-300'
                                  }`}>
                                    <Sparkles className="w-4 h-4" />
                                  </div>
                                  <span className={`text-[11px] font-bold tracking-tight ${
                                    profileGender === 'other'
                                      ? themeMode === 'light' ? 'text-wachy-accent-active' : 'text-white'
                                      : themeMode === 'light' ? 'text-slate-700' : 'text-slate-300'
                                  }`}>Other / LGBTQ+</span>
                                </button>
                              </div>
                            </div>
                          </div>
                        </div>
                      </div>

                      {/* Continue Button -> Navigates to Terms & Conditions Consent */}
                      <div className="pt-6 pb-2 space-y-2">
                        <button
                          type="button"
                          disabled={!isProfileComplete() || isSavingProfile}
                          onClick={handleCompleteProfile}
                          className={`w-full h-14 rounded-2xl font-semibold text-sm transition flex items-center justify-center space-x-2 ${
                            isProfileComplete() && !isSavingProfile
                              ? 'bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end hover:brightness-95 text-wachy-on-accent shadow-lg shadow-wachy-accent-active/30 active:scale-[0.98]'
                              : themeMode === 'light'
                              ? 'bg-slate-200 text-slate-400 cursor-not-allowed'
                              : 'bg-white/10 text-slate-500 cursor-not-allowed'
                          }`}
                        >
                          {isSavingProfile ? (
                            <>
                              <RefreshCw className="w-4 h-4 animate-spin" />
                              <span>Saving Profile...</span>
                            </>
                          ) : (
                            <span>Continue</span>
                          )}
                        </button>
                      </div>
                    </div>
                  )}

                  {/* ======================================================== */}
                  {/* SCREEN 7: NEW USER TERMS & WELCOME CONSENT SCREEN */}
                  {/* ======================================================== */}
                  {currentScreenId === 'welcome_consent' && (
                    <div className="flex-1 flex flex-col justify-between p-6 relative select-none">
                      <div className="space-y-6">
                        {/* Header navigation bar */}
                        <div className="flex items-center justify-between">
                          <button
                            onClick={() => setCurrentScreenId('profile_setup')}
                            className={`w-10 h-10 -ml-2 rounded-full flex items-center justify-center transition active:scale-95 ${
                              themeMode === 'light' ? 'text-slate-700 hover:bg-slate-200/60' : 'text-slate-200 hover:bg-white/10'
                            }`}
                            title="Back to Profile Information"
                          >
                            <ArrowLeft className="w-5 h-5" />
                          </button>
                          <span className={`text-[11px] font-semibold px-2.5 py-0.5 rounded-full ${
                            themeMode === 'light' ? 'bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end/10 text-wachy-accent-active' : 'bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end/20 text-wachy-accent-light'
                          }`}>
                            Step 2 of 2
                          </span>
                        </div>

                        {/* 1. Header: "Your account is ready." (High-contrast theme tokens) */}
                        <div>
                          <h2 className={`text-2xl font-bold tracking-tight ${
                            themeMode === 'light' ? 'text-slate-900' : 'text-white'
                          }`}>
                            Your account is ready.
                          </h2>
                          {/* 2. Subtitle: "Find people, join watch parties, chat, and discover a new way to watch together." */}
                          <p className={`text-sm mt-2 leading-relaxed ${
                            themeMode === 'light' ? 'text-slate-600' : 'text-slate-300'
                          }`}>
                            Find people, join watch parties, chat, and discover a new way to watch together.
                          </p>
                        </div>

                        {/* 3. Community Responsibility Card */}
                        <div
                          className={`p-4 rounded-2xl border transition-colors ${
                            themeMode === 'light'
                              ? 'bg-slate-50 border-slate-200 shadow-xs'
                              : 'bg-[#141424] border-[#222238]'
                          }`}
                        >
                          <div className="flex items-start space-x-3">
                            <div className={`w-9 h-9 rounded-xl flex items-center justify-center shrink-0 mt-0.5 ${
                              themeMode === 'light'
                                ? 'bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end/10 text-wachy-accent-active'
                                : 'bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end/20 text-wachy-accent-light'
                            }`}>
                              <ShieldCheck className="w-5 h-5" />
                            </div>
                            <div className="flex-1">
                              <h4 className={`text-xs font-bold ${
                                themeMode === 'light' ? 'text-slate-900' : 'text-white'
                              }`}>
                                Community Responsibility
                              </h4>
                              <p className={`text-[12px] mt-1 leading-relaxed ${
                                themeMode === 'light' ? 'text-slate-600' : 'text-slate-300'
                              }`}>
                                Help us keep Wachy peaceful and respectful by behaving responsibly and reporting unlawful or harmful activity. We take reports seriously and take action when appropriate.
                              </p>
                            </div>
                          </div>
                        </div>
                      </div>

                      {/* Bottom Action Area with Interactive Legal Consent & Accept Button */}
                      <div className="pb-2 space-y-4 pt-6">
                        {/* Interactive Legal Consent Text */}
                        <p className={`text-[12px] text-center px-2 leading-relaxed ${
                          themeMode === 'light' ? 'text-slate-600' : 'text-slate-300'
                        }`}>
                          By continuing, you agree to Wachy's{' '}
                          <button
                            type="button"
                            onClick={() => setActiveLegalModal('terms')}
                            className={`font-semibold hover:underline inline cursor-pointer ${
                              themeMode === 'light' ? 'text-wachy-accent-active' : 'text-wachy-accent-light'
                            }`}
                          >
                            Terms of Service
                          </button>{' '}
                          and acknowledge our{' '}
                          <button
                            type="button"
                            onClick={() => setActiveLegalModal('privacy')}
                            className={`font-semibold hover:underline inline cursor-pointer ${
                              themeMode === 'light' ? 'text-wachy-accent-active' : 'text-wachy-accent-light'
                            }`}
                          >
                            Privacy Policy
                          </button>
                          .
                        </p>

                        {/* Primary Button: Accept and Continue -> Navigates to Home */}
                        <button
                          type="button"
                          onClick={handleAcceptTermsAndContinue}
                          disabled={isRecordingConsent}
                          className="w-full h-14 rounded-2xl bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end hover:brightness-95 text-wachy-on-accent font-semibold text-sm shadow-lg shadow-wachy-accent-active/30 transition active:scale-[0.98] flex items-center justify-center space-x-2"
                        >
                          {isRecordingConsent ? (
                            <>
                              <RefreshCw className="w-4 h-4 animate-spin" />
                              <span>Recording Consent...</span>
                            </>
                          ) : (
                            <span>Accept and Continue</span>
                          )}
                        </button>
                      </div>

                      {/* Legal Document Preview Modal Dialog */}
                      {activeLegalModal && (
                        <div className="absolute inset-0 bg-black/70 backdrop-blur-xs z-50 flex flex-col justify-end p-4">
                          <div
                            className={`rounded-3xl p-5 max-h-[85%] flex flex-col border shadow-2xl ${
                              themeMode === 'light' ? 'bg-white border-slate-200 text-slate-900' : 'bg-[#141424] border-[#2B2B45] text-white'
                            }`}
                          >
                            <div className={`flex items-center justify-between pb-3 border-b ${
                              themeMode === 'light' ? 'border-slate-200' : 'border-white/10'
                            }`}>
                              <div className="flex items-center space-x-2">
                                <FileText className={`w-4 h-4 ${themeMode === 'light' ? 'text-wachy-accent-active' : 'text-wachy-accent-light'}`} />
                                <h3 className={`text-sm font-bold ${
                                  themeMode === 'light' ? 'text-slate-900' : 'text-white'
                                }`}>
                                  {activeLegalModal === 'terms' ? 'Terms of Service' : 'Privacy Policy'}
                                </h3>
                              </div>
                              <button
                                onClick={() => setActiveLegalModal(null)}
                                className={`w-7 h-7 rounded-full flex items-center justify-center transition ${
                                  themeMode === 'light' ? 'bg-slate-100 text-slate-600 hover:bg-slate-200' : 'bg-white/10 text-slate-300 hover:bg-white/20'
                                }`}
                              >
                                <X className="w-4 h-4" />
                              </button>
                            </div>

                            <div className={`py-4 overflow-y-auto custom-scrollbar text-xs leading-relaxed space-y-3 ${
                              themeMode === 'light' ? 'text-slate-600' : 'text-slate-300'
                            }`}>
                              {activeLegalModal === 'terms' ? (
                                <>
                                  <p className={`font-semibold ${themeMode === 'light' ? 'text-slate-900' : 'text-white'}`}>
                                    Wachy Terms of Service (Preview Document v1.0.0)
                                  </p>
                                  <p>
                                    1. <strong>Community Conduct:</strong> Watch parties and synchronized streams require peaceful, respectful communication. Harassment, unauthorized broadcasts, or hateful conduct will result in immediate suspension.
                                  </p>
                                  <p>
                                    2. <strong>Account Responsibilities:</strong> Users are responsible for actions originating from their verified phone or email authentication sessions.
                                  </p>
                                  <p>
                                    3. <strong>Service Availability:</strong> Wachy provides real-time co-watching infrastructure across web and mobile platforms.
                                  </p>
                                </>
                              ) : (
                                <>
                                  <p className={`font-semibold ${themeMode === 'light' ? 'text-slate-900' : 'text-white'}`}>
                                    Wachy Privacy Policy (Preview Document v1.0.0)
                                  </p>
                                  <p>
                                    1. <strong>Data Collection:</strong> We collect your phone number or email address solely for authentication and session continuity.
                                  </p>
                                  <p>
                                    2. <strong>Party & Sync Telemetry:</strong> Ephemeral playback coordinates and party memberships are retained only for the duration of the active watch party.
                                  </p>
                                  <p>
                                    3. <strong>Security:</strong> All authentication tokens and user profiles are secured with modern encryption.
                                  </p>
                                </>
                              )}
                            </div>

                            <button
                              type="button"
                              onClick={() => setActiveLegalModal(null)}
                              className="w-full h-11 rounded-xl bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end hover:brightness-95 text-wachy-on-accent font-semibold text-xs transition"
                            >
                              Close Document Preview
                            </button>
                          </div>
                        </div>
                      )}
                    </div>
                  )}

                  {/* ======================================================== */}
                  {/* SCREEN 8: OFFICIAL WACHY HOME DISCOVERY & PARTY HUB */}
                  {/* ======================================================== */}
                  {currentScreenId === 'home' && (
                    <HomeScreenPreview
                      themeMode={themeMode}
                      rooms={rooms}
                      invitations={invitations}
                      joinRequests={joinRequests}
                      currentUserId={CURRENT_PREVIEW_USER.userId}
                      onNavigateToGlobalChat={() => setCurrentScreenId('global_chat')}
                      onNavigateToNotifications={() => setCurrentScreenId('notifications')}
                      onNavigateToSettings={() => setCurrentScreenId('settings')}
                      onNavigateToProfile={() => {
                        setInspectedProfileUser(null);
                        setProfileReturnScreenId('home');
                        setCurrentScreenId('profile');
                      }}
                      onNavigateToHistory={() => showNotification('Watched History: Screen will be designed in upcoming roadmap.')}
                      onNavigateToChat={() => setCurrentScreenId('chat')}
                      onNavigateToRecents={() => setCurrentScreenId('recent_people')}
                      onNavigateToRoute={(route) => setCurrentScreenId(route)}
                      onNavigateToCreateRoom={() => setCurrentScreenId('create_party')}
                      onEnterRoom={handleEnterRoom}
                      onDeclineInvitation={handleDeclineInvitation}
                      onLookupRoomByCode={handleLookupRoomByCode}
                      onSubmitPrivatePassword={handleSubmitPrivatePassword}
                      onRequestPermission={(type) => setActivePermissionType(type)}
                      grantedPermissions={grantedPermissions}
                      onShowToast={showNotification}
                    />
                  )}

                  {/* ======================================================== */}
                  {/* CREATE ROOM SCREEN (WATCH PARTY OR HANGOUT) */}
                  {/* ======================================================== */}
                  {currentScreenId === 'create_party' && (
                    <CreateRoomScreen
                      themeMode={themeMode}
                      onCreateRoom={handleCreateRoom}
                      onNavigateBack={() => setCurrentScreenId('home')}
                    />
                  )}

                  {/* ======================================================== */}
                  {/* ACTIVE WATCH PARTY / HANGOUT ROOM SCREEN */}
                  {/* ======================================================== */}
                  {currentScreenId === 'watch_room' && (
                    <RoomScreen
                      themeMode={themeMode}
                      room={rooms.find((r) => r.internalId === activeRoomId) || null}
                      currentUserId={CURRENT_PREVIEW_USER.userId}
                      chatMessages={roomChatByRoomId[activeRoomId] || []}
                      joinRequests={joinRequests}
                      invitations={invitations}
                      grantedPermissions={grantedPermissions}
                      onRequestPermission={(type) => setActivePermissionType(type)}
                      onShowToast={showNotification}
                      onSendChatMessage={handleSendRoomChatMessage}
                      onInteractWithParticipant={(roomId, participant) => {
                        const room = rooms.find((r) => r.internalId === roomId);
                        handleRecordRoomInteraction(
                          roomId,
                          participant,
                          `Waved in ${room?.title || 'Watch Room'}`
                        );
                        showNotification(`Waved to ${participant.displayName}`);
                      }}
                      onTransitionVideoSource={handleTransitionVideoSource}
                      onConvertRoomType={handleConvertRoomType}
                      onUpdateRoomPrivacy={handleUpdateRoomPrivacy}
                      onUpdateRoomSettings={handleUpdateRoomSettings}
                      onApproveRequest={(reqId) =>
                        handleApproveJoinRequest(reqId, CURRENT_PREVIEW_USER.userId)
                      }
                      onRejectRequest={(reqId) =>
                        handleRejectJoinRequest(reqId, CURRENT_PREVIEW_USER.userId)
                      }
                      onSimulateJoinRequest={handleSimulateJoinRequest}
                      onSendInvite={handleSendRoomInvite}
                      onRevokeInvite={handleRevokeRoomInvite}
                      onUpdateAdminPermissions={handleUpdateAdminPermissions}
                      onDestroyRoom={handleDestroyRoom}
                      onLeaveRoom={() => setCurrentScreenId('home')}
                      onOpenGlobalChat={() => setCurrentScreenId('global_chat')}
                    />
                  )}

                  {/* ======================================================== */}
                  {/* MAIN TAB: CHAT (1-ON-1 DIRECT MESSAGES) */}
                  {/* ======================================================== */}
                  {currentScreenId === 'chat' && (
                    <DmListScreen
                      themeMode={themeMode}
                      conversations={dmConversations.filter(
                        (c) =>
                          !blockedUserIds.includes(c.participantId) &&
                          (c.isFriend || dmFriendIds.includes(c.participantId))
                      )}
                      pendingRequestsCount={connectionRequests.length}
                      onOpenConversation={handleOpenDmConversation}
                      onOpenRequests={() => setCurrentScreenId('dm_requests')}
                      onOpenProfile={(profile) => setSelectedDmProfile(profile)}
                      onToggleMute={handleToggleDmMute}
                      onDeleteConversation={handleDeleteDmConversation}
                      onNavigateRoute={(route: MainNavRoute) => setCurrentScreenId(route)}
                      onCreateParty={() => setCurrentScreenId('create_party')}
                    />
                  )}

                  {/* ======================================================== */}
                  {/* DM THREAD: 1-ON-1 CONVERSATION SCREEN */}
                  {/* ======================================================== */}
                  {currentScreenId === 'dm_thread' && (() => {
                    const activeConv =
                      dmConversations.find((c) => c.id === activeDmConversationId) ||
                      dmConversations[0];
                    if (!activeConv) {
                      return null;
                    }
                    return (
                      <DmThreadScreen
                        themeMode={themeMode}
                        conversation={activeConv}
                        messages={dmMessagesByConv[activeConv.id] || []}
                        onNavigateBack={() => setCurrentScreenId('chat')}
                        onSendMessage={handleSendDmMessage}
                        onOpenProfile={(profile) => setSelectedDmProfile(profile)}
                        onToggleMute={handleToggleDmMute}
                        onBlockUser={handleBlockDmUser}
                        onDeleteConversation={handleDeleteDmConversation}
                      />
                    );
                  })()}

                  {/* ======================================================== */}
                  {/* UNIFIED CONNECTION REQUESTS SCREEN */}
                  {/* ======================================================== */}
                  {currentScreenId === 'dm_requests' && (
                    <DmRequestsScreen
                      themeMode={themeMode}
                      connectionRequests={connectionRequests}
                      friendIds={dmFriendIds}
                      onNavigateBack={() => setCurrentScreenId('chat')}
                      onAcceptRequest={handleAcceptConnectionRequest}
                      onDeclineRequest={handleDeclineConnectionRequest}
                      onBlockUser={handleBlockDmUser}
                      onOpenProfile={(profile) => setSelectedDmProfile(profile)}
                    />
                  )}

                  {/* ======================================================== */}
                  {/* MAIN TAB: RECENT PEOPLE (RANDOM ROOM INTERACTIONS) */}
                  {/* ======================================================== */}
                  {(currentScreenId === 'recent_people' || currentScreenId === 'recents') && (
                    <RecentPeopleScreen
                      themeMode={themeMode}
                      recentPeople={recentPeople}
                      friendIds={dmFriendIds}
                      connectionRequests={connectionRequests}
                      outgoingRequestUserIds={outgoingFriendRequestIds}
                      blockedUserIds={blockedUserIds}
                      blockedByUserIds={blockedByUserIds}
                      onOpenProfile={(person) => {
                        setInspectedProfileUser(person);
                        setProfileReturnScreenId('recent_people');
                        setCurrentScreenId('profile');
                      }}
                      onSendFriendRequest={handleSendFriendRequest}
                      onAcceptRequest={handleAcceptConnectionRequest}
                      onDeclineRequest={handleDeclineConnectionRequest}
                      onRemoveRecentPerson={handleRemoveRecentPerson}
                      onBlockUser={handleBlockDmUser}
                      onClearHistory={() => {
                        setRecentPeople([]);
                        showNotification('Cleared recent people history');
                      }}
                      onNavigateNotifications={() => setCurrentScreenId('notifications')}
                      onNavigateRoute={(route) => setCurrentScreenId(route)}
                      onCreateParty={() => setCurrentScreenId('create_party')}
                    />
                  )}

                  {/* ======================================================== */}
                  {/* SCREEN 9: GLOBAL CHAT SCREEN (Single Chat, No Categories) */}
                  {/* ======================================================== */}
                  {currentScreenId === 'global_chat' && (
                    <div className="flex-1 flex flex-col justify-between relative select-none h-full overflow-hidden">
                      {/* Top App Bar */}
                      <div className={`px-4 py-3 border-b flex items-center justify-between shrink-0 ${
                        themeMode === 'light' ? 'bg-white border-slate-200' : 'bg-[#141424] border-[#222238]'
                      }`}>
                        <div className="flex items-center space-x-2.5">
                          <button
                            onClick={() => setCurrentScreenId('home')}
                            className={`w-8 h-8 rounded-full flex items-center justify-center transition ${
                              themeMode === 'light' ? 'hover:bg-slate-100 text-slate-700' : 'hover:bg-white/10 text-slate-300'
                            }`}
                            title="Back to Home"
                          >
                            <ArrowLeft className="w-4 h-4" />
                          </button>
                          <div>
                            <div className="flex items-center space-x-2">
                              <h3 className="text-sm font-bold tracking-tight">Global Chat</h3>
                              <span className="w-2 h-2 rounded-full bg-emerald-500 animate-pulse" />
                            </div>
                            <p className={`text-[10px] ${themeMode === 'light' ? 'text-slate-500' : 'text-slate-400'}`}>
                              Wachy Cinema Lounge
                            </p>
                          </div>
                        </div>

                        {/* Top Actions: Wachy App Notifications & Chat Settings */}
                        <div className="flex items-center space-x-1">
                          <button
                            onClick={() => setCurrentScreenId('notifications')}
                            className={`w-8 h-8 rounded-full flex items-center justify-center transition ${
                              themeMode === 'light' ? 'hover:bg-slate-100 text-slate-700' : 'hover:bg-white/10 text-slate-300'
                            }`}
                            title="Wachy App Notifications"
                          >
                            <Bell className="w-4 h-4" />
                          </button>

                          <button
                            onClick={() => setIsGlobalChatSettingsOpen(true)}
                            className={`w-8 h-8 rounded-full flex items-center justify-center transition ${
                              themeMode === 'light' ? 'hover:bg-slate-100 text-slate-700' : 'hover:bg-white/10 text-slate-300'
                            }`}
                            title="Global Chat Settings"
                          >
                            <Settings className="w-4 h-4" />
                          </button>
                        </div>
                      </div>

                      {/* Unified Single Global Chat Message List (No categories) */}
                      <div className="flex-1 overflow-y-auto p-3.5 space-y-3.5 custom-scrollbar">
                        {chatMessages
                          .filter((m) => !mutedUsers.some((u) => u.userId === m.senderId))
                          .map((msg) => {
                            const isMe = msg.isSelf;

                            return (
                              <div
                                key={msg.id}
                                className={`flex flex-col ${isMe ? 'items-end' : 'items-start'} group relative`}
                              >
                                <div className={`flex items-start space-x-2 max-w-[88%] ${isMe ? 'flex-row-reverse space-x-reverse' : ''}`}>
                                  {/* Avatar with profile click */}
                                  <button
                                    onClick={() => {
                                      if (!isMe) {
                                        setSelectedProfileUser({
                                          userId: msg.senderId,
                                          displayName: msg.senderName,
                                          username: msg.senderUsername,
                                          bio: 'Wachy Cinema enthusiast & watch party host.',
                                          isOnline: msg.isOnline
                                        });
                                      }
                                    }}
                                    className="relative shrink-0 mt-0.5"
                                  >
                                    <img
                                      src={msg.senderAvatar}
                                      alt={msg.senderName}
                                      className="w-8 h-8 rounded-full object-cover border border-white/20"
                                    />
                                    {msg.isOnline && (
                                      <span className="absolute bottom-0 right-0 w-2.5 h-2.5 rounded-full bg-emerald-500 border-2 border-[#141424]" />
                                    )}
                                  </button>

                                  {/* Bubble Content */}
                                  <div className="flex-1 min-w-0">
                                    {/* Header name & handle for others */}
                                    {!isMe && (
                                      <div className="flex items-center space-x-1.5 mb-1 text-[11px]">
                                        <span className={`font-bold ${themeMode === 'light' ? 'text-slate-800' : 'text-slate-200'}`}>
                                          {msg.senderName}
                                        </span>
                                        <span className="text-slate-400 text-[10px]">@{msg.senderUsername}</span>
                                      </div>
                                    )}

                                    {/* Message Text Bubble */}
                                    <div
                                      className={`p-3 rounded-2xl text-xs leading-relaxed ${
                                        isMe
                                          ? 'bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end text-wachy-on-accent rounded-tr-xs shadow-sm shadow-wachy-accent-active/20'
                                          : themeMode === 'light'
                                          ? 'bg-slate-100 text-slate-800 border border-slate-200 rounded-tl-xs'
                                          : 'bg-[#18182A] text-slate-200 border border-[#26263C] rounded-tl-xs'
                                      }`}
                                    >
                                      {msg.content}
                                    </div>

                                    {/* Bottom Message Action Bar (Timestamp, Reactions, Comment Icon, 3-Dot Menu) */}
                                    <div className="flex items-center justify-between gap-1 mt-1 px-1">
                                      <span className="text-slate-400 text-[9px]">{msg.timestamp}</span>

                                      <div className="flex items-center space-x-1">
                                        {/* Reaction Trigger Button */}
                                        <button
                                          onClick={() =>
                                            setActiveReactionPickerMsgId(
                                              activeReactionPickerMsgId === msg.id ? null : msg.id
                                            )
                                          }
                                          className={`w-6 h-6 rounded-full flex items-center justify-center text-[10px] transition ${
                                            msg.userReaction
                                              ? 'text-wachy-accent-active bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end/10'
                                              : 'text-slate-400 hover:text-slate-200'
                                          }`}
                                          title="Add Reaction"
                                        >
                                          {msg.userReaction ? <Heart className="w-3.5 h-3.5 fill-wachy-accent-active" /> : <Heart className="w-3.5 h-3.5" />}
                                        </button>

                                        {/* Dedicated Comment Thread Trigger */}
                                        <button
                                          onClick={() => {
                                            setActiveCommentMessageId(msg.id);
                                            setCurrentScreenId('global_chat_comments');
                                          }}
                                          className="h-6 px-1.5 rounded-full flex items-center space-x-1 text-slate-400 hover:text-wachy-accent-active transition"
                                          title="Open Comment Thread"
                                        >
                                          <MessageSquare className="w-3.5 h-3.5" />
                                          {msg.commentCount > 0 && (
                                            <span className="text-[10px] font-bold text-slate-300">{msg.commentCount}</span>
                                          )}
                                        </button>

                                        {/* Visible Three-Dot Menu Button (No long press!) */}
                                        {!isMe && (
                                          <div className="relative">
                                            <button
                                              onClick={() =>
                                                setOpenMessageMenuId(
                                                  openMessageMenuId === msg.id ? null : msg.id
                                                )
                                              }
                                              className="w-6 h-6 rounded-full flex items-center justify-center text-slate-400 hover:text-slate-200 transition"
                                              title="Message Options"
                                            >
                                              <MoreVertical className="w-3.5 h-3.5" />
                                            </button>

                                            {/* Dropdown Menu */}
                                            {openMessageMenuId === msg.id && (
                                              <div className={`absolute right-0 bottom-7 w-36 rounded-xl border shadow-xl z-50 py-1 text-xs ${
                                                themeMode === 'light' ? 'bg-white border-slate-200 text-slate-800' : 'bg-[#1C1C30] border-[#2E2E48] text-slate-200'
                                              }`}>
                                                <button
                                                  onClick={() => {
                                                    setOpenMessageMenuId(null);
                                                    setSelectedProfileUser({
                                                      userId: msg.senderId,
                                                      displayName: msg.senderName,
                                                      username: msg.senderUsername,
                                                      bio: 'Wachy Cinema enthusiast & watch party host.',
                                                      isOnline: msg.isOnline
                                                    });
                                                  }}
                                                  className="w-full px-3 py-1.5 text-left hover:bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end/10 flex items-center space-x-2"
                                                >
                                                  <User className="w-3.5 h-3.5 text-[#00CEC9]" />
                                                  <span>View Profile</span>
                                                </button>
                                                <button
                                                  onClick={() => {
                                                    setOpenMessageMenuId(null);
                                                    handleMuteUser(msg.senderId, msg.senderName, msg.senderUsername);
                                                  }}
                                                  className="w-full px-3 py-1.5 text-left hover:bg-rose-500/10 text-rose-400 flex items-center space-x-2"
                                                >
                                                  <UserX className="w-3.5 h-3.5" />
                                                  <span>Mute User</span>
                                                </button>
                                                <button
                                                  onClick={() => {
                                                    setOpenMessageMenuId(null);
                                                    setActiveReportTarget({
                                                      targetId: msg.id,
                                                      authorName: msg.senderName,
                                                      authorUsername: msg.senderUsername,
                                                      contentSnippet: msg.content
                                                    });
                                                  }}
                                                  className="w-full px-3 py-1.5 text-left hover:bg-rose-500/10 text-slate-300 hover:text-rose-400 flex items-center space-x-2"
                                                >
                                                  <Flag className="w-3.5 h-3.5" />
                                                  <span>Report</span>
                                                </button>
                                              </div>
                                            )}
                                          </div>
                                        )}
                                      </div>
                                    </div>

                                    {/* 9 Allowed Emojis Reaction Bar (❤️ 👍 👎 😆 😭 🤡 💀 💋 🐧) */}
                                    {activeReactionPickerMsgId === msg.id && (
                                      <div className={`mt-1.5 p-1.5 rounded-full border shadow-lg flex items-center space-x-1 animate-in fade-in zoom-in duration-150 ${
                                        themeMode === 'light' ? 'bg-white border-slate-200' : 'bg-[#1C1C30] border-[#2E2E48]'
                                      }`}>
                                        {ALLOWED_EMOJIS.map((emoji) => (
                                          <button
                                            key={emoji}
                                            onClick={() => handleToggleReaction(msg.id, emoji)}
                                            className={`w-7 h-7 rounded-full flex items-center justify-center text-sm transition active:scale-125 ${
                                              msg.userReaction === emoji ? 'bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end/30 ring-1 ring-wachy-accent-active' : 'hover:bg-white/10'
                                            }`}
                                          >
                                            {emoji}
                                          </button>
                                        ))}
                                      </div>
                                    )}

                                    {/* Reaction Badges */}
                                    {Object.keys(msg.reactions).length > 0 && (
                                      <div className="flex flex-wrap items-center gap-1 mt-1.5">
                                        {Object.entries(msg.reactions).map(([emoji, count]) => {
                                          const userPicked = msg.userReaction === emoji;
                                          return (
                                            <button
                                              key={emoji}
                                              onClick={() => handleToggleReaction(msg.id, emoji)}
                                              className={`px-2 py-0.5 rounded-full text-[10px] flex items-center space-x-1 border transition active:scale-90 ${
                                                userPicked
                                                  ? 'bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end/20 border-wachy-accent-active text-wachy-accent-active dark:text-wachy-accent-light'
                                                  : themeMode === 'light'
                                                  ? 'bg-white border-slate-200 text-slate-600 hover:bg-slate-100'
                                                  : 'bg-[#141422] border-[#222234] text-slate-400 hover:text-white'
                                              }`}
                                            >
                                              <span>{emoji}</span>
                                              <span className="font-semibold">{count}</span>
                                            </button>
                                          );
                                        })}
                                      </div>
                                    )}
                                  </div>
                                </div>
                              </div>
                            );
                          })}
                        <div ref={chatBottomRef} />
                      </div>

                      {/* Bottom Input Area */}
                      <div className={`p-3 border-t shrink-0 ${
                        themeMode === 'light' ? 'bg-white border-slate-200' : 'bg-[#141424] border-[#222238]'
                      }`}>
                        <div className="flex items-center space-x-2">
                          <input
                            type="text"
                            value={chatInputText}
                            onChange={(e) => setChatInputText(e.target.value)}
                            onKeyDown={(e) => {
                              if (e.key === 'Enter') handleSendChatMessage();
                            }}
                            placeholder="Message Global Chat..."
                            className={`flex-1 h-11 px-4 rounded-xl border text-xs font-medium outline-none transition focus:ring-2 focus:ring-wachy-accent-active/50 ${
                              themeMode === 'light'
                                ? 'bg-slate-50 border-slate-200 text-slate-900 focus:bg-white placeholder:text-slate-400'
                                : 'bg-[#18182A] border-[#282840] text-white focus:bg-[#1E1E34] placeholder:text-slate-500'
                            }`}
                          />
                          <button
                            onClick={handleSendChatMessage}
                            disabled={!chatInputText.trim()}
                            className={`w-11 h-11 rounded-xl flex items-center justify-center transition active:scale-95 ${
                              chatInputText.trim()
                                ? 'bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end hover:brightness-95 text-wachy-on-accent shadow-md shadow-wachy-accent-active/30'
                                : 'bg-slate-200 dark:bg-white/10 text-slate-400 dark:text-slate-600 cursor-not-allowed'
                            }`}
                          >
                            <Send className="w-4 h-4" />
                          </button>
                        </div>
                      </div>
                    </div>
                  )}

                  {/* ======================================================== */}
                  {/* SCREEN 9: DEDICATED COMMENT THREAD SCREEN */}
                  {/* ======================================================== */}
                  {currentScreenId === 'global_chat_comments' && (
                    <div className="flex-1 flex flex-col justify-between relative select-none h-full overflow-hidden">
                      {/* Top App Bar */}
                      <div className={`px-4 py-3 border-b flex items-center justify-between shrink-0 ${
                        themeMode === 'light' ? 'bg-white border-slate-200' : 'bg-[#141424] border-[#222238]'
                      }`}>
                        <div className="flex items-center space-x-2.5">
                          <button
                            onClick={() => setCurrentScreenId('global_chat')}
                            className={`w-8 h-8 rounded-full flex items-center justify-center transition ${
                              themeMode === 'light' ? 'hover:bg-slate-100 text-slate-700' : 'hover:bg-white/10 text-slate-300'
                            }`}
                            title="Back to Global Chat"
                          >
                            <ArrowLeft className="w-4 h-4" />
                          </button>
                          <div>
                            <h3 className="text-sm font-bold tracking-tight">Comments</h3>
                            <p className={`text-[10px] ${themeMode === 'light' ? 'text-slate-500' : 'text-slate-400'}`}>
                              Global Chat Thread
                            </p>
                          </div>
                        </div>
                      </div>

                      {/* Comments Scrollable Area with Parent Message Header */}
                      <div className="flex-1 overflow-y-auto p-3.5 space-y-4 custom-scrollbar">
                        {/* Parent Message Card */}
                        {(() => {
                          const parentMsg = chatMessages.find((m) => m.id === activeCommentMessageId) || chatMessages[0];
                          if (!parentMsg) return null;
                          return (
                            <div className={`p-3.5 rounded-2xl border ${
                              themeMode === 'light' ? 'bg-slate-50 border-slate-200' : 'bg-[#18182C] border-[#282844]'
                            }`}>
                              <div className="flex items-center space-x-2.5 mb-2">
                                <img
                                  src={parentMsg.senderAvatar}
                                  alt={parentMsg.senderName}
                                  className="w-9 h-9 rounded-full object-cover border border-white/20"
                                />
                                <div>
                                  <div className="flex items-center space-x-1.5">
                                    <span className="text-xs font-bold">{parentMsg.senderName}</span>
                                    <span className="text-[10px] text-slate-400">@{parentMsg.senderUsername}</span>
                                  </div>
                                  <span className="text-[9px] text-slate-500">{parentMsg.timestamp}</span>
                                </div>
                              </div>
                              <p className="text-xs leading-relaxed mb-2.5 text-slate-200">{parentMsg.content}</p>

                              {/* Parent Reactions Summary */}
                              {Object.keys(parentMsg.reactions).length > 0 && (
                                <div className="flex flex-wrap gap-1">
                                  {Object.entries(parentMsg.reactions).map(([emoji, count]) => (
                                    <span
                                      key={emoji}
                                      className="px-2 py-0.5 rounded-full text-[10px] bg-black/20 border border-white/10 text-slate-300 flex items-center space-x-1"
                                    >
                                      <span>{emoji}</span>
                                      <span className="font-semibold">{count}</span>
                                    </span>
                                  ))}
                                </div>
                              )}
                            </div>
                          );
                        })()}

                        <div className="flex items-center space-x-2">
                          <div className="h-px flex-1 bg-slate-200 dark:bg-white/10" />
                          <span className="text-[10px] font-semibold uppercase tracking-wider text-slate-400">Replies</span>
                          <div className="h-px flex-1 bg-slate-200 dark:bg-white/10" />
                        </div>

                        {/* Comment Items */}
                        {(() => {
                          const currentComments = activeCommentMessageId ? (commentsByMessageId[activeCommentMessageId] || []) : [];
                          if (currentComments.length === 0) {
                            return (
                              <div className="py-8 text-center text-xs text-slate-400">
                                No comments yet. Be the first to reply!
                              </div>
                            );
                          }

                          return currentComments
                            .filter((c) => !mutedUsers.some((u) => u.userId === c.senderId))
                            .map((comment) => {
                              const isMe = comment.isSelf;

                              return (
                                <div
                                  key={comment.id}
                                  className={`flex flex-col ${isMe ? 'items-end' : 'items-start'} group relative`}
                                >
                                  <div className={`flex items-start space-x-2 max-w-[88%] ${isMe ? 'flex-row-reverse space-x-reverse' : ''}`}>
                                    <button
                                      onClick={() => {
                                        if (!isMe) {
                                          setSelectedProfileUser({
                                            userId: comment.senderId,
                                            displayName: comment.senderName,
                                            username: comment.senderUsername,
                                            bio: 'Wachy Cinema enthusiast & commenter.',
                                            isOnline: comment.isOnline
                                          });
                                        }
                                      }}
                                      className="relative shrink-0 mt-0.5"
                                    >
                                      <img
                                        src={comment.senderAvatar}
                                        alt={comment.senderName}
                                        className="w-7 h-7 rounded-full object-cover border border-white/20"
                                      />
                                    </button>

                                    <div className="flex-1 min-w-0">
                                      {!isMe && (
                                        <div className="flex items-center space-x-1.5 mb-1 text-[10px]">
                                          <span className="font-bold">{comment.senderName}</span>
                                          <span className="text-slate-400">@{comment.senderUsername}</span>
                                        </div>
                                      )}

                                      <div
                                        className={`p-2.5 rounded-2xl text-xs leading-relaxed ${
                                          isMe
                                            ? 'bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end text-wachy-on-accent rounded-tr-xs'
                                            : themeMode === 'light'
                                            ? 'bg-slate-100 text-slate-800 border border-slate-200 rounded-tl-xs'
                                            : 'bg-[#18182A] text-slate-200 border border-[#26263C] rounded-tl-xs'
                                        }`}
                                      >
                                        {comment.content}
                                      </div>

                                      {/* Comment Action Bar */}
                                      <div className="flex items-center justify-between gap-1 mt-1 px-1">
                                        <span className="text-slate-400 text-[9px]">{comment.timestamp}</span>

                                        <div className="flex items-center space-x-1">
                                          <button
                                            onClick={() =>
                                              setActiveReactionPickerCommentId(
                                                activeReactionPickerCommentId === comment.id ? null : comment.id
                                              )
                                            }
                                            className={`w-5 h-5 rounded-full flex items-center justify-center text-[9px] ${
                                              comment.userReaction ? 'text-wachy-accent-active' : 'text-slate-400 hover:text-slate-200'
                                            }`}
                                          >
                                            <Heart className={`w-3 h-3 ${comment.userReaction ? 'fill-wachy-accent-active' : ''}`} />
                                          </button>

                                          {!isMe && (
                                            <div className="relative">
                                              <button
                                                onClick={() =>
                                                  setOpenCommentMenuId(
                                                    openCommentMenuId === comment.id ? null : comment.id
                                                  )
                                                }
                                                className="w-5 h-5 rounded-full flex items-center justify-center text-slate-400 hover:text-slate-200"
                                              >
                                                <MoreVertical className="w-3 h-3" />
                                              </button>

                                              {openCommentMenuId === comment.id && (
                                                <div className={`absolute right-0 bottom-6 w-36 rounded-xl border shadow-xl z-50 py-1 text-xs ${
                                                  themeMode === 'light' ? 'bg-white border-slate-200 text-slate-800' : 'bg-[#1C1C30] border-[#2E2E48] text-slate-200'
                                                }`}>
                                                  <button
                                                    onClick={() => {
                                                      setOpenCommentMenuId(null);
                                                      setSelectedProfileUser({
                                                        userId: comment.senderId,
                                                        displayName: comment.senderName,
                                                        username: comment.senderUsername,
                                                        bio: 'Wachy Cinema enthusiast & commenter.',
                                                        isOnline: comment.isOnline
                                                      });
                                                    }}
                                                    className="w-full px-3 py-1.5 text-left hover:bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end/10 flex items-center space-x-2"
                                                  >
                                                    <User className="w-3.5 h-3.5 text-[#00CEC9]" />
                                                    <span>View Profile</span>
                                                  </button>
                                                  <button
                                                    onClick={() => {
                                                      setOpenCommentMenuId(null);
                                                      handleMuteUser(comment.senderId, comment.senderName, comment.senderUsername);
                                                    }}
                                                    className="w-full px-3 py-1.5 text-left hover:bg-rose-500/10 text-rose-400 flex items-center space-x-2"
                                                  >
                                                    <UserX className="w-3.5 h-3.5" />
                                                    <span>Mute User</span>
                                                  </button>
                                                  <button
                                                    onClick={() => {
                                                      setOpenCommentMenuId(null);
                                                      setActiveReportTarget({
                                                        targetId: comment.id,
                                                        authorName: comment.senderName,
                                                        authorUsername: comment.senderUsername,
                                                        contentSnippet: comment.content
                                                      });
                                                    }}
                                                    className="w-full px-3 py-1.5 text-left hover:bg-rose-500/10 text-slate-300 hover:text-rose-400 flex items-center space-x-2"
                                                  >
                                                    <Flag className="w-3.5 h-3.5" />
                                                    <span>Report</span>
                                                  </button>
                                                </div>
                                              )}
                                            </div>
                                          )}
                                        </div>
                                      </div>

                                      {/* Comment Emoji Reaction Picker (9 Emojis) */}
                                      {activeReactionPickerCommentId === comment.id && activeCommentMessageId && (
                                        <div className={`mt-1.5 p-1 rounded-full border shadow-lg flex items-center space-x-1 ${
                                          themeMode === 'light' ? 'bg-white border-slate-200' : 'bg-[#1C1C30] border-[#2E2E48]'
                                        }`}>
                                          {ALLOWED_EMOJIS.map((emoji) => (
                                            <button
                                              key={emoji}
                                              onClick={() => handleToggleCommentReaction(activeCommentMessageId, comment.id, emoji)}
                                              className={`w-6 h-6 rounded-full flex items-center justify-center text-xs ${
                                                comment.userReaction === emoji ? 'bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end/30' : 'hover:bg-white/10'
                                              }`}
                                            >
                                              {emoji}
                                            </button>
                                          ))}
                                        </div>
                                      )}

                                      {/* Comment Reaction Badges */}
                                      {Object.keys(comment.reactions).length > 0 && activeCommentMessageId && (
                                        <div className="flex flex-wrap items-center gap-1 mt-1">
                                          {Object.entries(comment.reactions).map(([emoji, count]) => (
                                            <button
                                              key={emoji}
                                              onClick={() => handleToggleCommentReaction(activeCommentMessageId, comment.id, emoji)}
                                              className={`px-1.5 py-0.5 rounded-full text-[9px] flex items-center space-x-1 border ${
                                                comment.userReaction === emoji
                                                  ? 'bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end/20 border-wachy-accent-active text-wachy-accent-active'
                                                  : 'bg-black/10 border-white/10 text-slate-400'
                                              }`}
                                            >
                                              <span>{emoji}</span>
                                              <span>{count}</span>
                                            </button>
                                          ))}
                                        </div>
                                      )}
                                    </div>
                                  </div>
                                </div>
                              );
                            });
                        })()}
                        <div ref={commentsBottomRef} />
                      </div>

                      {/* Comment Input Bar */}
                      <div className={`p-3 border-t shrink-0 ${
                        themeMode === 'light' ? 'bg-white border-slate-200' : 'bg-[#141424] border-[#222238]'
                      }`}>
                        <div className="flex items-center space-x-2">
                          <input
                            type="text"
                            value={commentInputText}
                            onChange={(e) => setCommentInputText(e.target.value)}
                            onKeyDown={(e) => {
                              if (e.key === 'Enter') handleSendComment();
                            }}
                            placeholder="Write a reply..."
                            className={`flex-1 h-10 px-3.5 rounded-xl border text-xs font-medium outline-none transition focus:ring-2 focus:ring-wachy-accent-active/50 ${
                              themeMode === 'light'
                                ? 'bg-slate-50 border-slate-200 text-slate-900 focus:bg-white placeholder:text-slate-400'
                                : 'bg-[#18182A] border-[#282840] text-white focus:bg-[#1E1E34] placeholder:text-slate-500'
                            }`}
                          />
                          <button
                            onClick={handleSendComment}
                            disabled={!commentInputText.trim()}
                            className={`w-10 h-10 rounded-xl flex items-center justify-center transition active:scale-95 ${
                              commentInputText.trim()
                                ? 'bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end hover:brightness-95 text-wachy-on-accent shadow-md'
                                : 'bg-slate-200 dark:bg-white/10 text-slate-400 cursor-not-allowed'
                            }`}
                          >
                            <Send className="w-3.5 h-3.5" />
                          </button>
                        </div>
                      </div>
                    </div>
                  )}

                  {/* ======================================================== */}
                  {/* SCREEN 11: WACHY NOTIFICATION CENTER (Shared Center) */}
                  {/* ======================================================== */}
                  {currentScreenId === 'notifications' && (
                    <WachyErrorBoundary themeMode={themeMode}>
                      <NotificationsScreenPreview
                        themeMode={themeMode}
                        onNavigateBack={() => setCurrentScreenId('home')}
                        onShowToast={showNotification}
                      />
                    </WachyErrorBoundary>
                  )}

                  {/* ======================================================== */}
                  {/* SCREEN 12: WACHY APPLICATION SETTINGS */}
                  {/* ======================================================== */}
                  {currentScreenId === 'settings' && (
                    <SettingsScreenPreview
                      themeMode={themeMode}
                      onNavigateBack={() => setCurrentScreenId('home')}
                      onNavigateProfile={() => {
                        setInspectedProfileUser(null);
                        setProfileReturnScreenId('settings');
                        setCurrentScreenId('profile');
                      }}
                      onNavigateSystemMessages={() => setCurrentScreenId('system_messages')}
                      onLogout={handleLogoutCurrentDevice}
                      onLogoutAllDevices={handleLogoutAllDevices}
                      isRevokingAllSessions={isRevokingAllSessions}
                      sessionErrorMessage={sessionErrorMessage}
                      onDismissSessionError={() => setSessionErrorMessage(null)}
                      onRequestPermission={(type) => setActivePermissionType(type)}
                      grantedPermissions={grantedPermissions}
                      showOnlineStatus={showOnlineStatus}
                      onToggleShowOnlineStatus={handleToggleShowOnlineStatus}
                      lastSeenVisible={lastSeenVisible}
                      onToggleLastSeen={handleToggleLastSeen}
                      invitationsAllowed={invitationsAllowed}
                      onToggleInvitations={handleToggleInvitations}
                      friendRequestAlertMode={friendRequestAlertMode}
                      onChangeFriendRequestAlertMode={handleChangeFriendRequestAlertMode}
                      nsfwContentEnabled={nsfwContentEnabled}
                      onToggleNsfw={handleToggleNsfw}
                      pipEnabled={pipEnabled}
                      onTogglePip={handleTogglePip}
                      selectedLanguage={selectedLanguage}
                      onSelectLanguage={handleSelectLanguage}
                      selectedAccentId={selectedAccentId}
                      onSelectAccent={handleSelectAccent}
                      onShowToast={showNotification}
                    />
                  )}

                  {/* ======================================================== */}
                  {/* SCREEN 12B: WACHY SYSTEM MESSAGES SCREEN */}
                  {/* ======================================================== */}
                  {currentScreenId === 'system_messages' && (
                    <WachyErrorBoundary themeMode={themeMode}>
                      <SystemMessagesScreen
                        themeMode={themeMode}
                        onNavigateBack={() => setCurrentScreenId('settings')}
                        onShowToast={showNotification}
                      />
                    </WachyErrorBoundary>
                  )}

                  {/* ======================================================== */}
                  {/* SCREEN 13: USER PROFILE SCREEN */}
                  {/* ======================================================== */}
                  {currentScreenId === 'profile' && (
                    <ProfileScreenPreview
                      themeMode={themeMode}
                      inspectedUser={inspectedProfileUser}
                      onNavigateBack={() => {
                        setInspectedProfileUser(null);
                        setCurrentScreenId(profileReturnScreenId);
                      }}
                      onNavigateSettings={() => {
                        setInspectedProfileUser(null);
                        setCurrentScreenId('settings');
                      }}
                      onRequestPermission={(type) => setActivePermissionType(type)}
                      showOnlineStatus={showOnlineStatus}
                      lastSeenVisible={lastSeenVisible}
                      invitationsAllowed={invitationsAllowed}
                      friendRequestAlertMode={friendRequestAlertMode}
                      nsfwContentEnabled={nsfwContentEnabled}
                      pipEnabled={pipEnabled}
                      selectedLanguage={selectedLanguage}
                      onShowToast={showNotification}
                      currentDisplayName={profileName}
                      currentUsername={profileUsername}
                    />
                  )}

                  {/* DM CONTACT PROFILE MODAL */}
                  {selectedDmProfile && (
                    <DmContactProfileModal
                      themeMode={themeMode}
                      profile={selectedDmProfile}
                      onDismiss={() => setSelectedDmProfile(null)}
                      onMessage={handleMessageDmProfile}
                      onBlock={handleBlockDmUser}
                    />
                  )}

                  {/* CONTEXTUAL PERMISSION PROMPT DIALOG */}
                  {activePermissionType && (
                    <PermissionDialogPreview
                      type={activePermissionType}
                      themeMode={themeMode}
                      onGrant={() => handleGrantPermission(activePermissionType)}
                      onDismiss={() => {
                        if (activePermissionType === 'microphone') {
                          showNotification("Microphone permission is required to speak in party rooms.");
                        }
                        setActivePermissionType(null);
                      }}
                    />
                  )}

                  {/* Toast Notification */}
                  {chatNotification && (
                    <div className="absolute top-16 inset-x-6 z-40 flex justify-center pointer-events-none">
                      <div className="px-3.5 py-1.5 rounded-full bg-slate-900/90 text-white text-xs font-semibold shadow-lg backdrop-blur-xs border border-white/10 flex items-center space-x-1.5 animate-in slide-in-from-top-2">
                        <CheckCircle2 className="w-3.5 h-3.5 text-emerald-400" />
                        <span>{chatNotification}</span>
                      </div>
                    </div>
                  )}

                  {/* GLOBAL CHAT SETTINGS MODAL (ONLY for Global Chat) */}
                  {isGlobalChatSettingsOpen && (
                    <div className="absolute inset-0 bg-black/70 backdrop-blur-xs z-50 flex flex-col justify-end p-4">
                      <div className={`rounded-3xl p-5 border shadow-2xl ${
                        themeMode === 'light' ? 'bg-white border-slate-200 text-slate-900' : 'bg-[#161628] border-[#2C2C46] text-white'
                      }`}>
                        <div className="flex items-center justify-between pb-3 border-b border-slate-200 dark:border-white/10">
                          <div>
                            <h4 className="text-sm font-bold">Global Chat Settings</h4>
                            <p className="text-[11px] text-slate-400">Preferences and muted users for Global Chat</p>
                          </div>
                          <button
                            onClick={() => setIsGlobalChatSettingsOpen(false)}
                            className="text-slate-400 hover:text-white"
                          >
                            <X className="w-4 h-4" />
                          </button>
                        </div>

                        {/* Notifications Toggle for Global Chat specifically */}
                        <div className="mt-4 p-3 rounded-2xl bg-black/5 dark:bg-white/5 flex items-center justify-between">
                          <div>
                            <div className="text-xs font-semibold">Global Chat Notifications</div>
                            <div className="text-[10px] text-slate-400">Receive alerts specifically for Global Chat mentions and events</div>
                          </div>
                          <button
                            onClick={() => {
                              const next = !globalChatNotificationsEnabled;
                              setGlobalChatNotificationsEnabled(next);
                              showNotification(next ? 'Global Chat notifications turned ON' : 'Global Chat notifications turned OFF');
                            }}
                            className={`w-11 h-6 rounded-full transition-colors relative ${
                              globalChatNotificationsEnabled ? 'bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end' : 'bg-slate-600'
                            }`}
                          >
                            <span className={`w-4 h-4 rounded-full bg-white absolute top-1 transition-transform ${
                              globalChatNotificationsEnabled ? 'right-1' : 'left-1'
                            }`} />
                          </button>
                        </div>

                        {/* Muted Users in Global Chat */}
                        <div className="mt-4">
                          <div className="text-xs font-bold mb-2">Muted Users ({mutedUsers.length})</div>
                          <div className="max-h-36 overflow-y-auto space-y-2">
                            {mutedUsers.length === 0 ? (
                              <p className="text-[11px] text-slate-400 py-3 text-center">No muted users in Global Chat.</p>
                            ) : (
                              mutedUsers.map((user) => (
                                <div
                                  key={user.userId}
                                  className="flex items-center justify-between p-2 rounded-xl bg-black/5 dark:bg-white/5"
                                >
                                  <div>
                                    <div className="text-xs font-semibold">{user.displayName}</div>
                                    <div className="text-[10px] text-slate-400">@{user.username}</div>
                                  </div>
                                  <button
                                    onClick={() => handleUnmuteUser(user.userId, user.username)}
                                    className="px-2.5 py-1 rounded-lg border border-wachy-accent-active text-wachy-accent-active dark:text-wachy-accent-light text-[11px] font-semibold hover:bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end/10"
                                  >
                                    Unmute
                                  </button>
                                </div>
                              ))
                            )}
                          </div>
                        </div>

                        <button
                          onClick={() => setIsGlobalChatSettingsOpen(false)}
                          className="mt-4 w-full h-11 rounded-xl bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end text-wachy-on-accent text-xs font-semibold"
                        >
                          Done
                        </button>
                      </div>
                    </div>
                  )}

                  {/* USER PROFILE PREVIEW MODAL */}
                  {selectedProfileUser && (
                    <div className="absolute inset-0 bg-black/70 backdrop-blur-xs z-50 flex items-center justify-center p-4">
                      <div className={`w-full max-w-xs rounded-3xl p-5 border shadow-2xl text-center ${
                        themeMode === 'light' ? 'bg-white border-slate-200 text-slate-900' : 'bg-[#161628] border-[#2C2C46] text-white'
                      }`}>
                        <div className="w-16 h-16 rounded-full bg-gradient-to-tr from-wachy-accent-active to-[#00CEC9] p-0.5 mx-auto mb-2">
                          <div className="w-full h-full rounded-full bg-[#18182C] flex items-center justify-center text-lg font-bold text-white">
                            {selectedProfileUser.displayName.charAt(0)}
                          </div>
                        </div>
                        <h4 className="text-sm font-bold">{selectedProfileUser.displayName}</h4>
                        <p className="text-xs text-[#00CEC9]">@{selectedProfileUser.username}</p>
                        <p className="text-xs text-slate-400 mt-2 leading-relaxed">{selectedProfileUser.bio}</p>

                        <div className="mt-3 flex items-center justify-center space-x-2 text-[11px]">
                          <span className={`w-2 h-2 rounded-full ${selectedProfileUser.isOnline ? 'bg-emerald-500' : 'bg-slate-500'}`} />
                          <span className="text-slate-400">{selectedProfileUser.isOnline ? 'Online now' : 'Offline'}</span>
                        </div>

                        <div className="mt-4 flex items-center space-x-2">
                          <button
                            onClick={() => {
                              handleMuteUser(
                                selectedProfileUser.userId,
                                selectedProfileUser.displayName,
                                selectedProfileUser.username
                              );
                              setSelectedProfileUser(null);
                            }}
                            className="flex-1 h-9 rounded-xl border border-rose-500/40 text-rose-400 text-xs font-semibold hover:bg-rose-500/10"
                          >
                            Mute User
                          </button>
                          <button
                            onClick={() => {
                              const userToReport = selectedProfileUser;
                              setSelectedProfileUser(null);
                              setActiveReportTarget({
                                targetId: userToReport.userId,
                                authorName: userToReport.displayName,
                                authorUsername: userToReport.username,
                                contentSnippet: `User Profile @${userToReport.username}`
                              });
                            }}
                            className="flex-1 h-9 rounded-xl border border-slate-200 dark:border-white/10 text-slate-300 text-xs font-semibold hover:bg-white/5"
                          >
                            Report
                          </button>
                        </div>

                        <button
                          onClick={() => setSelectedProfileUser(null)}
                          className="mt-2 w-full h-9 rounded-xl text-xs text-slate-400 hover:text-white"
                        >
                          Close
                        </button>
                      </div>
                    </div>
                  )}

                  {/* REPORT CONFIRMATION MODAL */}
                  {activeReportTarget && (
                    <div className="absolute inset-0 bg-black/70 backdrop-blur-xs z-50 flex items-center justify-center p-4">
                      <div className={`w-full max-w-xs rounded-3xl p-5 border shadow-2xl ${
                        themeMode === 'light' ? 'bg-white border-slate-200 text-slate-900' : 'bg-[#161628] border-[#2C2C46] text-white'
                      }`}>
                        <div className="flex items-center justify-between pb-3 border-b border-slate-200 dark:border-white/10">
                          <div className="flex items-center space-x-2">
                            <ShieldAlert className="w-4 h-4 text-amber-400" />
                            <h4 className="text-xs font-bold">Report Content</h4>
                          </div>
                          <button
                            onClick={() => setActiveReportTarget(null)}
                            className="text-slate-400 hover:text-white"
                          >
                            <X className="w-4 h-4" />
                          </button>
                        </div>

                        <p className="text-xs text-slate-400 mt-3">
                          Are you sure you want to report content from <strong>@{activeReportTarget.authorUsername}</strong>?
                        </p>

                        <div className="mt-2 p-2 rounded-xl bg-black/10 dark:bg-white/5 text-xs text-slate-300 italic max-h-20 overflow-y-auto">
                          "{activeReportTarget.contentSnippet}"
                        </div>

                        <div className="mt-4 flex items-center space-x-2">
                          <button
                            onClick={() => setActiveReportTarget(null)}
                            className="flex-1 h-10 rounded-xl border border-slate-200 dark:border-white/10 text-xs font-semibold text-slate-400 hover:bg-black/5"
                          >
                            Cancel
                          </button>
                          <button
                            onClick={handleSubmitReport}
                            className="flex-1 h-10 rounded-xl bg-rose-500 hover:bg-rose-600 text-white text-xs font-semibold shadow-md shadow-rose-500/20"
                          >
                            Submit Report
                          </button>
                        </div>
                      </div>
                    </div>
                  )}
                </div>
              </div>
            </div>
          </div>
        )}

        {/* Architecture Tab */}
        {activeTab === 'architecture' && (
          <div className="space-y-6">
            <div className="bg-[#0E0E1B] border border-[#202035] rounded-2xl p-6 shadow-xl">
              <h2 className="text-lg font-bold text-white mb-2 flex items-center space-x-2">
                <Layers className="w-5 h-5 text-wachy-accent-active" />
                <span>Wachy New User Onboarding & Auth Architecture</span>
              </h2>
              <p className="text-sm text-slate-400 leading-relaxed mb-6">
                Wachy orchestrates new user account creation and existing user login flows with distinct, server-authoritative branching. Following OTP verification, new users first complete their Profile Information (Name, DOB, Gender), then accept the Terms of Service & Privacy Policy before entering Home.
              </p>

              <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-5 gap-4">
                <div className="bg-[#141424] border border-[#232338] p-4 rounded-xl">
                  <div className="text-xs font-bold text-wachy-accent-light uppercase mb-1">1. Login Entry</div>
                  <h3 className="text-sm font-semibold text-white mb-2">Passwordless Auth</h3>
                  <p className="text-xs text-slate-400">
                    Google, Facebook, Phone + OTP, and Email + OTP with zero terms footer friction.
                  </p>
                </div>

                <div className="bg-[#141424] border border-[#232338] p-4 rounded-xl">
                  <div className="text-xs font-bold text-wachy-accent-light uppercase mb-1">2. OTP Verify</div>
                  <h3 className="text-sm font-semibold text-white mb-2">Length-Agnostic OTP</h3>
                  <p className="text-xs text-slate-400">
                    Unified single input field verifying phone or email code. Triggers backend user check.
                  </p>
                </div>

                <div className="bg-[#141424] border border-[#232338] p-4 rounded-xl">
                  <div className="text-xs font-bold text-wachy-accent-light uppercase mb-1">3. Profile Info</div>
                  <h3 className="text-sm font-semibold text-white mb-2">Profile Details</h3>
                  <p className="text-xs text-slate-400">
                    Collects Name, Date of Birth (non-future calendar), and Gender (3 icon-based cards).
                  </p>
                </div>

                <div className="bg-[#141424] border border-[#232338] p-4 rounded-xl">
                  <div className="text-xs font-bold text-wachy-accent-light uppercase mb-1">4. Welcome Consent</div>
                  <h3 className="text-sm font-semibold text-white mb-2">Terms & Privacy</h3>
                  <p className="text-xs text-slate-400">
                    "Your account is ready." screen with community responsibility guidelines & Terms acceptance.
                  </p>
                </div>

                <div className="bg-[#141424] border border-[#232338] p-4 rounded-xl">
                  <div className="text-xs font-bold text-wachy-accent-light uppercase mb-1">5. Global Chat</div>
                  <h3 className="text-sm font-semibold text-white mb-2">Cinema Lounge</h3>
                  <p className="text-xs text-slate-400">
                    Existing users land directly after OTP. New users land after completing profile and terms consent.
                  </p>
                </div>
              </div>
            </div>
          </div>
        )}

        {/* Code Tab */}
        {activeTab === 'code' && (
          <div className="grid grid-cols-1 lg:grid-cols-12 gap-6 items-start">
            <div className="lg:col-span-4 bg-[#0E0E1B] border border-[#202035] rounded-2xl p-4 shadow-xl space-y-2">
              <div className="text-xs font-bold text-slate-400 uppercase tracking-wider mb-2 px-2">Kotlin Source Files</div>
              {Object.keys(KOTLIN_CODE_SAMPLES).map((fileName) => {
                const isCurrent = fileName === activeCodeFile;
                return (
                  <button
                    key={fileName}
                    onClick={() => setActiveCodeFile(fileName)}
                    className={`w-full p-3 rounded-xl flex items-center justify-between text-left transition ${
                      isCurrent
                        ? 'bg-gradient-to-r from-wachy-accent-start via-wachy-accent-middle to-wachy-accent-end/20 border border-wachy-accent-active text-white shadow-md'
                        : 'bg-[#141424] border border-[#1E1E30] hover:bg-[#1A1A2E] text-slate-300'
                    }`}
                  >
                    <div className="flex items-center space-x-2.5">
                      <Code2 className={`w-4 h-4 ${isCurrent ? 'text-wachy-accent-light' : 'text-slate-400'}`} />
                      <span className="text-xs font-mono font-semibold">{fileName}</span>
                    </div>
                    {isCurrent && <div className="w-1.5 h-1.5 rounded-full bg-[#00CEC9]" />}
                  </button>
                );
              })}
            </div>

            <div className="lg:col-span-8 bg-[#0E0E1B] border border-[#202035] rounded-2xl overflow-hidden shadow-xl">
              <div className="border-b border-[#202035] bg-[#121222] px-4 py-3 flex items-center justify-between">
                <div>
                  <div className="text-xs font-mono font-bold text-white">{KOTLIN_CODE_SAMPLES[activeCodeFile].path}</div>
                  <p className="text-[11px] text-slate-400 mt-0.5">{KOTLIN_CODE_SAMPLES[activeCodeFile].description}</p>
                </div>
                <button
                  onClick={() => copyCode(KOTLIN_CODE_SAMPLES[activeCodeFile].content)}
                  className="px-3 py-1.5 rounded-lg bg-[#1C1C30] hover:bg-[#252542] text-xs font-medium text-slate-300 flex items-center space-x-1.5 transition"
                >
                  {copiedCode ? <Check className="w-3.5 h-3.5 text-emerald-400" /> : <Copy className="w-3.5 h-3.5" />}
                  <span>{copiedCode ? 'Copied' : 'Copy'}</span>
                </button>
              </div>

              <pre className="p-4 text-xs font-mono overflow-x-auto text-slate-300 leading-relaxed max-h-[580px] custom-scrollbar">
                <code>{KOTLIN_CODE_SAMPLES[activeCodeFile].content}</code>
              </pre>
            </div>
          </div>
        )}
      </main>
    </div>
  );
}
