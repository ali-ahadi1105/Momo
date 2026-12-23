package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.example.core.AmbientSound
import com.example.core.DateUtils
import com.example.data.FocusMode
import com.example.data.FocusSession
import com.example.data.Habit
import com.example.data.PlannerTask
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.screens.FocusTimerScreen
import com.example.ui.screens.HabitsWellnessScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.MomoAiBuddyScreen
import com.example.ui.screens.StatisticsProgressScreen
import com.example.ui.theme.MomoPalette
import com.example.ui.theme.MomoTheme
import com.example.ui.viewmodel.TimerState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w412dp-h915dp-xxhdpi")
class MomoUiRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun homeDashboard_showsAvatarEditDeleteAndSettingsSheet() {
        var deletedTaskId = ""
        var waterLogged = false
        var selectedPalette: MomoPalette? = null
        val profile = UserProfile(displayName = "Ava", streakDays = 3, xp = 120, equippedAccessory = "GLASSES")
        val tasks = listOf(PlannerTask(id = "t1", title = "Read notes", durationMinutes = 25))

        composeTestRule.setContent {
            MomoTheme {
                HomeDashboardScreen(
                    profile = profile,
                    habits = emptyList(),
                    tasks = tasks,
                    sessions = emptyList(),
                    userEmail = null,
                    isGuestMode = true,
                    onLogWater = { waterLogged = true },
                    onStartFocusForTask = { _, _ -> },
                    onOpenMomoBuddy = {},
                    onToggleTask = {},
                    onCreateTask = { _, _ -> },
                    onDeleteTask = { deletedTaskId = it },
                    onSelectColorPalette = { selectedPalette = it },
                    onSignOut = {},
                )
            }
        }

        // Legacy "GLASSES" gracefully maps to glasses-free Mint Sprout
        composeTestRule.onNodeWithTag("momo_avatar_sprout").assertIsDisplayed()
        composeTestRule.onNodeWithTag("home_water_quick_add").performClick()
        assertTrue(waterLogged)

        composeTestRule.onNodeWithTag("delete_task_t1").performScrollTo().performClick()
        assertEquals("t1", deletedTaskId)

        composeTestRule.onNodeWithTag("notifications_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("palette_option_matcha").performScrollTo().assertIsDisplayed().performClick()
        assertEquals(MomoPalette.MATCHA, selectedPalette)
        composeTestRule.onNodeWithTag("palette_option_peach").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("palette_option_sky").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("theme_option_dark").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("water_reminder_switch").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("lang_option_fa").assertDoesNotExist()
    }

    @Test
    fun focusTimer_rendersAmbientControlsSoundLibraryAndTogglesMute() {
        var toggledAmbient: Boolean? = null
        var selectedSound: AmbientSound? = null
        composeTestRule.setContent {
            MomoTheme {
                FocusTimerScreen(
                    timerState = TimerState(ambientEnabled = true, ambientVolume = 0.5f),
                    tasks = emptyList(),
                    equippedAccessory = "BOW",
                    onSelectMode = {},
                    onToggleRunning = {},
                    onEndSession = {},
                    onSelectTask = { _, _ -> },
                    onUpdateSettings = { _, _, _, _, _, _ -> },
                    onSelectAmbientSound = { selectedSound = it },
                    onToggleAmbient = { toggledAmbient = it },
                    onDismissCompleted = {},
                )
            }
        }

        composeTestRule.onNodeWithTag("momo_avatar_bow").assertIsDisplayed()
        composeTestRule.onNodeWithTag("ambient_mute_toggle").performScrollTo().performClick()
        assertEquals(false, toggledAmbient)
        composeTestRule.onNodeWithTag("ambient_volume_slider").performScrollTo().assertIsDisplayed()

        // Open 10-track Focus Sound Library and select Calm Piano
        composeTestRule.onNodeWithTag("open_sound_library_button").performScrollTo().performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("sound_item_rain_on_leaves").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("sound_item_calm_piano").performScrollTo().assertIsDisplayed().performClick()
        assertEquals(AmbientSound.CALM_PIANO, selectedSound)
    }

    @Test
    fun habitsScreen_allowsEditDeleteAndWaterLog() {
        var waterClicked = false
        var deletedHabit = ""
        val habit = Habit(id = "h1", title = "Stretch", subtitle = "5 min")

        composeTestRule.setContent {
            MomoTheme {
                HabitsWellnessScreen(
                    profile = UserProfile(waterCups = 2, waterGoalCups = 8, waterDateKey = DateUtils.todayDateKey()),
                    habits = listOf(habit),
                    onLogWater = { waterClicked = true },
                    onSelectMood = {},
                    onToggleHabit = {},
                    onCreateHabit = { _, _, _ -> },
                    onDeleteHabit = { deletedHabit = it },
                )
            }
        }

        composeTestRule.onNodeWithTag("log_water_button").performClick()
        assertTrue(waterClicked)
        composeTestRule.onNodeWithTag("edit_habit_h1").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("delete_habit_h1").performScrollTo().performClick()
        assertEquals("h1", deletedHabit)
    }

    @Test
    fun statisticsScreen_switchesDailyWeeklyMonthlyWithRealDeltas() {
        val today = DateUtils.todayDateKey()
        val sessions = listOf(
            FocusSession(id = "1", dateKey = today, mode = FocusMode.POMODORO.name, durationMinutes = 30),
            FocusSession(id = "2", dateKey = DateUtils.dateKeyDaysAgo(10, today), mode = FocusMode.POMODORO.name, durationMinutes = 60),
        )

        composeTestRule.setContent {
            MomoTheme {
                StatisticsProgressScreen(
                    profile = UserProfile(streakDays = 4),
                    habits = listOf(Habit(id = "h1", completedDateKey = today)),
                    sessions = sessions,
                    insightState = UiState.Success("Ready"),
                    onRefreshInsight = {},
                )
            }
        }

        composeTestRule.onNodeWithTag("stats_total_focus_value").assertTextEquals("30m")
        composeTestRule.onNodeWithTag("stats_tab_monthly").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("stats_total_focus_value").assertTextEquals("1h 30m")
    }

    @Test
    fun momoBuddy_guestModeShowsSignInBannerAndDynamicGarden() {
        composeTestRule.setContent {
            MomoTheme {
                MomoAiBuddyScreen(
                    profile = UserProfile(level = 3, blooms = 4, equippedAccessory = "SPROUT"),
                    messages = emptyList(),
                    isBusy = false,
                    aiError = null,
                    isGuestMode = true,
                    onSendMessage = {},
                    onApplyPlan = { _, _ -> },
                    onEquipAccessory = {},
                    onDismissError = {},
                )
            }
        }

        composeTestRule.onNodeWithTag("focus_garden_banner").assertIsDisplayed()
        composeTestRule.onNodeWithTag("guest_ai_banner").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("guest_ai_sign_in_button").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun boldPastelTheme_rendersEnglishPeachPaletteCleanly() {
        composeTestRule.setContent {
            MomoTheme(
                darkTheme = true,
                palette = MomoPalette.PEACH,
            ) {
                HomeDashboardScreen(
                    profile = UserProfile(displayName = "Mina", streakDays = 2),
                    habits = emptyList(),
                    tasks = emptyList(),
                    sessions = emptyList(),
                    userEmail = null,
                    isGuestMode = true,
                    onLogWater = {},
                    onStartFocusForTask = { _, _ -> },
                    onOpenMomoBuddy = {},
                    onToggleTask = {},
                    onCreateTask = { _, _ -> },
                    onSignOut = {},
                )
            }
        }

        composeTestRule.onNodeWithTag("home_add_task_button").performScrollTo().assertIsDisplayed()
    }
}
