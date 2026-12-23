package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Logout
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.DateUtils
import com.example.core.LocalMomoStrings
import com.example.core.MomoNotificationHelper
import com.example.core.ThemeMode
import com.example.data.FocusMode
import com.example.data.FocusSession
import com.example.data.Habit
import com.example.data.MoodOption
import com.example.data.PlannerTask
import com.example.data.TaskCategory
import com.example.data.TaskStatus
import com.example.data.UserProfile
import com.example.ui.components.MomoCircleIconButton
import com.example.ui.components.MomoLivingRoomStage
import com.example.ui.components.MomoMotionState
import com.example.ui.components.RoomDecorState
import com.example.ui.theme.LocalMomoColors
import com.example.ui.theme.MomoMonoLabelStyle
import com.example.ui.theme.MomoMonoTitleStyle
import com.example.ui.theme.MomoPalette
import java.text.NumberFormat
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeDashboardScreen(
    profile: UserProfile?,
    habits: List<Habit>,
    tasks: List<PlannerTask>,
    sessions: List<FocusSession>,
    userEmail: String?,
    isGuestMode: Boolean = false,
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    colorPalette: MomoPalette = MomoPalette.LAVENDER,
    waterReminderEnabled: Boolean = false,
    habitReminderEnabled: Boolean = false,
    gentleMode: Boolean = false,
    onToggleGentleMode: (Boolean) -> Unit = {},
    onOpenBrainDump: () -> Unit = {},
    onLogWater: () -> Unit,
    onStartFocusForTask: (String, Int) -> Unit,
    onOpenMomoBuddy: () -> Unit,
    onToggleTask: (PlannerTask) -> Unit,
    onCreateTask: (String, Int) -> Unit,
    onEditTask: (String, String, Int, TaskCategory) -> Unit = { _, _, _, _ -> },
    onDeleteTask: (String) -> Unit = {},
    onUpdateProfileDetails: (String, Int) -> Unit = { _, _ -> },
    onSelectThemeMode: (ThemeMode) -> Unit = {},
    onSelectColorPalette: (MomoPalette) -> Unit = {},
    onToggleWaterReminder: (Boolean) -> Unit = {},
    onToggleHabitReminder: (Boolean) -> Unit = {},
    onSignInFromGuest: () -> Unit = {},
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val momoColors = LocalMomoColors.current
    val s = LocalMomoStrings.current
    val today = remember { DateUtils.todayDateKey() }
    val firstName = profile?.displayName?.substringBefore(" ")?.ifBlank { "Friend" } ?: "Friend"
    val streakDays = profile?.streakDays?.toInt() ?: 0
    val xp = profile?.xp?.toInt() ?: 0
    val level = DateUtils.levelFromXp(xp)
    val levelTitle = DateUtils.levelTitle(level)
    val waterCups = if (profile?.waterDateKey == today) profile.waterCups.toInt() else 0
    val waterGoal = profile?.waterGoalCups?.toInt()?.coerceAtLeast(1) ?: 8
    val equippedAccessory = profile?.equippedAccessory.orEmpty()

    val focusMinutesToday = remember(sessions, today) {
        sessions.filter { it.dateKey == today && it.mode == FocusMode.POMODORO.name }
            .sumOf { it.durationMinutes.toInt() }
    }
    val doneTasksCount = remember(tasks) { tasks.count { it.status == TaskStatus.DONE.name } }
    val pendingTasks = remember(tasks) { tasks.filter { it.status != TaskStatus.DONE.name } }
    val nextTask = pendingTasks.firstOrNull()
    val habitsDoneToday = remember(habits, today) { habits.count { it.completedDateKey == today } }

    var showAccountSheet by remember { mutableStateOf(false) }
    var showAddTaskSheet by remember { mutableStateOf(false) }
    var editingTask by remember { mutableStateOf<PlannerTask?>(null) }
    var pendingReminderType by remember { mutableStateOf<String?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted) {
            when (pendingReminderType) {
                "water" -> onToggleWaterReminder(true)
                "habit" -> onToggleHabitReminder(true)
            }
        }
        pendingReminderType = null
    }

    fun requestReminderToggle(type: String, enable: Boolean) {
        if (!enable) {
            if (type == "water") onToggleWaterReminder(false) else onToggleHabitReminder(false)
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !MomoNotificationHelper.hasNotificationPermission(context)
        ) {
            pendingReminderType = type
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            if (type == "water") onToggleWaterReminder(true) else onToggleHabitReminder(true)
        }
    }

    val currentHour = remember { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    val roomDecorState = remember(
        level,
        xp,
        streakDays,
        profile?.blooms,
        waterCups,
        sessions.size,
        habitsDoneToday,
        currentHour,
    ) {
        RoomDecorState.compute(
            level = level,
            xp = xp.toLong(),
            streakDays = streakDays.toLong(),
            blooms = profile?.blooms ?: 1L,
            waterCups = waterCups.toLong(),
            sessionCount = sessions.size,
            completedHabitsCount = habitsDoneToday,
            hourOfDay = currentHour,
        )
    }
    val effectiveWaterGoal = if (gentleMode) waterGoal.coerceAtMost(4) else waterGoal
    val moodQuote = remember(profile?.currentMood, gentleMode) {
        if (gentleMode) {
            "\"Gentle Day active — your streak is protected. One tiny win is enough.\""
        } else {
            when (MoodOption.fromRaw(profile?.currentMood.orEmpty())) {
                MoodOption.CALM -> "\"Ready for a calm 25-minute sprint together?\""
                MoodOption.HAPPY -> "\"Let's turn that bright energy into one joyful win.\""
                MoodOption.TIRED -> "\"Gentle pace today. Even 10 quiet minutes counts.\""
                MoodOption.FOCUSED -> "\"Your Focus Garden is blooming. Let's dive in!\""
            }
        }
    }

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
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            // Top App Shell Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isGuestMode) "${DateUtils.formatHeaderDate()} · ${s.guestBadge}" else DateUtils.formatHeaderDate(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${s.greetingForHour(currentHour)}، $firstName".let {
                                if (s.isRtl) it else "${s.greetingForHour(currentHour)}, $firstName"
                            },
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = momoColors.accentContainer,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.LocalFireDepartment,
                                    contentDescription = s.streakLabel,
                                    tint = momoColors.onAccentContainer,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = "${streakDays}d",
                                    style = MomoMonoLabelStyle,
                                    color = momoColors.onAccentContainer,
                                )
                            }
                        }
                        MomoCircleIconButton(
                            icon = Icons.Outlined.Notifications,
                            contentDescription = stringResource(R.string.cd_notifications),
                            onClick = { showAccountSheet = true },
                            testTag = "notifications_button",
                        )
                    }
                }
            }

            // Hero Living Room Stage with Momo living inside
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    MomoLivingRoomStage(
                        decorState = roomDecorState,
                        equippedAccessory = equippedAccessory,
                        motionState = if (gentleMode) MomoMotionState.TIRED else MomoMotionState.fromMood(profile?.currentMood),
                        gentleMode = gentleMode,
                        contentDescription = stringResource(R.string.cd_momo_waving),
                    )
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Lv $level · $levelTitle",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                            Text(
                                text = "${NumberFormat.getNumberInstance(Locale.US).format(xp)} XP",
                                style = MomoMonoLabelStyle,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                    Text(
                        text = moodQuote,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.widthIn(max = 310.dp),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .clickable { onToggleGentleMode(!gentleMode) }
                                .testTag("gentle_mode_toggle"),
                            shape = CircleShape,
                            color = if (gentleMode) momoColors.successContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                            border = BorderStroke(
                                1.dp,
                                if (gentleMode) momoColors.success else MaterialTheme.colorScheme.outlineVariant,
                            ),
                        ) {
                            Row(
                                modifier = Modifier
                                    .height(48.dp)
                                    .padding(horizontal = 12.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Bedtime,
                                    contentDescription = "Gentle Day mode",
                                    tint = if (gentleMode) momoColors.onSuccessContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.size(6.dp))
                                Text(
                                    text = if (gentleMode) "Gentle Day On" else "Gentle Day",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (gentleMode) momoColors.onSuccessContainer else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .clickable { onOpenBrainDump() }
                                .testTag("home_brain_dump_button"),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        ) {
                            Row(
                                modifier = Modifier
                                    .height(48.dp)
                                    .padding(horizontal = 12.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Mic,
                                    contentDescription = "Voice brain dump",
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.size(6.dp))
                                Text(
                                    text = "Brain Dump",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            // Minimal Pastel Summary Pills
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = DateUtils.formatMinutesAsHoursMinutes(focusMinutesToday),
                                style = MomoMonoTitleStyle,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = s.navFocus,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(20.dp),
                        color = momoColors.successContainer,
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = "$doneTasksCount / ${tasks.size}",
                                style = MomoMonoTitleStyle,
                                color = momoColors.onSuccessContainer,
                            )
                            Text(
                                text = if (s.isRtl) "کارها" else "Tasks",
                                style = MaterialTheme.typography.labelSmall,
                                color = momoColors.onSuccessContainer,
                            )
                        }
                    }
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { onLogWater() }
                            .testTag("home_water_quick_add"),
                        shape = RoundedCornerShape(20.dp),
                        color = momoColors.accentContainer,
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = "$waterCups / $effectiveWaterGoal",
                                style = MomoMonoTitleStyle,
                                color = momoColors.onAccentContainer,
                            )
                            Text(
                                text = if (gentleMode) "Gentle +1" else s.quickWaterAdd,
                                style = MaterialTheme.typography.labelSmall,
                                color = momoColors.onAccentContainer,
                            )
                        }
                    }
                }
            }

            // Primary Focus CTA Card
            item {
                val nextTitle = nextTask?.title ?: if (gentleMode) "Tiny gentle breathing sprint" else "Calm deep focus sprint"
                val nextDuration = if (gentleMode) (nextTask?.durationMinutes?.toInt() ?: 10).coerceAtMost(10) else (nextTask?.durationMinutes?.toInt() ?: 25)
                val nextCategory = TaskCategory.fromRaw(nextTask?.category.orEmpty()).label

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top,
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = if (s.isRtl) "بعدی · $nextDuration دقیقه" else "Up next · $nextDuration min",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                                Text(
                                    text = nextTitle,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surface,
                            ) {
                                Text(
                                    text = nextCategory,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                )
                            }
                        }

                        Button(
                            onClick = { onStartFocusForTask(nextTitle, nextDuration) },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("home_start_focus_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.size(6.dp))
                            Text(
                                text = if (s.isRtl) "شروع $nextDuration دقیقه تمرکز" else "Start ${nextDuration}m focus",
                                style = MaterialTheme.typography.labelLarge,
                            )
                        }
                    }
                }
            }

            // Gentle AI Suggestion Pill
            item {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { onOpenMomoBuddy() }
                        .testTag("home_ask_momo_card"),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(22.dp),
                            )
                            Text(
                                text = s.askMomoHint,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            // Planner Queue Header
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = s.todaysPlan,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                    TextButton(
                        onClick = { showAddTaskSheet = true },
                        modifier = Modifier.testTag("home_add_task_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.size(4.dp))
                        Text(text = s.addTask, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            if (tasks.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Text(
                            text = if (s.isRtl) {
                                "هنوز کاری ثبت نشده. یک کار اضافه کن یا از مومو برنامه بگیر!"
                            } else {
                                "No tasks queued yet. Add a sprint or ask Momo to plan your day!"
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
            } else {
                items(tasks.take(10), key = { it.id }) { task ->
                    val isDone = task.status == TaskStatus.DONE.name
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onToggleTask(task) }
                            .testTag("task_row_${task.id}"),
                        shape = RoundedCornerShape(16.dp),
                        color = if (isDone) momoColors.successContainer else MaterialTheme.colorScheme.surface,
                        border = if (isDone) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = if (isDone) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                contentDescription = if (isDone) "Completed" else "Pending",
                                tint = if (isDone) momoColors.onSuccessContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = task.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (isDone) momoColors.onSuccessContainer else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                text = "${task.durationMinutes}m",
                                style = MomoMonoLabelStyle,
                                color = if (isDone) momoColors.onSuccessContainer else MaterialTheme.colorScheme.primary,
                            )
                            IconButton(
                                onClick = { editingTask = task },
                                modifier = Modifier.testTag("edit_task_${task.id}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = s.editTask,
                                    tint = if (isDone) momoColors.onSuccessContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            IconButton(
                                onClick = { onDeleteTask(task.id) },
                                modifier = Modifier.testTag("delete_task_${task.id}"),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = s.delete,
                                    tint = if (isDone) momoColors.onSuccessContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAccountSheet) {
        var nameInput by remember(profile?.displayName) {
            mutableStateOf(profile?.displayName.orEmpty().ifBlank { if (isGuestMode) "Guest" else "Friend" })
        }
        var goalInput by remember(waterGoal) { mutableIntStateOf(waterGoal.coerceIn(4, 16)) }

        val sheetState = androidx.compose.material3.rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showAccountSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = s.remindersAndSettings,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )

                // Profile customization
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it.take(60) },
                    label = { Text(s.displayName) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_name_input"),
                )
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "${s.waterGoal}: $goalInput (${goalInput * 250} ml)",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Slider(
                        value = goalInput.toFloat(),
                        onValueChange = { goalInput = it.toInt().coerceIn(4, 16) },
                        valueRange = 4f..16f,
                        steps = 11,
                        modifier = Modifier.testTag("settings_water_goal_slider"),
                    )
                }
                Button(
                    onClick = {
                        onUpdateProfileDetails(nameInput, goalInput)
                        showAccountSheet = false
                    },
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("settings_save_profile_button"),
                ) {
                    Text(text = s.save, style = MaterialTheme.typography.labelLarge)
                }

                // Pastel color palette selector
                Text(
                    text = s.paletteLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    MomoPalette.entries.forEach { palette ->
                        val active = colorPalette == palette
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable { onSelectColorPalette(palette) }
                                .testTag("palette_option_${palette.name.lowercase()}")
                                .padding(vertical = 8.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Surface(
                                modifier = Modifier.size(44.dp),
                                shape = CircleShape,
                                color = palette.swatchColor,
                                border = if (active) {
                                    BorderStroke(3.dp, MaterialTheme.colorScheme.onSurface)
                                } else {
                                    BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                },
                            ) {
                                if (active) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = if (s.isRtl) palette.labelFa else palette.label,
                                            tint = Color(0xFF231D2E),
                                            modifier = Modifier.size(20.dp),
                                        )
                                    }
                                }
                            }
                            Text(
                                text = if (s.isRtl) palette.labelFa else palette.label,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                // Theme selector
                Text(
                    text = s.themeLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ThemeMode.entries.forEach { mode ->
                        val active = themeMode == mode
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .clickable { onSelectThemeMode(mode) }
                                .testTag("theme_option_${mode.name.lowercase()}"),
                            shape = CircleShape,
                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
                        ) {
                            Text(
                                text = mode.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 12.dp),
                            )
                        }
                    }
                }

                // Reminder toggles
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(text = s.waterReminders, style = MaterialTheme.typography.bodyMedium)
                            Switch(
                                checked = waterReminderEnabled,
                                onCheckedChange = { requestReminderToggle("water", it) },
                                modifier = Modifier.testTag("water_reminder_switch"),
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(text = s.habitReminders, style = MaterialTheme.typography.bodyMedium)
                            Switch(
                                checked = habitReminderEnabled,
                                onCheckedChange = { requestReminderToggle("habit", it) },
                                modifier = Modifier.testTag("habit_reminder_switch"),
                            )
                        }
                    }
                }

                Text(
                    text = if (isGuestMode) {
                        s.guestBadge
                    } else {
                        "Habits: $habitsDoneToday/${habits.size} · Water: $waterCups/$waterGoal" +
                            (if (!userEmail.isNullOrBlank()) "\n$userEmail" else "")
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                if (isGuestMode) {
                    Button(
                        onClick = {
                            showAccountSheet = false
                            onSignInFromGuest()
                        },
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("guest_settings_sign_in_button"),
                    ) {
                        Text(text = s.continueWithGoogle, style = MaterialTheme.typography.labelLarge)
                    }
                }

                OutlinedButton(
                    onClick = {
                        showAccountSheet = false
                        onSignOut()
                    },
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("sign_out_button"),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Logout,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        text = if (isGuestMode) s.exitGuest else s.signOut,
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showAddTaskSheet) {
        TaskEditorBottomSheet(
            title = s.addTask,
            initialName = "",
            initialDuration = 25,
            initialCategory = TaskCategory.FOCUS,
            saveLabel = s.save,
            onDismiss = { showAddTaskSheet = false },
            onSave = { name, mins, _ ->
                onCreateTask(name, mins)
                showAddTaskSheet = false
            },
        )
    }

    editingTask?.let { task ->
        TaskEditorBottomSheet(
            title = s.editTask,
            initialName = task.title,
            initialDuration = task.durationMinutes.toInt().coerceIn(5, 120),
            initialCategory = TaskCategory.fromRaw(task.category),
            saveLabel = s.save,
            deleteLabel = s.delete,
            onDelete = {
                onDeleteTask(task.id)
                editingTask = null
            },
            onDismiss = { editingTask = null },
            onSave = { name, mins, category ->
                onEditTask(task.id, name, mins, category)
                editingTask = null
            },
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TaskEditorBottomSheet(
    title: String,
    initialName: String,
    initialDuration: Int,
    initialCategory: TaskCategory,
    saveLabel: String,
    deleteLabel: String? = null,
    onDelete: (() -> Unit)? = null,
    onDismiss: () -> Unit,
    onSave: (String, Int, TaskCategory) -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }
    var mins by remember { mutableIntStateOf(initialDuration) }
    var category by remember { mutableStateOf(initialCategory) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            OutlinedTextField(
                value = name,
                onValueChange = { name = it.take(100) },
                label = { Text("Task name") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("new_task_input"),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(15, 25, 45).forEach { preset ->
                    val selected = mins == preset
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .clickable { mins = preset },
                        shape = CircleShape,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
                    ) {
                        Text(
                            text = "${preset}m",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 12.dp),
                        )
                    }
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                TaskCategory.entries.forEach { cat ->
                    val selected = category == cat
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .clickable { category = cat },
                        shape = CircleShape,
                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                    ) {
                        Text(
                            text = cat.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            modifier = Modifier.padding(vertical = 12.dp),
                        )
                    }
                }
            }
            Button(
                onClick = { if (name.isNotBlank()) onSave(name, mins, category) },
                enabled = name.isNotBlank(),
                shape = CircleShape,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("save_new_task_button"),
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
                        .testTag("delete_task_sheet_button"),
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
