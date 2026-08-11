package com.example.ui.screens

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.QuestionMark
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.FlashcardEntity
import com.example.data.model.GameSessionResult
import com.example.data.model.GameType
import com.example.ui.components.ParticleBurstEffect
import com.example.ui.viewmodel.GameViewModel
import com.example.ui.viewmodel.SettingsViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

data class MatchTile(
    val id: Int,
    val cardId: Long,
    val text: String,
    val isQuestion: Boolean,
    var isFlipped: Boolean = false,
    var isMatched: Boolean = false
)

@Composable
fun CardMatchScreen(
    gameViewModel: GameViewModel,
    settingsViewModel: SettingsViewModel? = null,
    onBackToGames: () -> Unit
) {
    val activeCards by gameViewModel.activeCards.collectAsState()
    val settingsState by settingsViewModel?.uiState?.collectAsState() ?: remember { mutableStateOf(null) }

    var gameState by remember { mutableStateOf("PRE_GAME") } // PRE_GAME, PLAYING, END_GAME
    var gridOption by remember { mutableStateOf("3x4") } // 3x4 (6 pairs), 4x4 (8 pairs), 4x5 (10 pairs)

    var tiles by remember { mutableStateOf<List<MatchTile>>(emptyList()) }
    var selectedTileIndices by remember { mutableStateOf<List<Int>>(emptyList()) }
    var flipsCount by remember { mutableIntStateOf(0) }
    var pairsFound by remember { mutableIntStateOf(0) }
    var totalPairs by remember { mutableIntStateOf(6) }

    var startTimeMs by remember { mutableLongStateOf(0L) }
    var elapsedTimeSeconds by remember { mutableIntStateOf(0) }
    var isTimerRunning by remember { mutableStateOf(false) }

    var particleEffectTrigger by remember { mutableLongStateOf(0L) }
    var showExitDialog by remember { mutableStateOf(false) }

    val tealColor = Color(0xFF0D9488)

    // Pre-Game Setup Screen
    if (gameState == "PRE_GAME") {
        Scaffold { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    IconButton(onClick = onBackToGames) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Surface(
                        shape = CircleShape,
                        color = tealColor.copy(alpha = 0.15f),
                        modifier = Modifier.size(80.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(text = "🧩", fontSize = 42.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "Card Match",
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Find German & English translation pairs",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(30.dp))

                    Text(
                        text = "Grid Size",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            "3x4" to "6 Pairs",
                            "4x4" to "8 Pairs",
                            "4x5" to "10 Pairs"
                        ).forEach { (gridKey, label) ->
                            val isSel = gridOption == gridKey
                            Button(
                                onClick = { gridOption = gridKey },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isSel) tealColor else MaterialTheme.colorScheme.surfaceVariant
                                )
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(gridKey, fontWeight = FontWeight.Bold, color = if (isSel) Color.White else MaterialTheme.colorScheme.onSurface)
                                    Text(label, fontSize = 10.sp, color = if (isSel) Color.White.copy(alpha = 0.8f) else MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        val numPairs = when (gridOption) {
                            "4x4" -> 8
                            "4x5" -> 10
                            else -> 6
                        }
                        val sampleCards = activeCards.shuffled().take(numPairs)
                        if (sampleCards.isNotEmpty()) {
                            totalPairs = sampleCards.size
                            val tileList = mutableListOf<MatchTile>()
                            var tileId = 0
                            sampleCards.forEach { card ->
                                tileList.add(MatchTile(tileId++, card.id, card.germanQuestion, isQuestion = true))
                                tileList.add(MatchTile(tileId++, card.id, card.germanAnswer, isQuestion = false))
                            }
                            tiles = tileList.shuffled()
                            pairsFound = 0
                            flipsCount = 0
                            selectedTileIndices = emptyList()
                            startTimeMs = System.currentTimeMillis()
                            elapsedTimeSeconds = 0
                            isTimerRunning = true
                            gameState = "PLAYING"
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = tealColor),
                    shape = RoundedCornerShape(16.dp),
                    enabled = activeCards.isNotEmpty()
                ) {
                    Text("Start Matching 🧩", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }
        return
    }

    // Timer loop
    LaunchedEffect(gameState, isTimerRunning) {
        if (gameState == "PLAYING" && isTimerRunning) {
            while (isTimerRunning) {
                delay(1000)
                elapsedTimeSeconds++
            }
        }
    }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            title = { Text("Quit Game?") },
            text = { Text("Your progress in this matching game will be lost.") },
            confirmButton = {
                TextButton(onClick = {
                    showExitDialog = false
                    onBackToGames()
                }) {
                    Text("Quit", color = Color.Red, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitDialog = false }) {
                    Text("Continue")
                }
            }
        )
    }

    // Gameplay Screen
    if (gameState == "PLAYING") {
        val coroutineScope = androidx.compose.runtime.rememberCoroutineScope()
        val numColumns = when (gridOption) {
            "4x4", "4x5" -> 4
            else -> 3
        }

        Scaffold { paddingValues ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    // Header Bar
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { showExitDialog = true }) {
                            Icon(Icons.Default.Close, contentDescription = "Exit")
                        }

                        Text(
                            text = "Pairs: $pairsFound / $totalPairs",
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = tealColor
                        )

                        Text(
                            text = "Flips: $flipsCount | ⏱ ${elapsedTimeSeconds / 60}:${(elapsedTimeSeconds % 60).toString().padStart(2, '0')}",
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 13.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    // Matching Grid
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(numColumns),
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        itemsIndexed(tiles) { index, tile ->
                            MatchTileItem(
                                tile = tile,
                                onClick = {
                                    if (selectedTileIndices.size < 2 && !tile.isFlipped && !tile.isMatched) {
                                        val updatedTiles = tiles.toMutableList()
                                        updatedTiles[index] = tile.copy(isFlipped = true)
                                        tiles = updatedTiles

                                        val currentSelected = selectedTileIndices + index
                                        selectedTileIndices = currentSelected
                                        flipsCount++

                                        if (currentSelected.size == 2) {
                                            val idx1 = currentSelected[0]
                                            val idx2 = currentSelected[1]
                                            val tile1 = tiles[idx1]
                                            val tile2 = tiles[idx2]

                                            if (tile1.cardId == tile2.cardId && tile1.isQuestion != tile2.isQuestion) {
                                                // Match!
                                                pairsFound++
                                                particleEffectTrigger = System.currentTimeMillis()
                                                if (settingsState?.gameSoundEnabled != false) gameViewModel.soundManager.playCardMatchSound()
                                                if (settingsState?.gameHapticsEnabled != false) gameViewModel.hapticHelper.vibrateSuccess()

                                                val matchedTiles = tiles.toMutableList()
                                                matchedTiles[idx1] = tile1.copy(isMatched = true)
                                                matchedTiles[idx2] = tile2.copy(isMatched = true)
                                                tiles = matchedTiles
                                                selectedTileIndices = emptyList()

                                                if (pairsFound >= totalPairs) {
                                                    isTimerRunning = false
                                                    gameState = "END_GAME"
                                                }
                                            } else {
                                                // Mismatch -> flip back after 800ms
                                                if (settingsState?.gameSoundEnabled != false) gameViewModel.soundManager.playWrongSound()
                                                if (settingsState?.gameHapticsEnabled != false) gameViewModel.hapticHelper.vibrateError()

                                                coroutineScope.launch {
                                                    delay(800)
                                                    val resetTiles = tiles.toMutableList()
                                                    resetTiles[idx1] = resetTiles[idx1].copy(isFlipped = false)
                                                    resetTiles[idx2] = resetTiles[idx2].copy(isFlipped = false)
                                                    tiles = resetTiles
                                                    selectedTileIndices = emptyList()
                                                }
                                            }
                                        }
                                    }
                                }
                            )
                        }
                    }
                }

                if (particleEffectTrigger > 0L) {
                    ParticleBurstEffect(
                        trigger = particleEffectTrigger,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
            }
        }
        return
    }

    // End Game Screen
    if (gameState == "END_GAME") {
        val minFlips = totalPairs * 2
        val extraFlips = (flipsCount - minFlips).coerceAtLeast(0)
        val scoreCalculated = (1000 - (elapsedTimeSeconds * 2) - (extraFlips * 10)).coerceAtLeast(100)
        val stars = when {
            elapsedTimeSeconds <= 60 && flipsCount <= minFlips + 4 -> 3
            elapsedTimeSeconds <= 120 -> 2
            else -> 1
        }
        val xpEarned = (scoreCalculated / GameType.CARD_MATCH.xpDivisor).coerceAtMost(150)

        LaunchedEffect(Unit) {
            gameViewModel.saveGameResult(
                GameSessionResult(
                    gameType = GameType.CARD_MATCH,
                    finalScore = scoreCalculated,
                    totalQuestions = totalPairs,
                    correctCount = totalPairs,
                    survivalTimeSeconds = elapsedTimeSeconds,
                    xpEarned = xpEarned,
                    starsEarned = stars
                )
            )
            if (settingsState?.gameSoundEnabled != false) gameViewModel.soundManager.playVictoryFanfare()
        }

        Scaffold { paddingValues ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Spacer(modifier = Modifier.height(20.dp))

                    Text(
                        text = "Board Cleared! 🧩",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        for (s in 1..3) {
                            Icon(
                                imageVector = Icons.Default.Star,
                                contentDescription = null,
                                tint = if (s <= stars) Color(0xFFF59E0B) else Color.LightGray,
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "$scoreCalculated",
                        fontSize = 60.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = tealColor
                    )
                    Text(
                        text = "FINAL SCORE",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(30.dp))

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            StatRow("Time Elapsed", "${elapsedTimeSeconds / 60}m ${elapsedTimeSeconds % 60}s")
                            StatRow("Total Flips", "$flipsCount (min $minFlips)")
                            StatRow("Accuracy Rating", if (extraFlips <= 2) "Perfect 🎯" else "Good 👍")
                            StatRow("XP Earned", "+$xpEarned XP")
                        }
                    }
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Button(
                        onClick = { gameState = "PRE_GAME" },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = tealColor),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Play Again", fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = onBackToGames,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(14.dp)
                    ) {
                        Text("Back to Games")
                    }
                }
            }
        }
    }
}

@Composable
fun MatchTileItem(
    tile: MatchTile,
    onClick: () -> Unit
) {
    val rotation by animateFloatAsState(
        targetValue = if (tile.isFlipped || tile.isMatched) 180f else 0f,
        animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing)
    )

    val purpleColor = Color(0xFF7C3AED)
    val tealColor = Color(0xFF0D9488)

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(84.dp)
            .graphicsLayer {
                rotationY = rotation
                cameraDistance = 12f * density
            }
            .clickable(enabled = !tile.isFlipped && !tile.isMatched) { onClick() },
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = when {
                tile.isMatched -> Color(0xFF10B981).copy(alpha = 0.25f)
                tile.isFlipped -> if (tile.isQuestion) purpleColor else tealColor
                else -> tealColor
            }
        ),
        border = if (tile.isMatched) BorderStroke(2.dp, Color(0xFF10B981)) else null
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(6.dp),
            contentAlignment = Alignment.Center
        ) {
            if (rotation <= 90f) {
                // Face down
                Icon(
                    imageVector = Icons.Default.QuestionMark,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.8f),
                    modifier = Modifier.size(24.dp)
                )
            } else {
                // Face up
                Box(modifier = Modifier.graphicsLayer { rotationY = 180f }) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Text(
                            text = if (tile.isQuestion) "❓" else "✓",
                            fontSize = 11.sp,
                            modifier = Modifier.align(Alignment.TopStart)
                        )
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            com.example.ui.components.MarqueeText(
                                text = tile.text,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}
