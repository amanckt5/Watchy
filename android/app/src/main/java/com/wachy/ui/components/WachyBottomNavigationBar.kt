package com.wachy.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wachy.navigation.Screen
import com.wachy.ui.theme.wachyAccentGradientEnd

/**
 * Wachy Floating Translucent Bottom Navigation Bar
 * - Equal 5-slot layout: [ Home ] [ Chats ] [ + ] [ Global Chat ] [ Recent People ]
 * - Central '+' Create Room button locked to the exact horizontal center
 * - Exclusive Wachy custom Canvas vector icons with distinct selected/unselected states
 * - Respects Android system navigation & gesture insets
 */
@Composable
fun WachyBottomNavigationBar(
    currentRoute: String,
    onNavigateToRoute: (String) -> Unit,
    onCreateParty: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val glassBgColor = if (isDark) {
        Color(0xFF12121E).copy(alpha = 0.76f)
    } else {
        Color(0xFFFFFFFF).copy(alpha = 0.68f)
    }
    val glassBorderColor = if (isDark) {
        Color.White.copy(alpha = 0.12f)
    } else {
        Color.White.copy(alpha = 0.60f)
    }
    val glassShadowColor = if (isDark) {
        Color.Black.copy(alpha = 0.45f)
    } else {
        Color(0xFF1F2687).copy(alpha = 0.08f)
    }
    val activeTint = MaterialTheme.colorScheme.primary
    val inactiveTint = if (isDark) {
        Color(0xFF94A3B8)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.72f)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = glassBgColor,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            border = BorderStroke(1.dp, glassBorderColor),
            modifier = Modifier
                .fillMaxWidth()
                .height(66.dp)
                .graphicsLayer()
                .shadow(
                    elevation = 12.dp,
                    shape = RoundedCornerShape(28.dp),
                    spotColor = glassShadowColor,
                    ambientColor = glassShadowColor
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 1. Home
                BottomNavTabSlot(
                    label = "Home",
                    isSelected = currentRoute == Screen.Home.route,
                    activeTint = activeTint,
                    inactiveTint = inactiveTint,
                    onClick = { onNavigateToRoute(Screen.Home.route) },
                    modifier = Modifier.weight(1f)
                ) { selected, tint ->
                    WachyHomeNavIcon(selected = selected, tint = tint)
                }

                // 2. Chats (DM)
                BottomNavTabSlot(
                    label = "Chats",
                    isSelected = currentRoute == Screen.Chat.route,
                    activeTint = activeTint,
                    inactiveTint = inactiveTint,
                    onClick = { onNavigateToRoute(Screen.Chat.route) },
                    modifier = Modifier.weight(1f)
                ) { selected, tint ->
                    WachyChatsNavIcon(selected = selected, tint = tint)
                }

                // 3. Central '+' Independent Create Room Action (Exact Horizontal Center)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.Center
                ) {
                    val squircleShape = RoundedCornerShape(16.dp)
                    val accentPrimary = MaterialTheme.colorScheme.primary
                    val accentEnd = wachyAccentGradientEnd()
                    val onAccent = MaterialTheme.colorScheme.onPrimary
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .shadow(
                                elevation = 5.dp,
                                shape = squircleShape,
                                spotColor = accentPrimary.copy(alpha = 0.35f),
                                ambientColor = accentPrimary.copy(alpha = 0.25f)
                            )
                            .clip(squircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(accentPrimary, accentEnd)
                                )
                            )
                            .border(
                                width = 1.dp,
                                color = Color.White.copy(alpha = 0.24f),
                                shape = squircleShape
                            )
                            .clickable(role = Role.Button, onClick = onCreateParty),
                        contentAlignment = Alignment.Center
                    ) {
                        WachyCreateNavIcon(tint = onAccent)
                    }
                }

                // 4. Global Chat
                BottomNavTabSlot(
                    label = "Global Chat",
                    isSelected = currentRoute == Screen.GlobalChat.route,
                    activeTint = activeTint,
                    inactiveTint = inactiveTint,
                    onClick = { onNavigateToRoute(Screen.GlobalChat.route) },
                    modifier = Modifier.weight(1f)
                ) { selected, tint ->
                    WachyGlobalChatNavIcon(selected = selected, tint = tint)
                }

                // 5. Recent People
                BottomNavTabSlot(
                    label = "Recent",
                    isSelected = currentRoute == Screen.RecentPeople.route,
                    activeTint = activeTint,
                    inactiveTint = inactiveTint,
                    onClick = { onNavigateToRoute(Screen.RecentPeople.route) },
                    modifier = Modifier.weight(1f)
                ) { selected, tint ->
                    WachyRecentPeopleNavIcon(selected = selected, tint = tint)
                }
            }
        }
    }
}

@Composable
private fun BottomNavTabSlot(
    label: String,
    isSelected: Boolean,
    activeTint: Color,
    inactiveTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    iconContent: @Composable (selected: Boolean, tint: Color) -> Unit
) {
    val contentTint = if (isSelected) activeTint else inactiveTint
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = modifier
            .fillMaxHeight()
            .padding(vertical = 4.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = 2.dp)
    ) {
        iconContent(isSelected, contentTint)
        Spacer(modifier = Modifier.height(2.5.dp))
        Text(
            text = label,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = contentTint,
            fontSize = 9.5.sp,
            lineHeight = 11.sp,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(2.dp))
        Box(
            modifier = Modifier
                .width(12.dp)
                .height(2.5.dp)
                .clip(CircleShape)
                .background(if (isSelected) activeTint else Color.Transparent)
        )
    }
}
