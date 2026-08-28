package com.watchy.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.watchy.navigation.Screen
import com.watchy.ui.theme.WatchyPrimary

/**
 * Watchy Floating Translucent Bottom Navigation Bar
 * - Main app navigation for primary Home-level destinations:
 *   [ Home ] [ Global Chat ] [ + ] [ Chat ] [ Recents ]
 * - Floating glass design: separated from left, right, and bottom edges
 * - Rounded outer corners (26.dp)
 * - Translucent glass surface with subtle border highlight
 * - Content behind the bar remains visible through the translucent glass
 * - Balanced medium height and comfortable touch targets
 * - Central prominent '+' action for creating a Watch Party room
 */
@Composable
fun WatchyBottomNavigationBar(
    currentRoute: String,
    onNavigateToRoute: (String) -> Unit,
    onCreateParty: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isDark = isSystemInDarkTheme()
    val glassBgColor = if (isDark) {
        Color(0xFF141422).copy(alpha = 0.75f)
    } else {
        Color(0xFFFFFFFF).copy(alpha = 0.75f)
    }
    val glassBorderColor = if (isDark) {
        Color.White.copy(alpha = 0.14f)
    } else {
        Color(0xFFCBD5E1).copy(alpha = 0.65f)
    }
    val glassShadowColor = if (isDark) {
        Color.Black.copy(alpha = 0.40f)
    } else {
        Color(0xFF0F172A).copy(alpha = 0.08f)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = glassBgColor,
            tonalElevation = 0.dp,
            shadowElevation = 0.dp,
            border = androidx.compose.foundation.BorderStroke(
                1.dp,
                glassBorderColor
            ),
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .shadow(
                    elevation = 12.dp,
                    shape = RoundedCornerShape(26.dp),
                    spotColor = glassShadowColor,
                    ambientColor = glassShadowColor
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceAround
            ) {
                // 1. Home
                BottomNavigationItem(
                    icon = Icons.Default.Home,
                    label = "Home",
                    isSelected = currentRoute == Screen.Home.route,
                    onClick = { onNavigateToRoute(Screen.Home.route) }
                )

                // 2. Global Chat
                BottomNavigationItem(
                    icon = Icons.Default.Forum,
                    label = "Global Chat",
                    isSelected = currentRoute == Screen.GlobalChat.route,
                    onClick = { onNavigateToRoute(Screen.GlobalChat.route) }
                )

                // 3. Central '+' Prominent Party Creation Action
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(WatchyPrimary, Color(0xFF8374F2))
                            )
                        )
                        .clickable { onCreateParty() }
                        .shadow(6.dp, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = "Create Party Room",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }

                // 4. Chat
                BottomNavigationItem(
                    icon = Icons.Default.Chat,
                    label = "Chat",
                    isSelected = currentRoute == Screen.Chat.route,
                    onClick = { onNavigateToRoute(Screen.Chat.route) }
                )

                // 5. Recents
                BottomNavigationItem(
                    icon = Icons.Default.Schedule,
                    label = "Recents",
                    isSelected = currentRoute == Screen.Recents.route,
                    onClick = { onNavigateToRoute(Screen.Recents.route) }
                )
            }
        }
    }
}

@Composable
private fun BottomNavigationItem(
    icon: ImageVector,
    label: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(horizontal = 8.dp, vertical = 6.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (isSelected) WatchyPrimary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = if (isSelected) WatchyPrimary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.65f),
            fontSize = 10.sp
        )
    }
}
