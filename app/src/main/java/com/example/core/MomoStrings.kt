package com.example.core

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf

@Immutable
data class MomoStrings(
    val navHome: String = "Home",
    val navFocus: String = "Focus",
    val navHabits: String = "Habits",
    val navStats: String = "Stats",
    val navMomo: String = "Momo",
    val continueWithGoogle: String = "Continue with Google",
    val continueAsGuest: String = "Continue as guest (offline)",
    val guestBadge: String = "Offline Guest",
    val guestAiBannerTitle: String = "Sign in to chat with Momo AI",
    val guestAiBannerSubtitle: String = "Your tasks, timer, habits, and stats work offline. Sign in with Google to sync and chat with AI.",
    val guestAiNotice: String = "Sign in with Google to use Momo AI Buddy and cloud sync.",
    val todaysPlan: String = "Today's plan",
    val focusNow: String = "Focus now",
    val addTask: String = "Add task",
    val editTask: String = "Edit task",
    val delete: String = "Delete",
    val save: String = "Save",
    val cancel: String = "Cancel",
    val signOut: String = "Sign out",
    val exitGuest: String = "Exit guest mode",
    val remindersAndSettings: String = "Account & settings",
    val displayName: String = "Display name",
    val waterGoal: String = "Daily water goal",
    val themeLabel: String = "Appearance",
    val paletteLabel: String = "Pastel theme",
    val waterReminders: String = "Hydration reminders",
    val habitReminders: String = "Daily habit check-in",
    val waterLabel: String = "Water today",
    val quickWaterAdd: String = "+1 glass",
    val streakLabel: String = "Streak",
    val ambientSound: String = "Focus sounds",
    val soundOn: String = "On",
    val soundOff: String = "Muted",
    val volume: String = "Volume",
    val startFocus: String = "Start focus",
    val pauseFocus: String = "Pause",
    val resumeFocus: String = "Resume",
    val endAndLog: String = "End & log",
    val timerSettings: String = "Timer & audio settings",
    val focusModePomodoro: String = "Pomodoro",
    val focusModeShortBreak: String = "Short break",
    val focusModeLongBreak: String = "Long break",
    val habitsTitle: String = "Habits & wellness",
    val addHabit: String = "New habit",
    val editHabit: String = "Edit habit",
    val moodCheckIn: String = "Gentle mood check-in",
    val hydrationTracker: String = "Hydration tracker",
    val statsTitle: String = "Statistics & progress",
    val statsDaily: String = "Daily",
    val statsWeekly: String = "Weekly",
    val statsMonthly: String = "Monthly",
    val statsFocusTime: String = "Focus time",
    val statsSessions: String = "Sessions",
    val statsBestDay: String = "Best day",
    val statsHabitsCompleted: String = "Habits today",
    val momoBuddyTitle: String = "Momo Buddy",
    val focusGardenTitle: String = "Focus Garden",
    val wardrobeTitle: String = "Wardrobe",
    val askMomoHint: String = "Ask Momo to plan your calm day…",
    val addPlanToToday: String = "Add plan to today",
    val addedToPlanner: String = "Added to planner",
    val equipped: String = "Equipped",
    val sprout: String = "Mint Sprout",
    val bow: String = "Blush Bow",
    val classic: String = "Classic",
) {
    val isRtl: Boolean get() = false

    fun greetingForHour(hour: Int): String = when (hour) {
        in 5..11 -> "Good morning"
        in 12..16 -> "Good afternoon"
        in 17..21 -> "Good evening"
        else -> "Cozy late night"
    }

    fun moodLabel(raw: String): String = when (raw) {
        "HAPPY" -> "Happy"
        "TIRED" -> "Tired"
        "FOCUSED" -> "Focused"
        else -> "Calm"
    }

    fun modeLabel(raw: String): String = when (raw) {
        "SHORT_BREAK" -> focusModeShortBreak
        "LONG_BREAK" -> focusModeLongBreak
        else -> focusModePomodoro
    }

    fun ambientLabel(label: String): String = AmbientSound.fromLabel(label).label

    fun accessoryLabel(raw: String): String = when (raw) {
        "BOW" -> bow
        "NONE" -> classic
        else -> sprout
    }

    companion object {
        val English = MomoStrings()
    }
}

val LocalMomoStrings = staticCompositionLocalOf { MomoStrings.English }
