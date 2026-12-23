package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.AccessibilityNew
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DirectionsWalk
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.SentimentSatisfied
import androidx.compose.material.icons.outlined.SentimentVerySatisfied
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.WaterDrop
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.DateUtils
import com.example.core.LocalMomoStrings
import com.example.data.Habit
import com.example.data.HabitIconKey
import com.example.data.MoodOption
import com.example.data.UserProfile
import com.example.ui.components.MomoDynamicAvatar
import com.example.ui.components.MomoMotionState
import com.example.ui.components.MomoCircleIconButton
import com.example.ui.components.MomoEmptyHint
import com.example.ui.theme.LocalMomoColors
import com.example.ui.theme.MomoMonoLabelStyle
import java.text.NumberFormat
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HabitsWellnessScreen(
    profile: UserProfile?,
    habits: List<Habit>,
    onLogWater: () -> Unit,
    onSelectMood: (MoodOption) -> Unit,
    onToggleHabit: (Habit) -> Unit,
    onCreateHabit: (String, String, HabitIconKey) -> Unit,
    onEditHabit: (String, String, String, HabitIconKey) -> Unit = { _, _, _, _ -> },
    onDeleteHabit: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val momoColors = LocalMomoColors.current
    val s = LocalMomoStrings.current
    val today = remember { DateUtils.todayDateKey() }
    val waterCups = if (profile?.waterDateKey == today) profile.waterCups.toInt() else 0
    val waterGoal = profile?.waterGoalCups?.toInt()?.coerceAtLeast(1) ?: 8
    val currentMl = waterCups * 250
    val goalMl = waterGoal * 250
    val targetProgress = (waterCups.toFloat() / waterGoal.toFloat()).coerceIn(0f, 1f)
    val animatedWaterProgress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(durationMillis = 360),
        label = "hydration_progress",
    )
    val currentMood = MoodOption.fromRaw(profile?.currentMood.orEmpty())
    val doneCount = remember(habits, today) { habits.count { it.completedDateKey == today } }
    var showCreateSheet by remember { mutableStateOf(false) }
    var editingHabit by remember { mutableStateOf<Habit?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
            contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Top Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = if (s.isRtl) "مراقبت و روتین روزانه" else "Daily Care & Routines",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = s.habitsTitle,
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    MomoCircleIconButton(
                        icon = Icons.Filled.Add,
                        contentDescription = stringResource(R.string.cd_add_habit),
                        onClick = { showCreateSheet = true },
                        testTag = "add_habit_button",
                    )
                }
            }

            // Hydration Tracker Hero Card
            item {
                val numberFmt = remember { NumberFormat.getNumberInstance(Locale.US) }
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        MomoDynamicAvatar(
                            drawableRes = R.drawable.momo_cut_water_0,
                            accessoryRaw = profile?.equippedAccessory.orEmpty(),
                            contentDescription = stringResource(R.string.cd_momo_water),
                            size = 118.dp,
                            motionState = if (waterCups >= waterGoal) MomoMotionState.CELEBRATING else MomoMotionState.HYDRATING,
                            interactiveBounce = true,
                            celebrateBurstKey = waterCups,
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = s.hydrationTracker,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = "${numberFmt.format(currentMl)} / ${numberFmt.format(goalMl)} ml",
                                    style = MomoMonoLabelStyle,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(10.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surface),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxHeight()
                                        .fillMaxWidth(animatedWaterProgress)
                                        .clip(CircleShape)
                                        .background(momoColors.success),
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = if (s.isRtl) "$waterCups از $waterGoal لیوان" else "$waterCups of $waterGoal glasses",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Surface(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .clickable { onLogWater() }
                                        .testTag("log_water_button"),
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.primary,
                                ) {
                                    Text(
                                        text = "+250 ml",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Gentle Mood Check-in
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = s.moodCheckIn,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            MoodOption.entries.forEach { mood ->
                                val selected = currentMood == mood
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(20.dp))
                                        .clickable { onSelectMood(mood) }
                                        .testTag("mood_chip_${mood.name.lowercase()}"),
                                    shape = RoundedCornerShape(20.dp),
                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 12.dp, horizontal = 4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            imageVector = moodIcon(mood),
                                            contentDescription = s.moodLabel(mood.name),
                                            tint = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(22.dp),
                                        )
                                        Text(
                                            text = s.moodLabel(mood.name),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Habits List Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (s.isRtl) "عادت‌های امروز" else "Today's habits",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    Text(
                        text = "$doneCount / ${habits.size}",
                        style = MomoMonoLabelStyle,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (habits.isEmpty()) {
                item {
                    MomoEmptyHint(
                        icon = Icons.Outlined.FavoriteBorder,
                        title = if (s.isRtl) "با یک عادت کوچک شروع کن" else "Start with one tiny habit",
                        subtitle = if (s.isRtl) {
                            "برای افزودن کشش، استراحت چشم یا تنفس دکمه + را بزن."
                        } else {
                            "Tap + above to add a stretch, eye break, or breathing routine."
                        },
                    )
                }
            } else {
                items(habits, key = { it.id }) { habit ->
                    val completed = habit.completedDateKey == today
                    val cardBg = if (completed) momoColors.successContainer else MaterialTheme.colorScheme.surface
                    val fg = if (completed) momoColors.onSuccessContainer else MaterialTheme.colorScheme.onSurface
                    val subFg = if (completed) momoColors.onSuccessContainer.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant
                    val iconBg = if (completed) MaterialTheme.colorScheme.surface else momoColors.accentContainer
                    val iconTint = if (completed) momoColors.onSuccessContainer else momoColors.onAccentContainer

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .clickable { onToggleHabit(habit) }
                            .testTag("habit_item_${habit.id}"),
                        shape = RoundedCornerShape(24.dp),
                        color = cardBg,
                        border = if (completed) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(iconBg),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = habitIcon(HabitIconKey.fromRaw(habit.iconKey)),
                                    contentDescription = null,
                                    tint = iconTint,
                                    modifier = Modifier.size(19.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = habit.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = fg,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Text(
                                    text = habit.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = subFg,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Icon(
                                imageVector = if (completed) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                contentDescription = if (completed) "Completed" else "Mark complete",
                                tint = if (completed) momoColors.onSuccessContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp),
                            )
                            IconButton(
                                onClick = { editingHabit = habit },
                                modifier = Modifier.testTag("edit_habit_${habit.id}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = s.editHabit,
                                    tint = subFg,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            IconButton(
                                onClick = { onDeleteHabit(habit.id) },
                                modifier = Modifier.testTag("delete_habit_${habit.id}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = s.delete,
                                    tint = subFg,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateSheet) {
        HabitEditorBottomSheet(
            sheetTitle = s.addHabit,
            initialTitle = "",
            initialSubtitle = if (s.isRtl) "۵ دقیقه · روزانه" else "5 min · Daily",
            initialIcon = HabitIconKey.STRETCH,
            saveLabel = s.save,
            onDismiss = { showCreateSheet = false },
            onSave = { title, subtitle, icon ->
                onCreateHabit(title, subtitle, icon)
                showCreateSheet = false
            },
        )
    }

    editingHabit?.let { habit ->
        HabitEditorBottomSheet(
            sheetTitle = s.editHabit,
            initialTitle = habit.title,
            initialSubtitle = habit.subtitle,
            initialIcon = HabitIconKey.fromRaw(habit.iconKey),
            saveLabel = s.save,
            deleteLabel = s.delete,
            onDelete = {
                onDeleteHabit(habit.id)
                editingHabit = null
            },
            onDismiss = { editingHabit = null },
            onSave = { title, subtitle, icon ->
                onEditHabit(habit.id, title, subtitle, icon)
                editingHabit = null
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HabitEditorBottomSheet(
    sheetTitle: String,
    initialTitle: String,
    initialSubtitle: String,
    initialIcon: HabitIconKey,
    saveLabel: String,
    deleteLabel: String? = null,
    onDelete: (() -> Unit)? = null,
    onDismiss: () -> Unit,
    onSave: (String, String, HabitIconKey) -> Unit,
) {
    var title by remember { mutableStateOf(initialTitle) }
    var subtitle by remember { mutableStateOf(initialSubtitle) }
    var selectedIcon by remember { mutableStateOf(initialIcon) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = sheetTitle,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            OutlinedTextField(
                value = title,
                onValueChange = { title = it.take(80) },
                label = { Text("Habit name") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("new_habit_title_input"),
            )
            OutlinedTextField(
                value = subtitle,
                onValueChange = { subtitle = it.take(80) },
                label = { Text("Timing or duration") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(
                    HabitIconKey.STRETCH,
                    HabitIconKey.EYE,
                    HabitIconKey.BREATH,
                    HabitIconKey.WALK,
                    HabitIconKey.JOURNAL,
                ).forEach { key ->
                    val active = selectedIcon == key
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { selectedIcon = key },
                        shape = RoundedCornerShape(14.dp),
                        color = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = habitIcon(key),
                                contentDescription = key.name,
                                tint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }
            Button(
                onClick = { if (title.isNotBlank()) onSave(title, subtitle, selectedIcon) },
                enabled = title.isNotBlank(),
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_new_habit_button"),
            ) {
                Text(text = saveLabel, style = MaterialTheme.typography.labelLarge)
            }
            if (onDelete != null && deleteLabel != null) {
                OutlinedButton(
                    onClick = onDelete,
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("delete_habit_sheet_button"),
                ) {
                    Text(
                        text = deleteLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

private fun moodIcon(mood: MoodOption): ImageVector = when (mood) {
    MoodOption.CALM -> Icons.Outlined.SentimentSatisfied
    MoodOption.HAPPY -> Icons.Outlined.SentimentVerySatisfied
    MoodOption.TIRED -> Icons.Outlined.Bedtime
    MoodOption.FOCUSED -> Icons.Outlined.Bolt
}

private fun habitIcon(iconKey: HabitIconKey): ImageVector = when (iconKey) {
    HabitIconKey.STRETCH -> Icons.Outlined.AccessibilityNew
    HabitIconKey.EYE -> Icons.Outlined.Visibility
    HabitIconKey.BREATH -> Icons.Outlined.Air
    HabitIconKey.WATER -> Icons.Outlined.WaterDrop
    HabitIconKey.WALK -> Icons.Outlined.DirectionsWalk
    HabitIconKey.JOURNAL -> Icons.Outlined.EditNote
    HabitIconKey.READ -> Icons.Outlined.MenuBook
    HabitIconKey.CUSTOM -> Icons.Outlined.FavoriteBorder
}
