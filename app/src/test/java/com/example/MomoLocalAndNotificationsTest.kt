package com.example

import android.app.Application
import android.app.NotificationManager
import android.appwidget.AppWidgetManager
import androidx.test.core.app.ApplicationProvider
import com.example.core.FocusTimerService
import com.example.core.MomoNotificationHelper
import com.example.core.MomoPreferences
import com.example.core.ThemeMode
import com.example.data.FocusMode
import com.example.data.HabitIconKey
import com.example.data.LocalGuestMomoDataSource
import com.example.data.MoodOption
import com.example.data.TaskCategory
import com.example.data.WardrobeAccessory
import com.example.ui.theme.MomoPalette
import com.example.widget.MomoAppWidgetProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MomoLocalAndNotificationsTest {

    @Test
    fun guestStore_supportsFullOfflineCrudAndStreakUpdates() = runTest {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val store = LocalGuestMomoDataSource(context)

        assertTrue(store.ensureUserProfileInitialized(listOf("focus", "habits")).isSuccess)
        val initial = store.observeProfile().first()
        assertNotNull(initial)
        assertEquals("Guest", initial!!.displayName)
        assertTrue(store.observeHabits().first().isNotEmpty())
        assertTrue(store.observeTasks().first().isNotEmpty())

        // Profile customization
        assertTrue(store.updateProfileDetails("Sara", 10).isSuccess)
        val edited = store.observeProfile().first()!!
        assertEquals("Sara", edited.displayName)
        assertEquals(10L, edited.waterGoalCups)

        // Water log increments cup, XP, and activates streak
        assertTrue(store.logWaterCup(edited).isSuccess)
        val afterWater = store.observeProfile().first()!!
        assertEquals(1L, afterWater.waterCups)
        assertEquals(10L, afterWater.xp)
        assertEquals(1L, afterWater.streakDays)

        // Mood & wardrobe (glasses removed; legacy "GLASSES" maps to SPROUT)
        assertTrue(store.updateMood(MoodOption.FOCUSED).isSuccess)
        assertTrue(store.equipAccessory(WardrobeAccessory.BOW).isSuccess)
        assertEquals(MoodOption.FOCUSED.name, store.observeProfile().first()!!.currentMood)
        assertEquals(WardrobeAccessory.BOW.name, store.observeProfile().first()!!.equippedAccessory)
        assertEquals(WardrobeAccessory.SPROUT, WardrobeAccessory.fromRaw("GLASSES"))

        // Habit CRUD
        assertTrue(store.addHabit("Tea break", "5 min", HabitIconKey.WALK).isSuccess)
        val addedHabit = store.observeHabits().first().first { it.title == "Tea break" }
        assertTrue(store.updateHabit(addedHabit.id, "Green tea walk", "10 min", HabitIconKey.WALK).isSuccess)
        val updatedHabit = store.observeHabits().first().first { it.id == addedHabit.id }
        assertEquals("Green tea walk", updatedHabit.title)
        assertTrue(store.toggleHabit(updatedHabit, store.observeProfile().first()).isSuccess)
        assertTrue(store.deleteHabit(updatedHabit.id).isSuccess)
        assertFalse(store.observeHabits().first().any { it.id == updatedHabit.id })

        // Task CRUD
        assertTrue(store.addTask("Write thesis outline", 45, TaskCategory.FOCUS).isSuccess)
        val addedTask = store.observeTasks().first().first { it.title == "Write thesis outline" }
        assertTrue(store.updateTask(addedTask.id, "Refine thesis", 30, TaskCategory.ADMIN).isSuccess)
        val updatedTask = store.observeTasks().first().first { it.id == addedTask.id }
        assertEquals("Refine thesis", updatedTask.title)
        assertEquals(30L, updatedTask.durationMinutes)
        assertTrue(store.toggleTaskStatus(updatedTask).isSuccess)
        assertEquals("DONE", store.observeTasks().first().first { it.id == updatedTask.id }.status)
        assertTrue(store.deleteTask(updatedTask.id).isSuccess)

        // Focus session recording
        assertTrue(
            store.recordFocusSession(
                taskTitle = "Deep reading",
                mode = FocusMode.POMODORO,
                durationMinutes = 25,
                ambientSound = "Rainy Cafe",
                currentProfile = store.observeProfile().first(),
            ).isSuccess
        )
        assertEquals(1, store.observeFocusSessions().first().size)

        // Guest AI chat stays cleanly gated (no fake responses)
        assertTrue(store.saveChatMessage("USER", "Hello").isFailure)
    }

    @Test
    fun preferences_persistThemeLanguageAudioRemindersAndWidgetData() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val prefs = MomoPreferences(context)
        prefs.setThemeMode(ThemeMode.DARK)
        prefs.setColorPalette(MomoPalette.MATCHA)
        prefs.setWaterReminderEnabled(true)
        prefs.setHabitReminderEnabled(true)
        prefs.setAmbientSettings(enabled = false, sound = "Soft Lo-fi", volume = 0.75f)
        prefs.setGuestSession(true, listOf("focus"))
        prefs.saveWidgetSnapshot("Ali", 7, 5, 8)

        val loaded = prefs.load()
        assertEquals(ThemeMode.DARK, loaded.themeMode)
        assertEquals(MomoPalette.MATCHA, loaded.colorPalette)
        assertTrue(loaded.waterReminderEnabled)
        assertTrue(loaded.habitReminderEnabled)
        assertFalse(loaded.ambientEnabled)
        assertEquals("Calm Piano", loaded.ambientSound)
        assertEquals(0.75f, loaded.ambientVolume, 0.01f)
        assertTrue(loaded.isGuestSession)
        assertEquals("Ali", loaded.widgetDisplayName)
        assertEquals(7, loaded.widgetStreakDays)
        assertEquals(5, loaded.widgetWaterCups)
        assertEquals(8, loaded.widgetWaterGoal)
    }

    @Test
    fun notifications_createChannelsAndBuildOngoingTimerNotification() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        MomoNotificationHelper.ensureChannels(context)
        val manager = context.getSystemService(NotificationManager::class.java)
        assertNotNull(manager.getNotificationChannel(MomoNotificationHelper.CHANNEL_TIMER))
        assertNotNull(manager.getNotificationChannel(MomoNotificationHelper.CHANNEL_REMINDERS))

        val serviceIntent = FocusTimerService.pauseIntent(context)
        val pi = android.app.PendingIntent.getService(
            context,
            0,
            serviceIntent,
            android.app.PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = MomoNotificationHelper.buildOngoingTimerNotification(
            context = context,
            taskTitle = "Sprint A",
            remainingSeconds = 1200,
            isPaused = false,
            pauseResumeAction = pi,
            stopAction = pi,
        )
        assertEquals(2, notification.actions.size)
        assertEquals("Pause", notification.actions[0].title.toString())
        assertEquals("End", notification.actions[1].title.toString())
    }

    @Test
    fun focusTimerService_transitionsStartPauseResumeStop() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val controller = Robolectric.buildService(FocusTimerService::class.java).create()
        val service = controller.get()

        service.onStartCommand(
            FocusTimerService.startIntent(
                context = context,
                totalSeconds = 60,
                remainingSeconds = 60,
                taskTitle = "Test Sprint",
                ambientEnabled = false,
                ambientSound = "Rainy Cafe",
                ambientVolume = 0.5f,
            ),
            0,
            1,
        )
        assertTrue(FocusTimerService.timerSnapshot.value.isRunning)
        assertTrue(FocusTimerService.timerSnapshot.value.isActive)

        service.onStartCommand(FocusTimerService.pauseIntent(context), 0, 2)
        assertFalse(FocusTimerService.timerSnapshot.value.isRunning)
        assertTrue(FocusTimerService.timerSnapshot.value.isActive)

        service.onStartCommand(FocusTimerService.resumeIntent(context), 0, 3)
        assertTrue(FocusTimerService.timerSnapshot.value.isRunning)

        service.onStartCommand(FocusTimerService.stopIntent(context), 0, 4)
        assertFalse(FocusTimerService.timerSnapshot.value.isRunning)
        assertFalse(FocusTimerService.timerSnapshot.value.isActive)
        controller.destroy()
    }

    @Test
    fun appWidget_updatesWithoutCrashing() {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val manager = AppWidgetManager.getInstance(context)
        val widgetId = org.robolectric.Shadows.shadowOf(manager).createWidget(
            MomoAppWidgetProvider::class.java,
            R.layout.widget_momo,
        )
        MomoPreferences(context).saveWidgetSnapshot("Mina", 4, 3, 8)
        MomoAppWidgetProvider.updateAppWidget(context, manager, widgetId)
        val views = org.robolectric.Shadows.shadowOf(manager).getViewFor(widgetId)
        assertNotNull(views)
    }
}
