package com.watchy.ui.screens.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Sparkles
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.watchy.ui.components.WatchyButton
import com.watchy.ui.components.WatchyButtonVariant
import com.watchy.ui.theme.Dimens
import com.watchy.ui.theme.PillShape
import com.watchy.ui.theme.WatchyBackground
import com.watchy.ui.theme.WatchyOnBackground
import com.watchy.ui.theme.WatchyOnSurfaceVariant
import com.watchy.ui.theme.WatchyOutline
import com.watchy.ui.theme.WatchyOutlineVariant
import com.watchy.ui.theme.WatchyPrimary
import com.watchy.ui.theme.WatchyPrimaryLight
import com.watchy.ui.theme.WatchySecondary
import com.watchy.ui.theme.WatchySurfaceVariant
import kotlinx.coroutines.launch

/**
 * Immutable data model describing each page in the Watchy onboarding journey.
 */
data class OnboardingPage(
    val pageIndex: Int,
    val title: String,
    val highlightWord: String,
    val description: String,
    val categoryBadge: String,
    val buttonText: String
)

val ONBOARDING_PAGES = listOf(
    OnboardingPage(
        pageIndex = 0,
        title = "Watch together. Anywhere.",
        highlightWord = "Anywhere.",
        description = "Enjoy movies, anime, shows, and livestreams in real-time with your closest friends, no matter where life takes you.",
        categoryBadge = "CO-WATCHING CINEMA",
        buttonText = "Next"
    ),
    OnboardingPage(
        pageIndex = 1,
        title = "Your party. Your people.",
        highlightWord = "Your people.",
        description = "Create private watch rooms with custom invite codes. Seamlessly host, control playback, and enjoy with your inner circle.",
        categoryBadge = "PRIVATE ROOMS & HOSTING",
        buttonText = "Next"
    ),
    OnboardingPage(
        pageIndex = 2,
        title = "Stay in sync.",
        highlightWord = "in sync.",
        description = "Experience ultra-precise synchronized playback, spatial voice chat, live emoji reactions, and unforgettable shared moments.",
        categoryBadge = "REAL-TIME EXPERIENCES",
        buttonText = "Get Started"
    )
)

/**
 * Watchy Premium Onboarding Screen.
 * 3-step carousel explaining Watchy's core value proposition with custom vector Compose illustrations,
 * smooth pager navigation, back/skip actions, and responsive layout.
 */
@OptIn(ExperimentalAnimationApi::class)
@Composable
fun OnboardingScreen(
    onNavigateLogin: () -> Unit,
    onNavigateSignUp: () -> Unit = onNavigateLogin,
    modifier: Modifier = Modifier
) {
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { ONBOARDING_PAGES.size })
    val coroutineScope = rememberCoroutineScope()
    val isLastPage = pagerState.currentPage == ONBOARDING_PAGES.size - 1
    val isFirstPage = pagerState.currentPage == 0

    val scrollToNextPage: () -> Unit = {
        if (!isLastPage) {
            coroutineScope.launch {
                pagerState.animateScrollToPage(
                    page = pagerState.currentPage + 1,
                    animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing)
                )
            }
        } else {
            onNavigateLogin()
        }
    }

    val scrollToPreviousPage: () -> Unit = {
        if (!isFirstPage) {
            coroutineScope.launch {
                pagerState.animateScrollToPage(
                    page = pagerState.currentPage - 1,
                    animationSpec = tween(durationMillis = 350, easing = FastOutSlowInEasing)
                )
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(WatchyBackground)
            .systemBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = Dimens.screenPaddingHorizontal),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // 1. TOP APP BAR / NAVIGATION HEADER
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // Back Button (Only visible on Page 2 and 3)
                if (!isFirstPage) {
                    IconButton(
                        onClick = scrollToPreviousPage,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.size(48.dp))
                }

                // Brand Pill Indicator
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .background(WatchySurfaceVariant.copy(alpha = 0.6f), RoundedCornerShape(999.dp))
                        .padding(horizontal = 12.dp, vertical = 4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .background(WatchySecondary, CircleShape)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "WATCHY",
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 1.5.sp,
                            fontWeight = FontWeight.Bold,
                            fontSize = 10.sp
                        ),
                        color = Color.White
                    )
                }

                // Skip Button (Takes user directly to Login)
                TextButton(
                    onClick = onNavigateLogin,
                    modifier = Modifier.height(48.dp)
                ) {
                    Text(
                        text = "Skip",
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.SemiBold
                        ),
                        color = WatchyOnSurfaceVariant
                    )
                }
            }

            // 2. HORIZONTAL PAGER CONTENT CAROUSEL
            HorizontalPager(
                state = pagerState,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                userScrollEnabled = true
            ) { pageIndex ->
                val page = ONBOARDING_PAGES[pageIndex]
                OnboardingPageContent(
                    page = page,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // 3. BOTTOM CONTROLS (PAGER INDICATOR & ACTION BUTTON)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = Dimens.spacingXl),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Page Indicator Dots / Pills
                OnboardingPageIndicator(
                    pageCount = ONBOARDING_PAGES.size,
                    currentPage = pagerState.currentPage,
                    onDotClick = { targetIndex ->
                        coroutineScope.launch {
                            pagerState.animateScrollToPage(targetIndex)
                        }
                    }
                )

                Spacer(modifier = Modifier.height(Dimens.spacingXl))

                // Dynamic Primary Action Button
                val currentPageData = ONBOARDING_PAGES[pagerState.currentPage]
                WatchyButton(
                    onClick = scrollToNextPage,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(Dimens.buttonHeightLarge),
                    variant = if (isLastPage) WatchyButtonVariant.PRIMARY else WatchyButtonVariant.PRIMARY
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Text(
                            text = currentPageData.buttonText,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.5.sp
                            )
                        )
                        Spacer(modifier = Modifier.width(Dimens.spacingSm))
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Optional subtle sub-link on the final page
                AnimatedVisibility(visible = isLastPage) {
                    Row(
                        modifier = Modifier
                            .padding(top = Dimens.spacingMd)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = onNavigateSignUp
                            ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "New to Watchy? ",
                            style = MaterialTheme.typography.bodySmall,
                            color = WatchyOnSurfaceVariant
                        )
                        Text(
                            text = "Create an account",
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            color = WatchySecondary
                        )
                    }
                }
            }
        }
    }
}

/**
 * Single Onboarding Page item rendering custom illustration and typography.
 */
@Composable
private fun OnboardingPageContent(
    page: OnboardingPage,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier.padding(vertical = Dimens.spacingSm),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Custom Compose Vector Illustration based on page index
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(260.dp),
            contentAlignment = Alignment.Center
        ) {
            when (page.pageIndex) {
                0 -> WatchTogetherIllustration(height = 240.dp)
                1 -> PartyLobbyIllustration(height = 240.dp)
                2 -> SyncedPlaybackIllustration(height = 240.dp)
                else -> WatchTogetherIllustration(height = 240.dp)
            }
        }

        Spacer(modifier = Modifier.height(Dimens.spacingLg))

        // Category Tag Badge
        Box(
            modifier = Modifier
                .background(WatchySurfaceVariant, RoundedCornerShape(999.dp))
                .padding(horizontal = Dimens.spacingLg, vertical = Dimens.spacingXs)
        ) {
            Text(
                text = page.categoryBadge,
                style = MaterialTheme.typography.labelSmall.copy(
                    letterSpacing = 1.sp,
                    fontWeight = FontWeight.Bold,
                    fontSize = 9.sp
                ),
                color = WatchyPrimaryLight
            )
        }

        Spacer(modifier = Modifier.height(Dimens.spacingMd))

        // Headline Title
        Text(
            text = page.title,
            style = MaterialTheme.typography.headlineMedium.copy(
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.5).sp,
                lineHeight = 34.sp
            ),
            color = Color.White,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = Dimens.spacingMd)
        )

        Spacer(modifier = Modifier.height(Dimens.spacingMd))

        // Descriptive Body Copy
        Text(
            text = page.description,
            style = MaterialTheme.typography.bodyMedium.copy(
                lineHeight = 22.sp,
                fontWeight = FontWeight.Normal
            ),
            color = WatchyOnSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = Dimens.spacingLg)
        )
    }
}

/**
 * Animated Dot & Pill Page Indicator
 */
@Composable
fun OnboardingPageIndicator(
    pageCount: Int,
    currentPage: Int,
    modifier: Modifier = Modifier,
    onDotClick: ((Int) -> Unit)? = null
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(pageCount) { index ->
            val isSelected = index == currentPage
            val width by animateDpAsState(
                targetValue = if (isSelected) 28.dp else 8.dp,
                animationSpec = tween(durationMillis = 300, easing = FastOutSlowInEasing),
                label = "indicatorWidth"
            )

            Box(
                modifier = Modifier
                    .height(8.dp)
                    .width(width)
                    .clip(CircleShape)
                    .background(
                        if (isSelected) {
                            Brush.horizontalGradient(
                                colors = listOf(WatchyPrimary, WatchySecondary)
                            )
                        } else {
                            Brush.horizontalGradient(
                                colors = listOf(WatchyOutline, WatchyOutlineVariant)
                            )
                        }
                    )
                    .then(
                        if (onDotClick != null) {
                            Modifier.clickable { onDotClick(index) }
                        } else Modifier
                    )
            )
        }
    }
}
