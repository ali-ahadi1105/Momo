package com.example.ui.components

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.WavingHand
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CoFocusMember

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CoFocusRoomSheet(
    isGuestMode: Boolean,
    activeRoomCode: String?,
    members: List<CoFocusMember>,
    errorMessage: String?,
    myDisplayName: String,
    myAccessory: String,
    myRemainingMinutes: Int,
    myIsRunning: Boolean,
    onCreateRoom: () -> Unit,
    onJoinRoom: (String) -> Unit,
    onLeaveRoom: () -> Unit,
    onSendSilentWave: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var codeInput by remember { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Outlined.Groups, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                Column {
                    Text(
                        text = "Silent Co-Focus Room",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = "No chat, no noise — just quiet companionship with friends' Momos.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (activeRoomCode != null) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column {
                                Text(
                                    text = "Room code",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                Text(
                                    text = activeRoomCode,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                IconButton(
                                    onClick = onSendSilentWave,
                                    modifier = Modifier.testTag("cofocus_wave_button"),
                                ) {
                                    Icon(Icons.Outlined.WavingHand, contentDescription = "Send silent wave")
                                }
                                IconButton(
                                    onClick = {
                                        val share = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(
                                                Intent.EXTRA_TEXT,
                                                "Come co-focus quietly with me in Momo! Room code: $activeRoomCode"
                                            )
                                        }
                                        context.startActivity(Intent.createChooser(share, "Share room code"))
                                    },
                                    modifier = Modifier.testTag("cofocus_share_button"),
                                ) {
                                    Icon(Icons.Outlined.Share, contentDescription = "Share room code")
                                }
                            }
                        }

                        // Real companions sitting quietly side by side with headphones on!
                        val displayMembers = if (members.isNotEmpty()) {
                            members
                        } else {
                            listOf(
                                CoFocusMember(
                                    id = "me",
                                    displayName = myDisplayName,
                                    equippedAccessory = myAccessory,
                                    status = if (myIsRunning) "FOCUSING" else "READY",
                                    remainingMinutes = myRemainingMinutes.toLong(),
                                )
                            )
                        }
                        LazyRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
                        ) {
                            items(displayMembers, key = { it.id.ifBlank { it.displayName } }) { member ->
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    MomoDynamicAvatar(
                                        drawableRes = R.drawable.momo_cut_focus_0,
                                        accessoryRaw = member.equippedAccessory,
                                        contentDescription = "${member.displayName}'s Momo",
                                        size = 92.dp,
                                        motionState = if (member.status == "FOCUSING") MomoMotionState.FOCUS_RUNNING else MomoMotionState.FOCUSED,
                                        actionClipOverride = MomoActionClip.FOCUS,
                                        interactiveBounce = true,
                                        animateFrames = false,
                                    )
                                    Text(
                                        text = member.displayName,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Surface(
                                        shape = CircleShape,
                                        color = MaterialTheme.colorScheme.surface,
                                    ) {
                                        Text(
                                            text = if (member.status == "FOCUSING") "${member.remainingMinutes}m left" else "Ready",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                            }
                        }

                        OutlinedButton(
                            onClick = onLeaveRoom,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("cofocus_leave_button"),
                            shape = CircleShape,
                        ) {
                            Text("Leave Quiet Room")
                        }
                    }
                }
            } else if (isGuestMode) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        MomoDynamicAvatar(
                            drawableRes = R.drawable.momo_cut_focus_0,
                            accessoryRaw = myAccessory,
                            contentDescription = "Solo focus sanctuary",
                            size = 112.dp,
                            actionClipOverride = MomoActionClip.FOCUS,
                            motionState = if (myIsRunning) MomoMotionState.FOCUS_RUNNING else MomoMotionState.FOCUSED,
                            interactiveBounce = true,
                        )
                        Text(
                            text = "Solo Sanctuary",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "Sign in with Google from Home Account Settings to open a live quiet room with friends.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = codeInput,
                        onValueChange = { codeInput = it.uppercase().filter { ch -> ch.isLetterOrDigit() }.take(8) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("cofocus_code_input"),
                        placeholder = { Text("Enter room code") },
                        singleLine = true,
                        shape = RoundedCornerShape(16.dp),
                    )
                    Button(
                        onClick = { onJoinRoom(codeInput) },
                        enabled = codeInput.length >= 4,
                        shape = CircleShape,
                        modifier = Modifier.testTag("cofocus_join_button"),
                    ) {
                        Text("Join")
                    }
                }
                OutlinedButton(
                    onClick = onCreateRoom,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("cofocus_create_button"),
                    shape = CircleShape,
                ) {
                    Icon(Icons.Outlined.Groups, contentDescription = null, modifier = Modifier.size(18.dp))
                    Text("  Create New Quiet Room")
                }
            }

            errorMessage?.let { msg ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(10.dp),
                    )
                }
            }
        }
    }
}
