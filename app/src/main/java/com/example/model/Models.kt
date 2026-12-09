package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class RoutineCategory(val label: String) {
    MORNING("Morning"),
    FOCUS("Deep Focus"),
    LANGUAGE("Language"),
    EVENING("Evening"),
    WELLNESS("Wellness");

    companion object {
        fun fromRaw(raw: String): RoutineCategory =
            entries.firstOrNull { it.name == raw } ?: FOCUS
    }
}

enum class CalendarEventType(val label: String) {
    ROUTINE("Routine"),
    LANGUAGE("Language"),
    EVENT("Event"),
    MILESTONE("Milestone");

    companion object {
        fun fromRaw(raw: String): CalendarEventType =
            entries.firstOrNull { it.name == raw } ?: EVENT
    }
}

enum class ProficiencyLevel(val label: String) {
    Beginner("Beginner"),
    Intermediate("Intermediate"),
    Advanced("Advanced");

    companion object {
        fun fromRaw(raw: String): ProficiencyLevel =
            entries.firstOrNull { it.name == raw } ?: Beginner
    }
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val targetLanguage: String = "Spanish",
    val proficiencyLevel: String = ProficiencyLevel.Beginner.name,
    val dailyGoalMinutes: Long = 15L,
    val xpPoints: Long = 0L,
    val streakDays: Long = 1L,
    val streakGoalDays: Long = 7L,
    val lastActiveDate: String = "",
    val tasksCompletedToday: Long = 0L,
    val streakFreezes: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

object StreakMilestones {
    val ALL = listOf(3L, 7L, 14L, 30L, 50L, 75L, 100L, 150L, 200L, 300L, 365L, 500L, 1000L)

    fun nextMilestone(currentStreak: Long): Long {
        return ALL.firstOrNull { it > currentStreak } ?: (currentStreak + 50L)
    }

    fun currentOrNextMilestone(currentStreak: Long): Long {
        return ALL.firstOrNull { it >= currentStreak } ?: ALL.last()
    }
}

@Keep
@IgnoreExtraProperties
data class RoutineBlock(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val timeSlot: String = "08:00",
    val durationMinutes: Long = 15L,
    val category: String = RoutineCategory.FOCUS.name,
    val linkedTopic: String = "",
    val lastCompletedDate: String = "",
    val sortOrder: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class CalendarEvent(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val dateIso: String = "",
    val timeSlot: String = "09:00",
    val durationMinutes: Long = 30L,
    val eventType: String = CalendarEventType.EVENT.name,
    val notes: String = "",
    val completed: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class VocabCard(
    @DocumentId val id: String = "",
    val userId: String = "",
    val language: String = "Spanish",
    val term: String = "",
    val phonetic: String = "",
    val translation: String = "",
    val exampleSentence: String = "",
    val exampleTranslation: String = "",
    val contextTag: String = "",
    val masteryLevel: Long = 0L,
    val reviewCount: Long = 0L,
    val lastReviewedDate: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class NightStory(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateIso: String = "",
    val language: String = "Spanish",
    val title: String = "",
    val storyText: String = "",
    val translationText: String = "",
    val usedWords: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

sealed interface FocusCardItem {
    val stableKey: String
    val timeSlot: String

    data class RoutineFocus(val block: RoutineBlock) : FocusCardItem {
        override val stableKey: String = "routine_${block.id}"
        override val timeSlot: String = block.timeSlot
    }

    data class EventFocus(val event: CalendarEvent) : FocusCardItem {
        override val stableKey: String = "event_${event.id}"
        override val timeSlot: String = event.timeSlot
    }

    data class VocabFocus(val card: VocabCard) : FocusCardItem {
        override val stableKey: String = "vocab_${card.id}"
        override val timeSlot: String = "DUE"
    }
}

data class AiChatMessage(
    val id: String,
    val isUser: Boolean,
    val text: String
)

data class GeneratedVocabDraft(
    val term: String,
    val phonetic: String,
    val translation: String,
    val exampleSentence: String,
    val exampleTranslation: String,
    val contextTag: String
)

data class SmartScheduleSuggestion(
    val title: String,
    val timeSlot: String,
    val durationMinutes: Long,
    val notes: String
)

data class GeneratedNightStory(
    val title: String,
    val storyText: String,
    val translationText: String,
    val usedWords: List<String>
)
