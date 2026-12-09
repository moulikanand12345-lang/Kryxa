package com.example.ai

import android.util.Log
import com.example.model.AiChatMessage
import com.example.model.GeneratedNightStory
import com.example.model.GeneratedVocabDraft
import com.example.model.SmartScheduleSuggestion
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Content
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

private const val TAG = "GeminiPolyglotService"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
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

class GeminiPolyglotService {

    private val vocabPackSchema = Schema.obj(
        properties = mapOf(
            "cards" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "term" to Schema.string(description = "Word or phrase in the target language"),
                        "phonetic" to Schema.string(description = "Easy pronunciation or romanization"),
                        "translation" to Schema.string(description = "Concise English translation"),
                        "exampleSentence" to Schema.string(description = "Natural example sentence in target language"),
                        "exampleTranslation" to Schema.string(description = "English translation of the example sentence"),
                        "contextTag" to Schema.string(description = "Short 1-2 word routine tag")
                    )
                ),
                description = "List of 5 practical flashcards"
            )
        )
    )

    private val smartSlotSchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Focused language session title"),
            "timeSlot" to Schema.string(description = "24-hour HH:mm start time avoiding conflicts"),
            "durationMinutes" to Schema.integer(description = "Duration between 10 and 30 minutes"),
            "notes" to Schema.string(description = "Specific study plan tied to the user's day")
        )
    )

    private val nightStorySchema = Schema.obj(
        properties = mapOf(
            "title" to Schema.string(description = "Short evocative title in target language"),
            "storyText" to Schema.string(description = "Cozy 3-4 sentence mini-story in target language"),
            "translationText" to Schema.string(description = "Natural English translation of the story"),
            "usedWords" to Schema.array(
                items = Schema.string(),
                description = "List of target vocabulary terms included in the story"
            )
        )
    )

    private fun vocabConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = vocabPackSchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private fun slotConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = smartSlotSchema
        maxOutputTokens = 2048
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private fun storyConfig(level: ThinkingLevel) = generationConfig {
        responseMimeType = "application/json"
        responseSchema = nightStorySchema
        maxOutputTokens = 4096
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private fun tutorConfig(level: ThinkingLevel) = generationConfig {
        maxOutputTokens = 2048
        thinkingConfig = thinkingConfig { thinkingLevel = level }
    }

    private val primaryVocabModel by lazy {
        Firebase.ai.generativeModel(PRIMARY_MODEL, generationConfig = vocabConfig(ThinkingLevel.LOW))
    }
    private val fallbackVocabModel by lazy {
        Firebase.ai.generativeModel(FALLBACK_MODEL, generationConfig = vocabConfig(ThinkingLevel.MINIMAL))
    }

    private val primarySlotModel by lazy {
        Firebase.ai.generativeModel(PRIMARY_MODEL, generationConfig = slotConfig(ThinkingLevel.LOW))
    }
    private val fallbackSlotModel by lazy {
        Firebase.ai.generativeModel(FALLBACK_MODEL, generationConfig = slotConfig(ThinkingLevel.MINIMAL))
    }

    private val primaryStoryModel by lazy {
        Firebase.ai.generativeModel(PRIMARY_MODEL, generationConfig = storyConfig(ThinkingLevel.LOW))
    }
    private val fallbackStoryModel by lazy {
        Firebase.ai.generativeModel(FALLBACK_MODEL, generationConfig = storyConfig(ThinkingLevel.MINIMAL))
    }

    private val primaryTutorModel by lazy {
        Firebase.ai.generativeModel(PRIMARY_MODEL, generationConfig = tutorConfig(ThinkingLevel.LOW))
    }
    private val fallbackTutorModel by lazy {
        Firebase.ai.generativeModel(FALLBACK_MODEL, generationConfig = tutorConfig(ThinkingLevel.MINIMAL))
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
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
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) throw e
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallback) }
    }

    private suspend fun streamJson(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        prompt: String
    ): String = runWithFallback(primary, fallback) { model ->
        val buffer = StringBuilder()
        model.generateContentStream(prompt).collect { chunk ->
            buffer.append(chunk.text.orEmpty())
        }
        buffer.toString()
    }

    suspend fun generateContextualVocabPack(
        language: String,
        proficiency: String,
        topicContext: String
    ): List<GeneratedVocabDraft> {
        val prompt = """
            Create 5 practical $language flashcards for a $proficiency learner.
            Context / routine theme: $topicContext.
            Include useful everyday words or short phrases, clear pronunciation guide, English translation,
            a natural example sentence in $language, its English translation, and a 1-2 word contextTag.
        """.trimIndent()

        val rawJson = streamJson(primaryVocabModel, fallbackVocabModel, prompt)
        if (rawJson.isBlank()) throw IllegalStateException("AI returned an empty response.")

        val root = JSONObject(rawJson)
        val array = root.getJSONArray("cards")
        return (0 until array.length()).map { i ->
            val obj = array.getJSONObject(i)
            GeneratedVocabDraft(
                term = obj.getString("term"),
                phonetic = obj.optString("phonetic", ""),
                translation = obj.getString("translation"),
                exampleSentence = obj.optString("exampleSentence", ""),
                exampleTranslation = obj.optString("exampleTranslation", ""),
                contextTag = obj.optString("contextTag", topicContext.take(20))
            )
        }
    }

    suspend fun suggestSmartLanguageSlot(
        language: String,
        proficiency: String,
        dateIso: String,
        existingSchedule: String
    ): SmartScheduleSuggestion {
        val prompt = """
            You are a smart daily scheduler for a $proficiency $language learner on $dateIso.
            Existing routines and events today (avoid overlapping these times):
            $existingSchedule

            Suggest ONE open 15-to-25 minute timeSlot in strict 24-hour HH:mm format (e.g. 17:30 or 20:15)
            for a focused $language session, with a concise title and practical study notes.
        """.trimIndent()

        val rawJson = streamJson(primarySlotModel, fallbackSlotModel, prompt)
        if (rawJson.isBlank()) throw IllegalStateException("AI returned an empty schedule suggestion.")

        val obj = JSONObject(rawJson)
        val rawSlot = obj.optString("timeSlot", "19:30").trim()
        val safeSlot = if (Regex("^([01]?[0-9]|2[0-3]):[0-5][0-9]$").matches(rawSlot)) rawSlot else "19:30"
        return SmartScheduleSuggestion(
            title = obj.getString("title").take(120),
            timeSlot = safeSlot,
            durationMinutes = obj.optLong("durationMinutes", 15L).coerceIn(10L, 45L),
            notes = obj.optString("notes", "Focused study block")
        )
    }

    suspend fun generateNightlyStory(
        language: String,
        proficiency: String,
        vocabWords: List<String>,
        completedRoutines: List<String>
    ): GeneratedNightStory {
        val wordList = if (vocabWords.isEmpty()) "morning, focus, night" else vocabWords.take(8).joinToString(", ")
        val routineList = if (completedRoutines.isEmpty()) "evening study" else completedRoutines.take(5).joinToString(", ")

        val prompt = """
            Write a calm, atmospheric Kryxsa mini-story (3-5 sentences) in $language for a $proficiency learner.
            Weave in as many of these vocabulary words as naturally fit: $wordList.
            Subtly reflect today's completed routine highlights: $routineList.
            Provide a natural English translation and list the exact vocabulary words you used in usedWords.
        """.trimIndent()

        val rawJson = streamJson(primaryStoryModel, fallbackStoryModel, prompt)
        if (rawJson.isBlank()) throw IllegalStateException("AI returned an empty story.")

        val obj = JSONObject(rawJson)
        val wordsArray = obj.optJSONArray("usedWords")
        val used = if (wordsArray != null) {
            (0 until wordsArray.length()).map { wordsArray.getString(it) }
        } else {
            emptyList()
        }
        return GeneratedNightStory(
            title = obj.getString("title"),
            storyText = obj.getString("storyText"),
            translationText = obj.optString("translationText", ""),
            usedWords = used
        )
    }

    suspend fun streamTutorReply(
        language: String,
        proficiency: String,
        routineContext: String,
        history: List<AiChatMessage>,
        userMessage: String,
        onChunk: (String) -> Unit
    ): String {
        val systemPreamble = content("user") {
            text(
                "You are Kryxsa, a concise, encouraging $language tutor for a $proficiency learner. " +
                    "Their current routine & study context: $routineContext. " +
                    "Reply naturally in $language with brief English guidance or phonetic hints when helpful."
            )
        }
        val modelAck = content("model") {
            text("Understood. I will coach concisely in $language tailored to their daily routine.")
        }

        val chatHistory = buildList<Content> {
            add(systemPreamble)
            add(modelAck)
            history.takeLast(8).forEach { msg ->
                add(content(if (msg.isUser) "user" else "model") { text(msg.text) })
            }
        }

        return runWithFallback(primaryTutorModel, fallbackTutorModel) { model ->
            val chat = model.startChat(history = chatHistory)
            val accumulated = StringBuilder()
            chat.sendMessageStream(userMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onChunk(accumulated.toString())
                }
            }
            accumulated.toString()
        }
    }
}
