package com.example.ui.screens

import android.net.Uri
import com.example.data.model.FlashcardEntity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.FormatListBulleted
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Whatshot
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.material3.Checkbox
import androidx.compose.ui.text.style.TextOverflow
import com.example.data.model.DeckEntity
import com.example.ui.theme.AmberBookmark
import com.example.ui.theme.IndigoRemember
import com.example.ui.theme.RoseFavorite
import com.example.ui.theme.TealRecallDaily
import com.example.ui.viewmodel.DeckViewModel

import androidx.compose.foundation.BorderStroke
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.RadioButton
import androidx.compose.material3.rememberModalBottomSheetState
import com.example.ui.components.ThemeToggleButton
import com.example.ui.theme.Purple600
import com.example.ui.viewmodel.SettingsViewModel

enum class DeckSortOption(val label: String) {
    LAST_OPENED("Last Opened"),
    DATE_ADDED("Date Added"),
    MOST_LEARNT("Most Learnt"),
    MOST_DIFFICULT("Most Difficult"),
    HIGHEST_CARDS("Highest Cards"),
    NAME("Name A-Z")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeckOverviewScreen(
    viewModel: DeckViewModel,
    settingsViewModel: SettingsViewModel? = null,
    statsViewModel: com.example.ui.viewmodel.StatsViewModel = androidx.lifecycle.viewmodel.compose.viewModel(),
    onOpenDeckDetail: (Long) -> Unit = {},
    onStartPracticeDeck: (Long, String) -> Unit,
    onStartListenDeck: (Long, String) -> Unit,
    onStartSpecialPractice: (String, String) -> Unit,
    onViewCompletedCards: (Long) -> Unit,
    onManageCards: (Long, String) -> Unit = { _, _ -> },
    onNavigateToStats: () -> Unit = {},
    onNavigateToSettings: () -> Unit = {},
    onOpenLoginScreen: () -> Unit = {},
    onNavigateToWeakCards: () -> Unit = {},
    onNavigateToDictation: () -> Unit = {},
    onNavigateToPronunciation: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val userDecks by viewModel.userDecks.collectAsState()
    val favorites by viewModel.favoriteCards.collectAsState()
    val bookmarks by viewModel.bookmarkedCards.collectAsState()
    val remembers by viewModel.rememberCards.collectAsState()
    val recallDaily by viewModel.recallDailyCards.collectAsState()
    val totalCards by viewModel.totalCards.collectAsState()
    val masteredCards by viewModel.masteredCards.collectAsState()
    val streakInfo by viewModel.streakInfo.collectAsState()
    val statsState by statsViewModel.statsState.collectAsState()

    val dueCards by viewModel.dueCards.collectAsState()
    val weakCards by viewModel.weakCards.collectAsState()
    val totalXp by viewModel.totalXp.collectAsState()
    val cefrLevel = com.example.data.repository.CefrLevel.fromXp(totalXp)

    var showAddDialog by remember { mutableStateOf(false) }
    var prefilledAddFolder by remember { mutableStateOf<String?>(null) }
    var showImportDialog by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf<DeckEntity?>(null) }
    var showDeleteDialog by remember { mutableStateOf<DeckEntity?>(null) }
    var showDeleteFolderDialog by remember { mutableStateOf<String?>(null) }
    var showRenameFolderDialog by remember { mutableStateOf<String?>(null) }
    var showMoveDeckToFolderDialog by remember { mutableStateOf<DeckEntity?>(null) }
    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var showManageFolderDecksDialog by remember { mutableStateOf<String?>(null) }
    var showBatchOrganiseDialog by remember { mutableStateOf(false) }
    var currentSortOption by remember { mutableStateOf(DeckSortOption.LAST_OPENED) }
    var selectedCardForDetail by remember { mutableStateOf<FlashcardEntity?>(null) }

    var searchQuery by remember { mutableStateOf("") }
    var debouncedQuery by remember { mutableStateOf("") }

    androidx.compose.runtime.LaunchedEffect(searchQuery) {
        kotlinx.coroutines.delay(300)
        debouncedQuery = searchQuery.trim()
    }

    val searchResultsFlow = remember(debouncedQuery) {
        if (debouncedQuery.isBlank()) kotlinx.coroutines.flow.flowOf(emptyList())
        else viewModel.searchCards(debouncedQuery)
    }
    val searchResults by searchResultsFlow.collectAsState(initial = emptyList())

    val matchingDeckIds = remember(searchResults, debouncedQuery) {
        if (debouncedQuery.isBlank()) null
        else searchResults.map { it.deckId }.toSet()
    }

    val filteredUserDecks = remember(userDecks, debouncedQuery, matchingDeckIds) {
        if (debouncedQuery.isBlank()) {
            userDecks
        } else {
            userDecks.filter { deck ->
                val matchesCard = matchingDeckIds?.contains(deck.id) == true
                val matchesName = deck.name.contains(debouncedQuery, ignoreCase = true)
                val matchesFolder = deck.folderName?.contains(debouncedQuery, ignoreCase = true) == true
                matchesCard || matchesName || matchesFolder
            }
        }
    }

    val collapsedFolders = remember { androidx.compose.runtime.mutableStateListOf<String>() }

    val existingFolderNames = remember(filteredUserDecks) {
        filteredUserDecks.mapNotNull { it.folderName }.distinct().sorted()
    }
    val sortedGroupedDecks = remember(filteredUserDecks, currentSortOption) {
        filteredUserDecks.groupBy { it.folderName }.mapValues { (_, decks) ->
            when (currentSortOption) {
                DeckSortOption.LAST_OPENED -> decks.sortedByDescending { it.lastOpenedAt }
                DeckSortOption.DATE_ADDED -> decks.sortedByDescending { it.createdAt }
                DeckSortOption.MOST_LEARNT -> decks.sortedByDescending { deck ->
                    val stats = viewModel.getDeckStats(deck.id).value
                    if (stats.total > 0) stats.learned.toFloat() / stats.total else 0f
                }
                DeckSortOption.MOST_DIFFICULT -> decks.sortedBy { deck ->
                    val stats = viewModel.getDeckStats(deck.id).value
                    if (stats.total > 0) stats.learned.toFloat() / stats.total else 1f
                }
                DeckSortOption.HIGHEST_CARDS -> decks.sortedByDescending { deck ->
                    viewModel.getDeckStats(deck.id).value.total
                }
                DeckSortOption.NAME -> decks.sortedBy { it.name.lowercase() }
            }
        }
    }

    var importSuccessMessage by remember { mutableStateOf<String?>(null) }
    var showCsvImportError by remember { mutableStateOf<String?>(null) }
    var showProfileSheet by remember { mutableStateOf(false) }

    var pendingTargetDeckId by remember { mutableStateOf<Long?>(null) }

    val context = LocalContext.current
    val csvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetMultipleContents()
    ) { uris: List<Uri> ->
        if (uris.isNotEmpty()) {
            viewModel.importMultipleCsvs(
                uris = uris,
                targetDeckId = pendingTargetDeckId,
                onSuccess = { totalCards, totalFiles ->
                    importSuccessMessage = if (totalFiles > 1) {
                        "Successfully imported $totalCards cards across $totalFiles files!"
                    } else {
                        "Successfully imported $totalCards cards!"
                    }
                },
                onError = { err -> showCsvImportError = err }
            )
        }
    }

    Box(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item { Spacer(modifier = Modifier.height(16.dp)) }

            // Top Header
            item {
                val settingsState = settingsViewModel?.uiState?.collectAsState()?.value
                val isDarkTheme = settingsState?.isDarkTheme ?: true
                val calendar = java.util.Calendar.getInstance()
                val hour = calendar.get(java.util.Calendar.HOUR_OF_DAY)
                val greetingSubtitle = when (hour) {
                    in 0..11 -> "Good morning ☀️"
                    in 12..16 -> "Good afternoon 🌤️"
                    else -> "Good evening 🌙"
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Guten Tag.",
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(top = 2.dp)
                        ) {
                            Text(
                                text = greetingSubtitle,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = Purple600.copy(alpha = 0.15f)
                            ) {
                                Text(
                                    text = "${cefrLevel.label} • ${totalXp} XP",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Purple600,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ThemeToggleButton(
                            isDarkTheme = isDarkTheme,
                            onToggleTheme = { settingsViewModel?.toggleTheme() }
                        )

                        val photoUrl = viewModel.authManager.getPhotoUrl()
                        val userName = viewModel.authManager.getUserDisplayName() ?: "German Learner"
                        val userInitial = userName.firstOrNull()?.uppercaseChar()?.toString() ?: "D"

                        Surface(
                            onClick = { showProfileSheet = true },
                            shape = CircleShape,
                            color = Purple600,
                            modifier = Modifier.size(36.dp)
                        ) {
                            if (!photoUrl.isNullOrEmpty()) {
                                coil.compose.AsyncImage(
                                    model = photoUrl,
                                    contentDescription = "User Avatar",
                                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = userInitial,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Gradient Streak Banner
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.Transparent)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                brush = if (streakInfo.currentStreak > 0) {
                                    Brush.linearGradient(listOf(Color(0xFF7C3AED), Color(0xFF4F46E5)))
                                } else {
                                    Brush.linearGradient(
                                        listOf(
                                            MaterialTheme.colorScheme.surfaceVariant,
                                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.8f)
                                        )
                                    )
                                },
                                shape = RoundedCornerShape(20.dp)
                            )
                            .padding(18.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (streakInfo.currentStreak > 0) "🔥" else "⚡",
                                fontSize = 36.sp
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "${streakInfo.currentStreak}",
                                        fontSize = 28.sp,
                                        fontWeight = FontWeight.Black,
                                        color = Color.White
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Day Streak",
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White.copy(alpha = 0.9f)
                                    )
                                    if (streakInfo.bestStreak > 0) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = Color.White.copy(alpha = 0.2f)
                                        ) {
                                            Text(
                                                text = "Best: ${streakInfo.bestStreak}d",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = if (streakInfo.isStudiedToday)
                                        "✓ Study activity recorded today!"
                                    else
                                        "Study or listen to cards today to maintain your streak",
                                    fontSize = 12.sp,
                                    color = Color.White.copy(alpha = 0.85f),
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }

            // Today's Review Widget
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .width(6.dp)
                                .height(130.dp)
                                .background(Color(0xFFA855F7))
                        )

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Today's Review",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )

                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color(0xFFA855F7).copy(alpha = 0.15f)
                                ) {
                                    Text(
                                        text = "🔥 ${streakInfo.currentStreak} day streak",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFA855F7),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            if (dueCards.isNotEmpty()) {
                                Row(verticalAlignment = Alignment.Bottom) {
                                    Text(
                                        text = "${dueCards.size}",
                                        fontSize = 28.sp,
                                        fontWeight = FontWeight.Black,
                                        color = Color(0xFFA855F7)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "cards due • ~${(dueCards.size * 0.5).toInt().coerceAtLeast(1)} min",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(bottom = 4.dp)
                                    )
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                Button(
                                    onClick = { onStartSpecialPractice("DUE_CARDS", "Today's Review") },
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFA855F7))
                                ) {
                                    Text("Start Today's Review (${dueCards.size})", fontWeight = FontWeight.Bold, color = Color.White)
                                }
                            } else {
                                Text(
                                    text = "✅ All caught up! Come back tomorrow.",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color(0xFF10B981),
                                    modifier = Modifier.padding(vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Weak Cards Banner (Mistake Journal link)
            if (weakCards.isNotEmpty()) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onNavigateToWeakCards() },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFEF4444).copy(alpha = 0.15f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(text = "📛", fontSize = 20.sp)
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = "Mistake Journal (${weakCards.size} weak cards)",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        color = Color(0xFFF87171)
                                    )
                                    Text(
                                        text = "Tap to practice cards you missed 2+ times",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Practice Modes Quick Access Row
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onNavigateToDictation() },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("✍️", fontSize = 24.sp)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Dictation", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                            Text("Grammar Check", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    Card(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onNavigateToPronunciation() },
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("🗣️", fontSize = 24.sp)
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Pronunciation", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurface)
                            Text("Speech Score", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            // Quick Stats 2x2 Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HomeStatCard(
                            label = "TOTAL CARDS",
                            value = "$totalCards",
                            icon = Icons.Default.Style,
                            color = Purple600,
                            modifier = Modifier.weight(1f)
                        )
                        HomeStatCard(
                            label = "MASTERED",
                            value = "$masteredCards",
                            icon = Icons.Default.CheckCircle,
                            color = Color(0xFF10B981),
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        HomeStatCard(
                            label = "DUE TODAY",
                            value = "${dueCards.size}",
                            icon = Icons.Default.Schedule,
                            color = Color(0xFFF59E0B),
                            modifier = Modifier.weight(1f)
                        )
                        HomeStatCard(
                            label = "STREAK DAYS",
                            value = "${streakInfo.currentStreak}",
                            icon = Icons.Default.Whatshot,
                            color = Color(0xFFEF4444),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Weekly Activity Chart (Bar Graph of Cards Learned Over Last 7 Days)
            item {
                com.example.ui.components.WeeklyActivityChart(
                    weeklyData = statsState.weeklyMasteryProgress
                )
            }

            // Special System Decks Grid
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "SPECIAL SYSTEM DECKS",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SpecialDeckCard(
                            title = "Bookmarks",
                            count = bookmarks.size,
                            icon = Icons.Default.Bookmark,
                            color = AmberBookmark,
                            onClick = { onStartSpecialPractice("BOOKMARKS", "Bookmarks Deck") },
                            modifier = Modifier.weight(1f)
                        )
                        SpecialDeckCard(
                            title = "Favorites",
                            count = favorites.size,
                            icon = Icons.Default.Favorite,
                            color = RoseFavorite,
                            onClick = { onStartSpecialPractice("FAVORITES", "Favorites Deck") },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SpecialDeckCard(
                            title = "Hard Cards",
                            count = remembers.size,
                            icon = Icons.Default.Psychology,
                            color = IndigoRemember,
                            onClick = { onStartSpecialPractice("REMEMBER", "Remember Deck") },
                            modifier = Modifier.weight(1f)
                        )
                        SpecialDeckCard(
                            title = "Recall Daily",
                            count = recallDaily.size,
                            icon = Icons.Default.Schedule,
                            color = TealRecallDaily,
                            onClick = { onStartSpecialPractice("RECALL_DAILY", "Recall Daily") },
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        SpecialDeckCard(
                            title = "Learned Cards",
                            count = masteredCards,
                            icon = Icons.Default.CheckCircle,
                            color = Color(0xFF10B981),
                            onClick = { onStartSpecialPractice("COMPLETED", "Learned Cards") },
                            modifier = Modifier.weight(1f)
                        )
                        SpecialDeckCard(
                            title = "Weak Cards",
                            count = weakCards.size,
                            icon = Icons.Default.Warning,
                            color = Color(0xFFEF4444),
                            onClick = { onStartSpecialPractice("WEAK_CARDS", "Weak Cards") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            // Flashcard Search Bar (Debounced)
            item {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    modifier = Modifier.fillMaxWidth(),
                    placeholder = { Text("Search flashcards by term or definition...", fontSize = 13.sp) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    },
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Clear Search"
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = androidx.compose.material3.OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface
                    )
                )
            }

            // Matching Flashcard Search Results
            if (debouncedQuery.isNotBlank()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp, vertical = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "FLASHCARD MATCHES (${searchResults.size})",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Filtered by term/definition",
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            if (searchResults.isEmpty()) {
                                Text(
                                    text = "No flashcards found matching \"$debouncedQuery\"",
                                    fontSize = 13.sp,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = 8.dp)
                                )
                            } else {
                                searchResults.take(30).forEachIndexed { index, card ->
                                    val deck = userDecks.find { it.id == card.deckId }
                                    if (index > 0) {
                                        androidx.compose.material3.HorizontalDivider(
                                            color = MaterialTheme.colorScheme.outline.copy(alpha = 0.15f),
                                            thickness = 1.dp
                                        )
                                    }
                                    
                                    // Compact List Row (Max height 90.dp)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .heightIn(max = 90.dp)
                                            .clickable {
                                                selectedCardForDetail = card
                                            }
                                            .padding(vertical = 10.dp, horizontal = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        // Column 1 (Left): 32px purple rounded square with deck first letter
                                        Surface(
                                            modifier = Modifier.size(32.dp),
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.15f)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = deck?.name?.take(1)?.uppercase() ?: "🎴",
                                                    fontSize = 14.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }

                                        Spacer(modifier = Modifier.width(12.dp))

                                        // Column 2 (Middle): 2 lines - German text (14sp bold), English below (12sp)
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = card.germanQuestion,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = card.englishQuestion.ifBlank { card.englishAnswer },
                                                fontSize = 12.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }

                                        Spacer(modifier = Modifier.width(8.dp))

                                        // Column 3 (Right): Deck name chip (11sp) + chevron
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            if (deck != null) {
                                                Surface(
                                                    shape = RoundedCornerShape(6.dp),
                                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                                                ) {
                                                    Text(
                                                        text = deck.name,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Medium,
                                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                                    )
                                                }
                                            }
                                            Icon(
                                                imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                                contentDescription = "View details",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                    }
                                }
                                if (searchResults.size > 30) {
                                    Text(
                                        text = "Showing first 30 of ${searchResults.size} matches",
                                        fontSize = 11.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Practice Decks List Header
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "PRACTICE SETS",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 1.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = { showBatchOrganiseDialog = true }) {
                                Icon(Icons.Default.DriveFileMove, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text("Organise", fontSize = 11.sp)
                            }

                            TextButton(onClick = { showCreateFolderDialog = true }) {
                                Icon(Icons.Default.CreateNewFolder, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text("Folder", fontSize = 11.sp)
                            }

                            TextButton(onClick = { showImportDialog = true }) {
                                Icon(Icons.Default.FileUpload, contentDescription = "Import CSV", modifier = Modifier.size(15.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text("CSV", fontSize = 11.sp)
                            }
                        }
                    }

                    // Sorting Options Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Sort:",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(end = 2.dp)
                        )

                        DeckSortOption.values().forEach { option ->
                            val isSelected = currentSortOption == option
                            Surface(
                                onClick = { currentSortOption = option },
                                shape = RoundedCornerShape(16.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    text = option.label,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(24.dp))
                    }
                }
            }

            if (userDecks.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(32.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text("🎴", fontSize = 48.sp)
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("No Decks Yet", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                "No decks yet. Tap + to create your first deck.",
                                fontSize = 13.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                modifier = Modifier.padding(bottom = 16.dp)
                            )
                            Button(
                                onClick = { showAddDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C3AED))
                            ) {
                                Text("Create Deck", color = Color.White)
                            }
                        }
                    }
                }
            } else {
                // Render each named folder
                existingFolderNames.forEach { folderName ->
                    val sortedFolderDecks = sortedGroupedDecks[folderName] ?: emptyList()
                    val isCollapsed = collapsedFolders.contains(folderName)

                    item(key = "folder_header_$folderName") {
                        FolderHeaderItem(
                            folderName = folderName,
                            deckCount = sortedFolderDecks.size,
                            isCollapsed = isCollapsed,
                            onToggleCollapse = {
                                if (isCollapsed) collapsedFolders.remove(folderName)
                                else collapsedFolders.add(folderName)
                            },
                            onRenameFolder = { showRenameFolderDialog = folderName },
                            onAddDeckToFolder = {
                                prefilledAddFolder = folderName
                                showAddDialog = true
                            },
                            onManageDecksInFolder = { showManageFolderDecksDialog = folderName },
                            onDeleteFolder = { showDeleteFolderDialog = folderName }
                        )
                    }

                    if (!isCollapsed) {
                        items(sortedFolderDecks, key = { it.id }) { deck ->
                            DeckCardItem(
                                deck = deck,
                                viewModel = viewModel,
                                onOpenDeckDetail = onOpenDeckDetail,
                                onStartPracticeDeck = onStartPracticeDeck,
                                onStartListenDeck = onStartListenDeck,
                                onViewCompletedCards = onViewCompletedCards,
                                onManageCards = onManageCards,
                                onRenameDeck = { showRenameDialog = it },
                                onMoveToFolder = { showMoveDeckToFolderDialog = it },
                                onExportDeck = { d ->
                                    viewModel.exportDeckCsv(d.id) { csv ->
                                        importSuccessMessage = "Exported '${d.name}':\n\n$csv"
                                    }
                                },
                                onDeleteDeck = { showDeleteDialog = it }
                            )
                        }
                    }
                }

                // Render uncategorized decks
                val sortedUncategorized = sortedGroupedDecks[null] ?: emptyList()

                if (sortedUncategorized.isNotEmpty()) {
                    if (existingFolderNames.isNotEmpty()) {
                        item(key = "uncategorized_header") {
                            Text(
                                text = "OTHER DECKS",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 12.dp, bottom = 4.dp)
                            )
                        }
                    }
                    items(sortedUncategorized, key = { it.id }) { deck ->
                        DeckCardItem(
                            deck = deck,
                            viewModel = viewModel,
                            onOpenDeckDetail = onOpenDeckDetail,
                            onStartPracticeDeck = onStartPracticeDeck,
                            onStartListenDeck = onStartListenDeck,
                            onViewCompletedCards = onViewCompletedCards,
                            onManageCards = onManageCards,
                            onRenameDeck = { showRenameDialog = it },
                            onMoveToFolder = { showMoveDeckToFolderDialog = it },
                            onExportDeck = { d ->
                                viewModel.exportDeckCsv(d.id) { csv ->
                                    importSuccessMessage = "Exported '${d.name}':\n\n$csv"
                                }
                            },
                            onDeleteDeck = { showDeleteDialog = it }
                        )
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(110.dp)) }
        }

        // Floating Action Button (+)
        FloatingActionButton(
            onClick = { showAddDialog = true },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(bottom = 88.dp, end = 20.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = "Add Deck")
        }

        // Create Folder Dialog
        if (showCreateFolderDialog) {
            var newFolderName by remember { mutableStateOf("") }
            Dialog(onDismissRequest = { showCreateFolderDialog = false }) {
                Card(shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                    Column(modifier = Modifier.padding(24.dp)) {
                        Text("Create Folder Group", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(16.dp))
                        OutlinedTextField(
                            value = newFolderName,
                            onValueChange = { newFolderName = it },
                            label = { Text("Folder Name") },
                            placeholder = { Text("e.g. Vocabulary, A1 Basics") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            TextButton(onClick = { showCreateFolderDialog = false }) { Text("Cancel") }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    if (newFolderName.isNotBlank()) {
                                        prefilledAddFolder = newFolderName.trim()
                                        showCreateFolderDialog = false
                                        showAddDialog = true
                                    }
                                }
                            ) { Text("Next: Add Deck") }
                        }
                    }
                }
            }
        }

        // Add Deck Dialog
        if (showAddDialog) {
            var deckName by remember { mutableStateOf("") }
            var folderNameInput by remember { mutableStateOf(prefilledAddFolder ?: "") }

            Dialog(onDismissRequest = {
                showAddDialog = false
                prefilledAddFolder = null
            }) {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    modifier = Modifier.fillMaxWidth().padding(16.dp)
                ) {
                    Column(modifier = Modifier.padding(24.dp)) {
                        Text("Create New Deck", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(16.dp))
                        OutlinedTextField(
                            value = deckName,
                            onValueChange = { deckName = it },
                            label = { Text("Deck Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(
                            value = folderNameInput,
                            onValueChange = { folderNameInput = it },
                            label = { Text("Folder Group (Optional)") },
                            placeholder = { Text("e.g. Vocab, Travel") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (existingFolderNames.isNotEmpty()) {
                            Text(
                                "Or pick existing folder:",
                                fontSize = 11.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 8.dp, bottom = 4.dp)
                            )
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                existingFolderNames.forEach { folder ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (folderNameInput == folder) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier.clickable { folderNameInput = folder }
                                    ) {
                                        Text(
                                            text = "📁 $folder",
                                            fontSize = 11.sp,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            TextButton(onClick = {
                                showAddDialog = false
                                prefilledAddFolder = null
                            }) { Text("Cancel") }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    if (deckName.isNotBlank()) {
                                        viewModel.createDeck(deckName, folderNameInput)
                                        showAddDialog = false
                                        prefilledAddFolder = null
                                    }
                                }
                            ) { Text("Create") }
                        }
                    }
                }
            }
        }

        // Rename Folder Dialog
        showRenameFolderDialog?.let { oldFolderName ->
            var newFolderName by remember { mutableStateOf(oldFolderName) }
            Dialog(onDismissRequest = { showRenameFolderDialog = null }) {
                Card(shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                    Column(modifier = Modifier.padding(24.dp)) {
                        Text("Rename Folder", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(16.dp))
                        OutlinedTextField(
                            value = newFolderName,
                            onValueChange = { newFolderName = it },
                            label = { Text("Folder Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            TextButton(onClick = { showRenameFolderDialog = null }) { Text("Cancel") }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    if (newFolderName.isNotBlank()) {
                                        viewModel.renameFolder(oldFolderName, newFolderName)
                                        showRenameFolderDialog = null
                                    }
                                }
                            ) { Text("Save") }
                        }
                    }
                }
            }
        }

        // Move Deck to Folder Dialog
        showMoveDeckToFolderDialog?.let { deck ->
            var customFolderName by remember { mutableStateOf(deck.folderName ?: "") }

            Dialog(onDismissRequest = { showMoveDeckToFolderDialog = null }) {
                Card(
                    shape = RoundedCornerShape(24.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Text(
                            text = "Move Deck to Folder",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = deck.name,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(bottom = 12.dp)
                        )

                        OutlinedTextField(
                            value = customFolderName,
                            onValueChange = { customFolderName = it },
                            label = { Text("Folder Name") },
                            placeholder = { Text("Enter or pick folder name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        if (existingFolderNames.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = "Existing Folders:",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Column(
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(top = 6.dp)
                            ) {
                                existingFolderNames.forEach { folder ->
                                    val isSelected = customFolderName.trim() == folder
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { customFolderName = folder }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Folder,
                                                contentDescription = null,
                                                tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = folder,
                                                fontWeight = FontWeight.Medium,
                                                fontSize = 13.sp,
                                                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(20.dp))

                        Column(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Button(
                                onClick = {
                                    viewModel.setDeckFolder(deck.id, customFolderName.ifBlank { null })
                                    showMoveDeckToFolderDialog = null
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("Save to Folder")
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (!deck.folderName.isNullOrBlank()) {
                                    TextButton(
                                        onClick = {
                                            viewModel.setDeckFolder(deck.id, null)
                                            showMoveDeckToFolderDialog = null
                                        }
                                    ) {
                                        Text("Remove from Folder", color = MaterialTheme.colorScheme.error)
                                    }
                                } else {
                                    Spacer(modifier = Modifier.width(1.dp))
                                }

                                TextButton(onClick = { showMoveDeckToFolderDialog = null }) {
                                    Text("Cancel")
                                }
                            }
                        }
                    }
                }
            }
        }

        // Manage Folder Decks Dialog (Multi-select)
        showManageFolderDecksDialog?.let { folderName ->
            ManageFolderDecksDialog(
                folderName = folderName,
                allUserDecks = userDecks,
                onDismiss = { showManageFolderDecksDialog = null },
                onApply = { newlyAdded, removed ->
                    if (newlyAdded.isNotEmpty()) {
                        viewModel.setDecksFolder(newlyAdded, folderName)
                    }
                    if (removed.isNotEmpty()) {
                        viewModel.setDecksFolder(removed, null)
                    }
                    showManageFolderDecksDialog = null
                }
            )
        }

        // Batch Organise Decks Dialog
        if (showBatchOrganiseDialog) {
            BatchOrganiseDecksDialog(
                allUserDecks = userDecks,
                existingFolders = existingFolderNames,
                onDismiss = { showBatchOrganiseDialog = false },
                onApply = { selectedDeckIds, targetFolder ->
                    viewModel.setDecksFolder(selectedDeckIds, targetFolder)
                    showBatchOrganiseDialog = false
                }
            )
        }

        // Rename Deck Dialog
        showRenameDialog?.let { deck ->
            var newName by remember { mutableStateOf(deck.name) }
            Dialog(onDismissRequest = { showRenameDialog = null }) {
                Card(shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                    Column(modifier = Modifier.padding(24.dp)) {
                        Text("Rename Deck", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(16.dp))
                        OutlinedTextField(
                            value = newName,
                            onValueChange = { newName = it },
                            label = { Text("Deck Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            TextButton(onClick = { showRenameDialog = null }) { Text("Cancel") }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    if (newName.isNotBlank()) {
                                        viewModel.renameDeck(deck.id, newName)
                                        showRenameDialog = null
                                    }
                                }
                            ) { Text("Save") }
                        }
                    }
                }
            }
        }

        // Delete Deck Dialog
        showDeleteDialog?.let { deck ->
            AlertDialog(
                onDismissRequest = { showDeleteDialog = null },
                title = { Text("Delete Deck?", fontWeight = FontWeight.Bold) },
                text = {
                    Text(
                        "Are you sure you want to delete '${deck.name}' and all its cards? This action cannot be undone.",
                        fontSize = 14.sp
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.deleteDeck(deck.id)
                            showDeleteDialog = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text("Delete Deck")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteDialog = null }) {
                        Text("Cancel")
                    }
                }
            )
        }

        // Delete Folder Dialog
        showDeleteFolderDialog?.let { folderName ->
            AlertDialog(
                onDismissRequest = { showDeleteFolderDialog = null },
                title = { Text("Delete Folder?", fontWeight = FontWeight.Bold) },
                text = {
                    Text(
                        "Are you sure you want to delete the folder '$folderName'? Decks inside will remain in your library.",
                        fontSize = 14.sp
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.deleteFolder(folderName)
                            showDeleteFolderDialog = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text("Delete Folder")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteFolderDialog = null }) {
                        Text("Cancel")
                    }
                }
            )
        }

        // CSV Import Dialog
        if (showImportDialog) {
            BatchImportCsvDialog(
                userDecks = userDecks,
                onDismiss = { showImportDialog = false },
                onSelectFile = { targetDeckId ->
                    showImportDialog = false
                    pendingTargetDeckId = targetDeckId
                    csvLauncher.launch("*/*")
                },
                onImportText = { text, targetDeckId, newDeckName ->
                    showImportDialog = false
                    viewModel.importCsvText(
                        rawText = text,
                        targetDeckId = targetDeckId,
                        newDeckName = newDeckName,
                        onSuccess = { count ->
                            importSuccessMessage = "Successfully imported $count cards!"
                        },
                        onError = { err ->
                            showCsvImportError = err
                        }
                    )
                }
            )
        }

        // Success / Error Banner Overlays
        importSuccessMessage?.let { msg ->
            Dialog(onDismissRequest = { importSuccessMessage = null }) {
                Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                    Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(40.dp))
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(msg, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(onClick = { importSuccessMessage = null }) { Text("OK") }
                    }
                }
            }
        }

        showCsvImportError?.let { err ->
            Dialog(onDismissRequest = { showCsvImportError = null }) {
                Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                    Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Import Error", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = MaterialTheme.colorScheme.onErrorContainer)
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(err, fontSize = 13.sp, color = MaterialTheme.colorScheme.onErrorContainer)
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(onClick = { showCsvImportError = null }) { Text("Close") }
                    }
                }
            }
        }

        if (showProfileSheet) {
            com.example.ui.components.UserProfileBottomSheet(
                authManager = viewModel.authManager,
                onDismissRequest = { showProfileSheet = false },
                onNavigateToStats = onNavigateToStats,
                onNavigateToSettings = onNavigateToSettings,
                onOpenLoginScreen = onOpenLoginScreen,
                onSignOut = {
                    viewModel.authManager.signOut()
                }
            )
        }
    }
}

@Composable
private fun FolderHeaderItem(
    folderName: String,
    deckCount: Int,
    isCollapsed: Boolean,
    onToggleCollapse: () -> Unit,
    onRenameFolder: () -> Unit,
    onAddDeckToFolder: () -> Unit,
    onManageDecksInFolder: () -> Unit = {},
    onDeleteFolder: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showFolderMenu by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 8.dp, bottom = 4.dp)
            .clickable { onToggleCollapse() }
    ) {
        Row(
            modifier = Modifier
                .padding(horizontal = 16.dp, vertical = 12.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = if (isCollapsed) Icons.Default.Folder else Icons.Default.FolderOpen,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = folderName,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primary
                ) {
                    Text(
                        text = "$deckCount",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Box {
                    IconButton(onClick = { showFolderMenu = true }) {
                        Icon(
                            Icons.Default.MoreVert,
                            contentDescription = "Folder Options",
                            tint = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    DropdownMenu(
                        expanded = showFolderMenu,
                        onDismissRequest = { showFolderMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Manage Decks in Folder") },
                            leadingIcon = { Icon(Icons.Default.DriveFileMove, contentDescription = null) },
                            onClick = {
                                showFolderMenu = false
                                onManageDecksInFolder()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Rename Folder") },
                            leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                            onClick = {
                                showFolderMenu = false
                                onRenameFolder()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Add New Deck to Folder") },
                            leadingIcon = { Icon(Icons.Default.Add, contentDescription = null) },
                            onClick = {
                                showFolderMenu = false
                                onAddDeckToFolder()
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Delete Folder Group") },
                            leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                            onClick = {
                                showFolderMenu = false
                                onDeleteFolder()
                            }
                        )
                    }
                }

                Icon(
                    imageVector = if (isCollapsed) Icons.AutoMirrored.Filled.KeyboardArrowRight else Icons.Default.KeyboardArrowDown,
                    contentDescription = if (isCollapsed) "Expand" else "Collapse",
                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }
    }
}

@Composable
private fun DeckCardItem(
    deck: DeckEntity,
    viewModel: DeckViewModel,
    onOpenDeckDetail: (Long) -> Unit,
    onStartPracticeDeck: (Long, String) -> Unit,
    onStartListenDeck: (Long, String) -> Unit,
    onViewCompletedCards: (Long) -> Unit,
    onManageCards: (Long, String) -> Unit,
    onRenameDeck: (DeckEntity) -> Unit,
    onMoveToFolder: (DeckEntity) -> Unit,
    onExportDeck: (DeckEntity) -> Unit,
    onDeleteDeck: (DeckEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val statsFlow = remember(deck.id) { viewModel.getDeckStats(deck.id) }
    val stats by statsFlow.collectAsState()
    val total = stats.total
    val learned = stats.learned
    val progress = if (total > 0) learned.toFloat() / total.toFloat() else 0f

    var showMenu by remember { mutableStateOf(false) }

    val palette = remember {
        listOf(
            Color(0xFF7C3AED), // Purple
            Color(0xFF4F46E5), // Indigo
            Color(0xFF0D9488), // Teal
            Color(0xFF2563EB), // Blue
            Color(0xFFE11D48), // Rose
            Color(0xFFD97706)  // Amber
        )
    }
    val deckColor = remember(deck.id) { palette[(deck.id % palette.size).toInt()] }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp)
            .clickable {
                viewModel.markDeckOpened(deck.id)
                onOpenDeckDetail(deck.id)
            }
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Left accent bar
                Box(
                    modifier = Modifier
                        .width(4.dp)
                        .height(44.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(deckColor)
                )

                Spacer(modifier = Modifier.width(12.dp))

                // Circular Progress Ring
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(46.dp)
                ) {
                    CircularProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxSize(),
                        color = deckColor,
                        trackColor = deckColor.copy(alpha = 0.15f),
                        strokeWidth = 4.dp
                    )
                    Text(
                        text = "${(progress * 100).toInt()}%",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                // Center deck details
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = deck.name,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    val estimatedChapters = if (total == 0) 0 else (total + 19) / 20
                    Text(
                        text = "$total Cards · $estimatedChapters Chapter${if (estimatedChapters != 1) "s" else ""} · $learned Learnt",
                        fontSize = 11.5.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Action buttons
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        onClick = {
                            viewModel.markDeckOpened(deck.id)
                            onStartPracticeDeck(deck.id, deck.name)
                        },
                        shape = CircleShape,
                        color = Color(0xFF7C3AED), // var(--purple-600) play button
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = "Practice",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Surface(
                        onClick = {
                            viewModel.markDeckOpened(deck.id)
                            onStartListenDeck(deck.id, deck.name)
                        },
                        shape = CircleShape,
                        color = Color.Transparent,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.size(36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Default.Headphones,
                                contentDescription = "Listen",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    Box {
                        IconButton(
                            onClick = { showMenu = true },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = "Menu",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        DropdownMenu(
                            expanded = showMenu,
                            onDismissRequest = { showMenu = false }
                        ) {
                            DropdownMenuItem(
                                text = { Text("Manage / Delete Cards") },
                                leadingIcon = { Icon(Icons.Default.FormatListBulleted, contentDescription = null) },
                                onClick = {
                                    showMenu = false
                                    onManageCards(deck.id, deck.name)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Move to Folder") },
                                leadingIcon = { Icon(Icons.Default.DriveFileMove, contentDescription = null) },
                                onClick = {
                                    showMenu = false
                                    onMoveToFolder(deck)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Rename Deck") },
                                leadingIcon = { Icon(Icons.Default.Edit, contentDescription = null) },
                                onClick = {
                                    showMenu = false
                                    onRenameDeck(deck)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("View Mastered Cards") },
                                leadingIcon = { Icon(Icons.Default.CheckCircle, contentDescription = null) },
                                onClick = {
                                    showMenu = false
                                    onViewCompletedCards(deck.id)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Export Deck to CSV") },
                                leadingIcon = { Icon(Icons.Default.FileDownload, contentDescription = null) },
                                onClick = {
                                    showMenu = false
                                    onExportDeck(deck)
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Delete Deck") },
                                leadingIcon = { Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                                onClick = {
                                    showMenu = false
                                    onDeleteDeck(deck)
                                }
                            )
                        }
                    }
                }
            }

            // Bottom progress bar
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp),
                color = deckColor,
                trackColor = deckColor.copy(alpha = 0.15f)
            )
        }
    }
}

@Composable
fun BatchImportCsvDialog(
    userDecks: List<DeckEntity>,
    onDismiss: () -> Unit,
    onSelectFile: (targetDeckId: Long?) -> Unit,
    onImportText: (text: String, targetDeckId: Long?, newDeckName: String) -> Unit
) {
    var selectedTab by remember { mutableStateOf(0) } // 0: Paste Text, 1: File Picker
    var rawText by remember { mutableStateOf("") }
    var selectedDeckId by remember { mutableStateOf<Long?>(null) } // null = New Deck
    var newDeckName by remember { mutableStateOf("Imported Deck") }

    val parsedPreview = remember(rawText) {
        if (rawText.isBlank()) emptyList()
        else com.example.utils.CsvParser.parseCsvText(rawText, 0)
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = androidx.compose.ui.window.DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .padding(vertical = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Batch Import Flashcards",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Text("✕", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Format Guidance
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "💡 Supported Formats (CSV / TSV):",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "• 2 Cols: German, English\n• 3 Cols: German Q, German A, English A\n• 4 Cols: German Q, English Q, German A, English A",
                            fontSize = 10.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Target Deck Selection
                Text("Target Deck:", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        onClick = { selectedDeckId = null },
                        shape = RoundedCornerShape(16.dp),
                        color = if (selectedDeckId == null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                    ) {
                        Text(
                            text = "+ New Deck",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            color = if (selectedDeckId == null) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }

                    userDecks.forEach { deck ->
                        Surface(
                            onClick = { selectedDeckId = deck.id },
                            shape = RoundedCornerShape(16.dp),
                            color = if (selectedDeckId == deck.id) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = deck.name,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                color = if (selectedDeckId == deck.id) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                if (selectedDeckId == null) {
                    OutlinedTextField(
                        value = newDeckName,
                        onValueChange = { newDeckName = it },
                        label = { Text("New Deck Name") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Import Method Tabs
                Row(modifier = Modifier.fillMaxWidth()) {
                    TextButton(
                        onClick = { selectedTab = 0 },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Paste Text", fontWeight = if (selectedTab == 0) FontWeight.Bold else FontWeight.Normal)
                    }
                    TextButton(
                        onClick = { selectedTab = 1 },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Pick File", fontWeight = if (selectedTab == 1) FontWeight.Bold else FontWeight.Normal)
                    }
                }

                if (selectedTab == 0) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        TextButton(
                            onClick = {
                                rawText = """
Guten Morgen, Good morning
Danke schön, Thank you very much
Wie geht es Ihnen?, How are you?
Tschüss, Goodbye
Ein Bier bitte, A beer please
Auf Wiedersehen, See you again
                                """.trimIndent()
                            }
                        ) {
                            Text("Load Sample CSV", fontSize = 11.sp)
                        }
                    }

                    OutlinedTextField(
                        value = rawText,
                        onValueChange = { rawText = it },
                        placeholder = { Text("Paste CSV or Tab-separated cards here...") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(130.dp),
                        maxLines = 6
                    )

                    if (parsedPreview.isNotEmpty()) {
                        val totalCardsCount = parsedPreview.size
                        val estimatedChapters = (totalCardsCount + 19) / 20
                        Column(modifier = Modifier.padding(top = 8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Preview: $totalCardsCount cards • ~$estimatedChapters chapters",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text("First 5 rows", fontSize = 10.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }

                            Spacer(modifier = Modifier.height(4.dp))

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(8.dp)) {
                                    parsedPreview.take(5).forEachIndexed { index, card ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 2.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                text = "${index + 1}. ${card.germanQuestion}",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(
                                                text = card.englishAnswer.ifBlank { card.germanAnswer },
                                                fontSize = 11.sp,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Button(
                            onClick = { onSelectFile(selectedDeckId) },
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            Icon(Icons.Default.FileUpload, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Choose .CSV / .TXT File(s)")
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    Spacer(modifier = Modifier.width(8.dp))
                    if (selectedTab == 0) {
                        Button(
                            onClick = {
                                if (rawText.isNotBlank()) {
                                    onImportText(rawText, selectedDeckId, newDeckName)
                                }
                            },
                            enabled = rawText.isNotBlank() && parsedPreview.isNotEmpty()
                        ) {
                            Text("Import (${parsedPreview.size})")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HomeStatCard(
    label: String,
    value: String,
    icon: ImageVector,
    color: Color,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = label,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    color = color
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = color.copy(alpha = 0.12f),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = label,
                            tint = color,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                fontSize = 24.sp,
                fontWeight = FontWeight.Black,
                color = color
            )
        }
    }
}

@Composable
fun SpecialDeckCard(
    title: String,
    count: Int,
    icon: ImageVector,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier.clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = color.copy(alpha = 0.15f),
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(imageVector = icon, contentDescription = title, tint = color, modifier = Modifier.size(20.dp))
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(text = title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    Text(text = "$count Cards", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .align(Alignment.BottomCenter)
                    .background(
                        color = color,
                        shape = RoundedCornerShape(bottomStart = 16.dp, bottomEnd = 16.dp)
                    )
            )
        }
    }
}

@Composable
fun ManageFolderDecksDialog(
    folderName: String,
    allUserDecks: List<DeckEntity>,
    onDismiss: () -> Unit,
    onApply: (newlyAddedIds: List<Long>, removedIds: List<Long>) -> Unit
) {
    val initialInFolder = remember(allUserDecks, folderName) {
        allUserDecks.filter { it.folderName == folderName }.map { it.id }.toSet()
    }
    var selectedIds by remember { mutableStateOf(initialInFolder) }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Manage Folder Decks",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "📁 $folderName",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Text("✕", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Text(
                    text = "Select decks to include in this folder:",
                    fontSize = 12.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(8.dp))

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .heightIn(max = 280.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    allUserDecks.forEach { deck ->
                        val isChecked = selectedIds.contains(deck.id)
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isChecked) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedIds = if (isChecked) selectedIds - deck.id else selectedIds + deck.id
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = isChecked,
                                    onCheckedChange = { checked ->
                                        selectedIds = if (checked == true) selectedIds + deck.id else selectedIds - deck.id
                                    }
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = deck.name,
                                        fontWeight = FontWeight.SemiBold,
                                        fontSize = 13.5.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (deck.folderName != null && deck.folderName != folderName) {
                                        Text(
                                            text = "Currently in: ${deck.folderName}",
                                            fontSize = 11.sp,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            val newlyAdded = selectedIds.filter { !initialInFolder.contains(it) }
                            val removed = initialInFolder.filter { !selectedIds.contains(it) }
                            onApply(newlyAdded, removed)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Apply Changes (${selectedIds.size})")
                    }

                    TextButton(
                        onClick = onDismiss,
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Cancel")
                    }
                }
            }
        }
    }
}

@Composable
fun BatchOrganiseDecksDialog(
    allUserDecks: List<DeckEntity>,
    existingFolders: List<String>,
    onDismiss: () -> Unit,
    onApply: (selectedDeckIds: List<Long>, targetFolder: String?) -> Unit
) {
    var selectedDeckIds by remember { mutableStateOf(emptySet<Long>()) }
    var targetFolderName by remember { mutableStateOf("") }

    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .padding(20.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Batch Move Decks",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = onDismiss, modifier = Modifier.size(28.dp)) {
                        Text("✕", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                OutlinedTextField(
                    value = targetFolderName,
                    onValueChange = { targetFolderName = it },
                    label = { Text("Target Folder Name") },
                    placeholder = { Text("Type new or pick existing folder below") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                if (existingFolders.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Existing Folders:", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        existingFolders.forEach { folder ->
                            val isSelected = targetFolderName.trim() == folder
                            Surface(
                                onClick = { targetFolderName = folder },
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    text = folder,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Select Decks (${selectedDeckIds.size} selected):",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )

                    TextButton(
                        onClick = {
                            selectedDeckIds = if (selectedDeckIds.size == allUserDecks.size) emptySet()
                            else allUserDecks.map { it.id }.toSet()
                        }
                    ) {
                        Text(
                            text = if (selectedDeckIds.size == allUserDecks.size) "Deselect All" else "Select All",
                            fontSize = 11.sp
                        )
                    }
                }

                Column(
                    modifier = Modifier.heightIn(max = 200.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    allUserDecks.forEach { deck ->
                        val isChecked = selectedDeckIds.contains(deck.id)
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (isChecked) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else MaterialTheme.colorScheme.surfaceVariant,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    selectedDeckIds = if (isChecked) selectedDeckIds - deck.id else selectedDeckIds + deck.id
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = isChecked,
                                    onCheckedChange = { checked ->
                                        selectedDeckIds = if (checked == true) selectedDeckIds + deck.id else selectedDeckIds - deck.id
                                    }
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = deck.name,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                if (deck.folderName != null) {
                                    Text(
                                        text = deck.folderName,
                                        fontSize = 10.5.sp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = {
                            if (selectedDeckIds.isNotEmpty()) {
                                onApply(selectedDeckIds.toList(), targetFolderName.ifBlank { null })
                            }
                        },
                        enabled = selectedDeckIds.isNotEmpty(),
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Move Selected (${selectedDeckIds.size})")
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = {
                                if (selectedDeckIds.isNotEmpty()) {
                                    onApply(selectedDeckIds.toList(), null)
                                }
                            },
                            enabled = selectedDeckIds.isNotEmpty()
                        ) {
                            Text(
                                text = "Remove from Folders",
                                color = if (selectedDeckIds.isNotEmpty()) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.38f),
                                fontSize = 12.sp
                            )
                        }

                        TextButton(onClick = onDismiss) {
                            Text("Cancel")
                        }
                    }
                }
            }
        }
    }
}
