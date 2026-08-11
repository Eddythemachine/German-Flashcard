package com.example

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.ui.components.BottomNavBar
import com.example.ui.components.NavTab
import com.example.ui.screens.CompletedCardsScreen
import com.example.ui.screens.DeckDetailScreen
import com.example.ui.screens.DeckOverviewScreen
import com.example.ui.screens.LearnTabScreen
import com.example.ui.screens.ListenScreen
import com.example.ui.screens.ManageDeckCardsScreen
import com.example.ui.screens.PracticeScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StatsScreen
import com.example.ui.theme.GermanFlashcardsTheme
import com.example.ui.viewmodel.AchievementsViewModel
import com.example.ui.viewmodel.DeckViewModel
import com.example.ui.viewmodel.ListenViewModel
import com.example.ui.viewmodel.PracticeViewModel
import com.example.ui.viewmodel.SettingsViewModel
import com.example.ui.viewmodel.StatsViewModel

class MainActivity : ComponentActivity() {
    private val deckViewModel: DeckViewModel by viewModels()
    private val practiceViewModel: PracticeViewModel by viewModels()
    private val listenViewModel: ListenViewModel by viewModels()
    private val statsViewModel: StatsViewModel by viewModels()
    private val settingsViewModel: SettingsViewModel by viewModels()
    private val achievementsViewModel: AchievementsViewModel by viewModels()
    private val gameViewModel: com.example.ui.viewmodel.GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        setContent {
            val settingsState by settingsViewModel.uiState.collectAsState()
            GermanFlashcardsTheme(darkTheme = settingsState.isDarkTheme) {
                MainAppContainer(
                    deckViewModel = deckViewModel,
                    practiceViewModel = practiceViewModel,
                    listenViewModel = listenViewModel,
                    statsViewModel = statsViewModel,
                    settingsViewModel = settingsViewModel,
                    achievementsViewModel = achievementsViewModel,
                    gameViewModel = gameViewModel
                )
            }
        }
    }
}

@Composable
fun MainAppContainer(
    deckViewModel: DeckViewModel,
    practiceViewModel: PracticeViewModel,
    listenViewModel: ListenViewModel,
    statsViewModel: StatsViewModel,
    settingsViewModel: SettingsViewModel,
    achievementsViewModel: AchievementsViewModel,
    gameViewModel: com.example.ui.viewmodel.GameViewModel
) {
    val navController = rememberNavController()
    val scope = rememberCoroutineScope()
    val context = androidx.compose.ui.platform.LocalContext.current
    var selectedTab by remember { mutableStateOf(NavTab.HOME) }
    var hideBottomNav by remember { mutableStateOf(false) }
    val listenState by listenViewModel.uiState.collectAsState()

    var unlockedAchievement by remember { mutableStateOf<com.example.data.model.Achievement?>(null) }

    androidx.compose.runtime.LaunchedEffect(Unit) {
        com.example.data.repository.AchievementManager.getInstance(context)
            .unlockedToastEvent.collect { achievement ->
                unlockedAchievement = achievement
            }
    }

    val networkMonitor = remember { com.example.utils.NetworkMonitor(context) }
    val isOnline by networkMonitor.isOnline.collectAsState(initial = true)

    Column(modifier = Modifier.fillMaxSize()) {
        if (!isOnline) {
            com.example.ui.components.OfflineBanner(isOffline = true)
        }
        androidx.compose.foundation.layout.Box(modifier = Modifier.weight(1f)) {
            Scaffold(
                modifier = Modifier.fillMaxSize(),
                bottomBar = {
            Column {
                // Persistent Background Mini Audio Player
                if (listenState.isPlaying && !hideBottomNav) {
                    val currentCard = listenViewModel.currentCard()
                    androidx.compose.material3.Surface(
                        onClick = {
                            selectedTab = NavTab.LISTEN
                            navController.navigate("listen_all") { popUpTo("home") }
                        },
                        color = androidx.compose.ui.graphics.Color(0xFF1E1E3F),
                        tonalElevation = 6.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                androidx.compose.material3.Icon(
                                    imageVector = androidx.compose.material.icons.Icons.Default.Headphones,
                                    contentDescription = null,
                                    tint = androidx.compose.ui.graphics.Color(0xFFA855F7),
                                    modifier = Modifier.size(24.dp)
                                )
                                androidx.compose.foundation.layout.Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    androidx.compose.material3.Text(
                                        text = currentCard?.germanQuestion ?: listenState.deckName,
                                        fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                                        fontSize = 13.sp,
                                        maxLines = 1,
                                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                        color = androidx.compose.ui.graphics.Color.White
                                    )
                                    androidx.compose.material3.Text(
                                        text = "${listenState.deckName} • Card ${listenState.currentIndex + 1}/${listenState.cards.size}",
                                        fontSize = 11.sp,
                                        color = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.7f),
                                        maxLines = 1,
                                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                androidx.compose.material3.IconButton(onClick = { listenViewModel.togglePlayPause() }) {
                                    androidx.compose.material3.Icon(
                                        imageVector = if (listenState.isPlaying) androidx.compose.material.icons.Icons.Default.Pause else androidx.compose.material.icons.Icons.Default.PlayArrow,
                                        contentDescription = "Play/Pause",
                                        tint = androidx.compose.ui.graphics.Color(0xFFA855F7)
                                    )
                                }
                                androidx.compose.material3.IconButton(onClick = { listenViewModel.nextCard() }) {
                                    androidx.compose.material3.Icon(
                                        imageVector = androidx.compose.material.icons.Icons.Default.SkipNext,
                                        contentDescription = "Next Card",
                                        tint = androidx.compose.ui.graphics.Color.White
                                    )
                                }
                                androidx.compose.material3.IconButton(onClick = { listenViewModel.pause() }) {
                                    androidx.compose.material3.Icon(
                                        imageVector = androidx.compose.material.icons.Icons.Default.Close,
                                        contentDescription = "Stop",
                                        tint = androidx.compose.ui.graphics.Color.White.copy(alpha = 0.6f)
                                    )
                                }
                            }
                        }
                    }
                }

                if (!hideBottomNav) {
                    BottomNavBar(
                        selectedTab = selectedTab,
                        onTabSelected = { tab ->
                            selectedTab = tab
                            when (tab) {
                                NavTab.HOME -> navController.navigate("home") { popUpTo("home") { inclusive = true } }
                                NavTab.LEARN -> navController.navigate("learn") { popUpTo("home") }
                                NavTab.LISTEN -> {
                                    if (listenState.cards.isEmpty()) {
                                        listenViewModel.loadAllForListen()
                                    }
                                    navController.navigate("listen_all") { popUpTo("home") }
                                }
                                NavTab.GAMES -> navController.navigate("games") { popUpTo("home") }
                                NavTab.STATS -> navController.navigate("stats") { popUpTo("home") }
                                NavTab.SETTINGS -> navController.navigate("settings") { popUpTo("home") }
                            }
                        }
                    )
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = "home",
            modifier = Modifier.padding(innerPadding)
        ) {
            composable("home") {
                hideBottomNav = false
                selectedTab = NavTab.HOME
                DeckOverviewScreen(
                    viewModel = deckViewModel,
                    settingsViewModel = settingsViewModel,
                    statsViewModel = statsViewModel,
                    onOpenDeckDetail = { deckId ->
                        navController.navigate("deck_detail/$deckId")
                    },
                    onStartPracticeDeck = { deckId, title ->
                        practiceViewModel.loadDeckForPractice(deckId, title)
                        navController.navigate("practice")
                    },
                    onStartListenDeck = { deckId, title ->
                        listenViewModel.loadDeckForListen(deckId, title)
                        navController.navigate("listen_all")
                    },
                    onStartSpecialPractice = { type, title ->
                        practiceViewModel.loadSpecialDeckForPractice(type, title)
                        navController.navigate("practice")
                    },
                    onViewCompletedCards = { deckId ->
                        navController.navigate("completed/$deckId")
                    },
                    onManageCards = { deckId, deckName ->
                        navController.navigate("manage_cards/$deckId/${Uri.encode(deckName)}")
                    },
                    onNavigateToStats = {
                        selectedTab = NavTab.STATS
                        navController.navigate("stats") { popUpTo("home") }
                    },
                    onNavigateToSettings = {
                        selectedTab = NavTab.SETTINGS
                        navController.navigate("settings") { popUpTo("home") }
                    },
                    onOpenLoginScreen = {
                        navController.navigate("login")
                    },
                    onNavigateToWeakCards = {
                        navController.navigate("weak_cards")
                    },
                    onNavigateToDictation = {
                        navController.navigate("dictation")
                    },
                    onNavigateToPronunciation = {
                        navController.navigate("pronunciation")
                    }
                )
            }

            composable("login") {
                hideBottomNav = true
                com.example.ui.screens.LoginScreen(
                    authManager = deckViewModel.authManager,
                    onLoginSuccess = { _ ->
                        navController.navigateUp()
                    },
                    onContinueAsGuest = {
                        navController.navigateUp()
                    }
                )
            }

            composable("learn") {
                hideBottomNav = false
                selectedTab = NavTab.LEARN
                LearnTabScreen(
                    viewModel = deckViewModel,
                    statsViewModel = statsViewModel,
                    onStartDailyReview = {
                        practiceViewModel.loadSpecialDeckForPractice("DUE_ALL", "Daily Review")
                        navController.navigate("practice")
                    },
                    onStartWeakCards = { navController.navigate("weak_cards") },
                    onStartDictation = { navController.navigate("dictation") },
                    onStartPronunciation = { navController.navigate("pronunciation") },
                    onStartRecallDaily = {
                        practiceViewModel.loadSpecialDeckForPractice("RECALL_DAILY", "Recall Daily")
                        navController.navigate("practice")
                    },
                    onStartLearnedCards = {
                        practiceViewModel.loadSpecialDeckForPractice("COMPLETED", "Learned Cards")
                        navController.navigate("practice")
                    },
                    onStartAchievements = {
                        navController.navigate("achievements")
                    }
                )
            }

            composable("listen_all") {
                hideBottomNav = false
                selectedTab = NavTab.LISTEN
                ListenScreen(
                    viewModel = listenViewModel,
                    onBackClicked = { navController.navigateUp() }
                )
            }

            composable("games") {
                hideBottomNav = false
                selectedTab = NavTab.GAMES
                com.example.ui.screens.GameHubScreen(
                    gameViewModel = gameViewModel,
                    onOpenLeaderboard = {
                        navController.navigate("leaderboard")
                    },
                    onLaunchGame = { gameType ->
                        val route = when (gameType) {
                            com.example.data.model.GameType.SPEED_BLITZ -> "game_speed_blitz"
                            com.example.data.model.GameType.CARD_MATCH -> "game_card_match"
                            com.example.data.model.GameType.WORD_SCRAMBLE -> "game_word_scramble"
                            com.example.data.model.GameType.FALLING_WORDS -> "game_falling_words"
                            com.example.data.model.GameType.BOSS_BATTLE -> "game_boss_battle"
                            com.example.data.model.GameType.TRANSLATION_CHALLENGE -> "game_translation_challenge"
                        }
                        navController.navigate(route)
                    }
                )
            }

            composable("leaderboard") {
                hideBottomNav = true
                com.example.ui.screens.LeaderboardScreen(
                    gameViewModel = gameViewModel,
                    onBack = { navController.navigateUp() }
                )
            }

            composable("game_speed_blitz") {
                hideBottomNav = true
                com.example.ui.screens.SpeedBlitzScreen(
                    gameViewModel = gameViewModel,
                    settingsViewModel = settingsViewModel,
                    onBackToGames = { navController.navigateUp() }
                )
            }

            composable("game_card_match") {
                hideBottomNav = true
                com.example.ui.screens.CardMatchScreen(
                    gameViewModel = gameViewModel,
                    settingsViewModel = settingsViewModel,
                    onBackToGames = { navController.navigateUp() }
                )
            }

            composable("game_word_scramble") {
                hideBottomNav = true
                com.example.ui.screens.WordScrambleScreen(
                    gameViewModel = gameViewModel,
                    settingsViewModel = settingsViewModel,
                    onBackToGames = { navController.navigateUp() }
                )
            }

            composable("game_falling_words") {
                hideBottomNav = true
                com.example.ui.screens.FallingWordsScreen(
                    gameViewModel = gameViewModel,
                    settingsViewModel = settingsViewModel,
                    onBackToGames = { navController.navigateUp() }
                )
            }

            composable("game_boss_battle") {
                hideBottomNav = true
                com.example.ui.screens.BossBattleScreen(
                    gameViewModel = gameViewModel,
                    settingsViewModel = settingsViewModel,
                    onBackToGames = { navController.navigateUp() }
                )
            }

            composable("game_translation_challenge") {
                hideBottomNav = true
                com.example.ui.screens.TranslationChallengeScreen(
                    gameViewModel = gameViewModel,
                    settingsViewModel = settingsViewModel,
                    onBackToGames = { navController.navigateUp() }
                )
            }

            composable("stats") {
                hideBottomNav = false
                selectedTab = NavTab.STATS
                StatsScreen(
                    viewModel = statsViewModel,
                    onNavigateToAchievements = {
                        navController.navigate("achievements")
                    }
                )
            }

            composable("achievements") {
                hideBottomNav = true
                com.example.ui.screens.AchievementsScreen(
                    viewModel = achievementsViewModel,
                    onNavigateBack = { navController.navigateUp() }
                )
            }

            composable("settings") {
                hideBottomNav = false
                selectedTab = NavTab.SETTINGS
                SettingsScreen(viewModel = settingsViewModel)
            }

            composable("practice") {
                hideBottomNav = true
                PracticeScreen(
                    viewModel = practiceViewModel,
                    onBackClicked = { navController.navigateUp() }
                )
            }

            composable("weak_cards") {
                hideBottomNav = true
                val weakCards by deckViewModel.weakCards.collectAsState()
                com.example.ui.screens.WeakCardsScreen(
                    weakCards = weakCards,
                    onStartPracticeWeakCards = {
                        practiceViewModel.loadSpecialDeckForPractice("WEAK_CARDS", "Mistake Journal")
                        navController.navigate("practice")
                    },
                    onClearMastered = {
                        scope.launch {
                            deckViewModel.repository.clearMasteredWeakCards()
                        }
                    },
                    onNavigateBack = { navController.navigateUp() }
                )
            }

            composable("dictation") {
                hideBottomNav = true
                val dueCards by deckViewModel.dueCards.collectAsState()
                com.example.ui.screens.DictationScreen(
                    deckName = "Dictation Mode",
                    cards = dueCards.ifEmpty { deckViewModel.getCardsForDeck(1L).value },
                    ttsManager = practiceViewModel.ttsManager,
                    onFinishedSession = { score, total ->
                        navController.navigateUp()
                    },
                    onNavigateBack = { navController.navigateUp() }
                )
            }

            composable("pronunciation") {
                hideBottomNav = true
                val dueCards by deckViewModel.dueCards.collectAsState()
                com.example.ui.screens.PronunciationScreen(
                    deckName = "Pronunciation Practice",
                    cards = dueCards.ifEmpty { deckViewModel.getCardsForDeck(1L).value },
                    ttsManager = practiceViewModel.ttsManager,
                    onRateCard = { card, rating ->
                        practiceViewModel.rateCard(rating)
                    },
                    onNavigateBack = { navController.navigateUp() }
                )
            }

            composable(
                "completed/{deckId}",
                arguments = listOf(navArgument("deckId") { type = NavType.LongType })
            ) { backStackEntry ->
                hideBottomNav = true
                val deckId = backStackEntry.arguments?.getLong("deckId") ?: 0L
                CompletedCardsScreen(
                    deckId = deckId,
                    viewModel = deckViewModel,
                    onBackClicked = { navController.navigateUp() },
                    onStartPracticeMastered = { targetDeckId ->
                        practiceViewModel.loadSpecialDeckForPractice("COMPLETED", "Learned Cards")
                        navController.navigate("practice")
                    }
                )
            }

            composable(
                "manage_cards/{deckId}/{deckName}",
                arguments = listOf(
                    navArgument("deckId") { type = NavType.LongType },
                    navArgument("deckName") { type = NavType.StringType }
                )
            ) { backStackEntry ->
                hideBottomNav = true
                val deckId = backStackEntry.arguments?.getLong("deckId") ?: 0L
                val deckName = backStackEntry.arguments?.getString("deckName") ?: "Deck"
                val settingsState by settingsViewModel.uiState.collectAsState()
                ManageDeckCardsScreen(
                    deckId = deckId,
                    deckName = deckName,
                    viewModel = deckViewModel,
                    onBackClicked = { navController.navigateUp() },
                    onPracticeChapter = { dId, chIdx, chTitle ->
                        practiceViewModel.loadChapterForPractice(dId, chIdx, chTitle)
                        navController.navigate("practice")
                    },
                    onListenChapter = { dId, chIdx, chTitle ->
                        listenViewModel.loadChapterForListen(dId, chIdx, chTitle)
                        navController.navigate("listen_all")
                    },
                    accordionModeSingle = settingsState.accordionModeSingle
                )
            }

            composable(
                "deck_detail/{deckId}",
                arguments = listOf(navArgument("deckId") { type = NavType.LongType })
            ) { backStackEntry ->
                hideBottomNav = true
                val deckId = backStackEntry.arguments?.getLong("deckId") ?: 0L
                DeckDetailScreen(
                    deckId = deckId,
                    viewModel = deckViewModel,
                    settingsViewModel = settingsViewModel,
                    practiceViewModel = practiceViewModel,
                    listenViewModel = listenViewModel,
                    onNavigateBack = { navController.navigateUp() },
                    onStartPracticeChapter = { dId, chIdx, chTitle ->
                        practiceViewModel.loadChapterForPractice(dId, chIdx, chTitle)
                        navController.navigate("practice")
                    },
                    onStartListenChapter = { dId, chIdx, chTitle ->
                        listenViewModel.loadChapterForListen(dId, chIdx, chTitle)
                        navController.navigate("listen_all")
                    },
                    onStartPracticeDeck = { dId, dTitle ->
                        practiceViewModel.loadDeckForPractice(dId, dTitle)
                        navController.navigate("practice")
                    },
                    onManageCards = { dId, dName ->
                        navController.navigate("manage_cards/$dId/${Uri.encode(dName)}")
                    }
                )
            }
        }
    }

        // Real-time Achievement Toast Notification Overlay
        com.example.ui.components.AchievementToast(
            achievement = unlockedAchievement,
            onDismiss = { unlockedAchievement = null },
            modifier = Modifier
                .align(androidx.compose.ui.Alignment.TopCenter)
                .padding(top = 40.dp)
        )
    }
}
}
