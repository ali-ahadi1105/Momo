package com.example.core

import com.example.data.FocusMode
import com.example.data.FocusSession
import com.example.data.Habit
import java.util.Calendar

data class EnergyPatternCard(
    val id: String,
    val title: String,
    val summary: String,
    val badge: String,
)

/**
 * Pure analytics engine discovering personal energy, soundscape, hydration, and timing correlations
 * strictly from the user's real recorded sessions, habits, and mood data.
 */
object EnergyInsightsEngine {

    fun computePatterns(
        sessions: List<FocusSession>,
        habits: List<Habit>,
        waterCups: Int,
        waterGoal: Int,
        currentMood: String,
        todayKey: String = DateUtils.todayDateKey(),
    ): List<EnergyPatternCard> {
        val focusSessions = sessions.filter { it.mode == FocusMode.POMODORO.name && it.durationMinutes > 0 }
        if (focusSessions.size < 2) {
            return listOf(
                EnergyPatternCard(
                    id = "starter",
                    title = "Patterns unlock as you focus",
                    summary = "Finish at least 2 focus sessions and Momo will discover your best time window and favorite calming sound.",
                    badge = "${focusSessions.size}/2 sprints",
                )
            )
        }

        val cards = mutableListOf<EnergyPatternCard>()

        // 1. Best ambient soundscape (longest average focus sprint)
        val bySound = focusSessions
            .groupBy { AmbientSound.fromLabel(it.ambientSound).label }
            .mapValues { (_, list) -> list.map { it.durationMinutes }.average() }
        val topSound = bySound.maxByOrNull { it.value }
        if (topSound != null) {
            val mins = topSound.value.toInt().coerceAtLeast(1)
            cards.add(
                EnergyPatternCard(
                    id = "best_sound",
                    title = "Top focus sound: ${topSound.key}",
                    summary = "Your sprints with ${topSound.key} average $mins min — your calmest match so far.",
                    badge = "$mins min avg",
                )
            )
        }

        // 2. Best time-of-day window from real session timestamps
        val withHours = focusSessions.mapNotNull { session ->
            val millis = session.createdAt?.toDate()?.time ?: return@mapNotNull null
            val cal = Calendar.getInstance().apply { timeInMillis = millis }
            val hour = cal.get(Calendar.HOUR_OF_DAY)
            val bucket = when (hour) {
                in 5..11 -> "Morning"
                in 12..16 -> "Afternoon"
                in 17..21 -> "Evening"
                else -> "Night"
            }
            bucket to session.durationMinutes
        }
        if (withHours.isNotEmpty()) {
            val bestWindow = withHours
                .groupBy({ it.first }, { it.second })
                .maxByOrNull { (_, list) -> list.sum() }
            if (bestWindow != null) {
                val totalMin = bestWindow.value.sum()
                cards.add(
                    EnergyPatternCard(
                        id = "peak_window",
                        title = "Peak window: ${bestWindow.key}",
                        summary = "You logged $totalMin focus minutes during ${bestWindow.key.lowercase()} sessions.",
                        badge = "${bestWindow.value.size} sprints",
                    )
                )
            }
        }

        // 3. Weekly consistency & hydration link
        val last7Keys = (0 until 7).map { DateUtils.dateKeyDaysAgo(it, todayKey) }.toSet()
        val activeDays = focusSessions.map { it.dateKey }.filter { it in last7Keys }.toSet().size
        val habitsDoneToday = habits.count { it.completedDateKey == todayKey }
        val hydrationRatio = if (waterGoal <= 0) 0f else (waterCups.toFloat() / waterGoal.toFloat()).coerceIn(0f, 1f)
        val balanceSummary = when {
            hydrationRatio >= 0.75f && habitsDoneToday > 0 ->
                "Strong rhythm today: $waterCups/$waterGoal cups and $habitsDoneToday habit${if (habitsDoneToday == 1) "" else "s"} completed while feeling ${currentMood.lowercase()}."
            hydrationRatio < 0.5f ->
                "Active on $activeDays of the last 7 days. A cup of water before your next sprint can help keep energy steady."
            else ->
                "You showed up on $activeDays of the last 7 days while checking in as ${currentMood.lowercase()}."
        }
        cards.add(
            EnergyPatternCard(
                id = "rhythm",
                title = "Weekly energy rhythm",
                summary = balanceSummary,
                badge = "$activeDays/7 days",
            )
        )

        return cards
    }
}
