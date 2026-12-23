package com.example.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.AmbientSound
import com.example.core.DateUtils
import com.example.core.MomoPreferences
import com.example.core.MomoSettingsSnapshot
import com.example.core.ServiceTimerSnapshot
import com.example.core.ThemeMode
import com.example.core.SoundRecipe
import com.example.data.BrainDumpPlan
import com.example.data.ChatMessage
import com.example.data.CoFocusMember
import com.example.data.CoFocusRepository
import com.example.data.FocusMode
import com.example.data.FocusSession
import com.example.data.Habit
import com.example.data.HabitIconKey
import com.example.data.MomoAiRepository
import com.example.data.MomoDataSource
import com.example.data.MoodOption
import com.example.data.PlannerTask
import com.example.data.SuggestedTaskItem
import com.example.data.TaskCategory
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.data.WardrobeAccessory
import com.example.data.unwrapFirestoreException
import com.example.ui.theme.MomoPalette
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * Abstracts FocusTimerService control so ViewModel remains testable on JVM and Robolectric.
 */
interface TimerServiceBridge {
    val snapshot: StateFlow<ServiceTimerSnapshot>
    fun start(
        totalSeconds: Int,
        remainingSeconds: Int,
        taskTitle: String,
        ambientEnabled: Boolean,
        ambientSound: String,
        ambientVolume: Float,
        mixerLayersRaw: String = "",
    )
    fun pause()
    fun resume()
    fun stop()
    fun updateAudio(
        ambientEnabled: Boolean,
        ambientSound: String,
        ambientVolume: Float,
        mixerLayersRaw: String = "",
    )
}

data class TimerState(
    val mode: FocusMode = FocusMode.POMODORO,
    val totalSeconds: Int = FocusMode.POMODORO.defaultMinutes * 60,
    val remainingSeconds: Int = FocusMode.POMODORO.defaultMinutes * 60,
    val isRunning: Boolean = false,
    val ambientSound: String = AmbientSound.RAIN_ON_LEAVES.label,
    val ambientEnabled: Boolean = true,
    val ambientVolume: Float = 0.6f,
    val activeTaskTitle: String = "Draft your next calm sprint",
    val customPomodoroMinutes: Int = 25,
    val customShortBreakMinutes: Int = 5,
    val customLongBreakMinutes: Int = 15,
    val completedMessage: String? = null,
) {
    val progress: Float
        get() = if (totalSeconds <= 0) 0f else (totalSeconds - remainingSeconds).toFloat() / totalSeconds.toFloat()
}

class MomoViewModel(
    private val repository: MomoDataSource,
    private val aiRepository: MomoAiRepository,
    private val selectedGoals: List<String>,
    private val preferences: MomoPreferences? = null,
    private val timerBridge: TimerServiceBridge? = null,
    private val coFocusRepo: CoFocusRepository? = null,
    private val onReminderToggled: ((waterEnabled: Boolean, habitEnabled: Boolean) -> Unit)? = null,
) : ViewModel() {

    val isGuestMode: Boolean
        get() = repository.isGuestMode

    val profileState: StateFlow<UiState<UserProfile?>> = repository.observeProfile()
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { error ->
            val fsErr = error.unwrapFirestoreException()
            if (fsErr == null && error is CancellationException) throw error
            emit(UiState.Error((fsErr ?: error).message ?: "Failed to load profile."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val habitsState: StateFlow<UiState<List<Habit>>> = repository.observeHabits()
        .map<List<Habit>, UiState<List<Habit>>> { UiState.Success(it) }
        .catch { error ->
            val fsErr = error.unwrapFirestoreException()
            if (fsErr == null && error is CancellationException) throw error
            emit(UiState.Error((fsErr ?: error).message ?: "Failed to load habits."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val tasksState: StateFlow<UiState<List<PlannerTask>>> = repository.observeTasks()
        .map<List<PlannerTask>, UiState<List<PlannerTask>>> { UiState.Success(it) }
        .catch { error ->
            val fsErr = error.unwrapFirestoreException()
            if (fsErr == null && error is CancellationException) throw error
            emit(UiState.Error((fsErr ?: error).message ?: "Failed to load tasks."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val sessionsState: StateFlow<UiState<List<FocusSession>>> = repository.observeFocusSessions()
        .map<List<FocusSession>, UiState<List<FocusSession>>> { UiState.Success(it) }
        .catch { error ->
            val fsErr = error.unwrapFirestoreException()
            if (fsErr == null && error is CancellationException) throw error
            emit(UiState.Error((fsErr ?: error).message ?: "Failed to load focus sessions."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val chatState: StateFlow<UiState<List<ChatMessage>>> = repository.observeChatMessages()
        .map<List<ChatMessage>, UiState<List<ChatMessage>>> { UiState.Success(it) }
        .catch { error ->
            val fsErr = error.unwrapFirestoreException()
            if (fsErr == null && error is CancellationException) throw error
            emit(UiState.Error((fsErr ?: error).message ?: "Failed to load chat history."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    private val initialPrefs = preferences?.load() ?: MomoSettingsSnapshot()
    private val _settingsState = MutableStateFlow(initialPrefs)
    val settingsState: StateFlow<MomoSettingsSnapshot> = _settingsState.asStateFlow()

    private val _timerState = MutableStateFlow(
        TimerState(
            ambientSound = initialPrefs.ambientSound,
            ambientEnabled = initialPrefs.ambientEnabled,
            ambientVolume = initialPrefs.ambientVolume,
        )
    )
    val timerState: StateFlow<TimerState> = _timerState.asStateFlow()

    private val _aiBusy = MutableStateFlow(false)
    val aiBusy: StateFlow<Boolean> = _aiBusy.asStateFlow()

    private val _aiError = MutableStateFlow<String?>(null)
    val aiError: StateFlow<String?> = _aiError.asStateFlow()

    private val _insightState = MutableStateFlow<UiState<String>>(
        UiState.Success(
            if (repository.isGuestMode) {
                "Sign in with Google to generate personalized Gemini insights from your session data."
            } else {
                "Tap sparkle to generate your personalized insight from real session data."
            }
        )
    )
    val insightState: StateFlow<UiState<String>> = _insightState.asStateFlow()

    private val _actionError = MutableStateFlow<String?>(null)
    val actionError: StateFlow<String?> = _actionError.asStateFlow()

    // Brain Dump state
    private val _brainDumpBusy = MutableStateFlow(false)
    val brainDumpBusy: StateFlow<Boolean> = _brainDumpBusy.asStateFlow()

    private val _brainDumpError = MutableStateFlow<String?>(null)
    val brainDumpError: StateFlow<String?> = _brainDumpError.asStateFlow()

    private val _brainDumpPlan = MutableStateFlow<BrainDumpPlan?>(null)
    val brainDumpPlan: StateFlow<BrainDumpPlan?> = _brainDumpPlan.asStateFlow()

    // Co-Focus Room state
    private val _coFocusRoomCode = MutableStateFlow<String?>(null)
    val coFocusRoomCode: StateFlow<String?> = _coFocusRoomCode.asStateFlow()

    private val _coFocusMembers = MutableStateFlow<List<CoFocusMember>>(emptyList())
    val coFocusMembers: StateFlow<List<CoFocusMember>> = _coFocusMembers.asStateFlow()

    private val _coFocusError = MutableStateFlow<String?>(null)
    val coFocusError: StateFlow<String?> = _coFocusError.asStateFlow()

    private var coFocusListenJob: Job? = null
    private var timerJob: Job? = null
    private var lastHandledCompletedEventId: Long = 0L

    init {
        viewModelScope.launch {
            repository.ensureUserProfileInitialized(selectedGoals)
                .onFailure { _actionError.value = it.localizedMessage ?: "Couldn't initialize profile." }
        }
        timerBridge?.let { bridge ->
            lastHandledCompletedEventId = bridge.snapshot.value.completedEventId
            viewModelScope.launch {
                bridge.snapshot.collect { snap ->
                    if (snap.isActive) {
                        _timerState.value = _timerState.value.copy(
                            remainingSeconds = snap.remainingSeconds,
                            totalSeconds = snap.totalSeconds,
                            isRunning = snap.isRunning,
                            activeTaskTitle = snap.taskTitle,
                        )
                    } else if (_timerState.value.isRunning && !snap.isRunning) {
                        _timerState.value = _timerState.value.copy(isRunning = false)
                    }
                    if (snap.completedEventId != 0L && snap.completedEventId != lastHandledCompletedEventId) {
                        lastHandledCompletedEventId = snap.completedEventId
                        completeSessionInternal(completedFull = snap.completedFull)
                    }
                }
            }
        }
    }

    private fun currentProfile(): UserProfile? =
        (profileState.value as? UiState.Success)?.data

    fun clearActionError() {
        _actionError.value = null
    }

    fun clearAiError() {
        _aiError.value = null
    }

    fun clearTimerCompletedMessage() {
        _timerState.value = _timerState.value.copy(completedMessage = null)
    }

    // --- Preferences (Theme, Palette, Language, Reminders, Audio) ---
    fun setThemeMode(mode: ThemeMode) {
        preferences?.setThemeMode(mode)
        _settingsState.value = _settingsState.value.copy(themeMode = mode)
    }

    fun setColorPalette(palette: MomoPalette) {
        preferences?.setColorPalette(palette)
        _settingsState.value = _settingsState.value.copy(colorPalette = palette)
    }

    fun setWaterReminderEnabled(enabled: Boolean) {
        preferences?.setWaterReminderEnabled(enabled)
        val next = _settingsState.value.copy(waterReminderEnabled = enabled)
        _settingsState.value = next
        onReminderToggled?.invoke(next.waterReminderEnabled, next.habitReminderEnabled)
    }

    fun setHabitReminderEnabled(enabled: Boolean) {
        preferences?.setHabitReminderEnabled(enabled)
        val next = _settingsState.value.copy(habitReminderEnabled = enabled)
        _settingsState.value = next
        onReminderToggled?.invoke(next.waterReminderEnabled, next.habitReminderEnabled)
    }

    fun setAmbientEnabled(enabled: Boolean) {
        val state = _timerState.value
        val mixRaw = MomoPreferences.serializeMixerLayers(_settingsState.value.activeMixerLayers)
        _timerState.value = state.copy(ambientEnabled = enabled)
        _settingsState.value = _settingsState.value.copy(ambientEnabled = enabled)
        preferences?.setAmbientSettings(enabled, state.ambientSound, state.ambientVolume)
        timerBridge?.updateAudio(enabled, state.ambientSound, state.ambientVolume, mixRaw)
    }

    fun setAmbientVolume(volume: Float) {
        val safeVol = volume.coerceIn(0f, 1f)
        val state = _timerState.value
        val mixRaw = MomoPreferences.serializeMixerLayers(_settingsState.value.activeMixerLayers)
        _timerState.value = state.copy(ambientVolume = safeVol)
        _settingsState.value = _settingsState.value.copy(ambientVolume = safeVol)
        preferences?.setAmbientSettings(state.ambientEnabled, state.ambientSound, safeVol)
        timerBridge?.updateAudio(state.ambientEnabled, state.ambientSound, safeVol, mixRaw)
    }

    fun selectAmbientSound(sound: AmbientSound) {
        val state = _timerState.value
        val nextLayers = mapOf(sound.id to state.ambientVolume.coerceAtLeast(0.4f))
        val mixRaw = MomoPreferences.serializeMixerLayers(nextLayers)
        _timerState.value = state.copy(ambientSound = sound.label, ambientEnabled = true)
        _settingsState.value = _settingsState.value.copy(
            ambientSound = sound.label,
            ambientEnabled = true,
            activeMixerLayers = nextLayers,
        )
        preferences?.setAmbientSettings(true, sound.label, state.ambientVolume)
        preferences?.setMixerLayers(nextLayers)
        timerBridge?.updateAudio(true, sound.label, state.ambientVolume, mixRaw)
    }

    // --- Multi-Track Sound Mixer & Recipes ---
    fun toggleMixerLayer(sound: AmbientSound) {
        val current = _settingsState.value.activeMixerLayers.toMutableMap()
        if (sound.id in current.keys) {
            if (current.size > 1) current.remove(sound.id)
        } else if (current.size < SoundRecipe.MAX_LAYERS) {
            current[sound.id] = 0.55f
        }
        applyMixerLayers(current)
    }

    fun setMixerLayerVolume(sound: AmbientSound, volume: Float) {
        val current = _settingsState.value.activeMixerLayers.toMutableMap()
        if (sound.id in current.keys) {
            current[sound.id] = volume.coerceIn(0.05f, 1f)
            applyMixerLayers(current)
        }
    }

    fun applySoundRecipe(recipe: SoundRecipe) {
        applyMixerLayers(recipe.layers)
    }

    fun saveCustomSoundRecipe(name: String) {
        val existing = SoundRecipe.parseCustomRecipes(_settingsState.value.savedMixerRecipesRaw)
        val layers = _settingsState.value.activeMixerLayers
        if (layers.isEmpty()) return
        val next = existing + SoundRecipe(
            id = "custom_${existing.size}",
            name = name.trim().take(32),
            layers = layers,
            isBuiltIn = false,
        )
        val raw = SoundRecipe.serializeCustomRecipes(next)
        _settingsState.value = _settingsState.value.copy(savedMixerRecipesRaw = raw)
        preferences?.setSavedRecipesRaw(raw)
    }

    fun deleteCustomSoundRecipe(recipeId: String) {
        val remaining = SoundRecipe.parseCustomRecipes(_settingsState.value.savedMixerRecipesRaw)
            .filterNot { it.id == recipeId }
        val raw = SoundRecipe.serializeCustomRecipes(remaining)
        _settingsState.value = _settingsState.value.copy(savedMixerRecipesRaw = raw)
        preferences?.setSavedRecipesRaw(raw)
    }

    private fun applyMixerLayers(layers: Map<String, Float>) {
        val primarySound = layers.keys.firstOrNull()?.let { AmbientSound.fromLabel(it).label }
            ?: _timerState.value.ambientSound
        val mixRaw = MomoPreferences.serializeMixerLayers(layers)
        val state = _timerState.value
        _timerState.value = state.copy(ambientSound = primarySound, ambientEnabled = true)
        _settingsState.value = _settingsState.value.copy(
            ambientSound = primarySound,
            ambientEnabled = true,
            activeMixerLayers = layers,
        )
        preferences?.setMixerLayers(layers)
        preferences?.setAmbientSettings(true, primarySound, state.ambientVolume)
        timerBridge?.updateAudio(true, primarySound, state.ambientVolume, mixRaw)
    }

    // --- Gentle Low-Energy / Rest Day Mode ---
    fun setGentleMode(enabled: Boolean) {
        val today = DateUtils.todayDateKey()
        preferences?.setGentleModeForToday(enabled, today)
        _settingsState.value = _settingsState.value.copy(
            gentleModeDateKey = if (enabled) today else "",
            restDayProtectedDateKey = if (enabled) today else _settingsState.value.restDayProtectedDateKey,
        )
        if (enabled && !_timerState.value.isRunning && _timerState.value.mode == FocusMode.POMODORO) {
            val state = _timerState.value
            val gentleSeconds = 10 * 60
            _timerState.value = state.copy(
                totalSeconds = gentleSeconds,
                remainingSeconds = gentleSeconds,
            )
        }
    }

    // --- Widget Quick Water Sync ---
    fun syncPendingWidgetWater() {
        val delta = preferences?.consumeWidgetWaterPendingDelta() ?: 0
        if (delta <= 0) return
        val profile = currentProfile() ?: return
        viewModelScope.launch {
            var current = profile
            repeat(delta.coerceAtMost(8)) {
                repository.logWaterCup(current)
                current = currentProfile() ?: current
            }
        }
    }

    // --- Voice Brain Dump ---
    fun clearBrainDump() {
        _brainDumpError.value = null
        _brainDumpPlan.value = null
    }

    fun submitBrainDump(dumpText: String) {
        if (isGuestMode) {
            _brainDumpError.value = "Sign in with Google to use Momo Voice Brain Dump."
            return
        }
        val clean = dumpText.trim()
        if (clean.isEmpty() || _brainDumpBusy.value) return
        _brainDumpError.value = null
        _brainDumpBusy.value = true
        viewModelScope.launch {
            try {
                val profile = currentProfile()
                val moodLabel = MoodOption.fromRaw(profile?.currentMood.orEmpty()).label
                val gentle = _settingsState.value.isGentleToday()
                aiRepository.brainDumpToTinyPlan(clean, moodLabel, gentle)
                    .onSuccess { _brainDumpPlan.value = it }
                    .onFailure { _brainDumpError.value = it.localizedMessage ?: "Couldn't break that down right now." }
            } finally {
                _brainDumpBusy.value = false
            }
        }
    }

    fun startFocusWithStep(step: SuggestedTaskItem) {
        val mins = step.durationMinutes.toInt().coerceIn(3, 60)
        val state = _timerState.value
        timerJob?.cancel()
        timerBridge?.stop()
        _timerState.value = state.copy(
            mode = FocusMode.POMODORO,
            customPomodoroMinutes = mins,
            totalSeconds = mins * 60,
            remainingSeconds = mins * 60,
            activeTaskTitle = step.title,
            isRunning = false,
            completedMessage = null,
        )
    }

    fun saveBrainDumpToPlanner(plan: BrainDumpPlan) {
        viewModelScope.launch {
            repository.addTask(
                title = plan.starterStep.title,
                durationMinutes = plan.starterStep.durationMinutes.toInt(),
                category = TaskCategory.fromRaw(plan.starterStep.category),
            )
            plan.extraSteps.forEach { step ->
                repository.addTask(
                    title = step.title,
                    durationMinutes = step.durationMinutes.toInt(),
                    category = TaskCategory.fromRaw(step.category),
                )
            }
        }
    }

    // --- Silent Co-Focus Room ---
    fun createCoFocusRoom() {
        val profile = currentProfile() ?: return
        if (isGuestMode) {
            _coFocusError.value = "Sign in with Google to open a live Co-Focus room."
            return
        }
        val repo = coFocusRepo ?: run {
            _coFocusError.value = "Co-Focus rooms are unavailable right now."
            return
        }
        val code = repo.generateRoomCode()
        joinCoFocusRoom(code, profile)
    }

    fun joinCoFocusRoom(rawCode: String, profileOverride: UserProfile? = null) {
        val profile = profileOverride ?: currentProfile() ?: return
        if (isGuestMode) {
            _coFocusError.value = "Sign in with Google to join a live Co-Focus room."
            return
        }
        val repo = coFocusRepo ?: run {
            _coFocusError.value = "Co-Focus rooms are unavailable right now."
            return
        }
        val code = repo.normalizeRoomCode(rawCode)
        if (code.length < 4) {
            _coFocusError.value = "Enter a valid 4-8 character room code."
            return
        }
        _coFocusError.value = null
        _coFocusRoomCode.value = code
        coFocusListenJob?.cancel()
        coFocusListenJob = viewModelScope.launch {
            repo.observeRoomMembers(code)
                .catch { e -> _coFocusError.value = e.localizedMessage ?: "Couldn't load room." }
                .collect { _coFocusMembers.value = it }
        }
        viewModelScope.launch {
            val state = _timerState.value
            repo.joinOrUpdateMember(
                roomCode = code,
                userId = profile.userId.ifBlank { profile.id },
                displayName = profile.displayName,
                equippedAccessory = profile.equippedAccessory,
                isRunning = state.isRunning,
                remainingMinutes = (state.remainingSeconds / 60).coerceAtLeast(1),
            ).onFailure {
                _coFocusError.value = it.localizedMessage ?: "Couldn't join room."
            }
        }
    }

    fun sendSilentCoFocusWave() {
        val repo = coFocusRepo ?: return
        val code = _coFocusRoomCode.value ?: return
        val profile = currentProfile() ?: return
        val state = _timerState.value
        viewModelScope.launch {
            repo.joinOrUpdateMember(
                roomCode = code,
                userId = profile.userId.ifBlank { profile.id },
                displayName = profile.displayName,
                equippedAccessory = profile.equippedAccessory,
                isRunning = state.isRunning,
                remainingMinutes = (state.remainingSeconds / 60).coerceAtLeast(1),
                waveNonce = System.currentTimeMillis(),
            )
        }
    }

    fun leaveCoFocusRoom() {
        val code = _coFocusRoomCode.value
        val profile = currentProfile()
        coFocusListenJob?.cancel()
        _coFocusRoomCode.value = null
        _coFocusMembers.value = emptyList()
        if (code != null && profile != null && coFocusRepo != null) {
            viewModelScope.launch {
                coFocusRepo.leaveRoom(code, profile.userId.ifBlank { profile.id })
            }
        }
    }

    // --- Profile, Hydration, Mood, Wardrobe ---
    fun updateProfileDetails(displayName: String, waterGoalCups: Int) {
        viewModelScope.launch {
            repository.updateProfileDetails(displayName, waterGoalCups)
                .onFailure { _actionError.value = it.localizedMessage ?: "Couldn't save profile." }
        }
    }

    fun logWaterCup() {
        val profile = currentProfile() ?: return
        viewModelScope.launch {
            repository.logWaterCup(profile)
                .onFailure { _actionError.value = it.localizedMessage ?: "Couldn't log water intake." }
        }
    }

    fun selectMood(mood: MoodOption) {
        viewModelScope.launch {
            repository.updateMood(mood)
                .onFailure { _actionError.value = it.localizedMessage ?: "Couldn't update mood." }
        }
    }

    fun equipAccessory(accessory: WardrobeAccessory) {
        viewModelScope.launch {
            repository.equipAccessory(accessory)
                .onFailure { _actionError.value = it.localizedMessage ?: "Couldn't update wardrobe." }
        }
    }

    // --- Habits ---
    fun createHabit(title: String, subtitle: String, iconKey: HabitIconKey) {
        viewModelScope.launch {
            repository.addHabit(title, subtitle, iconKey)
                .onFailure { _actionError.value = it.localizedMessage ?: "Couldn't create habit." }
        }
    }

    fun editHabit(habitId: String, title: String, subtitle: String, iconKey: HabitIconKey) {
        viewModelScope.launch {
            repository.updateHabit(habitId, title, subtitle, iconKey)
                .onFailure { _actionError.value = it.localizedMessage ?: "Couldn't update habit." }
        }
    }

    fun toggleHabit(habit: Habit) {
        viewModelScope.launch {
            repository.toggleHabit(habit, currentProfile())
                .onFailure { _actionError.value = it.localizedMessage ?: "Couldn't update habit." }
        }
    }

    fun deleteHabit(habitId: String) {
        viewModelScope.launch {
            repository.deleteHabit(habitId)
                .onFailure { _actionError.value = it.localizedMessage ?: "Couldn't delete habit." }
        }
    }

    // --- Tasks ---
    fun createTask(title: String, durationMinutes: Int, category: TaskCategory) {
        viewModelScope.launch {
            repository.addTask(title, durationMinutes, category)
                .onFailure { _actionError.value = it.localizedMessage ?: "Couldn't add task." }
        }
    }

    fun editTask(taskId: String, title: String, durationMinutes: Int, category: TaskCategory) {
        viewModelScope.launch {
            repository.updateTask(taskId, title, durationMinutes, category)
                .onFailure { _actionError.value = it.localizedMessage ?: "Couldn't update task." }
        }
    }

    fun toggleTask(task: PlannerTask) {
        viewModelScope.launch {
            repository.toggleTaskStatus(task)
                .onFailure { _actionError.value = it.localizedMessage ?: "Couldn't update task." }
        }
    }

    fun deleteTask(taskId: String) {
        viewModelScope.launch {
            repository.deleteTask(taskId)
                .onFailure { _actionError.value = it.localizedMessage ?: "Couldn't delete task." }
        }
    }

    // --- Focus Timer ---
    fun selectFocusMode(mode: FocusMode) {
        timerJob?.cancel()
        timerBridge?.stop()
        val state = _timerState.value
        val mins = when (mode) {
            FocusMode.POMODORO -> state.customPomodoroMinutes
            FocusMode.SHORT_BREAK -> state.customShortBreakMinutes
            FocusMode.LONG_BREAK -> state.customLongBreakMinutes
        }
        _timerState.value = state.copy(
            mode = mode,
            totalSeconds = mins * 60,
            remainingSeconds = mins * 60,
            isRunning = false,
            completedMessage = null,
        )
    }

    fun selectActiveTask(taskTitle: String, suggestedMinutes: Int? = null) {
        val state = _timerState.value
        val shouldApplyDuration = !state.isRunning && suggestedMinutes != null && state.mode == FocusMode.POMODORO
        val nextTotal = if (shouldApplyDuration) suggestedMinutes!!.coerceIn(5, 90) * 60 else state.totalSeconds
        _timerState.value = state.copy(
            activeTaskTitle = taskTitle,
            totalSeconds = nextTotal,
            remainingSeconds = if (shouldApplyDuration) nextTotal else state.remainingSeconds,
        )
    }

    fun updateTimerSettings(
        ambientSound: String,
        pomodoroMins: Int,
        shortBreakMins: Int,
        longBreakMins: Int,
        ambientEnabled: Boolean = _timerState.value.ambientEnabled,
        ambientVolume: Float = _timerState.value.ambientVolume,
    ) {
        val safePomo = pomodoroMins.coerceIn(5, 90)
        val safeShort = shortBreakMins.coerceIn(1, 30)
        val safeLong = longBreakMins.coerceIn(5, 60)
        val safeVol = ambientVolume.coerceIn(0f, 1f)
        val state = _timerState.value
        val newModeMins = when (state.mode) {
            FocusMode.POMODORO -> safePomo
            FocusMode.SHORT_BREAK -> safeShort
            FocusMode.LONG_BREAK -> safeLong
        }
        _timerState.value = state.copy(
            ambientSound = ambientSound,
            ambientEnabled = ambientEnabled,
            ambientVolume = safeVol,
            customPomodoroMinutes = safePomo,
            customShortBreakMinutes = safeShort,
            customLongBreakMinutes = safeLong,
            totalSeconds = if (!state.isRunning) newModeMins * 60 else state.totalSeconds,
            remainingSeconds = if (!state.isRunning) newModeMins * 60 else state.remainingSeconds,
        )
        val currentLayers = _settingsState.value.activeMixerLayers
        val syncedLayers = if (currentLayers.size <= 1) {
            mapOf(AmbientSound.fromLabel(ambientSound).id to safeVol)
        } else {
            currentLayers
        }
        val mixRaw = MomoPreferences.serializeMixerLayers(syncedLayers)
        _settingsState.value = _settingsState.value.copy(
            ambientEnabled = ambientEnabled,
            ambientSound = ambientSound,
            ambientVolume = safeVol,
            activeMixerLayers = syncedLayers,
        )
        preferences?.setAmbientSettings(ambientEnabled, ambientSound, safeVol)
        preferences?.setMixerLayers(syncedLayers)
        timerBridge?.updateAudio(ambientEnabled, ambientSound, safeVol, mixRaw)
    }

    fun toggleTimerRunning() {
        val state = _timerState.value
        if (state.isRunning) {
            timerJob?.cancel()
            _timerState.value = state.copy(isRunning = false)
            timerBridge?.pause()
        } else {
            val startRemaining = if (state.remainingSeconds <= 0) state.totalSeconds else state.remainingSeconds
            _timerState.value = state.copy(remainingSeconds = startRemaining, isRunning = true, completedMessage = null)
            if (timerBridge != null) {
                if (timerBridge.snapshot.value.isActive) {
                    timerBridge.resume()
                } else {
                    val mixRaw = MomoPreferences.serializeMixerLayers(_settingsState.value.activeMixerLayers)
                    timerBridge.start(
                        totalSeconds = state.totalSeconds,
                        remainingSeconds = startRemaining,
                        taskTitle = state.activeTaskTitle,
                        ambientEnabled = state.ambientEnabled,
                        ambientSound = state.ambientSound,
                        ambientVolume = state.ambientVolume,
                        mixerLayersRaw = mixRaw,
                    )
                }
            } else {
                startLocalTimerLoop()
            }
        }
    }

    private fun startLocalTimerLoop() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (_timerState.value.remainingSeconds > 0 && _timerState.value.isRunning) {
                delay(1000L)
                val updated = _timerState.value.remainingSeconds - 1
                _timerState.value = _timerState.value.copy(remainingSeconds = updated.coerceAtLeast(0))
            }
            if (_timerState.value.remainingSeconds == 0 && _timerState.value.isRunning) {
                completeSessionInternal(completedFull = true)
            }
        }
    }

    fun endAndLogSession() {
        timerJob?.cancel()
        timerBridge?.stop()
        val state = _timerState.value
        val elapsedMinutes = ((state.totalSeconds - state.remainingSeconds) / 60).coerceAtLeast(1)
        if (elapsedMinutes >= 1 && state.remainingSeconds < state.totalSeconds) {
            viewModelScope.launch {
                completeSessionInternal(completedFull = false, overrideMinutes = elapsedMinutes)
            }
        } else {
            selectFocusMode(state.mode)
        }
    }

    private suspend fun completeSessionInternal(completedFull: Boolean, overrideMinutes: Int? = null) {
        val state = _timerState.value
        val mins = overrideMinutes ?: (state.totalSeconds / 60).coerceAtLeast(1)
        val xp = if (state.mode == FocusMode.POMODORO) maxOf(10, mins) else 10
        repository.recordFocusSession(
            taskTitle = state.activeTaskTitle,
            mode = state.mode,
            durationMinutes = mins,
            ambientSound = state.ambientSound,
            currentProfile = currentProfile(),
        ).onSuccess {
            val nextMsg = if (completedFull) {
                "Session complete! +$xp XP added to your Focus Garden."
            } else {
                "Logged ${mins}m session (+$xp XP). Rest up!"
            }
            _timerState.value = state.copy(
                isRunning = false,
                remainingSeconds = state.totalSeconds,
                completedMessage = nextMsg,
            )
        }.onFailure {
            _actionError.value = it.localizedMessage ?: "Couldn't save focus session."
            _timerState.value = state.copy(isRunning = false, remainingSeconds = state.totalSeconds)
        }
    }

    // --- Momo AI Buddy ---
    fun sendChatMessage(prompt: String) {
        if (isGuestMode) {
            _aiError.value = "Sign in with Google to chat with Momo AI Buddy."
            return
        }
        val clean = prompt.trim()
        if (clean.isEmpty() || _aiBusy.value) return
        _aiError.value = null
        _aiBusy.value = true

        viewModelScope.launch {
            try {
                val historySnapshot = (chatState.value as? UiState.Success)?.data.orEmpty()
                repository.saveChatMessage(sender = "USER", text = clean)
                    .onFailure {
                        _aiError.value = it.localizedMessage ?: "Couldn't save your message."
                        _aiBusy.value = false
                        return@launch
                    }

                val profile = currentProfile()
                val moodLabel = MoodOption.fromRaw(profile?.currentMood.orEmpty()).label
                val today = DateUtils.todayDateKey()
                val cups = if (profile?.waterDateKey == today) profile.waterCups else 0L
                val goal = profile?.waterGoalCups ?: 8L
                val pendingTasks = ((tasksState.value as? UiState.Success)?.data.orEmpty())
                    .filter { it.status != "DONE" }
                    .map { "${it.title} (${it.durationMinutes}m)" }

                aiRepository.askMomo(
                    userMessage = clean,
                    moodLabel = moodLabel,
                    waterSummary = "$cups of $goal cups",
                    pendingTasks = pendingTasks,
                    recentHistory = historySnapshot,
                ).onSuccess { reply ->
                    repository.saveChatMessage(
                        sender = "MOMO",
                        text = reply.text,
                        suggestedTasks = reply.suggestedTasks,
                    ).onFailure {
                        _aiError.value = it.localizedMessage ?: "Couldn't save Momo's reply."
                    }
                }.onFailure { error ->
                    _aiError.value = error.localizedMessage ?: "Momo couldn't respond right now."
                }
            } finally {
                _aiBusy.value = false
            }
        }
    }

    fun applyPlanFromMessage(messageId: String, tasks: List<SuggestedTaskItem>) {
        if (isGuestMode) {
            _aiError.value = "Sign in with Google to apply AI-generated plans."
            return
        }
        if (tasks.isEmpty()) return
        viewModelScope.launch {
            repository.applySuggestedPlan(messageId, tasks)
                .onFailure { _actionError.value = it.localizedMessage ?: "Couldn't add tasks to planner." }
        }
    }

    fun refreshWeeklyInsight() {
        if (isGuestMode) {
            _insightState.value = UiState.Error("Sign in with Google to generate Gemini weekly insights.")
            return
        }
        val sessions = (sessionsState.value as? UiState.Success)?.data.orEmpty()
        val habits = (habitsState.value as? UiState.Success)?.data.orEmpty()
        val profile = currentProfile()
        val today = DateUtils.todayDateKey()
        val weekly = DateUtils.computeStatsSummary(sessions, habits, com.example.data.StatsTimeframe.WEEKLY, today)
        val waterCups = if (profile?.waterDateKey == today) profile.waterCups.toInt() else 0
        val waterGoal = profile?.waterGoalCups?.toInt() ?: 8
        val streak = profile?.streakDays?.toInt() ?: 0

        _insightState.value = UiState.Loading
        viewModelScope.launch {
            aiRepository.generateWeeklyInsight(
                totalFocusMinutes = weekly.totalFocusMinutes,
                sessionCount = weekly.sessionCount,
                habitsDoneToday = weekly.habitsDoneToday,
                totalHabits = weekly.totalHabits,
                waterCups = waterCups,
                waterGoal = waterGoal,
                streakDays = streak,
            ).onSuccess { text ->
                _insightState.value = UiState.Success(text)
            }.onFailure { error ->
                _insightState.value = UiState.Error(error.localizedMessage ?: "Couldn't generate insight.")
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        coFocusListenJob?.cancel()
    }
}
