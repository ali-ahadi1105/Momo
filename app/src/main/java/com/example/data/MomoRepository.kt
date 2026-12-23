package com.example.data

import android.content.Context
import com.example.R
import com.example.core.DateUtils
import com.example.core.OperationType
import com.example.core.handleFirestoreError
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class MomoRepository(private val db: FirebaseFirestore) : MomoDataSource {

    override val isGuestMode: Boolean = false

    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private val auth = Firebase.auth

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    override fun observeProfile(): Flow<UserProfile?> = flow {
        val uid = requireUserId()
        val path = "users/$uid"
        emitAll(
            userDoc(uid)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) {
                        null
                    } else {
                        snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    }
                }
                .catch { error ->
                    val fsErr = error.unwrapFirestoreException()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    override fun observeHabits(): Flow<List<Habit>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/habits"
        emitAll(
            userDoc(uid).collection("habits")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(Habit::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsErr = error.unwrapFirestoreException()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    override fun observeTasks(): Flow<List<PlannerTask>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/tasks"
        emitAll(
            userDoc(uid).collection("tasks")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(PlannerTask::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsErr = error.unwrapFirestoreException()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    override fun observeFocusSessions(): Flow<List<FocusSession>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/focusSessions"
        emitAll(
            userDoc(uid).collection("focusSessions")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(200)
                .snapshots()
                .map { snap ->
                    snap.toObjects(FocusSession::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsErr = error.unwrapFirestoreException()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    override fun observeChatMessages(): Flow<List<ChatMessage>> = flow {
        val uid = requireUserId()
        val path = "users/$uid/chatMessages"
        emitAll(
            userDoc(uid).collection("chatMessages")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .snapshots()
                .map { snap ->
                    snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    val fsErr = error.unwrapFirestoreException()
                    if (fsErr == null && error is CancellationException) throw error
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(fsErr ?: error, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    override suspend fun ensureUserProfileInitialized(selectedGoals: List<String>): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val user = auth.currentUser
                ?: return Result.failure(IllegalStateException("Not signed in"))
            val uid = user.uid
            val profileRef = userDoc(uid)
            docPath = profileRef.path
            val existing = profileRef.get().await()
            val today = DateUtils.todayDateKey()

            if (!existing.exists()) {
                val safeName = user.displayName?.trim()?.take(60).takeUnless { it.isNullOrBlank() } ?: "Friend"
                val goals = selectedGoals.take(3).ifEmpty { listOf("focus", "habits") }
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "goals" to goals,
                    "xp" to 0L,
                    "level" to 1L,
                    "streakDays" to 1L,
                    "waterCups" to 0L,
                    "waterGoalCups" to 8L,
                    "waterDateKey" to today,
                    "currentMood" to MoodOption.CALM.name,
                    "equippedAccessory" to WardrobeAccessory.SPROUT.name,
                    "blooms" to 1L,
                    "lastActiveDateKey" to today,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                profileRef.set(payload).await()
                seedStarterHabitsAndTask(uid)
            } else {
                val storedDate = existing.getString("waterDateKey").orEmpty()
                if (storedDate != today) {
                    profileRef.update(
                        mapOf(
                            "waterCups" to 0L,
                            "waterDateKey" to today,
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    ).await()
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    private suspend fun seedStarterHabitsAndTask(uid: String) {
        val batch = db.batch()
        val starters = listOf(
            Triple("Morning shoulder stretch", "5 min · Morning", HabitIconKey.STRETCH.name),
            Triple("20-20-20 eye break", "Every hour · Gentle", HabitIconKey.EYE.name),
            Triple("Box breathing reset", "3 min · Afternoon", HabitIconKey.BREATH.name),
        )
        starters.forEachIndexed { idx, (title, subtitle, iconKey) ->
            val ref = userDoc(uid).collection("habits").document("starter_$idx")
            batch.set(
                ref,
                mapOf(
                    "userId" to uid,
                    "title" to title,
                    "subtitle" to subtitle,
                    "iconKey" to iconKey,
                    "completedDateKey" to "",
                    "streakCount" to 0L,
                    "xpReward" to 15L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
        }
        val starterTaskRef = userDoc(uid).collection("tasks").document("starter_task_0")
        batch.set(
            starterTaskRef,
            mapOf(
                "userId" to uid,
                "title" to "Plan today's calm focus sprint",
                "durationMinutes" to 25L,
                "category" to TaskCategory.FOCUS.name,
                "status" to TaskStatus.PENDING.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            ),
        )
        batch.commit().await()
    }

    override suspend fun updateProfileDetails(displayName: String, waterGoalCups: Int): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid)
            docPath = ref.path
            val cleanName = displayName.trim().take(60).ifBlank { "Friend" }
            val safeGoal = waterGoalCups.coerceIn(4, 16).toLong()
            ref.update(
                mapOf(
                    "displayName" to cleanName,
                    "waterGoalCups" to safeGoal,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun logWaterCup(currentProfile: UserProfile): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid)
            docPath = ref.path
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
            ref.update(
                mapOf(
                    "waterCups" to nextCups,
                    "waterDateKey" to today,
                    "xp" to nextXp,
                    "level" to nextLevel,
                    "blooms" to nextBlooms,
                    "streakDays" to nextStreak,
                    "lastActiveDateKey" to activeDate,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun updateMood(mood: MoodOption): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid)
            docPath = ref.path
            ref.update(
                mapOf(
                    "currentMood" to mood.name,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun equipAccessory(accessory: WardrobeAccessory): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid)
            docPath = ref.path
            ref.update(
                mapOf(
                    "equippedAccessory" to accessory.name,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun addHabit(title: String, subtitle: String, iconKey: HabitIconKey): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/habits"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(80)
            require(cleanTitle.isNotEmpty()) { "Habit title cannot be blank." }
            val cleanSubtitle = subtitle.trim().take(80).ifEmpty { "Daily routine" }
            val ref = userDoc(uid).collection("habits").document()
            docPath = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "title" to cleanTitle,
                    "subtitle" to cleanSubtitle,
                    "iconKey" to iconKey.name,
                    "completedDateKey" to "",
                    "streakCount" to 0L,
                    "xpReward" to 15L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun updateHabit(
        habitId: String,
        title: String,
        subtitle: String,
        iconKey: HabitIconKey,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/habits/$habitId"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(80)
            require(cleanTitle.isNotEmpty()) { "Habit title cannot be blank." }
            val cleanSubtitle = subtitle.trim().take(80).ifEmpty { "Daily routine" }
            val ref = userDoc(uid).collection("habits").document(habitId)
            docPath = ref.path
            ref.update(
                mapOf(
                    "title" to cleanTitle,
                    "subtitle" to cleanSubtitle,
                    "iconKey" to iconKey.name,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun toggleHabit(habit: Habit, currentProfile: UserProfile?): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/habits/${habit.id}"
        return try {
            val uid = requireUserId()
            require(habit.id.isNotBlank()) { "Habit ID must not be blank." }
            val today = DateUtils.todayDateKey()
            val completing = habit.completedDateKey != today
            val nextDate = if (completing) today else ""
            val nextStreak = if (completing) {
                (habit.streakCount + 1L).coerceAtMost(10000L)
            } else {
                (habit.streakCount - 1L).coerceAtLeast(0L)
            }
            val habitRef = userDoc(uid).collection("habits").document(habit.id)
            docPath = habitRef.path

            val batch = db.batch()
            batch.update(
                habitRef,
                mapOf(
                    "completedDateKey" to nextDate,
                    "streakCount" to nextStreak,
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            if (currentProfile != null) {
                val delta = if (completing) habit.xpReward else -habit.xpReward
                val nextXp = (currentProfile.xp + delta).coerceAtLeast(0L)
                val nextLevel = DateUtils.levelFromXp(nextXp.toInt()).toLong()
                val nextBlooms = maxOf(currentProfile.blooms, nextLevel)
                val profileUpdate = mutableMapOf<String, Any>(
                    "xp" to nextXp,
                    "level" to nextLevel,
                    "blooms" to nextBlooms,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                if (completing) {
                    val (updatedStreak, activeDate) = DateUtils.computeUpdatedStreak(
                        currentStreak = currentProfile.streakDays,
                        lastActiveDateKey = currentProfile.lastActiveDateKey,
                        todayKey = today,
                    )
                    profileUpdate["streakDays"] = updatedStreak
                    profileUpdate["lastActiveDateKey"] = activeDate
                }
                batch.update(userDoc(uid), profileUpdate)
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteHabit(habitId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/habits/$habitId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("habits").document(habitId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun addTask(title: String, durationMinutes: Int, category: TaskCategory): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/tasks"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(100)
            require(cleanTitle.isNotEmpty()) { "Task title cannot be blank." }
            val safeDuration = durationMinutes.coerceIn(1, 240).toLong()
            val ref = userDoc(uid).collection("tasks").document()
            docPath = ref.path
            ref.set(
                mapOf(
                    "userId" to uid,
                    "title" to cleanTitle,
                    "durationMinutes" to safeDuration,
                    "category" to category.name,
                    "status" to TaskStatus.PENDING.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun updateTask(
        taskId: String,
        title: String,
        durationMinutes: Int,
        category: TaskCategory,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/tasks/$taskId"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(100)
            require(cleanTitle.isNotEmpty()) { "Task title cannot be blank." }
            val safeDuration = durationMinutes.coerceIn(1, 240).toLong()
            val ref = userDoc(uid).collection("tasks").document(taskId)
            docPath = ref.path
            ref.update(
                mapOf(
                    "title" to cleanTitle,
                    "durationMinutes" to safeDuration,
                    "category" to category.name,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun toggleTaskStatus(task: PlannerTask): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/tasks/${task.id}"
        return try {
            val uid = requireUserId()
            val nextStatus = if (task.status == TaskStatus.DONE.name) TaskStatus.PENDING.name else TaskStatus.DONE.name
            val ref = userDoc(uid).collection("tasks").document(task.id)
            docPath = ref.path
            ref.update(
                mapOf(
                    "status" to nextStatus,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun deleteTask(taskId: String): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/tasks/$taskId"
        return try {
            val uid = requireUserId()
            val ref = userDoc(uid).collection("tasks").document(taskId)
            docPath = ref.path
            ref.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun recordFocusSession(
        taskTitle: String,
        mode: FocusMode,
        durationMinutes: Int,
        ambientSound: String,
        currentProfile: UserProfile?,
    ): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/focusSessions"
        return try {
            val uid = requireUserId()
            val safeDuration = durationMinutes.coerceIn(1, 180)
            val xpEarned = if (mode == FocusMode.POMODORO) maxOf(10, safeDuration) else 10
            val today = DateUtils.todayDateKey()
            val sessionRef = userDoc(uid).collection("focusSessions").document()
            docPath = sessionRef.path

            val batch = db.batch()
            batch.set(
                sessionRef,
                mapOf(
                    "userId" to uid,
                    "taskTitle" to taskTitle.trim().take(100),
                    "mode" to mode.name,
                    "durationMinutes" to safeDuration.toLong(),
                    "ambientSound" to ambientSound.trim().take(40),
                    "xpEarned" to xpEarned.toLong(),
                    "dateKey" to today,
                    "dayOfWeek" to DateUtils.todayDayOfWeek().toLong(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            if (currentProfile != null) {
                val nextXp = currentProfile.xp + xpEarned.toLong()
                val nextLevel = DateUtils.levelFromXp(nextXp.toInt()).toLong()
                val nextBlooms = maxOf(currentProfile.blooms, nextLevel)
                val (updatedStreak, activeDate) = DateUtils.computeUpdatedStreak(
                    currentStreak = currentProfile.streakDays,
                    lastActiveDateKey = currentProfile.lastActiveDateKey,
                    todayKey = today,
                )
                batch.update(
                    userDoc(uid),
                    mapOf(
                        "xp" to nextXp,
                        "level" to nextLevel,
                        "blooms" to nextBlooms,
                        "streakDays" to updatedStreak,
                        "lastActiveDateKey" to activeDate,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun saveChatMessage(
        sender: String,
        text: String,
        suggestedTasks: List<SuggestedTaskItem>,
    ): Result<String> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/chatMessages"
        return try {
            val uid = requireUserId()
            val cleanText = text.trim().take(4000).ifEmpty { "Let's take a gentle step together." }
            val ref = userDoc(uid).collection("chatMessages").document()
            docPath = ref.path
            val payload = mutableMapOf<String, Any>(
                "userId" to uid,
                "sender" to if (sender == "MOMO") "MOMO" else "USER",
                "text" to cleanText,
                "planAdded" to "NO",
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp(),
            )
            if (suggestedTasks.isNotEmpty()) {
                payload["suggestedTasks"] = suggestedTasks.take(8).map { item ->
                    mapOf(
                        "title" to item.title.trim().take(100),
                        "durationMinutes" to item.durationMinutes.coerceIn(1L, 240L),
                        "category" to TaskCategory.fromRaw(item.category).name,
                    )
                }
            }
            ref.set(payload).await()
            Result.success(ref.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    override suspend fun applySuggestedPlan(messageId: String, tasks: List<SuggestedTaskItem>): Result<Unit> {
        var docPath = "users/${auth.currentUser?.uid ?: "unauthenticated"}/chatMessages/$messageId"
        return try {
            val uid = requireUserId()
            require(messageId.isNotBlank()) { "Message ID must not be blank." }
            val batch = db.batch()
            tasks.take(8).forEach { task ->
                val taskRef = userDoc(uid).collection("tasks").document()
                batch.set(
                    taskRef,
                    mapOf(
                        "userId" to uid,
                        "title" to task.title.trim().take(100).ifEmpty { "Focus sprint" },
                        "durationMinutes" to task.durationMinutes.coerceIn(1L, 240L),
                        "category" to TaskCategory.fromRaw(task.category).name,
                        "status" to TaskStatus.PENDING.name,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }
            val msgRef = userDoc(uid).collection("chatMessages").document(messageId)
            docPath = msgRef.path
            batch.update(
                msgRef,
                mapOf(
                    "planAdded" to "YES",
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }
}

fun Throwable.unwrapFirestoreException(): FirebaseFirestoreException? {
    return generateSequence(this) { it.cause }
        .filterIsInstance<FirebaseFirestoreException>()
        .firstOrNull()
}
