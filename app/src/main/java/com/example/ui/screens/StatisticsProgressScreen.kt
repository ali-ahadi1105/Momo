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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Insights
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.core.DateUtils
import com.example.core.EnergyInsightsEngine
import com.example.core.LocalMomoStrings
import com.example.data.FocusSession
import com.example.data.Habit
import com.example.data.StatsTimeframe
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.components.MomoDynamicAvatar
import com.example.ui.components.MomoMotionState
import com.example.ui.theme.LocalMomoColors
import com.example.ui.theme.MomoMetricStyle
import com.example.ui.theme.MomoMonoLabelStyle

@Composable
fun StatisticsProgressScreen(
    profile: UserProfile?,
    habits: List<Habit>,
    sessions: List<FocusSession>,
    insightState: UiState<String>,
    onRefreshInsight: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val momoColors = LocalMomoColors.current
    val s = LocalMomoStrings.current
    var timeframe by remember { mutableStateOf(StatsTimeframe.WEEKLY) }
    val today = remember { DateUtils.todayDateKey() }

    val summary = remember(sessions, habits, timeframe, today) {
        DateUtils.computeStatsSummary(sessions, habits, timeframe, today)
    }
    val waterToday = if (profile?.waterDateKey == today) profile.waterCups.toInt() else 0
    val waterGoal = profile?.waterGoalCups?.toInt()?.coerceAtLeast(1) ?: 8
    val energyPatterns = remember(sessions, habits, waterToday, waterGoal, profile?.currentMood, today) {
        EnergyInsightsEngine.computePatterns(
            sessions = sessions,
            habits = habits,
            waterCups = waterToday,
            waterGoal = waterGoal,
            currentMood = profile?.currentMood.orEmpty(),
            todayKey = today,
        )
    }

    val consistencyPercent = if (summary.totalHabits == 0) {
        0
    } else {
        (summary.habitsDoneToday * 100) / summary.totalHabits
    }
    val streakDays = profile?.streakDays?.toInt() ?: 0
    val maxBarMinutes = remember(summary.bars) {
        (summary.bars.maxOfOrNull { it.minutes } ?: 0).coerceAtLeast(30)
    }
    val deltaText = summary.comparisonDeltaPercent?.let { delta ->
        val prefix = if (delta >= 0) "+" else ""
        val unit = when (timeframe) {
            StatsTimeframe.DAILY -> if (s.isRtl) "نسبت به دیروز" else "vs yesterday"
            StatsTimeframe.WEEKLY -> if (s.isRtl) "نسبت به هفته قبل" else "vs prev 7d"
            StatsTimeframe.MONTHLY -> if (s.isRtl) "این هفته" else "this week"
        }
        "$prefix$delta% $unit"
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
                            text = if (s.isRtl) "ریتم شما" else "Your Rhythm",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = s.statsTitle,
                            style = MaterialTheme.typography.headlineLarge,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = momoColors.accentContainer,
                    ) {
                        Text(
                            text = summary.rangeLabel,
                            style = MomoMonoLabelStyle,
                            color = momoColors.onAccentContainer,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                }
            }

            // Timeframe Tabs
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Row(
                        modifier = Modifier.padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        StatsTimeframe.entries.forEach { tab ->
                            val selected = timeframe == tab
                            val label = when (tab) {
                                StatsTimeframe.DAILY -> s.statsDaily
                                StatsTimeframe.WEEKLY -> s.statsWeekly
                                StatsTimeframe.MONTHLY -> s.statsMonthly
                            }
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(CircleShape)
                                    .clickable { timeframe = tab }
                                    .testTag("stats_tab_${tab.name.lowercase()}"),
                                shape = CircleShape,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainer,
                            ) {
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(vertical = 12.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Key Metrics Grid
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = s.statsFocusTime,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                            )
                            Text(
                                text = DateUtils.formatMinutesAsHoursMinutes(summary.totalFocusMinutes),
                                style = MomoMetricStyle,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.testTag("stats_total_focus_value"),
                            )
                            Text(
                                text = deltaText ?: "${summary.sessionCount} ${s.statsSessions}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                                modifier = Modifier.testTag("stats_delta_label"),
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(24.dp),
                        color = momoColors.successContainer,
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = s.statsHabitsCompleted,
                                style = MaterialTheme.typography.labelSmall,
                                color = momoColors.onSuccessContainer,
                            )
                            Text(
                                text = "$consistencyPercent%",
                                style = MomoMetricStyle,
                                color = momoColors.onSuccessContainer,
                            )
                            Text(
                                text = "${streakDays}d ${s.streakLabel} · ${s.statsBestDay}: ${summary.bestLabel}",
                                style = MaterialTheme.typography.labelSmall,
                                color = momoColors.onSuccessContainer.copy(alpha = 0.85f),
                            )
                        }
                    }
                }
            }

            // Focus Minutes Pastel Bar Chart (Real Rolling Daily / 7-Day / 4-Week Monthly)
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = s.statsFocusTime,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "${summary.sessionCount} ${s.statsSessions}",
                                style = MomoMonoLabelStyle,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(152.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.Bottom,
                        ) {
                            summary.bars.forEachIndexed { idx, bar ->
                                val rawFraction = if (bar.minutes <= 0) {
                                    0.08f
                                } else {
                                    (bar.minutes.toFloat() / maxBarMinutes.toFloat()).coerceIn(0.14f, 1f)
                                }
                                val heightFraction by animateFloatAsState(
                                    targetValue = rawFraction,
                                    animationSpec = tween(durationMillis = 420),
                                    label = "bar_$idx",
                                )
                                val barColor: Color = when {
                                    bar.isHighlighted -> MaterialTheme.colorScheme.primary
                                    bar.minutes == 0 -> MaterialTheme.colorScheme.surfaceContainer
                                    idx % 3 == 0 -> momoColors.brandPurple
                                    idx % 3 == 1 -> momoColors.success
                                    else -> momoColors.accent
                                }

                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Bottom,
                                ) {
                                    if (bar.minutes > 0) {
                                        Text(
                                            text = "${bar.minutes}m",
                                            style = MomoMonoLabelStyle,
                                            color = if (bar.isHighlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(bottom = 4.dp),
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .weight(1f),
                                        contentAlignment = Alignment.BottomCenter,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .fillMaxHeight(heightFraction)
                                                .clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp, bottomStart = 4.dp, bottomEnd = 4.dp))
                                                .background(barColor),
                                        )
                                    }
                                    Text(
                                        text = bar.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (bar.isHighlighted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(top = 6.dp),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // AI Weekly Insight Card
            item {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = momoColors.accentContainer,
                ) {
                    Row(
                        modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 16.dp, end = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        MomoDynamicAvatar(
                            drawableRes = R.drawable.momo_cut_celebrate_0,
                            accessoryRaw = profile?.equippedAccessory.orEmpty(),
                            contentDescription = stringResource(R.string.cd_momo_waving),
                            size = 92.dp,
                            motionState = MomoMotionState.CELEBRATING,
                            interactiveBounce = true,
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.AutoAwesome,
                                    contentDescription = null,
                                    tint = momoColors.onAccentContainer,
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = if (s.isRtl) "تحلیل هفتگی مومو" else "Momo's weekly insight",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = momoColors.onAccentContainer,
                                )
                            }
                            when (insightState) {
                                is UiState.Loading -> {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    ) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                            color = momoColors.onAccentContainer,
                                        )
                                        Text(
                                            text = if (s.isRtl) "در حال بررسی ریتم شما..." else "Gathering your rhythm...",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = momoColors.onAccentContainer,
                                        )
                                    }
                                }
                                is UiState.Success -> {
                                    Text(
                                        text = insightState.data,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = momoColors.onAccentContainer.copy(alpha = 0.9f),
                                    )
                                }
                                is UiState.Error -> {
                                    Text(
                                        text = insightState.message,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.error,
                                    )
                                }
                            }
                        }
                        IconButton(
                            onClick = onRefreshInsight,
                            modifier = Modifier.testTag("refresh_insight_button"),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = stringResource(R.string.cd_refresh_insight),
                                tint = momoColors.onAccentContainer,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }

            // Personal Energy Patterns (Real correlations from user sessions, habits & water)
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Insights,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(20.dp),
                    )
                    Text(
                        text = "Energy Patterns",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
            }

            items(energyPatterns.size) { index ->
                val pattern = energyPatterns[index]
                val cardColor = when (index % 3) {
                    0 -> MaterialTheme.colorScheme.surfaceContainerLow
                    1 -> momoColors.successContainer.copy(alpha = 0.65f)
                    else -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                }
                val badgeBg = when (index % 3) {
                    0 -> MaterialTheme.colorScheme.surfaceContainerHigh
                    1 -> momoColors.successContainer
                    else -> MaterialTheme.colorScheme.primaryContainer
                }
                val badgeFg = when (index % 3) {
                    0 -> MaterialTheme.colorScheme.primary
                    1 -> momoColors.onSuccessContainer
                    else -> MaterialTheme.colorScheme.onPrimaryContainer
                }
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("energy_pattern_${pattern.id}"),
                    shape = RoundedCornerShape(20.dp),
                    color = cardColor,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = pattern.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                            Surface(
                                shape = CircleShape,
                                color = badgeBg,
                            ) {
                                Text(
                                    text = pattern.badge,
                                    style = MomoMonoLabelStyle,
                                    color = badgeFg,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }
                        Text(
                            text = pattern.summary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}
