package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class MoodOption(val label: String) {
    CALM("Calm"),
    HAPPY("Happy"),
    TIRED("Tired"),
    FOCUSED("Focused");

    companion object {
        fun fromRaw(raw: String): MoodOption =
            entries.firstOrNull { it.name == raw } ?: CALM
    }
}

enum class HabitIconKey {
    STRETCH,
    EYE,
    BREATH,
    WATER,
    WALK,
    JOURNAL,
    READ,
    CUSTOM;

    companion object {
        fun fromRaw(raw: String): HabitIconKey =
            entries.firstOrNull { it.name == raw } ?: CUSTOM
    }
}

enum class TaskCategory(val label: String) {
    FOCUS("Focus"),
    BREAK("Break"),
    WELLNESS("Wellness"),
    ADMIN("Admin");

    companion object {
        fun fromRaw(raw: String): TaskCategory =
            entries.firstOrNull { it.name == raw } ?: FOCUS
    }
}

enum class TaskStatus {
    PENDING,
    DONE;

    companion object {
        fun fromRaw(raw: String): TaskStatus =
            entries.firstOrNull { it.name == raw } ?: PENDING
    }
}

enum class FocusMode(val label: String, val defaultMinutes: Int, val xpReward: Int) {
    POMODORO("Pomodoro", 25, 25),
    SHORT_BREAK("Short break", 5, 10),
    LONG_BREAK("Long break", 15, 15);

    companion object {
        fun fromRaw(raw: String): FocusMode =
            entries.firstOrNull { it.name == raw } ?: POMODORO
    }
}

enum class StatsTimeframe(val label: String) {
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
}

enum class WardrobeAccessory(val label: String, val unlockLevel: Int, val description: String) {
    SPROUT("Mint Sprout", 1, "Momo's signature tiny leaf"),
    BOW("Blush Bow", 2, "Soft pastel ribbon bow"),
    NONE("Classic Mochi", 1, "Minimal cozy look");

    companion object {
        fun fromRaw(raw: String): WardrobeAccessory =
            entries.firstOrNull { it.name == raw } ?: SPROUT
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "Friend",
    val goals: List<String> = emptyList(),
    val xp: Long = 0L,
    val level: Long = 1L,
    val streakDays: Long = 0L,
    val waterCups: Long = 0L,
    val waterGoalCups: Long = 8L,
    val waterDateKey: String = "",
    val currentMood: String = MoodOption.CALM.name,
    val equippedAccessory: String = WardrobeAccessory.SPROUT.name,
    val blooms: Long = 1L,
    val lastActiveDateKey: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class Habit(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val subtitle: String = "",
    val iconKey: String = HabitIconKey.CUSTOM.name,
    val completedDateKey: String = "",
    val streakCount: Long = 0L,
    val xpReward: Long = 15L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class PlannerTask(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val durationMinutes: Long = 25L,
    val category: String = TaskCategory.FOCUS.name,
    val status: String = TaskStatus.PENDING.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FocusSession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val taskTitle: String = "",
    val mode: String = FocusMode.POMODORO.name,
    val durationMinutes: Long = 25L,
    val ambientSound: String = "Rainy Cafe",
    val xpEarned: Long = 25L,
    val dateKey: String = "",
    val dayOfWeek: Long = 1L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class SuggestedTaskItem(
    val title: String = "",
    val durationMinutes: Long = 25L,
    val category: String = TaskCategory.FOCUS.name,
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val sender: String = "USER",
    val text: String = "",
    val suggestedTasks: List<Map<String, Any>> = emptyList(),
    val planAdded: String = "NO",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun parsedSuggestedTasks(): List<SuggestedTaskItem> {
        return suggestedTasks.mapNotNull { entry ->
            val title = (entry["title"] as? String)?.trim().orEmpty()
            if (title.isEmpty()) return@mapNotNull null
            val duration = (entry["durationMinutes"] as? Number)?.toLong()?.coerceIn(1L, 240L) ?: 25L
            val category = TaskCategory.fromRaw((entry["category"] as? String).orEmpty()).name
            SuggestedTaskItem(title = title, durationMinutes = duration, category = category)
        }
    }
}
