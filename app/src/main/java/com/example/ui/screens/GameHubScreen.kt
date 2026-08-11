package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.material.icons.filled.Edit
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.material3.TextButton
import com.example.data.model.CardSourceFilter
import com.example.data.model.GameScoreRecord
import com.example.data.model.GameType
import com.example.ui.components.CustomDeckAndCardPickerDialog
import com.example.ui.viewmodel.GameViewModel

@Composable
fun GameHubScreen(
    gameViewModel: GameViewModel,
    onOpenLeaderboard: () -> Unit,
    onLaunchGame: (GameType) -> Unit
) {
    val selectedSource by gameViewModel.selectedSourceFilter.collectAsState()
    val activeCards by gameViewModel.activeCards.collectAsState()
    val userDecks by gameViewModel.userDecks.collectAsState()
    val allCardsForPicker by gameViewModel.allCardsForPicker.collectAsState()
    val scores by gameViewModel.gameScores.collectAsState()

    var showCustomPickerDialog by remember { mutableStateOf(false) }

    val cardCount = activeCards.size

    val sourceOptions = buildList {
        // Active custom selection chip or default custom button
        if (selectedSource is CardSourceFilter.CustomSelection) {
            add(selectedSource)
        } else {
            add(CardSourceFilter.CustomSelection())
        }
        add(CardSourceFilter.TranslationDeck)
        add(CardSourceFilter.All)
        userDecks.forEach { deck ->
            add(CardSourceFilter.Deck(deck.id, deck.name))
        }
        add(CardSourceFilter.DueToday)
        add(CardSourceFilter.WeakCards)
        add(CardSourceFilter.Favourites)
        add(CardSourceFilter.LearnedCards)
    }

    if (showCustomPickerDialog) {
        val currentCustom = selectedSource as? CardSourceFilter.CustomSelection ?: CardSourceFilter.CustomSelection()
        CustomDeckAndCardPickerDialog(
            userDecks = userDecks,
            allCards = allCardsForPicker,
            initialSelection = currentCustom,
            onDismiss = { showCustomPickerDialog = false },
            onApplySelection = { customFilter ->
                gameViewModel.setSourceFilter(customFilter)
                showCustomPickerDialog = false
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top Header
        item {
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Game Mode",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Practice German the fun way",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = Color(0xFFF59E0B).copy(alpha = 0.15f),
                    modifier = Modifier.size(44.dp)
                ) {
                    IconButton(onClick = onOpenLeaderboard) {
                        Text(text = "🏆", fontSize = 20.sp)
                    }
                }
            }
        }

        // Deck/Source Selector Header & Scroll Row
        item {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Select Card Source",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    TextButton(
                        onClick = {
                            gameViewModel.refreshPickerCards()
                            showCustomPickerDialog = true
                        }
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = null,
                                tint = Color(0xFF7C3AED),
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "Custom Pick...",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF7C3AED)
                            )
                        }
                    }
                }

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(sourceOptions) { option ->
                        val isSelected = option == selectedSource ||
                                (option is CardSourceFilter.Deck && selectedSource is CardSourceFilter.Deck && (option as CardSourceFilter.Deck).deckId == (selectedSource as CardSourceFilter.Deck).deckId) ||
                                (option is CardSourceFilter.Chapter && selectedSource is CardSourceFilter.Chapter && (option as CardSourceFilter.Chapter).deckId == (selectedSource as CardSourceFilter.Chapter).deckId && (option as CardSourceFilter.Chapter).chapterIndex == (selectedSource as CardSourceFilter.Chapter).chapterIndex) ||
                                (option is CardSourceFilter.CustomSelection && selectedSource is CardSourceFilter.CustomSelection)

                        val chipBg = if (isSelected) Color(0xFF7C3AED) else MaterialTheme.colorScheme.surface
                        val chipText = if (isSelected) Color.White else MaterialTheme.colorScheme.onSurface

                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = chipBg,
                            border = if (!isSelected) BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)) else null,
                            modifier = Modifier.clickable {
                                if (option is CardSourceFilter.CustomSelection) {
                                    if (selectedSource is CardSourceFilter.CustomSelection) {
                                        // Re-open picker dialog on tap if already selected
                                        gameViewModel.refreshPickerCards()
                                        showCustomPickerDialog = true
                                    } else {
                                        // Open picker dialog to define selection
                                        gameViewModel.refreshPickerCards()
                                        showCustomPickerDialog = true
                                    }
                                } else {
                                    gameViewModel.setSourceFilter(option)
                                }
                            }
                        ) {
                            Text(
                                text = option.label(),
                                fontSize = 13.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = chipText,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Playing with $cardCount cards",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (selectedSource is CardSourceFilter.CustomSelection) {
                        TextButton(
                            onClick = {
                                gameViewModel.refreshPickerCards()
                                showCustomPickerDialog = true
                            }
                        ) {
                            Text(
                                text = "Edit Selection ✏️",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF7C3AED)
                            )
                        }
                    }
                }

                if (cardCount < 10) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0xFFFEF3C7)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Warning,
                                contentDescription = null,
                                tint = Color(0xFFD97706),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "⚠️ Add more cards for the best experience",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFB45309)
                            )
                        }
                    }
                }
            }
        }

        // 5 Game Cards
        items(GameType.entries.size) { index ->
            val game = GameType.entries[index]
            val record = scores[game.id] ?: GameScoreRecord(gameId = game.id)
            val isEnabled = cardCount >= game.minCardsRequired

            GameCardItem(
                game = game,
                record = record,
                isEnabled = isEnabled,
                onPlay = { onLaunchGame(game) }
            )
        }

        item {
            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
fun GameCardItem(
    game: GameType,
    record: GameScoreRecord,
    isEnabled: Boolean,
    onPlay: () -> Unit
) {
    val isTranslationGame = game == GameType.TRANSLATION_CHALLENGE
    val cardBorder = if (isTranslationGame) {
        BorderStroke(1.5.dp, Color(0xFFF59E0B))
    } else {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = cardBorder
    ) {
        Column {
            // Coloured Banner Strip 64px tall
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .background(Color(game.colorHex)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = game.iconEmoji,
                    fontSize = 32.sp
                )
            }

            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = game.title,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    // Difficulty Badge
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(game.difficulty.colorHex).copy(alpha = 0.15f)
                    ) {
                        Text(
                            text = "${game.difficulty.emoji} ${game.difficulty.label}",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(game.difficulty.colorHex),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = game.description,
                    fontSize = 13.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    lineHeight = 18.sp
                )

                Spacer(modifier = Modifier.height(14.dp))

                // Bottom Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Best Score Badge
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.EmojiEvents,
                                contentDescription = "Best Score",
                                tint = Color(0xFFF59E0B),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (record.highScore > 0) "Best: ${record.highScore} pts" else "Not played yet",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    // Play Button
                    Button(
                        onClick = onPlay,
                        enabled = isEnabled,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(game.colorHex),
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.PlayArrow,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(text = "Play", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                    }
                }
            }
        }
    }
}
