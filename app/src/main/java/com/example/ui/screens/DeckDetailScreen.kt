package com.example.ui.screens

import android.content.Context
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.CardStatus
import com.example.data.model.FlashcardEntity
import com.example.ui.viewmodel.DeckViewModel
import com.example.ui.viewmodel.ListenViewModel
import com.example.ui.viewmodel.PracticeViewModel
import com.example.ui.viewmodel.SettingsViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeckDetailScreen(
    deckId: Long,
    viewModel: DeckViewModel,
    settingsViewModel: SettingsViewModel,
    practiceViewModel: PracticeViewModel,
    listenViewModel: ListenViewModel,
    onNavigateBack: () -> Unit,
    onStartPracticeChapter: (Long, Int, String) -> Unit,
    onStartListenChapter: (Long, Int, String) -> Unit,
    onStartPracticeDeck: (Long, String) -> Unit,
    onManageCards: (Long, String) -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val prefs = remember { context.getSharedPreferences("deck_detail_prefs", Context.MODE_PRIVATE) }

    val userDecks by viewModel.userDecks.collectAsState()
    val deck = userDecks.find { it.id == deckId }
    val deckName = deck?.name ?: "Deck Details"

    val cardsState by viewModel.getCardsForDeck(deckId).collectAsState()
    val settingsState by settingsViewModel.uiState.collectAsState()
    val learnedCards = remember(cardsState) { cardsState.count { it.status == CardStatus.LEARNED } }

    var isOrganizing by remember { mutableStateOf(false) }

    // Auto-generate chapters if needed
    LaunchedEffect(deckId) {
        val wasGenerated = viewModel.autoGenerateChaptersIfNeeded(deckId, settingsState.cardsPerChapter)
        if (wasGenerated) {
            isOrganizing = true
            delay(1000)
            isOrganizing = false
        }
    }

    // Persisted expand/collapse map per chapter
    val expandedChapters = remember { mutableStateMapOf<Int, Boolean>() }

    // Dialog & sheet states
    var showMenuSheet by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var exportedCsvText by remember { mutableStateOf("") }
    var selectedCardForPreview by remember { mutableStateOf<FlashcardEntity?>(null) }
    var editingChapterIndex by remember { mutableStateOf<Int?>(null) }
    var editingChapterName by remember { mutableStateOf("") }

    Scaffold(
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(MaterialTheme.colorScheme.surface)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Text(
                        text = deckName,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )

                    IconButton(onClick = { showMenuSheet = true }) {
                        Icon(
                            imageVector = Icons.Default.MoreVert,
                            contentDescription = "Options",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                // Overall Deck Progress Bar & Summary Header
                val totalCards = cardsState.size
                val overallProgress = if (totalCards > 0) learnedCards.toFloat() / totalCards.toFloat() else 0f

                val groupedChapters = remember(cardsState) {
                    cardsState.groupBy { it.chapterIndex }.toSortedMap()
                }
                val chaptersCount = groupedChapters.size

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Thin progress bar
                    LinearProgressIndicator(
                        progress = { overallProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp)),
                        color = Color(0xFF7C3AED), // Purple fill
                        trackColor = MaterialTheme.colorScheme.surfaceVariant
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "$totalCards Cards · $chaptersCount Chapters · $learnedCards Learned",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                        if (learnedCards > 0) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFF10B981).copy(alpha = 0.15f),
                                modifier = Modifier.clickable {
                                    practiceViewModel.loadSpecialDeckForPractice("COMPLETED", "Learned Cards ($deckName)")
                                    onStartPracticeDeck(deckId, "Learned Cards ($deckName)")
                                }
                            ) {
                                Text(
                                    text = "▶ Practice ($learnedCards)",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF047857),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        if (isOrganizing) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(4) {
                    com.example.ui.components.ChapterSkeletonItem()
                }
            }
        } else if (cardsState.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "No cards in this deck",
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedButton(onClick = { onManageCards(deckId, deckName) }) {
                        Text("Add or Import Cards")
                    }
                }
            }
        } else {
            val groupedChapters = remember(cardsState) {
                cardsState.groupBy { it.chapterIndex }.toSortedMap()
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                groupedChapters.forEach { (chIndex, chCards) ->
                    val chTotal = chCards.size
                    val chLearned = chCards.count { it.status == CardStatus.LEARNED }
                    val chSeen = chCards.count { it.status == CardStatus.IN_PROGRESS }
                    val chUntouched = chCards.count { it.status == CardStatus.UNTOUCHED }
                    val chProgress = if (chTotal > 0) chLearned.toFloat() / chTotal.toFloat() else 0f

                    val customName = chCards.firstOrNull { !it.chapterName.isNullOrBlank() }?.chapterName
                    val chTitle = customName ?: "Chapter ${chIndex + 1}"

                    // Accent Bar Color: grey if 0%, amber if 1-99%, green if 100%
                    val accentColor = when {
                        chLearned == chTotal && chTotal > 0 -> Color(0xFF10B981) // Green
                        chLearned > 0 || chSeen > 0 -> Color(0xFFF59E0B) // Amber
                        else -> Color(0xFF94A3B8) // Grey
                    }

                    // Check expand state
                    val prefKey = "chapter_expanded_${deckId}_${chIndex}"
                    val isExpanded = expandedChapters.getOrPut(chIndex) {
                        prefs.getBoolean(prefKey, false)
                    }

                    item(key = "chapter_$chIndex") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 4.dp)
                        ) {
                            // Chapter Row Header Box (Height: 72px)
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(72.dp)
                                    .clickable {
                                        val newExpanded = !isExpanded
                                        expandedChapters[chIndex] = newExpanded
                                        prefs.edit().putBoolean(prefKey, newExpanded).apply()
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize(),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Left accent bar (4px wide)
                                    Box(
                                        modifier = Modifier
                                            .width(4.dp)
                                            .fillMaxHeight()
                                            .background(
                                                color = accentColor,
                                                shape = RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp)
                                            )
                                    )

                                    Spacer(modifier = Modifier.width(12.dp))

                                    if (editingChapterIndex == chIndex) {
                                        Row(
                                            modifier = Modifier
                                                .weight(1f)
                                                .padding(end = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            androidx.compose.material3.OutlinedTextField(
                                                value = editingChapterName,
                                                onValueChange = { editingChapterName = it },
                                                singleLine = true,
                                                modifier = Modifier.weight(1f),
                                                textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp)
                                            )
                                            IconButton(
                                                onClick = {
                                                    if (editingChapterName.isNotBlank()) {
                                                        viewModel.renameChapter(deckId, chIndex, editingChapterName)
                                                    }
                                                    editingChapterIndex = null
                                                },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(Icons.Default.Check, contentDescription = "Confirm", tint = Color(0xFF10B981))
                                            }
                                            IconButton(
                                                onClick = { editingChapterIndex = null },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(Icons.Default.Close, contentDescription = "Cancel", tint = Color(0xFFEF4444))
                                            }
                                        }
                                    } else {
                                        // Chapter Number + Name + Mini Progress Bar
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Text(
                                                text = chTitle,
                                                fontSize = 14.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = MaterialTheme.colorScheme.onSurface,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )

                                            Spacer(modifier = Modifier.height(6.dp))

                                            // Mini progress bar 120px wide x 4px tall
                                            LinearProgressIndicator(
                                                progress = { chProgress },
                                                modifier = Modifier
                                                    .width(120.dp)
                                                    .height(4.dp)
                                                    .clip(RoundedCornerShape(2.dp)),
                                                color = accentColor,
                                                trackColor = accentColor.copy(alpha = 0.15f)
                                            )
                                        }

                                        Spacer(modifier = Modifier.width(4.dp))

                                        // Three small stat chips stacked / side-by-side: ✅ 5 👁️ 3 ⬜ 12
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            ChapterStatChip(text = "✅ $chLearned", color = Color(0xFF10B981))
                                            ChapterStatChip(text = "👁️ $chSeen", color = Color(0xFFF59E0B))
                                            ChapterStatChip(text = "⬜ $chUntouched", color = Color(0xFF94A3B8))
                                        }

                                        // Pencil Icon button
                                        IconButton(
                                            onClick = {
                                                editingChapterIndex = chIndex
                                                editingChapterName = chTitle
                                            },
                                            modifier = Modifier.size(28.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Edit,
                                                contentDescription = "Rename Chapter",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        }

                                        // Chevron Icon ▶ or ▼
                                        Icon(
                                            imageVector = Icons.Default.KeyboardArrowDown,
                                            contentDescription = if (isExpanded) "Collapse" else "Expand",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier
                                                .padding(end = 8.dp)
                                                .size(20.dp)
                                                .rotate(if (isExpanded) 180f else 0f)
                                        )
                                    }
                                }
                            }

                            // Chapter Action Buttons (▶ Practice & 🎧 Listen)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp, bottom = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { onStartPracticeChapter(deckId, chIndex, chTitle) },
                                    border = BorderStroke(1.dp, Color(0xFF7C3AED)),
                                    shape = RoundedCornerShape(20.dp),
                                    modifier = Modifier.height(32.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.PlayArrow,
                                        contentDescription = null,
                                        tint = Color(0xFF7C3AED),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text(
                                        text = "▶ Practice",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFF7C3AED)
                                    )
                                }

                                OutlinedButton(
                                    onClick = { onStartListenChapter(deckId, chIndex, chTitle) },
                                    border = BorderStroke(1.dp, Color(0xFF0D9488)),
                                    shape = RoundedCornerShape(20.dp),
                                    modifier = Modifier.height(32.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
                                ) {
                                    Text(
                                        text = "🎧 Listen",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFF0D9488)
                                    )
                                }
                            }

                            // Chapter Completion Celebration Banner
                            if (chLearned == chTotal && chTotal > 0) {
                                val nextChIndex = chIndex + 1
                                val hasNextChapter = groupedChapters.containsKey(nextChIndex)
                                val nextTitle = groupedChapters[nextChIndex]?.firstOrNull { !it.chapterName.isNullOrBlank() }?.chapterName ?: "Chapter ${nextChIndex + 1}"

                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color(0xFF10B981).copy(alpha = 0.12f),
                                    border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.3f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = "🎉 $chTitle complete!" + if (hasNextChapter) " Next up: $nextTitle" else "",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = Color(0xFF065F46),
                                            modifier = Modifier.weight(1f)
                                        )

                                        if (hasNextChapter) {
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Surface(
                                                onClick = { onStartPracticeChapter(deckId, nextChIndex, nextTitle) },
                                                shape = RoundedCornerShape(16.dp),
                                                color = Color(0xFF10B981)
                                            ) {
                                                Text(
                                                    text = "Start Next Chapter",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Expanded Card List
                            AnimatedVisibility(
                                visible = isExpanded,
                                enter = fadeIn() + expandVertically(),
                                exit = fadeOut() + shrinkVertically()
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = 4.dp)
                                ) {
                                    chCards.forEachIndexed { cardIdx, card ->
                                        Surface(
                                            onClick = { selectedCardForPreview = card },
                                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(56.dp)
                                                .padding(vertical = 2.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .padding(horizontal = 12.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                // German Question text
                                                Text(
                                                    text = card.germanQuestion,
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Medium,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )

                                                Spacer(modifier = Modifier.width(8.dp))

                                                // Flag icons if set
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    if (card.isFavorite) Text("⭐", fontSize = 11.sp)
                                                    if (card.isBookmarked) Text("❤️", fontSize = 11.sp)
                                                    if (card.isRemember) Text("🔖", fontSize = 11.sp)
                                                    if (card.isRecallDaily) Text("🔁", fontSize = 11.sp)
                                                }

                                                Spacer(modifier = Modifier.width(8.dp))

                                                // Card Status Chip
                                                StatusChip(status = card.status)
                                            }
                                        }

                                        if (cardIdx < chCards.size - 1) {
                                            HorizontalDivider(
                                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.3f),
                                                thickness = 1.dp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    Spacer(modifier = Modifier.height(48.dp))
                }
            }
        }
    }

    // Three-Dot Menu Bottom Sheet
    if (showMenuSheet) {
        ModalBottomSheet(
            onDismissRequest = { showMenuSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp)
            ) {
                Text(
                    text = deckName,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(16.dp))

                // Rename Deck
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            showMenuSheet = false
                            showRenameDialog = true
                        }
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(16.dp))
                    Text("Rename Deck", fontSize = 15.sp, fontWeight = FontWeight.Medium)
                }

                // Delete Deck
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            showMenuSheet = false
                            showDeleteDialog = true
                        }
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Delete, contentDescription = null, tint = MaterialTheme.colorScheme.error)
                    Spacer(modifier = Modifier.width(16.dp))
                    Text("Delete Deck", fontSize = 15.sp, fontWeight = FontWeight.Medium, color = MaterialTheme.colorScheme.error)
                }

                // Export CSV
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            showMenuSheet = false
                            viewModel.exportDeckCsv(deckId) { csv ->
                                exportedCsvText = csv
                                showExportDialog = true
                            }
                        }
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                    Spacer(modifier = Modifier.width(16.dp))
                    Text("Export CSV", fontSize = 15.sp, fontWeight = FontWeight.Medium)
                }

                // Manage Cards
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            showMenuSheet = false
                            onManageCards(deckId, deckName)
                        }
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.List, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                    Spacer(modifier = Modifier.width(16.dp))
                    Text("Manage Cards & Chapters", fontSize = 15.sp, fontWeight = FontWeight.Medium)
                }

                if (learnedCards > 0) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                showMenuSheet = false
                                practiceViewModel.loadSpecialDeckForPractice("COMPLETED", "Learned Cards ($deckName)")
                                onStartPracticeDeck(deckId, "Learned Cards ($deckName)")
                            }
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF10B981))
                        Spacer(modifier = Modifier.width(16.dp))
                        Text("Practice Learnt Cards ($learnedCards)", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color(0xFF047857))
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }

    // Rename Deck Dialog
    if (showRenameDialog) {
        var newDeckNameText by remember { mutableStateOf(deckName) }
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            title = { Text("Rename Deck") },
            text = {
                OutlinedTextField(
                    value = newDeckNameText,
                    onValueChange = { newDeckNameText = it },
                    label = { Text("Deck Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (newDeckNameText.isNotBlank()) {
                            viewModel.renameDeck(deckId, newDeckNameText.trim())
                        }
                        showRenameDialog = false
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Delete Deck Confirmation Dialog
    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete '$deckName'?") },
            text = { Text("Are you sure you want to delete this deck and all of its cards? This action cannot be undone.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteDeck(deckId)
                        showDeleteDialog = false
                        onNavigateBack()
                    }
                ) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    // Export CSV Dialog
    if (showExportDialog) {
        AlertDialog(
            onDismissRequest = { showExportDialog = false },
            title = { Text("Exported Deck CSV") },
            text = {
                Column {
                    Text(
                        text = "Copy or share the CSV data below:",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp)
                            .padding(2.dp)
                    ) {
                        LazyColumn(modifier = Modifier.padding(8.dp)) {
                            item {
                                Text(
                                    text = exportedCsvText,
                                    fontSize = 11.sp,
                                    fontFamily = androidx.compose.ui.text.font.FontFamily.Monospace
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? android.content.ClipboardManager
                        val clip = android.content.ClipData.newPlainText("Deck CSV", exportedCsvText)
                        clipboard?.setPrimaryClip(clip)
                        Toast.makeText(context, "CSV copied to clipboard", Toast.LENGTH_SHORT).show()
                        showExportDialog = false
                    }
                ) {
                    Text("Copy CSV")
                }
            },
            dismissButton = {
                TextButton(onClick = { showExportDialog = false }) {
                    Text("Close")
                }
            }
        )
    }

    // Single Card Detail Preview Sheet
    selectedCardForPreview?.let { card ->
        ModalBottomSheet(
            onDismissRequest = { selectedCardForPreview = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Card Preview",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    StatusChip(status = card.status)
                }

                Spacer(modifier = Modifier.height(16.dp))

                // German
                Text("GERMAN", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF7C3AED))
                Text(
                    text = card.germanQuestion,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(top = 2.dp)
                )
                if (card.germanAnswer.isNotBlank()) {
                    Text(
                        text = card.germanAnswer,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }

                Spacer(modifier = Modifier.height(16.dp))

                // English
                Text("ENGLISH", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0D9488))
                Text(
                    text = card.englishQuestion,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(top = 2.dp)
                )
                if (card.englishAnswer.isNotBlank()) {
                    Text(
                        text = card.englishAnswer,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Flags toggles
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    IconButton(
                        onClick = {
                            val updated = card.copy(isFavorite = !card.isFavorite)
                            viewModel.updateCard(updated)
                            selectedCardForPreview = updated
                        }
                    ) {
                        Icon(
                            imageVector = if (card.isFavorite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Favorite",
                            tint = if (card.isFavorite) Color(0xFFE11D48) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    IconButton(
                        onClick = {
                            val updated = card.copy(isBookmarked = !card.isBookmarked)
                            viewModel.updateCard(updated)
                            selectedCardForPreview = updated
                        }
                    ) {
                        Icon(
                            imageVector = if (card.isBookmarked) Icons.Default.Bookmark else Icons.Default.BookmarkBorder,
                            contentDescription = "Bookmark",
                            tint = if (card.isBookmarked) Color(0xFF2563EB) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    IconButton(
                        onClick = {
                            val updated = card.copy(isRemember = !card.isRemember)
                            viewModel.updateCard(updated)
                            selectedCardForPreview = updated
                        }
                    ) {
                        Icon(
                            imageVector = if (card.isRemember) Icons.Default.Star else Icons.Outlined.Star,
                            contentDescription = "Remember",
                            tint = if (card.isRemember) Color(0xFFD97706) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    IconButton(
                        onClick = {
                            val updated = card.copy(isRecallDaily = !card.isRecallDaily)
                            viewModel.updateCard(updated)
                            selectedCardForPreview = updated
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = "Recall Daily",
                            tint = if (card.isRecallDaily) Color(0xFF7C3AED) else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun ChapterStatChip(text: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = color.copy(alpha = 0.12f),
        modifier = Modifier.padding(horizontal = 2.dp)
    ) {
        Text(
            text = text,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            color = color,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}

@Composable
fun StatusChip(status: CardStatus) {
    val (bgColor, textColor, label) = when (status) {
        CardStatus.LEARNED -> Triple(Color(0xFFD1FAE5), Color(0xFF065F46), "Learned")
        CardStatus.IN_PROGRESS -> Triple(Color(0xFFFEF3C7), Color(0xFF92400E), "Seen")
        CardStatus.UNTOUCHED -> Triple(Color(0xFFF1F5F9), Color(0xFF475569), "Untouched")
    }

    Surface(
        shape = RoundedCornerShape(12.dp),
        color = bgColor
    ) {
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = textColor,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}
