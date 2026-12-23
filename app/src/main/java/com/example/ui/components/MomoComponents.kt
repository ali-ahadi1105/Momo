package com.example.ui.components

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.LocalMomoStrings
import com.example.data.MoodOption
import com.example.data.WardrobeAccessory

enum class MomoMotionState {
    WELCOME,
    CALM,
    HAPPY,
    TIRED,
    FOCUSED,
    FOCUS_RUNNING,
    HYDRATING,
    THINKING,
    CELEBRATING;

    companion object {
        fun fromMood(raw: String?): MomoMotionState = when (MoodOption.fromRaw(raw.orEmpty())) {
            MoodOption.HAPPY -> HAPPY
            MoodOption.TIRED -> TIRED
            MoodOption.FOCUSED -> FOCUSED
            MoodOption.CALM -> CALM
        }
    }
}

/**
 * Multi-frame transparent claymation action sequences (background-removed PNG cutouts).
 * Momo lives directly on the app canvas with no frame, circle, or box around it.
 */
enum class MomoActionClip(
    val frames: List<Int>,
    val defaultDurationsMs: List<Long>,
) {
    /** Smiling, blinking, and waving hand warmly (Home & Welcome). */
    WAVE(
        frames = listOf(
            R.drawable.momo_cut_wave_0,
            R.drawable.momo_cut_wave_1,
            R.drawable.momo_cut_wave_2,
            R.drawable.momo_cut_wave_3,
        ),
        defaultDurationsMs = listOf(520L, 420L, 520L, 420L),
    ),

    /** Wearing pastel over-ear headphones, calmly nodding & listening (Focus Timer). */
    FOCUS(
        frames = listOf(
            R.drawable.momo_cut_focus_0,
            R.drawable.momo_cut_focus_1,
            R.drawable.momo_cut_focus_2,
            R.drawable.momo_cut_focus_1,
        ),
        defaultDurationsMs = listOf(900L, 1050L, 780L, 950L),
    ),

    /** Holding a glass and pouring sparkling water from a mint bottle, then raising it proudly. */
    WATER(
        frames = listOf(
            R.drawable.momo_cut_water_0,
            R.drawable.momo_cut_water_1,
            R.drawable.momo_cut_water_2,
            R.drawable.momo_cut_water_3,
        ),
        defaultDurationsMs = listOf(700L, 620L, 620L, 980L),
    ),

    /** Joyful crouch -> jump cheering with stars -> wide-arm confetti leap -> happy landing clap. */
    CELEBRATE(
        frames = listOf(
            R.drawable.momo_cut_celebrate_0,
            R.drawable.momo_cut_celebrate_1,
            R.drawable.momo_cut_celebrate_2,
            R.drawable.momo_cut_celebrate_3,
        ),
        defaultDurationsMs = listOf(280L, 360L, 380L, 460L),
    ),

    /** Curious hand on chin -> thought cloud blink -> glowing lightbulb aha! -> warm chat wave. */
    THINK(
        frames = listOf(
            R.drawable.momo_cut_think_0,
            R.drawable.momo_cut_think_1,
            R.drawable.momo_cut_think_2,
            R.drawable.momo_cut_think_3,
        ),
        defaultDurationsMs = listOf(760L, 860L, 740L, 860L),
    );

    companion object {
        fun fromMotionState(state: MomoMotionState): MomoActionClip = when (state) {
            MomoMotionState.WELCOME,
            MomoMotionState.CALM,
            MomoMotionState.HAPPY -> WAVE
            MomoMotionState.FOCUSED,
            MomoMotionState.FOCUS_RUNNING -> FOCUS
            MomoMotionState.HYDRATING -> WATER
            MomoMotionState.TIRED,
            MomoMotionState.THINKING -> THINK
            MomoMotionState.CELEBRATING -> CELEBRATE
        }
    }
}

enum class MomoTab(
    val route: String,
    val labelRes: Int,
    val filledIcon: ImageVector,
    val outlinedIcon: ImageVector,
    val testTag: String,
) {
    HOME("home", R.string.nav_home, Icons.Filled.Home, Icons.Outlined.Home, "nav_home"),
    FOCUS("focus", R.string.nav_focus, Icons.Filled.Timer, Icons.Outlined.Timer, "nav_focus"),
    HABITS("habits", R.string.nav_habits, Icons.Filled.Favorite, Icons.Outlined.FavoriteBorder, "nav_habits"),
    STATS("stats", R.string.nav_stats, Icons.Filled.BarChart, Icons.Outlined.BarChart, "nav_stats"),
    MOMO("momo", R.string.nav_momo, Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome, "nav_momo"),
}

@Composable
private fun localizedTabLabel(tab: MomoTab): String {
    val s = LocalMomoStrings.current
    return when (tab) {
        MomoTab.HOME -> s.navHome
        MomoTab.FOCUS -> s.navFocus
        MomoTab.HABITS -> s.navHabits
        MomoTab.STATS -> s.navStats
        MomoTab.MOMO -> s.navMomo
    }
}

@Composable
fun MomoBottomNavBar(
    currentTab: MomoTab,
    onSelectTab: (MomoTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 0.dp,
    ) {
        Column(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)) {
            HorizontalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MomoTab.entries.forEach { tab ->
                    val isSelected = currentTab == tab
                    val pillColor by animateColorAsState(
                        targetValue = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                        label = "nav_pill",
                    )
                    val contentColor by animateColorAsState(
                        targetValue = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        label = "nav_tint",
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onSelectTab(tab) }
                            .semantics { selected = isSelected }
                            .testTag(tab.testTag)
                            .padding(vertical = 4.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(pillColor)
                                .padding(horizontal = 14.dp, vertical = 5.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (isSelected) tab.filledIcon else tab.outlinedIcon,
                                contentDescription = null,
                                tint = contentColor,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Text(
                            text = localizedTabLabel(tab),
                            style = MaterialTheme.typography.labelSmall,
                            color = contentColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun MomoNavRail(
    currentTab: MomoTab,
    onSelectTab: (MomoTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxHeight().width(84.dp),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Row(modifier = Modifier.fillMaxHeight()) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(vertical = 24.dp, horizontal = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
            ) {
                MomoTab.entries.forEach { tab ->
                    val isSelected = currentTab == tab
                    val pillColor by animateColorAsState(
                        targetValue = if (isSelected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                        label = "rail_pill",
                    )
                    val contentColor by animateColorAsState(
                        targetValue = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        label = "rail_tint",
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onSelectTab(tab) }
                            .semantics { selected = isSelected }
                            .testTag(tab.testTag)
                            .padding(vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(pillColor)
                                .padding(horizontal = 14.dp, vertical = 6.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (isSelected) tab.filledIcon else tab.outlinedIcon,
                                contentDescription = null,
                                tint = contentColor,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        Text(
                            text = localizedTabLabel(tab),
                            style = MaterialTheme.typography.labelSmall,
                            color = contentColor,
                            maxLines = 1,
                        )
                    }
                }
            }
            VerticalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
        }
    }
}

@Composable
fun MomoCircleIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        IconButton(
            onClick = onClick,
            modifier = Modifier.testTag(testTag),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
fun MomoCircleArtwork(
    drawableRes: Int,
    contentDescription: String,
    size: Dp,
    backgroundColor: Color = MaterialTheme.colorScheme.primaryContainer,
    innerPadding: Dp = 4.dp,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(backgroundColor)
            .padding(innerPadding),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(id = drawableRes),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .clip(CircleShape),
        )
    }
}

/**
 * Renders Momo directly inside the app space as a frameless transparent-background claymation
 * character with a soft grounded contact shadow beneath its feet (like Finch / Focus Friend).
 * Tapping Momo triggers a joyful jump-and-clap reaction burst while the shadow shrinks below it.
 */
@Composable
fun MomoDynamicAvatar(
    drawableRes: Int,
    accessoryRaw: String,
    contentDescription: String,
    size: Dp,
    @Suppress("UNUSED_PARAMETER") backgroundColor: Color = Color.Transparent,
    @Suppress("UNUSED_PARAMETER") innerPadding: Dp = 0.dp,
    motionState: MomoMotionState = MomoMotionState.CALM,
    interactiveBounce: Boolean = false,
    actionClipOverride: MomoActionClip? = null,
    celebrateBurstKey: Int = 0,
    animateFrames: Boolean = true,
    modifier: Modifier = Modifier,
) {
    val accessory = WardrobeAccessory.fromRaw(accessoryRaw)
    val baseClip = actionClipOverride ?: MomoActionClip.fromMotionState(motionState)
    val shadowColor = MaterialTheme.colorScheme.onBackground

    var tapPopTrigger by remember { mutableIntStateOf(0) }
    var burstActive by remember { mutableStateOf(false) }
    var frameIndex by remember(baseClip) { mutableIntStateOf(0) }
    var lastBurstKey by remember { mutableIntStateOf(celebrateBurstKey) }

    // Tactile squash-and-stretch spring pop when tapped
    val tapScaleX by animateFloatAsState(
        targetValue = if (tapPopTrigger % 2 == 1) 1.09f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        finishedListener = {
            if (tapPopTrigger % 2 == 1) tapPopTrigger++
        },
        label = "momo_tap_scale_x",
    )
    val tapScaleY by animateFloatAsState(
        targetValue = if (tapPopTrigger % 2 == 1) 0.93f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "momo_tap_scale_y",
    )

    LaunchedEffect(celebrateBurstKey) {
        if (celebrateBurstKey != lastBurstKey) {
            lastBurstKey = celebrateBurstKey
            tapPopTrigger++
            burstActive = true
        }
    }

    val activeClip = if (burstActive) MomoActionClip.CELEBRATE else baseClip
    val speedMultiplier = when {
        burstActive -> 0.85f
        motionState == MomoMotionState.TIRED -> 1.35f
        motionState == MomoMotionState.FOCUS_RUNNING -> 0.96f
        motionState == MomoMotionState.FOCUSED -> 1.15f
        motionState == MomoMotionState.THINKING -> 0.82f
        motionState == MomoMotionState.HAPPY -> 0.88f
        else -> 1.0f
    }

    LaunchedEffect(activeClip, speedMultiplier, animateFrames) {
        if (!animateFrames) {
            frameIndex = 0
            return@LaunchedEffect
        }
        val frames = activeClip.frames
        val durations = activeClip.defaultDurationsMs
        if (burstActive) {
            for (i in frames.indices) {
                frameIndex = i
                val d = (durations.getOrElse(i) { 360L } * speedMultiplier).toLong().coerceAtLeast(220L)
                delay(d)
            }
            burstActive = false
            frameIndex = 0
        } else {
            var idx = frameIndex % frames.size
            while (true) {
                frameIndex = idx
                val d = (durations.getOrElse(idx) { 580L } * speedMultiplier).toLong().coerceAtLeast(320L)
                delay(d)
                idx = (idx + 1) % frames.size
            }
        }
    }

    val safeFrameIndex = frameIndex % activeClip.frames.size
    val currentFrameRes = if (animateFrames) {
        activeClip.frames.getOrElse(safeFrameIndex) { drawableRes }
    } else {
        activeClip.frames.firstOrNull() ?: drawableRes
    }

    // Silky-smooth 60fps secondary life motion (breathing, soft float, gentle sway)
    val motionCycleMs = when (activeClip) {
        MomoActionClip.CELEBRATE -> 640
        MomoActionClip.WAVE -> 1950
        MomoActionClip.WATER -> 2350
        MomoActionClip.THINK -> 2550
        MomoActionClip.FOCUS -> 3400
    }
    val smoothPhase = if (animateFrames) {
        val transition = rememberInfiniteTransition(label = "momo_smooth_${activeClip.name}")
        val phase by transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = motionCycleMs, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "momo_smooth_phase",
        )
        phase
    } else {
        0.5f
    }

    val isAirborne = activeClip == MomoActionClip.CELEBRATE && (safeFrameIndex == 1 || safeFrameIndex == 2)
    val floatAmpDp = when {
        !animateFrames -> 0f
        activeClip == MomoActionClip.CELEBRATE -> if (isAirborne) -6f else 0f
        activeClip == MomoActionClip.WAVE -> -3.2f * smoothPhase
        activeClip == MomoActionClip.WATER -> -1.8f * smoothPhase
        activeClip == MomoActionClip.THINK -> -2.2f * smoothPhase
        activeClip == MomoActionClip.FOCUS -> -1.4f * smoothPhase
        else -> 0f
    }
    val breatheScaleX = when {
        !animateFrames -> 1f
        activeClip == MomoActionClip.CELEBRATE -> if (isAirborne) 0.985f else 1.02f
        activeClip == MomoActionClip.FOCUS -> 0.992f + 0.022f * smoothPhase
        else -> 0.995f + 0.016f * smoothPhase
    }
    val breatheScaleY = when {
        !animateFrames -> 1f
        activeClip == MomoActionClip.CELEBRATE -> if (isAirborne) 1.035f else 0.98f
        activeClip == MomoActionClip.FOCUS -> 0.992f + 0.022f * smoothPhase
        else -> 0.992f + 0.022f * smoothPhase
    }
    val gentleTiltDeg = when {
        !animateFrames -> 0f
        activeClip == MomoActionClip.WAVE -> -1.8f + 3.6f * smoothPhase
        activeClip == MomoActionClip.THINK -> -1.6f + 3.2f * smoothPhase
        activeClip == MomoActionClip.WATER -> -1.2f + 2.4f * smoothPhase
        activeClip == MomoActionClip.CELEBRATE -> -2.0f + 4.0f * smoothPhase
        activeClip == MomoActionClip.FOCUS -> -0.7f + 1.4f * smoothPhase
        else -> 0f
    }

    val smoothFloatY by animateFloatAsState(
        targetValue = floatAmpDp,
        animationSpec = spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow),
        label = "momo_float_y",
    )

    val shadowScale by animateFloatAsState(
        targetValue = if (isAirborne) 0.62f else (1f - 0.06f * smoothPhase),
        animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
        label = "momo_shadow_scale",
    )
    val shadowAlpha by animateFloatAsState(
        targetValue = if (isAirborne) 0.08f else (0.17f - 0.02f * smoothPhase),
        animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
        label = "momo_shadow_alpha",
    )

    val crossfadeDurationMs = when (activeClip) {
        MomoActionClip.CELEBRATE -> 160
        MomoActionClip.WAVE -> 220
        MomoActionClip.WATER -> 260
        MomoActionClip.THINK -> 250
        MomoActionClip.FOCUS -> 320
    }

    val showGroundedShadow = size >= 60.dp

    val clickableModifier = if (interactiveBounce) {
        Modifier.clickable(
            interactionSource = remember { MutableInteractionSource() },
            indication = null,
            onClick = {
                tapPopTrigger++
                burstActive = true
            },
        )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .size(size)
            .then(clickableModifier)
            .testTag("momo_avatar_${accessory.name.lowercase()}"),
        contentAlignment = Alignment.Center,
    ) {
        // Soft grounded elliptical contact shadow directly on the app canvas
        if (showGroundedShadow) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val shadowW = this.size.width * 0.56f * shadowScale
                val shadowH = this.size.height * 0.085f * shadowScale
                val topLeftX = (this.size.width - shadowW) / 2f
                val topLeftY = this.size.height * 0.875f - shadowH / 2f
                drawOval(
                    color = shadowColor.copy(alpha = shadowAlpha),
                    topLeft = Offset(topLeftX, topLeftY),
                    size = Size(shadowW, shadowH),
                )
            }
        }

        // Frameless transparent claymation character with fluid 60fps breathing & soft pose dissolves
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationY = smoothFloatY.dp.toPx()
                    rotationZ = gentleTiltDeg
                    scaleX = tapScaleX * breatheScaleX
                    scaleY = tapScaleY * breatheScaleY
                },
            contentAlignment = Alignment.Center,
        ) {
            Crossfade(
                targetState = currentFrameRes,
                animationSpec = tween(durationMillis = crossfadeDurationMs, easing = FastOutSlowInEasing),
                label = "momo_frame_crossfade",
            ) { frameRes ->
                Image(
                    painter = painterResource(id = frameRes),
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            // Only draw BOW accessory overlay; the mint green sprout is part of Momo's claymation art
            if (accessory == WardrobeAccessory.BOW) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = this.size.width
                    val h = this.size.height
                    val cx = w * 0.68f
                    val cy = h * 0.25f
                    val bowColor = Color(0xFFF38BA8)
                    val bowShade = Color(0xFFD96488)
                    val leftWing = Path().apply {
                        moveTo(cx, cy)
                        lineTo(cx - w * 0.13f, cy - h * 0.075f)
                        lineTo(cx - w * 0.12f, cy + h * 0.075f)
                        close()
                    }
                    val rightWing = Path().apply {
                        moveTo(cx, cy)
                        lineTo(cx + w * 0.13f, cy - h * 0.075f)
                        lineTo(cx + w * 0.12f, cy + h * 0.075f)
                        close()
                    }
                    drawPath(leftWing, color = bowColor)
                    drawPath(rightWing, color = bowColor)
                    drawCircle(color = bowShade, radius = w * 0.044f, center = Offset(cx, cy))
                }
            }
        }
    }
}

/**
 * Dynamic Focus Garden banner layering glowing pastel blooms and sparkles proportional to user level & blooms.
 */
@Composable
fun MomoGardenBanner(
    drawableRes: Int,
    contentDescription: String,
    level: Int,
    blooms: Int,
    modifier: Modifier = Modifier,
) {
    val bloomCount = (blooms.coerceAtLeast(1) + level.coerceAtLeast(1) - 1).coerceAtMost(9)
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(160.dp)
            .testTag("focus_garden_banner"),
    ) {
        Image(
            painter = painterResource(id = drawableRes),
            contentDescription = contentDescription,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Canvas(modifier = Modifier.fillMaxSize()) {
            val positions = listOf(
                Offset(0.12f, 0.72f),
                Offset(0.84f, 0.68f),
                Offset(0.24f, 0.30f),
                Offset(0.76f, 0.25f),
                Offset(0.42f, 0.78f),
                Offset(0.62f, 0.74f),
                Offset(0.18f, 0.50f),
                Offset(0.88f, 0.44f),
                Offset(0.50f, 0.22f),
            )
            val colors = listOf(
                Color(0xFFFFE082),
                Color(0xFFF8BBD0),
                Color(0xFFC5E1A5),
                Color(0xFFD1C4E9),
                Color(0xFFFFCCBC),
            )
            repeat(bloomCount) { idx ->
                val p = positions[idx % positions.size]
                val center = Offset(size.width * p.x, size.height * p.y)
                val color = colors[idx % colors.size]
                val r = 6.dp.toPx() + (idx % 2) * 2.dp.toPx()
                // Soft aura glow
                drawCircle(color = color.copy(alpha = 0.36f), radius = r * 2.1f, center = center)
                // Blossom petals
                drawCircle(color = color, radius = r, center = center)
                drawCircle(color = Color.White.copy(alpha = 0.9f), radius = r * 0.42f, center = center)
            }
        }
    }
}

@Composable
fun MomoAccessoryBadge(
    accessoryName: String,
    modifier: Modifier = Modifier,
) {
    val label = LocalMomoStrings.current.accessoryLabel(accessoryName)
    if (accessoryName != "NONE") {
        Surface(
            modifier = modifier,
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
            )
        }
    }
}

@Composable
fun MomoEmptyHint(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(28.dp),
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
