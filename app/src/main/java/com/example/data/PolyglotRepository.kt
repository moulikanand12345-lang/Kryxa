package com.example.data

import android.content.Context
import com.example.R
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.example.model.CalendarEvent
import com.example.model.CalendarEventType
import com.example.model.GeneratedVocabDraft
import com.example.model.NightStory
import com.example.model.ProficiencyLevel
import com.example.model.RoutineBlock
import com.example.model.RoutineCategory
import com.example.model.UserProfile
import com.example.model.VocabCard
import com.example.util.DateHelper
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class PolyglotRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String =
        auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")

    private fun userDoc(uid: String) = db.collection("users").document(uid)

    fun observeUserProfile(userId: String): Flow<UserProfile?> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank." }
        val path = "users/$userId"
        emitAll(
            userDoc(userId)
                .snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            UserProfile::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else null
                }
                .catch { error ->
                    handleFlowError(error, OperationType.GET, path, userId)
                    throw error
                }
        )
    }

    fun observeRoutineBlocks(userId: String): Flow<List<RoutineBlock>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank." }
        val path = "users/$userId/routineBlocks"
        emitAll(
            userDoc(userId).collection("routineBlocks")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        RoutineBlock::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareBy<RoutineBlock> { DateHelper.timeSlotMinutes(it.timeSlot) }
                            .thenBy { it.sortOrder }
                    )
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeCalendarEvents(userId: String): Flow<List<CalendarEvent>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank." }
        val path = "users/$userId/calendarEvents"
        emitAll(
            userDoc(userId).collection("calendarEvents")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CalendarEvent::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareBy<CalendarEvent> { it.dateIso }
                            .thenBy { DateHelper.timeSlotMinutes(it.timeSlot) }
                    )
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeVocabCards(userId: String): Flow<List<VocabCard>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank." }
        val path = "users/$userId/vocabCards"
        emitAll(
            userDoc(userId).collection("vocabCards")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        VocabCard::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareBy<VocabCard> { it.masteryLevel }
                            .thenBy { it.reviewCount }
                    )
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    fun observeNightStories(userId: String): Flow<List<NightStory>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank." }
        val path = "users/$userId/nightStories"
        emitAll(
            userDoc(userId).collection("nightStories")
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        NightStory::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt?.seconds ?: 0L }
                }
                .catch { error ->
                    handleFlowError(error, OperationType.LIST, path, userId)
                    throw error
                }
        )
    }

    private fun handleFlowError(
        error: Throwable,
        operationType: OperationType,
        path: String,
        expectedUid: String
    ) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == expectedUid) {
            handleFirestoreError(exceptionToLog, operationType, path)
        }
    }

    suspend fun ensureUserProfileSeeded(displayName: String): Result<Unit> {
        val uid = auth.currentUser?.uid ?: return Result.failure(IllegalStateException("Not signed in"))
        val path = "users/$uid"
        return try {
            val docRef = userDoc(uid)
            val existing = docRef.get().await()
            if (existing.exists()) {
                val lastActive = existing.getString("lastActiveDate").orEmpty()
                val currentStreak = existing.getLong("streakDays") ?: 1L
                val streakFreezes = existing.getLong("streakFreezes") ?: 0L
                val today = DateHelper.todayIso()
                if (lastActive.isNotEmpty()) {
                    val diffDays = DateHelper.daysBetweenIso(lastActive, today)
                    if (diffDays > 1) {
                        if (streakFreezes > 0L) {
                            docRef.update(
                                mapOf(
                                    "streakFreezes" to (streakFreezes - 1L).coerceAtLeast(0L),
                                    "lastActiveDate" to DateHelper.addDaysIso(today, -1),
                                    "tasksCompletedToday" to 0L,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            ).await()
                        } else {
                            docRef.update(
                                mapOf(
                                    "streakDays" to 1L,
                                    "tasksCompletedToday" to 0L,
                                    "lastActiveDate" to today,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            ).await()
                        }
                    } else if (diffDays == 1) {
                        val tasksToday = existing.getLong("tasksCompletedToday") ?: 0L
                        if (tasksToday != 0L) {
                            docRef.update(
                                mapOf(
                                    "tasksCompletedToday" to 0L,
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            ).await()
                        }
                    }
                }
                return Result.success(Unit)
            }

            val today = DateHelper.todayIso()
            val cleanName = displayName.trim().take(80).ifEmpty { "Polyglot" }
            val batch = db.batch()

            batch.set(
                docRef,
                mapOf(
                    "userId" to uid,
                    "displayName" to cleanName,
                    "targetLanguage" to "Spanish",
                    "proficiencyLevel" to ProficiencyLevel.Beginner.name,
                    "dailyGoalMinutes" to 15L,
                    "xpPoints" to 20L,
                    "streakDays" to 1L,
                    "streakGoalDays" to 7L,
                    "lastActiveDate" to today,
                    "tasksCompletedToday" to 0L,
                    "streakFreezes" to 1L,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            )

            val starterRoutines = listOf(
                Triple("Morning Espresso & Headline", "07:30", 15L) to
                    Triple(RoutineCategory.MORNING.name, "Cafe & Morning News", 0L),
                Triple("Spanish Micro-Drill", "12:30", 15L) to
                    Triple(RoutineCategory.LANGUAGE.name, "Daily Conversation", 1L),
                Triple("Deep Work Sprint", "15:00", 45L) to
                    Triple(RoutineCategory.FOCUS.name, "Productivity & Goals", 2L),
                Triple("Evening Wind-Down Story", "21:30", 15L) to
                    Triple(RoutineCategory.EVENING.name, "Night Reflection", 3L)
            )
            starterRoutines.forEach { (primary, meta) ->
                val ref = docRef.collection("routineBlocks").document()
                batch.set(
                    ref,
                    mapOf(
                        "userId" to uid,
                        "title" to primary.first,
                        "timeSlot" to primary.second,
                        "durationMinutes" to primary.third,
                        "category" to meta.first,
                        "linkedTopic" to meta.second,
                        "lastCompletedDate" to "",
                        "sortOrder" to meta.third,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            val milestoneDate = DateHelper.addDaysIso(today, 3)
            val starterEvents = listOf(
                Triple("15-Min Pronunciation Check-In", "18:00", 15L) to (today to CalendarEventType.LANGUAGE.name),
                Triple("Plan Tomorrow's Top 3", "20:45", 15L) to (today to CalendarEventType.ROUTINE.name),
                Triple("Fluency Milestone Check", "19:00", 20L) to (milestoneDate to CalendarEventType.MILESTONE.name)
            )
            starterEvents.forEach { (primary, meta) ->
                val ref = docRef.collection("calendarEvents").document()
                batch.set(
                    ref,
                    mapOf(
                        "userId" to uid,
                        "title" to primary.first,
                        "dateIso" to meta.first,
                        "timeSlot" to primary.second,
                        "durationMinutes" to primary.third,
                        "eventType" to meta.second,
                        "notes" to "Starter Kryxsa session",
                        "completed" to false,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            val starterCards = listOf(
                VocabCard(
                    language = "Spanish",
                    term = "El amanecer",
                    phonetic = "el ah-mah-neh-SEHR",
                    translation = "The dawn / sunrise",
                    exampleSentence = "Me gusta estudiar al amanecer.",
                    exampleTranslation = "I like to study at sunrise.",
                    contextTag = "Morning"
                ),
                VocabCard(
                    language = "Spanish",
                    term = "Enfocarse",
                    phonetic = "en-foh-KAHR-seh",
                    translation = "To focus",
                    exampleSentence = "Necesito enfocarme durante treinta minutos.",
                    exampleTranslation = "I need to focus for thirty minutes.",
                    contextTag = "Deep Focus"
                ),
                VocabCard(
                    language = "Spanish",
                    term = "La constancia",
                    phonetic = "lah kohn-STAHN-syah",
                    translation = "Consistency",
                    exampleSentence = "La constancia es la clave para aprender.",
                    exampleTranslation = "Consistency is the key to learning.",
                    contextTag = "Routine"
                ),
                VocabCard(
                    language = "Spanish",
                    term = "Buenas noches",
                    phonetic = "BWEH-nahs NOH-chehs",
                    translation = "Good night",
                    exampleSentence = "Buenas noches, mañana seguimos practicando.",
                    exampleTranslation = "Good night, tomorrow we keep practicing.",
                    contextTag = "Evening"
                )
            )
            starterCards.forEach { card ->
                val ref = docRef.collection("vocabCards").document()
                batch.set(
                    ref,
                    mapOf(
                        "userId" to uid,
                        "language" to card.language,
                        "term" to card.term,
                        "phonetic" to card.phonetic,
                        "translation" to card.translation,
                        "exampleSentence" to card.exampleSentence,
                        "exampleTranslation" to card.exampleTranslation,
                        "contextTag" to card.contextTag,
                        "masteryLevel" to 0L,
                        "reviewCount" to 0L,
                        "lastReviewedDate" to "",
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                )
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    suspend fun updateLanguageSettings(
        targetLanguage: String,
        proficiencyLevel: ProficiencyLevel,
        dailyGoalMinutes: Long
    ): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val cleanLang = targetLanguage.trim().take(40)
            require(cleanLang.length >= 2) { "Language name must be at least 2 characters." }
            val boundedGoal = dailyGoalMinutes.coerceIn(5L, 180L)
            path = "users/$uid"
            userDoc(uid).update(
                mapOf(
                    "targetLanguage" to cleanLang,
                    "proficiencyLevel" to proficiencyLevel.name,
                    "dailyGoalMinutes" to boundedGoal,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun awardXp(xpDelta: Long): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val today = DateHelper.todayIso()
            val snap = userDoc(uid).get().await()
            if (!snap.exists()) return Result.success(Unit)
            val lastActive = snap.getString("lastActiveDate").orEmpty()
            val currentStreak = snap.getLong("streakDays") ?: 1L
            val streakFreezes = snap.getLong("streakFreezes") ?: 0L
            val diffDays = if (lastActive.isNotEmpty()) DateHelper.daysBetweenIso(lastActive, today) else 0
            var freezesUsed = 0L
            val nextStreak = when {
                lastActive.isEmpty() || diffDays == 0 -> currentStreak.coerceAtLeast(1L)
                diffDays == 1 -> currentStreak + 1L
                diffDays > 1 && streakFreezes > 0L -> {
                    freezesUsed = 1L
                    currentStreak + 1L // Protected by Streak Freeze!
                }
                else -> 1L // Reset if missed without a freeze
            }
            val updateMap = mutableMapOf<String, Any>(
                "xpPoints" to FieldValue.increment(xpDelta.coerceAtLeast(0L)),
                "streakDays" to nextStreak,
                "lastActiveDate" to today,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (freezesUsed > 0L) {
                updateMap["streakFreezes"] = (streakFreezes - freezesUsed).coerceAtLeast(0L)
            }
            userDoc(uid).update(updateMap).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addStreakFreeze(count: Long = 1L): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            userDoc(uid).update(
                mapOf(
                    "streakFreezes" to FieldValue.increment(count),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordTaskCompletion(xpReward: Long): Result<Pair<Long, Boolean>?> {
        var path = "users"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val today = DateHelper.todayIso()
            val snap = userDoc(uid).get().await()
            if (!snap.exists()) return Result.success(null)
            val lastActive = snap.getString("lastActiveDate").orEmpty()
            val currentTasks = if (lastActive == today) (snap.getLong("tasksCompletedToday") ?: 0L) else 0L
            val nextTasks = currentTasks + 1L

            awardXp(xpReward)

            if (nextTasks >= 5L) {
                userDoc(uid).update(
                    mapOf(
                        "tasksCompletedToday" to 0L,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                val energyRes = sendCrystalEnergyDay()
                Result.success(energyRes.getOrNull())
            } else {
                userDoc(uid).update(
                    mapOf(
                        "tasksCompletedToday" to nextTasks,
                        "lastActiveDate" to today,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
                Result.success(null)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateStreakGoal(goalDays: Long): Result<Unit> {
        var path = "users"
        return try {
            val uid = requireUserId()
            val boundedGoal = goalDays.coerceIn(3L, 100000L)
            path = "users/$uid"
            userDoc(uid).update(
                mapOf(
                    "streakGoalDays" to boundedGoal,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun sendCrystalEnergyDay(): Result<Pair<Long, Boolean>> {
        var path = "users"
        return try {
            val uid = requireUserId()
            path = "users/$uid"
            val today = DateHelper.todayIso()
            val snap = userDoc(uid).get().await()
            val currentStreak = snap.getLong("streakDays") ?: 1L
            val goalDays = (snap.getLong("streakGoalDays") ?: 7L).coerceIn(3L, 100000L)
            val nextStreak = currentStreak + 1L // Infinitely increases with days played
            val completedNow = currentStreak < goalDays && nextStreak >= goalDays
            val xpBonus = if (completedNow) 75L else 25L

            val nextGoalDays = if (completedNow) {
                com.example.model.StreakMilestones.nextMilestone(nextStreak)
            } else {
                goalDays
            }

            userDoc(uid).update(
                mapOf(
                    "streakDays" to nextStreak,
                    "streakGoalDays" to nextGoalDays,
                    "xpPoints" to FieldValue.increment(xpBonus),
                    "lastActiveDate" to today,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(nextStreak to completedNow)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun addRoutineBlock(
        title: String,
        timeSlot: String,
        durationMinutes: Long,
        category: RoutineCategory,
        linkedTopic: String
    ): Result<Unit> {
        var path = "users/routineBlocks"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(100)
            require(cleanTitle.isNotEmpty()) { "Routine title cannot be empty." }
            val cleanTime = timeSlot.trim()
            require(DateHelper.isValidTimeSlot(cleanTime)) { "Use HH:mm 24h time format (e.g. 07:30)." }
            val boundedDuration = durationMinutes.coerceIn(5L, 480L)
            val cleanTopic = linkedTopic.trim().take(100)
            val docRef = userDoc(uid).collection("routineBlocks").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "title" to cleanTitle,
                    "timeSlot" to cleanTime,
                    "durationMinutes" to boundedDuration,
                    "category" to category.name,
                    "linkedTopic" to cleanTopic,
                    "lastCompletedDate" to "",
                    "sortOrder" to DateHelper.timeSlotMinutes(cleanTime).toLong(),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleRoutineCompletedToday(block: RoutineBlock, dateIso: String): Result<Unit> {
        var path = "users/routineBlocks"
        return try {
            val uid = requireUserId()
            require(block.id.isNotBlank()) { "Routine ID is required." }
            val docRef = userDoc(uid).collection("routineBlocks").document(block.id)
            path = docRef.path
            val alreadyDone = block.lastCompletedDate == dateIso
            val nextDate = if (alreadyDone) "" else dateIso.take(16)
            docRef.update(
                mapOf(
                    "lastCompletedDate" to nextDate,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (!alreadyDone) {
                recordTaskCompletion(15L)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteRoutineBlock(blockId: String): Result<Unit> {
        var path = "users/routineBlocks"
        return try {
            val uid = requireUserId()
            require(blockId.isNotBlank()) { "Routine ID is required." }
            val docRef = userDoc(uid).collection("routineBlocks").document(blockId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun addCalendarEvent(
        title: String,
        dateIso: String,
        timeSlot: String,
        durationMinutes: Long,
        eventType: CalendarEventType,
        notes: String
    ): Result<Unit> {
        var path = "users/calendarEvents"
        return try {
            val uid = requireUserId()
            val cleanTitle = title.trim().take(120)
            require(cleanTitle.isNotEmpty()) { "Event title cannot be empty." }
            require(dateIso.matches(Regex("^\\d{4}-\\d{2}-\\d{2}$"))) { "Invalid date format." }
            val cleanTime = timeSlot.trim()
            require(DateHelper.isValidTimeSlot(cleanTime)) { "Use HH:mm 24h time format (e.g. 18:30)." }
            val boundedDuration = durationMinutes.coerceIn(5L, 720L)
            val cleanNotes = notes.trim().take(300)
            val docRef = userDoc(uid).collection("calendarEvents").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "title" to cleanTitle,
                    "dateIso" to dateIso,
                    "timeSlot" to cleanTime,
                    "durationMinutes" to boundedDuration,
                    "eventType" to eventType.name,
                    "notes" to cleanNotes,
                    "completed" to false,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun toggleCalendarEventCompleted(event: CalendarEvent): Result<Unit> {
        var path = "users/calendarEvents"
        return try {
            val uid = requireUserId()
            require(event.id.isNotBlank()) { "Event ID is required." }
            val docRef = userDoc(uid).collection("calendarEvents").document(event.id)
            path = docRef.path
            val nextCompleted = !event.completed
            docRef.update(
                mapOf(
                    "completed" to nextCompleted,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            if (nextCompleted) {
                recordTaskCompletion(20L)
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteCalendarEvent(eventId: String): Result<Unit> {
        var path = "users/calendarEvents"
        return try {
            val uid = requireUserId()
            require(eventId.isNotBlank()) { "Event ID is required." }
            val docRef = userDoc(uid).collection("calendarEvents").document(eventId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun addVocabCards(language: String, drafts: List<GeneratedVocabDraft>): Result<Unit> {
        var path = "users/vocabCards"
        return try {
            val uid = requireUserId()
            val cleanLang = language.trim().take(40).ifEmpty { "Spanish" }
            val batch = db.batch()
            drafts.forEach { draft ->
                val cleanTerm = draft.term.trim().take(120)
                val cleanTranslation = draft.translation.trim().take(160)
                if (cleanTerm.isNotEmpty() && cleanTranslation.isNotEmpty()) {
                    val docRef = userDoc(uid).collection("vocabCards").document()
                    path = docRef.path
                    batch.set(
                        docRef,
                        mapOf(
                            "userId" to uid,
                            "language" to cleanLang,
                            "term" to cleanTerm,
                            "phonetic" to draft.phonetic.trim().take(120),
                            "translation" to cleanTranslation,
                            "exampleSentence" to draft.exampleSentence.trim().take(280),
                            "exampleTranslation" to draft.exampleTranslation.trim().take(280),
                            "contextTag" to draft.contextTag.trim().take(60),
                            "masteryLevel" to 0L,
                            "reviewCount" to 0L,
                            "lastReviewedDate" to "",
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        )
                    )
                }
            }
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun reviewVocabCard(card: VocabCard, masteryDelta: Int): Result<Unit> {
        var path = "users/vocabCards"
        return try {
            val uid = requireUserId()
            require(card.id.isNotBlank()) { "Card ID is required." }
            val docRef = userDoc(uid).collection("vocabCards").document(card.id)
            path = docRef.path
            val nextMastery = (card.masteryLevel + masteryDelta).coerceIn(0L, 5L)
            val nextReviewCount = (card.reviewCount + 1L).coerceAtMost(100000L)
            val today = DateHelper.todayIso()
            docRef.update(
                mapOf(
                    "masteryLevel" to nextMastery,
                    "reviewCount" to nextReviewCount,
                    "lastReviewedDate" to today,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            recordTaskCompletion(if (masteryDelta > 0) 15L else 5L)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun deleteVocabCard(cardId: String): Result<Unit> {
        var path = "users/vocabCards"
        return try {
            val uid = requireUserId()
            require(cardId.isNotBlank()) { "Card ID is required." }
            val docRef = userDoc(uid).collection("vocabCards").document(cardId)
            path = docRef.path
            docRef.delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }

    suspend fun saveNightStory(
        dateIso: String,
        language: String,
        title: String,
        storyText: String,
        translationText: String,
        usedWords: List<String>
    ): Result<Unit> {
        var path = "users/nightStories"
        return try {
            val uid = requireUserId()
            val docRef = userDoc(uid).collection("nightStories").document()
            path = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "dateIso" to dateIso.take(10),
                    "language" to language.trim().take(40),
                    "title" to title.trim().take(140),
                    "storyText" to storyText.trim().take(4000),
                    "translationText" to translationText.trim().take(4000),
                    "usedWords" to usedWords.take(20),
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            awardXp(30L)
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }
}
