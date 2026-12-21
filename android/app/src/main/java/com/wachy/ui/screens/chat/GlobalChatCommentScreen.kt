package com.wachy.ui.screens.chat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.wachy.ui.components.WachyAvatar
import com.wachy.ui.components.WachySubtleToastHost
import com.wachy.ui.theme.Dimens
import com.wachy.ui.theme.PillShape
import com.wachy.ui.theme.WachyError
import com.wachy.ui.theme.WachySecondary
import com.wachy.viewmodel.ALLOWED_GLOBAL_CHAT_EMOJIS
import com.wachy.viewmodel.GlobalChatComment
import com.wachy.viewmodel.GlobalChatMessage
import com.wachy.viewmodel.GlobalChatViewModel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GlobalChatCommentScreen(
    messageId: String,
    onNavigateBack: () -> Unit,
    viewModel: GlobalChatViewModel
) {
    val uiState by viewModel.uiState.collectAsState()
    val coroutineScope = rememberCoroutineScope()
    val listState = rememberLazyListState()
    val snackbarHostState = remember { SnackbarHostState() }

    val originalMessage = uiState.activeCommentMessage

    // Ensure active message id is set
    LaunchedEffect(messageId) {
        viewModel.setActiveCommentMessageId(messageId)
    }

    // Scroll to bottom when comments count increases
    LaunchedEffect(uiState.activeComments.size) {
        if (uiState.activeComments.isNotEmpty()) {
            listState.animateScrollToItem(uiState.activeComments.size - 1)
        }
    }

    // Report success snackbar
    LaunchedEffect(uiState.reportSuccess) {
        if (uiState.reportSuccess) {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar("Report submitted. Thank you for keeping Wachy safe.")
            viewModel.dismissReport()
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "Comments",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = if (originalMessage != null) "Replying to @${originalMessage.senderUsername}" else "Thread",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                    navigationIconContentColor = MaterialTheme.colorScheme.onBackground
                )
            )
        },
        bottomBar = {
            CommentInputSection(
                inputText = uiState.commentInputText,
                onInputTextChanged = { viewModel.onCommentInputTextChanged(it) },
                onSendComment = { viewModel.sendComment(messageId) }
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            if (originalMessage == null) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Message not found or removed.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            } else {
                // Header Original Message Box
                OriginalMessageHeaderCard(
                    message = originalMessage,
                    onAddReaction = { emoji -> viewModel.addReaction(originalMessage.id, emoji) },
                    onViewProfile = {
                        viewModel.selectProfileUser(
                            userId = originalMessage.senderId,
                            displayName = originalMessage.senderName,
                            username = originalMessage.senderUsername,
                            isOnline = originalMessage.isOnline
                        )
                    },
                    onMuteUser = {
                        viewModel.muteUser(
                            userId = originalMessage.senderId,
                            displayName = originalMessage.senderName,
                            username = originalMessage.senderUsername
                        )
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar("Muted @${originalMessage.senderUsername}")
                        }
                    },
                    onReport = {
                        viewModel.initiateReport(
                            targetId = originalMessage.id,
                            authorName = originalMessage.senderName,
                            authorUsername = originalMessage.senderUsername,
                            contentSnippet = originalMessage.content
                        )
                    }
                )

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.5f),
                    thickness = 1.dp
                )

                // Comments LazyColumn
                val comments = uiState.activeComments
                if (comments.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "No comments yet. Be the first to reply!",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = MaterialTheme.typography.bodyMedium
                        )
                    }
                } else {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(
                            start = Dimens.spacingMd,
                            end = Dimens.spacingMd,
                            top = Dimens.spacingMd,
                            bottom = Dimens.spacingMd
                        ),
                        verticalArrangement = Arrangement.spacedBy(Dimens.spacingMd),
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    ) {
                        items(comments, key = { it.id }) { comment ->
                            CommentItemRow(
                                comment = comment,
                                onAddReaction = { emoji ->
                                    viewModel.addCommentReaction(messageId, comment.id, emoji)
                                },
                                onViewProfile = {
                                    viewModel.selectProfileUser(
                                        userId = comment.senderId,
                                        displayName = comment.senderName,
                                        username = comment.senderUsername,
                                        isOnline = comment.isOnline
                                    )
                                },
                                onMuteUser = {
                                    viewModel.muteUser(
                                        userId = comment.senderId,
                                        displayName = comment.senderName,
                                        username = comment.senderUsername
                                    )
                                    coroutineScope.launch {
                                        snackbarHostState.showSnackbar("Muted @${comment.senderUsername}")
                                    }
                                },
                                onReport = {
                                    viewModel.initiateReport(
                                        targetId = comment.id,
                                        authorName = comment.senderName,
                                        authorUsername = comment.senderUsername,
                                        contentSnippet = comment.content
                                    )
                                }
                            )
                        }
                    }
                }
            }
        }

        // User Profile Summary Dialog
        uiState.selectedProfileUser?.let { profile ->
            UserProfileDialog(
                profile = profile,
                onDismiss = { viewModel.dismissProfileUser() },
                onMute = {
                    viewModel.muteUser(
                        userId = profile.userId,
                        displayName = profile.displayName,
                        username = profile.username
                    )
                    coroutineScope.launch {
                        snackbarHostState.showSnackbar("Muted @${profile.username}")
                    }
                },
                onReport = {
                    viewModel.dismissProfileUser()
                    viewModel.initiateReport(
                        targetId = profile.userId,
                        authorName = profile.displayName,
                        authorUsername = profile.username,
                        contentSnippet = "User Profile: @${profile.username}"
                    )
                }
            )
        }

        // Report Dialog
        uiState.reportTarget?.let { reportData ->
            ReportConfirmationDialog(
                reportData = reportData,
                onDismiss = { viewModel.dismissReport() },
                onSubmit = { viewModel.submitReport() }
            )
        }
    }
    WachySubtleToastHost(
        hostState = snackbarHostState,
        modifier = Modifier.align(Alignment.TopCenter)
    )
    }
}

@Composable
fun OriginalMessageHeaderCard(
    message: GlobalChatMessage,
    onAddReaction: (String) -> Unit,
    onViewProfile: () -> Unit,
    onMuteUser: () -> Unit,
    onReport: () -> Unit
) {
    var showEmojiBar by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }

    val formattedTime = remember(message.timestamp) {
        val sdf = SimpleDateFormat("h:mm a", Locale.getDefault())
        sdf.format(Date(message.timestamp))
    }

    Surface(
        color = MaterialTheme.colorScheme.surface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(Dimens.spacingMd)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.clickable { onViewProfile() }
                ) {
                    WachyAvatar(
                        name = message.senderName,
                        size = 40.dp,
                        isOnline = message.isOnline
                    )
                    Spacer(modifier = Modifier.width(Dimens.spacingSm))
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = message.senderName,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (message.isSelf) {
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "(You)",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                        Text(
                            text = "@${message.senderUsername} • $formattedTime",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                if (!message.isSelf) {
                    Box {
                        IconButton(onClick = { showMenu = true }) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "Message options",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false },
                            modifier = Modifier.background(MaterialTheme.colorScheme.surface)
                        ) {
                            DropdownMenuItem(
                                text = { Text("View Profile", color = MaterialTheme.colorScheme.onSurface) },
                                leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = WachySecondary) },
                                onClick = {
                                    showMenu = false
                                    onViewProfile()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Mute User", color = WachyError) },
                                leadingIcon = { Icon(Icons.Default.Block, contentDescription = null, tint = WachyError) },
                                onClick = {
                                    showMenu = false
                                    onMuteUser()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Report", color = MaterialTheme.colorScheme.onSurface) },
                                leadingIcon = { Icon(Icons.Default.Flag, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
                                onClick = {
                                    showMenu = false
                                    onReport()
                                }
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = message.content,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                lineHeight = 22.sp
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Action row: React trigger
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    // Reaction Picker Trigger
                    IconButton(
                        onClick = { showEmojiBar = !showEmojiBar },
                        modifier = Modifier.size(30.dp)
                    ) {
                        Icon(
                            imageVector = if (message.userReaction != null) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "React",
                            tint = if (message.userReaction != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    // Existing reaction chips
                    message.reactions.forEach { (emoji, count) ->
                        val isUserReacted = message.userReaction == emoji
                        Surface(
                            shape = PillShape,
                            color = if (isUserReacted) MaterialTheme.colorScheme.primary.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                            border = androidx.compose.foundation.BorderStroke(
                                width = 1.dp,
                                color = if (isUserReacted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier.clickable { onAddReaction(emoji) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Text(text = emoji, fontSize = 12.sp)
                                Text(
                                    text = "$count",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isUserReacted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // Floating Emoji Bar with EXACTLY 9 Emojis
            AnimatedVisibility(
                visible = showEmojiBar,
                enter = fadeIn() + slideInVertically(),
                exit = fadeOut() + slideOutVertically()
            ) {
                Surface(
                    shape = PillShape,
                    color = MaterialTheme.colorScheme.surface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.padding(top = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ALLOWED_GLOBAL_CHAT_EMOJIS.forEach { emoji ->
                            val isSelected = message.userReaction == emoji
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.3f) else Color.Transparent
                                    )
                                    .clickable {
                                        onAddReaction(emoji)
                                        showEmojiBar = false
                                    }
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                            ) {
                                Text(text = emoji, fontSize = 18.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CommentItemRow(
    comment: GlobalChatComment,
    onAddReaction: (String) -> Unit,
    onViewProfile: () -> Unit,
    onMuteUser: () -> Unit,
    onReport: () -> Unit
) {
    var showEmojiBar by remember { mutableStateOf(false) }
    var showMenu by remember { mutableStateOf(false) }

    val formattedTime = remember(comment.timestamp) {
        val sdf = SimpleDateFormat("h:mm a", Locale.getDefault())
        sdf.format(Date(comment.timestamp))
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (comment.isSelf) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Top
    ) {
        if (!comment.isSelf) {
            WachyAvatar(
                name = comment.senderName,
                size = 32.dp,
                isOnline = comment.isOnline,
                modifier = Modifier
                    .padding(end = Dimens.spacingSm, top = 2.dp)
                    .clickable { onViewProfile() }
            )
        }

        Column(
            horizontalAlignment = if (comment.isSelf) Alignment.End else Alignment.Start,
            modifier = Modifier.widthIn(max = 280.dp)
        ) {
            if (!comment.isSelf) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(start = 4.dp, bottom = 2.dp)
                ) {
                    Text(
                        text = comment.senderName,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = "@${comment.senderUsername}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Comment bubble
            Surface(
                shape = RoundedCornerShape(
                    topStart = 14.dp,
                    topEnd = 14.dp,
                    bottomStart = if (comment.isSelf) 14.dp else 4.dp,
                    bottomEnd = if (comment.isSelf) 4.dp else 14.dp
                ),
                color = if (comment.isSelf) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant,
                border = androidx.compose.foundation.BorderStroke(
                    width = 1.dp,
                    color = if (comment.isSelf) MaterialTheme.colorScheme.primary.copy(alpha = 0.3f) else MaterialTheme.colorScheme.outline
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                    Text(
                        text = comment.content,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (comment.isSelf) Color.White else MaterialTheme.colorScheme.onSurface,
                        lineHeight = 18.sp
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = formattedTime,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (comment.isSelf) Color.White.copy(alpha = 0.7f) else MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 9.sp
                        )

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            // Reaction trigger
                            IconButton(
                                onClick = { showEmojiBar = !showEmojiBar },
                                modifier = Modifier.size(22.dp)
                            ) {
                                Icon(
                                    imageVector = if (comment.userReaction != null) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                    contentDescription = "React",
                                    tint = if (comment.userReaction != null) {
                                        if (comment.isSelf) Color.White else MaterialTheme.colorScheme.primary
                                    } else {
                                        if (comment.isSelf) Color.White.copy(alpha = 0.7f) else MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier.size(13.dp)
                                )
                            }

                            if (!comment.isSelf) {
                                // Three dot menu
                                Box {
                                    IconButton(
                                        onClick = { showMenu = true },
                                        modifier = Modifier.size(22.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.MoreVert,
                                            contentDescription = "Options",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(13.dp)
                                        )
                                    }

                                    DropdownMenu(
                                        expanded = showMenu,
                                        onDismissRequest = { showMenu = false },
                                        modifier = Modifier.background(MaterialTheme.colorScheme.surface)
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text("View Profile", color = MaterialTheme.colorScheme.onSurface) },
                                            leadingIcon = { Icon(Icons.Default.Person, contentDescription = null, tint = WachySecondary) },
                                            onClick = {
                                                showMenu = false
                                                onViewProfile()
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Mute User", color = WachyError) },
                                            leadingIcon = { Icon(Icons.Default.Block, contentDescription = null, tint = WachyError) },
                                            onClick = {
                                                showMenu = false
                                                onMuteUser()
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = { Text("Report", color = MaterialTheme.colorScheme.onSurface) },
                                            leadingIcon = { Icon(Icons.Default.Flag, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
                                            onClick = {
                                                showMenu = false
                                                onReport()
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Emoji Reaction Bar (9 emojis)
            AnimatedVisibility(
                visible = showEmojiBar,
                enter = fadeIn() + slideInVertically(),
                exit = fadeOut() + slideOutVertically()
            ) {
                Surface(
                    shape = PillShape,
                    color = MaterialTheme.colorScheme.surface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ALLOWED_GLOBAL_CHAT_EMOJIS.forEach { emoji ->
                            val isSelected = comment.userReaction == emoji
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.3f) else Color.Transparent
                                    )
                                    .clickable {
                                        onAddReaction(emoji)
                                        showEmojiBar = false
                                    }
                                    .padding(horizontal = 4.dp, vertical = 2.dp)
                            ) {
                                Text(text = emoji, fontSize = 14.sp)
                            }
                        }
                    }
                }
            }

            // Comment reactions badges
            if (comment.reactions.isNotEmpty()) {
                Row(
                    modifier = Modifier.padding(top = 3.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    comment.reactions.forEach { (emoji, count) ->
                        val isUserReacted = comment.userReaction == emoji
                        Surface(
                            shape = PillShape,
                            color = if (isUserReacted) MaterialTheme.colorScheme.primary.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surfaceVariant,
                            border = androidx.compose.foundation.BorderStroke(
                                width = 1.dp,
                                color = if (isUserReacted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier.clickable { onAddReaction(emoji) }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(text = emoji, fontSize = 10.sp)
                                Text(
                                    text = "$count",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isUserReacted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }

        if (comment.isSelf) {
            WachyAvatar(
                name = "You",
                size = 32.dp,
                isOnline = true,
                modifier = Modifier.padding(start = Dimens.spacingSm, top = 2.dp)
            )
        }
    }
}

@Composable
fun CommentInputSection(
    inputText: String,
    onInputTextChanged: (String) -> Unit,
    onSendComment: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surface,
        border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .imePadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = inputText,
                onValueChange = onInputTextChanged,
                placeholder = {
                    Text(
                        text = "Add a comment...",
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        style = MaterialTheme.typography.bodyMedium
                    )
                },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(24.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                    cursorColor = MaterialTheme.colorScheme.primary,
                    focusedTextColor = MaterialTheme.colorScheme.onSurface,
                    unfocusedTextColor = MaterialTheme.colorScheme.onSurface
                ),
                maxLines = 3,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                keyboardActions = KeyboardActions(onSend = { onSendComment() })
            )

            Spacer(modifier = Modifier.width(8.dp))

            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(
                        brush = if (inputText.isNotBlank()) {
                            Brush.linearGradient(listOf(MaterialTheme.colorScheme.primary, WachySecondary))
                        } else {
                            Brush.linearGradient(listOf(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.colorScheme.surfaceVariant))
                        }
                    )
                    .clickable(enabled = inputText.isNotBlank()) { onSendComment() },
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Send",
                    tint = if (inputText.isNotBlank()) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
