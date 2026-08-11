package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Divider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.CardSourceFilter
import com.example.data.model.DeckEntity
import com.example.data.model.FlashcardEntity

@Composable
fun CustomDeckAndCardPickerDialog(
    userDecks: List<DeckEntity>,
    allCards: List<FlashcardEntity>,
    initialSelection: CardSourceFilter.CustomSelection,
    onDismiss: () -> Unit,
    onApplySelection: (CardSourceFilter.CustomSelection) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Multi-Deck, 1 = Specific Cards
    var selectedDeckIds by remember { mutableStateOf(initialSelection.selectedDeckIds) }
    var selectedCardIds by remember { mutableStateOf(initialSelection.selectedCardIds) }

    var deckSearchQuery by remember { mutableStateOf("") }
    var cardSearchQuery by remember { mutableStateOf("") }
    var filterDeckIdForCards by remember { mutableStateOf<Long?>(null) }

    // Map deck IDs to deck names for quick card badges
    val deckNameMap = remember(userDecks) {
        userDecks.associate { it.id to it.name }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.95f)
                .fillMaxHeight(0.88f),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(
                modifier = Modifier.fillMaxSize()
            ) {
                // Dialog Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Custom Game Selection",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "Choose specific decks or individual cards to play",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .background(
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                shape = RoundedCornerShape(12.dp)
                            )
                            .size(36.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Mode Tabs
                TabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                    contentColor = Color(0xFF7C3AED)
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = {
                            val deckCountText = if (selectedDeckIds.isNotEmpty()) " (${selectedDeckIds.size})" else ""
                            Text(
                                text = "📚 Decks$deckCountText",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = {
                            val cardCountText = if (selectedCardIds.isNotEmpty()) " (${selectedCardIds.size})" else ""
                            Text(
                                text = "🃏 Specific Cards$cardCountText",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Content Tab Pages
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 16.dp)
                ) {
                    if (selectedTab == 0) {
                        // TAB 0: MULTI-DECK SELECTION
                        val filteredDecks = remember(userDecks, deckSearchQuery) {
                            if (deckSearchQuery.isBlank()) userDecks
                            else userDecks.filter { it.name.contains(deckSearchQuery, ignoreCase = true) || (it.folderName?.contains(deckSearchQuery, ignoreCase = true) == true) }
                        }

                        Column(modifier = Modifier.fillMaxSize()) {
                            // Search bar & Bulk actions
                            OutlinedTextField(
                                value = deckSearchQuery,
                                onValueChange = { deckSearchQuery = it },
                                placeholder = { Text("Search decks...", fontSize = 13.sp) },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
                                trailingIcon = {
                                    if (deckSearchQuery.isNotEmpty()) {
                                        IconButton(onClick = { deckSearchQuery = "" }) {
                                            Icon(Icons.Default.Close, contentDescription = "Clear", modifier = Modifier.size(16.dp))
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                    focusedBorderColor = Color(0xFF7C3AED)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp)
                            )

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${selectedDeckIds.size} of ${userDecks.size} decks selected",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                Row {
                                    TextButton(onClick = {
                                        selectedDeckIds = userDecks.map { it.id }.toSet()
                                    }) {
                                        Text("Select All", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF7C3AED))
                                    }
                                    TextButton(onClick = {
                                        selectedDeckIds = emptySet()
                                    }) {
                                        Text("Deselect All", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }

                            if (filteredDecks.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(32.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "No decks found matching filter.",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 14.sp
                                    )
                                }
                            } else {
                                LazyColumn(
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    items(filteredDecks, key = { it.id }) { deck ->
                                        val isChecked = selectedDeckIds.contains(deck.id)
                                        val deckCardCount = remember(allCards, deck.id) {
                                            allCards.count { it.deckId == deck.id }
                                        }

                                        Surface(
                                            shape = RoundedCornerShape(16.dp),
                                            color = if (isChecked) Color(0xFF7C3AED).copy(alpha = 0.08f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                                            border = if (isChecked) BorderStroke(1.5.dp, Color(0xFF7C3AED)) else BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    selectedDeckIds = if (isChecked) {
                                                        selectedDeckIds - deck.id
                                                    } else {
                                                        selectedDeckIds + deck.id
                                                    }
                                                }
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Checkbox(
                                                    checked = isChecked,
                                                    onCheckedChange = { checked ->
                                                        selectedDeckIds = if (checked == true) {
                                                            selectedDeckIds + deck.id
                                                        } else {
                                                            selectedDeckIds - deck.id
                                                        }
                                                    },
                                                    colors = CheckboxDefaults.colors(checkedColor = Color(0xFF7C3AED))
                                                )

                                                Spacer(modifier = Modifier.width(8.dp))

                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = deck.name,
                                                        fontSize = 15.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    if (!deck.folderName.isNullOrBlank()) {
                                                        Row(
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            modifier = Modifier.padding(top = 2.dp)
                                                        ) {
                                                            Icon(
                                                                imageVector = Icons.Default.Folder,
                                                                contentDescription = null,
                                                                tint = Color(0xFF8B5CF6),
                                                                modifier = Modifier.size(12.dp)
                                                            )
                                                            Spacer(modifier = Modifier.width(4.dp))
                                                            Text(
                                                                text = deck.folderName ?: "",
                                                                fontSize = 11.sp,
                                                                color = Color(0xFF8B5CF6)
                                                            )
                                                        }
                                                    }
                                                }

                                                Surface(
                                                    shape = RoundedCornerShape(10.dp),
                                                    color = Color(0xFF7C3AED).copy(alpha = 0.12f)
                                                ) {
                                                    Text(
                                                        text = "$deckCardCount cards",
                                                        fontSize = 11.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color(0xFF7C3AED),
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        // TAB 1: SPECIFIC CARD SELECTION
                        val filteredCards = remember(allCards, cardSearchQuery, filterDeckIdForCards) {
                            allCards.filter { card ->
                                val matchesSearch = cardSearchQuery.isBlank() ||
                                        card.germanQuestion.contains(cardSearchQuery, ignoreCase = true) ||
                                        card.germanAnswer.contains(cardSearchQuery, ignoreCase = true)
                                val matchesDeck = filterDeckIdForCards == null || card.deckId == filterDeckIdForCards
                                matchesSearch && matchesDeck
                            }
                        }

                        Column(modifier = Modifier.fillMaxSize()) {
                            // Search Box
                            OutlinedTextField(
                                value = cardSearchQuery,
                                onValueChange = { cardSearchQuery = it },
                                placeholder = { Text("Search German word or English answer...", fontSize = 13.sp) },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
                                trailingIcon = {
                                    if (cardSearchQuery.isNotEmpty()) {
                                        IconButton(onClick = { cardSearchQuery = "" }) {
                                            Icon(Icons.Default.Close, contentDescription = "Clear", modifier = Modifier.size(16.dp))
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f),
                                    focusedBorderColor = Color(0xFF7C3AED)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp)
                            )

                            // Filter Deck Chips
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp)
                            ) {
                                item {
                                    val isAllSelected = filterDeckIdForCards == null
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = if (isAllSelected) Color(0xFF7C3AED) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                        modifier = Modifier.clickable { filterDeckIdForCards = null }
                                    ) {
                                        Text(
                                            text = "All Decks",
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isAllSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }

                                items(userDecks) { deck ->
                                    val isSelected = filterDeckIdForCards == deck.id
                                    Surface(
                                        shape = RoundedCornerShape(16.dp),
                                        color = if (isSelected) Color(0xFF7C3AED) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                        modifier = Modifier.clickable { filterDeckIdForCards = deck.id }
                                    ) {
                                        Text(
                                            text = if (deck.name.length > 10) deck.name.take(10) + "…" else deck.name,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }

                            // Quick Action Chips
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${selectedCardIds.size} cards selected",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF7C3AED)
                                )

                                LazyRow(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    item {
                                        TextButton(onClick = {
                                            val newSet = selectedCardIds.toMutableSet()
                                            filteredCards.forEach { newSet.add(it.id) }
                                            selectedCardIds = newSet
                                        }) {
                                            Text("Select Filtered (${filteredCards.size})", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF7C3AED))
                                        }
                                    }
                                    item {
                                        TextButton(onClick = {
                                            selectedCardIds = emptySet()
                                        }) {
                                            Text("Clear", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        }
                                    }
                                }
                            }

                            if (filteredCards.isEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(32.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "No cards found matching filter.",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = 14.sp
                                    )
                                }
                            } else {
                                LazyColumn(
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    items(filteredCards, key = { it.id }) { card ->
                                        val isChecked = selectedCardIds.contains(card.id)
                                        val deckName = deckNameMap[card.deckId] ?: "Deck ${card.deckId}"

                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (isChecked) Color(0xFF7C3AED).copy(alpha = 0.08f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.25f),
                                            border = if (isChecked) BorderStroke(1.5.dp, Color(0xFF7C3AED)) else BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.15f)),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    selectedCardIds = if (isChecked) {
                                                        selectedCardIds - card.id
                                                    } else {
                                                        selectedCardIds + card.id
                                                    }
                                                }
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Checkbox(
                                                    checked = isChecked,
                                                    onCheckedChange = { checked ->
                                                        selectedCardIds = if (checked == true) {
                                                            selectedCardIds + card.id
                                                        } else {
                                                            selectedCardIds - card.id
                                                        }
                                                    },
                                                    colors = CheckboxDefaults.colors(checkedColor = Color(0xFF7C3AED))
                                                )

                                                Spacer(modifier = Modifier.width(6.dp))

                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = card.germanQuestion,
                                                        fontSize = 14.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = MaterialTheme.colorScheme.onSurface,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = card.germanAnswer,
                                                        fontSize = 12.sp,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }

                                                Spacer(modifier = Modifier.width(6.dp))

                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.12f)
                                                ) {
                                                    Text(
                                                        text = if (deckName.length > 8) deckName.take(8) + "…" else deckName,
                                                        fontSize = 10.5.sp,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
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

                Divider(
                    color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f),
                    modifier = Modifier.padding(top = 8.dp)
                )

                // Dialog Bottom Action Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }

                    if (selectedTab == 0) {
                        val totalCardsInSelectedDecks = remember(allCards, selectedDeckIds) {
                            allCards.count { it.deckId in selectedDeckIds }
                        }

                        Button(
                            onClick = {
                                onApplySelection(
                                    CardSourceFilter.CustomSelection(
                                        selectedDeckIds = selectedDeckIds,
                                        selectedCardIds = emptySet(),
                                        customLabel = if (selectedDeckIds.isNotEmpty()) "🎯 ${selectedDeckIds.size} Decks ($totalCardsInSelectedDecks Cards)" else "🎯 All Decks"
                                    )
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C3AED)),
                            shape = RoundedCornerShape(12.dp),
                            enabled = selectedDeckIds.isNotEmpty() || userDecks.isEmpty()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (selectedDeckIds.isEmpty()) "Select Decks" else "Use ${selectedDeckIds.size} Decks ($totalCardsInSelectedDecks cards)",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    } else {
                        Button(
                            onClick = {
                                onApplySelection(
                                    CardSourceFilter.CustomSelection(
                                        selectedDeckIds = emptySet(),
                                        selectedCardIds = selectedCardIds,
                                        customLabel = if (selectedCardIds.isNotEmpty()) "🎯 ${selectedCardIds.size} Selected Cards" else "🎯 All Cards"
                                    )
                                )
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C3AED)),
                            shape = RoundedCornerShape(12.dp),
                            enabled = selectedCardIds.isNotEmpty()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = if (selectedCardIds.isEmpty()) "Select Cards" else "Use ${selectedCardIds.size} Cards",
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
