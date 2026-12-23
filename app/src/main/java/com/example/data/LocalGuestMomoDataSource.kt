package com.example.data

import android.content.Context
import android.content.SharedPreferences
import com.example.core.DateUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * 100% offline/local-only storage backed by SharedPreferences JSON for Guest Mode.
 * Never calls Firebase Auth or Firestore.
 */
class LocalGuestMomoDataSource(
    context: Context,
) : MomoDataSource {

    override val isGuestMode: Boolean = true

    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val profileFlow = MutableStateFlow<UserProfile?>(null)
    private val habitsFlow = MutableStateFlow<List<Habit>>(emptyList())
    private val tasksFlow = MutableStateFlow<List<PlannerTask>>(emptyList())
    private val sessionsFlow = MutableStateFlow<List<FocusSession>>(emptyList())
    private val chatFlow = MutableStateFlow<List<ChatMessage>>(emptyList())

    init {
        reloadAll()
    }

    override fun observeProfile(): Flow<UserProfile?> = profileFlow.asStateFlow()
    override fun observeHabits(): Flow<List<Habit>> = habitsFlow.asStateFlow()
    override fun observeTasks(): Flow<List<PlannerTask>> = tasksFlow.asStateFlow()
    override fun observeFocusSessions(): Flow<List<FocusSession>> = sessionsFlow.asStateFlow()
    override fun observeChatMessages(): Flow<List<ChatMessage>> = chatFlow.asStateFlow()

    private fun reloadAll() {
        profileFlow.value = readProfile()
        habitsFlow.value = readHabits()
        tasksFlow.value = readTasks()
        sessionsFlow.value = readSessions()
        chatFlow.value = readChatMessages()
    }

    override suspend fun ensureUserProfileInitialized(selectedGoals: List<String>): Result<Unit> {
        val today = DateUtils.todayDateKey()
        val existing = readProfile()
        if (existing == null) {
            val profile = UserProfile(
                id = GUEST_UID,
                userId = GUEST_UID,
                displayName = "Guest",
                goals = selectedGoals.take(3).ifEmpty { listOf("focus", "habits") },
                xp = 0L,
                level = 1L,
                streakDays = 0L,
                waterCups = 0L,
                waterGoalCups = 8L,
                waterDateKey = today,
                currentMood = MoodOption.CALM.name,
                equippedAccessory = WardrobeAccessory.SPROUT.name,
                blooms = 1L,
                lastActiveDateKey = "",
            )
            writeProfile(profile)
            if (readHabits().isEmpty()) {
                val starters = listOf(
                    Habit(
                        id = "guest_habit_0",
                        userId = GUEST_UID,
                        title = "Morning shoulder stretch",
                        subtitle = "5 min · Morning",
                        iconKey = HabitIconKey.STRETCH.name,
                        xpReward = 15L,
                    ),
                    Habit(
                        id = "guest_habit_1",
                        userId = GUEST_UID,
                        title = "20-20-20 eye break",
                        subtitle = "Every hour · Gentle",
                        iconKey = HabitIconKey.EYE.name,
                        xpReward = 15L,
                    ),
                    Habit(
                        id = "guest_habit_2",
                        userId = GUEST_UID,
                        title = "Box breathing reset",
                        subtitle = "3 min · Afternoon",
                        iconKey = HabitIconKey.BREATH.name,
                        xpReward = 15L,
                    ),
                )
                writeHabits(starters)
            }
            if (readTasks().isEmpty()) {
                writeTasks(
                    listOf(
                        PlannerTask(
                            id = "guest_task_0",
                            userId = GUEST_UID,
                            title = "Plan today's calm focus sprint",
                            durationMinutes = 25L,
                            category = TaskCategory.FOCUS.name,
                            status = TaskStatus.PENDING.name,
                        )
                    )
                )
            }
        } else if (existing.waterDateKey != today) {
            writeProfile(existing.copy(waterCups = 0L, waterDateKey = today))
        }
        reloadAll()
        return Result.success(Unit)
    }

    override suspend fun updateProfileDetails(displayName: String, waterGoalCups: Int): Result<Unit> {
        val cleanName = displayName.trim().take(60).ifBlank { "Guest" }
        val safeGoal = waterGoalCups.coerceIn(4, 16).toLong()
        val current = profileFlow.value ?: return Result.failure(IllegalStateException("Profile missing"))
        writeProfile(current.copy(displayName = cleanName, waterGoalCups = safeGoal))
        return Result.success(Unit)
    }

    override suspend fun logWaterCup(currentProfile: UserProfile): Result<Unit> {
        val today = DateUtils.todayDateKey()
        val baseCups = if (currentProfile.waterDateKey == today) currentProfile.waterCups else 0L
        val goal = currentProfile.waterGoalCups.coerceIn(1L, 20L)
        val nextCups = (baseCups + 1L).coerceAtMost(20L)
        val gainedXp = if (baseCups < goal) 10L else 0L
        val nextXp = currentProfile.xp + gainedXp
        val nextLevel = DateUtils.levelFromXp(nextXp.toInt()).toLong()
        val nextBlooms = maxOf(currentProfile.blooms, nextLevel)
        val (nextStreak, activeDate) = DateUtils.computeUpdatedStreak(
            currentStreak = currentProfile.streakDays,
            lastActiveDateKey = currentProfile.lastActiveDateKey,
            todayKey = today,
        )
        writeProfile(
            currentProfile.copy(
                waterCups = nextCups,
                waterDateKey = today,
                xp = nextXp,
                level = nextLevel,
                blooms = nextBlooms,
                streakDays = nextStreak,
                lastActiveDateKey = activeDate,
            )
        )
        return Result.success(Unit)
    }

    override suspend fun updateMood(mood: MoodOption): Result<Unit> {
        val current = profileFlow.value ?: return Result.failure(IllegalStateException("Profile missing"))
        writeProfile(current.copy(currentMood = mood.name))
        return Result.success(Unit)
    }

    override suspend fun equipAccessory(accessory: WardrobeAccessory): Result<Unit> {
        val current = profileFlow.value ?: return Result.failure(IllegalStateException("Profile missing"))
        writeProfile(current.copy(equippedAccessory = accessory.name))
        return Result.success(Unit)
    }

    override suspend fun addHabit(title: String, subtitle: String, iconKey: HabitIconKey): Result<Unit> {
        val cleanTitle = title.trim().take(80)
        if (cleanTitle.isEmpty()) return Result.failure(IllegalArgumentException("Habit title cannot be blank."))
        val cleanSubtitle = subtitle.trim().take(80).ifEmpty { "Daily routine" }
        val next = habitsFlow.value + Habit(
            id = "guest_habit_${UUID.randomUUID().toString().take(8)}",
            userId = GUEST_UID,
            title = cleanTitle,
            subtitle = cleanSubtitle,
            iconKey = iconKey.name,
            completedDateKey = "",
            streakCount = 0L,
            xpReward = 15L,
        )
        writeHabits(next)
        return Result.success(Unit)
    }

    override suspend fun updateHabit(
        habitId: String,
        title: String,
        subtitle: String,
        iconKey: HabitIconKey,
    ): Result<Unit> {
        val cleanTitle = title.trim().take(80)
        if (cleanTitle.isEmpty()) return Result.failure(IllegalArgumentException("Habit title cannot be blank."))
        val cleanSubtitle = subtitle.trim().take(80).ifEmpty { "Daily routine" }
        val next = habitsFlow.value.map { h ->
            if (h.id == habitId) {
                h.copy(title = cleanTitle, subtitle = cleanSubtitle, iconKey = iconKey.name)
            } else {
                h
            }
        }
        writeHabits(next)
        return Result.success(Unit)
    }

    override suspend fun toggleHabit(habit: Habit, currentProfile: UserProfile?): Result<Unit> {
        val today = DateUtils.todayDateKey()
        val completing = habit.completedDateKey != today
        val nextDate = if (completing) today else ""
        val nextHabitStreak = if (completing) (habit.streakCount + 1L).coerceAtMost(10000L) else (habit.streakCount - 1L).coerceAtLeast(0L)
        writeHabits(
            habitsFlow.value.map { item ->
                if (item.id == habit.id) item.copy(completedDateKey = nextDate, streakCount = nextHabitStreak) else item
            }
        )
        if (currentProfile != null) {
            val delta = if (completing) habit.xpReward else -habit.xpReward
            val nextXp = (currentProfile.xp + delta).coerceAtLeast(0L)
            val nextLevel = DateUtils.levelFromXp(nextXp.toInt()).toLong()
            val nextBlooms = maxOf(currentProfile.blooms, nextLevel)
            val (nextStreak, activeDate) = if (completing) {
                DateUtils.computeUpdatedStreak(
                    currentStreak = currentProfile.streakDays,
                    lastActiveDateKey = currentProfile.lastActiveDateKey,
                    todayKey = today,
                )
            } else {
                currentProfile.streakDays to currentProfile.lastActiveDateKey
            }
            writeProfile(
                currentProfile.copy(
                    xp = nextXp,
                    level = nextLevel,
                    blooms = nextBlooms,
                    streakDays = nextStreak,
                    lastActiveDateKey = activeDate,
                )
            )
        }
        return Result.success(Unit)
    }

    override suspend fun deleteHabit(habitId: String): Result<Unit> {
        writeHabits(habitsFlow.value.filterNot { it.id == habitId })
        return Result.success(Unit)
    }

    override suspend fun addTask(title: String, durationMinutes: Int, category: TaskCategory): Result<Unit> {
        val cleanTitle = title.trim().take(100)
        if (cleanTitle.isEmpty()) return Result.failure(IllegalArgumentException("Task title cannot be blank."))
        val safeDuration = durationMinutes.coerceIn(1, 240).toLong()
        val task = PlannerTask(
            id = "guest_task_${UUID.randomUUID().toString().take(8)}",
            userId = GUEST_UID,
            title = cleanTitle,
            durationMinutes = safeDuration,
            category = category.name,
            status = TaskStatus.PENDING.name,
        )
        writeTasks(listOf(task) + tasksFlow.value)
        return Result.success(Unit)
    }

    override suspend fun updateTask(
        taskId: String,
        title: String,
        durationMinutes: Int,
        category: TaskCategory,
    ): Result<Unit> {
        val cleanTitle = title.trim().take(100)
        if (cleanTitle.isEmpty()) return Result.failure(IllegalArgumentException("Task title cannot be blank."))
        val safeDuration = durationMinutes.coerceIn(1, 240).toLong()
        writeTasks(
            tasksFlow.value.map { task ->
                if (task.id == taskId) {
                    task.copy(title = cleanTitle, durationMinutes = safeDuration, category = category.name)
                } else {
                    task
                }
            }
        )
        return Result.success(Unit)
    }

    override suspend fun toggleTaskStatus(task: PlannerTask): Result<Unit> {
        val nextStatus = if (task.status == TaskStatus.DONE.name) TaskStatus.PENDING.name else TaskStatus.DONE.name
        writeTasks(tasksFlow.value.map { if (it.id == task.id) it.copy(status = nextStatus) else it })
        return Result.success(Unit)
    }

    override suspend fun deleteTask(taskId: String): Result<Unit> {
        writeTasks(tasksFlow.value.filterNot { it.id == taskId })
        return Result.success(Unit)
    }

    override suspend fun recordFocusSession(
        taskTitle: String,
        mode: FocusMode,
        durationMinutes: Int,
        ambientSound: String,
        currentProfile: UserProfile?,
    ): Result<Unit> {
        val safeDuration = durationMinutes.coerceIn(1, 180)
        val xpEarned = if (mode == FocusMode.POMODORO) maxOf(10, safeDuration) else 10
        val today = DateUtils.todayDateKey()
        val session = FocusSession(
            id = "guest_session_${UUID.randomUUID().toString().take(8)}",
            userId = GUEST_UID,
            taskTitle = taskTitle.trim().take(100),
            mode = mode.name,
            durationMinutes = safeDuration.toLong(),
            ambientSound = ambientSound.trim().take(40),
            xpEarned = xpEarned.toLong(),
            dateKey = today,
            dayOfWeek = DateUtils.todayDayOfWeek().toLong(),
        )
        writeSessions((listOf(session) + sessionsFlow.value).take(200))
        if (currentProfile != null) {
            val nextXp = currentProfile.xp + xpEarned.toLong()
            val nextLevel = DateUtils.levelFromXp(nextXp.toInt()).toLong()
            val nextBlooms = maxOf(currentProfile.blooms, nextLevel)
            val (nextStreak, activeDate) = DateUtils.computeUpdatedStreak(
                currentStreak = currentProfile.streakDays,
                lastActiveDateKey = currentProfile.lastActiveDateKey,
                todayKey = today,
            )
            writeProfile(
                currentProfile.copy(
                    xp = nextXp,
                    level = nextLevel,
                    blooms = nextBlooms,
                    streakDays = nextStreak,
                    lastActiveDateKey = activeDate,
                )
            )
        }
        return Result.success(Unit)
    }

    override suspend fun saveChatMessage(
        sender: String,
        text: String,
        suggestedTasks: List<SuggestedTaskItem>,
    ): Result<String> {
        return Result.failure(IllegalStateException("Sign in with Google to chat with Momo AI."))
    }

    override suspend fun applySuggestedPlan(messageId: String, tasks: List<SuggestedTaskItem>): Result<Unit> {
        return Result.failure(IllegalStateException("Sign in with Google to apply AI plans."))
    }

    private fun readProfile(): UserProfile? {
        val raw = prefs.getString(KEY_PROFILE, null) ?: return null
        return try {
            val obj = JSONObject(raw)
            val goalsArr = obj.optJSONArray("goals") ?: JSONArray()
            val goals = (0 until goalsArr.length()).mapNotNull { goalsArr.optString(it).takeIf(String::isNotBlank) }
            UserProfile(
                id = GUEST_UID,
                userId = GUEST_UID,
                displayName = obj.optString("displayName", "Guest"),
                goals = goals,
                xp = obj.optLong("xp", 0L),
                level = obj.optLong("level", 1L),
                streakDays = obj.optLong("streakDays", 0L),
                waterCups = obj.optLong("waterCups", 0L),
                waterGoalCups = obj.optLong("waterGoalCups", 8L),
                waterDateKey = obj.optString("waterDateKey", DateUtils.todayDateKey()),
                currentMood = obj.optString("currentMood", MoodOption.CALM.name),
                equippedAccessory = obj.optString("equippedAccessory", WardrobeAccessory.SPROUT.name),
                blooms = obj.optLong("blooms", 1L),
                lastActiveDateKey = obj.optString("lastActiveDateKey", ""),
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun writeProfile(profile: UserProfile) {
        val obj = JSONObject().apply {
            put("displayName", profile.displayName)
            put("goals", JSONArray(profile.goals))
            put("xp", profile.xp)
            put("level", profile.level)
            put("streakDays", profile.streakDays)
            put("waterCups", profile.waterCups)
            put("waterGoalCups", profile.waterGoalCups)
            put("waterDateKey", profile.waterDateKey)
            put("currentMood", profile.currentMood)
            put("equippedAccessory", profile.equippedAccessory)
            put("blooms", profile.blooms)
            put("lastActiveDateKey", profile.lastActiveDateKey)
        }
        prefs.edit().putString(KEY_PROFILE, obj.toString()).apply()
        profileFlow.value = profile
    }

    private fun readHabits(): List<Habit> {
        val raw = prefs.getString(KEY_HABITS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                Habit(
                    id = obj.optString("id"),
                    userId = GUEST_UID,
                    title = obj.optString("title"),
                    subtitle = obj.optString("subtitle"),
                    iconKey = obj.optString("iconKey", HabitIconKey.CUSTOM.name),
                    completedDateKey = obj.optString("completedDateKey", ""),
                    streakCount = obj.optLong("streakCount", 0L),
                    xpReward = obj.optLong("xpReward", 15L),
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun writeHabits(habits: List<Habit>) {
        val arr = JSONArray()
        habits.forEach { h ->
            arr.put(
                JSONObject().apply {
                    put("id", h.id)
                    put("title", h.title)
                    put("subtitle", h.subtitle)
                    put("iconKey", h.iconKey)
                    put("completedDateKey", h.completedDateKey)
                    put("streakCount", h.streakCount)
                    put("xpReward", h.xpReward)
                }
            )
        }
        prefs.edit().putString(KEY_HABITS, arr.toString()).apply()
        habitsFlow.value = habits
    }

    private fun readTasks(): List<PlannerTask> {
        val raw = prefs.getString(KEY_TASKS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                PlannerTask(
                    id = obj.optString("id"),
                    userId = GUEST_UID,
                    title = obj.optString("title"),
                    durationMinutes = obj.optLong("durationMinutes", 25L),
                    category = obj.optString("category", TaskCategory.FOCUS.name),
                    status = obj.optString("status", TaskStatus.PENDING.name),
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun writeTasks(tasks: List<PlannerTask>) {
        val arr = JSONArray()
        tasks.forEach { t ->
            arr.put(
                JSONObject().apply {
                    put("id", t.id)
                    put("title", t.title)
                    put("durationMinutes", t.durationMinutes)
                    put("category", t.category)
                    put("status", t.status)
                }
            )
        }
        prefs.edit().putString(KEY_TASKS, arr.toString()).apply()
        tasksFlow.value = tasks
    }

    private fun readSessions(): List<FocusSession> {
        val raw = prefs.getString(KEY_SESSIONS, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val obj = arr.getJSONObject(i)
                FocusSession(
                    id = obj.optString("id"),
                    userId = GUEST_UID,
                    taskTitle = obj.optString("taskTitle"),
                    mode = obj.optString("mode", FocusMode.POMODORO.name),
                    durationMinutes = obj.optLong("durationMinutes", 25L),
                    ambientSound = obj.optString("ambientSound", "Rainy Cafe"),
                    xpEarned = obj.optLong("xpEarned", 25L),
                    dateKey = obj.optString("dateKey", DateUtils.todayDateKey()),
                    dayOfWeek = obj.optLong("dayOfWeek", 1L),
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun writeSessions(sessions: List<FocusSession>) {
        val arr = JSONArray()
        sessions.forEach { s ->
            arr.put(
                JSONObject().apply {
                    put("id", s.id)
                    put("taskTitle", s.taskTitle)
                    put("mode", s.mode)
                    put("durationMinutes", s.durationMinutes)
                    put("ambientSound", s.ambientSound)
                    put("xpEarned", s.xpEarned)
                    put("dateKey", s.dateKey)
                    put("dayOfWeek", s.dayOfWeek)
                }
            )
        }
        prefs.edit().putString(KEY_SESSIONS, arr.toString()).apply()
        sessionsFlow.value = sessions
    }

    private fun readChatMessages(): List<ChatMessage> = emptyList()

    companion object {
        const val PREFS_NAME = "momo_guest_store"
        const val GUEST_UID = "offline_guest"
        private const val KEY_PROFILE = "profile_json"
        private const val KEY_HABITS = "habits_json"
        private const val KEY_TASKS = "tasks_json"
        private const val KEY_SESSIONS = "sessions_json"
    }
}
