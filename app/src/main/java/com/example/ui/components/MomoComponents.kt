package com.example.ui.components

import android.content.res.Resources
import android.util.LruCache
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.LocalMomoStrings
import com.example.data.MoodOption
import com.example.data.WardrobeAccessory
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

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
 * Tuned with crisp, lively frame cadences so Momo feels genuinely animated on screen.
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
        defaultDurationsMs = listOf(280L, 220L, 280L, 220L),
    ),

    /** Wearing pastel over-ear headphones, calmly nodding & listening (Focus Timer). */
    FOCUS(
        frames = listOf(
            R.drawable.momo_cut_focus_0,
            R.drawable.momo_cut_focus_1,
            R.drawable.momo_cut_focus_2,
            R.drawable.momo_cut_focus_1,
        ),
        defaultDurationsMs = listOf(460L, 520L, 420L, 480L),
    ),

    /** Holding a glass and pouring sparkling water from a mint bottle, then raising it proudly. */
    WATER(
        frames = listOf(
            R.drawable.momo_cut_water_0,
            R.drawable.momo_cut_water_1,
            R.drawable.momo_cut_water_2,
            R.drawable.momo_cut_water_3,
        ),
        defaultDurationsMs = listOf(340L, 280L, 280L, 440L),
    ),

    /** Joyful crouch -> jump cheering with stars -> wide-arm confetti leap -> happy landing clap. */
    CELEBRATE(
        frames = listOf(
            R.drawable.momo_cut_celebrate_0,
            R.drawable.momo_cut_celebrate_1,
            R.drawable.momo_cut_celebrate_2,
            R.drawable.momo_cut_celebrate_3,
        ),
        defaultDurationsMs = listOf(160L, 200L, 220L, 260L),
    ),

    /** Curious hand on chin -> thought cloud blink -> glowing lightbulb aha! -> warm chat wave. */
    THINK(
        frames = listOf(
            R.drawable.momo_cut_think_0,
            R.drawable.momo_cut_think_1,
            R.drawable.momo_cut_think_2,
            R.drawable.momo_cut_think_3,
        ),
        defaultDurationsMs = listOf(380L, 440L, 380L, 440L),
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

/**
 * In-memory cache of pre-decoded Momo PNG cutouts for zero-ghosting, hitch-free 60fps frame swaps.
 */
private object MomoBitmapCache {
    private val cache = LruCache<Int, ImageBitmap>(24)

    fun get(resId: Int): ImageBitmap? = synchronized(cache) { cache.get(resId) }

    fun getOrDecode(resources: Resources, resId: Int): ImageBitmap? {
        get(resId)?.let { return it }
        val decoded = try {
            ImageBitmap.imageResource(resources, resId)
        } catch (_: Throwable) {
            null
        } ?: return null
        synchronized(cache) {
            cache.put(resId, decoded)
        }
        return decoded
    }
}

private data class TapParticle(
    val angleRad: Float,
    val distanceFactor: Float,
    val sizeDp: Float,
    val color: Color,
    val isHeart: Boolean,
)

private val DefaultTapParticles = listOf(
    TapParticle(angleRad = (-135.0 * PI / 180.0).toFloat(), distanceFactor = 0.44f, sizeDp = 9f, color = Color(0xFFFF8FAB), isHeart = true),
    TapParticle(angleRad = (-95.0 * PI / 180.0).toFloat(), distanceFactor = 0.50f, sizeDp = 8f, color = Color(0xFFFFD166), isHeart = false),
    TapParticle(angleRad = (-48.0 * PI / 180.0).toFloat(), distanceFactor = 0.46f, sizeDp = 9f, color = Color(0xFFFF9EC4), isHeart = true),
    TapParticle(angleRad = (-165.0 * PI / 180.0).toFloat(), distanceFactor = 0.39f, sizeDp = 7f, color = Color(0xFFA0E7C5), isHeart = false),
    TapParticle(angleRad = (-15.0 * PI / 180.0).toFloat(), distanceFactor = 0.41f, sizeDp = 7f, color = Color(0xFFC5B4FF), isHeart = false),
    TapParticle(angleRad = (-72.0 * PI / 180.0).toFloat(), distanceFactor = 0.37f, sizeDp = 6f, color = Color(0xFFFFE599), isHeart = false),
    TapParticle(angleRad = (-118.0 * PI / 180.0).toFloat(), distanceFactor = 0.36f, sizeDp = 7f, color = Color(0xFFFFB5D0), isHeart = true),
)

private fun DrawScope.drawSparkleStar(center: Offset, radius: Float, color: Color, alpha: Float) {
    val inner = radius * 0.34f
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        quadraticTo(center.x + inner, center.y - inner, center.x + radius, center.y)
        quadraticTo(center.x + inner, center.y + inner, center.x, center.y + radius)
        quadraticTo(center.x - inner, center.y + inner, center.x - radius, center.y)
        quadraticTo(center.x - inner, center.y - inner, center.x, center.y - radius)
        close()
    }
    drawPath(path, color = color.copy(alpha = alpha))
}

private fun DrawScope.drawTinyHeart(center: Offset, radius: Float, color: Color, alpha: Float) {
    val r = radius
    val path = Path().apply {
        moveTo(center.x, center.y + r * 0.85f)
        cubicTo(
            center.x - r * 1.15f, center.y + r * 0.05f,
            center.x - r * 0.95f, center.y - r * 0.95f,
            center.x, center.y - r * 0.25f,
        )
        cubicTo(
            center.x + r * 0.95f, center.y - r * 0.95f,
            center.x + r * 1.15f, center.y + r * 0.05f,
            center.x, center.y + r * 0.85f,
        )
        close()
    }
    drawPath(path, color = color.copy(alpha = alpha))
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
 * character with a grounded contact shadow beneath its feet.
 *
 * Performance & feel:
 * - Zero ghosting: swaps pre-decoded, cached [ImageBitmap] frames crisply (no slow Crossfade).
 * - Zero 60fps recompositions: breathing, floating, tilt, shadow, and tap squash/stretch are
 *   computed strictly inside `graphicsLayer {}` and `Canvas {}` lambdas from [State] / [Animatable].
 * - Responsive tap feedback: `detectTapGestures` delivers instant press-down squash, snappy
 *   spring pop-back, subtle haptic tap, celebrate burst, and floating sparkle/heart particles.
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
    val context = LocalContext.current
    val resources = context.resources
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val accessory = WardrobeAccessory.fromRaw(accessoryRaw)
    val baseClip = actionClipOverride ?: MomoActionClip.fromMotionState(motionState)
    val shadowColor = MaterialTheme.colorScheme.onBackground

    // Automatically pause continuous loops on small secondary avatars (chat bubbles, wardrobe icons).
    val shouldAnimate = animateFrames && size >= 56.dp

    var burstActive by remember { mutableStateOf(false) }
    var burstNonce by remember { mutableIntStateOf(0) }
    var frameIndex by remember(baseClip) { mutableIntStateOf(0) }
    var lastBurstKey by remember { mutableIntStateOf(celebrateBurstKey) }

    // Interruptible Animatables so rapid consecutive taps always react instantly.
    val tapScaleX = remember { Animatable(1f) }
    val tapScaleY = remember { Animatable(1f) }
    val tapJumpDp = remember { Animatable(0f) }
    val particleProgress = remember { Animatable(1f) }

    fun triggerTapBurst() {
        burstNonce++
        burstActive = true
        scope.launch {
            tapScaleX.snapTo(1.12f)
            tapScaleY.snapTo(0.88f)
            tapJumpDp.snapTo(2f)
            launch {
                tapScaleX.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium,
                    ),
                )
            }
            launch {
                tapScaleY.animateTo(
                    targetValue = 1f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMedium,
                    ),
                )
            }
            launch {
                tapJumpDp.animateTo(
                    targetValue = -11f,
                    animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing),
                )
                tapJumpDp.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioMediumBouncy,
                        stiffness = Spring.StiffnessMediumLow,
                    ),
                )
            }
            launch {
                particleProgress.snapTo(0f)
                particleProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 620, easing = FastOutSlowInEasing),
                )
            }
        }
    }

    LaunchedEffect(celebrateBurstKey) {
        if (celebrateBurstKey != lastBurstKey) {
            lastBurstKey = celebrateBurstKey
            triggerTapBurst()
        }
    }

    val activeClip = if (burstActive) MomoActionClip.CELEBRATE else baseClip

    // Pre-decode and cache all frames of the active clip off the main thread for hitch-free swaps.
    LaunchedEffect(activeClip, shouldAnimate) {
        if (shouldAnimate) {
            withContext(Dispatchers.Default) {
                activeClip.frames.forEach { resId ->
                    MomoBitmapCache.getOrDecode(resources, resId)
                }
                if (interactiveBounce) {
                    MomoActionClip.CELEBRATE.frames.forEach { resId ->
                        MomoBitmapCache.getOrDecode(resources, resId)
                    }
                }
            }
        }
    }

    val speedMultiplier = when {
        burstActive -> 0.85f
        motionState == MomoMotionState.TIRED -> 1.32f
        motionState == MomoMotionState.FOCUS_RUNNING -> 0.94f
        motionState == MomoMotionState.FOCUSED -> 1.12f
        motionState == MomoMotionState.THINKING -> 0.90f
        motionState == MomoMotionState.HAPPY -> 0.86f
        else -> 1.0f
    }

    LaunchedEffect(activeClip, burstNonce, speedMultiplier, shouldAnimate) {
        if (!shouldAnimate && !burstActive) {
            frameIndex = 0
            return@LaunchedEffect
        }
        val frames = activeClip.frames
        val durations = activeClip.defaultDurationsMs
        if (burstActive) {
            for (i in frames.indices) {
                frameIndex = i
                val d = (durations.getOrElse(i) { 200L } * speedMultiplier).toLong().coerceAtLeast(130L)
                delay(d)
            }
            burstActive = false
            frameIndex = 0
        } else {
            var idx = frameIndex % frames.size
            while (true) {
                frameIndex = idx
                val d = (durations.getOrElse(idx) { 360L } * speedMultiplier).toLong().coerceAtLeast(160L)
                delay(d)
                idx = (idx + 1) % frames.size
            }
        }
    }

    val safeFrameIndex = frameIndex % activeClip.frames.size
    val currentFrameRes = if (shouldAnimate || burstActive) {
        activeClip.frames.getOrElse(safeFrameIndex) { drawableRes }
    } else {
        activeClip.frames.firstOrNull() ?: drawableRes
    }
    val cachedBitmap = remember(currentFrameRes, resources) {
        MomoBitmapCache.getOrDecode(resources, currentFrameRes)
    }

    // Continuous silky 60fps breathing phase held strictly as State<Float> (never delegated with `by`).
    val smoothPhaseState: State<Float> = if (shouldAnimate) {
        val transition = rememberInfiniteTransition(label = "momo_life_${activeClip.name}")
        transition.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(
                    durationMillis = when (activeClip) {
                        MomoActionClip.CELEBRATE -> 1000
                        MomoActionClip.WAVE -> 2400
                        MomoActionClip.WATER -> 2700
                        MomoActionClip.THINK -> 2900
                        MomoActionClip.FOCUS -> 3200
                    },
                    easing = LinearEasing,
                ),
                repeatMode = RepeatMode.Restart,
            ),
            label = "momo_breath_angle",
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }

    val isAirborne = activeClip == MomoActionClip.CELEBRATE && (safeFrameIndex == 1 || safeFrameIndex == 2)
    val showGroundedShadow = size >= 60.dp

    val tapModifier = if (interactiveBounce) {
        Modifier
            .semantics {
                role = Role.Button
                this.contentDescription = contentDescription
                onClick {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    triggerTapBurst()
                    true
                }
            }
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        // Instant press-down squash feedback
                        scope.launch {
                            tapScaleX.animateTo(1.10f, tween(durationMillis = 65))
                        }
                        scope.launch {
                            tapScaleY.animateTo(0.89f, tween(durationMillis = 65))
                        }
                        scope.launch {
                            tapJumpDp.animateTo(2.5f, tween(durationMillis = 65))
                        }
                        val released = tryAwaitRelease()
                        if (released) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            triggerTapBurst()
                        } else {
                            scope.launch {
                                tapScaleX.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
                            }
                            scope.launch {
                                tapScaleY.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
                            }
                            scope.launch {
                                tapJumpDp.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
                            }
                        }
                    },
                )
            }
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .size(size)
            .then(tapModifier)
            .testTag("momo_avatar_${accessory.name.lowercase()}"),
        contentAlignment = Alignment.Center,
    ) {
        // Soft grounded elliptical contact shadow directly on the canvas (draw-phase reads only).
        if (showGroundedShadow) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val breathSin = if (shouldAnimate) sin(smoothPhaseState.value) else 0f
                val jumpLift = (-tapJumpDp.value).coerceAtLeast(0f) / 14f
                val airborneFactor = if (isAirborne) 0.28f else 0f
                val scale = (1f - 0.05f * ((breathSin + 1f) * 0.5f) - airborneFactor - jumpLift * 0.22f)
                    .coerceIn(0.45f, 1.05f)
                val alpha = (0.17f - 0.025f * ((breathSin + 1f) * 0.5f) - (if (isAirborne) 0.07f else 0f) - jumpLift * 0.05f)
                    .coerceIn(0.05f, 0.20f)
                val shadowW = this.size.width * 0.56f * scale
                val shadowH = this.size.height * 0.085f * scale
                val topLeftX = (this.size.width - shadowW) / 2f
                val topLeftY = this.size.height * 0.875f - shadowH / 2f
                drawOval(
                    color = shadowColor.copy(alpha = alpha),
                    topLeft = Offset(topLeftX, topLeftY),
                    size = Size(shadowW, shadowH),
                )
            }
        }

        // Frameless transparent claymation character: crisp swap + GPU-only 60fps breathing/tilt/bounce.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    transformOrigin = TransformOrigin(0.5f, 0.86f)
                    val angle = smoothPhaseState.value
                    val breathWave = if (shouldAnimate) sin(angle) else 0f
                    val swayWave = if (shouldAnimate) cos(angle * 0.5f) else 0f
                    val breathNorm = (breathWave + 1f) * 0.5f

                    val floatAmp = when {
                        !shouldAnimate -> 0f
                        activeClip == MomoActionClip.CELEBRATE -> if (isAirborne) -5.5f else 0f
                        activeClip == MomoActionClip.WAVE -> -3.0f * breathNorm
                        activeClip == MomoActionClip.WATER -> -1.8f * breathNorm
                        activeClip == MomoActionClip.THINK -> -2.2f * breathNorm
                        activeClip == MomoActionClip.FOCUS -> -1.4f * breathNorm
                        else -> 0f
                    }
                    val bScaleX = when {
                        !shouldAnimate -> 1f
                        activeClip == MomoActionClip.CELEBRATE -> if (isAirborne) 0.97f else 1.025f
                        activeClip == MomoActionClip.FOCUS -> 0.99f + 0.024f * breathNorm
                        else -> 0.99f + 0.020f * breathNorm
                    }
                    val bScaleY = when {
                        !shouldAnimate -> 1f
                        activeClip == MomoActionClip.CELEBRATE -> if (isAirborne) 1.045f else 0.975f
                        activeClip == MomoActionClip.FOCUS -> 0.99f + 0.024f * breathNorm
                        else -> 0.986f + 0.028f * breathNorm
                    }
                    val tiltDeg = when {
                        !shouldAnimate -> 0f
                        activeClip == MomoActionClip.WAVE -> 2.1f * swayWave
                        activeClip == MomoActionClip.THINK -> 1.8f * swayWave
                        activeClip == MomoActionClip.WATER -> 1.4f * swayWave
                        activeClip == MomoActionClip.CELEBRATE -> 2.8f * swayWave
                        activeClip == MomoActionClip.FOCUS -> 1.1f * swayWave
                        else -> 0f
                    }

                    translationY = (floatAmp + tapJumpDp.value).dp.toPx()
                    rotationZ = tiltDeg
                    scaleX = tapScaleX.value * bScaleX
                    scaleY = tapScaleY.value * bScaleY
                },
            contentAlignment = Alignment.Center,
        ) {
            if (cachedBitmap != null) {
                Image(
                    bitmap = cachedBitmap,
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Image(
                    painter = painterResource(id = currentFrameRes),
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            // Only draw BOW accessory overlay; the mint green sprout is part of Momo's claymation art.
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

        // Sparkle & heart particle burst overlay on tap/celebrate (strictly draw-phase reads).
        if (interactiveBounce || celebrateBurstKey > 0) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val p = particleProgress.value
                if (p >= 0.99f) return@Canvas
                val alpha = (1f - p * p).coerceIn(0f, 1f)
                val origin = Offset(this.size.width * 0.5f, this.size.height * 0.42f)
                val baseDim = this.size.minDimension
                val travel = 0.20f + 0.85f * p
                DefaultTapParticles.forEach { particle ->
                    val dist = baseDim * particle.distanceFactor * travel
                    val center = Offset(
                        x = origin.x + cos(particle.angleRad) * dist,
                        y = origin.y + sin(particle.angleRad) * dist - (p * 10.dp.toPx()),
                    )
                    val radius = (particle.sizeDp * (0.65f + 0.55f * (1f - p))).dp.toPx()
                    if (particle.isHeart) {
                        drawTinyHeart(center, radius, particle.color, alpha)
                    } else {
                        drawSparkleStar(center, radius, particle.color, alpha)
                    }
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
