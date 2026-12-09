package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.example.model.CalendarEvent
import com.example.model.CalendarEventType
import com.example.model.FocusCardItem
import com.example.model.RoutineBlock
import com.example.model.RoutineCategory
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.VocabCard
import com.example.ui.components.AddRoutineDialog
import com.example.ui.components.MidnightGlassCard
import com.example.ui.components.MonospaceTimeBadge
import com.example.ui.components.StreakFlameCanvasIcon
import com.example.ui.components.StreakGoalCrystalCard
import com.example.ui.motion.LenisTransitions
import com.example.ui.motion.lenisEntrance
import com.example.ui.motion.rememberLenisDampedFloat
import com.example.ui.motion.rememberLenisFlingBehavior
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricCyanContainer
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldMint
import com.example.ui.theme.MidnightBorder
import com.example.ui.theme.MidnightGlass
import com.example.ui.theme.MidnightGlassHigh
import com.example.ui.theme.MidnightObsidian
import com.example.ui.theme.MistWhite
import com.example.ui.theme.PlatinumGrey
import com.example.ui.theme.WarmAmber
import com.example.ui.theme.WarmAmberContainer
import com.example.util.DateHelper
import kotlin.math.roundToInt

@Composable
fun FocusHomeScreen(
    profileState: UiState<UserProfile?>,
    routinesState: UiState<List<RoutineBlock>>,
    eventsState: UiState<List<CalendarEvent>>,
    focusStack: List<FocusCardItem>,
    selectedDateIso: String,
    isDrawerOpen: Boolean,
    isGeneratingVocab: Boolean,
    crystalPulseNonce: Int,
    streakExplosionNonce: Int,
    onToggleDrawer: () -> Unit,
    onSelectDate: (String) -> Unit,
    onOpenFullCalendar: () -> Unit,
    onOpenLanguageSettings: () -> Unit,
    onOpenProfile: () -> Unit,
    onCompleteRoutine: (RoutineBlock) -> Unit,
    onCompleteEvent: (CalendarEvent) -> Unit,
    onReviewVocab: (VocabCard, Int) -> Unit,
    onSkipFocus: (String) -> Unit,
    onDrillTopicWithAi: (String) -> Unit,
    onAddRoutine: (String, String, Long, RoutineCategory, String) -> Unit,
    onDeleteRoutine: (String) -> Unit,
    onSendCrystalEnergy: () -> Unit,
    onSelectStreakGoal: (Long) -> Unit,
    onReplayCrystalExplosion: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showAddRoutineDialog by remember { mutableStateOf(false) }

    val profile = (profileState as? UiState.Success)?.data ?: UserProfile()
    val routines = (routinesState as? UiState.Success)?.data.orEmpty()
    val events = (eventsState as? UiState.Success)?.data.orEmpty()
        .filter { it.dateIso == selectedDateIso }

    val completedCount = routines.count { it.lastCompletedDate == selectedDateIso } +
        events.count { it.completed }
    val totalCount = routines.size + events.size
    val rawProgress = if (totalCount > 0) completedCount.toFloat() / totalCount.toFloat() else 0f
    val smoothProgress by rememberLenisDampedFloat(targetValue = rawProgress, damping = 8f)

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        flingBehavior = rememberLenisFlingBehavior(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "KRYXSA",
                        style = MaterialTheme.typography.labelSmall,
                        color = ElectricCyan
                    )
                    Spacer(Modifier.height(2.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(onClick = onToggleDrawer)
                            .padding(vertical = 4.dp)
                            .testTag("toggle_date_drawer_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.CalendarToday,
                            contentDescription = "Toggle week strip",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = DateHelper.formatReadableDay(selectedDateIso),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = if (isDrawerOpen) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                            contentDescription = null,
                            tint = ElectricCyan
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (profile.streakFreezes > 0L) {
                        Surface(
                            color = ElectricCyan.copy(alpha = 0.16f),
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Shield,
                                    contentDescription = "Active Streak Freezes",
                                    tint = ElectricCyan,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = "${profile.streakFreezes}x",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ElectricCyan,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }

                    Surface(
                        color = WarmAmberContainer,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, WarmAmber.copy(alpha = 0.4f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            StreakFlameCanvasIcon(modifier = Modifier.size(16.dp))
                            Text(
                                text = "${profile.streakDays}d · ${profile.xpPoints}xp",
                                style = MaterialTheme.typography.labelMedium,
                                color = WarmAmber
                            )
                        }
                    }

                    Surface(
                        color = MidnightGlass,
                        shape = CircleShape,
                        border = BorderStroke(1.dp, MidnightBorder)
                    ) {
                        IconButton(
                            onClick = onOpenProfile,
                            modifier = Modifier.size(44.dp).testTag("open_profile_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = "Profile and Sign out",
                                tint = ElectricCyan
                            )
                        }
                    }
                }
            }
        }

        // Language Pill + Collapsible Week Drawer
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = ElectricCyanContainer,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onOpenLanguageSettings)
                            .testTag("language_pill_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Translate,
                                contentDescription = null,
                                tint = ElectricCyan,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "${profile.targetLanguage} · ${profile.proficiencyLevel}",
                                style = MaterialTheme.typography.labelLarge,
                                color = ElectricCyan
                            )
                        }
                    }

                    Text(
                        text = "$completedCount / $totalCount done",
                        style = MaterialTheme.typography.labelMedium,
                        color = EmeraldMint
                    )
                }

                LinearProgressIndicator(
                    progress = { smoothProgress },
                    color = ElectricCyan,
                    trackColor = MidnightGlass,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(4.dp))
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Streak progress: ${profile.tasksCompletedToday}/5 tasks for next day",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "Goal: ${profile.streakGoalDays}d",
                        style = MaterialTheme.typography.labelSmall,
                        color = WarmAmber
                    )
                }

                AnimatedVisibility(
                    visible = isDrawerOpen,
                    enter = LenisTransitions.panelEnter(),
                    exit = LenisTransitions.panelExit()
                ) {
                    MidnightGlassCard(containerColor = MidnightObsidian) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "QUICK WEEK SWITCHER",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                TextButton(onClick = onOpenFullCalendar) {
                                    Text("Full Month", color = ElectricCyan)
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                DateHelper.weekStripDays(selectedDateIso).forEach { (iso, label) ->
                                    val isSelected = iso == selectedDateIso
                                    Surface(
                                        color = if (isSelected) ElectricCyanContainer else Color.Transparent,
                                        shape = RoundedCornerShape(12.dp),
                                        border = if (isSelected) BorderStroke(1.dp, ElectricCyan) else null,
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable { onSelectDate(iso) }
                                    ) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isSelected) ElectricCyan else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Interactive Streak Goal Crystal (Red Energy Conduits -> Lightning -> Fire Explosion)
        item {
            StreakGoalCrystalCard(
                streakDays = profile.streakDays,
                streakGoalDays = profile.streakGoalDays,
                crystalPulseNonce = crystalPulseNonce,
                explosionNonce = streakExplosionNonce,
                onSendEnergy = onSendCrystalEnergy,
                onSelectGoal = onSelectStreakGoal,
                onReplayExplosion = onReplayCrystalExplosion,
                streakFreezes = profile.streakFreezes
            )
        }

        // Swipeable Focus Stack ("What's Next Right Now")
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "WHAT'S NEXT RIGHT NOW",
                        style = MaterialTheme.typography.labelMedium,
                        color = WarmAmber
                    )
                    Text(
                        text = "Swipe card or tap",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (focusStack.isEmpty()) {
                    MidnightGlassCard(
                        borderColor = EmeraldMint.copy(alpha = 0.45f),
                        containerColor = EmeraldContainer.copy(alpha = 0.4f)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                imageVector = Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = EmeraldMint,
                                modifier = Modifier.size(34.dp)
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "All caught up for ${DateHelper.formatReadableDay(selectedDateIso)}!",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Wind down with a Night Story or add a new routine block below.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    SwipeableFocusDeck(
                        stack = focusStack,
                        isGeneratingVocab = isGeneratingVocab,
                        onCompleteRoutine = onCompleteRoutine,
                        onCompleteEvent = onCompleteEvent,
                        onReviewVocab = onReviewVocab,
                        onSkipFocus = onSkipFocus,
                        onDrillTopicWithAi = onDrillTopicWithAi
                    )
                }
            }
        }

        // Routine Blocks Section Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "DAILY ROUTINE FLOW",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(
                    onClick = { showAddRoutineDialog = true },
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.5f)),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("add_routine_button")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Routine", color = ElectricCyan)
                }
            }
        }

        when (routinesState) {
            is UiState.Loading -> {
                item {
                    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = ElectricCyan)
                    }
                }
            }
            is UiState.Error -> {
                item {
                    MidnightGlassCard(borderColor = CoralAlert.copy(alpha = 0.5f)) {
                        Text(
                            text = routinesState.message,
                            color = CoralAlert,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }
            is UiState.Success -> {
                if (routines.isEmpty()) {
                    item {
                        MidnightGlassCard {
                            Text(
                                text = "No routine blocks yet. Tap + Routine to craft your daily cadence.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                } else {
                    items(routines, key = { it.id }) { block ->
                        val isDone = block.lastCompletedDate == selectedDateIso
                        RoutineListRow(
                            block = block,
                            isDone = isDone,
                            onToggle = { onCompleteRoutine(block) },
                            onDelete = { onDeleteRoutine(block.id) }
                        )
                    }
                }
            }
        }
    }

    if (showAddRoutineDialog) {
        AddRoutineDialog(
            onDismiss = { showAddRoutineDialog = false },
            onConfirm = onAddRoutine
        )
    }
}

@Composable
private fun SwipeableFocusDeck(
    stack: List<FocusCardItem>,
    isGeneratingVocab: Boolean,
    onCompleteRoutine: (RoutineBlock) -> Unit,
    onCompleteEvent: (CalendarEvent) -> Unit,
    onReviewVocab: (VocabCard, Int) -> Unit,
    onSkipFocus: (String) -> Unit,
    onDrillTopicWithAi: (String) -> Unit
) {
    val topItem = stack.first()
    val nextItem = stack.getOrNull(1)
    var dragX by remember(topItem.stableKey) { mutableFloatStateOf(0f) }
    val animatedX by rememberLenisDampedFloat(
        targetValue = dragX,
        damping = 14f,
        snapThreshold = 0.25f
    )

    val triggerComplete = {
        when (topItem) {
            is FocusCardItem.RoutineFocus -> onCompleteRoutine(topItem.block)
            is FocusCardItem.EventFocus -> onCompleteEvent(topItem.event)
            is FocusCardItem.VocabFocus -> onReviewVocab(topItem.card, 1)
        }
    }

    Box(modifier = Modifier.fillMaxWidth()) {
        if (nextItem != null) {
            MidnightGlassCard(
                containerColor = MidnightGlass.copy(alpha = 0.45f),
                borderColor = MidnightBorder.copy(alpha = 0.5f),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp)
                    .offset(y = 10.dp)
                    .height(172.dp)
            ) {
                Box(Modifier.fillMaxSize())
            }
        }

        val accent = when (topItem) {
            is FocusCardItem.RoutineFocus -> ElectricCyan
            is FocusCardItem.EventFocus -> WarmAmber
            is FocusCardItem.VocabFocus -> EmeraldMint
        }

        MidnightGlassCard(
            borderColor = accent.copy(alpha = 0.55f),
            containerColor = MidnightGlassHigh,
            modifier = Modifier
                .fillMaxWidth()
                .offset { IntOffset(animatedX.roundToInt(), 0) }
                .graphicsLayer { rotationZ = (animatedX / 45f).coerceIn(-10f, 10f) }
                .pointerInput(topItem.stableKey) {
                    detectHorizontalDragGestures(
                        onDragEnd = {
                            when {
                                dragX > 150f -> {
                                    dragX = 0f
                                    triggerComplete()
                                }
                                dragX < -150f -> {
                                    dragX = 0f
                                    onSkipFocus(topItem.stableKey)
                                }
                                else -> dragX = 0f
                            }
                        },
                        onDragCancel = { dragX = 0f },
                        onHorizontalDrag = { _, dragAmount ->
                            dragX += dragAmount
                        }
                    )
                }
                .testTag("focus_stack_top_card")
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    MonospaceTimeBadge(
                        timeText = when (topItem) {
                            is FocusCardItem.RoutineFocus ->
                                "${topItem.block.timeSlot} · ${topItem.block.durationMinutes}m"
                            is FocusCardItem.EventFocus ->
                                "${topItem.event.timeSlot} · ${topItem.event.durationMinutes}m"
                            is FocusCardItem.VocabFocus -> "FLASHCARD REVIEW"
                        },
                        accent = accent
                    )
                    Text(
                        text = "${stack.size} in queue",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                when (topItem) {
                    is FocusCardItem.RoutineFocus -> {
                        Text(
                            text = topItem.block.title,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = buildString {
                                append(RoutineCategory.fromRaw(topItem.block.category).label)
                                if (topItem.block.linkedTopic.isNotBlank()) {
                                    append(" · AI Topic: ${topItem.block.linkedTopic}")
                                }
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    is FocusCardItem.EventFocus -> {
                        Text(
                            text = topItem.event.title,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = topItem.event.notes.ifBlank {
                                CalendarEventType.fromRaw(topItem.event.eventType).label
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    is FocusCardItem.VocabFocus -> {
                        Text(
                            text = topItem.card.term,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "${topItem.card.translation}  (${topItem.card.phonetic})",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ElectricCyan
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = triggerComplete,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = accent,
                            contentColor = if (accent == PlatinumGrey) MidnightObsidian else MistWhite
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f).testTag("focus_complete_button")
                    ) {
                        Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (topItem is FocusCardItem.VocabFocus) "Got it" else "Complete",
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    if (topItem !is FocusCardItem.VocabFocus) {
                        val topic = when (topItem) {
                            is FocusCardItem.RoutineFocus ->
                                topItem.block.linkedTopic.ifBlank { topItem.block.title }
                            is FocusCardItem.EventFocus -> topItem.event.title
                            is FocusCardItem.VocabFocus -> ""
                        }
                        OutlinedButton(
                            onClick = { onDrillTopicWithAi(topic) },
                            enabled = !isGeneratingVocab,
                            border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("focus_ai_drill_button")
                        ) {
                            if (isGeneratingVocab) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = ElectricCyan
                                )
                            } else {
                                Icon(
                                    Icons.Default.AutoAwesome,
                                    contentDescription = "Generate smart flashcards for this block",
                                    tint = ElectricCyan,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text("AI Drill", color = ElectricCyan)
                            }
                        }
                    }

                    IconButton(
                        onClick = { onSkipFocus(topItem.stableKey) },
                        modifier = Modifier
                            .size(48.dp)
                            .background(MidnightObsidian, RoundedCornerShape(12.dp))
                            .testTag("focus_skip_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.SkipNext,
                            contentDescription = "Skip to next card",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RoutineListRow(
    block: RoutineBlock,
    isDone: Boolean,
    onToggle: () -> Unit,
    onDelete: () -> Unit
) {
    MidnightGlassCard(
        containerColor = if (isDone) MidnightObsidian.copy(alpha = 0.85f) else MidnightGlass,
        borderColor = if (isDone) EmeraldMint.copy(alpha = 0.35f) else MidnightBorder,
        onClick = onToggle,
        modifier = Modifier
            .fillMaxWidth()
            .alpha(if (isDone) 0.72f else 1f)
            .testTag("routine_row_${block.id}")
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(
                imageVector = if (isDone) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                contentDescription = if (isDone) "Completed" else "Mark completed",
                tint = if (isDone) EmeraldMint else ElectricCyan,
                modifier = Modifier.size(24.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = block.title,
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MonospaceTimeBadge(
                        timeText = "${block.timeSlot} · ${block.durationMinutes}m",
                        accent = if (isDone) EmeraldMint else ElectricCyan
                    )
                    if (block.linkedTopic.isNotBlank()) {
                        Text(
                            text = block.linkedTopic,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.size(48.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.DeleteOutline,
                    contentDescription = "Delete routine block",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
