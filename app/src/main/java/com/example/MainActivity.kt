package com.example

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.Crossfade
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.core.DateUtils
import com.example.core.FocusTimerService
import com.example.core.LocalMomoStrings
import com.example.core.MomoNotificationHelper
import com.example.core.MomoPreferences
import com.example.core.MomoStrings
import com.example.core.ServiceTimerSnapshot
import com.example.core.SoundRecipe
import com.example.core.ThemeMode
import com.example.core.attemptAutoSignIn
import com.example.core.configureAppCheck
import com.example.core.signOutUser
import com.example.data.CoFocusRepository
import com.example.data.LocalGuestMomoDataSource
import com.example.data.MomoAiRepository
import com.example.data.MomoRepository
import com.example.data.UiState
import com.example.ui.components.BrainDumpSheet
import com.example.ui.components.CoFocusRoomSheet
import com.example.ui.components.MomoBottomNavBar
import com.example.ui.components.MomoNavRail
import com.example.ui.components.MomoTab
import com.example.ui.components.SoundMixerSheet
import com.example.ui.screens.FocusTimerScreen
import com.example.ui.screens.HabitsWellnessScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.MomoAiBuddyScreen
import com.example.ui.screens.SplashWelcomeScreen
import com.example.ui.screens.StatisticsProgressScreen
import com.example.ui.theme.MomoPalette
import com.example.ui.theme.MomoTheme
import com.example.ui.viewmodel.MomoViewModel
import com.example.ui.viewmodel.TimerServiceBridge
import com.example.widget.MomoAppWidgetProvider
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map

class AndroidTimerServiceBridge(private val appContext: Context) : TimerServiceBridge {
    override val snapshot: StateFlow<ServiceTimerSnapshot> = FocusTimerService.timerSnapshot

    override fun start(
        totalSeconds: Int,
        remainingSeconds: Int,
        taskTitle: String,
        ambientEnabled: Boolean,
        ambientSound: String,
        ambientVolume: Float,
        mixerLayersRaw: String,
    ) {
        val intent = FocusTimerService.startIntent(
            context = appContext,
            totalSeconds = totalSeconds,
            remainingSeconds = remainingSeconds,
            taskTitle = taskTitle,
            ambientEnabled = ambientEnabled,
            ambientSound = ambientSound,
            ambientVolume = ambientVolume,
            mixerLayersRaw = mixerLayersRaw,
        )
        try {
            ContextCompat.startForegroundService(appContext, intent)
        } catch (_: Exception) {
            appContext.startService(intent)
        }
    }

    override fun pause() {
        try {
            appContext.startService(FocusTimerService.pauseIntent(appContext))
        } catch (_: Exception) {
        }
    }

    override fun resume() {
        try {
            appContext.startService(FocusTimerService.resumeIntent(appContext))
        } catch (_: Exception) {
        }
    }

    override fun stop() {
        try {
            appContext.startService(FocusTimerService.stopIntent(appContext))
        } catch (_: Exception) {
        }
    }

    override fun updateAudio(
        ambientEnabled: Boolean,
        ambientSound: String,
        ambientVolume: Float,
        mixerLayersRaw: String,
    ) {
        if (!snapshot.value.isActive) return
        try {
            appContext.startService(
                FocusTimerService.updateAudioIntent(
                    context = appContext,
                    ambientEnabled = ambientEnabled,
                    ambientSound = ambientSound,
                    ambientVolume = ambientVolume,
                    mixerLayersRaw = mixerLayersRaw,
                )
            )
        } catch (_: Exception) {
        }
    }
}

class MainActivity : ComponentActivity() {
    private val pendingTabState = mutableStateOf<MomoTab?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI, ViewModels, or Firebase operations.
        configureAppCheck(this, intent)
        MomoNotificationHelper.ensureChannels(this)
        handleOpenTabIntent(intent)

        // STEP 2: Enable edge-to-edge display and render Momo Compose UI.
        enableEdgeToEdge()
        setContent {
            MomoAppRoot(
                requestedTab = pendingTabState.value,
                onRequestedTabConsumed = { pendingTabState.value = null },
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleOpenTabIntent(intent)
    }

    private fun handleOpenTabIntent(intent: Intent?) {
        when (intent?.getStringExtra(MomoAppWidgetProvider.EXTRA_OPEN_TAB)) {
            "focus" -> pendingTabState.value = MomoTab.FOCUS
        }
    }
}

@Composable
private fun MomoAppRoot(
    requestedTab: MomoTab? = null,
    onRequestedTabConsumed: () -> Unit = {},
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val preferences = remember(context) { MomoPreferences(context.applicationContext) }
    val timerBridge = remember(context) { AndroidTimerServiceBridge(context.applicationContext) }
    val initialPrefs = remember { preferences.load() }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var isGuestSession by remember { mutableStateOf(initialPrefs.isGuestSession && Firebase.auth.currentUser == null) }
    var themeMode by remember { mutableStateOf(initialPrefs.themeMode) }
    var colorPalette by remember { mutableStateOf(initialPrefs.colorPalette) }
    var selectedGoals by remember { mutableStateOf(initialPrefs.guestGoals.toSet()) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
            if (auth.currentUser != null) {
                isGuestSession = false
                preferences.setGuestSession(false)
            }
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        if (currentUser == null && !isGuestSession) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = {
                    currentUser = Firebase.auth.currentUser
                    isGuestSession = false
                    preferences.setGuestSession(false)
                },
                onUnauthenticated = { },
                scope = scope,
            )
        }
    }

    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    CompositionLocalProvider(LocalMomoStrings provides MomoStrings.English) {
        MomoTheme(
            darkTheme = darkTheme,
            palette = colorPalette,
        ) {
            val activeUser = currentUser
            when {
                activeUser == null && !isGuestSession -> {
                    SplashWelcomeScreen(
                        selectedGoals = selectedGoals,
                        onToggleGoal = { id ->
                            selectedGoals = if (id in selectedGoals) selectedGoals - id else selectedGoals + id
                        },
                        onAuthSuccess = {
                            currentUser = Firebase.auth.currentUser
                            isGuestSession = false
                            preferences.setGuestSession(false)
                        },
                        onContinueAsGuest = {
                            preferences.setGuestSession(true, selectedGoals.toList())
                            isGuestSession = true
                        },
                    )
                }

                else -> {
                    val sessionKey = activeUser?.uid ?: "offline_guest_session"
                    key(sessionKey) {
                        val viewModel: MomoViewModel = viewModel(
                            key = sessionKey,
                            factory = viewModelFactory {
                                initializer {
                                    val dataSource = if (activeUser != null) {
                                        MomoRepository(context.applicationContext)
                                    } else {
                                        LocalGuestMomoDataSource(context.applicationContext)
                                    }
                                    MomoViewModel(
                                        repository = dataSource,
                                        aiRepository = MomoAiRepository(),
                                        selectedGoals = selectedGoals.toList(),
                                        preferences = preferences,
                                        timerBridge = timerBridge,
                                        coFocusRepo = if (activeUser != null) CoFocusRepository(context.applicationContext) else null,
                                        onReminderToggled = { waterEnabled, habitEnabled ->
                                            MomoNotificationHelper.scheduleWaterReminder(context.applicationContext, waterEnabled)
                                            MomoNotificationHelper.scheduleHabitReminder(context.applicationContext, habitEnabled)
                                        },
                                    )
                                }
                            },
                        )

                        MomoAuthenticatedShell(
                            viewModel = viewModel,
                            userEmail = activeUser?.email,
                            requestedTab = requestedTab,
                            onRequestedTabConsumed = onRequestedTabConsumed,
                            onThemeModeChanged = { mode -> themeMode = mode },
                            onColorPaletteChanged = { palette -> colorPalette = palette },
                            onSignInFromGuest = {
                                preferences.setGuestSession(false)
                                isGuestSession = false
                            },
                            onSignOut = {
                                if (activeUser != null) {
                                    signOutUser(
                                        credentialManager = credentialManager,
                                        scope = scope,
                                        onSignOutComplete = { currentUser = null },
                                    )
                                } else {
                                    preferences.setGuestSession(false)
                                    isGuestSession = false
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MomoAuthenticatedShell(
    viewModel: MomoViewModel,
    userEmail: String?,
    requestedTab: MomoTab?,
    onRequestedTabConsumed: () -> Unit,
    onThemeModeChanged: (ThemeMode) -> Unit,
    onColorPaletteChanged: (MomoPalette) -> Unit,
    onSignInFromGuest: () -> Unit,
    onSignOut: () -> Unit,
) {
    val context = LocalContext.current
    val preferences = remember(context) { MomoPreferences(context.applicationContext) }
    var currentTab by remember { mutableStateOf(MomoTab.HOME) }
    var showBrainDumpSheet by remember { mutableStateOf(false) }
    var showSoundMixerSheet by remember { mutableStateOf(false) }
    var showCoFocusSheet by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(requestedTab) {
        if (requestedTab != null) {
            currentTab = requestedTab
            onRequestedTabConsumed()
        }
    }

    BackHandler(enabled = currentTab != MomoTab.HOME) {
        currentTab = MomoTab.HOME
    }

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val habitsState by viewModel.habitsState.collectAsStateWithLifecycle()
    val tasksState by viewModel.tasksState.collectAsStateWithLifecycle()
    val sessionsState by viewModel.sessionsState.collectAsStateWithLifecycle()
    val chatState by viewModel.chatState.collectAsStateWithLifecycle()
    val settingsState by viewModel.settingsState.collectAsStateWithLifecycle()
    val aiBusy by viewModel.aiBusy.collectAsStateWithLifecycle()
    val aiError by viewModel.aiError.collectAsStateWithLifecycle()
    val insightState by viewModel.insightState.collectAsStateWithLifecycle()
    val actionError by viewModel.actionError.collectAsStateWithLifecycle()
    val brainDumpBusy by viewModel.brainDumpBusy.collectAsStateWithLifecycle()
    val brainDumpError by viewModel.brainDumpError.collectAsStateWithLifecycle()
    val brainDumpPlan by viewModel.brainDumpPlan.collectAsStateWithLifecycle()
    val coFocusRoomCode by viewModel.coFocusRoomCode.collectAsStateWithLifecycle()
    val coFocusMembers by viewModel.coFocusMembers.collectAsStateWithLifecycle()
    val coFocusError by viewModel.coFocusError.collectAsStateWithLifecycle()

    // Minute-granularity stream so the shell and widget never recompose/refresh every second.
    val widgetTimerSummary by remember(viewModel) {
        viewModel.timerState
            .map { state ->
                val minuteLabel = if (state.isRunning) {
                    val mins = ((state.remainingSeconds + 59) / 60).coerceAtLeast(1)
                    "${mins}m left"
                } else {
                    ""
                }
                state.isRunning to minuteLabel
            }
            .distinctUntilChanged()
    }.collectAsStateWithLifecycle(initialValue = false to "")

    val profile = (profileState as? UiState.Success)?.data
    val habits = (habitsState as? UiState.Success)?.data.orEmpty()
    val tasks = (tasksState as? UiState.Success)?.data.orEmpty()
    val sessions = (sessionsState as? UiState.Success)?.data.orEmpty()
    val messages = (chatState as? UiState.Success)?.data.orEmpty()
    val gentleToday = settingsState.isGentleToday()

    // Apply any +1 Water taps made from the Home Screen widget once profile loads
    LaunchedEffect(profile?.id) {
        if (profile != null) {
            viewModel.syncPendingWidgetWater()
        }
    }

    // Throttle widget writes/broadcasts strictly to minute, mode, or profile summary changes.
    val widgetName = profile?.displayName?.substringBefore(" ")?.ifBlank { "Friend" }.orEmpty()
    val widgetStreak = profile?.streakDays?.toInt() ?: 0
    val widgetWaterGoal = profile?.waterGoalCups?.toInt() ?: 8
    val widgetWaterToday = remember(profile?.waterDateKey, profile?.waterCups) {
        val today = DateUtils.todayDateKey()
        if (profile?.waterDateKey == today) profile.waterCups.toInt() else 0
    }
    LaunchedEffect(
        profile != null,
        widgetName,
        widgetStreak,
        widgetWaterToday,
        widgetWaterGoal,
        gentleToday,
        widgetTimerSummary,
    ) {
        if (profile != null) {
            preferences.saveWidgetSnapshot(
                displayName = widgetName,
                streakDays = widgetStreak,
                waterCups = widgetWaterToday,
                waterGoal = widgetWaterGoal,
                timerLabel = widgetTimerSummary.second,
                gentleMode = gentleToday,
            )
            MomoAppWidgetProvider.requestRefresh(context)
        }
    }

    LaunchedEffect(actionError) {
        val msg = actionError
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearActionError()
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        if (useNavRail) {
            Row(modifier = Modifier.fillMaxSize()) {
                MomoNavRail(
                    currentTab = currentTab,
                    onSelectTab = { currentTab = it },
                )
                Scaffold(
                    modifier = Modifier.weight(1f),
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                ) { innerPadding ->
                    Box(modifier = Modifier.padding(innerPadding).fillMaxSize()) {
                        MomoTabContent(
                            currentTab = currentTab,
                            profile = profile,
                            habits = habits,
                            tasks = tasks,
                            sessions = sessions,
                            messages = messages,
                            settingsState = settingsState,
                            aiBusy = aiBusy,
                            aiError = aiError,
                            insightState = insightState,
                            userEmail = userEmail,
                            coFocusMemberCount = coFocusMembers.size,
                            viewModel = viewModel,
                            onSelectTab = { currentTab = it },
                            onOpenBrainDump = { showBrainDumpSheet = true },
                            onOpenMixer = { showSoundMixerSheet = true },
                            onOpenCoFocus = { showCoFocusSheet = true },
                            onThemeModeChanged = onThemeModeChanged,
                            onColorPaletteChanged = onColorPaletteChanged,
                            onSignInFromGuest = onSignInFromGuest,
                            onSignOut = onSignOut,
                        )
                    }
                }
            }
        } else {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = MaterialTheme.colorScheme.background,
                contentWindowInsets = WindowInsets.statusBars,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    MomoBottomNavBar(
                        currentTab = currentTab,
                        onSelectTab = { currentTab = it },
                    )
                },
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .padding(innerPadding)
                        .fillMaxSize(),
                ) {
                    MomoTabContent(
                        currentTab = currentTab,
                        profile = profile,
                        habits = habits,
                        tasks = tasks,
                        sessions = sessions,
                        messages = messages,
                        settingsState = settingsState,
                        aiBusy = aiBusy,
                        aiError = aiError,
                        insightState = insightState,
                        userEmail = userEmail,
                        coFocusMemberCount = coFocusMembers.size,
                        viewModel = viewModel,
                        onSelectTab = { currentTab = it },
                        onOpenBrainDump = { showBrainDumpSheet = true },
                        onOpenMixer = { showSoundMixerSheet = true },
                        onOpenCoFocus = { showCoFocusSheet = true },
                        onThemeModeChanged = onThemeModeChanged,
                        onColorPaletteChanged = onColorPaletteChanged,
                        onSignInFromGuest = onSignInFromGuest,
                        onSignOut = onSignOut,
                    )
                }
            }
        }
    }

    if (showBrainDumpSheet) {
        BrainDumpSheet(
            isBusy = brainDumpBusy,
            errorMessage = brainDumpError,
            plan = brainDumpPlan,
            equippedAccessory = profile?.equippedAccessory.orEmpty(),
            onDismiss = {
                showBrainDumpSheet = false
                viewModel.clearBrainDump()
            },
            onSubmitDump = { viewModel.submitBrainDump(it) },
            onStartStarterFocus = { step ->
                viewModel.startFocusWithStep(step)
                showBrainDumpSheet = false
                viewModel.clearBrainDump()
                currentTab = MomoTab.FOCUS
            },
            onAddPlanToPlanner = { plan ->
                viewModel.saveBrainDumpToPlanner(plan)
                showBrainDumpSheet = false
                viewModel.clearBrainDump()
            },
            onLogWaterCup = { viewModel.logWaterCup() },
        )
    }

    if (showSoundMixerSheet) {
        val customRecipes = remember(settingsState.savedMixerRecipesRaw) {
            SoundRecipe.parseCustomRecipes(settingsState.savedMixerRecipesRaw)
        }
        val ambientEnabled by remember(viewModel) {
            viewModel.timerState.map { it.ambientEnabled }.distinctUntilChanged()
        }.collectAsStateWithLifecycle(initialValue = settingsState.ambientEnabled)
        SoundMixerSheet(
            activeLayers = settingsState.activeMixerLayers,
            customRecipes = customRecipes,
            isAmbientEnabled = ambientEnabled,
            errorMessage = null,
            onToggleLayer = { viewModel.toggleMixerLayer(it) },
            onLayerVolumeChange = { sound, vol -> viewModel.setMixerLayerVolume(sound, vol) },
            onApplyRecipe = { viewModel.applySoundRecipe(it) },
            onSaveCustomRecipe = { viewModel.saveCustomSoundRecipe(it) },
            onDeleteCustomRecipe = { viewModel.deleteCustomSoundRecipe(it) },
            onDismiss = { showSoundMixerSheet = false },
        )
    }

    if (showCoFocusSheet) {
        val coFocusTimer by remember(viewModel) {
            viewModel.timerState
                .map { state -> ((state.remainingSeconds + 59) / 60).coerceAtLeast(1) to state.isRunning }
                .distinctUntilChanged()
        }.collectAsStateWithLifecycle(initialValue = 25 to false)
        CoFocusRoomSheet(
            isGuestMode = viewModel.isGuestMode,
            activeRoomCode = coFocusRoomCode,
            members = coFocusMembers,
            errorMessage = coFocusError,
            myDisplayName = profile?.displayName.orEmpty().ifBlank { "Friend" },
            myAccessory = profile?.equippedAccessory.orEmpty(),
            myRemainingMinutes = coFocusTimer.first,
            myIsRunning = coFocusTimer.second,
            onCreateRoom = { viewModel.createCoFocusRoom() },
            onJoinRoom = { code -> viewModel.joinCoFocusRoom(code) },
            onLeaveRoom = { viewModel.leaveCoFocusRoom() },
            onSendSilentWave = { viewModel.sendSilentCoFocusWave() },
            onDismiss = { showCoFocusSheet = false },
        )
    }
}

@Composable
private fun MomoTabContent(
    currentTab: MomoTab,
    profile: com.example.data.UserProfile?,
    habits: List<com.example.data.Habit>,
    tasks: List<com.example.data.PlannerTask>,
    sessions: List<com.example.data.FocusSession>,
    messages: List<com.example.data.ChatMessage>,
    settingsState: com.example.core.MomoSettingsSnapshot,
    aiBusy: Boolean,
    aiError: String?,
    insightState: UiState<String>,
    userEmail: String?,
    coFocusMemberCount: Int,
    viewModel: MomoViewModel,
    onSelectTab: (MomoTab) -> Unit,
    onOpenBrainDump: () -> Unit,
    onOpenMixer: () -> Unit,
    onOpenCoFocus: () -> Unit,
    onThemeModeChanged: (ThemeMode) -> Unit,
    onColorPaletteChanged: (MomoPalette) -> Unit,
    onSignInFromGuest: () -> Unit,
    onSignOut: () -> Unit,
) {
    Crossfade(targetState = currentTab, label = "momo_tab_crossfade") { tab ->
        when (tab) {
            MomoTab.HOME -> HomeDashboardScreen(
                profile = profile,
                habits = habits,
                tasks = tasks,
                sessions = sessions,
                userEmail = userEmail,
                isGuestMode = viewModel.isGuestMode,
                themeMode = settingsState.themeMode,
                colorPalette = settingsState.colorPalette,
                waterReminderEnabled = settingsState.waterReminderEnabled,
                habitReminderEnabled = settingsState.habitReminderEnabled,
                gentleMode = settingsState.isGentleToday(),
                onToggleGentleMode = { viewModel.setGentleMode(it) },
                onOpenBrainDump = onOpenBrainDump,
                onLogWater = { viewModel.logWaterCup() },
                onStartFocusForTask = { title, mins ->
                    viewModel.selectActiveTask(title, mins)
                    onSelectTab(MomoTab.FOCUS)
                },
                onOpenMomoBuddy = { onSelectTab(MomoTab.MOMO) },
                onToggleTask = { viewModel.toggleTask(it) },
                onCreateTask = { title, mins ->
                    viewModel.createTask(title, mins, com.example.data.TaskCategory.FOCUS)
                },
                onEditTask = { id, title, mins, cat -> viewModel.editTask(id, title, mins, cat) },
                onDeleteTask = { id -> viewModel.deleteTask(id) },
                onUpdateProfileDetails = { name, goal -> viewModel.updateProfileDetails(name, goal) },
                onSelectThemeMode = { mode ->
                    viewModel.setThemeMode(mode)
                    onThemeModeChanged(mode)
                },
                onSelectColorPalette = { palette ->
                    viewModel.setColorPalette(palette)
                    onColorPaletteChanged(palette)
                },
                onToggleWaterReminder = { viewModel.setWaterReminderEnabled(it) },
                onToggleHabitReminder = { viewModel.setHabitReminderEnabled(it) },
                onSignInFromGuest = onSignInFromGuest,
                onSignOut = onSignOut,
            )

            MomoTab.FOCUS -> {
                // Scoped strictly to the Focus tab so Habits, Stats, Home & AI never recompose every second.
                val timerState by viewModel.timerState.collectAsStateWithLifecycle()
                FocusTimerScreen(
                    timerState = timerState,
                    tasks = tasks,
                    equippedAccessory = profile?.equippedAccessory.orEmpty(),
                    activeMixerLayerCount = settingsState.activeMixerLayers.size.coerceAtLeast(1),
                    coFocusMemberCount = coFocusMemberCount,
                    onOpenMixer = onOpenMixer,
                    onOpenCoFocus = onOpenCoFocus,
                    onSelectMode = { viewModel.selectFocusMode(it) },
                    onToggleRunning = { viewModel.toggleTimerRunning() },
                    onEndSession = { viewModel.endAndLogSession() },
                    onSelectTask = { title, mins -> viewModel.selectActiveTask(title, mins) },
                    onUpdateSettings = { sound, p, s, l, ambientOn, vol ->
                        viewModel.updateTimerSettings(sound, p, s, l, ambientOn, vol)
                    },
                    onSelectAmbientSound = { viewModel.selectAmbientSound(it) },
                    onToggleAmbient = { viewModel.setAmbientEnabled(it) },
                    onVolumeChange = { viewModel.setAmbientVolume(it) },
                    onDismissCompleted = { viewModel.clearTimerCompletedMessage() },
                )
            }

            MomoTab.HABITS -> HabitsWellnessScreen(
                profile = profile,
                habits = habits,
                onLogWater = { viewModel.logWaterCup() },
                onSelectMood = { viewModel.selectMood(it) },
                onToggleHabit = { viewModel.toggleHabit(it) },
                onCreateHabit = { title, subtitle, icon -> viewModel.createHabit(title, subtitle, icon) },
                onEditHabit = { id, title, subtitle, icon -> viewModel.editHabit(id, title, subtitle, icon) },
                onDeleteHabit = { viewModel.deleteHabit(it) },
            )

            MomoTab.STATS -> StatisticsProgressScreen(
                profile = profile,
                habits = habits,
                sessions = sessions,
                insightState = insightState,
                onRefreshInsight = { viewModel.refreshWeeklyInsight() },
            )

            MomoTab.MOMO -> MomoAiBuddyScreen(
                profile = profile,
                messages = messages,
                isBusy = aiBusy,
                aiError = aiError,
                isGuestMode = viewModel.isGuestMode,
                onSignInFromGuest = onSignInFromGuest,
                onOpenBrainDump = onOpenBrainDump,
                onSendMessage = { viewModel.sendChatMessage(it) },
                onApplyPlan = { msgId, suggested -> viewModel.applyPlanFromMessage(msgId, suggested) },
                onEquipAccessory = { viewModel.equipAccessory(it) },
                onDismissError = { viewModel.clearAiError() },
            )
        }
    }
}
