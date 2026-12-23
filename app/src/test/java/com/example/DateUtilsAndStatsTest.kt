package com.example

import com.example.core.AmbientSound
import com.example.core.AmbientSoundCache
import com.example.core.DateUtils
import com.example.core.EnergyInsightsEngine
import com.example.core.MomoPreferences
import com.example.core.MomoSettingsSnapshot
import com.example.core.SoundRecipe
import com.example.data.FocusMode
import com.example.data.FocusSession
import com.example.data.Habit
import com.example.data.StatsTimeframe
import com.example.ui.components.MomoActionClip
import com.example.ui.components.MomoMotionState
import com.example.ui.components.RoomDecorState
import com.example.ui.components.RoomTimeOfDay
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DateUtilsAndStatsTest {

    @Test
    fun streak_firstActivityStartsAtOne() {
        val (streak, activeDate) = DateUtils.computeUpdatedStreak(
            currentStreak = 0L,
            lastActiveDateKey = "",
            todayKey = "2026-12-23",
        )
        assertEquals(1L, streak)
        assertEquals("2026-12-23", activeDate)
    }

    @Test
    fun streak_sameDayPreservesCurrentStreak() {
        val (streak, activeDate) = DateUtils.computeUpdatedStreak(
            currentStreak = 5L,
            lastActiveDateKey = "2026-12-23",
            todayKey = "2026-12-23",
        )
        assertEquals(5L, streak)
        assertEquals("2026-12-23", activeDate)
    }

    @Test
    fun streak_consecutiveDayIncrements() {
        val (streak, activeDate) = DateUtils.computeUpdatedStreak(
            currentStreak = 4L,
            lastActiveDateKey = "2026-12-22",
            todayKey = "2026-12-23",
        )
        assertEquals(5L, streak)
        assertEquals("2026-12-23", activeDate)
    }

    @Test
    fun streak_gapResetsToOne() {
        val (streak, activeDate) = DateUtils.computeUpdatedStreak(
            currentStreak = 9L,
            lastActiveDateKey = "2026-12-20",
            todayKey = "2026-12-23",
        )
        assertEquals(1L, streak)
        assertEquals("2026-12-23", activeDate)
    }

    @Test
    fun stats_dailyWeeklyMonthlyAndDeltaAreAccurate() {
        val today = "2026-12-23"
        val yesterday = DateUtils.dateKeyDaysAgo(1, today)
        val threeDaysAgo = DateUtils.dateKeyDaysAgo(3, today)
        val nineDaysAgo = DateUtils.dateKeyDaysAgo(9, today)
        val twentyDaysAgo = DateUtils.dateKeyDaysAgo(20, today)

        val sessions = listOf(
            session("s1", today, FocusMode.POMODORO, 30),
            session("s2", today, FocusMode.SHORT_BREAK, 5),
            session("s3", yesterday, FocusMode.POMODORO, 20),
            session("s4", threeDaysAgo, FocusMode.POMODORO, 50),
            session("s5", nineDaysAgo, FocusMode.POMODORO, 50),
            session("s6", twentyDaysAgo, FocusMode.POMODORO, 40),
        )
        val habits = listOf(
            Habit(id = "h1", completedDateKey = today),
            Habit(id = "h2", completedDateKey = yesterday),
        )

        val daily = DateUtils.computeStatsSummary(sessions, habits, StatsTimeframe.DAILY, today)
        assertEquals(30, daily.totalFocusMinutes)
        assertEquals(2, daily.sessionCount)
        assertEquals(50, daily.comparisonDeltaPercent) // 30 vs 20 => +50%
        assertEquals(1, daily.habitsDoneToday)
        assertEquals(3, daily.bars.size)

        val weekly = DateUtils.computeStatsSummary(sessions, habits, StatsTimeframe.WEEKLY, today)
        assertEquals(100, weekly.totalFocusMinutes) // 30 + 20 + 50
        assertEquals(100, weekly.comparisonDeltaPercent) // 100 vs 50 => +100%
        assertEquals(7, weekly.bars.size)

        val monthly = DateUtils.computeStatsSummary(sessions, habits, StatsTimeframe.MONTHLY, today)
        assertEquals(190, monthly.totalFocusMinutes) // 30 + 20 + 50 + 50 + 40
        assertEquals(4, monthly.bars.size)
        assertEquals(100, monthly.bars.last().minutes)
    }

    @Test
    fun percentDelta_handlesZeroBaselineGracefully() {
        assertNull(DateUtils.percentDelta(0, 0))
        assertEquals(100, DateUtils.percentDelta(25, 0))
        assertEquals(-50, DateUtils.percentDelta(25, 50))
    }

    @Test
    fun xpAndLevelProgressionMatchesSpec() {
        assertEquals(1, DateUtils.levelFromXp(0))
        assertEquals(1, DateUtils.levelFromXp(349))
        assertEquals(2, DateUtils.levelFromXp(350))
        assertEquals(0, DateUtils.xpIntoCurrentLevel(350))
        assertEquals(350, DateUtils.xpToNextLevel(350))
        assertNotNull(DateUtils.levelTitle(5))
    }

    @Test
    fun ambientSounds_hasTenCuratedHttpsTracksAndLegacyMigration() {
        val sounds = AmbientSound.entries
        assertEquals(10, sounds.size)
        assertEquals(10, sounds.map { it.id }.toSet().size)
        assertEquals(10, sounds.map { it.label }.toSet().size)
        sounds.forEach { sound ->
            assertTrue("Expected HTTPS URL for ${sound.label}", sound.audioUrl.startsWith("https://"))
            assertTrue("Expected MP3 URL for ${sound.label}", sound.audioUrl.endsWith(".mp3"))
            assertTrue("Expected non-blank subtitle for ${sound.label}", sound.subtitle.isNotBlank())
        }

        // Legacy names migrate cleanly to real recordings
        assertEquals(AmbientSound.RAIN_ON_LEAVES, AmbientSound.fromLabel("Rainy Cafe"))
        assertEquals(AmbientSound.TREES_IN_WIND, AmbientSound.fromLabel("Lavender Breeze"))
        assertEquals(AmbientSound.FOREST_RIVER, AmbientSound.fromLabel("Quiet Library"))
        assertEquals(AmbientSound.CALM_PIANO, AmbientSound.fromLabel("Soft Lo-fi"))
    }

    @Test
    fun mp3HeaderValidation_acceptsValidMp3AndRejectsOggOrFlac() {
        val id3 = byteArrayOf('I'.code.toByte(), 'D'.code.toByte(), '3'.code.toByte(), 0x04)
        val mpegSync = byteArrayOf(0xFF.toByte(), 0xFB.toByte(), 0x90.toByte(), 0x64.toByte())
        val ogg = byteArrayOf('O'.code.toByte(), 'g'.code.toByte(), 'g'.code.toByte(), 'S'.code.toByte())
        val flac = byteArrayOf('f'.code.toByte(), 'L'.code.toByte(), 'a'.code.toByte(), 'C'.code.toByte())
        val empty = ByteArray(0)

        assertTrue(AmbientSoundCache.isValidMp3Header(id3, id3.size))
        assertTrue(AmbientSoundCache.isValidMp3Header(mpegSync, mpegSync.size))
        assertFalse(AmbientSoundCache.isValidMp3Header(ogg, ogg.size))
        assertFalse(AmbientSoundCache.isValidMp3Header(flac, flac.size))
        assertFalse(AmbientSoundCache.isValidMp3Header(empty, 0))
    }

    @Test
    fun momoMotionState_mapsAllMoodsProperly() {
        assertEquals(MomoMotionState.HAPPY, MomoMotionState.fromMood("HAPPY"))
        assertEquals(MomoMotionState.TIRED, MomoMotionState.fromMood("TIRED"))
        assertEquals(MomoMotionState.FOCUSED, MomoMotionState.fromMood("FOCUSED"))
        assertEquals(MomoMotionState.CALM, MomoMotionState.fromMood("CALM"))
        assertEquals(MomoMotionState.CALM, MomoMotionState.fromMood(null))
    }

    @Test
    fun momoActionClip_mapsEveryStateToDedicatedFrames() {
        assertEquals(5, MomoActionClip.entries.size)
        MomoActionClip.entries.forEach { clip ->
            assertEquals("Expected 4 frames for ${clip.name}", 4, clip.frames.size)
            assertEquals("Expected matching durations for ${clip.name}", clip.frames.size, clip.defaultDurationsMs.size)
            assertTrue("Expected positive durations for ${clip.name}", clip.defaultDurationsMs.all { it > 0L })
        }
        assertEquals(MomoActionClip.WAVE, MomoActionClip.fromMotionState(MomoMotionState.WELCOME))
        assertEquals(MomoActionClip.WAVE, MomoActionClip.fromMotionState(MomoMotionState.CALM))
        assertEquals(MomoActionClip.WAVE, MomoActionClip.fromMotionState(MomoMotionState.HAPPY))
        assertEquals(MomoActionClip.FOCUS, MomoActionClip.fromMotionState(MomoMotionState.FOCUSED))
        assertEquals(MomoActionClip.FOCUS, MomoActionClip.fromMotionState(MomoMotionState.FOCUS_RUNNING))
        assertEquals(MomoActionClip.WATER, MomoActionClip.fromMotionState(MomoMotionState.HYDRATING))
        assertEquals(MomoActionClip.THINK, MomoActionClip.fromMotionState(MomoMotionState.THINKING))
        assertEquals(MomoActionClip.THINK, MomoActionClip.fromMotionState(MomoMotionState.TIRED))
        assertEquals(MomoActionClip.CELEBRATE, MomoActionClip.fromMotionState(MomoMotionState.CELEBRATING))
    }

    @Test
    fun roomDecorState_computesTimeOfDayAndProgressUnlocks() {
        val starter = RoomDecorState.compute(
            level = 1,
            xp = 0L,
            streakDays = 0L,
            blooms = 1L,
            waterCups = 0L,
            sessionCount = 0,
            completedHabitsCount = 0,
            hourOfDay = 8,
        )
        assertEquals(RoomTimeOfDay.MORNING, starter.timeOfDay)
        assertTrue(starter.has("rug"))
        assertFalse(starter.has("plant"))
        assertFalse(starter.has("lights"))
        assertEquals(1, starter.unlockedCount)

        val thriving = RoomDecorState.compute(
            level = 3,
            xp = 750L,
            streakDays = 4L,
            blooms = 3L,
            waterCups = 3L,
            sessionCount = 5,
            completedHabitsCount = 2,
            hourOfDay = 22,
        )
        assertEquals(RoomTimeOfDay.NIGHT, thriving.timeOfDay)
        assertEquals(thriving.totalCount, thriving.unlockedCount)
        assertTrue(thriving.has("lamp"))
        assertTrue(thriving.has("teacup"))
        assertTrue(thriving.has("bookshelf"))
        assertTrue(thriving.has("lights"))
    }

    @Test
    fun energyInsightsEngine_handlesStarterAndDiscoversBestSound() {
        val today = "2026-12-23"
        val fewSessions = listOf(session("s1", today, FocusMode.POMODORO, 20))
        val starterCards = EnergyInsightsEngine.computePatterns(
            sessions = fewSessions,
            habits = emptyList(),
            waterCups = 1,
            waterGoal = 8,
            currentMood = "CALM",
            todayKey = today,
        )
        assertEquals(1, starterCards.size)
        assertEquals("starter", starterCards.first().id)

        val sessions = listOf(
            session("s1", today, FocusMode.POMODORO, 45).copy(ambientSound = AmbientSound.FOREST_RIVER.label),
            session("s2", today, FocusMode.POMODORO, 35).copy(ambientSound = AmbientSound.FOREST_RIVER.label),
            session("s3", today, FocusMode.POMODORO, 15).copy(ambientSound = AmbientSound.CAMPFIRE.label),
        )
        val cards = EnergyInsightsEngine.computePatterns(
            sessions = sessions,
            habits = listOf(Habit(id = "h1", completedDateKey = today)),
            waterCups = 4,
            waterGoal = 8,
            currentMood = "FOCUSED",
            todayKey = today,
        )
        val bestSoundCard = cards.firstOrNull { it.id == "best_sound" }
        assertNotNull(bestSoundCard)
        assertTrue(bestSoundCard!!.title.contains(AmbientSound.FOREST_RIVER.label))
    }

    @Test
    fun mixerLayersAndCustomRecipes_roundTripAndCapAtThree() {
        val input = linkedMapOf(
            AmbientSound.RAIN_ON_LEAVES.id to 0.7f,
            AmbientSound.CAMPFIRE.id to 0.4f,
            AmbientSound.CALM_PIANO.id to 1.5f, // clamped to 1.0
            AmbientSound.FOREST_BIRDS.id to 0.3f, // dropped (max 3)
        )
        val serialized = MomoPreferences.serializeMixerLayers(input)
        val parsed = MomoPreferences.parseMixerLayers(serialized)
        assertEquals(3, parsed.size)
        assertEquals(0.7f, parsed[AmbientSound.RAIN_ON_LEAVES.id]!!, 0.001f)
        assertEquals(0.4f, parsed[AmbientSound.CAMPFIRE.id]!!, 0.001f)
        assertEquals(1.0f, parsed[AmbientSound.CALM_PIANO.id]!!, 0.001f)
        assertNull(parsed[AmbientSound.FOREST_BIRDS.id])

        val recipes = listOf(
            SoundRecipe(
                id = "custom_0",
                name = "Rainy Study",
                layers = mapOf(
                    AmbientSound.RAIN_ON_WINDOW.id to 0.6f,
                    AmbientSound.CALM_PIANO.id to 0.4f,
                ),
                isBuiltIn = false,
            ),
            SoundRecipe.builtInPresets.first(),
        )
        val rawRecipes = SoundRecipe.serializeCustomRecipes(recipes)
        val restored = SoundRecipe.parseCustomRecipes(rawRecipes)
        assertEquals(1, restored.size)
        assertEquals("Rainy Study", restored.first().name)
        assertEquals(2, restored.first().layers.size)
    }

    @Test
    fun gentleModeDateKey_matchesOnlyToday() {
        val snapshot = MomoSettingsSnapshot(gentleModeDateKey = "2026-12-23")
        assertTrue(snapshot.isGentleToday("2026-12-23"))
        assertFalse(snapshot.isGentleToday("2026-12-24"))
    }

    private fun session(id: String, dateKey: String, mode: FocusMode, mins: Long) = FocusSession(
        id = id,
        dateKey = dateKey,
        mode = mode.name,
        durationMinutes = mins,
        xpEarned = mins,
    )
}
