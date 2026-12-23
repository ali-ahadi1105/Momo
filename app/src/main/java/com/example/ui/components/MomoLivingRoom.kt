package com.example.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import java.util.Calendar
import kotlin.math.sin

enum class RoomTimeOfDay(val label: String) {
    MORNING("Morning Sun"),
    AFTERNOON("Bright Day"),
    EVENING("Golden Hour"),
    NIGHT("Starlit Night");

    companion object {
        fun fromHour(hour: Int): RoomTimeOfDay = when (hour) {
            in 6..11 -> MORNING
            in 12..16 -> AFTERNOON
            in 17..20 -> EVENING
            else -> NIGHT
        }

        fun current(): RoomTimeOfDay = fromHour(Calendar.getInstance().get(Calendar.HOUR_OF_DAY))
    }
}

data class RoomDecorItem(
    val id: String,
    val title: String,
    val unlockHint: String,
    val unlocked: Boolean,
)

data class RoomDecorState(
    val timeOfDay: RoomTimeOfDay,
    val items: List<RoomDecorItem>,
) {
    val unlockedCount: Int get() = items.count { it.unlocked }
    val totalCount: Int get() = items.size
    fun has(id: String): Boolean = items.any { it.id == id && it.unlocked }

    companion object {
        fun compute(
            level: Int,
            xp: Long,
            streakDays: Long,
            blooms: Long,
            waterCups: Long,
            sessionCount: Int,
            completedHabitsCount: Int,
            hourOfDay: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY),
        ): RoomDecorState = RoomDecorState(
            timeOfDay = RoomTimeOfDay.fromHour(hourOfDay),
            items = listOf(
                RoomDecorItem("rug", "Pastel Rug", "Always cozy beneath Momo", unlocked = true),
                RoomDecorItem("plant", "Potted Sprout", "Complete 1 habit or reach a 1-day streak", unlocked = completedHabitsCount >= 1 || streakDays >= 1L),
                RoomDecorItem("lamp", "Warm Desk Lamp", "Finish 1 focus session or earn 25 XP", unlocked = sessionCount >= 1 || xp >= 25L),
                RoomDecorItem("teacup", "Steaming Teacup", "Drink 2+ cups of water today", unlocked = waterCups >= 2L),
                RoomDecorItem("bookshelf", "Mini Bookshelf", "Reach Level 2 or finish 3 sessions", unlocked = level >= 2 || sessionCount >= 3),
                RoomDecorItem("lights", "Fairy Lights", "Reach a 3-day streak or 3 garden blooms", unlocked = streakDays >= 3L || blooms >= 3L),
            ),
        )
    }
}

/**
 * Open, frameless living room backdrop that blends seamlessly into the Home Dashboard surface.
 * Lights up according to the real time of day and grows richer as Momo unlocks cozy room decor.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MomoLivingRoomStage(
    decorState: RoomDecorState,
    equippedAccessory: String,
    motionState: MomoMotionState,
    gentleMode: Boolean,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    var showRoomSheet by remember { mutableStateOf(false) }
    val bgColor = MaterialTheme.colorScheme.background
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondaryContainer
    val tertiary = MaterialTheme.colorScheme.tertiary

    val transition = rememberInfiniteTransition(label = "momo_room_ambient")
    val shimmerState = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "room_shimmer",
    )
    val driftState = transition.animateFloat(
        initialValue = 0f,
        targetValue = 6.28318f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "room_drift",
    )

    val (skyTop, skyBottom, roomGlow) = when (decorState.timeOfDay) {
        RoomTimeOfDay.MORNING -> Triple(Color(0xFFCDE9FF), Color(0xFFFFF3DC), Color(0xFFFFE5B8))
        RoomTimeOfDay.AFTERNOON -> Triple(Color(0xFFD6EEFF), Color(0xFFEAF7FF), Color(0xFFFFF1CE))
        RoomTimeOfDay.EVENING -> Triple(Color(0xFFE7B8EE), Color(0xFFFFCEB4), Color(0xFFFFC19E))
        RoomTimeOfDay.NIGHT -> Triple(Color(0xFF282B54), Color(0xFF47407A), Color(0xFFFFDDA0))
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(228.dp)
            .testTag("momo_living_room"),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val shimmer = shimmerState.value
            val drift = driftState.value
            val w = size.width
            val h = size.height

            // Soft open-air atmospheric glow fading gently into screen background (no hard box/frame!)
            drawRect(
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color.Transparent,
                        roomGlow.copy(alpha = if (decorState.timeOfDay == RoomTimeOfDay.NIGHT) 0.14f else 0.22f),
                        secondary.copy(alpha = 0.26f),
                        bgColor.copy(alpha = 0.0f),
                    ),
                ),
            )

            // Soft curved wooden/pastel floor wash fading at both edges
            drawOval(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primary.copy(alpha = 0.10f),
                        Color.Transparent,
                    ),
                    center = Offset(w * 0.5f, h * 0.86f),
                    radius = w * 0.56f,
                ),
                topLeft = Offset(w * 0.02f, h * 0.68f),
                size = Size(w * 0.96f, h * 0.30f),
            )

            // Arched cozy window centered slightly left behind Momo
            val winW = 74.dp.toPx()
            val winH = 92.dp.toPx()
            val winX = w * 0.14f
            val winY = h * 0.13f
            val winPath = Path().apply {
                moveTo(winX, winY + winH)
                lineTo(winX, winY + winW / 2f)
                cubicTo(
                    winX, winY - 4f,
                    winX + winW, winY - 4f,
                    winX + winW, winY + winW / 2f,
                )
                lineTo(winX + winW, winY + winH)
                close()
            }
            drawPath(
                path = winPath,
                brush = Brush.verticalGradient(
                    colors = listOf(skyTop, skyBottom),
                    startY = winY,
                    endY = winY + winH,
                ),
            )
            drawPath(
                path = winPath,
                color = Color.White.copy(alpha = 0.65f),
                style = Stroke(width = 2.5.dp.toPx()),
            )
            // Window panes
            drawLine(
                color = Color.White.copy(alpha = 0.55f),
                start = Offset(winX + winW / 2f, winY + 2.dp.toPx()),
                end = Offset(winX + winW / 2f, winY + winH),
                strokeWidth = 2.dp.toPx(),
            )
            drawLine(
                color = Color.White.copy(alpha = 0.55f),
                start = Offset(winX, winY + winH * 0.56f),
                end = Offset(winX + winW, winY + winH * 0.56f),
                strokeWidth = 2.dp.toPx(),
            )

            // Moon & stars at night, sunbeam during day
            if (decorState.timeOfDay == RoomTimeOfDay.NIGHT) {
                drawCircle(
                    color = Color(0xFFFFF0B8),
                    radius = 9.dp.toPx(),
                    center = Offset(winX + winW * 0.32f, winY + winH * 0.28f),
                )
                drawCircle(
                    color = skyTop,
                    radius = 7.dp.toPx(),
                    center = Offset(winX + winW * 0.38f, winY + winH * 0.24f),
                )
                val starAlpha = 0.45f + 0.5f * shimmer
                drawCircle(Color.White.copy(alpha = starAlpha), 2.dp.toPx(), Offset(winX + winW * 0.72f, winY + winH * 0.24f))
                drawCircle(Color.White.copy(alpha = 1f - starAlpha * 0.5f), 1.6.dp.toPx(), Offset(winX + winW * 0.64f, winY + winH * 0.40f))
                drawCircle(Color.White.copy(alpha = starAlpha), 1.8.dp.toPx(), Offset(winX + winW * 0.28f, winY + winH * 0.72f))
            } else {
                val beamPath = Path().apply {
                    moveTo(winX + winW * 0.2f, winY + winH)
                    lineTo(winX + winW, winY + winH)
                    lineTo(w * 0.56f, h * 0.94f)
                    lineTo(w * 0.22f, h * 0.94f)
                    close()
                }
                drawPath(
                    path = beamPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            roomGlow.copy(alpha = 0.20f + 0.08f * shimmer),
                            Color.Transparent,
                        ),
                        startY = winY + winH,
                        endY = h * 0.94f,
                    ),
                )
            }

            // 1. Fairy lights (unlocked at streak >= 3 or blooms >= 3)
            if (decorState.has("lights")) {
                val wirePath = Path().apply {
                    moveTo(w * 0.04f, h * 0.08f)
                    quadraticTo(w * 0.50f, h * 0.22f, w * 0.96f, h * 0.08f)
                }
                drawPath(wirePath, color = primary.copy(alpha = 0.30f), style = Stroke(width = 1.5.dp.toPx()))
                val bulbs = listOf(0.14f, 0.28f, 0.42f, 0.58f, 0.72f, 0.86f)
                bulbs.forEachIndexed { idx, bx ->
                    val t = bx
                    val by = (1 - t) * (1 - t) * h * 0.08f + 2 * (1 - t) * t * h * 0.22f + t * t * h * 0.08f
                    val pulse = 0.55f + 0.45f * sin(drift + idx * 1.1f).coerceIn(-1f, 1f) * 0.5f + 0.25f
                    val bulbColor = if (idx % 2 == 0) Color(0xFFFFDE8A) else tertiary
                    drawCircle(bulbColor.copy(alpha = 0.26f * pulse), 9.dp.toPx(), Offset(w * bx, by + 3.dp.toPx()))
                    drawCircle(bulbColor.copy(alpha = 0.95f), 3.6.dp.toPx(), Offset(w * bx, by + 3.dp.toPx()))
                }
            }

            // 2. Mini bookshelf on right wall (level >= 2 or sessions >= 3)
            if (decorState.has("bookshelf")) {
                val sx = w * 0.72f
                val sy = h * 0.30f
                val sw = 62.dp.toPx()
                drawRoundRect(
                    color = Color(0xFFD9BFA7).copy(alpha = 0.85f),
                    topLeft = Offset(sx, sy + 20.dp.toPx()),
                    size = Size(sw, 6.dp.toPx()),
                    cornerRadius = CornerRadius(4.dp.toPx()),
                )
                val bookColors = listOf(Color(0xFFB5A4F5), Color(0xFFF3A6B8), Color(0xFF9ADBB8), Color(0xFFFFD19B))
                bookColors.forEachIndexed { i, bc ->
                    val bh = (16 + (i % 2) * 5).dp.toPx()
                    drawRoundRect(
                        color = bc,
                        topLeft = Offset(sx + 6.dp.toPx() + i * 11.dp.toPx(), sy + 20.dp.toPx() - bh),
                        size = Size(9.dp.toPx(), bh),
                        cornerRadius = CornerRadius(2.dp.toPx()),
                    )
                }
            }

            // 3. Soft pastel rug underneath Momo (always unlocked)
            drawOval(
                color = secondary.copy(alpha = 0.65f),
                topLeft = Offset(w * 0.22f, h * 0.74f),
                size = Size(w * 0.56f, h * 0.19f),
            )
            drawOval(
                color = primary.copy(alpha = 0.16f),
                topLeft = Offset(w * 0.27f, h * 0.765f),
                size = Size(w * 0.46f, h * 0.14f),
            )

            // 4. Potted sprout on left floor (habits >= 1 or streak >= 1)
            if (decorState.has("plant")) {
                val px = w * 0.14f
                val py = h * 0.76f
                drawRoundRect(
                    color = Color(0xFFE0A484),
                    topLeft = Offset(px - 11.dp.toPx(), py - 10.dp.toPx()),
                    size = Size(22.dp.toPx(), 18.dp.toPx()),
                    cornerRadius = CornerRadius(6.dp.toPx()),
                )
                drawLine(
                    color = Color(0xFF5FB886),
                    start = Offset(px, py - 10.dp.toPx()),
                    end = Offset(px, py - 24.dp.toPx()),
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round,
                )
                drawOval(
                    color = Color(0xFF7FD9A8),
                    topLeft = Offset(px - 12.dp.toPx(), py - 30.dp.toPx()),
                    size = Size(12.dp.toPx(), 8.dp.toPx()),
                )
                drawOval(
                    color = Color(0xFF63C992),
                    topLeft = Offset(px, py - 30.dp.toPx()),
                    size = Size(12.dp.toPx(), 8.dp.toPx()),
                )
            }

            // 5. Warm glowing desk lamp on right floor (sessions >= 1 or xp >= 25)
            if (decorState.has("lamp")) {
                val lx = w * 0.84f
                val ly = h * 0.76f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFFFFE29A).copy(alpha = 0.42f + 0.14f * shimmer),
                            Color.Transparent,
                        ),
                        center = Offset(lx, ly - 32.dp.toPx()),
                        radius = 38.dp.toPx(),
                    ),
                    radius = 38.dp.toPx(),
                    center = Offset(lx, ly - 32.dp.toPx()),
                )
                drawLine(
                    color = Color(0xFFBBA89B),
                    start = Offset(lx, ly),
                    end = Offset(lx, ly - 26.dp.toPx()),
                    strokeWidth = 3.dp.toPx(),
                    cap = StrokeCap.Round,
                )
                drawOval(
                    color = Color(0xFFBBA89B),
                    topLeft = Offset(lx - 10.dp.toPx(), ly - 2.dp.toPx()),
                    size = Size(20.dp.toPx(), 6.dp.toPx()),
                )
                val shade = Path().apply {
                    moveTo(lx - 11.dp.toPx(), ly - 40.dp.toPx())
                    lineTo(lx + 11.dp.toPx(), ly - 40.dp.toPx())
                    lineTo(lx + 15.dp.toPx(), ly - 24.dp.toPx())
                    lineTo(lx - 15.dp.toPx(), ly - 24.dp.toPx())
                    close()
                }
                drawPath(shade, color = Color(0xFFFFE6AE))
            }

            // 6. Steaming teacup beside rug (waterCups >= 2 today)
            if (decorState.has("teacup")) {
                val tx = w * 0.74f
                val ty = h * 0.81f
                drawRoundRect(
                    color = Color(0xFFFFF5EE),
                    topLeft = Offset(tx - 9.dp.toPx(), ty - 8.dp.toPx()),
                    size = Size(18.dp.toPx(), 13.dp.toPx()),
                    cornerRadius = CornerRadius(5.dp.toPx()),
                )
                drawCircle(
                    color = Color(0xFFFFF5EE),
                    radius = 4.dp.toPx(),
                    center = Offset(tx + 9.dp.toPx(), ty - 2.dp.toPx()),
                    style = Stroke(width = 2.dp.toPx()),
                )
                val steamLift = shimmer * 6.dp.toPx()
                drawLine(
                    color = Color.White.copy(alpha = 0.55f * (1f - shimmer * 0.5f)),
                    start = Offset(tx - 2.dp.toPx(), ty - 11.dp.toPx() - steamLift),
                    end = Offset(tx + 1.dp.toPx(), ty - 19.dp.toPx() - steamLift),
                    strokeWidth = 2.dp.toPx(),
                    cap = StrokeCap.Round,
                )
            }

            // Gentle floating ambient dust motes / soft sparkles
            for (i in 0 until 4) {
                val mx = w * (0.20f + i * 0.20f) + sin(drift + i * 1.7f) * 8.dp.toPx()
                val my = h * (0.25f + (i % 2) * 0.22f) + sin(drift * 0.7f + i) * 6.dp.toPx()
                drawCircle(
                    color = (if (gentleMode) Color(0xFFB5A4F5) else Color(0xFFFFE59D)).copy(alpha = 0.45f),
                    radius = (2.2f + (i % 2) * 1.2f).dp.toPx(),
                    center = Offset(mx, my),
                )
            }
        }

        // Subtle room decor pill top-right
        Surface(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 6.dp, end = 4.dp)
                .clickable { showRoomSheet = true }
                .testTag("room_decor_button"),
            shape = CircleShape,
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.82f),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Outlined.AutoAwesome,
                    contentDescription = "Room decor",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(13.dp),
                )
                Text(
                    text = "${decorState.unlockedCount}/${decorState.totalCount}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
        }

        // Momo living directly inside the open room stage
        MomoDynamicAvatar(
            drawableRes = com.example.R.drawable.momo_cut_wave_0,
            accessoryRaw = equippedAccessory,
            contentDescription = contentDescription,
            size = 184.dp,
            motionState = motionState,
            interactiveBounce = true,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 8.dp),
        )
    }

    if (showRoomSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showRoomSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Text(
                    text = "Momo's Cozy Room",
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = "${decorState.timeOfDay.label} · ${decorState.unlockedCount} of ${decorState.totalCount} items unlocked",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                decorState.items.forEach { item ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = if (item.unlocked) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = if (item.unlocked) Icons.Outlined.CheckCircle else Icons.Outlined.Lock,
                                contentDescription = null,
                                tint = if (item.unlocked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = item.unlockHint,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
