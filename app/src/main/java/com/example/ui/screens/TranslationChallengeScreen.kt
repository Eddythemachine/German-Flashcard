package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.FlashcardEntity
import com.example.data.model.GameSessionResult
import com.example.data.model.GameType
import com.example.ui.components.ExpandableAutoHeightCard
import com.example.ui.components.GermanCharacterBar
import androidx.compose.material3.TextButton
import androidx.compose.ui.text.font.FontStyle
import com.example.utils.GrammarMatch
import com.example.ui.components.MarqueeText
import com.example.ui.viewmodel.GameViewModel
import com.example.ui.viewmodel.SettingsViewModel
import com.example.utils.LanguageToolService
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.min

@Composable
fun TranslationChallengeScreen(
    gameViewModel: GameViewModel,
    settingsViewModel: SettingsViewModel? = null,
    onBackToGames: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val activeCards by gameViewModel.activeCards.collectAsState()
    val settingsState by settingsViewModel?.uiState?.collectAsState() ?: remember { mutableStateOf(null) }

    val goldColor = Color(0xFFF59E0B)

    // Pre-game state
    var gameState by remember { mutableStateOf("PRE_GAME") } // PRE_GAME, PLAYING, END_GAME
    var directionMode by remember { mutableStateOf("DE_EN") } // DE_EN, EN_DE, RANDOM
    var gameMode by remember { mutableStateOf("MC") } // MC, TYPE, MIX
    var roundCount by remember { mutableIntStateOf(10) }

    // Session State
    var gameCards by remember { mutableStateOf<List<FlashcardEntity>>(emptyList()) }
    var currentCardIndex by remember { mutableIntStateOf(0) }
    var currentDirection by remember { mutableStateOf("DE_EN") } // DE_EN or EN_DE for current card
    var currentCardMode by remember { mutableStateOf("MC") } // MC or TYPE

    var score by remember { mutableIntStateOf(0) }
    var correctCount by remember { mutableIntStateOf(0) }
    var deToEnCorrect by remember { mutableIntStateOf(0) }
    var deToEnTotal by remember { mutableIntStateOf(0) }
    var enToDeCorrect by remember { mutableIntStateOf(0) }
    var enToDeTotal by remember { mutableIntStateOf(0) }

    var options by remember { mutableStateOf<List<String>>(emptyList()) }
    var selectedOptionIndex by remember { mutableStateOf<Int?>(null) }
    var answerChecked by remember { mutableStateOf(false) }
    var isCorrect by remember { mutableStateOf<Boolean?>(null) }

    var typeInput by remember { mutableStateOf("") }
    var hintText by remember { mutableStateOf<String?>(null) }
    var grammarMatches by remember { mutableStateOf<List<GrammarMatch>>(emptyList()) }

    var showVocabularyMoment by remember { mutableStateOf(false) }
    val missedCards = remember { mutableListOf<FlashcardEntity>() }

    // Prepare card
    fun setupCurrentCard(card: FlashcardEntity) {
        val dir = if (directionMode == "RANDOM") {
            if ((0..1).random() == 0) "DE_EN" else "EN_DE"
        } else {
            directionMode
        }
        currentDirection = dir

        val mode = if (gameMode == "MIX") {
            if ((0..1).random() == 0) "MC" else "TYPE"
        } else {
            gameMode
        }
        currentCardMode = mode

        selectedOptionIndex = null
        answerChecked = false
        isCorrect = null
        typeInput = ""
        hintText = null
        grammarMatches = emptyList()
        showVocabularyMoment = false

        if (mode == "MC") {
            val correctAnswer = if (dir == "DE_EN") card.englishAnswer else card.germanAnswer
            val distractors = activeCards.filter { it.id != card.id }.shuffled()
                .map { if (dir == "DE_EN") it.englishAnswer else it.germanAnswer }
                .distinct()
                .filter { it.trim().lowercase() != correctAnswer.trim().lowercase() }
                .take(3)

            val fallbacks = listOf("Andere Bedeutung", "Unbekannt", "Nicht zutreffend")
            val fullDistractors = (distractors + fallbacks).distinct().filter { it != correctAnswer }.take(3)
            options = (listOf(correctAnswer) + fullDistractors).shuffled()
        }

        if (settingsState?.gameAutoReadEnabled != false) {
            val readText = if (dir == "DE_EN") card.germanQuestion else card.englishQuestion
            if (dir == "DE_EN") gameViewModel.playTts(readText)
        }
    }

    LaunchedEffect(gameState, currentCardIndex) {
        if (gameState == "PLAYING" && gameCards.isNotEmpty() && currentCardIndex in gameCards.indices) {
            setupCurrentCard(gameCards[currentCardIndex])
        }
    }

    // PRE-GAME SCREEN
    if (gameState == "PRE_GAME") {
        Scaffold { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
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
                        color = goldColor.copy(alpha = 0.15f),
                        modifier = Modifier.size(80.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(text = "🌍", fontSize = 42.sp)
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    Text(
                        text = "Translation Challenge",
                        fontSize = 26.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Translate between German and English — the classic way",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    // Direction Selector
                    Text(
                        text = "Translation Direction",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        val isDeEn = directionMode == "DE_EN"
                        Card(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { directionMode = "DE_EN" },
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(if (isDeEn) 2.dp else 1.dp, if (isDeEn) goldColor else MaterialTheme.colorScheme.outline.copy(0.3f)),
                            colors = CardDefaults.cardColors(containerColor = if (isDeEn) goldColor.copy(0.12f) else MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("🇩🇪 → 🇬🇧", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("German to English", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }

                        val isEnDe = directionMode == "EN_DE"
                        Card(
                            modifier = Modifier
                                .weight(1f)
                                .clickable { directionMode = "EN_DE" },
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(if (isEnDe) 2.dp else 1.dp, if (isEnDe) goldColor else MaterialTheme.colorScheme.outline.copy(0.3f)),
                            colors = CardDefaults.cardColors(containerColor = if (isEnDe) goldColor.copy(0.12f) else MaterialTheme.colorScheme.surface)
                        ) {
                            Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("🇬🇧 → 🇩🇪", fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("English to German", fontSize = 11.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    val isRandom = directionMode == "RANDOM"
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (isRandom) goldColor else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.clickable { directionMode = "RANDOM" }
                    ) {
                        Text(
                            text = "🔀 Random Mix (Both Directions)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isRandom) Color.White else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // Mode Selector
                    Text(text = "Game Mode", fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("MC" to "Multiple Choice", "TYPE" to "Type Answer", "MIX" to "Mix Both").forEach { (m, label) ->
                            val sel = gameMode == m
                            Button(
                                onClick = { gameMode = m },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (sel) goldColor else MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = if (sel) Color.White else MaterialTheme.colorScheme.onSurface
                                ),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // Round Count
                    Text(text = "Rounds", fontSize = 13.sp, fontWeight = FontWeight.Bold, modifier = Modifier.fillMaxWidth())
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        listOf(10, 20, 30).forEach { count ->
                            val sel = roundCount == count
                            Button(
                                onClick = { roundCount = count },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (sel) goldColor else MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = if (sel) Color.White else MaterialTheme.colorScheme.onSurface
                                ),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text("$count Cards", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Button(
                    onClick = {
                        val cards = activeCards.shuffled().take(roundCount)
                        if (cards.isNotEmpty()) {
                            gameCards = cards
                            currentCardIndex = 0
                            score = 0
                            correctCount = 0
                            deToEnCorrect = 0
                            deToEnTotal = 0
                            enToDeCorrect = 0
                            enToDeTotal = 0
                            missedCards.clear()
                            gameState = "PLAYING"
                        } else {
                            Toast.makeText(context, "No cards available to practice!", Toast.LENGTH_SHORT).show()
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = goldColor),
                    shape = RoundedCornerShape(16.dp),
                    enabled = activeCards.isNotEmpty()
                ) {
                    Text("Start Translating 🌍", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
            }
        }
        return
    }

    // END GAME SCREEN
    if (gameState == "END_GAME") {
        val totalQuestions = gameCards.size
        val accuracyPct = if (totalQuestions > 0) (correctCount * 100) / totalQuestions else 0
        val xpEarned = (score / GameType.TRANSLATION_CHALLENGE.xpDivisor).coerceAtMost(150)

        LaunchedEffect(Unit) {
            gameViewModel.saveGameResult(
                GameSessionResult(
                    gameType = GameType.TRANSLATION_CHALLENGE,
                    finalScore = score,
                    totalQuestions = totalQuestions,
                    correctCount = correctCount,
                    xpEarned = xpEarned,
                    starsEarned = if (accuracyPct >= 80) 3 else if (accuracyPct >= 50) 2 else 1
                )
            )
        }

        Scaffold { padding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("🌍 Challenge Complete!", fontSize = 24.sp, fontWeight = FontWeight.Bold, color = goldColor)
                    Spacer(modifier = Modifier.height(16.dp))

                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, goldColor.copy(alpha = 0.3f))
                    ) {
                        Column(modifier = Modifier.padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Score: $score pts", fontSize = 28.sp, fontWeight = FontWeight.Bold, color = goldColor)
                            Text("Accuracy: $accuracyPct%", fontSize = 16.sp, fontWeight = FontWeight.Medium)

                            Spacer(modifier = Modifier.height(12.dp))

                            if (deToEnTotal > 0) {
                                val deAcc = (deToEnCorrect * 100) / deToEnTotal
                                Text("🇩🇪 → 🇬🇧 Accuracy: $deAcc%", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (enToDeTotal > 0) {
                                val enAcc = (enToDeCorrect * 100) / enToDeTotal
                                Text("🇬🇧 → 🇩🇪 Accuracy: $enAcc%", fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                            Text("+$xpEarned XP Earned!", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color(0xFF10B981))
                        }
                    }

                    if (missedCards.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(20.dp))
                        Text(
                            text = "Weakest Translations",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        missedCards.take(3).forEach { card ->
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(0.5f))
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("🇩🇪 Q: ${card.germanQuestion}", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                        Text("🇬🇧 Q: ${card.englishQuestion}", fontSize = 12.sp)
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text("🇩🇪 A: ${card.germanAnswer}", fontSize = 12.sp, color = goldColor)
                                        Text("🇬🇧 A: ${card.englishAnswer}", fontSize = 12.sp)
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Button(
                                        onClick = {
                                            coroutineScope.launch {
                                                gameViewModel.flashcardRepository.setRecallDaily(card.id, true)
                                                Toast.makeText(context, "Added to Recall Daily!", Toast.LENGTH_SHORT).show()
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(containerColor = goldColor),
                                        shape = RoundedCornerShape(8.dp),
                                        modifier = Modifier.height(32.dp)
                                    ) {
                                        Text("Add to Recall Daily", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }

                Column(modifier = Modifier.fillMaxWidth()) {
                    Button(
                        onClick = { gameState = "PRE_GAME" },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = goldColor),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Play Again", fontWeight = FontWeight.Bold)
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = onBackToGames,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant, contentColor = MaterialTheme.colorScheme.onSurface),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text("Back to Games", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
        return
    }

    // PLAYING SCREEN
    val currentCard = gameCards.getOrNull(currentCardIndex) ?: return

    val handleAnswer = { answerText: String ->
        if (!answerChecked) {
            answerChecked = true
            val isDeToEn = currentDirection == "DE_EN"
            if (isDeToEn) deToEnTotal++ else enToDeTotal++

            val expected = if (isDeToEn) currentCard.englishAnswer else currentCard.germanAnswer
            val normTyped = answerText.trim().lowercase().removeSuffix(".").removeSuffix("!").removeSuffix("?")
            val normExp = expected.trim().lowercase().removeSuffix(".").removeSuffix("!").removeSuffix("?")

            val exactMatch = normTyped == normExp
            val closeMatch = !exactMatch && levenshteinDistance(normTyped, normExp) <= 2

            if (exactMatch || closeMatch) {
                isCorrect = true
                val points = if (exactMatch) 100 else 70
                score += points
                correctCount++
                if (isDeToEn) deToEnCorrect++ else enToDeCorrect++

                if (settingsState?.gameSoundEnabled != false) gameViewModel.soundManager.playCorrectSound()
                if (settingsState?.gameHapticsEnabled != false) gameViewModel.hapticHelper.vibrateSuccess()
            } else {
                isCorrect = false
                if (!missedCards.contains(currentCard)) missedCards.add(currentCard)

                if (settingsState?.gameSoundEnabled != false) gameViewModel.soundManager.playWrongSound()
                if (settingsState?.gameHapticsEnabled != false) gameViewModel.hapticHelper.vibrateError()
            }

            // Perform grammar check if user typed German
            if (currentCardMode == "TYPE" && currentDirection == "EN_DE") {
                coroutineScope.launch {
                    try {
                        val matches = LanguageToolService.checkGerman(answerText)
                        grammarMatches = matches
                    } catch (_: Exception) {}
                }
            }

            showVocabularyMoment = true

            coroutineScope.launch {
                delay(2200)
                if (currentCardIndex + 1 < gameCards.size) {
                    currentCardIndex++
                } else {
                    gameState = "END_GAME"
                }
            }
        }
    }

    Scaffold { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // TOP BAR
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Round ${currentCardIndex + 1} / ${gameCards.size}",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )

                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = goldColor.copy(alpha = 0.15f)
                    ) {
                        Text(
                            text = if (currentDirection == "DE_EN") "🇩🇪 → 🇬🇧" else "🇬🇧 → 🇩🇪",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = goldColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }

                    Text(
                        text = "$score pts",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = goldColor
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                LinearProgressIndicator(
                    progress = { (currentCardIndex + 1).toFloat() / gameCards.size.toFloat() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(CircleShape),
                    color = goldColor,
                    trackColor = goldColor.copy(alpha = 0.2f)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            // QUESTION CARD
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.5.dp, goldColor)
            ) {
                ExpandableAutoHeightCard(minHeight = 140.dp) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (currentDirection == "DE_EN") "🇩🇪 German Question" else "🇬🇧 English Question",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            IconButton(
                                onClick = {
                                    val text = if (currentDirection == "DE_EN") currentCard.germanQuestion else currentCard.englishQuestion
                                    gameViewModel.playTts(text)
                                },
                                modifier = Modifier.size(32.dp)
                            ) {
                                Icon(Icons.Default.VolumeUp, contentDescription = "TTS", tint = goldColor)
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        Text(
                            text = if (currentDirection == "DE_EN") currentCard.germanQuestion else currentCard.englishQuestion,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // ANSWER SECTION
            if (currentCardMode == "MC") {
                // 2x2 Grid of equal height buttons
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    for (i in 0 until 2) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(IntrinsicSize.Max),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            for (j in 0 until 2) {
                                val idx = i * 2 + j
                                val optionText = options.getOrNull(idx) ?: ""
                                val isSelected = selectedOptionIndex == idx

                                val correctAnswerStr = if (currentDirection == "DE_EN") currentCard.englishAnswer else currentCard.germanAnswer
                                val isThisCorrect = optionText.trim().lowercase() == correctAnswerStr.trim().lowercase()

                                val btnBg = when {
                                    answerChecked && isThisCorrect -> Color(0xFF10B981)
                                    answerChecked && isSelected && !isThisCorrect -> Color(0xFFEF4444)
                                    else -> MaterialTheme.colorScheme.surface
                                }

                                val btnBorder = when {
                                    answerChecked && isThisCorrect -> BorderStroke(2.dp, Color(0xFF10B981))
                                    answerChecked && isSelected && !isThisCorrect -> BorderStroke(2.dp, Color(0xFFEF4444))
                                    else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(0.3f))
                                }

                                Card(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 56.dp, max = 120.dp)
                                        .clickable(enabled = !answerChecked) {
                                            selectedOptionIndex = idx
                                            handleAnswer(optionText)
                                        },
                                    shape = RoundedCornerShape(16.dp),
                                    colors = CardDefaults.cardColors(containerColor = btnBg),
                                    border = btnBorder
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(12.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        MarqueeText(
                                            text = optionText,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = if (answerChecked && (isThisCorrect || isSelected)) Color.White else MaterialTheme.colorScheme.onSurface,
                                            textAlign = TextAlign.Center
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                // TYPE ANSWER MODE
                Column(modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = typeInput,
                        onValueChange = { if (!answerChecked) typeInput = it },
                        placeholder = { Text("Type your translation...") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = goldColor,
                            unfocusedBorderColor = MaterialTheme.colorScheme.outline
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(
                            onClick = {
                                val expected = if (currentDirection == "DE_EN") currentCard.englishAnswer else currentCard.germanAnswer
                                hintText = "First letter: ${expected.firstOrNull()?.uppercase() ?: ""}"
                                score = (score - 20).coerceAtLeast(0)
                            },
                            enabled = !answerChecked
                        ) {
                            Icon(Icons.Default.Lightbulb, contentDescription = null, tint = goldColor, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Hint (-20 pts)", fontSize = 12.sp, color = goldColor)
                        }

                        Button(
                            onClick = { handleAnswer(typeInput) },
                            enabled = typeInput.isNotBlank() && !answerChecked,
                            colors = ButtonDefaults.buttonColors(containerColor = goldColor),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Check", fontWeight = FontWeight.Bold)
                        }
                    }

                    hintText?.let { hint ->
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(hint, fontSize = 12.sp, color = goldColor, fontStyle = FontStyle.Italic)
                    }

                    if (currentDirection == "EN_DE") {
                        Spacer(modifier = Modifier.height(8.dp))
                        GermanCharacterBar(
                            isVisible = !answerChecked,
                            onInsertChar = { char -> typeInput += char }
                        )
                    }
                }
            }

            // VOCABULARY MOMENT (post answer mini card)
            AnimatedVisibility(
                visible = showVocabularyMoment,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = if (isCorrect == true) "✅ Richtig!" else "❌ Falsch!",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = if (isCorrect == true) Color(0xFF10B981) else Color(0xFFEF4444)
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("🇩🇪 ${currentCard.germanQuestion}", fontSize = 12.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            Text("🇬🇧 ${currentCard.englishQuestion}", fontSize = 12.sp, modifier = Modifier.weight(1f))
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("🇩🇪 ${currentCard.germanAnswer}", fontSize = 12.sp, color = goldColor, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            Text("🇬🇧 ${currentCard.englishAnswer}", fontSize = 12.sp, modifier = Modifier.weight(1f))
                        }

                        if (grammarMatches.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            com.example.ui.components.GrammarFeedbackPanel(
                                matches = grammarMatches
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }
}

private fun levenshteinDistance(lhs: CharSequence, rhs: CharSequence): Int {
    val lhsLength = lhs.length
    val rhsLength = rhs.length
    var cost = IntArray(rhsLength + 1) { it }
    var newCost = IntArray(rhsLength + 1)

    for (i in 1..lhsLength) {
        newCost[0] = i
        for (j in 1..rhsLength) {
            val match = if (lhs[i - 1] == rhs[j - 1]) 0 else 1
            val costReplace = cost[j - 1] + match
            val costInsert = cost[j] + 1
            val costDelete = newCost[j - 1] + 1
            newCost[j] = min(min(costInsert, costDelete), costReplace)
        }
        val swap = cost
        cost = newCost
        newCost = swap
    }
    return cost[rhsLength]
}
