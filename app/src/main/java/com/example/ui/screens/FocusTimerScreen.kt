package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.VolumeOff
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.Forest
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.Thunderstorm
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.Water
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.Waves
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.core.AmbientPlaybackStatus
import com.example.core.AmbientSound
import com.example.core.AmbientSoundPlayer
import com.example.core.DateUtils
import com.example.core.LocalMomoStrings
import com.example.core.MomoNotificationHelper
import com.example.data.FocusMode
import com.example.data.PlannerTask
import com.example.data.TaskStatus
import com.example.ui.components.MomoCircleIconButton
import com.example.ui.components.MomoDynamicAvatar
import com.example.ui.components.MomoMotionState
import com.example.ui.theme.LocalMomoColors
import com.example.ui.theme.MomoTimerStyle
import com.example.ui.viewmodel.TimerState

private fun iconForAmbientSound(sound: AmbientSound): ImageVector = when (sound) {
    AmbientSound.RAIN_ON_LEAVES -> Icons.Outlined.WaterDrop
    AmbientSound.RAIN_ON_WINDOW -> Icons.Outlined.WaterDrop
    AmbientSound.RAIN_AND_THUNDER -> Icons.Outlined.Thunderstorm
    AmbientSound.FOREST_RIVER -> Icons.Outlined.Water
    AmbientSound.OCEAN_WAVES -> Icons.Outlined.Waves
    AmbientSound.CAMPFIRE -> Icons.Outlined.LocalFireDepartment
    AmbientSound.FOREST_BIRDS -> Icons.Outlined.Forest
    AmbientSound.TREES_IN_WIND -> Icons.Outlined.Air
    AmbientSound.NIGHT_CRICKETS -> Icons.Outlined.NightsStay
    AmbientSound.CALM_PIANO -> Icons.Outlined.MusicNote
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FocusTimerScreen(
    timerState: TimerState,
    tasks: List<PlannerTask>,
    equippedAccessory: String = "SPROUT",
    activeMixerLayerCount: Int = 1,
    coFocusMemberCount: Int = 0,
    onOpenMixer: () -> Unit = {},
    onOpenCoFocus: () -> Unit = {},
    onSelectMode: (FocusMode) -> Unit,
    onToggleRunning: () -> Unit,
    onEndSession: () -> Unit,
    onSelectTask: (String, Int?) -> Unit,
    onUpdateSettings: (String, Int, Int, Int, Boolean, Float) -> Unit,
    onSelectAmbientSound: (AmbientSound) -> Unit = {},
    onToggleAmbient: (Boolean) -> Unit = {},
    onVolumeChange: (Float) -> Unit = {},
    onDismissCompleted: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val momoColors = LocalMomoColors.current
    val s = LocalMomoStrings.current
    var showTaskPicker by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showSoundLibrary by remember { mutableStateOf(false) }
    val playbackState by AmbientSoundPlayer.playbackState.collectAsStateWithLifecycle()
    val previewPlayer = remember(context) { AmbientSoundPlayer(context.applicationContext) }

    DisposableEffect(Unit) {
        onDispose {
            if (AmbientSoundPlayer.playbackState.value.isPreview) {
                previewPlayer.stop()
            }
        }
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) {
        onToggleRunning()
    }

    fun startOrPauseTimer() {
        if (playbackState.isPreview) {
            previewPlayer.stop()
        }
        if (!timerState.isRunning &&
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !MomoNotificationHelper.hasNotificationPermission(context)
        ) {
            notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            onToggleRunning()
        }
    }

    val animatedProgress by animateFloatAsState(
        targetValue = if (timerState.progress == 0f) 0.02f else timerState.progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 400),
        label = "timer_ring",
    )

    val trackColor = MaterialTheme.colorScheme.surfaceContainer
    val arcColor = when (timerState.mode) {
        FocusMode.POMODORO -> momoColors.brandPurple
        FocusMode.SHORT_BREAK -> momoColors.success
        FocusMode.LONG_BREAK -> momoColors.accent
    }

    val xpLabel = if (timerState.mode == FocusMode.POMODORO) {
        "+${maxOf(10, timerState.totalSeconds / 60)} XP"
    } else {
        "+10 XP"
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 560.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Top Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = if (timerState.mode == FocusMode.POMODORO) {
                            if (s.isRtl) "حالت تمرکز عمیق" else "Deep Work Mode"
                        } else {
                            if (s.isRtl) "استراحت و بازیابی" else "Rest & Recharge"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = s.navFocus,
                        style = MaterialTheme.typography.headlineLarge,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
                MomoCircleIconButton(
                    icon = Icons.Outlined.Tune,
                    contentDescription = stringResource(R.string.cd_timer_settings),
                    onClick = { showSettings = true },
                    testTag = "timer_settings_button",
                )
            }

            // Segmented Mode Selector
            Surface(
                modifier = Modifier
                    .padding(top = 16.dp)
                    .fillMaxWidth(),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Row(
                    modifier = Modifier.padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    FocusMode.entries.forEach { mode ->
                        val selected = timerState.mode == mode
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .clip(CircleShape)
                                .clickable { onSelectMode(mode) }
                                .testTag("mode_tab_${mode.name.lowercase()}"),
                            shape = CircleShape,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
                        ) {
                            Text(
                                text = s.modeLabel(mode.name),
                                style = MaterialTheme.typography.labelLarge,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
                            )
                        }
                    }
                }
            }

            // Circular Progress Ring + Momo
            Box(
                modifier = Modifier
                    .padding(vertical = 20.dp)
                    .size(286.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeWidth = 14.dp.toPx()
                    val diameter = size.minDimension - strokeWidth
                    val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
                    val arcSize = Size(diameter, diameter)

                    drawArc(
                        color = trackColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                    )
                    drawArc(
                        color = arcColor,
                        startAngle = -90f,
                        sweepAngle = 360f * animatedProgress,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    MomoDynamicAvatar(
                        drawableRes = R.drawable.momo_cut_focus_0,
                        accessoryRaw = equippedAccessory,
                        contentDescription = stringResource(R.string.cd_momo_focus),
                        size = 136.dp,
                        motionState = when {
                            timerState.completedMessage != null -> MomoMotionState.CELEBRATING
                            timerState.isRunning -> MomoMotionState.FOCUS_RUNNING
                            else -> MomoMotionState.FOCUSED
                        },
                        interactiveBounce = true,
                    )
                    Text(
                        text = DateUtils.formatTimer(timerState.remainingSeconds),
                        style = MomoTimerStyle,
                        color = MaterialTheme.colorScheme.onBackground,
                        modifier = Modifier.testTag("timer_display"),
                    )
                    Text(
                        text = "${s.ambientLabel(timerState.ambientSound)} · $xpLabel",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            // Quick Ambient Audio Bar (10 real focus recordings)
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Surface(
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { onToggleAmbient(!timerState.ambientEnabled) }
                                .testTag("ambient_mute_toggle"),
                            shape = CircleShape,
                            color = if (timerState.ambientEnabled) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                        ) {
                            Box(
                                modifier = Modifier.size(48.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (playbackState.status == AmbientPlaybackStatus.LOADING && !playbackState.isPreview) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.primary,
                                    )
                                } else {
                                    Icon(
                                        imageVector = if (timerState.ambientEnabled) {
                                            Icons.AutoMirrored.Outlined.VolumeUp
                                        } else {
                                            Icons.AutoMirrored.Outlined.VolumeOff
                                        },
                                        contentDescription = if (timerState.ambientEnabled) s.soundOn else s.soundOff,
                                        tint = if (timerState.ambientEnabled) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "${s.ambientLabel(timerState.ambientSound)} · ${
                                    when {
                                        !timerState.ambientEnabled -> s.soundOff
                                        playbackState.status == AmbientPlaybackStatus.LOADING -> "Loading..."
                                        playbackState.status == AmbientPlaybackStatus.ERROR -> "Offline"
                                        else -> s.soundOn
                                    }
                                }",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (playbackState.status == AmbientPlaybackStatus.ERROR) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Slider(
                                value = timerState.ambientVolume,
                                onValueChange = { vol ->
                                    onVolumeChange(vol)
                                    if (playbackState.isPreview) previewPlayer.setVolume(vol)
                                },
                                enabled = timerState.ambientEnabled,
                                valueRange = 0f..1f,
                                modifier = Modifier.testTag("ambient_volume_slider"),
                            )
                        }
                        Surface(
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { showSoundLibrary = true }
                                .testTag("open_sound_library_button"),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.GraphicEq,
                                    contentDescription = "Browse sounds",
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = "${AmbientSound.entries.size}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                )
                            }
                        }
                    }
                    if (playbackState.status == AmbientPlaybackStatus.ERROR && !playbackState.errorMessage.isNullOrBlank()) {
                        Text(
                            text = playbackState.errorMessage.orEmpty(),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error,
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )
                    }
                }
            }

            // Multi-Track Sound Mixer + Silent Co-Focus Room Shortcuts
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .clickable { onOpenMixer() }
                        .testTag("open_sound_mixer_button"),
                    shape = CircleShape,
                    color = if (activeMixerLayerCount > 1) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    border = BorderStroke(
                        1.dp,
                        if (activeMixerLayerCount > 1) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        },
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
                            imageVector = Icons.Outlined.Tune,
                            contentDescription = "Sound Mixer",
                            tint = if (activeMixerLayerCount > 1) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(
                            text = if (activeMixerLayerCount > 1) "Mixer · $activeMixerLayerCount" else "Sound Mixer",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (activeMixerLayerCount > 1) {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(CircleShape)
                        .clickable { onOpenCoFocus() }
                        .testTag("open_cofocus_button"),
                    shape = CircleShape,
                    color = if (coFocusMemberCount > 0) {
                        momoColors.successContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
                    border = BorderStroke(
                        1.dp,
                        if (coFocusMemberCount > 0) {
                            momoColors.success
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        },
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
                            imageVector = Icons.Outlined.Groups,
                            contentDescription = "Silent Co-Focus Room",
                            tint = if (coFocusMemberCount > 0) {
                                momoColors.onSuccessContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(
                            text = if (coFocusMemberCount > 0) "Co-Focus · $coFocusMemberCount" else "Co-Focus",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (coFocusMemberCount > 0) {
                                momoColors.onSuccessContainer
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            if (timerState.completedMessage != null) {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { onDismissCompleted() },
                    shape = RoundedCornerShape(16.dp),
                    color = momoColors.successContainer,
                ) {
                    Text(
                        text = timerState.completedMessage,
                        style = MaterialTheme.typography.bodyMedium,
                        color = momoColors.onSuccessContainer,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    )
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                // Current Task Pill
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .clickable { showTaskPicker = true }
                        .testTag("focus_task_picker"),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surface),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.TaskAlt,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (s.isRtl) "تمرکز روی" else "Focusing on",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text(
                                    text = timerState.activeTaskTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                // Timer Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Button(
                        onClick = { startOrPauseTimer() },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(54.dp)
                            .testTag("timer_toggle_button"),
                    ) {
                        Icon(
                            imageVector = if (timerState.isRunning) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp),
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(
                            text = if (timerState.isRunning) s.pauseFocus else s.startFocus,
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                    Surface(
                        modifier = Modifier
                            .height(54.dp)
                            .clip(CircleShape)
                            .clickable { onEndSession() }
                            .testTag("timer_end_button"),
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondaryContainer,
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 24.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = s.endAndLog,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }

    if (showTaskPicker) {
        val selectable = tasks.filter { it.status != TaskStatus.DONE.name }
        ModalBottomSheet(
            onDismissRequest = { showTaskPicker = false },
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = if (s.isRtl) "انتخاب کار تمرکز" else "Choose focus task",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (selectable.isEmpty()) {
                    Text(
                        text = if (s.isRtl) "کاری در صف انتظار نیست." else "No pending tasks yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    selectable.forEach { task ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    onSelectTask(task.title, task.durationMinutes.toInt())
                                    showTaskPicker = false
                                },
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = task.title,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    text = "${task.durationMinutes}m",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showSettings) {
        var ambient by remember { mutableStateOf(timerState.ambientSound) }
        var ambientOn by remember { mutableStateOf(timerState.ambientEnabled) }
        var volume by remember { mutableFloatStateOf(timerState.ambientVolume) }
        var pomo by remember { mutableIntStateOf(timerState.customPomodoroMinutes) }
        var shortBrk by remember { mutableIntStateOf(timerState.customShortBreakMinutes) }
        var longBrk by remember { mutableIntStateOf(timerState.customLongBreakMinutes) }
        ModalBottomSheet(
            onDismissRequest = { showSettings = false },
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = s.timerSettings,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = s.ambientSound,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Switch(checked = ambientOn, onCheckedChange = { ambientOn = it })
                }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            showSettings = false
                            showSoundLibrary = true
                        },
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainer,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Selected sound (${AmbientSound.entries.size} available)",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Text(
                                text = ambient,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Choose sound",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                Text(text = "${s.volume}: ${(volume * 100).toInt()}%", style = MaterialTheme.typography.labelLarge)
                Slider(value = volume, onValueChange = { volume = it }, valueRange = 0f..1f)
                Text(text = "${s.focusModePomodoro}: $pomo min", style = MaterialTheme.typography.labelLarge)
                Slider(value = pomo.toFloat(), onValueChange = { pomo = it.toInt() }, valueRange = 5f..60f)
                Text(text = "${s.focusModeShortBreak}: $shortBrk min", style = MaterialTheme.typography.labelLarge)
                Slider(value = shortBrk.toFloat(), onValueChange = { shortBrk = it.toInt() }, valueRange = 1f..15f)
                Text(text = "${s.focusModeLongBreak}: $longBrk min", style = MaterialTheme.typography.labelLarge)
                Slider(value = longBrk.toFloat(), onValueChange = { longBrk = it.toInt() }, valueRange = 5f..30f)
                Button(
                    onClick = {
                        onUpdateSettings(ambient, pomo, shortBrk, longBrk, ambientOn, volume)
                        showSettings = false
                    },
                    shape = CircleShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("save_timer_settings_button"),
                ) {
                    Text(text = s.save, style = MaterialTheme.typography.labelLarge)
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    if (showSoundLibrary) {
        val categories = remember { listOf("All", "Rain", "Water", "Nature", "Cozy", "Music") }
        var selectedCategory by remember { mutableStateOf("All") }
        val filteredSounds = remember(selectedCategory) {
            if (selectedCategory == "All") AmbientSound.entries else AmbientSound.entries.filter { it.category == selectedCategory }
        }
        val librarySheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

        ModalBottomSheet(
            onDismissRequest = {
                if (playbackState.isPreview) previewPlayer.stop()
                showSoundLibrary = false
            },
            sheetState = librarySheetState,
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column {
                        Text(
                            text = "Focus Sound Library",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "10 real nature & piano recordings · cached offline after first play",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(categories) { cat ->
                        val active = selectedCategory == cat
                        Surface(
                            modifier = Modifier
                                .clip(CircleShape)
                                .clickable { selectedCategory = cat }
                                .testTag("sound_category_${cat.lowercase()}"),
                            shape = CircleShape,
                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
                        ) {
                            Text(
                                text = cat,
                                style = MaterialTheme.typography.labelLarge,
                                color = if (active) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            )
                        }
                    }
                }

                if (playbackState.status == AmbientPlaybackStatus.ERROR && !playbackState.errorMessage.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = playbackState.errorMessage.orEmpty(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }

                filteredSounds.forEach { sound ->
                    val isSelected = AmbientSound.fromLabel(timerState.ambientSound) == sound
                    val isThisPlaying = playbackState.soundLabel == sound.label &&
                        playbackState.status == AmbientPlaybackStatus.PLAYING &&
                        playbackState.isPreview
                    val isThisLoading = playbackState.soundLabel == sound.label &&
                        playbackState.status == AmbientPlaybackStatus.LOADING &&
                        playbackState.isPreview

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(18.dp))
                            .clickable {
                                onSelectAmbientSound(sound)
                            }
                            .testTag("sound_item_${sound.id}"),
                        shape = RoundedCornerShape(18.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow,
                        border = if (isSelected) {
                            BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                        } else {
                            BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = iconForAmbientSound(sound),
                                    contentDescription = sound.label,
                                    tint = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp),
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Text(
                                        text = sound.label,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Filled.CheckCircle,
                                            contentDescription = "Selected",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                                Text(
                                    text = "${sound.subtitle} · ${sound.licenseNote}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Surface(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .clickable {
                                        if (isThisPlaying || isThisLoading) {
                                            previewPlayer.stop()
                                        } else {
                                            onSelectAmbientSound(sound)
                                            previewPlayer.start(sound, timerState.ambientVolume.coerceAtLeast(0.4f), isPreview = true)
                                        }
                                    }
                                    .testTag("sound_preview_${sound.id}"),
                                shape = CircleShape,
                                color = if (isThisPlaying) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            ) {
                                Box(
                                    modifier = Modifier.size(48.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    when {
                                        isThisLoading -> CircularProgressIndicator(
                                            modifier = Modifier.size(18.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.primary,
                                        )
                                        isThisPlaying -> Icon(
                                            imageVector = Icons.Filled.Stop,
                                            contentDescription = "Stop preview",
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(20.dp),
                                        )
                                        else -> Icon(
                                            imageVector = Icons.Filled.PlayArrow,
                                            contentDescription = "Preview ${sound.label}",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(22.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}
