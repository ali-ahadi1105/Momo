package com.example.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import org.json.JSONObject

private const val TAG = "MomoAiRepository"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

data class MomoAiReply(
    val text: String,
    val suggestedTasks: List<SuggestedTaskItem>,
)

data class BrainDumpPlan(
    val calmingNote: String,
    val starterStep: SuggestedTaskItem,
    val suggestWaterCup: Boolean,
    val extraSteps: List<SuggestedTaskItem>,
)

class MomoAiRepository {

    private val plannerSchema = Schema.obj(
        properties = mapOf(
            "reply" to Schema.string(
                description = "Warm, gentle, encouraging reply from Momo (1-3 concise sentences)."
            ),
            "suggestedTasks" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(description = "Short actionable task title under 60 chars"),
                        "durationMinutes" to Schema.integer(description = "Realistic minutes between 5 and 60"),
                        "category" to Schema.enumeration(
                            values = listOf("FOCUS", "BREAK", "WELLNESS", "ADMIN"),
                            description = "Task category"
                        ),
                    ),
                ),
                description = "Optional 0 to 4 calm time-blocked tasks when the user asks for planning, prioritization, or breaking down work."
            ),
        ),
    )

    private val systemPrompt = content {
        text(
            "You are Momo, a cozy, gentle, encouraging focus and wellness buddy living in a pastel lavender Focus Garden. " +
                "Respond warmly and concisely without overwhelming the user. " +
                "When the user wants help planning their day, breaking down tasks, or feeling less scattered, " +
                "include 2 to 4 realistic short blocks (mix of FOCUS and short BREAK or WELLNESS breaks) in suggestedTasks. " +
                "When they just want encouragement or a quick wellness question answered, suggestedTasks can be an empty array."
        )
    }

    private fun plannerConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = plannerSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryPlannerModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = plannerConfig(ThinkingLevel.LOW),
            systemInstruction = systemPrompt,
        )
    }

    private val fallbackPlannerModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = plannerConfig(ThinkingLevel.MINIMAL),
            systemInstruction = systemPrompt,
        )
    }

    private fun insightConfig(level: ThinkingLevel) = generationConfig {
        maxOutputTokens = 1024
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val primaryInsightModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = insightConfig(ThinkingLevel.LOW),
            systemInstruction = content {
                text(
                    "You are Momo, a warm wellness companion. Give exactly one short, encouraging insight sentence " +
                        "(max 22 words) based on the user's real focus minutes, habit completion, and hydration stats. No emojis, no bullet lists."
                )
            },
        )
    }

    private val fallbackInsightModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = insightConfig(ThinkingLevel.MINIMAL),
            systemInstruction = content {
                text(
                    "You are Momo, a warm wellness companion. Give exactly one short, encouraging insight sentence " +
                        "(max 22 words) based on the user's real focus minutes, habit completion, and hydration stats. No emojis, no bullet lists."
                )
            },
        )
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        block: suspend (GenerativeModel) -> T,
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient failure; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    suspend fun askMomo(
        userMessage: String,
        moodLabel: String,
        waterSummary: String,
        pendingTasks: List<String>,
        recentHistory: List<ChatMessage>,
    ): Result<MomoAiReply> {
        return try {
            val contextSummary = buildString {
                append("User context: mood=").append(moodLabel)
                append(", hydration=").append(waterSummary)
                if (pendingTasks.isNotEmpty()) {
                    append(", pendingTasks=").append(pendingTasks.take(5).joinToString("; "))
                }
                append(".\n")
                if (recentHistory.isNotEmpty()) {
                    append("Recent conversation:\n")
                    recentHistory.takeLast(6).forEach { msg ->
                        append(if (msg.sender == "MOMO") "Momo: " else "User: ")
                        append(msg.text.take(300)).append("\n")
                    }
                }
                append("User message: ").append(userMessage.trim())
            }

            val rawJson = runWithFallback(primaryPlannerModel, fallbackPlannerModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(contextSummary).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }

            if (rawJson.isBlank()) {
                return Result.failure(IllegalStateException("Momo returned an empty response. Please try again."))
            }

            val json = JSONObject(rawJson)
            val replyText = json.optString("reply").trim()
                .ifEmpty { "Let's take this one calm step at a time." }
            val tasksArray = json.optJSONArray("suggestedTasks")
            val parsedTasks = mutableListOf<SuggestedTaskItem>()
            if (tasksArray != null) {
                for (i in 0 until minOf(tasksArray.length(), 4)) {
                    val item = tasksArray.optJSONObject(i) ?: continue
                    val title = item.optString("title").trim()
                    if (title.isEmpty()) continue
                    val mins = item.optInt("durationMinutes", 25).coerceIn(1, 240).toLong()
                    val cat = TaskCategory.fromRaw(item.optString("category")).name
                    parsedTasks.add(SuggestedTaskItem(title = title, durationMinutes = mins, category = cat))
                }
            }
            Result.success(MomoAiReply(text = replyText, suggestedTasks = parsedTasks))
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Momo AI request timed out after fallback", e)
            Result.failure(Exception("Momo took a little too long to respond. Please try again.", e))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Momo AI request failed", e)
            Result.failure(e)
        }
    }

    suspend fun generateWeeklyInsight(
        totalFocusMinutes: Int,
        sessionCount: Int,
        habitsDoneToday: Int,
        totalHabits: Int,
        waterCups: Int,
        waterGoal: Int,
        streakDays: Int,
    ): Result<String> {
        return try {
            val prompt = "Stats: focusMinutes=$totalFocusMinutes, sessions=$sessionCount, " +
                "habitsDoneToday=$habitsDoneToday/$totalHabits, hydration=$waterCups/$waterGoal cups, " +
                "streakDays=$streakDays. Write one gentle insight sentence."

            val text = runWithFallback(primaryInsightModel, fallbackInsightModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString().trim()
            }
            if (text.isBlank()) {
                Result.failure(IllegalStateException("Insight generation returned empty text."))
            } else {
                Result.success(text)
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Insight generation timed out", e)
            Result.failure(Exception("Insight timed out. Tap refresh to try again.", e))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Insight generation failed", e)
            Result.failure(e)
        }
    }

    private val brainDumpSchema = Schema.obj(
        properties = mapOf(
            "calmingNote" to Schema.string(
                description = "Warm soothing 1-2 sentence reassurance from Momo validating how the user feels."
            ),
            "starterTitle" to Schema.string(
                description = "One ultra-tiny approachable first step under 55 characters."
            ),
            "starterMinutes" to Schema.integer(
                description = "Gentle duration between 3 and 15 minutes (prefer 5 minutes)."
            ),
            "suggestWaterCup" to Schema.boolean(
                description = "True if a gentle sip of water before starting would help."
            ),
            "extraSteps" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "title" to Schema.string(description = "Short follow-up step under 55 chars"),
                        "durationMinutes" to Schema.integer(description = "Duration between 5 and 25 minutes"),
                        "category" to Schema.enumeration(
                            values = listOf("FOCUS", "BREAK", "WELLNESS", "ADMIN"),
                            description = "Step category"
                        ),
                    ),
                ),
                description = "Optional 0 to 2 gentle follow-up steps."
            ),
        ),
    )

    private fun brainDumpConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = brainDumpSchema
        maxOutputTokens = 2048
        thinkingConfig = thinkingConfig {
            thinkingLevel = level
        }
    }

    private val brainDumpSystem = content {
        text(
            "You are Momo, a gentle emotional companion. The user just did a messy brain dump (possibly spoken aloud). " +
                "First calm them warmly without judgment. Then shrink the overwhelm down to ONE tiny 5-minute starter step " +
                "they can start right now, plus up to 2 optional calm follow-up steps."
        )
    }

    private val primaryBrainDumpModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-4-hydrogen",
            generationConfig = brainDumpConfig(ThinkingLevel.LOW),
            systemInstruction = brainDumpSystem,
        )
    }

    private val fallbackBrainDumpModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.5-flash-lite",
            generationConfig = brainDumpConfig(ThinkingLevel.MINIMAL),
            systemInstruction = brainDumpSystem,
        )
    }

    suspend fun brainDumpToTinyPlan(
        dumpText: String,
        moodLabel: String,
        gentleMode: Boolean,
    ): Result<BrainDumpPlan> {
        val cleaned = dumpText.trim()
        if (cleaned.isBlank()) {
            return Result.failure(IllegalArgumentException("Speak or type what's on your mind first."))
        }
        return try {
            val prompt = "User mood: $moodLabel. Gentle low-energy day: $gentleMode.\nBrain dump: $cleaned"
            val rawJson = runWithFallback(primaryBrainDumpModel, fallbackBrainDumpModel) { model ->
                val buffer = StringBuilder()
                model.generateContentStream(prompt).collect { chunk ->
                    buffer.append(chunk.text.orEmpty())
                }
                buffer.toString()
            }
            if (rawJson.isBlank()) {
                return Result.failure(IllegalStateException("Momo returned an empty plan. Please try again."))
            }
            val json = JSONObject(rawJson)
            val note = json.optString("calmingNote").trim()
                .ifEmpty { "Take one slow breath — we only need one tiny step right now." }
            val starterTitle = json.optString("starterTitle").trim()
                .ifEmpty { "Start with 5 calm minutes" }
            val starterMins = json.optInt("starterMinutes", 5).coerceIn(3, 15).toLong()
            val suggestWater = json.optBoolean("suggestWaterCup", true)
            val extras = mutableListOf<SuggestedTaskItem>()
            val arr = json.optJSONArray("extraSteps")
            if (arr != null) {
                for (i in 0 until minOf(arr.length(), 2)) {
                    val item = arr.optJSONObject(i) ?: continue
                    val title = item.optString("title").trim()
                    if (title.isEmpty()) continue
                    val mins = item.optInt("durationMinutes", 10).coerceIn(3, 25).toLong()
                    val cat = TaskCategory.fromRaw(item.optString("category")).name
                    extras.add(SuggestedTaskItem(title = title, durationMinutes = mins, category = cat))
                }
            }
            Result.success(
                BrainDumpPlan(
                    calmingNote = note,
                    starterStep = SuggestedTaskItem(
                        title = starterTitle,
                        durationMinutes = starterMins,
                        category = TaskCategory.FOCUS.name,
                    ),
                    suggestWaterCup = suggestWater,
                    extraSteps = extras,
                )
            )
        } catch (e: TimeoutCancellationException) {
            Result.failure(Exception("Momo took a little too long. Please try again.", e))
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Brain dump failed", e)
            Result.failure(e)
        }
    }
}
