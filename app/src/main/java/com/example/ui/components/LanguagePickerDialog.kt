package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddCircleOutline
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.ProficiencyLevel
import com.example.model.UserProfile
import com.example.model.WorldLanguageOption
import com.example.model.WorldLanguages
import com.example.ui.motion.rememberLenisFlingBehavior
import com.example.ui.theme.CharcoalCard
import com.example.ui.theme.CrimsonContainer
import com.example.ui.theme.CrimsonRed
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.MidnightSlate
import com.example.ui.theme.MistWhite
import com.example.ui.theme.OnyxBlack
import com.example.ui.theme.SlateText
import com.example.ui.theme.SteelBorder

@Composable
fun LanguageSettingsDialog(
    profile: UserProfile,
    onDismiss: () -> Unit,
    onConfirm: (language: String, level: ProficiencyLevel, goalMinutes: Long) -> Unit
) {
    val allLanguages = remember { WorldLanguages.all }
    var selectedLanguage by remember { mutableStateOf(profile.targetLanguage) }
    var searchQuery by remember { mutableStateOf("") }
    var selectedLevel by remember { mutableStateOf(ProficiencyLevel.fromRaw(profile.proficiencyLevel)) }
    var goalMinutesStr by remember { mutableStateOf(profile.dailyGoalMinutes.toString()) }

    val filteredLanguages by remember(searchQuery, allLanguages) {
        derivedStateOf { WorldLanguages.search(searchQuery) }
    }

    val customCandidate = searchQuery.trim().take(40)
    val showCustomOption = customCandidate.length >= 2 &&
        filteredLanguages.none { it.englishName.equals(customCandidate, ignoreCase = true) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MidnightSlate,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(Icons.Default.Translate, contentDescription = null, tint = ElectricCyan)
                    Text("Target Language", style = MaterialTheme.typography.headlineSmall)
                }
                Surface(
                    color = CrimsonContainer,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, CrimsonRed.copy(alpha = 0.55f))
                ) {
                    Text(
                        text = "${allLanguages.size} Languages",
                        style = MaterialTheme.typography.labelSmall,
                        color = MistWhite,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Active selection summary
                Text(
                    text = "Active: $selectedLanguage",
                    style = MaterialTheme.typography.labelLarge,
                    color = CrimsonRed,
                    fontWeight = FontWeight.SemiBold
                )

                // Search bar across all 185+ world languages
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search all languages (Hindi, Arabic, Japanese…)") },
                    leadingIcon = {
                        Icon(Icons.Default.Search, contentDescription = null, tint = SlateText)
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(
                                onClick = { searchQuery = "" },
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Clear language search",
                                    tint = SlateText
                                )
                            }
                        }
                    },
                    singleLine = true,
                    colors = midnightFieldColors(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("language_search_input")
                )

                // Scrollable Lenis catalog of all languages
                Surface(
                    color = OnyxBlack,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, SteelBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 160.dp, max = 210.dp)
                ) {
                    LazyColumn(
                        flingBehavior = rememberLenisFlingBehavior(),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(8.dp)
                            .testTag("language_catalog_list")
                    ) {
                        if (showCustomOption) {
                            item(key = "custom_language_option") {
                                Surface(
                                    color = CharcoalCard,
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, CrimsonRed.copy(alpha = 0.65f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(min = 48.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .clickable {
                                            selectedLanguage = customCandidate
                                            searchQuery = ""
                                        }
                                        .testTag("language_custom_option")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.AddCircleOutline,
                                            contentDescription = null,
                                            tint = CrimsonRed,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = "Use custom: \"$customCandidate\"",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MistWhite,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }

                        items(
                            items = filteredLanguages,
                            key = { it.code + "_" + it.englishName }
                        ) { option ->
                            LanguageCatalogRow(
                                option = option,
                                selected = selectedLanguage.equals(option.englishName, ignoreCase = true),
                                onClick = { selectedLanguage = option.englishName }
                            )
                        }
                    }
                }

                // Proficiency Tier
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ProficiencyLevel.entries.forEach { lvl ->
                        FilterChip(
                            selected = selectedLevel == lvl,
                            onClick = { selectedLevel = lvl },
                            label = { Text(lvl.label) },
                            colors = midnightChipColors()
                        )
                    }
                }

                // Daily goal minutes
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
                    val cleanLang = selectedLanguage.trim().take(40)
                        .let { if (it.length >= 2) it else "Spanish" }
                    val goalMins = (goalMinutesStr.toLongOrNull() ?: profile.dailyGoalMinutes).coerceIn(5L, 180L)
                    onConfirm(cleanLang, selectedLevel, goalMins)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = CrimsonRed,
                    contentColor = MistWhite
                ),
                modifier = Modifier.testTag("save_language_button")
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
private fun LanguageCatalogRow(
    option: WorldLanguageOption,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        color = if (selected) CrimsonContainer else CharcoalCard,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (selected) CrimsonRed else SteelBorder.copy(alpha = 0.6f)),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .testTag("language_option_${option.code.lowercase()}")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    color = OnyxBlack,
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, SteelBorder)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                    ) {
                        Text(
                            text = option.code.take(5),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) CrimsonRed else SlateText,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = option.englishName,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MistWhite,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (option.nativeName.isNotEmpty()) {
                        Text(
                            text = option.nativeName,
                            style = MaterialTheme.typography.labelSmall,
                            color = SlateText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            if (selected) {
                Spacer(Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = "Selected language",
                    tint = CrimsonRed,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}
