package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.CalendarEvent
import com.example.model.CalendarEventType
import com.example.model.RoutineBlock
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.ui.components.AddEventDialog
import com.example.ui.components.GamifiedCalendarView
import com.example.ui.components.MidnightGlassCard
import com.example.ui.components.MonospaceTimeBadge
import com.example.ui.components.StreakGoalCrystalCard
import com.example.ui.motion.rememberLenisFlingBehavior
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.EmberRed
import com.example.ui.theme.MistWhite
import com.example.ui.theme.OnyxBlack
import com.example.ui.theme.PlatinumGrey
import com.example.ui.theme.SlateText
import com.example.ui.theme.SteelBorder
import com.example.util.DateHelper

private sealed interface AgendaEntry {
    val timeSlot: String
    val key: String

    data class EventEntry(val event: CalendarEvent) : AgendaEntry {
        override val timeSlot: String = event.timeSlot
        override val key: String = "ev_${event.id}"
    }

    data class RoutineEntry(val block: RoutineBlock) : AgendaEntry {
        override val timeSlot: String = block.timeSlot
        override val key: String = "rt_${block.id}"
    }
}

@Composable
fun CalendarScreen(
    monthYear: Pair<Int, Int>,
    selectedDateIso: String,
    profileState: UiState<UserProfile?>,
    eventsState: UiState<List<CalendarEvent>>,
    routinesState: UiState<List<RoutineBlock>>,
    isSchedulingAi: Boolean,
    crystalPulseNonce: Int,
    streakExplosionNonce: Int,
    onShiftMonth: (Int) -> Unit,
    onSelectDate: (String) -> Unit,
    onAddEvent: (String, String, String, Long, CalendarEventType, String) -> Unit,
    onToggleEvent: (CalendarEvent) -> Unit,
    onDeleteEvent: (String) -> Unit,
    onToggleRoutine: (RoutineBlock) -> Unit,
    onSmartScheduleAi: () -> Unit,
    onSendCrystalEnergy: () -> Unit,
    onSelectStreakGoal: (Long) -> Unit,
    onReplayCrystalExplosion: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showAddEventDialog by remember { mutableStateOf(false) }

    val profile = (profileState as? UiState.Success)?.data ?: UserProfile()
    val allEvents = (eventsState as? UiState.Success)?.data.orEmpty()
    val routines = (routinesState as? UiState.Success)?.data.orEmpty()

    val selectedDayAgenda = remember(allEvents, routines, selectedDateIso) {
        val dayEvents = allEvents.filter { it.dateIso == selectedDateIso }.map { AgendaEntry.EventEntry(it) }
        val dayRoutines = routines.map { AgendaEntry.RoutineEntry(it) }
        (dayEvents + dayRoutines).sortedBy { DateHelper.timeSlotMinutes(it.timeSlot) }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        flingBehavior = rememberLenisFlingBehavior(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Gamified Calendar Component highlighting streaks, completed routines, & milestones
        item {
            GamifiedCalendarView(
                monthYear = monthYear,
                selectedDateIso = selectedDateIso,
                profile = profile,
                events = allEvents,
                routines = routines,
                onShiftMonth = onShiftMonth,
                onSelectDate = onSelectDate,
                onAddMilestoneClick = { showAddEventDialog = true }
            )
        }

        // Streak Goal Crystal Energy & Explosion Chamber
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

        // Action Bar: Selected Day + Add Event + Gemini Smart Slot
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "AGENDA · ${DateHelper.formatReadableDay(selectedDateIso).uppercase()}",
                    style = MaterialTheme.typography.labelMedium,
                    color = CrimsonRed
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { showAddEventDialog = true },
                        border = BorderStroke(1.dp, SteelBorder),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f).height(48.dp).testTag("add_event_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = CrimsonRed, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add Event", color = MistWhite)
                    }

                    Button(
                        onClick = onSmartScheduleAi,
                        enabled = !isSchedulingAi,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = CrimsonRed,
                            contentColor = MistWhite
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1.25f).height(48.dp).testTag("gemini_smart_slot_button")
                    ) {
                        if (isSchedulingAi) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MistWhite
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Finding slot…")
                        } else {
                            Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Smart Study Slot", fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        // Scrollable Agenda
        if (selectedDayAgenda.isEmpty()) {
            item {
                MidnightGlassCard {
                    Text(
                        text = "No events or routines scheduled for this day yet.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = SlateText,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(selectedDayAgenda, key = { it.key }) { entry ->
                when (entry) {
                    is AgendaEntry.EventEntry -> {
                        val ev = entry.event
                        val accent = when (CalendarEventType.fromRaw(ev.eventType)) {
                            CalendarEventType.MILESTONE -> CrimsonRed
                            CalendarEventType.LANGUAGE -> EmberRed
                            else -> PlatinumGrey
                        }
                        MidnightGlassCard(
                            borderColor = if (ev.completed) PlatinumGrey.copy(alpha = 0.45f) else SteelBorder,
                            onClick = { onToggleEvent(ev) }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = if (ev.completed) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                    contentDescription = if (ev.completed) "Completed" else "Mark event completed",
                                    tint = if (ev.completed) PlatinumGrey else accent,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        MonospaceTimeBadge(
                                            timeText = "${ev.timeSlot} · ${ev.durationMinutes}m",
                                            accent = if (ev.completed) PlatinumGrey else accent
                                        )
                                        Surface(
                                            color = OnyxBlack,
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = CalendarEventType.fromRaw(ev.eventType).label,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = SlateText,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = ev.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        textDecoration = if (ev.completed) TextDecoration.LineThrough else TextDecoration.None,
                                        color = MistWhite,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (ev.notes.isNotBlank()) {
                                        Text(
                                            text = ev.notes,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = SlateText,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                IconButton(
                                    onClick = { onDeleteEvent(ev.id) },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.DeleteOutline,
                                        contentDescription = "Delete event",
                                        tint = SlateText
                                    )
                                }
                            }
                        }
                    }
                    is AgendaEntry.RoutineEntry -> {
                        val block = entry.block
                        val isDone = block.lastCompletedDate == selectedDateIso
                        MidnightGlassCard(
                            borderColor = if (isDone) PlatinumGrey.copy(alpha = 0.4f) else SteelBorder,
                            onClick = { onToggleRoutine(block) }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = if (isDone) Icons.Default.CheckCircle else Icons.Default.RadioButtonUnchecked,
                                    contentDescription = "Toggle routine completion",
                                    tint = if (isDone) PlatinumGrey else CrimsonRed,
                                    modifier = Modifier.size(22.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        MonospaceTimeBadge(
                                            timeText = "${block.timeSlot} · ${block.durationMinutes}m",
                                            accent = if (isDone) PlatinumGrey else CrimsonRed
                                        )
                                        Text(
                                            text = "DAILY ROUTINE",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = SlateText
                                        )
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = block.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None,
                                        color = MistWhite
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddEventDialog) {
        AddEventDialog(
            selectedDateIso = selectedDateIso,
            onDismiss = { showAddEventDialog = false },
            onConfirm = { title, timeSlot, duration, type, notes ->
                onAddEvent(title, selectedDateIso, timeSlot, duration, type, notes)
            }
        )
    }
}
