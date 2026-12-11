package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.ai.GeminiPolyglotService
import com.example.auth.attemptAutoSignIn
import com.example.auth.signOut
import com.example.data.PolyglotRepository
import com.example.firebase.configureAppCheck
import com.example.model.UiState
import com.example.model.UserProfile
import com.example.ui.PolyglotViewModel
import com.example.ui.auth.AuthScreen
import com.example.ui.components.CreditsShopDialog
import com.example.ui.components.LanguageSettingsDialog
import com.example.ui.components.LiquidDockTab
import com.example.ui.components.LiquidGlassAmbientBackdrop
import com.example.ui.components.LiquidGlassBottomDock
import com.example.ui.components.ProfileDialog
import com.example.ui.components.StatusBanner
import com.example.ui.components.tabSwipeGesture
import com.example.ui.motion.LenisTransitions
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.FocusHomeScreen
import com.example.ui.screens.LearnScreen
import com.example.ui.theme.CharcoalSurface
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricCyanContainer
import com.example.ui.theme.MidnightPolyglotTheme
import com.example.ui.theme.SlateText
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private const val ROUTE_FOCUS = "focus"
private const val ROUTE_CALENDAR = "calendar"
private const val ROUTE_LEARN = "learn"

private val APP_TABS = listOf(
    LiquidDockTab(ROUTE_FOCUS, "Focus", Icons.Filled.Layers, Icons.Outlined.Layers),
    LiquidDockTab(ROUTE_CALENDAR, "Calendar", Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth),
    LiquidDockTab(ROUTE_LEARN, "Learn", Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome)
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Required before any UI, ViewModels, or Firebase operations
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            MidnightPolyglotTheme {
                AppNavigation()
            }
        }
    }
}

@Composable
fun AppNavigation() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var autoSignInJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        if (Firebase.auth.currentUser == null) {
            autoSignInJob = attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                onUnauthenticated = {},
                scope = scope
            )
        }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(
            onBeforeSignIn = {
                autoSignInJob?.cancel()
                autoSignInJob = null
            },
            onAuthSuccess = { currentUser = Firebase.auth.currentUser }
        )
    } else {
        key(user.uid) {
            MidnightPolyglotShell(
                currentUserId = user.uid,
                userDisplayName = user.displayName.orEmpty(),
                userEmail = user.email,
                onSignOut = {
                    signOut(
                        credentialManager = credentialManager,
                        scope = scope,
                        onSignOutComplete = { currentUser = null }
                    )
                }
            )
        }
    }
}

@Composable
private fun MidnightPolyglotShell(
    currentUserId: String,
    userDisplayName: String,
    userEmail: String?,
    onSignOut: () -> Unit
) {
    val viewModel: PolyglotViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                PolyglotViewModel(
                    repository = PolyglotRepository(db),
                    aiService = GeminiPolyglotService(),
                    currentUserId = currentUserId,
                    initialDisplayName = userDisplayName
                )
            }
        }
    )

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()
    val routinesState by viewModel.routineBlocksState.collectAsStateWithLifecycle()
    val eventsState by viewModel.calendarEventsState.collectAsStateWithLifecycle()
    val vocabState by viewModel.vocabCardsState.collectAsStateWithLifecycle()
    val storiesState by viewModel.nightStoriesState.collectAsStateWithLifecycle()
    val focusStack by viewModel.focusStack.collectAsStateWithLifecycle()

    val selectedDateIso by viewModel.selectedDateIso.collectAsStateWithLifecycle()
    val monthYear by viewModel.calendarMonthYear.collectAsStateWithLifecycle()
    val isDrawerOpen by viewModel.isCalendarDrawerOpen.collectAsStateWithLifecycle()
    val statusBanner by viewModel.statusBanner.collectAsStateWithLifecycle()
    val isGeneratingVocab by viewModel.isGeneratingVocab.collectAsStateWithLifecycle()
    val isSchedulingAi by viewModel.isSchedulingAi.collectAsStateWithLifecycle()
    val isGeneratingStory by viewModel.isGeneratingStory.collectAsStateWithLifecycle()
    val tutorMessages by viewModel.tutorMessages.collectAsStateWithLifecycle()
    val streamingTutorText by viewModel.streamingTutorText.collectAsStateWithLifecycle()
    val isTutorBusy by viewModel.isTutorBusy.collectAsStateWithLifecycle()
    val crystalPulseNonce by viewModel.crystalPulseNonce.collectAsStateWithLifecycle()
    val streakExplosionNonce by viewModel.streakExplosionNonce.collectAsStateWithLifecycle()

    var showLanguageDialog by remember { mutableStateOf(false) }
    var showProfileDialog by remember { mutableStateOf(false) }
    var showShopDialog by remember { mutableStateOf(false) }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_FOCUS

    val navigateToTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    val tabRoutes = listOf(ROUTE_FOCUS, ROUTE_CALENDAR, ROUTE_LEARN)
    val currentIndex = tabRoutes.indexOf(currentRoute).coerceAtLeast(0)

    val swipeLeftTab: () -> Unit = {
        if (currentIndex < tabRoutes.lastIndex) {
            navigateToTab(tabRoutes[currentIndex + 1])
        }
    }
    val swipeRightTab: () -> Unit = {
        if (currentIndex > 0) {
            navigateToTab(tabRoutes[currentIndex - 1])
        }
    }

    val profile = (profileState as? UiState.Success)?.data ?: UserProfile(displayName = userDisplayName)

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        LiquidGlassAmbientBackdrop(modifier = Modifier.fillMaxSize())

        Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            bottomBar = {
                if (!useRail) {
                    LiquidGlassBottomDock(
                        tabs = APP_TABS,
                        currentRoute = currentRoute,
                        onSelectTab = navigateToTab
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = CharcoalSurface.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxHeight()
                    ) {
                        APP_TABS.forEach { tab ->
                            val selected = currentRoute == tab.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateToTab(tab.route) },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = tab.label
                                    )
                                },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = ElectricCyan,
                                    selectedTextColor = ElectricCyan,
                                    indicatorColor = ElectricCyanContainer,
                                    unselectedIconColor = SlateText,
                                    unselectedTextColor = SlateText
                                ),
                                modifier = Modifier.testTag("rail_${tab.route}")
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    AnimatedVisibility(
                        visible = statusBanner != null,
                        enter = LenisTransitions.panelEnter(),
                        exit = LenisTransitions.panelExit()
                    ) {
                        Box(modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp)) {
                            StatusBanner(
                                message = statusBanner.orEmpty(),
                                onDismiss = { viewModel.clearBanner() }
                            )
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_FOCUS,
                        enterTransition = { LenisTransitions.screenEnter() },
                        exitTransition = { LenisTransitions.screenExit() },
                        popEnterTransition = { LenisTransitions.screenEnter() },
                        popExitTransition = { LenisTransitions.screenExit() },
                        modifier = Modifier
                            .weight(1f)
                            .tabSwipeGesture(
                                onSwipeLeft = swipeLeftTab,
                                onSwipeRight = swipeRightTab
                            )
                    ) {
                        composable(ROUTE_FOCUS) {
                            FocusHomeScreen(
                                profileState = profileState,
                                routinesState = routinesState,
                                eventsState = eventsState,
                                focusStack = focusStack,
                                selectedDateIso = selectedDateIso,
                                isDrawerOpen = isDrawerOpen,
                                isGeneratingVocab = isGeneratingVocab,
                                crystalPulseNonce = crystalPulseNonce,
                                streakExplosionNonce = streakExplosionNonce,
                                onToggleDrawer = viewModel::toggleCalendarDrawer,
                                onSelectDate = viewModel::selectDate,
                                onOpenFullCalendar = { navigateToTab(ROUTE_CALENDAR) },
                                onOpenLanguageSettings = { showLanguageDialog = true },
                                onOpenProfile = { showProfileDialog = true },
                                onCompleteRoutine = viewModel::toggleRoutineCompleted,
                                onCompleteEvent = viewModel::toggleCalendarEventCompleted,
                                onReviewVocab = viewModel::reviewVocabCard,
                                onSkipFocus = viewModel::skipFocusItem,
                                onDrillTopicWithAi = { topic ->
                                    viewModel.generateContextualVocabPack(topic)
                                    navigateToTab(ROUTE_LEARN)
                                },
                                onAddRoutine = viewModel::addRoutineBlock,
                                onDeleteRoutine = viewModel::deleteRoutineBlock,
                                onSendCrystalEnergy = viewModel::channelCrystalEnergyDay,
                                onSelectStreakGoal = viewModel::updateStreakGoal,
                                onReplayCrystalExplosion = viewModel::triggerCrystalExplosionReplay
                            )
                        }

                        composable(ROUTE_CALENDAR) {
                            CalendarScreen(
                                monthYear = monthYear,
                                selectedDateIso = selectedDateIso,
                                profileState = profileState,
                                eventsState = eventsState,
                                routinesState = routinesState,
                                isSchedulingAi = isSchedulingAi,
                                crystalPulseNonce = crystalPulseNonce,
                                streakExplosionNonce = streakExplosionNonce,
                                onShiftMonth = viewModel::shiftMonth,
                                onSelectDate = viewModel::selectDate,
                                onAddEvent = viewModel::addCalendarEvent,
                                onToggleEvent = viewModel::toggleCalendarEventCompleted,
                                onDeleteEvent = viewModel::deleteCalendarEvent,
                                onToggleRoutine = viewModel::toggleRoutineCompleted,
                                onSmartScheduleAi = viewModel::scheduleSmartLanguageSlot,
                                onSendCrystalEnergy = viewModel::channelCrystalEnergyDay,
                                onSelectStreakGoal = viewModel::updateStreakGoal,
                                onReplayCrystalExplosion = viewModel::triggerCrystalExplosionReplay
                            )
                        }

                        composable(ROUTE_LEARN) {
                            LearnScreen(
                                profileState = profileState,
                                vocabState = vocabState,
                                storiesState = storiesState,
                                isGeneratingVocab = isGeneratingVocab,
                                isGeneratingStory = isGeneratingStory,
                                tutorMessages = tutorMessages,
                                streamingTutorText = streamingTutorText,
                                isTutorBusy = isTutorBusy,
                                onReviewCard = viewModel::reviewVocabCard,
                                onDeleteCard = viewModel::deleteVocabCard,
                                onGenerateVocabPack = viewModel::generateContextualVocabPack,
                                onGenerateNightStory = viewModel::generateNightlyStory,
                                onSendTutorMessage = viewModel::sendTutorMessage,
                                onOpenLanguageSettings = { showLanguageDialog = true }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showLanguageDialog) {
        LanguageSettingsDialog(
            profile = profile,
            onDismiss = { showLanguageDialog = false },
            onConfirm = viewModel::updateLanguageSettings
        )
    }

    if (showProfileDialog) {
        ProfileDialog(
            profile = profile,
            userEmail = userEmail,
            onDismiss = { showProfileDialog = false },
            onEditLanguage = { showLanguageDialog = true },
            onOpenShop = { showShopDialog = true },
            onSignOut = onSignOut
        )
    }

    if (showShopDialog) {
        CreditsShopDialog(
            profile = profile,
            onDismiss = { showShopDialog = false },
            onBuyItem = { item ->
                viewModel.buyShopItem(item)
            }
        )
    }
}
