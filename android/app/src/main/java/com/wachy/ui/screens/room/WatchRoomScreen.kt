package com.wachy.ui.screens.room

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.wachy.ui.theme.WachyError
import com.wachy.ui.theme.WachyPrimary
import com.wachy.ui.theme.WachySuccess

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WatchRoomScreen(
    partyId: String,
    onOpenChat: () -> Unit,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current

    // Silent Join: Mic is MUTED by default on room entry.
    // Do NOT trigger system microphone permission dialog on room entry or lifecycle hooks.
    var isMicMuted by remember { mutableStateOf(true) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            isMicMuted = false
            Toast.makeText(context, "Microphone unmuted - Voice active", Toast.LENGTH_SHORT).show()
        } else {
            isMicMuted = true
            Toast.makeText(context, "Microphone permission is required to speak in party rooms.", Toast.LENGTH_LONG).show()
        }
    }

    // JIT Permission Handler attached strictly to Mic Toggle Button click listener
    val handleToggleMic = {
        if (isMicMuted) {
            val hasPermission = ContextCompat.checkSelfPermission(
                context, Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED

            if (hasPermission) {
                isMicMuted = false
                Toast.makeText(context, "Microphone unmuted - Voice active", Toast.LENGTH_SHORT).show()
            } else {
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        } else {
            isMicMuted = true
            Toast.makeText(context, "Microphone muted", Toast.LENGTH_SHORT).show()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Watch Party Room", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        Text(
                            text = if (isMicMuted) "Silent Join • Mic Muted" else "Voice Active",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isMicMuted) MaterialTheme.colorScheme.onSurfaceVariant else WachySuccess
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = onOpenChat) {
                        Icon(Icons.Default.Chat, contentDescription = "Chat Overlay")
                    }
                }
            )
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .background(MaterialTheme.colorScheme.background)
        ) {
            // Room Canvas Video Placeholder
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.Black)
                        .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(16.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Synchronized Video Stream",
                        color = Color.White.copy(alpha = 0.7f),
                        fontWeight = FontWeight.Medium,
                        fontSize = 14.sp
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Voice Chat & Mic Controls Card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f)
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isMicMuted) WachyError.copy(alpha = 0.15f) else WachySuccess.copy(alpha = 0.15f)
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isMicMuted) Icons.Default.MicOff else Icons.Default.Mic,
                                    contentDescription = if (isMicMuted) "Mic Off" else "Mic On",
                                    tint = if (isMicMuted) WachyError else WachySuccess,
                                    modifier = Modifier.size(22.dp)
                                )
                            }

                            Column {
                                Text(
                                    text = if (isMicMuted) "Microphone Muted" else "Microphone Active",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (isMicMuted) "Tap to request JIT audio permission" else "Speaking live in room",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        // Isolated Unmute / Mute Mic Button
                        Button(
                            onClick = handleToggleMic,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (isMicMuted) WachyPrimary else WachyError
                            ),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(
                                text = if (isMicMuted) "Unmute Mic" else "Mute Mic",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }
    }
}
