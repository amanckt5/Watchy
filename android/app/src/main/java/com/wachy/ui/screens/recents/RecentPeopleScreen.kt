package com.wachy.ui.screens.recents

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.HowToReg
import androidx.compose.material.icons.filled.PersonAddAlt1
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wachy.data.model.ConnectionRequest
import com.wachy.data.model.RecentPersonInteraction
import com.wachy.navigation.Screen
import com.wachy.ui.components.WachyBottomNavigationBar
import com.wachy.ui.components.WachyRecentPeopleNavIcon
import com.wachy.ui.components.WachySubtleToastHost
import com.wachy.ui.theme.WachyError
import com.wachy.ui.theme.WachySuccess
import com.wachy.viewmodel.DmViewModel
import com.wachy.viewmodel.HomeViewModel

private val AVATAR_PALETTE = listOf(
    Color(0xFF6C5CE7),
    Color(0xFF00B894),
    Color(0xFF0984E3),
    Color(0xFFE17055),
    Color(0xFFD63031),
    Color(0xFF00CEC9)
)

private sealed class RecentRelationshipState {
    data object Blocked : RecentRelationshipState()
    data object Friends : RecentRelationshipState()
    data class IncomingRequest(val request: ConnectionRequest) : RecentRelationshipState()
    data object OutgoingRequested : RecentRelationshipState()
    data object NoRequest : RecentRelationshipState()
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecentPeopleScreen(
    viewModel: HomeViewModel,
    dmViewModel: DmViewModel,
    onOpenProfile: (String) -> Unit,
    onNavigateToRoute: (String) -> Unit,
    onCreateParty: () -> Unit,
    showBottomNavBar: Boolean = true
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()
    val dmUiState by dmViewModel.uiState.collectAsState()
    val recentPeople = uiState.recentPeople

    val snackbarHostState = remember { SnackbarHostState() }
    var pendingRemoveTarget by remember { mutableStateOf<RecentPersonInteraction?>(null) }
    var pendingBlockTarget by remember { mutableStateOf<RecentPersonInteraction?>(null) }

    LaunchedEffect(uiState.toastMessage) {
        uiState.toastMessage?.let { msg ->
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
            viewModel.clearToast()
        }
    }

    LaunchedEffect(dmUiState.toastMessage) {
        dmUiState.toastMessage?.let { msg ->
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(msg)
            dmViewModel.clearToast()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Column {
                            Text(
                                text = "Recent People",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "Random room interactions",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    },
                    actions = {
                        if (recentPeople.isNotEmpty()) {
                            TextButton(onClick = { viewModel.clearRecentPeople() }) {
                                Text(
                                    text = "Clear",
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                )
            },
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0)
        ) { paddingValues ->
            if (recentPeople.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues)
                        .padding(horizontal = 28.dp)
                        .padding(bottom = 96.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            WachyRecentPeopleNavIcon(
                                selected = false,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(28.dp)
                            )
                        }

                        Text(
                            text = "No recent interactions yet",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                            textAlign = TextAlign.Center
                        )

                        Text(
                            text = "People you interact with in random rooms will appear here. Simply entering a room will not add someone.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            lineHeight = 18.sp
                        )
                    }
                }
            } else {
                val navBarBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(paddingValues),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 12.dp,
                        bottom = navBarBottomInset + 104.dp
                    ),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item(key = "recent_people_summary", contentType = "summary") {
                        Text(
                            text = "${recentPeople.size} recent ${if (recentPeople.size == 1) "profile" else "profiles"} · Up to 100 saved",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
                        )
                    }

                    items(recentPeople, key = { it.userId }, contentType = { "recent_person" }) { person ->
                        val isBlocked = dmUiState.isUserBlocked(person.userId)
                        val isFriend = !isBlocked && (
                            person.userId in dmUiState.friendIds ||
                                dmUiState.conversations.any { it.participantId == person.userId && it.isFriend }
                            )
                        val incomingReq = if (!isBlocked && !isFriend) {
                            dmUiState.connectionRequests.firstOrNull { it.senderId == person.userId }
                        } else null
                        val isOutgoing = !isBlocked && !isFriend && incomingReq == null &&
                            person.userId in dmUiState.outgoingFriendRequestIds

                        val relationshipState = when {
                            isBlocked -> RecentRelationshipState.Blocked
                            isFriend -> RecentRelationshipState.Friends
                            incomingReq != null -> RecentRelationshipState.IncomingRequest(incomingReq)
                            isOutgoing -> RecentRelationshipState.OutgoingRequested
                            else -> RecentRelationshipState.NoRequest
                        }

                        RecentPersonRow(
                            person = person,
                            relationshipState = relationshipState,
                            onOpenProfile = { onOpenProfile(person.userId) },
                            onAddFriend = { dmViewModel.sendFriendRequest(person.userId, person.displayName) },
                            onAcceptRequest = { reqId -> dmViewModel.acceptConnectionRequest(reqId) },
                            onDeclineRequest = { reqId -> dmViewModel.declineConnectionRequest(reqId) },
                            onRequestRemove = { pendingRemoveTarget = person },
                            onRequestBlock = { pendingBlockTarget = person }
                        )
                    }
                }
            }
        }

        if (showBottomNavBar) {
            WachyBottomNavigationBar(
                currentRoute = Screen.RecentPeople.route,
                onNavigateToRoute = { route ->
                    if (route != Screen.RecentPeople.route) {
                        onNavigateToRoute(route)
                    }
                },
                onCreateParty = onCreateParty,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }

        WachySubtleToastHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.TopCenter)
        )
    }

    // Confirm Remove from Recent People (history-only removal)
    pendingRemoveTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingRemoveTarget = null },
            title = {
                Text("Remove from Recent People?", fontWeight = FontWeight.Bold)
            },
            text = {
                Text(
                    "Only removes ${target.displayName} from your Recent People history. Existing friendships, DMs, and friend requests will not be affected."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.removeRecentPerson(target.userId)
                        pendingRemoveTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text("Remove", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingRemoveTarget = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Explicit Block Confirmation
    pendingBlockTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingBlockTarget = null },
            title = {
                Text("Block ${target.displayName}?", fontWeight = FontWeight.Bold)
            },
            text = {
                Text(
                    "Blocking @${target.username} removes your friendship, stops direct messages, clears pending friend requests, and restricts room interactions."
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        dmViewModel.blockUser(target.userId, target.username)
                        pendingBlockTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = WachyError)
                ) {
                    Text("Block", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingBlockTarget = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun RecentPersonRow(
    person: RecentPersonInteraction,
    relationshipState: RecentRelationshipState,
    onOpenProfile: () -> Unit,
    onAddFriend: () -> Unit,
    onAcceptRequest: (String) -> Unit,
    onDeclineRequest: (String) -> Unit,
    onRequestRemove: () -> Unit,
    onRequestBlock: () -> Unit
) {
    val avatarColor = AVATAR_PALETTE[(person.userId.hashCode().let { if (it < 0) -it else it }) % AVATAR_PALETTE.size]

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.14f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Identity Row: Avatar + Name (both tap -> Profile) + Username + Last Interaction
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                listOf(avatarColor, avatarColor.copy(alpha = 0.72f))
                            )
                        )
                        .clickable(role = Role.Button, onClick = onOpenProfile),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = person.displayName.take(1).uppercase(),
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = person.displayName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.clickable(role = Role.Button, onClick = onOpenProfile)
                    )

                    Text(
                        text = "@${person.username}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    val metaText = "${person.lastInteractionText} · ${person.formattedRelativeTime()}"
                    Text(
                        text = metaText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = onOpenProfile,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.ChevronRight,
                        contentDescription = "Open ${person.displayName} profile",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.12f))

            // Independent Action Strip: Left = Relationship Action/State, Right = Remove (History-Minus) + Block (Prohibited)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    when (relationshipState) {
                        RecentRelationshipState.Blocked -> {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = WachyError.copy(alpha = 0.1f)
                            ) {
                                Text(
                                    text = "Blocked",
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = WachyError,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }

                        RecentRelationshipState.Friends -> {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = WachySuccess.copy(alpha = 0.12f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.HowToReg,
                                        contentDescription = "Friends",
                                        tint = WachySuccess,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "Friends",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = WachySuccess
                                    )
                                }
                            }
                        }

                        is RecentRelationshipState.IncomingRequest -> {
                            // Accept (Checkmark) — visually positive
                            Surface(
                                onClick = { onAcceptRequest(relationshipState.request.id) },
                                shape = RoundedCornerShape(10.dp),
                                color = WachySuccess,
                                modifier = Modifier.defaultMinSize(minHeight = 36.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Check,
                                        contentDescription = "Accept friend request",
                                        tint = Color.White,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Accept",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }

                            // Decline (X icon) — visually distinct from Remove (History-minus)
                            Surface(
                                onClick = { onDeclineRequest(relationshipState.request.id) },
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)),
                                modifier = Modifier.defaultMinSize(minHeight = 36.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Close,
                                        contentDescription = "Decline friend request",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Decline",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }

                        RecentRelationshipState.OutgoingRequested -> {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Schedule,
                                        contentDescription = "Friend request sent",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = "Requested",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }

                        RecentRelationshipState.NoRequest -> {
                            Surface(
                                onClick = onAddFriend,
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                                modifier = Modifier.defaultMinSize(minHeight = 36.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PersonAddAlt1,
                                        contentDescription = "Add Friend",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "Add Friend",
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }

                // Separate History Remove (History-with-minus) & Block (Prohibited) controls
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val removeDesc = "Remove ${person.displayName} from Recent People"
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                            .clickable(role = Role.Button, onClick = onRequestRemove)
                            .semantics { contentDescription = removeDesc },
                        contentAlignment = Alignment.Center
                    ) {
                        HistoryMinusIcon(
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    if (relationshipState !is RecentRelationshipState.Blocked) {
                        IconButton(
                            onClick = onRequestBlock,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(WachyError.copy(alpha = 0.1f))
                        ) {
                            Icon(
                                imageVector = Icons.Default.Block,
                                contentDescription = "Block ${person.displayName}",
                                tint = WachyError,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Custom dedicated History-with-Minus icon for "Remove from Recent People".
 * Visually distinct from the X icon used to decline friend requests.
 */
@Composable
private fun HistoryMinusIcon(
    tint: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val strokeWidth = w * 0.1f

        // Counter-clockwise history arc (~275 deg)
        val radius = w * 0.36f
        val center = Offset(w * 0.46f, h * 0.5f)
        drawArc(
            color = tint,
            startAngle = -55f,
            sweepAngle = 250f,
            useCenter = false,
            topLeft = Offset(center.x - radius, center.y - radius),
            size = Size(radius * 2f, radius * 2f),
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
        )

        // History rewind arrowhead on top-left
        val arrowPath = Path().apply {
            moveTo(w * 0.14f, h * 0.24f)
            lineTo(w * 0.14f, h * 0.46f)
            lineTo(w * 0.34f, h * 0.46f)
        }
        drawPath(
            path = arrowPath,
            color = tint,
            style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )

        // Clock hands inside arc
        drawLine(
            color = tint,
            start = center,
            end = Offset(center.x, center.y - radius * 0.48f),
            strokeWidth = strokeWidth * 0.9f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = tint,
            start = center,
            end = Offset(center.x + radius * 0.35f, center.y + radius * 0.22f),
            strokeWidth = strokeWidth * 0.9f,
            cap = StrokeCap.Round
        )

        // Distinct minus bar at bottom-right
        drawLine(
            color = tint,
            start = Offset(w * 0.64f, h * 0.78f),
            end = Offset(w * 0.94f, h * 0.78f),
            strokeWidth = strokeWidth * 1.15f,
            cap = StrokeCap.Round
        )
    }
}
