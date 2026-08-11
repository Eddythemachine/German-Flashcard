package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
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

@Composable
fun SpeedBlitzScreen(
    gameViewModel: GameViewModel,
    settingsViewModel: SettingsViewModel? = null,
    onBackToGames: () -> Unit
) {
    val activeCards by gameViewModel.activeCards.collectAsState()
    val settingsState by settingsViewModel?.uiState?.collectAsState() ?: remember { mutableStateOf(null) }

    var gameState by remember { mutableStateOf("PRE_GAME") } // PRE_GAME, PLAYING, END_GAME
    var cardCountOption by remember { mutableIntStateOf(20) }
    var timeOptionSeconds by remember { mutableIntStateOf(15) }
    var germanToEnglish by remember { mutableStateOf(true) }

    var gameCards by remember { mutableStateOf<List<FlashcardEntity>>(emptyList()) }
    var currentCardIndex by remember { mutableIntStateOf(0) }

    var score by remember { mutableIntStateOf(0) }
    var combo by remember { mutableIntStateOf(0) }
    var maxCombo by remember { mutableIntStateOf(0) }
    var correctCount by remember { mutableIntStateOf(0) }
    var fastestAnswerMs by remember { mutableLongStateOf(99999L) }

    var options by remember { mutableStateOf<List<String>>(emptyList()) }
    var selectedOptionIndex by remember { mutableStateOf<Int?>(null) }
    var isAnswerCorrect by remember { mutableStateOf<Boolean?>(null) }

    var cardStartTime by remember { mutableLongStateOf(0L) }
    var timeRemainingFraction by remember { mutableFloatStateOf(1f) }
    var isTimerRunning by remember { mutableStateOf(false) }

    var scoreEffectTrigger by remember { mutableLongStateOf(0L) }
    var lastPointsGained by remember { mutableIntStateOf(0) }
    var showExitDialog by remember { mutableStateOf(false) }

    val purpleColor = Color(0xFF7C3AED)

    // Pre-Game Setup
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Start
                ) {
                    IconButton(onClick = onBackToGames) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Surface(
                        shape = CircleShape,
                        color = purpleColor.copy(alpha = 0.15f),
                        modifier = Modifier.size(80.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(text = "⚡", fontSize = 42.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "Speed Blitz",
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Rapid-fire testing with shrinking countdown",
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(30.dp))

                    // Option 1: Card Count
                    Text(
                        text = "Session Length",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(10, 20, 30).forEach { count ->
                            val isSel = cardCountOption == count
                            Button(
                                onClick = { cardCountOption = count },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isSel) purpleColor else MaterialTheme.colorScheme.surfaceVariant
                                )
                            ) {
                                Text("$count cards", color = if (isSel) Color.White else MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // Option 2: Time Per Card
                    Text(
                        text = "Time Per Card",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf(8, 12, 15, 25, 40).forEach { secs ->
                            val isSel = timeOptionSeconds == secs
                            Button(
                                onClick = { timeOptionSeconds = secs },
                                modifier = Modifier.weight(1f),
                                contentPadding = PaddingValues(horizontal = 2.dp, vertical = 8.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isSel) purpleColor else MaterialTheme.colorScheme.surfaceVariant
                                )
                            ) {
                                Text("${secs}s", fontSize = 12.sp, color = if (isSel) Color.White else MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // Option 3: Direction
                    Text(
                        text = "Question Mode",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val sel1 = germanToEnglish
                        Button(
                            onClick = { germanToEnglish = true },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (sel1) purpleColor else MaterialTheme.colorScheme.surfaceVariant
                            )
                        ) {
                            Text("🇩🇪 German → 🇬🇧", fontSize = 12.sp, color = if (sel1) Color.White else MaterialTheme.colorScheme.onSurface)
                        }
                        Button(
                            onClick = { germanToEnglish = false },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (!sel1) purpleColor else MaterialTheme.colorScheme.surfaceVariant
                            )
                        ) {
                            Text("🇬🇧 English → 🇩🇪", fontSize = 12.sp, color = if (!sel1) Color.White else MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }

                Button(
                    onClick = {
                        val shuffled = activeCards.shuffled().take(cardCountOption)
                        if (shuffled.isNotEmpty()) {
                            gameCards = shuffled
                            currentCardIndex = 0
                            score = 0
                            combo = 0
                            maxCombo = 0
                            correctCount = 0
                            fastestAnswerMs = 99999L
                            gameState = "PLAYING"
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = purpleColor),
                    shape = RoundedCornerShape(16.dp),
                    enabled = activeCards.isNotEmpty()
                ) {
                    Text(
                        text = "Start Blitz ⚡",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
        return
    }

    // Helper to generate options for current card
    fun prepareCurrentCardOptions(card: FlashcardEntity) {
        val correctAnswer = card.germanAnswer
        val sameChapter = activeCards.filter { it.id != card.id && it.deckId == card.deckId && it.chapterIndex == card.chapterIndex && it.germanAnswer != correctAnswer }
        val sameDeck = activeCards.filter { it.id != card.id && it.deckId == card.deckId && it.germanAnswer != correctAnswer }
        val allOther = activeCards.filter { it.id != card.id && it.germanAnswer != correctAnswer }

        val pool = (sameChapter.shuffled() + sameDeck.shuffled() + allOther.shuffled()).distinctBy { it.germanAnswer }
        val wrongAnswers = pool.take(3).map { it.germanAnswer }
        val fallbacks = listOf("Andere Option", "Falsche Antwort", "Nicht zutreffend")
        val fullWrong = (wrongAnswers + fallbacks).distinct().filter { it != correctAnswer }.take(3)

        options = (listOf(correctAnswer) + fullWrong).shuffled()
        selectedOptionIndex = null
        isAnswerCorrect = null
        cardStartTime = System.currentTimeMillis()
        timeRemainingFraction = 1f
        isTimerRunning = true

        if (settingsState?.gameAutoReadEnabled != false) {
            gameViewModel.playTts(card.germanQuestion)
        }
    }

    LaunchedEffect(gameState, currentCardIndex) {
        if (gameState == "PLAYING" && gameCards.isNotEmpty() && currentCardIndex in gameCards.indices) {
            prepareCurrentCardOptions(gameCards[currentCardIndex])
        }
    }

    // Timer loop for active card
    LaunchedEffect(gameState, currentCardIndex, isTimerRunning) {
        if (gameState == "PLAYING" && isTimerRunning) {
            val totalDurationMs = timeOptionSeconds * 1000L
            while (isTimerRunning) {
                val elapsed = System.currentTimeMillis() - cardStartTime
                val remaining = totalDurationMs - elapsed
                if (remaining <= 0) {
                    timeRemainingFraction = 0f
                    isTimerRunning = false
                    // Timeout handling
                    isAnswerCorrect = false
                    combo = 0
                    if (settingsState?.gameSoundEnabled != false) gameViewModel.soundManager.playWrongSound()
                    if (settingsState?.gameHapticsEnabled != false) gameViewModel.hapticHelper.vibrateError()

                    delay(800)
                    if (currentCardIndex + 1 < gameCards.size) {
                        currentCardIndex++
                    } else {
                        gameState = "END_GAME"
                    }
                    break
                } else {
                    timeRemainingFraction = remaining.toFloat() / totalDurationMs.toFloat()
                }
                delay(50)
            }
        }
    }

    if (showExitDialog) {
        AlertDialog(
            onDismissRequest = { showExitDialog = false },
            title = { Text("Quit Game?") },
            text = { Text("Your progress for this Blitz session will be lost.") },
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

    if (gameState == "PLAYING") {
        val currentCard = gameCards.getOrNull(currentCardIndex) ?: return
        val coroutineScope = androidx.compose.runtime.rememberCoroutineScope()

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

                        val comboLabel = when {
                            combo >= 10 -> "3.0"
                            combo >= 6 -> "2.0"
                            combo >= 3 -> "1.5"
                            else -> "1.0"
                        }
                        Text(
                            text = if (combo >= 3) "x$comboLabel COMBO 🔥" else "Card ${currentCardIndex + 1} / ${gameCards.size}",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = if (combo >= 3) Color(0xFFF59E0B) else MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        Text(
                            text = "Score: $score",
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 16.sp,
                            color = purpleColor
                        )
                    }

                    // Countdown Progress Bar
                    val barColor = if (timeRemainingFraction < 0.25f) Color(0xFFEF4444) else purpleColor
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(timeRemainingFraction)
                                .height(6.dp)
                                .background(barColor)
                        )
                    }

                    Spacer(modifier = Modifier.height(24.dp))

                    // Question Card
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(180.dp),
                            shape = RoundedCornerShape(24.dp),
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.3f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(20.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(
                                        text = if (germanToEnglish) currentCard.germanQuestion else currentCard.englishQuestion,
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )

                                    if (germanToEnglish) {
                                        Spacer(modifier = Modifier.height(8.dp))
                                        Text(
                                            text = "🔊 Tap to hear",
                                            fontSize = 12.sp,
                                            color = purpleColor,
                                            modifier = Modifier.clickable { gameViewModel.playTts(currentCard.germanQuestion) }
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(30.dp))

                        // 2x2 Answer Grid
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            for (row in 0 until 2) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    for (col in 0 until 2) {
                                        val optIndex = row * 2 + col
                                        if (optIndex in options.indices) {
                                            val optionText = options[optIndex]
                                            val correctAnswer = if (germanToEnglish) currentCard.englishAnswer else currentCard.germanAnswer
                                            val isSelected = selectedOptionIndex == optIndex

                                            val btnBg = when {
                                                isSelected && isAnswerCorrect == true -> Color(0xFF10B981)
                                                isSelected && isAnswerCorrect == false -> Color(0xFFEF4444)
                                                selectedOptionIndex != null && optionText == correctAnswer -> Color(0xFF10B981)
                                                else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
                                            }

                                            Card(
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .height(72.dp)
                                                    .clickable(enabled = selectedOptionIndex == null) {
                                                        selectedOptionIndex = optIndex
                                                        isTimerRunning = false

                                                        val answerTimeMs = System.currentTimeMillis() - cardStartTime
                                                        if (answerTimeMs < fastestAnswerMs) fastestAnswerMs = answerTimeMs

                                                        val correct = optionText == correctAnswer
                                                        isAnswerCorrect = correct

                                                        if (correct) {
                                                            correctCount++
                                                            combo++
                                                            if (combo > maxCombo) maxCombo = combo

                                                            val comboMultiplier = when {
                                                                combo >= 10 -> 3.0f
                                                                combo >= 6 -> 2.0f
                                                                combo >= 3 -> 1.5f
                                                                else -> 1.0f
                                                            }
                                                            val timeBonus = (timeRemainingFraction * 100).toInt()
                                                            val ptsGained = ((100 + timeBonus) * comboMultiplier).toInt()
                                                            score += ptsGained
                                                            lastPointsGained = ptsGained
                                                            scoreEffectTrigger = System.currentTimeMillis()

                                                            if (settingsState?.gameSoundEnabled != false) gameViewModel.soundManager.playCorrectSound()
                                                            if (settingsState?.gameHapticsEnabled != false) gameViewModel.hapticHelper.vibrateSuccess()
                                                        } else {
                                                            combo = 0
                                                            if (settingsState?.gameSoundEnabled != false) gameViewModel.soundManager.playWrongSound()
                                                            if (settingsState?.gameHapticsEnabled != false) gameViewModel.hapticHelper.vibrateError()
                                                        }

                                                        coroutineScope.launch {
                                                            delay(800)
                                                            if (currentCardIndex + 1 < gameCards.size) {
                                                                currentCardIndex++
                                                            } else {
                                                                gameState = "END_GAME"
                                                            }
                                                        }
                                                    },
                                                shape = RoundedCornerShape(16.dp),
                                                colors = CardDefaults.cardColors(containerColor = btnBg)
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .padding(8.dp),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Text(
                                                        text = optionText,
                                                        fontSize = 14.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        textAlign = TextAlign.Center,
                                                        color = if (selectedOptionIndex != null && (isSelected || optionText == correctAnswer)) Color.White else MaterialTheme.colorScheme.onSurface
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

                // Score popup floating effect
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
        val xpEarned = (score / GameType.SPEED_BLITZ.xpDivisor).coerceAtMost(150)

        LaunchedEffect(Unit) {
            gameViewModel.saveGameResult(
                GameSessionResult(
                    gameType = GameType.SPEED_BLITZ,
                    finalScore = score,
                    totalQuestions = totalQ,
                    correctCount = correctCount,
                    longestCombo = maxCombo,
                    fastestAnswerMs = if (fastestAnswerMs < 99999L) fastestAnswerMs else 0L,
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
                        text = "Blitz Complete! ⚡",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Stars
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
                        color = purpleColor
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
                            StatRow("Accuracy", "$accuracy%")
                            StatRow("Longest Combo", "🔥 $maxCombo")
                            StatRow("Fastest Answer", if (fastestAnswerMs < 99999L) "${fastestAnswerMs / 1000f}s" else "N/A")
                            StatRow("XP Earned", "+$xpEarned XP")
                        }
                    }
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Button(
                        onClick = {
                            gameState = "PLAYING"
                            gameCards = gameCards.shuffled()
                            currentCardIndex = 0
                            score = 0
                            combo = 0
                            maxCombo = 0
                            correctCount = 0
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = purpleColor),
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
fun StatRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
        Text(text = value, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurface)
    }
}
