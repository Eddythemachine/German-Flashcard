package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Headphones
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.data.model.FlashcardEntity
import com.example.data.model.CardStatus
import com.example.ui.viewmodel.DeckViewModel

enum class CardFilterOption(val label: String) {
    ALL("All Cards"),
    UNTOUCHED("Untouched Only"),
    SEEN("Seen Only"),
    LEARNED("Learned Only"),
    BOOKMARKED("Bookmarked"),
    FAVORITES("Favorites"),
    RECALL_DAILY("Recall Daily"),
    REMEMBER("Remember")
}

@Composable
fun ManageDeckCardsScreen(
    deckId: Long,
    deckName: String,
    viewModel: DeckViewModel,
    onBackClicked: () -> Unit,
    onPracticeChapter: (Long, Int, String) -> Unit = { _, _, _ -> },
    onListenChapter: (Long, Int, String) -> Unit = { _, _, _ -> },
    accordionModeSingle: Boolean = true,
    modifier: Modifier = Modifier
) {
    val cardsFlow = remember(deckId) { viewModel.getCardsForDeck(deckId) }
    val cards by cardsFlow.collectAsState()

    var searchQuery by remember { mutableStateOf("") }
    var debouncedSearchQuery by remember { mutableStateOf("") }

    androidx.compose.runtime.LaunchedEffect(searchQuery) {
        kotlinx.coroutines.delay(300)
        debouncedSearchQuery = searchQuery.trim()
    }

    var selectedFilter by remember { mutableStateOf(CardFilterOption.ALL) }
    var showFilterDropdown by remember { mutableStateOf(false) }

    var isReorganizeMode by remember { mutableStateOf(false) }
    var isMultiSelectMode by remember { mutableStateOf(false) }
    val selectedCardIds = remember { mutableStateListOf<Long>() }
    var showConfirmDeleteDialog by remember { mutableStateOf(false) }
    var singleCardToDelete by remember { mutableStateOf<FlashcardEntity?>(null) }
    var chapterToDelete by remember { mutableStateOf<Pair<Int, String>?>(null) }

    // Rename Chapter state
    var chapterToRename by remember { mutableStateOf<Pair<Int, String>?>(null) }
    var renameChapterText by remember { mutableStateOf("") }

    // Move Card state
    var cardToMove by remember { mutableStateOf<FlashcardEntity?>(null) }

    // Single Card Review Dialog
    var selectedCardForDetail by remember { mutableStateOf<FlashcardEntity?>(null) }

    // Expanded states for chapters
    val expandedChapters = remember { mutableStateMapOf<Int, Boolean>() }

    val filteredCards = remember(cards, debouncedSearchQuery, selectedFilter) {
        cards.filter { card ->
            val matchesSearch = if (debouncedSearchQuery.isBlank()) true else {
                card.germanQuestion.contains(debouncedSearchQuery, ignoreCase = true) ||
                card.englishQuestion.contains(debouncedSearchQuery, ignoreCase = true) ||
                card.germanAnswer.contains(debouncedSearchQuery, ignoreCase = true) ||
                card.englishAnswer.contains(debouncedSearchQuery, ignoreCase = true)
            }
            val matchesFilter = when (selectedFilter) {
                CardFilterOption.ALL -> true
                CardFilterOption.UNTOUCHED -> card.status == CardStatus.UNTOUCHED && card.intervalDays == 0
                CardFilterOption.SEEN -> (card.status == CardStatus.IN_PROGRESS || (card.intervalDays in 1..20)) && card.status != CardStatus.LEARNED
                CardFilterOption.LEARNED -> card.status == CardStatus.LEARNED || card.intervalDays >= 21
                CardFilterOption.BOOKMARKED -> card.isBookmarked
                CardFilterOption.FAVORITES -> card.isFavorite
                CardFilterOption.RECALL_DAILY -> card.isRecallDaily
                CardFilterOption.REMEMBER -> card.isRemember
            }
            matchesSearch && matchesFilter
        }
    }

    val chaptersMap = remember(filteredCards) {
        filteredCards.groupBy { it.chapterIndex }.toSortedMap()
    }

    val allChapterIndices = remember(cards) {
        val indices = cards.map { it.chapterIndex }.toSet()
        if (indices.isEmpty()) listOf(0) else indices.sorted()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(16.dp)
        ) {
            // Header Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBackClicked) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Column(modifier = Modifier.padding(start = 4.dp)) {
                        Text(
                            text = deckName,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onBackground,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${cards.size} Cards • ${allChapterIndices.size} Chapters",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Reorganise Toggle Button
                    OutlinedButton(
                        onClick = { isReorganizeMode = !isReorganizeMode },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(36.dp),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (isReorganizeMode) MaterialTheme.colorScheme.primaryContainer else Color.Transparent
                        )
                    ) {
                        Icon(Icons.Default.SwapVert, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(if (isReorganizeMode) "Done" else "Reorganise", fontSize = 12.sp)
                    }

                    if (cards.isNotEmpty() && !isReorganizeMode) {
                        Spacer(modifier = Modifier.width(4.dp))
                        TextButton(
                            onClick = {
                                isMultiSelectMode = !isMultiSelectMode
                                if (!isMultiSelectMode) selectedCardIds.clear()
                            }
                        ) {
                            Text(
                                text = if (isMultiSelectMode) "Cancel" else "Select",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Search Bar & Filter Dropdown
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search cards or chapters...") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(16.dp)
                )

                // Filter Dropdown Button
                Box {
                    IconButton(
                        onClick = { showFilterDropdown = true },
                        modifier = Modifier
                            .size(52.dp)
                            .background(
                                color = if (selectedFilter != CardFilterOption.ALL) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                shape = RoundedCornerShape(16.dp)
                            )
                    ) {
                        Icon(
                            imageVector = Icons.Default.FilterList,
                            contentDescription = "Filter",
                            tint = if (selectedFilter != CardFilterOption.ALL) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    DropdownMenu(
                        expanded = showFilterDropdown,
                        onDismissRequest = { showFilterDropdown = false }
                    ) {
                        CardFilterOption.entries.forEach { option ->
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        text = option.label,
                                        fontWeight = if (selectedFilter == option) FontWeight.Bold else FontWeight.Normal,
                                        color = if (selectedFilter == option) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                    )
                                },
                                onClick = {
                                    selectedFilter = option
                                    showFilterDropdown = false
                                }
                            )
                        }
                    }
                }
            }

            // Active Filter Banner (Part 7 requirement)
            if (selectedFilter != CardFilterOption.ALL || searchQuery.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Showing: ${selectedFilter.label} • ${filteredCards.size} cards across ${chaptersMap.size} chapters",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = {
                                selectedFilter = CardFilterOption.ALL
                                searchQuery = ""
                            },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(
                                Icons.Default.Close,
                                contentDescription = "Clear Filter",
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            // Multi-Select Action Bar
            AnimatedVisibility(visible = isMultiSelectMode) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(
                                onClick = {
                                    selectedCardIds.clear()
                                    selectedCardIds.addAll(filteredCards.map { it.id })
                                }
                            ) {
                                Icon(Icons.Default.SelectAll, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("All (${filteredCards.size})", fontSize = 11.sp)
                            }

                            if (selectedCardIds.isNotEmpty()) {
                                TextButton(onClick = { selectedCardIds.clear() }) {
                                    Text("Clear (${selectedCardIds.size})", fontSize = 11.sp)
                                }
                            }
                        }

                        Button(
                            onClick = { showConfirmDeleteDialog = true },
                            enabled = selectedCardIds.isNotEmpty(),
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Delete (${selectedCardIds.size})", fontSize = 12.sp)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Main Chapters Accordion List
            if (filteredCards.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .weight(1f),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (cards.isEmpty()) "No cards in this deck yet." else "No cards match your search or filter.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    chaptersMap.forEach { (chapterIdx, chapterCards) ->
                        val customName = chapterCards.firstOrNull { !it.chapterName.isNullOrBlank() }?.chapterName
                        val chapterTitle = customName ?: "Chapter ${chapterIdx + 1}"

                        // Auto expand if search is active or if user clicked
                        val isExpanded = if (searchQuery.isNotBlank() || selectedFilter != CardFilterOption.ALL) true
                        else expandedChapters[chapterIdx] ?: false

                        val totalInChapter = chapterCards.size
                        val learnedCount = chapterCards.count { it.status == CardStatus.LEARNED || it.intervalDays >= 21 }
                        val seenCount = chapterCards.count { (it.status == CardStatus.IN_PROGRESS || (it.intervalDays in 1..20)) && it.status != CardStatus.LEARNED }
                        val untouchedCount = chapterCards.count { it.status == CardStatus.UNTOUCHED && it.intervalDays == 0 }

                        val isFullyLearned = totalInChapter > 0 && learnedCount == totalInChapter
                        val isPartiallyLearned = learnedCount > 0 || seenCount > 0

                        val leftBorderColor = when {
                            isFullyLearned -> Color(0xFF2E7D32) // Green
                            isPartiallyLearned -> Color(0xFF7C4DFF) // Purple
                            else -> Color(0xFF9E9E9E) // Grey
                        }

                        item(key = "chapter_header_$chapterIdx") {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .animateContentSize(),
                                shape = RoundedCornerShape(20.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                                )
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    // Chapter Header Row
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                val nextState = !isExpanded
                                                if (accordionModeSingle && nextState) {
                                                    expandedChapters.clear()
                                                }
                                                expandedChapters[chapterIdx] = nextState
                                            }
                                            .padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        // Colored Indicator Bar
                                        Box(
                                            modifier = Modifier
                                                .width(4.dp)
                                                .height(36.dp)
                                                .clip(RoundedCornerShape(2.dp))
                                                .background(leftBorderColor)
                                        )

                                        Spacer(modifier = Modifier.width(12.dp))

                                        Column(modifier = Modifier.weight(1f)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    text = chapterTitle,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 16.sp,
                                                    color = MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f, fill = false)
                                                )

                                                if (isFullyLearned) {
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Icon(
                                                        imageVector = Icons.Default.EmojiEvents,
                                                        contentDescription = "Chapter Complete",
                                                        tint = Color(0xFFFFB300),
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                }

                                                Spacer(modifier = Modifier.width(8.dp))

                                                // Pill Badge: Card Count
                                                Surface(
                                                    shape = RoundedCornerShape(12.dp),
                                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                                                ) {
                                                    Text(
                                                        text = "$totalInChapter cards",
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }

                                            Spacer(modifier = Modifier.height(6.dp))

                                            // Mini Progress Bar
                                            val progress = if (totalInChapter == 0) 0f else learnedCount.toFloat() / totalInChapter
                                            LinearProgressIndicator(
                                                progress = { progress },
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(4.dp)
                                                    .clip(RoundedCornerShape(2.dp)),
                                                color = leftBorderColor,
                                                trackColor = leftBorderColor.copy(alpha = 0.2f)
                                            )

                                            Spacer(modifier = Modifier.height(6.dp))

                                            // 3 Stat Chips: Learned | Seen | Untouched
                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                StatChip(label = "✅ $learnedCount Learned", color = Color(0xFF2E7D32))
                                                StatChip(label = "👁️ $seenCount Seen", color = Color(0xFFFF8F00))
                                                StatChip(label = "⬜ $untouchedCount New", color = Color(0xFF757575))
                                            }
                                        }

                                        Spacer(modifier = Modifier.width(8.dp))

                                        // Action Icons (Practice, Listen, Rename, Chevron)
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(
                                                onClick = { chapterToRename = chapterIdx to chapterTitle; renameChapterText = chapterTitle },
                                                modifier = Modifier.size(32.dp)
                                            ) {
                                                Icon(
                                                    Icons.Default.Edit,
                                                    contentDescription = "Rename Chapter",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }

                                            Icon(
                                                imageVector = if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                                contentDescription = "Expand",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.size(24.dp)
                                            )
                                        }
                                    }

                                    // Chapter Quick Action Buttons (Practice Chapter / Listen Chapter)
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 14.dp, vertical = 4.dp),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedButton(
                                            onClick = { onPracticeChapter(deckId, chapterIdx, chapterTitle) },
                                            modifier = Modifier.weight(1f).height(34.dp),
                                            shape = RoundedCornerShape(12.dp),
                                            contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
                                        ) {
                                            Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Practice Chapter", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }

                                        OutlinedButton(
                                            onClick = { onListenChapter(deckId, chapterIdx, chapterTitle) },
                                            modifier = Modifier.weight(1f).height(34.dp),
                                            shape = RoundedCornerShape(12.dp),
                                            contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp)
                                        ) {
                                            Icon(Icons.Default.Headphones, contentDescription = null, modifier = Modifier.size(14.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Listen Chapter", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }

                                    Spacer(modifier = Modifier.height(6.dp))

                                    // Expanded Chapter Content
                                    AnimatedVisibility(visible = isExpanded) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(horizontal = 14.dp, vertical = 8.dp),
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            if (chapterCards.isEmpty()) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(vertical = 12.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Text(
                                                        text = "No cards in this chapter.",
                                                        fontSize = 12.sp,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                                    )
                                                    TextButton(
                                                        onClick = { chapterToDelete = chapterIdx to chapterTitle }
                                                    ) {
                                                        Text("Delete Chapter", color = MaterialTheme.colorScheme.error, fontSize = 12.sp)
                                                    }
                                                }
                                            } else {
                                                chapterCards.forEach { card ->
                                                    val isSelected = selectedCardIds.contains(card.id)

                                                    Card(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .clickable {
                                                                if (isMultiSelectMode) {
                                                                    if (isSelected) selectedCardIds.remove(card.id)
                                                                    else selectedCardIds.add(card.id)
                                                                } else {
                                                                    selectedCardForDetail = card
                                                                }
                                                            },
                                                        shape = RoundedCornerShape(14.dp),
                                                        colors = CardDefaults.cardColors(
                                                            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)
                                                            else MaterialTheme.colorScheme.surface
                                                        )
                                                    ) {
                                                        Row(
                                                            modifier = Modifier
                                                                .padding(12.dp)
                                                                .fillMaxWidth(),
                                                            verticalAlignment = Alignment.CenterVertically
                                                        ) {
                                                            if (isMultiSelectMode) {
                                                                Checkbox(
                                                                    checked = isSelected,
                                                                    onCheckedChange = { checked ->
                                                                        if (checked) selectedCardIds.add(card.id)
                                                                        else selectedCardIds.remove(card.id)
                                                                    }
                                                                )
                                                                Spacer(modifier = Modifier.width(8.dp))
                                                            }

                                                            Column(modifier = Modifier.weight(1f)) {
                                                                Row(
                                                                    modifier = Modifier.fillMaxWidth(),
                                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                                    verticalAlignment = Alignment.CenterVertically
                                                                ) {
                                                                    Text(
                                                                        text = card.germanQuestion,
                                                                        fontWeight = FontWeight.Bold,
                                                                        fontSize = 14.sp,
                                                                        color = MaterialTheme.colorScheme.onSurface,
                                                                        maxLines = 1,
                                                                        overflow = TextOverflow.Ellipsis,
                                                                        modifier = Modifier.weight(1f, fill = false)
                                                                    )

                                                                    Spacer(modifier = Modifier.width(6.dp))

                                                                    // Status Chip (Untouched / Seen / Learned)
                                                                    val statusLabel = when {
                                                                        card.status == CardStatus.LEARNED || card.intervalDays >= 21 -> "Learned"
                                                                        card.status == CardStatus.IN_PROGRESS || card.intervalDays in 1..20 -> "Seen"
                                                                        else -> "Untouched"
                                                                    }
                                                                    val statusColor = when (statusLabel) {
                                                                        "Learned" -> Color(0xFF2E7D32)
                                                                        "Seen" -> Color(0xFFFF8F00)
                                                                        else -> Color(0xFF757575)
                                                                    }

                                                                    Surface(
                                                                        shape = RoundedCornerShape(8.dp),
                                                                        color = statusColor.copy(alpha = 0.15f)
                                                                    ) {
                                                                        Text(
                                                                            text = statusLabel,
                                                                            fontSize = 10.sp,
                                                                            fontWeight = FontWeight.Bold,
                                                                            color = statusColor,
                                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                                        )
                                                                    }
                                                                }

                                                                Text(
                                                                    text = card.englishAnswer.ifBlank { card.germanAnswer },
                                                                    fontSize = 12.sp,
                                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                                    maxLines = 1,
                                                                    overflow = TextOverflow.Ellipsis
                                                                )

                                                                // Special Deck Icons Row (⭐ 🔖 🔁 🧠)
                                                                Row(
                                                                    modifier = Modifier.padding(top = 4.dp),
                                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                                ) {
                                                                    if (card.isFavorite) Text("⭐", fontSize = 10.sp)
                                                                    if (card.isBookmarked) Text("🔖", fontSize = 10.sp)
                                                                    if (card.isRecallDaily) Text("🔁", fontSize = 10.sp)
                                                                    if (card.isRemember) Text("🧠", fontSize = 10.sp)
                                                                }
                                                            }

                                                            if (isReorganizeMode) {
                                                                IconButton(
                                                                    onClick = { cardToMove = card },
                                                                    modifier = Modifier.size(32.dp)
                                                                ) {
                                                                    Icon(
                                                                        Icons.Default.SwapVert,
                                                                        contentDescription = "Move Card",
                                                                        tint = MaterialTheme.colorScheme.primary,
                                                                        modifier = Modifier.size(18.dp)
                                                                    )
                                                                }
                                                            } else if (!isMultiSelectMode) {
                                                                IconButton(
                                                                    onClick = { singleCardToDelete = card },
                                                                    modifier = Modifier.size(32.dp)
                                                                ) {
                                                                    Icon(
                                                                        imageVector = Icons.Default.Delete,
                                                                        contentDescription = "Delete Card",
                                                                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.7f),
                                                                        modifier = Modifier.size(18.dp)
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
                        }
                    }

                    if (isReorganizeMode) {
                        item {
                            Button(
                                onClick = {
                                    val nextIndex = (allChapterIndices.maxOrNull() ?: 0) + 1
                                    // Add empty card to create chapter
                                    viewModel.addManualCard(
                                        deckId = deckId,
                                        germanQuestion = "New Word",
                                        englishQuestion = "New Word",
                                        germanAnswer = "Antwort",
                                        englishAnswer = "Answer"
                                    )
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Create New Chapter")
                            }
                        }
                    }
                }
            }
        }

        // Rename Chapter Dialog
        chapterToRename?.let { (chIdx, currentTitle) ->
            Dialog(onDismissRequest = { chapterToRename = null }) {
                Card(shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                    Column(modifier = Modifier.padding(24.dp)) {
                        Text("Rename Chapter", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(
                            value = renameChapterText,
                            onValueChange = { renameChapterText = it },
                            label = { Text("Chapter Name") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp)
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            TextButton(onClick = { chapterToRename = null }) { Text("Cancel") }
                            Spacer(modifier = Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    viewModel.renameChapter(deckId, chIdx, renameChapterText)
                                    chapterToRename = null
                                }
                            ) { Text("Save") }
                        }
                    }
                }
            }
        }

        // Move Card to Target Chapter Dialog
        cardToMove?.let { card ->
            Dialog(onDismissRequest = { cardToMove = null }) {
                Card(shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                    Column(modifier = Modifier.padding(24.dp)) {
                        Text("Move Card to Chapter", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        Text(
                            text = "'${card.germanQuestion}'",
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(vertical = 8.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        LazyColumn(modifier = Modifier.height(200.dp)) {
                            items(allChapterIndices) { chIdx ->
                                val chTitle = cards.firstOrNull { it.chapterIndex == chIdx && !it.chapterName.isNullOrBlank() }?.chapterName ?: "Chapter ${chIdx + 1}"
                                Surface(
                                    onClick = {
                                        viewModel.moveCardToChapter(card.id, chIdx, chTitle)
                                        cardToMove = null
                                    },
                                    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (card.chapterIndex == chIdx) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Text(
                                        text = chTitle,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(14.dp)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            TextButton(onClick = { cardToMove = null }) { Text("Cancel") }
                        }
                    }
                }
            }
        }

        // Single Card Review Dialog
        selectedCardForDetail?.let { card ->
            Dialog(onDismissRequest = { selectedCardForDetail = null }) {
                Card(shape = RoundedCornerShape(24.dp), modifier = Modifier.fillMaxWidth().padding(16.dp)) {
                    Column(modifier = Modifier.padding(24.dp)) {
                        Text(
                            text = "Card Detail",
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(12.dp))

                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Text("German:", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(card.germanQuestion, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = MaterialTheme.colorScheme.primary)
                                if (card.englishQuestion.isNotBlank()) {
                                    Text("(${card.englishQuestion})", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }

                                Spacer(modifier = Modifier.height(12.dp))

                                Text("English Answer:", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(card.germanAnswer, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                                if (card.englishAnswer.isNotBlank()) {
                                    Text(card.englishAnswer, fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            IconButton(onClick = { viewModel.updateCard(card.copy(isFavorite = !card.isFavorite)); selectedCardForDetail = card.copy(isFavorite = !card.isFavorite) }) {
                                Text(if (card.isFavorite) "⭐" else "☆", fontSize = 20.sp)
                            }
                            IconButton(onClick = { viewModel.updateCard(card.copy(isBookmarked = !card.isBookmarked)); selectedCardForDetail = card.copy(isBookmarked = !card.isBookmarked) }) {
                                Text(if (card.isBookmarked) "🔖" else "🏷️", fontSize = 20.sp)
                            }
                            IconButton(onClick = { viewModel.updateCard(card.copy(isRecallDaily = !card.isRecallDaily)); selectedCardForDetail = card.copy(isRecallDaily = !card.isRecallDaily) }) {
                                Text(if (card.isRecallDaily) "🔁" else "🔄", fontSize = 20.sp)
                            }
                            IconButton(onClick = { viewModel.updateCard(card.copy(isRemember = !card.isRemember)); selectedCardForDetail = card.copy(isRemember = !card.isRemember) }) {
                                Text(if (card.isRemember) "🧠" else "💡", fontSize = 20.sp)
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            Button(onClick = { selectedCardForDetail = null }) {
                                Text("Close")
                            }
                        }
                    }
                }
            }
        }

        // Single Card Delete Confirmation Dialog
        singleCardToDelete?.let { card ->
            AlertDialog(
                onDismissRequest = { singleCardToDelete = null },
                title = { Text("Delete Flashcard?", fontWeight = FontWeight.Bold) },
                text = {
                    Text(
                        "Are you sure you want to delete '${card.germanQuestion}'? This action cannot be undone.",
                        fontSize = 14.sp
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.deleteCards(listOf(card.id))
                            singleCardToDelete = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text("Delete Card")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { singleCardToDelete = null }) {
                        Text("Cancel")
                    }
                }
            )
        }

        // Chapter Delete Confirmation Dialog
        chapterToDelete?.let { (chIdx, chTitle) ->
            AlertDialog(
                onDismissRequest = { chapterToDelete = null },
                title = { Text("Delete Chapter?", fontWeight = FontWeight.Bold) },
                text = {
                    Text(
                        "Are you sure you want to delete '$chTitle'? This action cannot be undone.",
                        fontSize = 14.sp
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            viewModel.deleteChapter(deckId, chIdx)
                            chapterToDelete = null
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text("Delete Chapter")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { chapterToDelete = null }) {
                        Text("Cancel")
                    }
                }
            )
        }

        // Multi-Select Delete Confirmation Dialog
        if (showConfirmDeleteDialog) {
            AlertDialog(
                onDismissRequest = { showConfirmDeleteDialog = false },
                title = { Text("Delete Selected Cards?", fontWeight = FontWeight.Bold) },
                text = {
                    Text(
                        "Are you sure you want to delete ${selectedCardIds.size} cards from '$deckName'? This action cannot be undone.",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                },
                confirmButton = {
                    Button(
                        onClick = {
                            val idsToDelete = selectedCardIds.toList()
                            viewModel.deleteCards(idsToDelete) {
                                selectedCardIds.clear()
                                isMultiSelectMode = false
                                showConfirmDeleteDialog = false
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
                    ) {
                        Text("Delete (${selectedCardIds.size})")
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showConfirmDeleteDialog = false }) {
                        Text("Cancel")
                    }
                }
            )
        }
    }
}

@Composable
fun StatChip(label: String, color: Color) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = color.copy(alpha = 0.12f)
    ) {
        Text(
            text = label,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = color,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
        )
    }
}
