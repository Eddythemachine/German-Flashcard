package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import androidx.compose.ui.unit.IntOffset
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
import kotlin.random.Random

data class FallingWordItem(
    val id: Long,
    val germanText: String,
    val englishAnswer: String,
    val options: List<String>,
    var posYFraction: Float = 0f, // 0.0 top -> 1.0 bottom
    val posXFraction: Float = 0.5f,
    var isFrozen: Boolean = false
)

enum class PowerUpType { FREEZE, BOMB, EXTRA_LIFE }

data class FallingPowerUp(
    val id: Long,
    val type: PowerUpType,
    val posXFraction: Float,
    var posYFraction: Float = 0f
)

@Composable
fun FallingWordsScreen(
    gameViewModel: GameViewModel,
    settingsViewModel: SettingsViewModel? = null,
    onBackToGames: () -> Unit
) {
    val activeCards by gameViewModel.activeCards.collectAsState()
    val settingsState by settingsViewModel?.uiState?.collectAsState() ?: remember { mutableStateOf(null) }

    var gameState by remember { mutableStateOf("PRE_GAME") } // PRE_GAME, PLAYING, END_GAME
    var playMode by remember { mutableStateOf("MULTIPLE_CHOICE") } // MULTIPLE_CHOICE or TYPE_ANSWER
    var speedOption by remember { mutableStateOf("Relaxed") } // Relaxed, Slow, Normal, Fast
    var livesOption by remember { mutableIntStateOf(3) } // 3, 5, 999 (Unlimited)

    var score by remember { mutableIntStateOf(0) }
    var lives by remember { mutableIntStateOf(3) }
    var level by remember { mutableIntStateOf(1) }
    var wordsAnswered by remember { mutableIntStateOf(0) }
    var wordsMissedCount by remember { mutableIntStateOf(0) }
    var missedWordsList by remember { mutableStateOf<List<Pair<String, String>>>(emptyList()) }

    var currentFallingWords by remember { mutableStateOf<List<FallingWordItem>>(emptyList()) }
    var activePowerUp by remember { mutableStateOf<FallingPowerUp?>(null) }
    var isFreezeActive by remember { mutableStateOf(false) }

    var typedInput by remember { mutableStateOf("") }
    var survivalTimeSeconds by remember { mutableIntStateOf(0) }
    var isGameLoopRunning by remember { mutableStateOf(false) }

    var scoreEffectTrigger by remember { mutableLongStateOf(0L) }
    var lastPointsGained by remember { mutableIntStateOf(0) }
    var showExitDialog by remember { mutableStateOf(false) }

    val amberColor = Color(0xFFF59E0B)
    val darkCanvasBg = Color(0xFF0C0C1E)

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
                        color = amberColor.copy(alpha = 0.15f),
                        modifier = Modifier.size(80.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(text = "💣", fontSize = 42.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "Falling Words",
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Translate falling German words before they hit the ground",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    Text("Play Mode", fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val isMc = playMode == "MULTIPLE_CHOICE"
                        Button(
                            onClick = { playMode = "MULTIPLE_CHOICE" },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = if (isMc) amberColor else MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Text("Multiple Choice", fontSize = 12.sp, color = if (isMc) Color.White else MaterialTheme.colorScheme.onSurface)
                        }
                        Button(
                            onClick = { playMode = "TYPE_ANSWER" },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = if (!isMc) amberColor else MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Text("Type Answer", fontSize = 12.sp, color = if (!isMc) Color.White else MaterialTheme.colorScheme.onSurface)
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text("Speed", fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("Relaxed 🧘", "Slow 🐢", "Normal ⚖️", "Fast 🐇").forEach { spd ->
                            val cleanName = spd.split(" ")[0]
                            val isSel = speedOption == cleanName
                            Button(
                                onClick = { speedOption = cleanName },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 2.dp, vertical = 8.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = if (isSel) amberColor else MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                Text(spd, fontSize = 10.sp, color = if (isSel) Color.White else MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text("Lives", fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(3 to "3 Lives ❤️", 5 to "5 Lives ❤️", 999 to "Practice ♾️").forEach { (lCount, label) ->
                            val isSel = livesOption == lCount
                            Button(
                                onClick = { livesOption = lCount },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = if (isSel) amberColor else MaterialTheme.colorScheme.surfaceVariant)
                            ) {
                                Text(label, fontSize = 11.sp, color = if (isSel) Color.White else MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        if (activeCards.isNotEmpty()) {
                            score = 0
                            lives = livesOption
                            level = 1
                            wordsAnswered = 0
                            wordsMissedCount = 0
                            missedWordsList = emptyList()
                            currentFallingWords = emptyList()
                            activePowerUp = null
                            survivalTimeSeconds = 0
                            isGameLoopRunning = true
                            gameState = "PLAYING"
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = amberColor),
                    shape = RoundedCornerShape(16.dp),
                    enabled = activeCards.isNotEmpty()
                ) {
                    Text("Start Falling 💣", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }
        return
    }

    // Helper to spawn a new falling word
    fun spawnFallingWord() {
        val card = activeCards.randomOrNull() ?: return
        val correctAnswer = card.germanAnswer
        val sameChapter = activeCards.filter { it.id != card.id && it.deckId == card.deckId && it.chapterIndex == card.chapterIndex && it.germanAnswer != correctAnswer }
        val sameDeck = activeCards.filter { it.id != card.id && it.deckId == card.deckId && it.germanAnswer != correctAnswer }
        val allOther = activeCards.filter { it.id != card.id && it.germanAnswer != correctAnswer }

        val pool = (sameChapter.shuffled() + sameDeck.shuffled() + allOther.shuffled()).distinctBy { it.germanAnswer }
        val distractors = pool.take(2).map { it.germanAnswer }
        val fallbacks = listOf("Andere Option", "Falsch")
        val fullWrong = (distractors + fallbacks).distinct().filter { it != correctAnswer }.take(2)
        val opts = (listOf(correctAnswer) + fullWrong).shuffled()

        val posX = Random.nextFloat() * 0.6f + 0.2f
        val newWord = FallingWordItem(
            id = System.currentTimeMillis() + Random.nextLong(100),
            germanText = card.germanQuestion,
            englishAnswer = correctAnswer,
            options = opts,
            posYFraction = 0f,
            posXFraction = posX
        )
        currentFallingWords = currentFallingWords + newWord
    }

    // Main Game Loop (Updates falling word positions and spawns new words)
    LaunchedEffect(gameState, isGameLoopRunning) {
        if (gameState == "PLAYING" && isGameLoopRunning) {
            val speedFactor = when (speedOption) {
                "Relaxed" -> 0.0035f
                "Slow" -> 0.0065f
                "Normal" -> 0.010f
                "Fast" -> 0.016f
                else -> 0.0035f
            }

            var tickCount = 0
            while (isGameLoopRunning) {
                delay(50)
                tickCount++
                if (tickCount % 20 == 0) survivalTimeSeconds++

                // Spawn new word if list is empty or periodically
                if (currentFallingWords.isEmpty() || (tickCount % 60 == 0 && currentFallingWords.size < 2)) {
                    spawnFallingWord()
                }

                // Occasionally spawn power up
                if (activePowerUp == null && Random.nextInt(100) < 3) {
                    val pType = PowerUpType.entries.random()
                    activePowerUp = FallingPowerUp(
                        id = System.currentTimeMillis(),
                        type = pType,
                        posXFraction = Random.nextFloat() * 0.6f + 0.2f,
                        posYFraction = 0f
                    )
                }

                // Move power up
                activePowerUp?.let { p ->
                    p.posYFraction += 0.015f
                    if (p.posYFraction >= 1f) activePowerUp = null
                }

                if (!isFreezeActive) {
                    val updated = mutableListOf<FallingWordItem>()
                    for (word in currentFallingWords) {
                        val newY = word.posYFraction + (speedFactor * (1f + (level * 0.1f)))
                        if (newY >= 0.82f) {
                            // Word hit bottom without answer!
                            wordsMissedCount++
                            missedWordsList = (missedWordsList + (word.germanText to word.englishAnswer)).takeLast(5)

                            if (livesOption < 999) {
                                lives--
                                if (settingsState?.gameSoundEnabled != false) gameViewModel.soundManager.playWrongSound()
                                if (settingsState?.gameHapticsEnabled != false) gameViewModel.hapticHelper.vibrateError()

                                if (lives <= 0) {
                                    isGameLoopRunning = false
                                    gameState = "END_GAME"
                                    break
                                }
                            }
                        } else {
                            word.posYFraction = newY
                            updated.add(word)
                        }
                    }
                    currentFallingWords = updated
                }
            }
        }
    }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            title = { Text("Quit Game?") },
            text = { Text("Your falling words score will be lost.") },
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
        val activeTargetWord = currentFallingWords.minByOrNull { 1f - it.posYFraction }
        val coroutineScope = androidx.compose.runtime.rememberCoroutineScope()

        Scaffold(containerColor = darkCanvasBg) { paddingValues ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
            ) {
                // Header Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { showExitDialog = true }) {
                        Icon(Icons.Default.Close, contentDescription = "Exit", tint = Color.White)
                    }

                    // Lives
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        if (livesOption >= 999) {
                            Text("♾️ Practice", color = Color.White, fontWeight = FontWeight.Bold)
                        } else {
                            for (l in 1..livesOption) {
                                Text(
                                    text = if (l <= lives) "❤️" else "🖤",
                                    fontSize = 18.sp
                                )
                            }
                        }
                    }

                    Text(
                        text = "Score: $score",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 16.sp,
                        color = amberColor
                    )
                }

                // Falling Words Items
                currentFallingWords.forEach { word ->
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(bottom = 160.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = amberColor,
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .offset {
                                    IntOffset(
                                        x = (word.posXFraction * 200).dp.roundToPx(),
                                        y = (word.posYFraction * 400).dp.roundToPx()
                                    )
                                }
                        ) {
                            Text(
                                text = word.germanText,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.Black,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                            )
                        }
                    }
                }

                // Power Up Item
                activePowerUp?.let { p ->
                    Box(modifier = Modifier.fillMaxSize().padding(bottom = 160.dp)) {
                        Surface(
                            shape = CircleShape,
                            color = when (p.type) {
                                PowerUpType.FREEZE -> Color(0xFF3B82F6)
                                PowerUpType.BOMB -> Color(0xFFEF4444)
                                PowerUpType.EXTRA_LIFE -> Color(0xFF10B981)
                            },
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .offset {
                                    IntOffset(
                                        x = (p.posXFraction * 200).dp.roundToPx(),
                                        y = (p.posYFraction * 400).dp.roundToPx()
                                    )
                                }
                                .clickable {
                                    when (p.type) {
                                        PowerUpType.FREEZE -> {
                                            isFreezeActive = true
                                            coroutineScope.launch {
                                                delay(3000)
                                                isFreezeActive = false
                                            }
                                        }
                                        PowerUpType.BOMB -> {
                                            currentFallingWords = emptyList()
                                            score += 100
                                        }
                                        PowerUpType.EXTRA_LIFE -> {
                                            if (lives < 5) lives++
                                        }
                                    }
                                    activePowerUp = null
                                }
                        ) {
                            Text(
                                text = when (p.type) {
                                    PowerUpType.FREEZE -> "⏸"
                                    PowerUpType.BOMB -> "💥"
                                    PowerUpType.EXTRA_LIFE -> "❤️"
                                },
                                fontSize = 20.sp,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                }

                // Bottom Controls Area
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    if (playMode == "MULTIPLE_CHOICE" && activeTargetWord != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            activeTargetWord.options.forEach { option ->
                                Button(
                                    onClick = {
                                        if (option == activeTargetWord.englishAnswer) {
                                            // Correct!
                                            currentFallingWords = currentFallingWords - activeTargetWord
                                            wordsAnswered++
                                            if (wordsAnswered % 5 == 0) level++

                                            val ptsGained = 50 * level
                                            score += ptsGained
                                            lastPointsGained = ptsGained
                                            scoreEffectTrigger = System.currentTimeMillis()

                                            if (settingsState?.gameSoundEnabled != false) gameViewModel.soundManager.playCorrectSound()
                                            if (settingsState?.gameHapticsEnabled != false) gameViewModel.hapticHelper.vibrateSuccess()
                                        } else {
                                            // Wrong option
                                            if (livesOption < 999) lives--
                                            if (settingsState?.gameSoundEnabled != false) gameViewModel.soundManager.playWrongSound()
                                            if (settingsState?.gameHapticsEnabled != false) gameViewModel.hapticHelper.vibrateError()

                                            if (lives <= 0 && livesOption < 999) {
                                                isGameLoopRunning = false
                                                gameState = "END_GAME"
                                            }
                                        }
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = amberColor),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(option, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.Black, textAlign = TextAlign.Center)
                                }
                            }
                        }
                    } else if (playMode == "TYPE_ANSWER") {
                        // Special characters bar
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 6.dp),
                            horizontalArrangement = Arrangement.Center
                        ) {
                            listOf("ä", "ö", "ü", "Ä", "Ö", "Ü", "ß").forEach { charStr ->
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color.White.copy(alpha = 0.2f),
                                    modifier = Modifier
                                        .padding(horizontal = 4.dp)
                                        .clickable { typedInput += charStr }
                                ) {
                                    Text(
                                        text = charStr,
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }

                        OutlinedTextField(
                            value = typedInput,
                            onValueChange = { input ->
                                typedInput = input
                                if (activeTargetWord != null && input.trim().equals(activeTargetWord.englishAnswer, ignoreCase = true)) {
                                    // Correct typed match!
                                    currentFallingWords = currentFallingWords - activeTargetWord
                                    wordsAnswered++
                                    typedInput = ""
                                    if (wordsAnswered % 5 == 0) level++

                                    val ptsGained = 50 * level
                                    score += ptsGained
                                    lastPointsGained = ptsGained
                                    scoreEffectTrigger = System.currentTimeMillis()

                                    if (settingsState?.gameSoundEnabled != false) gameViewModel.soundManager.playCorrectSound()
                                    if (settingsState?.gameHapticsEnabled != false) gameViewModel.hapticHelper.vibrateSuccess()
                                }
                            },
                            placeholder = { Text("Type English translation...", color = Color.Gray) },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = amberColor,
                                unfocusedBorderColor = Color.Gray,
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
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
        val xpEarned = (score / GameType.FALLING_WORDS.xpDivisor).coerceAtMost(150)

        LaunchedEffect(Unit) {
            gameViewModel.saveGameResult(
                GameSessionResult(
                    gameType = GameType.FALLING_WORDS,
                    finalScore = score,
                    totalQuestions = wordsAnswered + wordsMissedCount,
                    correctCount = wordsAnswered,
                    survivalTimeSeconds = survivalTimeSeconds,
                    xpEarned = xpEarned,
                    starsEarned = if (wordsAnswered >= 15) 3 else if (wordsAnswered >= 8) 2 else 1,
                    maxLevel = level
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
                        text = "Game Over! 💣",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "$score",
                        fontSize = 60.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = amberColor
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
                            StatRow("Words Caught", "$wordsAnswered")
                            StatRow("Survival Time", "${survivalTimeSeconds}s")
                            StatRow("Highest Level Reached", "Level $level")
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
                        colors = ButtonDefaults.buttonColors(containerColor = amberColor),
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
