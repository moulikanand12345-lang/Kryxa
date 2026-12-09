package com.example.ui

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.GeminiPolyglotService
import com.example.data.PolyglotRepository
import com.example.model.AiChatMessage
import com.example.model.CalendarEvent
import com.example.model.CalendarEventType
import com.example.model.FocusCardItem
import com.example.model.NightStory
import com.example.model.ProficiencyLevel
import com.example.model.RoutineBlock
import com.example.model.RoutineCategory
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.VocabCard
import com.example.util.DateHelper
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "PolyglotVM"
private const val STOP_TIMEOUT_MS = 5000L

class PolyglotViewModel(
    private val repository: PolyglotRepository,
    private val aiService: GeminiPolyglotService,
    private val currentUserId: String,
    initialDisplayName: String
) : ViewModel() {

    private fun <T> Flow<T>.toUiState(label: String): StateFlow<UiState<T>> =
        map<T, UiState<T>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing $label", rootError)
                emit(UiState.Error(rootError.localizedMessage ?: "Failed to load $label"))
            }
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
                initialValue = UiState.Loading
            )

    val profileState: StateFlow<UiState<UserProfile?>> =
        repository.observeUserProfile(currentUserId).toUiState("profile")

    val routineBlocksState: StateFlow<UiState<List<RoutineBlock>>> =
        repository.observeRoutineBlocks(currentUserId).toUiState("routines")

    val calendarEventsState: StateFlow<UiState<List<CalendarEvent>>> =
        repository.observeCalendarEvents(currentUserId).toUiState("calendar")

    val vocabCardsState: StateFlow<UiState<List<VocabCard>>> =
        repository.observeVocabCards(currentUserId).toUiState("flashcards")

    val nightStoriesState: StateFlow<UiState<List<NightStory>>> =
        repository.observeNightStories(currentUserId).toUiState("night stories")

    private val _selectedDateIso = MutableStateFlow(DateHelper.todayIso())
    val selectedDateIso: StateFlow<String> = _selectedDateIso.asStateFlow()

    private val _calendarMonthYear = MutableStateFlow(DateHelper.currentYearMonth())
    val calendarMonthYear: StateFlow<Pair<Int, Int>> = _calendarMonthYear.asStateFlow()

    private val _isCalendarDrawerOpen = MutableStateFlow(false)
    val isCalendarDrawerOpen: StateFlow<Boolean> = _isCalendarDrawerOpen.asStateFlow()

    private val _skippedFocusKeys = MutableStateFlow<Set<String>>(emptySet())

    val focusStack: StateFlow<List<FocusCardItem>> = combine(
        routineBlocksState,
        calendarEventsState,
        vocabCardsState,
        _selectedDateIso,
        _skippedFocusKeys
    ) { routinesUi, eventsUi, vocabUi, dateIso, skipped ->
        val routines = (routinesUi as? UiState.Success)?.data.orEmpty()
            .filter { it.lastCompletedDate != dateIso }
            .map { FocusCardItem.RoutineFocus(it) }

        val events = (eventsUi as? UiState.Success)?.data.orEmpty()
            .filter { it.dateIso == dateIso && !it.completed }
            .map { FocusCardItem.EventFocus(it) }

        val timed = (routines + events).sortedBy { DateHelper.timeSlotMinutes(it.timeSlot) }

        val dueVocab = (vocabUi as? UiState.Success)?.data.orEmpty()
            .filter { it.masteryLevel < 5L }
            .take(3)
            .map { FocusCardItem.VocabFocus(it) }

        val combined = timed + dueVocab
        val active = combined.filterNot { it.stableKey in skipped }
        active.ifEmpty { combined }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
        initialValue = emptyList()
    )

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _isGeneratingVocab = MutableStateFlow(false)
    val isGeneratingVocab: StateFlow<Boolean> = _isGeneratingVocab.asStateFlow()

    private val _isSchedulingAi = MutableStateFlow(false)
    val isSchedulingAi: StateFlow<Boolean> = _isSchedulingAi.asStateFlow()

    private val _isGeneratingStory = MutableStateFlow(false)
    val isGeneratingStory: StateFlow<Boolean> = _isGeneratingStory.asStateFlow()

    private val _tutorMessages = MutableStateFlow<List<AiChatMessage>>(emptyList())
    val tutorMessages: StateFlow<List<AiChatMessage>> = _tutorMessages.asStateFlow()

    private val _streamingTutorText = MutableStateFlow<String?>(null)
    val streamingTutorText: StateFlow<String?> = _streamingTutorText.asStateFlow()

    private val _isTutorBusy = MutableStateFlow(false)
    val isTutorBusy: StateFlow<Boolean> = _isTutorBusy.asStateFlow()

    private val _crystalPulseNonce = MutableStateFlow(0)
    val crystalPulseNonce: StateFlow<Int> = _crystalPulseNonce.asStateFlow()

    private val _streakExplosionNonce = MutableStateFlow(0)
    val streakExplosionNonce: StateFlow<Int> = _streakExplosionNonce.asStateFlow()

    init {
        viewModelScope.launch {
            val result = repository.ensureUserProfileSeeded(initialDisplayName)
            result.onFailure { err ->
                _statusBanner.value = err.localizedMessage ?: "Failed to initialize profile."
            }
        }
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun selectDate(dateIso: String) {
        _selectedDateIso.value = dateIso
        val cal = DateHelper.parseIsoToCalendar(dateIso)
        _calendarMonthYear.value =
            cal.get(java.util.Calendar.YEAR) to cal.get(java.util.Calendar.MONTH)
    }

    fun shiftMonth(delta: Int) {
        val (y, m) = _calendarMonthYear.value
        _calendarMonthYear.value = DateHelper.shiftMonth(y, m, delta)
    }

    fun toggleCalendarDrawer() {
        _isCalendarDrawerOpen.value = !_isCalendarDrawerOpen.value
    }

    fun skipFocusItem(stableKey: String) {
        val current = _skippedFocusKeys.value
        val next = current + stableKey
        // Reset if everything was skipped so the stack cycles smoothly
        _skippedFocusKeys.value = if (next.size >= focusStack.value.size) emptySet() else next
    }

    private fun currentProfileOrDefault(): UserProfile {
        return (profileState.value as? UiState.Success)?.data ?: UserProfile()
    }

    fun updateLanguageSettings(
        targetLanguage: String,
        level: ProficiencyLevel,
        dailyGoalMinutes: Long
    ) {
        viewModelScope.launch {
            repository.updateLanguageSettings(targetLanguage, level, dailyGoalMinutes)
                .onSuccess { _statusBanner.value = "Updated focus language to $targetLanguage." }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Could not update language." }
        }
    }

    fun addRoutineBlock(
        title: String,
        timeSlot: String,
        durationMinutes: Long,
        category: RoutineCategory,
        linkedTopic: String
    ) {
        viewModelScope.launch {
            repository.addRoutineBlock(title, timeSlot, durationMinutes, category, linkedTopic)
                .onSuccess { _statusBanner.value = "Routine block added." }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to add routine." }
        }
    }

    fun updateStreakGoal(goalDays: Long) {
        viewModelScope.launch {
            repository.updateStreakGoal(goalDays)
                .onSuccess {
                    _crystalPulseNonce.value += 1
                    _statusBanner.value = "Streak crystal goal set to ${goalDays}d."
                }
                .onFailure {
                    _statusBanner.value = it.localizedMessage ?: "Failed to update streak goal."
                }
        }
    }

    fun channelCrystalEnergyDay() {
        viewModelScope.launch {
            _crystalPulseNonce.value += 1
            repository.sendCrystalEnergyDay()
                .onSuccess { (nextStreak, completedNow) ->
                    if (completedNow) {
                        _streakExplosionNonce.value += 1
                        _statusBanner.value = "Streak Milestone Reached (${nextStreak}d)! Crystal Detonated (+75 XP)! Next conduits unlocked!"
                    } else {
                        _statusBanner.value = "Sent +1 energy to the crystal (${nextStreak}d streak · +25 XP)."
                    }
                }
                .onFailure {
                    _statusBanner.value = it.localizedMessage ?: "Failed to charge streak crystal."
                }
        }
    }

    fun triggerCrystalExplosionReplay() {
        _streakExplosionNonce.value += 1
    }

    fun buyShopItem(item: com.example.ui.components.ShopItem) {
        viewModelScope.launch {
            val profile = currentProfileOrDefault()
            if (profile.xpPoints < item.costCredits) {
                _statusBanner.value = "Not enough XP credits for ${item.title}."
                return@launch
            }
            val cost = -item.costCredits.toLong()
            repository.awardXp(cost)
                .onSuccess {
                    when (item.id) {
                        "streak_freeze", "streak_shield" -> {
                            repository.addStreakFreeze(1L)
                            _statusBanner.value = "Acquired Streak Freeze! Your infinite streak is protected if you miss a day."
                        }
                        "energy_surge" -> {
                            _crystalPulseNonce.value += 1
                            repository.sendCrystalEnergyDay()
                            _statusBanner.value = "Claimed Crystal Energy Surge (+50 XP & Crystal charged)!"
                        }
                        "ai_tutor_token" -> {
                            _statusBanner.value = "Claimed Polyglot AI Token Pass (10 Advanced Prompts Unlocked)!"
                        }
                        "night_story_grimoire" -> {
                            _statusBanner.value = "Claimed Bilingual Grimoire! Tap Night Story to generate."
                        }
                        else -> {
                            _statusBanner.value = "Purchased ${item.title} successfully!"
                        }
                    }
                }
                .onFailure {
                    _statusBanner.value = it.localizedMessage ?: "Failed to purchase ${item.title}."
                }
        }
    }

    fun toggleRoutineCompleted(block: RoutineBlock) {
        val wasDone = block.lastCompletedDate == _selectedDateIso.value
        viewModelScope.launch {
            repository.toggleRoutineCompletedToday(block, _selectedDateIso.value)
                .onSuccess {
                    if (!wasDone) {
                        _crystalPulseNonce.value += 1
                    }
                }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to update routine." }
        }
    }

    fun deleteRoutineBlock(blockId: String) {
        viewModelScope.launch {
            repository.deleteRoutineBlock(blockId)
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to delete routine." }
        }
    }

    fun addCalendarEvent(
        title: String,
        dateIso: String,
        timeSlot: String,
        durationMinutes: Long,
        eventType: CalendarEventType,
        notes: String
    ) {
        viewModelScope.launch {
            repository.addCalendarEvent(title, dateIso, timeSlot, durationMinutes, eventType, notes)
                .onSuccess { _statusBanner.value = "Scheduled \"$title\"." }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to schedule event." }
        }
    }

    fun toggleCalendarEventCompleted(event: CalendarEvent) {
        val wasCompleted = event.completed
        viewModelScope.launch {
            repository.toggleCalendarEventCompleted(event)
                .onSuccess {
                    if (!wasCompleted) {
                        _crystalPulseNonce.value += 1
                    }
                }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to update event." }
        }
    }

    fun deleteCalendarEvent(eventId: String) {
        viewModelScope.launch {
            repository.deleteCalendarEvent(eventId)
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to delete event." }
        }
    }

    fun reviewVocabCard(card: VocabCard, masteryDelta: Int) {
        viewModelScope.launch {
            repository.reviewVocabCard(card, masteryDelta)
                .onSuccess { _crystalPulseNonce.value += 1 }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to save review." }
        }
    }

    fun deleteVocabCard(cardId: String) {
        viewModelScope.launch {
            repository.deleteVocabCard(cardId)
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to delete card." }
        }
    }

    fun generateContextualVocabPack(topicContext: String) {
        if (_isGeneratingVocab.value) return
        val profile = currentProfileOrDefault()
        val cleanTopic = topicContext.trim().ifEmpty { "Daily Routine & Evening Reflection" }
        viewModelScope.launch {
            _isGeneratingVocab.value = true
            try {
                val drafts = aiService.generateContextualVocabPack(
                    language = profile.targetLanguage,
                    proficiency = profile.proficiencyLevel,
                    topicContext = cleanTopic
                )
                repository.addVocabCards(profile.targetLanguage, drafts)
                    .onSuccess {
                        _statusBanner.value = "Added ${drafts.size} ${profile.targetLanguage} cards!"
                    }
                    .onFailure {
                        _statusBanner.value = it.localizedMessage ?: "Failed to save flashcards."
                    }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Vocab generation timed out", e)
                _statusBanner.value = "Request took too long to respond. Please try again."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Vocab generation failed", e)
                _statusBanner.value = e.localizedMessage ?: "Failed to generate AI flashcards."
            } finally {
                _isGeneratingVocab.value = false
            }
        }
    }

    fun scheduleSmartLanguageSlot() {
        if (_isSchedulingAi.value) return
        val profile = currentProfileOrDefault()
        val dateIso = _selectedDateIso.value
        val routines = (routineBlocksState.value as? UiState.Success)?.data.orEmpty()
        val events = (calendarEventsState.value as? UiState.Success)?.data.orEmpty()
            .filter { it.dateIso == dateIso }

        val summary = buildString {
            routines.forEach { appendLine("Routine: ${it.timeSlot} (${it.durationMinutes}m) - ${it.title}") }
            events.forEach { appendLine("Event: ${it.timeSlot} (${it.durationMinutes}m) - ${it.title}") }
        }.ifBlank { "No scheduled items yet." }

        viewModelScope.launch {
            _isSchedulingAi.value = true
            try {
                val suggestion = aiService.suggestSmartLanguageSlot(
                    language = profile.targetLanguage,
                    proficiency = profile.proficiencyLevel,
                    dateIso = dateIso,
                    existingSchedule = summary
                )
                repository.addCalendarEvent(
                    title = suggestion.title,
                    dateIso = dateIso,
                    timeSlot = suggestion.timeSlot,
                    durationMinutes = suggestion.durationMinutes,
                    eventType = CalendarEventType.LANGUAGE,
                    notes = suggestion.notes
                ).onSuccess {
                    _statusBanner.value =
                        "Scheduled \"${suggestion.title}\" at ${suggestion.timeSlot}."
                }.onFailure {
                    _statusBanner.value = it.localizedMessage ?: "Failed to save AI schedule slot."
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Smart scheduling timed out", e)
                _statusBanner.value = "Smart scheduling timed out. Please try again."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Smart scheduling failed", e)
                _statusBanner.value = e.localizedMessage ?: "Failed to suggest a schedule slot."
            } finally {
                _isSchedulingAi.value = false
            }
        }
    }

    fun generateNightlyStory() {
        if (_isGeneratingStory.value) return
        val profile = currentProfileOrDefault()
        val today = DateHelper.todayIso()
        val cards = (vocabCardsState.value as? UiState.Success)?.data.orEmpty()
            .filter { it.language.equals(profile.targetLanguage, ignoreCase = true) }
        val words = cards.sortedByDescending { it.reviewCount }.take(6).map { it.term }
        val completedRoutines = (routineBlocksState.value as? UiState.Success)?.data.orEmpty()
            .filter { it.lastCompletedDate == today }
            .map { it.title }

        viewModelScope.launch {
            _isGeneratingStory.value = true
            try {
                val story = aiService.generateNightlyStory(
                    language = profile.targetLanguage,
                    proficiency = profile.proficiencyLevel,
                    vocabWords = words,
                    completedRoutines = completedRoutines
                )
                repository.saveNightStory(
                    dateIso = today,
                    language = profile.targetLanguage,
                    title = story.title,
                    storyText = story.storyText,
                    translationText = story.translationText,
                    usedWords = story.usedWords
                ).onSuccess {
                    _statusBanner.value = "Tonight's Midnight Story is ready (+30 XP)."
                }.onFailure {
                    _statusBanner.value = it.localizedMessage ?: "Failed to save story."
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Night story timed out", e)
                _statusBanner.value = "Story generation timed out. Please try again."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Night story failed", e)
                _statusBanner.value = e.localizedMessage ?: "Failed to weave night story."
            } finally {
                _isGeneratingStory.value = false
            }
        }
    }

    fun sendTutorMessage(messageText: String) {
        val cleanMsg = messageText.trim()
        if (cleanMsg.isEmpty() || _isTutorBusy.value) return
        val profile = currentProfileOrDefault()
        val routines = (routineBlocksState.value as? UiState.Success)?.data.orEmpty()
            .take(4)
            .joinToString("; ") { "${it.timeSlot} ${it.title}" }
            .ifBlank { "General daily schedule" }

        val userEntry = AiChatMessage(
            id = "u_${System.currentTimeMillis()}",
            isUser = true,
            text = cleanMsg
        )
        val priorHistory = _tutorMessages.value
        _tutorMessages.value = priorHistory + userEntry
        _streamingTutorText.value = ""
        _isTutorBusy.value = true

        viewModelScope.launch {
            try {
                val reply = aiService.streamTutorReply(
                    language = profile.targetLanguage,
                    proficiency = profile.proficiencyLevel,
                    routineContext = routines,
                    history = priorHistory,
                    userMessage = cleanMsg,
                    onChunk = { partial ->
                        _streamingTutorText.value = partial
                    }
                )
                if (reply.isNotBlank()) {
                    _tutorMessages.value = _tutorMessages.value + AiChatMessage(
                        id = "m_${System.currentTimeMillis()}",
                        isUser = false,
                        text = reply
                    )
                } else {
                    _statusBanner.value = "Tutor returned an empty reply."
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Tutor reply timed out", e)
                _statusBanner.value = "Tutor timed out. Please try again."
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Tutor chat failed", e)
                _statusBanner.value = e.localizedMessage ?: "Tutor failed to respond."
            } finally {
                _streamingTutorText.value = null
                _isTutorBusy.value = false
            }
        }
    }
}
