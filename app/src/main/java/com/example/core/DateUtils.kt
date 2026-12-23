package com.example.core

import com.example.data.FocusMode
import com.example.data.FocusSession
import com.example.data.Habit
import com.example.data.StatsTimeframe
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt

data class StatsChartBar(
    val label: String,
    val minutes: Int,
    val isHighlighted: Boolean = false,
)

data class StatsSummary(
    val timeframe: StatsTimeframe,
    val totalFocusMinutes: Int,
    val sessionCount: Int,
    val comparisonDeltaPercent: Int?,
    val bestLabel: String,
    val habitsDoneToday: Int,
    val totalHabits: Int,
    val bars: List<StatsChartBar>,
    val rangeLabel: String,
    val filteredSessions: List<FocusSession>,
)

object DateUtils {
    private const val DATE_PATTERN = "yyyy-MM-dd"

    fun todayDateKey(): String {
        val sdf = SimpleDateFormat(DATE_PATTERN, Locale.US)
        return sdf.format(Calendar.getInstance().time)
    }

    fun dateKeyDaysAgo(daysAgo: Int, referenceDateKey: String = todayDateKey()): String {
        val cal = parseDateKey(referenceDateKey) ?: Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -daysAgo)
        return SimpleDateFormat(DATE_PATTERN, Locale.US).format(cal.time)
    }

    fun parseDateKey(dateKey: String): Calendar? {
        if (dateKey.length < 8) return null
        return try {
            val sdf = SimpleDateFormat(DATE_PATTERN, Locale.US).apply { isLenient = false }
            val date = sdf.parse(dateKey) ?: return null
            Calendar.getInstance().apply {
                time = date
                set(Calendar.HOUR_OF_DAY, 12)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
        } catch (_: Exception) {
            null
        }
    }

    /** Returns signed difference in calendar days: toDateKey - fromDateKey. */
    fun daysBetween(fromDateKey: String, toDateKey: String): Int? {
        val from = parseDateKey(fromDateKey) ?: return null
        val to = parseDateKey(toDateKey) ?: return null
        val diffMillis = to.timeInMillis - from.timeInMillis
        return (diffMillis.toDouble() / (24.0 * 60.0 * 60.0 * 1000.0)).roundToInt()
    }

    /**
     * Advances a daily wellness/focus streak deterministically:
     * - Same day activity keeps the current streak (at least 1).
     * - Consecutive next day increments streak by 1.
     * - Gap >= 2 days or blank lastActiveDateKey resets streak to 1.
     */
    fun computeUpdatedStreak(
        currentStreak: Long,
        lastActiveDateKey: String,
        todayKey: String = todayDateKey(),
    ): Pair<Long, String> {
        val safeCurrent = currentStreak.coerceAtLeast(0L)
        if (lastActiveDateKey == todayKey) {
            return maxOf(1L, safeCurrent) to todayKey
        }
        val diff = daysBetween(lastActiveDateKey, todayKey)
        val next = when {
            diff == 1 -> safeCurrent + 1L
            lastActiveDateKey.isBlank() -> maxOf(1L, safeCurrent)
            else -> 1L
        }
        return next.coerceIn(1L, 10000L) to todayKey
    }

    /** Returns 1 for Monday ... 7 for Sunday. */
    fun todayDayOfWeek(): Int {
        val cal = Calendar.getInstance()
        return when (cal.get(Calendar.DAY_OF_WEEK)) {
            Calendar.MONDAY -> 1
            Calendar.TUESDAY -> 2
            Calendar.WEDNESDAY -> 3
            Calendar.THURSDAY -> 4
            Calendar.FRIDAY -> 5
            Calendar.SATURDAY -> 6
            Calendar.SUNDAY -> 7
            else -> 1
        }
    }

    fun formatHeaderDate(): String {
        val sdf = SimpleDateFormat("EEEE, MMM d", Locale.US)
        return sdf.format(Calendar.getInstance().time)
    }

    fun formatWeekRange(todayKey: String = todayDateKey()): String {
        val end = parseDateKey(todayKey) ?: Calendar.getInstance()
        val start = (end.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -6) }
        val fmtStart = SimpleDateFormat("MMM d", Locale.US).format(start.time)
        val fmtEnd = if (start.get(Calendar.MONTH) == end.get(Calendar.MONTH)) {
            SimpleDateFormat("d", Locale.US).format(end.time)
        } else {
            SimpleDateFormat("MMM d", Locale.US).format(end.time)
        }
        return "$fmtStart – $fmtEnd"
    }

    fun formatMonthRange(todayKey: String = todayDateKey()): String {
        val end = parseDateKey(todayKey) ?: Calendar.getInstance()
        val start = (end.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -27) }
        val fmt = SimpleDateFormat("MMM d", Locale.US)
        return "${fmt.format(start.time)} – ${fmt.format(end.time)}"
    }

    fun computeStatsSummary(
        sessions: List<FocusSession>,
        habits: List<Habit>,
        timeframe: StatsTimeframe,
        todayKey: String = todayDateKey(),
    ): StatsSummary {
        val pomodoroSessions = sessions.filter { it.mode == FocusMode.POMODORO.name }
        val habitsDoneToday = habits.count { it.completedDateKey == todayKey }

        return when (timeframe) {
            StatsTimeframe.DAILY -> {
                val todaySessions = sessions.filter { it.dateKey == todayKey }
                val todayPomos = todaySessions.filter { it.mode == FocusMode.POMODORO.name }
                val totalMins = todayPomos.sumOf { it.durationMinutes.toInt() }
                val yesterdayKey = dateKeyDaysAgo(1, todayKey)
                val yesterdayMins = pomodoroSessions
                    .filter { it.dateKey == yesterdayKey }
                    .sumOf { it.durationMinutes.toInt() }
                val delta = percentDelta(totalMins, yesterdayMins)
                val shortBreakMins = todaySessions.filter { it.mode == FocusMode.SHORT_BREAK.name }
                    .sumOf { it.durationMinutes.toInt() }
                val longBreakMins = todaySessions.filter { it.mode == FocusMode.LONG_BREAK.name }
                    .sumOf { it.durationMinutes.toInt() }
                val bars = listOf(
                    StatsChartBar("Focus", totalMins, isHighlighted = totalMins > 0),
                    StatsChartBar("Short", shortBreakMins, isHighlighted = false),
                    StatsChartBar("Long", longBreakMins, isHighlighted = false),
                )
                StatsSummary(
                    timeframe = timeframe,
                    totalFocusMinutes = totalMins,
                    sessionCount = todaySessions.size,
                    comparisonDeltaPercent = delta,
                    bestLabel = if (totalMins > 0) "Today" else "—",
                    habitsDoneToday = habitsDoneToday,
                    totalHabits = habits.size,
                    bars = bars,
                    rangeLabel = todayKey,
                    filteredSessions = todaySessions,
                )
            }

            StatsTimeframe.WEEKLY -> {
                val windowKeys = (6 downTo 0).map { dateKeyDaysAgo(it, todayKey) }
                val prevWindowKeys = (13 downTo 7).map { dateKeyDaysAgo(it, todayKey) }.toSet()
                val windowSet = windowKeys.toSet()

                val windowSessions = sessions.filter { it.dateKey in windowSet }
                val windowPomos = windowSessions.filter { it.mode == FocusMode.POMODORO.name }
                val totalMins = windowPomos.sumOf { it.durationMinutes.toInt() }
                val prevMins = pomodoroSessions.filter { it.dateKey in prevWindowKeys }
                    .sumOf { it.durationMinutes.toInt() }

                val dayFmt = SimpleDateFormat("EEE", Locale.US)
                val bars = windowKeys.map { key ->
                    val cal = parseDateKey(key)
                    val label = if (cal != null) dayFmt.format(cal.time) else key.takeLast(2)
                    val mins = windowPomos.filter { it.dateKey == key }.sumOf { it.durationMinutes.toInt() }
                    StatsChartBar(label = label, minutes = mins, isHighlighted = key == todayKey)
                }
                val best = bars.maxByOrNull { it.minutes }?.takeIf { it.minutes > 0 }?.label ?: "—"

                StatsSummary(
                    timeframe = timeframe,
                    totalFocusMinutes = totalMins,
                    sessionCount = windowSessions.size,
                    comparisonDeltaPercent = percentDelta(totalMins, prevMins),
                    bestLabel = best,
                    habitsDoneToday = habitsDoneToday,
                    totalHabits = habits.size,
                    bars = bars,
                    rangeLabel = formatWeekRange(todayKey),
                    filteredSessions = windowSessions,
                )
            }

            StatsTimeframe.MONTHLY -> {
                val bucketKeys = (0 until 4).map { weekOffset ->
                    // 0 = oldest (days 27..21 ago), 3 = newest (days 6..0 ago)
                    val endAgo = (3 - weekOffset) * 7
                    ((endAgo + 6) downTo endAgo).map { dateKeyDaysAgo(it, todayKey) }.toSet()
                }
                val monthKeys = bucketKeys.flatten().toSet()
                val monthSessions = sessions.filter { it.dateKey in monthKeys }
                val monthPomos = monthSessions.filter { it.mode == FocusMode.POMODORO.name }
                val totalMins = monthPomos.sumOf { it.durationMinutes.toInt() }

                val bars = bucketKeys.mapIndexed { idx, keys ->
                    val mins = monthPomos.filter { it.dateKey in keys }.sumOf { it.durationMinutes.toInt() }
                    StatsChartBar(
                        label = "W${idx + 1}",
                        minutes = mins,
                        isHighlighted = idx == 3,
                    )
                }
                val best = bars.maxByOrNull { it.minutes }?.takeIf { it.minutes > 0 }?.label ?: "—"
                val currentWeekMins = bars.lastOrNull()?.minutes ?: 0
                val prevWeekMins = bars.getOrNull(2)?.minutes ?: 0

                StatsSummary(
                    timeframe = timeframe,
                    totalFocusMinutes = totalMins,
                    sessionCount = monthSessions.size,
                    comparisonDeltaPercent = percentDelta(currentWeekMins, prevWeekMins),
                    bestLabel = best,
                    habitsDoneToday = habitsDoneToday,
                    totalHabits = habits.size,
                    bars = bars,
                    rangeLabel = formatMonthRange(todayKey),
                    filteredSessions = monthSessions,
                )
            }
        }
    }

    fun percentDelta(current: Int, previous: Int): Int? {
        if (current == 0 && previous == 0) return null
        if (previous <= 0) return 100
        return (((current - previous).toDouble() / previous.toDouble()) * 100.0).roundToInt()
    }

    fun greetingForCurrentHour(): String {
        return when (Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) {
            in 5..11 -> "Good morning"
            in 12..16 -> "Good afternoon"
            in 17..21 -> "Good evening"
            else -> "Cozy late night"
        }
    }

    fun formatTimer(totalSeconds: Int): String {
        val safe = totalSeconds.coerceAtLeast(0)
        val mins = safe / 60
        val secs = safe % 60
        return String.format(Locale.US, "%02d:%02d", mins, secs)
    }

    fun formatMinutesAsHoursMinutes(totalMinutes: Int): String {
        val safe = totalMinutes.coerceAtLeast(0)
        val h = safe / 60
        val m = safe % 60
        return when {
            h > 0 && m > 0 -> "${h}h ${m}m"
            h > 0 -> "${h}h"
            else -> "${m}m"
        }
    }

    fun xpThresholdForLevel(level: Int): Int {
        return level.coerceAtLeast(1) * 350
    }

    fun levelFromXp(xp: Int): Int {
        val safe = xp.coerceAtLeast(0)
        return (safe / 350) + 1
    }

    fun xpIntoCurrentLevel(xp: Int): Int {
        return xp.coerceAtLeast(0) % 350
    }

    fun xpToNextLevel(xp: Int): Int {
        return 350 - xpIntoCurrentLevel(xp)
    }

    fun levelTitle(level: Int): String = when {
        level <= 1 -> "Tiny Seed"
        level == 2 -> "Morning Dew"
        level == 3 -> "Soft Clover"
        level == 4 -> "Lavender Sprout"
        level == 5 -> "Sunlit Bloom"
        level == 6 -> "Calm Meadow"
        else -> "Garden Sage"
    }
}
