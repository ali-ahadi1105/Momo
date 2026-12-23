package com.example.data

import kotlinx.coroutines.flow.Flow

/**
 * Shared contract implemented by Firestore (signed-in users) and LocalGuestMomoDataSource (offline guest mode).
 */
interface MomoDataSource {
    val isGuestMode: Boolean

    fun observeProfile(): Flow<UserProfile?>
    fun observeHabits(): Flow<List<Habit>>
    fun observeTasks(): Flow<List<PlannerTask>>
    fun observeFocusSessions(): Flow<List<FocusSession>>
    fun observeChatMessages(): Flow<List<ChatMessage>>

    suspend fun ensureUserProfileInitialized(selectedGoals: List<String>): Result<Unit>
    suspend fun updateProfileDetails(displayName: String, waterGoalCups: Int): Result<Unit>
    suspend fun logWaterCup(currentProfile: UserProfile): Result<Unit>
    suspend fun updateMood(mood: MoodOption): Result<Unit>
    suspend fun equipAccessory(accessory: WardrobeAccessory): Result<Unit>

    suspend fun addHabit(title: String, subtitle: String, iconKey: HabitIconKey): Result<Unit>
    suspend fun updateHabit(habitId: String, title: String, subtitle: String, iconKey: HabitIconKey): Result<Unit>
    suspend fun toggleHabit(habit: Habit, currentProfile: UserProfile?): Result<Unit>
    suspend fun deleteHabit(habitId: String): Result<Unit>

    suspend fun addTask(title: String, durationMinutes: Int, category: TaskCategory): Result<Unit>
    suspend fun updateTask(taskId: String, title: String, durationMinutes: Int, category: TaskCategory): Result<Unit>
    suspend fun toggleTaskStatus(task: PlannerTask): Result<Unit>
    suspend fun deleteTask(taskId: String): Result<Unit>

    suspend fun recordFocusSession(
        taskTitle: String,
        mode: FocusMode,
        durationMinutes: Int,
        ambientSound: String,
        currentProfile: UserProfile?,
    ): Result<Unit>

    suspend fun saveChatMessage(
        sender: String,
        text: String,
        suggestedTasks: List<SuggestedTaskItem> = emptyList(),
    ): Result<String>

    suspend fun applySuggestedPlan(messageId: String, tasks: List<SuggestedTaskItem>): Result<Unit>
}
