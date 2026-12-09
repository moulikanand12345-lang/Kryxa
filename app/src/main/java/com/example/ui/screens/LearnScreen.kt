package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Book
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.NightsStay
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AiChatMessage
import com.example.model.NightStory
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.model.VocabCard
import com.example.ui.components.MidnightGlassCard
import com.example.ui.components.midnightChipColors
import com.example.ui.components.midnightFieldColors
import com.example.ui.motion.LenisTransitions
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
import com.example.ui.theme.MidnightVoid
import com.example.ui.theme.MistWhite
import com.example.ui.theme.WarmAmber
import com.example.ui.theme.WarmAmberContainer

private enum class LearnMode(val label: String) {
    FLASHCARDS("Flashcards"),
    STORY("Night Story"),
    TUTOR("AI Tutor")
}

@Composable
fun LearnScreen(
    profileState: UiState<UserProfile?>,
    vocabState: UiState<List<VocabCard>>,
    storiesState: UiState<List<NightStory>>,
    isGeneratingVocab: Boolean,
    isGeneratingStory: Boolean,
    tutorMessages: List<AiChatMessage>,
    streamingTutorText: String?,
    isTutorBusy: Boolean,
    onReviewCard: (VocabCard, Int) -> Unit,
    onDeleteCard: (String) -> Unit,
    onGenerateVocabPack: (String) -> Unit,
    onGenerateNightStory: () -> Unit,
    onSendTutorMessage: (String) -> Unit,
    onOpenLanguageSettings: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var mode by remember { mutableStateOf(LearnMode.FLASHCARDS) }
    val profile = (profileState as? UiState.Success)?.data ?: UserProfile()

    Column(modifier = modifier.fillMaxSize()) {
        // Active Language Selector Pill
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 18.dp, end = 18.dp, top = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = ElectricCyanContainer,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f)),
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(onClick = onOpenLanguageSettings)
                    .testTag("learn_language_pill")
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
            TextButton(
                onClick = onOpenLanguageSettings,
                modifier = Modifier.testTag("learn_change_language_button")
            ) {
                Text(
                    text = "All Languages",
                    style = MaterialTheme.typography.labelLarge,
                    color = ElectricCyan
                )
            }
        }

        // Sub-mode pill bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            LearnMode.entries.forEach { tab ->
                val selected = mode == tab
                Surface(
                    color = if (selected) ElectricCyanContainer else MidnightGlass,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, if (selected) ElectricCyan else MidnightBorder),
                    modifier = Modifier
                        .weight(1f)
                        .height(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .clickable { mode = tab }
                        .testTag("learn_tab_${tab.name.lowercase()}")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = tab.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = if (selected) ElectricCyan else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        AnimatedContent(
            targetState = mode,
            transitionSpec = { LenisTransitions.tabContentTransform() },
            label = "learn_mode_transition",
            modifier = Modifier.weight(1f)
        ) { activeMode ->
            when (activeMode) {
                LearnMode.FLASHCARDS -> FlashcardDeckPane(
                    profile = profile,
                    vocabState = vocabState,
                    isGeneratingVocab = isGeneratingVocab,
                    onReviewCard = onReviewCard,
                    onDeleteCard = onDeleteCard,
                    onGenerateVocabPack = onGenerateVocabPack
                )
                LearnMode.STORY -> NightStoryPane(
                    profile = profile,
                    storiesState = storiesState,
                    isGeneratingStory = isGeneratingStory,
                    onGenerateNightStory = onGenerateNightStory
                )
                LearnMode.TUTOR -> AiTutorPane(
                    profile = profile,
                    messages = tutorMessages,
                    streamingText = streamingTutorText,
                    isBusy = isTutorBusy,
                    onSendMessage = onSendTutorMessage
                )
            }
        }
    }
}

@Composable
private fun FlashcardDeckPane(
    profile: UserProfile,
    vocabState: UiState<List<VocabCard>>,
    isGeneratingVocab: Boolean,
    onReviewCard: (VocabCard, Int) -> Unit,
    onDeleteCard: (String) -> Unit,
    onGenerateVocabPack: (String) -> Unit
) {
    val allCards = (vocabState as? UiState.Success)?.data.orEmpty()
    val matchingCards = allCards.filter { it.language.equals(profile.targetLanguage, ignoreCase = true) }
    val deck = matchingCards.ifEmpty { allCards }

    var cardIndex by remember(deck.size) { mutableIntStateOf(0) }
    var isFlipped by remember(cardIndex, deck.size) { mutableStateOf(false) }
    var topicInput by remember { mutableStateOf("") }

    val safeIndex = if (deck.isEmpty()) 0 else cardIndex.coerceIn(0, deck.lastIndex)
    val currentCard = deck.getOrNull(safeIndex)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        flingBehavior = rememberLenisFlingBehavior(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Smart Pack Generator Card
        item {
            MidnightGlassCard(containerColor = MidnightObsidian) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = WarmAmber, modifier = Modifier.size(18.dp))
                        Text(
                            text = "Smart ${profile.targetLanguage} Pack",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("Morning Cafe", "Deep Work", "Night Walk", "Travel & Transit").forEach { preset ->
                            FilterChip(
                                selected = topicInput == preset,
                                onClick = { topicInput = preset },
                                label = { Text(preset) },
                                colors = midnightChipColors()
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = topicInput,
                            onValueChange = { topicInput = it },
                            placeholder = { Text("Theme (e.g. Ordering dinner)") },
                            singleLine = true,
                            colors = midnightFieldColors(),
                            modifier = Modifier.weight(1f).testTag("vocab_topic_input")
                        )
                        Button(
                            onClick = { onGenerateVocabPack(topicInput) },
                            enabled = !isGeneratingVocab,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ElectricCyan,
                                contentColor = MistWhite
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.height(52.dp).testTag("generate_vocab_pack_button")
                        ) {
                            if (isGeneratingVocab) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MistWhite
                                )
                            } else {
                                Text("+ 5 Cards", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }

        // Distraction-Free Flashcard
        item {
            if (currentCard == null) {
                MidnightGlassCard {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Default.Book, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(32.dp))
                        Spacer(Modifier.height(8.dp))
                        Text("Your deck is empty", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Tap + 5 Cards above to generate tailored ${profile.targetLanguage} flashcards.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "CARD ${safeIndex + 1} / ${deck.size}",
                            style = MaterialTheme.typography.labelMedium,
                            color = ElectricCyan
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            repeat(5) { pip ->
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (pip < currentCard.masteryLevel) EmeraldMint else MidnightBorder
                                        )
                                )
                            }
                        }
                    }

                    val flipRotation by rememberLenisDampedFloat(
                        targetValue = if (isFlipped) 180f else 0f,
                        damping = 11f,
                        snapThreshold = 0.25f
                    )
                    val showBackFace = flipRotation > 90f

                    MidnightGlassCard(
                        containerColor = MidnightGlassHigh,
                        borderColor = if (showBackFace) WarmAmber.copy(alpha = 0.55f) else ElectricCyan.copy(alpha = 0.55f),
                        onClick = { isFlipped = !isFlipped },
                        modifier = Modifier
                            .fillMaxWidth()
                            .graphicsLayer {
                                rotationY = flipRotation
                                cameraDistance = 14f * density
                            }
                            .testTag("flashcard_surface")
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .graphicsLayer {
                                    rotationY = if (showBackFace) 180f else 0f
                                }
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    color = MidnightObsidian,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = currentCard.contextTag.ifBlank { currentCard.language },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ElectricCyan,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                                Icon(
                                    imageVector = Icons.Default.Flip,
                                    contentDescription = "Flip flashcard",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            Spacer(Modifier.height(10.dp))

                            if (!showBackFace) {
                                Text(
                                    text = currentCard.term,
                                    style = MaterialTheme.typography.displaySmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center
                                )
                                if (currentCard.phonetic.isNotBlank()) {
                                    Text(
                                        text = "/ ${currentCard.phonetic} /",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = WarmAmber,
                                        textAlign = TextAlign.Center
                                    )
                                }
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "Tap card to reveal meaning",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                Text(
                                    text = currentCard.translation,
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = WarmAmber,
                                    textAlign = TextAlign.Center
                                )
                                if (currentCard.exampleSentence.isNotBlank()) {
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "\"${currentCard.exampleSentence}\"",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center
                                    )
                                    if (currentCard.exampleTranslation.isNotBlank()) {
                                        Text(
                                            text = currentCard.exampleTranslation,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }

                            Spacer(Modifier.height(6.dp))
                        }
                    }

                    // SRS Action Buttons
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                onReviewCard(currentCard, -1)
                                cardIndex = (safeIndex + 1) % deck.size
                            },
                            border = BorderStroke(1.dp, CoralAlert.copy(alpha = 0.5f)),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("vocab_again_button")
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = null, tint = CoralAlert, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Again", color = CoralAlert)
                        }

                        Button(
                            onClick = {
                                onReviewCard(currentCard, 1)
                                cardIndex = (safeIndex + 1) % deck.size
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ElectricCyanContainer,
                                contentColor = ElectricCyan
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("vocab_good_button")
                        ) {
                            Text("Good")
                        }

                        Button(
                            onClick = {
                                onReviewCard(currentCard, 2)
                                cardIndex = (safeIndex + 1) % deck.size
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = EmeraldContainer,
                                contentColor = EmeraldMint
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("vocab_master_button")
                        ) {
                            Text("Mastered")
                        }
                    }
                }
            }
        }

        if (deck.isNotEmpty()) {
            item {
                Text(
                    text = "ALL CARDS IN DECK (${deck.size})",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            items(deck, key = { it.id }) { card ->
                MidnightGlassCard(
                    containerColor = MidnightGlass.copy(alpha = 0.7f),
                    onClick = {
                        val idx = deck.indexOfFirst { it.id == card.id }
                        if (idx >= 0) {
                            cardIndex = idx
                            isFlipped = false
                        }
                    }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(card.term, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
                            Text(card.translation, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(
                            text = "Lv ${card.masteryLevel}",
                            style = MaterialTheme.typography.labelSmall,
                            color = EmeraldMint
                        )
                        IconButton(
                            onClick = { onDeleteCard(card.id) },
                            modifier = Modifier.size(48.dp)
                        ) {
                            Icon(Icons.Default.DeleteOutline, contentDescription = "Delete flashcard", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NightStoryPane(
    profile: UserProfile,
    storiesState: UiState<List<NightStory>>,
    isGeneratingStory: Boolean,
    onGenerateNightStory: () -> Unit
) {
    val stories = (storiesState as? UiState.Success)?.data.orEmpty()
    var showTranslation by remember { mutableStateOf(true) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        flingBehavior = rememberLenisFlingBehavior(),
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            MidnightGlassCard(
                borderColor = WarmAmber.copy(alpha = 0.45f),
                containerColor = MidnightObsidian
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(145.dp)
                            .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_story_night_sky),
                            contentDescription = "Midnight constellation sky above quiet rooftops",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, MidnightVoid.copy(alpha = 0.85f))
                                    )
                                )
                        )
                        Row(
                            modifier = Modifier.align(Alignment.BottomStart).padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(Icons.Default.NightsStay, contentDescription = null, tint = WarmAmber)
                            Text(
                                text = "Kryxsa Storyteller",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Weave today's completed routines and practiced ${profile.targetLanguage} words into a calming bilingual bedtime story.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = onGenerateNightStory,
                            enabled = !isGeneratingStory,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = WarmAmber,
                                contentColor = MistWhite
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp).testTag("weave_night_story_button")
                        ) {
                            if (isGeneratingStory) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MistWhite
                                )
                                Spacer(Modifier.width(8.dp))
                                Text("Weaving story…")
                            } else {
                                Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Weave Tonight's Story (+30 XP)", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }
        }

        if (stories.isEmpty()) {
            item {
                MidnightGlassCard {
                    Text(
                        text = "No night stories yet. Tap above to weave your first bilingual recap.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(stories, key = { it.id }) { story ->
                MidnightGlassCard(containerColor = MidnightGlassHigh) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${story.language.uppercase()} · ${story.dateIso}",
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricCyan
                            )
                            TextButton(onClick = { showTranslation = !showTranslation }) {
                                Text(if (showTranslation) "Hide English" else "Show English", color = WarmAmber)
                            }
                        }
                        Text(
                            text = story.title,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = story.storyText,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        AnimatedVisibility(
                            visible = showTranslation && story.translationText.isNotBlank(),
                            enter = LenisTransitions.panelEnter(),
                            exit = LenisTransitions.panelExit()
                        ) {
                            Surface(
                                color = MidnightObsidian,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, MidnightBorder)
                            ) {
                                Text(
                                    text = story.translationText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(12.dp)
                                )
                            }
                        }
                        if (story.usedWords.isNotEmpty()) {
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                story.usedWords.forEach { word ->
                                    Surface(
                                        color = ElectricCyanContainer,
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = word,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ElectricCyan,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AiTutorPane(
    profile: UserProfile,
    messages: List<AiChatMessage>,
    streamingText: String?,
    isBusy: Boolean,
    onSendMessage: (String) -> Unit
) {
    var input by remember { mutableStateOf("") }

    Column(
        modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 6.dp)
    ) {
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                "Roleplay ordering coffee in ${profile.targetLanguage}",
                "Quiz me on 3 routine phrases",
                "Give me an evening reflection prompt"
            ).forEach { prompt ->
                FilterChip(
                    selected = false,
                    onClick = { onSendMessage(prompt) },
                    label = { Text(prompt) },
                    colors = midnightChipColors()
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            flingBehavior = rememberLenisFlingBehavior(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (messages.isEmpty() && streamingText == null) {
                item {
                    MidnightGlassCard(containerColor = MidnightObsidian) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Icon(Icons.Default.Psychology, contentDescription = null, tint = ElectricCyan)
                                Text(
                                    text = "${profile.targetLanguage} Coach",
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            Text(
                                text = "Ask anything in ${profile.targetLanguage} or tap a starter prompt above. Your tutor adapts to your daily routines.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            items(messages, key = { it.id }) { msg ->
                TutorBubble(isUser = msg.isUser, text = msg.text)
            }

            if (streamingText != null) {
                item {
                    TutorBubble(
                        isUser = false,
                        text = streamingText.ifEmpty { "Thinking…" }
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text("Practice ${profile.targetLanguage}…") },
                maxLines = 3,
                colors = midnightFieldColors(),
                modifier = Modifier.weight(1f).testTag("tutor_chat_input")
            )
            Button(
                onClick = {
                    val toSend = input.trim()
                    if (toSend.isNotEmpty()) {
                        input = ""
                        onSendMessage(toSend)
                    }
                },
                enabled = !isBusy && input.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ElectricCyan,
                    contentColor = MistWhite
                ),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.size(54.dp).testTag("tutor_send_button")
            ) {
                Icon(Icons.AutoMirrored.Filled.Send, contentDescription = "Send message")
            }
        }
    }
}

@Composable
private fun TutorBubble(isUser: Boolean, text: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Surface(
            color = if (isUser) ElectricCyanContainer else MidnightGlass,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(
                1.dp,
                if (isUser) ElectricCyan.copy(alpha = 0.45f) else MidnightBorder
            ),
            modifier = Modifier.fillMaxWidth(0.86f)
        ) {
            Text(
                text = text,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.padding(14.dp)
            )
        }
    }
}
