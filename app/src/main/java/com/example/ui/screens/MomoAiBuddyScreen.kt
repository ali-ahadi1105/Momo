package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Checkroom
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.PlaylistAddCheck
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.DateUtils
import com.example.core.LocalMomoStrings
import com.example.data.ChatMessage
import com.example.data.SuggestedTaskItem
import com.example.data.UserProfile
import com.example.data.WardrobeAccessory
import com.example.ui.components.MomoActionClip
import com.example.ui.components.MomoDynamicAvatar
import com.example.ui.components.MomoMotionState
import com.example.ui.components.MomoGardenBanner
import com.example.ui.theme.LocalMomoColors
import com.example.ui.theme.MomoMonoLabelStyle

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MomoAiBuddyScreen(
    profile: UserProfile?,
    messages: List<ChatMessage>,
    isBusy: Boolean,
    aiError: String?,
    isGuestMode: Boolean = false,
    onSignInFromGuest: () -> Unit = {},
    onOpenBrainDump: () -> Unit = {},
    onSendMessage: (String) -> Unit,
    onApplyPlan: (String, List<SuggestedTaskItem>) -> Unit,
    onEquipAccessory: (WardrobeAccessory) -> Unit,
    onDismissError: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val momoColors = LocalMomoColors.current
    val s = LocalMomoStrings.current
    val xp = profile?.xp?.toInt() ?: 0
    val level = DateUtils.levelFromXp(xp)
    val levelTitle = DateUtils.levelTitle(level)
    val xpToNext = DateUtils.xpToNextLevel(xp)
    val blooms = profile?.blooms?.toInt() ?: 1
    val equipped = WardrobeAccessory.fromRaw(profile?.equippedAccessory.orEmpty())

    var prompt by remember { mutableStateOf("") }
    var showWardrobe by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size, isBusy) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .imePadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
        ) {
            // Top Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${s.focusGardenTitle} · Lv $level",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = s.momoBuddyTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
                Surface(
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable { showWardrobe = true }
                        .testTag("wardrobe_button"),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Checkroom,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = s.wardrobeTitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                }
            }

            // Scrollable Garden Banner + Conversation Stream
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Dynamic Focus Garden Banner Card
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                    ) {
                        Column {
                            MomoGardenBanner(
                                drawableRes = R.drawable.img_momo_garden_1798012597056,
                                contentDescription = stringResource(R.string.cd_momo_garden),
                                level = level,
                                blooms = blooms,
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    MomoDynamicAvatar(
                                        drawableRes = R.drawable.momo_cut_think_0,
                                        accessoryRaw = equipped.name,
                                        contentDescription = "Momo",
                                        size = 68.dp,
                                        motionState = if (isBusy) MomoMotionState.THINKING else MomoMotionState.CALM,
                                        actionClipOverride = MomoActionClip.THINK,
                                        interactiveBounce = true,
                                        animateFrames = isBusy,
                                    )
                                    Column {
                                        Text(
                                            text = "$levelTitle Garden",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        Text(
                                            text = "$xpToNext XP → Lv ${level + 1} · ${s.accessoryLabel(equipped.name)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                    }
                                }
                                Surface(
                                    shape = CircleShape,
                                    color = momoColors.successContainer,
                                ) {
                                    Text(
                                        text = "$blooms ${if (blooms == 1) "bloom" else "blooms"}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = momoColors.onSuccessContainer,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                    )
                                }
                            }
                        }
                    }
                }

                if (isGuestMode) {
                    item {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("guest_ai_banner"),
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.primaryContainer,
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Text(
                                    text = s.guestAiBannerTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                                Text(
                                    text = s.guestAiBannerSubtitle,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.9f),
                                )
                                Button(
                                    onClick = onSignInFromGuest,
                                    shape = CircleShape,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .testTag("guest_ai_sign_in_button"),
                                ) {
                                    Text(text = s.continueWithGoogle, style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                } else if (messages.isEmpty()) {
                    item {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    MomoDynamicAvatar(
                                        drawableRes = R.drawable.momo_cut_think_0,
                                        accessoryRaw = equipped.name,
                                        contentDescription = "Momo",
                                        size = 42.dp,
                                        actionClipOverride = MomoActionClip.THINK,
                                        animateFrames = false,
                                    )
                                    Text(
                                        text = if (s.isRtl) "سلام! امروز چه چیزی برایت سنگین است؟" else "Hi! What feels heavy or scattered today?",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { onSendMessage("Plan a calm 3-block afternoon for me") },
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    ) {
                                        Text(
                                            text = if (s.isRtl) "برنامه‌ریزی عصر" else "Plan my afternoon",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(12.dp),
                                        )
                                    }
                                    Surface(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { onSendMessage("Break down a big task into tiny steps") },
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    ) {
                                        Text(
                                            text = if (s.isRtl) "تقسیم کار بزرگ" else "Break down a task",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(12.dp),
                                        )
                                    }
                                }
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { onOpenBrainDump() }
                                        .testTag("chat_empty_brain_dump_button"),
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .height(48.dp)
                                            .padding(horizontal = 14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Mic,
                                            contentDescription = "Voice brain dump",
                                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.size(18.dp),
                                        )
                                        Text(
                                            text = "Voice Brain Dump → Tiny Plan",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    items(messages, key = { it.id }) { msg ->
                        if (msg.sender == "USER") {
                            Box(
                                modifier = Modifier.fillMaxWidth(),
                                contentAlignment = Alignment.CenterEnd,
                            ) {
                                Surface(
                                    modifier = Modifier.widthIn(max = 290.dp),
                                    shape = RoundedCornerShape(
                                        topStart = 20.dp,
                                        topEnd = 20.dp,
                                        bottomStart = 20.dp,
                                        bottomEnd = 6.dp,
                                    ),
                                    color = MaterialTheme.colorScheme.primary,
                                ) {
                                    Text(
                                        text = msg.text,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                    )
                                }
                            }
                        } else {
                            val suggested = msg.parsedSuggestedTasks()
                            val alreadyAdded = msg.planAdded == "YES"
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                MomoDynamicAvatar(
                                    drawableRes = R.drawable.momo_cut_wave_0,
                                    accessoryRaw = equipped.name,
                                    contentDescription = "Momo avatar",
                                    size = 42.dp,
                                    animateFrames = false,
                                )
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(
                                        topStart = 6.dp,
                                        topEnd = 20.dp,
                                        bottomStart = 20.dp,
                                        bottomEnd = 20.dp,
                                    ),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp),
                                    ) {
                                        Text(
                                            text = msg.text,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        if (suggested.isNotEmpty()) {
                                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                suggested.forEachIndexed { idx, task ->
                                                    val isBreak = task.category == "BREAK" || task.category == "WELLNESS"
                                                    Surface(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        shape = RoundedCornerShape(12.dp),
                                                        color = MaterialTheme.colorScheme.surfaceContainerLow,
                                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                            horizontalArrangement = Arrangement.SpaceBetween,
                                                            verticalAlignment = Alignment.CenterVertically,
                                                        ) {
                                                            Text(
                                                                text = "${idx + 1}. ${task.title}",
                                                                style = MaterialTheme.typography.labelLarge,
                                                                color = MaterialTheme.colorScheme.onSurface,
                                                                modifier = Modifier.weight(1f),
                                                            )
                                                            Text(
                                                                text = "${task.durationMinutes}m",
                                                                style = MomoMonoLabelStyle,
                                                                color = if (isBreak) momoColors.onSuccessContainer else MaterialTheme.colorScheme.primary,
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                            Button(
                                                onClick = { if (!alreadyAdded) onApplyPlan(msg.id, suggested) },
                                                enabled = !alreadyAdded,
                                                shape = CircleShape,
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = if (alreadyAdded) momoColors.successContainer else MaterialTheme.colorScheme.primary,
                                                    contentColor = if (alreadyAdded) momoColors.onSuccessContainer else MaterialTheme.colorScheme.onPrimary,
                                                    disabledContainerColor = momoColors.successContainer,
                                                    disabledContentColor = momoColors.onSuccessContainer,
                                                ),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(48.dp)
                                                    .testTag("apply_plan_${msg.id}"),
                                            ) {
                                                Icon(
                                                    imageVector = if (alreadyAdded) Icons.Filled.CheckCircle else Icons.Outlined.PlaylistAddCheck,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                                Spacer(modifier = Modifier.size(6.dp))
                                                Text(
                                                    text = if (alreadyAdded) s.addedToPlanner else s.addPlanToToday,
                                                    style = MaterialTheme.typography.labelLarge,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (isBusy) {
                    item {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(vertical = 4.dp),
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            Text(
                                text = if (s.isRtl) "مومو با آرامش فکر می‌کند..." else "Momo is thinking calmly...",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                if (aiError != null) {
                    item {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onDismissError() },
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                        ) {
                            Text(
                                text = aiError,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(14.dp),
                            )
                        }
                    }
                }
            }

            // Prompt Input Bar (disabled cleanly in Guest Mode with zero fake AI)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = prompt,
                    onValueChange = { prompt = it.take(500) },
                    enabled = !isGuestMode,
                    placeholder = {
                        Text(
                            text = if (isGuestMode) s.guestAiNotice else s.askMomoHint,
                            style = MaterialTheme.typography.bodyMedium,
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp),
                        )
                    },
                    singleLine = true,
                    shape = CircleShape,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("momo_chat_input"),
                )
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                    IconButton(
                        onClick = onOpenBrainDump,
                        modifier = Modifier.testTag("chat_brain_dump_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Mic,
                            contentDescription = "Voice Brain Dump",
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = if (!isGuestMode && prompt.isNotBlank() && !isBusy) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                ) {
                    IconButton(
                        onClick = {
                            if (!isGuestMode && prompt.isNotBlank() && !isBusy) {
                                val textToSend = prompt
                                prompt = ""
                                onSendMessage(textToSend)
                            }
                        },
                        enabled = !isGuestMode && prompt.isNotBlank() && !isBusy,
                        modifier = Modifier.testTag("send_chat_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = stringResource(R.string.cd_send_message),
                            tint = if (!isGuestMode && prompt.isNotBlank() && !isBusy) {
                                MaterialTheme.colorScheme.onPrimary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }

    if (showWardrobe) {
        ModalBottomSheet(
            onDismissRequest = { showWardrobe = false },
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = s.wardrobeTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                WardrobeAccessory.entries.forEach { item ->
                    val unlocked = level >= item.unlockLevel
                    val isEquipped = equipped == item
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable(enabled = unlocked) {
                                onEquipAccessory(item)
                                showWardrobe = false
                            }
                            .testTag("wardrobe_item_${item.name.lowercase()}"),
                        shape = RoundedCornerShape(16.dp),
                        color = if (isEquipped) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                MomoDynamicAvatar(
                                    drawableRes = R.drawable.momo_cut_wave_0,
                                    accessoryRaw = item.name,
                                    contentDescription = item.label,
                                    size = 48.dp,
                                    animateFrames = false,
                                )
                                Column {
                                    Text(
                                        text = s.accessoryLabel(item.name),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = if (unlocked) item.description else "Unlocks at Level ${item.unlockLevel}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                            Text(
                                text = when {
                                    isEquipped -> s.equipped
                                    unlocked -> "Wear"
                                    else -> "Lv ${item.unlockLevel}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isEquipped) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}
