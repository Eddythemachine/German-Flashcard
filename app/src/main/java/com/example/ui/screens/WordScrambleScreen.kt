package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Refresh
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
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.FlashcardEntity
import com.example.data.model.GameSessionResult
import com.example.data.model.GameType
import com.example.ui.components.FloatingScoreText
import com.example.ui.components.ParticleBurstEffect
import com.example.ui.viewmodel.GameViewModel
import com.example.ui.viewmodel.SettingsViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

data class ScrambleTile(val id: Int, val char: Char)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WordScrambleScreen(
    gameViewModel: GameViewModel,
    settingsViewModel: SettingsViewModel? = null,
    onBackToGames: () -> Unit
) {
    val activeCards by gameViewModel.activeCards.collectAsState()
    val settingsState by settingsViewModel?.uiState?.collectAsState() ?: remember { mutableStateOf(null) }

    var gameState by remember { mutableStateOf("PRE_GAME") } // PRE_GAME, PLAYING, END_GAME
    var roundsOption by remember { mutableIntStateOf(10) }
    var timePerWordOptionSeconds by remember { mutableIntStateOf(60) }
    var showEnglishHint by remember { mutableStateOf(true) }

    var gameCards by remember { mutableStateOf<List<FlashcardEntity>>(emptyList()) }
    var currentCardIndex by remember { mutableIntStateOf(0) }

    var score by remember { mutableIntStateOf(0) }
    var correctCount by remember { mutableIntStateOf(0) }
    var attemptsOnCurrentCard by remember { mutableIntStateOf(1) }

    var reshufflesLeft by remember { mutableIntStateOf(3) }
    var hintsLeft by remember { mutableIntStateOf(2) }

    var targetSlots by remember { mutableStateOf<List<ScrambleTile?>>(emptyList()) }
    var poolTiles by remember { mutableStateOf<List<ScrambleTile>>(emptyList()) }
    var targetAnswerClean by remember { mutableStateOf("") } // Clean uppercase German text

    var roundStartTimeMs by remember { mutableLongStateOf(0L) }
    var timeRemainingSeconds by remember { mutableIntStateOf(30) }
    var isTimerRunning by remember { mutableStateOf(false) }

    var isCheckError by remember { mutableStateOf(false) }
    var isCheckSuccess by remember { mutableStateOf(false) }
    var scoreEffectTrigger by remember { mutableLongStateOf(0L) }
    var lastPointsGained by remember { mutableIntStateOf(0) }
    var showExitDialog by remember { mutableStateOf(false) }

    val indigoColor = Color(0xFF4F46E5)

    // Pre-game Setup Screen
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
                        color = indigoColor.copy(alpha = 0.15f),
                        modifier = Modifier.size(80.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(text = "🌪️", fontSize = 42.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "Word Scramble",
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Unscramble letter tiles to spell the German word",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(30.dp))

                    Text(
                        text = "Number of Rounds",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(10, 20, 30).forEach { r ->
                            val isSel = roundsOption == r
                            Button(
                                onClick = { roundsOption = r },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isSel) indigoColor else MaterialTheme.colorScheme.surfaceVariant
                                )
                            ) {
                                Text("$r rounds", color = if (isSel) Color.White else MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(18.dp))

                    Text(
                        text = "Time Per Word",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(
                            30 to "30s ⚡",
                            60 to "60s ⏱️",
                            120 to "120s ☕",
                            0 to "Zen 🧘"
                        ).forEach { (secs, label) ->
                            val isSel = timePerWordOptionSeconds == secs
                            Button(
                                onClick = { timePerWordOptionSeconds = secs },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 2.dp, vertical = 8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isSel) indigoColor else MaterialTheme.colorScheme.surfaceVariant
                                )
                            ) {
                                Text(label, fontSize = 11.sp, color = if (isSel) Color.White else MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("English Clue Hint", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text("Show English translation as reference", fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Switch(
                                checked = showEnglishHint,
                                onCheckedChange = { showEnglishHint = it }
                            )
                        }
                    }
                }

                Button(
                    onClick = {
                        val sample = activeCards.shuffled().take(roundsOption)
                        if (sample.isNotEmpty()) {
                            gameCards = sample
                            currentCardIndex = 0
                            score = 0
                            correctCount = 0
                            reshufflesLeft = 3
                            hintsLeft = 2
                            gameState = "PLAYING"
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = indigoColor),
                    shape = RoundedCornerShape(16.dp),
                    enabled = activeCards.isNotEmpty()
                ) {
                    Text("Start Scramble 🌪️", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }
        return
    }

    // Prepare Word Scramble Round
    fun setupRoundForCard(card: FlashcardEntity) {
        val targetText = card.germanAnswer.trim().uppercase()
        targetAnswerClean = targetText.replace(" ", "")

        val tilesList = mutableListOf<ScrambleTile>()
        var tileId = 0

        val words = targetText.split(" ")
        val scrambledChars = words.flatMap { word ->
            val chars = word.toList()
            if (chars.size > 1) {
                var shuffled = chars.shuffled()
                if (shuffled == chars && chars.size > 2) shuffled = chars.shuffled()
                shuffled
            } else chars
        }

        scrambledChars.forEach { ch ->
            tilesList.add(ScrambleTile(tileId++, ch))
        }

        poolTiles = tilesList
        targetSlots = List(tilesList.size) { null }
        attemptsOnCurrentCard = 1
        roundStartTimeMs = System.currentTimeMillis()
        timeRemainingSeconds = if (timePerWordOptionSeconds > 0) timePerWordOptionSeconds else 9999
        isTimerRunning = true
        isCheckError = false
        isCheckSuccess = false

        if (settingsState?.gameAutoReadEnabled != false) {
            gameViewModel.playTts(card.germanQuestion)
        }
    }

    LaunchedEffect(gameState, currentCardIndex) {
        if (gameState == "PLAYING" && gameCards.isNotEmpty() && currentCardIndex in gameCards.indices) {
            setupRoundForCard(gameCards[currentCardIndex])
        }
    }

    // Timer Loop
    LaunchedEffect(gameState, currentCardIndex, isTimerRunning) {
        if (gameState == "PLAYING" && isTimerRunning && timePerWordOptionSeconds > 0) {
            while (isTimerRunning && timeRemainingSeconds > 0) {
                delay(1000)
                timeRemainingSeconds--
            }
            if (timeRemainingSeconds <= 0 && isTimerRunning) {
                isTimerRunning = false
                if (settingsState?.gameSoundEnabled != false) gameViewModel.soundManager.playWrongSound()
                if (settingsState?.gameHapticsEnabled != false) gameViewModel.hapticHelper.vibrateError()

                delay(800)
                if (currentCardIndex + 1 < gameCards.size) {
                    currentCardIndex++
                } else {
                    gameState = "END_GAME"
                }
            }
        }
    }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            title = { Text("Quit Game?") },
            text = { Text("Your scramble score for this session will be lost.") },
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
        val currentCard = gameCards.getOrNull(currentCardIndex) ?: return
        val coroutineScope = androidx.compose.runtime.rememberCoroutineScope()

        Scaffold { paddingValues ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    // Header Bar
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { showExitDialog = true }) {
                                Icon(Icons.Default.Close, contentDescription = "Exit")
                            }

                            Text(
                                text = "Round ${currentCardIndex + 1} / ${gameCards.size}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )

                            Text(
                                text = "Score: $score",
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 16.sp,
                                color = indigoColor
                            )
                        }

                        // Countdown bar
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (timePerWordOptionSeconds > 0) "⏱ $timeRemainingSeconds s" else "⏱ ♾️ Zen Mode",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = if (timePerWordOptionSeconds > 0 && timeRemainingSeconds <= 5) Color.Red else MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            // Action buttons: Reshuffle & Hint
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.clickable(enabled = reshufflesLeft > 0) {
                                        if (reshufflesLeft > 0) {
                                            reshufflesLeft--
                                            poolTiles = poolTiles.shuffled()
                                        }
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("🔀 $reshufflesLeft", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    modifier = Modifier.clickable(enabled = hintsLeft > 0 && targetSlots.contains(null)) {
                                        if (hintsLeft > 0) {
                                            hintsLeft--
                                            // Place first missing correct character
                                            val nonSpaceChars = targetAnswerClean.filter { it != ' ' }
                                            val firstEmptyIdx = targetSlots.indexOfFirst { it == null }
                                            if (firstEmptyIdx in nonSpaceChars.indices) {
                                                val neededChar = nonSpaceChars[firstEmptyIdx]
                                                val foundInPool = poolTiles.find { it.char == neededChar }
                                                if (foundInPool != null) {
                                                    val newPool = poolTiles - foundInPool
                                                    val newSlots = targetSlots.toMutableList()
                                                    newSlots[firstEmptyIdx] = foundInPool
                                                    poolTiles = newPool
                                                    targetSlots = newSlots
                                                    score = (score - 50).coerceAtLeast(0)
                                                }
                                            }
                                        }
                                    }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.Lightbulb, contentDescription = null, tint = Color(0xFFF59E0B), modifier = Modifier.size(14.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("💡 $hintsLeft", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }

                    // English Clue Box
                    if (showEnglishHint) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("TRANSLATION CLUE", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = currentCard.englishAnswer,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }

                    // Target Slots Zone
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("TAP OR DROP TILES BELOW", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(10.dp))

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            targetSlots.forEachIndexed { idx, tile ->
                                val slotBorder = when {
                                    isCheckSuccess -> Color(0xFF10B981)
                                    isCheckError -> Color(0xFFEF4444)
                                    else -> indigoColor
                                }

                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (tile != null) slotBorder else MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(2.dp, slotBorder),
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clickable(enabled = tile != null) {
                                            if (tile != null) {
                                                // Return tile to pool
                                                val newSlots = targetSlots.toMutableList()
                                                newSlots[idx] = null
                                                targetSlots = newSlots
                                                poolTiles = poolTiles + tile
                                                isCheckError = false
                                            }
                                        }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = tile?.char?.toString() ?: "",
                                            fontSize = 20.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = if (tile != null) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Pool Tiles Zone
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("AVAILABLE LETTERS", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(modifier = Modifier.height(10.dp))

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            poolTiles.forEach { tile ->
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = indigoColor,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .clickable {
                                            // Move to first empty slot
                                            val emptyIdx = targetSlots.indexOfFirst { it == null }
                                            if (emptyIdx != -1) {
                                                val newSlots = targetSlots.toMutableList()
                                                newSlots[emptyIdx] = tile
                                                targetSlots = newSlots
                                                poolTiles = poolTiles - tile
                                                isCheckError = false
                                            }
                                        }
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = tile.char.toString(),
                                            fontSize = 20.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.White
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Check Answer Button
                    Button(
                        onClick = {
                            val userSpelled = targetSlots.map { it?.char ?: "" }.joinToString("")
                            val cleanTarget = targetAnswerClean.filter { it != ' ' }

                            if (userSpelled.equals(cleanTarget, ignoreCase = true)) {
                                // Correct!
                                isCheckSuccess = true
                                isTimerRunning = false
                                correctCount++

                                val timeTakenSec = 30 - timeRemainingSeconds
                                val timeBonus = (timeRemainingSeconds * 2)
                                val basePts = when (attemptsOnCurrentCard) {
                                    1 -> if (timeTakenSec < 10) 200 else 150
                                    2 -> 100
                                    else -> 50
                                }
                                val ptsGained = basePts + timeBonus
                                score += ptsGained
                                lastPointsGained = ptsGained
                                scoreEffectTrigger = System.currentTimeMillis()

                                if (settingsState?.gameSoundEnabled != false) gameViewModel.soundManager.playCorrectSound()
                                if (settingsState?.gameHapticsEnabled != false) gameViewModel.hapticHelper.vibrateSuccess()

                                coroutineScope.launch {
                                    delay(800)
                                    if (currentCardIndex + 1 < gameCards.size) {
                                        currentCardIndex++
                                    } else {
                                        gameState = "END_GAME"
                                    }
                                }
                            } else {
                                // Wrong
                                isCheckError = true
                                attemptsOnCurrentCard++
                                score = (score - 25).coerceAtLeast(0)

                                if (settingsState?.gameSoundEnabled != false) gameViewModel.soundManager.playWrongSound()
                                if (settingsState?.gameHapticsEnabled != false) gameViewModel.hapticHelper.vibrateError()
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = if (isCheckSuccess) Color(0xFF10B981) else indigoColor),
                        shape = RoundedCornerShape(14.dp),
                        enabled = !targetSlots.contains(null)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.Check, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Check Spelling", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                        }
                    }
                }

                if (scoreEffectTrigger > 0L) {
                    FloatingScoreText(
                        scoreText = "+$lastPointsGained",
                        isPositive = true,
                        trigger = scoreEffectTrigger,
                        modifier = Modifier.align(Alignment.TopEnd).padding(top = 10.dp, end = 20.dp)
                    )
                    ParticleBurstEffect(
                        trigger = scoreEffectTrigger,
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
            }
        }
        return
    }

    // End Game Screen
    if (gameState == "END_GAME") {
        val totalQ = gameCards.size
        val accuracy = if (totalQ > 0) ((correctCount.toFloat() / totalQ.toFloat()) * 100).toInt() else 0
        val stars = when {
            accuracy >= 85 -> 3
            accuracy >= 60 -> 2
            else -> 1
        }
        val xpEarned = (score / GameType.WORD_SCRAMBLE.xpDivisor).coerceAtMost(150)

        LaunchedEffect(Unit) {
            gameViewModel.saveGameResult(
                GameSessionResult(
                    gameType = GameType.WORD_SCRAMBLE,
                    finalScore = score,
                    totalQuestions = totalQ,
                    correctCount = correctCount,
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
                        text = "Scramble Complete! 🌪️",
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
                        text = "$score",
                        fontSize = 60.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = indigoColor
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
                            StatRow("Words Solved", "$correctCount / $totalQ")
                            StatRow("Accuracy", "$accuracy%")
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
                        colors = ButtonDefaults.buttonColors(containerColor = indigoColor),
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
