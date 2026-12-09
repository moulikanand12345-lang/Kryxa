package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.model.CalendarEventType
import com.example.model.ProficiencyLevel
import com.example.model.RoutineCategory
import com.example.model.UserProfile
import com.example.ui.theme.CoralAlert
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricCyanContainer
import com.example.ui.theme.MidnightBorder
import com.example.ui.theme.MidnightGlass
import com.example.ui.theme.MidnightSlate
import com.example.ui.theme.WarmAmber
import com.example.ui.theme.WarmAmberContainer
import com.example.util.DateHelper

@Composable
fun MidnightGlassCard(
    modifier: Modifier = Modifier,
    borderColor: Color = MidnightBorder,
    containerColor: Color = MidnightGlass,
    onClick: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    Surface(
        color = containerColor,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, borderColor),
        modifier = if (onClick != null) {
            modifier.clickable(onClick = onClick)
        } else {
            modifier
        }
    ) {
        content()
    }
}

@Composable
fun MonospaceTimeBadge(
    timeText: String,
    accent: Color = ElectricCyan,
    modifier: Modifier = Modifier
) {
    Surface(
        color = accent.copy(alpha = 0.14f),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
        modifier = modifier
    ) {
        Text(
            text = timeText,
            style = MaterialTheme.typography.labelMedium,
            color = accent,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
fun StatusBanner(
    message: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = ElectricCyanContainer,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onDismiss) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Dismiss notification",
                    tint = ElectricCyan
                )
            }
        }
    }
}

@Composable
fun AddRoutineDialog(
    onDismiss: () -> Unit,
    onConfirm: (title: String, timeSlot: String, duration: Long, category: RoutineCategory, topic: String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var timeSlot by remember { mutableStateOf("08:00") }
    var durationStr by remember { mutableStateOf("20") }
    var category by remember { mutableStateOf(RoutineCategory.LANGUAGE) }
    var topic by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MidnightSlate,
        title = {
            Text("New Routine Block", style = MaterialTheme.typography.headlineSmall)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; validationError = null },
                    label = { Text("Block title") },
                    placeholder = { Text("e.g. Morning Espresso & Phrases") },
                    singleLine = true,
                    colors = midnightFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("routine_title_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = timeSlot,
                        onValueChange = { timeSlot = it; validationError = null },
                        label = { Text("Time (HH:mm)") },
                        placeholder = { Text("07:30") },
                        singleLine = true,
                        colors = midnightFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = durationStr,
                        onValueChange = { durationStr = it.filter { c -> c.isDigit() } },
                        label = { Text("Minutes") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = midnightFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = topic,
                    onValueChange = { topic = it },
                    label = { Text("Language tie-in topic") },
                    placeholder = { Text("e.g. Cafe ordering") },
                    singleLine = true,
                    colors = midnightFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RoutineCategory.entries.forEach { item ->
                        FilterChip(
                            selected = category == item,
                            onClick = { category = item },
                            label = { Text(item.label) },
                            colors = midnightChipColors()
                        )
                    }
                }
                if (validationError != null) {
                    Text(
                        text = validationError.orEmpty(),
                        color = CoralAlert,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanTitle = title.trim()
                    val cleanTime = timeSlot.trim()
                    val mins = durationStr.toLongOrNull() ?: 15L
                    when {
                        cleanTitle.isEmpty() -> validationError = "Enter a routine title."
                        !DateHelper.isValidTimeSlot(cleanTime) ->
                            validationError = "Use 24h HH:mm format (e.g. 07:30)."
                        else -> {
                            onConfirm(cleanTitle, cleanTime, mins.coerceIn(5L, 480L), category, topic.trim())
                            onDismiss()
                        }
                    }
                },
                modifier = Modifier.testTag("save_routine_button")
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun AddEventDialog(
    selectedDateIso: String,
    onDismiss: () -> Unit,
    onConfirm: (title: String, timeSlot: String, duration: Long, type: CalendarEventType, notes: String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var timeSlot by remember { mutableStateOf("18:30") }
    var durationStr by remember { mutableStateOf("30") }
    var eventType by remember { mutableStateOf(CalendarEventType.EVENT) }
    var notes by remember { mutableStateOf("") }
    var validationError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MidnightSlate,
        title = {
            Column {
                Text("Schedule Event", style = MaterialTheme.typography.headlineSmall)
                Text(
                    text = DateHelper.formatReadableDay(selectedDateIso),
                    style = MaterialTheme.typography.labelMedium,
                    color = ElectricCyan
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; validationError = null },
                    label = { Text("Event title") },
                    placeholder = { Text("e.g. Language Exchange Call") },
                    singleLine = true,
                    colors = midnightFieldColors(),
                    modifier = Modifier.fillMaxWidth().testTag("event_title_input")
                )
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = timeSlot,
                        onValueChange = { timeSlot = it; validationError = null },
                        label = { Text("Time (HH:mm)") },
                        singleLine = true,
                        colors = midnightFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = durationStr,
                        onValueChange = { durationStr = it.filter { c -> c.isDigit() } },
                        label = { Text("Minutes") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = midnightFieldColors(),
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (optional)") },
                    singleLine = true,
                    colors = midnightFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    CalendarEventType.entries.forEach { item ->
                        FilterChip(
                            selected = eventType == item,
                            onClick = { eventType = item },
                            label = { Text(item.label) },
                            colors = midnightChipColors()
                        )
                    }
                }
                if (validationError != null) {
                    Text(
                        text = validationError.orEmpty(),
                        color = CoralAlert,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanTitle = title.trim()
                    val cleanTime = timeSlot.trim()
                    val mins = durationStr.toLongOrNull() ?: 30L
                    when {
                        cleanTitle.isEmpty() -> validationError = "Enter an event title."
                        !DateHelper.isValidTimeSlot(cleanTime) ->
                            validationError = "Use 24h HH:mm format (e.g. 18:30)."
                        else -> {
                            onConfirm(cleanTitle, cleanTime, mins.coerceIn(5L, 720L), eventType, notes.trim())
                            onDismiss()
                        }
                    }
                },
                modifier = Modifier.testTag("save_event_button")
            ) {
                Text("Schedule")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun LanguageSettingsDialog(
    profile: UserProfile,
    onDismiss: () -> Unit,
    onConfirm: (language: String, level: ProficiencyLevel, goalMinutes: Long) -> Unit
) {
    val presetLanguages = listOf("Spanish", "Japanese", "French", "German", "Korean", "Italian", "Portuguese")
    var selectedLanguage by remember { mutableStateOf(profile.targetLanguage) }
    var selectedLevel by remember { mutableStateOf(ProficiencyLevel.fromRaw(profile.proficiencyLevel)) }
    var goalMinutesStr by remember { mutableStateOf(profile.dailyGoalMinutes.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MidnightSlate,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Default.Translate, contentDescription = null, tint = ElectricCyan)
                Text("Target Language", style = MaterialTheme.typography.headlineSmall)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    presetLanguages.forEach { lang ->
                        FilterChip(
                            selected = selectedLanguage.equals(lang, ignoreCase = true),
                            onClick = { selectedLanguage = lang },
                            label = { Text(lang) },
                            colors = midnightChipColors()
                        )
                    }
                }
                OutlinedTextField(
                    value = selectedLanguage,
                    onValueChange = { selectedLanguage = it },
                    label = { Text("Or enter any language") },
                    singleLine = true,
                    colors = midnightFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ProficiencyLevel.entries.forEach { lvl ->
                        FilterChip(
                            selected = selectedLevel == lvl,
                            onClick = { selectedLevel = lvl },
                            label = { Text(lvl.label) },
                            colors = midnightChipColors()
                        )
                    }
                }
                OutlinedTextField(
                    value = goalMinutesStr,
                    onValueChange = { goalMinutesStr = it.filter { c -> c.isDigit() } },
                    label = { Text("Daily language goal (min)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = midnightFieldColors(),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val cleanLang = selectedLanguage.trim().ifEmpty { "Spanish" }
                    val goal = (goalMinutesStr.toLongOrNull() ?: 15L).coerceIn(5L, 180L)
                    onConfirm(cleanLang, selectedLevel, goal)
                    onDismiss()
                },
                modifier = Modifier.testTag("save_language_button")
            ) {
                Text("Apply")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun ProfileDialog(
    profile: UserProfile,
    userEmail: String?,
    onDismiss: () -> Unit,
    onEditLanguage: () -> Unit,
    onSignOut: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MidnightSlate,
        title = {
            Text(profile.displayName.ifBlank { "Kryxsa" }, style = MaterialTheme.typography.headlineSmall)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (!userEmail.isNullOrBlank()) {
                    Text(
                        text = userEmail,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Surface(
                        color = WarmAmberContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.LocalFireDepartment, contentDescription = null, tint = WarmAmber, modifier = Modifier.size(18.dp))
                            Text("${profile.streakDays}d streak", style = MaterialTheme.typography.labelMedium, color = WarmAmber)
                        }
                    }
                    Surface(
                        color = ElectricCyanContainer,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(
                            text = "${profile.xpPoints} XP",
                            style = MaterialTheme.typography.labelMedium,
                            color = ElectricCyan,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onEditLanguage()
                    },
                    border = BorderStroke(1.dp, MidnightBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Translate, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Studying ${profile.targetLanguage} (${profile.proficiencyLevel})")
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onDismiss()
                    onSignOut()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = CoralAlert.copy(alpha = 0.16f),
                    contentColor = CoralAlert
                ),
                modifier = Modifier.testTag("sign_out_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("Sign out")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
fun midnightFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = ElectricCyan,
    unfocusedBorderColor = MidnightBorder,
    focusedLabelColor = ElectricCyan,
    cursorColor = ElectricCyan
)

@Composable
fun midnightChipColors() = FilterChipDefaults.filterChipColors(
    selectedContainerColor = ElectricCyanContainer,
    selectedLabelColor = ElectricCyan,
    containerColor = MidnightGlass,
    labelColor = MaterialTheme.colorScheme.onSurfaceVariant
)
