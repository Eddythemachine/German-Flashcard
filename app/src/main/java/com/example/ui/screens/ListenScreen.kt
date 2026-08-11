package com.example.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PlaylistAddCheck
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.FlashcardEntity
import com.example.ui.viewmodel.ListenViewModel
import com.example.ui.viewmodel.SpeakPhase

@Composable
fun ListenScreen(
    viewModel: ListenViewModel,
    onBackClicked: () -> Unit,
    modifier: Modifier = Modifier
) {
    val state by viewModel.uiState.collectAsState()
    val currentCard = viewModel.currentCard()

    var showCardSelectionDialog by remember { mutableStateOf(false) }
    var showExitConfirmDialog by remember { mutableStateOf(false) }

    val total = state.cards.size
    val currentIdx = state.currentIndex
    val animatedProgress by animateFloatAsState(
        targetValue = if (total > 0) (currentIdx + 1).toFloat() / total.toFloat() else 0f,
        animationSpec = tween(durationMillis = 300),
        label = "progress"
    )

    val handleBack = {
        if (state.isPlaying) {
            showExitConfirmDialog = true
        } else {
            onBackClicked()
        }
    }

    if (showExitConfirmDialog) {
        AlertDialog(
            onDismissRequest = { showExitConfirmDialog = false },
            title = { Text("Stop Listening?", fontWeight = FontWeight.Bold) },
            text = { Text("Stop listening and exit to deck overview?") },
            confirmButton = {
                TextButton(onClick = {
                    showExitConfirmDialog = false
                    viewModel.pause()
                    onBackClicked()
                }) {
                    Text("Exit", color = MaterialTheme.colorScheme.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitConfirmDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }

    if (showCardSelectionDialog) {
        SelectListenCardsDialog(
            allCards = state.allCards,
            selectedCardIds = state.selectedCardIds,
            currentlyPlayingCardId = currentCard?.id,
            onToggleSelection = { cardId -> viewModel.toggleCardSelection(cardId) },
            onSelectAll = { viewModel.selectAllCards() },
            onDeselectAll = { viewModel.deselectAllCards() },
            onJumpToCard = { cardId -> viewModel.jumpToCard(cardId) },
            onDismiss = { showCardSelectionDialog = false }
        )
    }

    // Dark Navy Theme Background
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color(0xFF0F0F2D))
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // HEADER BAR
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { handleBack() }) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color.White
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        com.example.ui.components.MarqueeText(
                            text = state.deckName,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = Color.White,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            text = "🎧 Listen Mode",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color(0xFFA855F7)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Select Cards Outlined Pill Button
                        Surface(
                            onClick = { showCardSelectionDialog = true },
                            shape = RoundedCornerShape(16.dp),
                            color = Color.Transparent,
                            border = BorderStroke(1.dp, Color(0xFFA855F7))
                        ) {
                            Text(
                                text = "Select Cards",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFFA855F7),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }

                        // Eye Icon Button
                        IconButton(onClick = { viewModel.toggleTextVisibility() }) {
                            Icon(
                                imageVector = if (state.isTextVisible) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                contentDescription = "Toggle Text",
                                tint = if (state.isTextVisible) Color(0xFFA855F7) else Color.White.copy(alpha = 0.5f)
                            )
                        }
                    }
                }

                // PROGRESS BAR
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color.White.copy(alpha = 0.1f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxHeight()
                            .fillMaxWidth(animatedProgress)
                            .background(
                                Brush.horizontalGradient(
                                    listOf(Color(0xFF7C3AED), Color(0xFFA855F7))
                                )
                            )
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                // CLEAN ACCURATE CARD COUNTER
                val totalCards = state.cards.size
                val currentNum = if (totalCards > 0) state.currentIndex + 1 else 0
                val counterText = if (state.selectedCardIds.size < state.allCards.size && state.selectedCardIds.size <= state.allCards.size) {
                    "Card $currentNum of $totalCards (${state.selectedCardIds.size} filtered)"
                } else {
                    "Card $currentNum of $totalCards"
                }

                Text(
                    text = counterText,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = Color.White.copy(alpha = 0.7f),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // MAIN CARD CONTAINER (With Slide Transition)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                if (state.cards.isEmpty()) {
                    // Empty Cards State
                    Card(
                        modifier = Modifier.fillMaxSize(),
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E3F)),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.PlaylistAddCheck,
                                contentDescription = null,
                                tint = Color(0xFFA855F7),
                                modifier = Modifier.size(56.dp)
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "No Cards Selected",
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Select cards from the deck to start listening.",
                                fontSize = 13.sp,
                                color = Color.White.copy(alpha = 0.7f),
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(20.dp))
                            Button(
                                onClick = { showCardSelectionDialog = true },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C3AED)),
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Text("Select Cards", color = Color.White, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                } else if (state.isFinished) {
                    // End of Deck Completion Screen
                    Card(
                        modifier = Modifier.fillMaxSize(),
                        shape = RoundedCornerShape(24.dp),
                        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E3F)),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Text("🎉", fontSize = 56.sp)
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "All done!",
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "You listened to all $total cards in this session.",
                                fontSize = 14.sp,
                                color = Color.White.copy(alpha = 0.7f),
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(28.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Button(
                                    onClick = {
                                        viewModel.jumpToCard(state.cards.first().id)
                                        viewModel.play()
                                    },
                                    modifier = Modifier.weight(1f),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF7C3AED)),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text("Listen Again ↺", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }

                                OutlinedButton(
                                    onClick = { onBackClicked() },
                                    modifier = Modifier.weight(1f),
                                    border = BorderStroke(1.dp, Color(0xFF0D9488)),
                                    shape = RoundedCornerShape(14.dp)
                                ) {
                                    Text("Start Practice", color = Color(0xFF0D9488), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                            }
                        }
                    }
                } else if (currentCard != null) {
                    // Main Flashcard Display with Horizontal Slide Transition
                    AnimatedContent(
                        targetState = currentIdx,
                        transitionSpec = {
                            if (targetState > initialState) {
                                (slideInHorizontally(animationSpec = tween(300)) { width -> width } + fadeIn()).togetherWith(
                                    slideOutHorizontally(animationSpec = tween(300)) { width -> -width } + fadeOut()
                                )
                            } else {
                                (slideInHorizontally(animationSpec = tween(300)) { width -> -width } + fadeIn()).togetherWith(
                                    slideOutHorizontally(animationSpec = tween(300)) { width -> width } + fadeOut()
                                )
                            }
                        },
                        label = "card_transition"
                    ) { _ ->
                        GlassmorphismCardContent(
                            card = currentCard,
                            speakPhase = state.speakPhase,
                            isPlaying = state.isPlaying,
                            isTextVisible = state.isTextVisible || state.autoShowEnglish,
                            onReplayCurrent = { viewModel.repeatCurrent() }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // CONTROLS SECTION
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // CONTROLS ROW 1 — PLAYBACK SPEED
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "PLAYBACK SPEED",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White.copy(alpha = 0.5f),
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(0.75f, 1.0f, 1.25f, 1.5f).forEach { speed ->
                            val isSel = state.speed == speed
                            Surface(
                                onClick = { viewModel.setSpeed(speed) },
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSel) Color(0xFF7C3AED) else Color(0xFF1E1E3F),
                                border = if (isSel) null else BorderStroke(1.dp, Color.White.copy(alpha = 0.15f)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(vertical = 10.dp)
                                ) {
                                    Text(
                                        text = "${speed}x",
                                        fontSize = 13.sp,
                                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // CONTROLS ROW 2 — GAP BETWEEN CARDS
                Column(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "GAP BETWEEN CARDS",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White.copy(alpha = 0.5f),
                        letterSpacing = 1.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(0 to "Off", 2 to "2s", 4 to "4s", 6 to "6s").forEach { (sec, label) ->
                            val isSel = state.pauseDelaySeconds == sec
                            Surface(
                                onClick = { viewModel.setPauseDelay(sec) },
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSel) Color(0xFF7C3AED) else Color(0xFF1E1E3F),
                                border = if (isSel) null else BorderStroke(1.dp, Color.White.copy(alpha = 0.15f)),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.padding(vertical = 10.dp)
                                ) {
                                    Text(
                                        text = label,
                                        fontSize = 13.sp,
                                        fontWeight = if (isSel) FontWeight.Bold else FontWeight.Medium,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // CONTROLS ROW 3 — PLAYBACK CONTROLS
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Previous
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Surface(
                            onClick = { viewModel.previousCard() },
                            enabled = state.cards.isNotEmpty(),
                            shape = CircleShape,
                            color = Color.Transparent,
                            border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.6f)),
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.SkipPrevious,
                                    contentDescription = "Previous",
                                    tint = Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Prev", fontSize = 10.sp, color = Color.White.copy(alpha = 0.5f))
                    }

                    // Replay
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Surface(
                            onClick = { viewModel.repeatCurrent() },
                            enabled = state.cards.isNotEmpty(),
                            shape = CircleShape,
                            color = Color.Transparent,
                            border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.6f)),
                            modifier = Modifier.size(44.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.Replay,
                                    contentDescription = "Replay Card",
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Replay", fontSize = 10.sp, color = Color.White.copy(alpha = 0.5f))
                    }

                    // Play / Pause Primary Action
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Surface(
                            onClick = { viewModel.togglePlayPause() },
                            enabled = state.cards.isNotEmpty(),
                            shape = CircleShape,
                            color = Color(0xFF7C3AED),
                            shadowElevation = 8.dp,
                            modifier = Modifier.size(64.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (state.isPlaying) Icons.Default.Pause else Icons.Default.PlayArrow,
                                    contentDescription = if (state.isPlaying) "Pause" else "Play",
                                    tint = Color.White,
                                    modifier = Modifier.size(36.dp)
                                )
                            }
                        }
                    }

                    // Next
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Surface(
                            onClick = { viewModel.nextCard() },
                            enabled = state.cards.isNotEmpty(),
                            shape = CircleShape,
                            color = Color.Transparent,
                            border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.6f)),
                            modifier = Modifier.size(48.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Default.SkipNext,
                                    contentDescription = "Next",
                                    tint = Color.White,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("Next", fontSize = 10.sp, color = Color.White.copy(alpha = 0.5f))
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
            }
        }
    }
}

@Composable
fun GlassmorphismCardContent(
    card: FlashcardEntity,
    speakPhase: SpeakPhase,
    isPlaying: Boolean,
    isTextVisible: Boolean,
    onReplayCurrent: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxSize(),
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1A1A3E)),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(28.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceEvenly
            ) {
                // State Label Pill
                StateLabelPill(speakPhase = speakPhase, isPlaying = isPlaying)

                Spacer(modifier = Modifier.height(12.dp))

                // German Question Text
                val isQuestionSpeaking = isPlaying && speakPhase == SpeakPhase.QUESTION
                Text(
                    text = card.germanQuestion,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    color = if (isQuestionSpeaking) Color(0xFFD8B4FE) else Color.White,
                    lineHeight = 30.sp
                )

                Spacer(modifier = Modifier.height(16.dp))

                // Audio Waveform Visualizer
                AudioWaveformVisualizer(
                    speakPhase = speakPhase,
                    isPlaying = isPlaying
                )

                Spacer(modifier = Modifier.height(16.dp))

                // German Answer Text
                val isAnswerSpeaking = isPlaying && speakPhase == SpeakPhase.ANSWER
                Text(
                    text = card.germanAnswer,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    color = if (isAnswerSpeaking) Color(0xFF2DD4BF) else Color(0xFFA855F7),
                    lineHeight = 26.sp
                )

                // English Translation Text (Controlled by Eye icon or setting)
                if (isTextVisible) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = card.englishAnswer,
                        fontSize = 14.sp,
                        fontStyle = FontStyle.Italic,
                        textAlign = TextAlign.Center,
                        color = Color.White.copy(alpha = 0.6f)
                    )
                }
            }

            // Replay Button at Bottom Right
            Surface(
                onClick = onReplayCurrent,
                shape = CircleShape,
                color = Color.White.copy(alpha = 0.1f),
                modifier = Modifier
                    .size(36.dp)
                    .align(Alignment.BottomEnd)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Replay,
                        contentDescription = "Replay audio",
                        tint = Color.White.copy(alpha = 0.8f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun StateLabelPill(speakPhase: SpeakPhase, isPlaying: Boolean) {
    val (label, bgColor, textColor) = when {
        !isPlaying || speakPhase == SpeakPhase.PAUSED -> Triple("⏸ Paused", Color(0xFFF59E0B).copy(alpha = 0.2f), Color(0xFFFBBF24))
        speakPhase == SpeakPhase.QUESTION -> Triple("🔊 Speaking Question", Color(0xFF7C3AED).copy(alpha = 0.25f), Color(0xFFD8B4FE))
        speakPhase == SpeakPhase.PAUSE_GAP -> Triple("⏳ Pause", Color.White.copy(alpha = 0.15f), Color.White.copy(alpha = 0.8f))
        speakPhase == SpeakPhase.ANSWER -> Triple("🔊 Speaking Answer", Color(0xFF0D9488).copy(alpha = 0.25f), Color(0xFF2DD4BF))
        else -> Triple("🎧 Ready", Color.White.copy(alpha = 0.1f), Color.White)
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        border = BorderStroke(1.dp, textColor.copy(alpha = 0.3f))
    ) {
        Text(
            text = label,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            color = textColor,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
        )
    }
}

@Composable
fun AudioWaveformVisualizer(speakPhase: SpeakPhase, isPlaying: Boolean) {
    val isAnimated = isPlaying && (speakPhase == SpeakPhase.QUESTION || speakPhase == SpeakPhase.ANSWER)
    val barColor = when (speakPhase) {
        SpeakPhase.QUESTION -> Color(0xFFA855F7)
        SpeakPhase.ANSWER -> Color(0xFF0D9488)
        else -> Color.White.copy(alpha = 0.3f)
    }

    val transition = rememberInfiniteTransition(label = "waveform")

    val h1 by transition.animateFloat(
        initialValue = 6f, targetValue = 28f,
        animationSpec = infiniteRepeatable(tween(400, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "h1"
    )
    val h2 by transition.animateFloat(
        initialValue = 18f, targetValue = 36f,
        animationSpec = infiniteRepeatable(tween(300, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "h2"
    )
    val h3 by transition.animateFloat(
        initialValue = 8f, targetValue = 42f,
        animationSpec = infiniteRepeatable(tween(500, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "h3"
    )
    val h4 by transition.animateFloat(
        initialValue = 22f, targetValue = 32f,
        animationSpec = infiniteRepeatable(tween(350, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "h4"
    )
    val h5 by transition.animateFloat(
        initialValue = 4f, targetValue = 24f,
        animationSpec = infiniteRepeatable(tween(450, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "h5"
    )

    val heights = if (isAnimated) listOf(h1, h2, h3, h4, h5) else listOf(3f, 3f, 3f, 3f, 3f)

    Row(
        modifier = Modifier
            .height(48.dp)
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        heights.forEach { h ->
            Box(
                modifier = Modifier
                    .width(5.dp)
                    .height(h.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(barColor)
            )
        }
    }
}

@Composable
fun SelectListenCardsDialog(
    allCards: List<FlashcardEntity>,
    selectedCardIds: Set<Long>,
    currentlyPlayingCardId: Long?,
    onToggleSelection: (Long) -> Unit,
    onSelectAll: () -> Unit,
    onDeselectAll: () -> Unit,
    onJumpToCard: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }

    val filteredList = remember(allCards, searchQuery) {
        if (searchQuery.isBlank()) {
            allCards
        } else {
            allCards.filter {
                it.germanQuestion.contains(searchQuery, ignoreCase = true) ||
                it.germanAnswer.contains(searchQuery, ignoreCase = true) ||
                it.englishAnswer.contains(searchQuery, ignoreCase = true)
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .fillMaxHeight(0.85f)
                .padding(vertical = 16.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Select Cards to Listen",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "${selectedCardIds.size} of ${allCards.size} cards selected",
                            fontSize = 12.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row {
                        TextButton(onClick = onSelectAll) { Text("All", fontSize = 12.sp) }
                        TextButton(onClick = onDeselectAll) { Text("None", fontSize = 12.sp) }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search cards...", fontSize = 13.sp) },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    singleLine = true
                )

                Spacer(modifier = Modifier.height(12.dp))

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(filteredList, key = { it.id }) { card ->
                        val isSelected = selectedCardIds.contains(card.id)
                        val isCurrent = currentlyPlayingCardId == card.id

                        Surface(
                            onClick = { onToggleSelection(card.id) },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isCurrent) MaterialTheme.colorScheme.primaryContainer else if (isSelected) MaterialTheme.colorScheme.surfaceVariant else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Checkbox(
                                    checked = isSelected,
                                    onCheckedChange = { onToggleSelection(card.id) }
                                )

                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .padding(horizontal = 8.dp)
                                ) {
                                    Text(
                                        text = card.germanQuestion,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${card.germanAnswer} • ${card.englishAnswer}",
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                if (isCurrent) {
                                    Text("PLAYING", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                } else if (isSelected) {
                                    TextButton(onClick = {
                                        onJumpToCard(card.id)
                                        onDismiss()
                                    }) {
                                        Text("Jump", fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Button(
                    onClick = onDismiss,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text("Done")
                }
            }
        }
    }
}
