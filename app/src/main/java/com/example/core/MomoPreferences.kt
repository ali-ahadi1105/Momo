package com.example.core

import android.content.Context
import android.content.SharedPreferences
import com.example.ui.theme.MomoPalette

enum class ThemeMode(val label: String) {
    SYSTEM("System"),
    LIGHT("Light"),
    DARK("Dark");

    companion object {
        fun fromRaw(raw: String?): ThemeMode =
            entries.firstOrNull { it.name == raw } ?: SYSTEM
    }
}

data class MomoSettingsSnapshot(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val colorPalette: MomoPalette = MomoPalette.LAVENDER,
    val waterReminderEnabled: Boolean = false,
    val habitReminderEnabled: Boolean = false,
    val ambientEnabled: Boolean = true,
    val ambientSound: String = AmbientSound.RAIN_ON_LEAVES.label,
    val ambientVolume: Float = 0.6f,
    val activeMixerLayers: Map<String, Float> = mapOf(AmbientSound.RAIN_ON_LEAVES.id to 0.6f),
    val savedMixerRecipesRaw: String = "",
    val gentleModeDateKey: String = "",
    val restDayProtectedDateKey: String = "",
    val isGuestSession: Boolean = false,
    val guestGoals: List<String> = listOf("focus", "habits"),
    val widgetDisplayName: String = "Friend",
    val widgetStreakDays: Int = 0,
    val widgetWaterCups: Int = 0,
    val widgetWaterGoal: Int = 8,
    val widgetTimerLabel: String = "",
    val widgetGentleMode: Boolean = false,
    val widgetWaterPendingDelta: Int = 0,
) {
    fun isGentleToday(todayKey: String = DateUtils.todayDateKey()): Boolean =
        gentleModeDateKey == todayKey
}

class MomoPreferences(context: Context) {
    private val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): MomoSettingsSnapshot {
        val goalsRaw = prefs.getString(KEY_GUEST_GOALS, "focus,habits").orEmpty()
        val goals = goalsRaw.split(",").map { it.trim() }.filter { it.isNotEmpty() }.take(3)
        val rawSound = prefs.getString(KEY_AMBIENT_SOUND, AmbientSound.RAIN_ON_LEAVES.label)
            ?: AmbientSound.RAIN_ON_LEAVES.label
        val sound = AmbientSound.fromLabel(rawSound).label
        val vol = prefs.getFloat(KEY_AMBIENT_VOLUME, 0.6f).coerceIn(0f, 1f)
        val mixerRaw = prefs.getString(KEY_MIXER_LAYERS, "").orEmpty()
        val mixerMap = parseMixerLayers(mixerRaw).ifEmpty {
            mapOf(AmbientSound.fromLabel(sound).id to vol)
        }
        return MomoSettingsSnapshot(
            themeMode = ThemeMode.fromRaw(prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name)),
            colorPalette = MomoPalette.fromRaw(prefs.getString(KEY_COLOR_PALETTE, MomoPalette.LAVENDER.name)),
            waterReminderEnabled = prefs.getBoolean(KEY_WATER_REMINDER, false),
            habitReminderEnabled = prefs.getBoolean(KEY_HABIT_REMINDER, false),
            ambientEnabled = prefs.getBoolean(KEY_AMBIENT_ENABLED, true),
            ambientSound = sound,
            ambientVolume = vol,
            activeMixerLayers = mixerMap,
            savedMixerRecipesRaw = prefs.getString(KEY_SAVED_RECIPES, "").orEmpty(),
            gentleModeDateKey = prefs.getString(KEY_GENTLE_DATE, "").orEmpty(),
            restDayProtectedDateKey = prefs.getString(KEY_REST_PROTECTED_DATE, "").orEmpty(),
            isGuestSession = prefs.getBoolean(KEY_GUEST_SESSION, false),
            guestGoals = goals.ifEmpty { listOf("focus", "habits") },
            widgetDisplayName = prefs.getString(KEY_WIDGET_NAME, "Friend").orEmpty().ifBlank { "Friend" },
            widgetStreakDays = prefs.getInt(KEY_WIDGET_STREAK, 0),
            widgetWaterCups = prefs.getInt(KEY_WIDGET_WATER_CUPS, 0),
            widgetWaterGoal = prefs.getInt(KEY_WIDGET_WATER_GOAL, 8).coerceIn(1, 20),
            widgetTimerLabel = prefs.getString(KEY_WIDGET_TIMER, "").orEmpty(),
            widgetGentleMode = prefs.getBoolean(KEY_WIDGET_GENTLE, false),
            widgetWaterPendingDelta = prefs.getInt(KEY_WIDGET_WATER_DELTA, 0),
        )
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
    }

    fun setColorPalette(palette: MomoPalette) {
        prefs.edit().putString(KEY_COLOR_PALETTE, palette.name).apply()
    }

    fun setWaterReminderEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_WATER_REMINDER, enabled).apply()
    }

    fun setHabitReminderEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_HABIT_REMINDER, enabled).apply()
    }

    fun setAmbientSettings(enabled: Boolean, sound: String, volume: Float) {
        prefs.edit()
            .putBoolean(KEY_AMBIENT_ENABLED, enabled)
            .putString(KEY_AMBIENT_SOUND, AmbientSound.fromLabel(sound).label)
            .putFloat(KEY_AMBIENT_VOLUME, volume.coerceIn(0f, 1f))
            .apply()
    }

    fun setMixerLayers(layers: Map<String, Float>) {
        val serialized = serializeMixerLayers(layers)
        prefs.edit().putString(KEY_MIXER_LAYERS, serialized).apply()
    }

    fun setSavedRecipesRaw(raw: String) {
        prefs.edit().putString(KEY_SAVED_RECIPES, raw).apply()
    }

    fun setGentleModeForToday(enabled: Boolean, todayKey: String = DateUtils.todayDateKey()) {
        val editor = prefs.edit()
        if (enabled) {
            editor.putString(KEY_GENTLE_DATE, todayKey)
            editor.putString(KEY_REST_PROTECTED_DATE, todayKey)
        } else {
            editor.putString(KEY_GENTLE_DATE, "")
        }
        editor.apply()
    }

    fun setGuestSession(active: Boolean, goals: List<String> = emptyList()) {
        val editor = prefs.edit().putBoolean(KEY_GUEST_SESSION, active)
        if (goals.isNotEmpty()) {
            editor.putString(KEY_GUEST_GOALS, goals.take(3).joinToString(","))
        }
        editor.apply()
    }

    fun saveWidgetSnapshot(
        displayName: String,
        streakDays: Int,
        waterCups: Int,
        waterGoal: Int,
        timerLabel: String = "",
        gentleMode: Boolean = false,
    ) {
        prefs.edit()
            .putString(KEY_WIDGET_NAME, displayName.trim().ifBlank { "Friend" })
            .putInt(KEY_WIDGET_STREAK, streakDays.coerceAtLeast(0))
            .putInt(KEY_WIDGET_WATER_CUPS, waterCups.coerceAtLeast(0))
            .putInt(KEY_WIDGET_WATER_GOAL, waterGoal.coerceIn(1, 20))
            .putString(KEY_WIDGET_TIMER, timerLabel)
            .putBoolean(KEY_WIDGET_GENTLE, gentleMode)
            .apply()
    }

    fun incrementWidgetWater(): Int {
        val current = prefs.getInt(KEY_WIDGET_WATER_CUPS, 0)
        val goal = prefs.getInt(KEY_WIDGET_WATER_GOAL, 8).coerceIn(1, 20)
        val next = (current + 1).coerceAtMost(maxOf(goal, 20))
        val delta = prefs.getInt(KEY_WIDGET_WATER_DELTA, 0) + (next - current)
        prefs.edit()
            .putInt(KEY_WIDGET_WATER_CUPS, next)
            .putInt(KEY_WIDGET_WATER_DELTA, delta)
            .apply()
        return next
    }

    fun consumeWidgetWaterPendingDelta(): Int {
        val delta = prefs.getInt(KEY_WIDGET_WATER_DELTA, 0)
        if (delta > 0) {
            prefs.edit().putInt(KEY_WIDGET_WATER_DELTA, 0).apply()
        }
        return delta
    }

    companion object {
        const val PREFS_NAME = "momo_preferences"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_COLOR_PALETTE = "color_palette"
        private const val KEY_WATER_REMINDER = "water_reminder_enabled"
        private const val KEY_HABIT_REMINDER = "habit_reminder_enabled"
        private const val KEY_AMBIENT_ENABLED = "ambient_enabled"
        private const val KEY_AMBIENT_SOUND = "ambient_sound"
        private const val KEY_AMBIENT_VOLUME = "ambient_volume"
        private const val KEY_MIXER_LAYERS = "ambient_mixer_layers"
        private const val KEY_SAVED_RECIPES = "ambient_saved_recipes"
        private const val KEY_GENTLE_DATE = "gentle_mode_date_key"
        private const val KEY_REST_PROTECTED_DATE = "rest_day_protected_date_key"
        private const val KEY_GUEST_SESSION = "is_guest_session"
        private const val KEY_GUEST_GOALS = "guest_goals"
        private const val KEY_WIDGET_NAME = "widget_display_name"
        private const val KEY_WIDGET_STREAK = "widget_streak_days"
        private const val KEY_WIDGET_WATER_CUPS = "widget_water_cups"
        private const val KEY_WIDGET_WATER_GOAL = "widget_water_goal"
        private const val KEY_WIDGET_TIMER = "widget_timer_label"
        private const val KEY_WIDGET_GENTLE = "widget_gentle_mode"
        private const val KEY_WIDGET_WATER_DELTA = "widget_water_pending_delta"

        fun serializeMixerLayers(layers: Map<String, Float>): String =
            layers.entries
                .take(3)
                .joinToString(",") { (id, vol) -> "$id=${vol.coerceIn(0f, 1f)}" }

        fun parseMixerLayers(raw: String): Map<String, Float> {
            if (raw.isBlank()) return emptyMap()
            return raw.split(",")
                .mapNotNull { part ->
                    val segs = part.split("=")
                    if (segs.size != 2) return@mapNotNull null
                    val id = segs[0].trim()
                    val vol = segs[1].trim().toFloatOrNull()?.coerceIn(0f, 1f) ?: return@mapNotNull null
                    if (id.isEmpty()) null else id to vol
                }
                .toMap()
        }
    }
}
